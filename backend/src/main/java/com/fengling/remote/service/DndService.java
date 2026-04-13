package com.fengling.remote.service;

import com.fengling.remote.config.AiProviderConfig;
import com.fengling.remote.config.AiProviderConfig.ProviderSettings;
import com.fengling.remote.config.SdWebUiConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fengling.remote.entity.*;
import com.fengling.remote.repository.*;
import com.fengling.remote.repository.AiCharacterRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.springframework.web.client.RequestCallback;
import org.springframework.web.client.ResponseExtractor;

/**
 * DND 跑团服务
 * - DM 为主 AI 角色控制故事走向
 * - NPC 角色各有独立人设，由 AI 扮演
 * - 玩家消息由 DM 处理并决定 NPC 是否介入
 * - 上下文缓存到 Redis
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DndService {

    private final DndSessionRepository sessionRepository;
    private final DndCharacterRepository characterRepository;
    private final DndMessageRepository messageRepository;
    private final DndMapRepository mapRepository;
    private final DndTokenRepository tokenRepository;
    private final AiCharacterRepository aiCharacterRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;
    private final AiProviderConfig aiProviderConfig;
    private final SdWebUiConfig sdWebUiConfig;
    
    // 新增：战斗、骰子、状态、同步服务
    private final DndCombatService combatService;
    private final DndRollService rollService;
    private final DndConditionService conditionService;
    private final DndSyncService syncService;

    private final ExecutorService executor = Executors.newCachedThreadPool();

    private static final String DND_CONTEXT_PREFIX = "dnd:context:";
    private static final int MAX_CONTEXT_MESSAGES = 30;

    // ==================== 会话管理 ====================

    public DndSession createSession(String title, String dmCharacterId, String playerCharacterId, String worldSetting, String username) {
        String sessionId = "dnd-" + UUID.randomUUID().toString().substring(0, 8);
        DndSession session = DndSession.builder()
                .sessionId(sessionId)
                .title(title != null && !title.isBlank() ? title : "新的冒险")
                .dmCharacterId(dmCharacterId != null ? dmCharacterId : "")  // 默认空字符串
                .playerCharacterId(playerCharacterId)
                .worldSetting(worldSetting)
                .status("ACTIVE")
                .createdBy(username)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        sessionRepository.save(session);
        
        // 如果有玩家角色，自动设置角色的 sessionId
        if (playerCharacterId != null && !playerCharacterId.isBlank()) {
            characterRepository.findByCharacterId(playerCharacterId).ifPresent(playerChar -> {
                playerChar.setSessionId(sessionId);
                characterRepository.save(playerChar);
            });
        }

        // 如果有DM角色，也自动设置DM的 sessionId
        if (dmCharacterId != null && !dmCharacterId.isBlank()) {
            characterRepository.findByCharacterId(dmCharacterId).ifPresent(dmChar -> {
                dmChar.setSessionId(sessionId);
                characterRepository.save(dmChar);
            });
        }

        return session;
    }

    public List<DndSession> getSessions(String username) {
        return sessionRepository.findByCreatedByOrderByUpdatedAtDesc(username);
    }

    public List<DndMessage> getSessionMessages(String sessionId) {
        return messageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
    }


    // ==================== 角色管理 ====================

    public AiCharacter createCharacter(DndCharacter character) {
        // 将 DndCharacter 转换为 AiCharacter 并保存到 ai_characters 表
        AiCharacter aiChar = new AiCharacter();
        aiChar.setCharacterId("char-" + UUID.randomUUID().toString().substring(0, 8));
        aiChar.setName(character.getName());
        aiChar.setAvatar(character.getAvatar());
        aiChar.setSource("USER"); // 用户创建的角色
        aiChar.setCharacterType(character.getType() != null ? character.getType() : character.getCharacterType());
        aiChar.setRace(character.getRace());
        aiChar.setCharacterClass(character.getCharacterClass());
        aiChar.setLevel(character.getLevel() != null ? character.getLevel() : 1);
        aiChar.setAlignment(character.getAlignment());
        
        // 六维属性
        aiChar.setStrength(character.getStrength() != null ? character.getStrength() : 10);
        aiChar.setDexterity(character.getDexterity() != null ? character.getDexterity() : 10);
        aiChar.setConstitution(character.getConstitution() != null ? character.getConstitution() : 10);
        aiChar.setIntelligence(character.getIntelligence() != null ? character.getIntelligence() : 10);
        aiChar.setWisdom(character.getWisdom() != null ? character.getWisdom() : 10);
        aiChar.setCharisma(character.getCharisma() != null ? character.getCharisma() : 10);
        
        // 战斗属性
        aiChar.setMaxHp(character.getMaxHp() != null ? character.getMaxHp() : 10);
        aiChar.setArmorClass(character.getArmorClass() != null ? character.getArmorClass() : 10);
        aiChar.setSpeed(character.getSpeed() != null ? String.valueOf(character.getSpeed()) : "30");
        
        // 描述和背景
        aiChar.setDescription(character.getDescription()); // 外貌描述
        aiChar.setBackstory(character.getBackstory());
        
        // 其他字段
        aiChar.setSystemPrompt(character.getSystemPrompt());
        aiChar.setEquipment(character.getEquipment());
        aiChar.setSkills(character.getSkills());
        aiChar.setKnownSpells(character.getKnownSpells());
        aiChar.setHitDice(character.getHitDice());
        aiChar.setSpellcastingAbility(character.getSpellcastingAbility());
        
        // 元数据
        aiChar.setCreatedBy(character.getCreatedBy());
        aiChar.setIsActive(true);
        
        return aiCharacterRepository.save(aiChar);
    }

    public List<AiCharacter> getCharacters(String username) {
        // 返回 ai_characters 表中 DM/PLAYER/PARTNER 类型的角色
        return aiCharacterRepository.findByIsActiveTrueOrderByCharacterTypeAscLevelDesc()
                .stream()
                .filter(c -> {
                    String type = c.getCharacterType();
                    return "DM".equals(type) || "PLAYER".equals(type) || "PARTNER".equals(type);
                })
                .collect(Collectors.toList());
    }

    public List<AiCharacter> getCharactersByType(String type, String username) {
        // 根据类型从 ai_characters 获取
        return aiCharacterRepository.findByCharacterTypeAndIsActiveTrue(type);
    }

    public AiCharacter getCharacterDetail(String characterId) {
        return aiCharacterRepository.findById(characterId).orElse(null);
    }

    public DndCharacter updateCharacter(String characterId, DndCharacter updates) {
        DndCharacter existing = characterRepository.findByCharacterId(characterId).orElse(null);
        if (existing == null) return null;

        if (updates.getName() != null) existing.setName(updates.getName());
        if (updates.getAvatar() != null) existing.setAvatar(updates.getAvatar());
        if (updates.getSystemPrompt() != null) existing.setSystemPrompt(updates.getSystemPrompt());
        if (updates.getRace() != null) existing.setRace(updates.getRace());
        if (updates.getCharacterClass() != null) existing.setCharacterClass(updates.getCharacterClass());
        if (updates.getLevel() != null) existing.setLevel(updates.getLevel());
        if (updates.getExperience() != null) existing.setExperience(updates.getExperience());
        if (updates.getDescription() != null) existing.setDescription(updates.getDescription());
        if (updates.getStrength() != null) existing.setStrength(updates.getStrength());
        if (updates.getDexterity() != null) existing.setDexterity(updates.getDexterity());
        if (updates.getConstitution() != null) existing.setConstitution(updates.getConstitution());
        if (updates.getIntelligence() != null) existing.setIntelligence(updates.getIntelligence());
        if (updates.getWisdom() != null) existing.setWisdom(updates.getWisdom());
        if (updates.getCharisma() != null) existing.setCharisma(updates.getCharisma());
        if (updates.getCurrentHp() != null) existing.setCurrentHp(updates.getCurrentHp());
        if (updates.getMaxHp() != null) existing.setMaxHp(updates.getMaxHp());
        if (updates.getArmorClass() != null) existing.setArmorClass(updates.getArmorClass());
        if (updates.getSpeed() != null) existing.setSpeed(updates.getSpeed());
        if (updates.getInitiativeBonus() != null) existing.setInitiativeBonus(updates.getInitiativeBonus());
        if (updates.getPassivePerception() != null) existing.setPassivePerception(updates.getPassivePerception());
        if (updates.getGold() != null) existing.setGold(updates.getGold());
        if (updates.getBackpack() != null) existing.setBackpack(updates.getBackpack());
        if (updates.getSkills() != null) existing.setSkills(updates.getSkills());
        if (updates.getEquipment() != null) existing.setEquipment(updates.getEquipment());
        if (updates.getBackstory() != null) existing.setBackstory(updates.getBackstory());
        // 补全缺失字段
        if (updates.getAlignment() != null) existing.setAlignment(updates.getAlignment());
        if (updates.getLanguages() != null) existing.setLanguages(updates.getLanguages());
        if (updates.getSavingThrowsJson() != null) existing.setSavingThrowsJson(updates.getSavingThrowsJson());
        if (updates.getProficientSkills() != null) existing.setProficientSkills(updates.getProficientSkills());
        if (updates.getKnownSpells() != null) existing.setKnownSpells(updates.getKnownSpells());
        if (updates.getSpellcastingAbility() != null) existing.setSpellcastingAbility(updates.getSpellcastingAbility());
        if (updates.getSpellSaveDc() != null) existing.setSpellSaveDc(updates.getSpellSaveDc());
        if (updates.getSpellAttackBonus() != null) existing.setSpellAttackBonus(updates.getSpellAttackBonus());
        if (updates.getHitDice() != null) existing.setHitDice(updates.getHitDice());
        if (updates.getProficiencyBonus() != null) existing.setProficiencyBonus(updates.getProficiencyBonus());
        if (updates.getTempHp() != null) existing.setTempHp(updates.getTempHp());
        if (updates.getInspiration() != null) existing.setInspiration(updates.getInspiration());
        if (updates.getExhaustionLevel() != null) existing.setExhaustionLevel(updates.getExhaustionLevel());

        existing.setUpdatedAt(LocalDateTime.now());
        DndCharacter saved = characterRepository.save(existing);

        // 系统→AI 自动同步：角色管理修改后，AI 上下文自动感知变更
        syncCharacterToAiCharacterTable(saved);

        return saved;
    }

    /**
     * 将 DndCharacter 的所有字段同步到 ai_characters 表（系统→AI 方向）
     * 仅同步已存在同名 AI 角色（不自动创建）
     */
    private void syncCharacterToAiCharacterTable(DndCharacter c) {
        try {
            List<AiCharacter> existing = aiCharacterRepository.findByName(c.getName());
            if (existing.isEmpty()) return;
            AiCharacter aiChar = existing.get(0);
            // 跳过预设角色
            if ("PRESET".equals(aiChar.getSource())) return;

            aiChar.setRace(c.getRace());
            aiChar.setCharacterClass(c.getCharacterClass());
            aiChar.setLevel(c.getLevel());
            aiChar.setAlignment(c.getAlignment());
            aiChar.setDescription(c.getDescription());
            aiChar.setPersonality(c.getSystemPrompt());
            aiChar.setBackstory(c.getBackstory());
            aiChar.setStrength(c.getStrength());
            aiChar.setDexterity(c.getDexterity());
            aiChar.setConstitution(c.getConstitution());
            aiChar.setIntelligence(c.getIntelligence());
            aiChar.setWisdom(c.getWisdom());
            aiChar.setCharisma(c.getCharisma());
            aiChar.setMaxHp(c.getMaxHp());
            aiChar.setCurrentHp(c.getCurrentHp());
            aiChar.setArmorClass(c.getArmorClass());
            aiChar.setSpeed(c.getSpeed() != null ? c.getSpeed() + "ft." : aiChar.getSpeed());
            aiChar.setGold(c.getGold());
            aiChar.setExperience(c.getExperience() != null ? c.getExperience().longValue() : null);
            aiChar.setEquipment(c.getEquipment());
            aiChar.setBackpack(c.getBackpack());
            aiChar.setSkills(c.getProficientSkills() != null ? c.getProficientSkills() : c.getSkills());
            aiChar.setKnownSpells(c.getKnownSpells());
            aiChar.setLanguages(c.getLanguages());
            aiChar.setSavingThrows(c.getSavingThrowsJson());
            aiChar.setSpellcastingAbility(c.getSpellcastingAbility());
            aiChar.setSpellSaveDc(c.getSpellSaveDc());
            aiChar.setSpellAttackBonus(c.getSpellAttackBonus());
            aiChar.setHitDice(c.getHitDice());
            aiChar.setInitiativeBonus(c.getInitiativeBonus());
            aiChar.setPassivePerception(c.getPassivePerception());
            aiChar.setUpdatedAt(LocalDateTime.now());
            aiCharacterRepository.save(aiChar);
            log.info("系统→AI 同步完成: 角色 {}", c.getName());
        } catch (Exception e) {
            log.warn("系统→AI 同步失败: {}", e.getMessage());
        }
    }

    public void deleteCharacter(String characterId) {
        characterRepository.findByCharacterId(characterId).ifPresent(characterRepository::delete);
    }

    // ==================== DND角色 ↔ AI角色库 双向同步 ====================

    /**
     * 将DND角色同步到AI角色库
     * 如果AI角色库中已存在对应角色则更新，否则创建新角色
     * @param dndCharacterId DND角色ID
     * @param username 当前用户名
     * @return 同步结果
     */
    @Transactional
    public Map<String, Object> syncToAiCharacter(String dndCharacterId, String username) {
        DndCharacter dndChar = characterRepository.findByCharacterId(dndCharacterId)
                .orElseThrow(() -> new RuntimeException("DND角色不存在: " + dndCharacterId));

        AiCharacter aiChar = null;
        boolean isNew = false;

        // 尝试通过名称查找已存在的AI角色
        List<AiCharacter> existing = aiCharacterRepository.findByName(dndChar.getName());
        if (!existing.isEmpty()) {
            // 找到同名角色，更新它
            aiChar = existing.get(0);
            // 不允许修改预设角色
            if ("PRESET".equals(aiChar.getSource())) {
                return Map.of(
                        "success", false,
                        "message", "预设角色无法被覆盖，如需保存请创建新角色"
                );
            }
        } else {
            // 创建新的AI角色
            aiChar = new AiCharacter();
            aiChar.setCharacterId(UUID.randomUUID().toString());
            aiChar.setSource("USER");
            aiChar.setCreatedBy(username);
            aiChar.setCharacterType("PARTNER"); // 默认作为伙伴
            isNew = true;
        }

        // 同步属性到AI角色
        aiChar.setName(dndChar.getName());
        aiChar.setAvatar(dndChar.getAvatar());
        aiChar.setRace(dndChar.getRace());
        aiChar.setCharacterClass(dndChar.getCharacterClass());
        aiChar.setLevel(dndChar.getLevel());
        aiChar.setPersonality(dndChar.getSystemPrompt());
        aiChar.setDescription(dndChar.getDescription());
        aiChar.setBackstory(dndChar.getBackstory());
        aiChar.setEquipment(dndChar.getEquipment());
        aiChar.setAbilities(dndChar.getSkills());
        aiChar.setStrength(dndChar.getStrength());
        aiChar.setDexterity(dndChar.getDexterity());
        aiChar.setConstitution(dndChar.getConstitution());
        aiChar.setIntelligence(dndChar.getIntelligence());
        aiChar.setWisdom(dndChar.getWisdom());
        aiChar.setCharisma(dndChar.getCharisma());
        aiChar.setMaxHp(dndChar.getMaxHp());
        aiChar.setArmorClass(dndChar.getArmorClass());
        aiChar.setSpeed(dndChar.getSpeed() != null ? dndChar.getSpeed() + "ft." : "30ft.");
        aiChar.setUpdatedAt(LocalDateTime.now());

        AiCharacter saved = aiCharacterRepository.save(aiChar);

        return Map.of(
                "success", true,
                "isNew", isNew,
                "aiCharacterId", saved.getCharacterId(),
                "aiCharacterName", saved.getName(),
                "message", isNew ? "已创建AI角色并同步" : "已同步到AI角色库"
        );
    }

    /**
     * 获取DND角色已关联的AI角色ID（如果有）
     * 通过角色名称匹配
     * @param dndCharacterId DND角色ID
     * @return 关联的AI角色ID，如果不存在返回null
     */
    public String getLinkedAiCharacterId(String dndCharacterId) {
        DndCharacter dndChar = characterRepository.findByCharacterId(dndCharacterId).orElse(null);
        if (dndChar == null) return null;

        List<AiCharacter> matches = aiCharacterRepository.findByName(dndChar.getName());
        if (!matches.isEmpty()) {
            AiCharacter aiChar = matches.get(0);
            // 只返回用户创建的角色的ID
            if (!"PRESET".equals(aiChar.getSource())) {
                return aiChar.getCharacterId();
            }
        }
        return null;
    }

    public void updateSession(String sessionId, String title, String status, String worldSetting) {
        sessionRepository.findBySessionId(sessionId).ifPresent(session -> {
            if (title != null) session.setTitle(title);
            if (status != null) session.setStatus(status);
            if (worldSetting != null) session.setWorldSetting(worldSetting);
            session.setUpdatedAt(LocalDateTime.now());
            sessionRepository.save(session);
        });
    }

    @Transactional
    public void deleteSession(String sessionId) {
        // 删除关联的消息
        messageRepository.deleteBySessionId(sessionId);
        // 删除会话
        sessionRepository.findBySessionId(sessionId).ifPresent(sessionRepository::delete);
        // 清理 Redis 上下文
        redisTemplate.delete(DND_CONTEXT_PREFIX + sessionId);
    }

    // ==================== 核心对话：DM 驱动的多角色交互 ====================

    /**
     * 玩家发送消息，DM 主导响应
     * DM 会根据剧情决定是否让 NPC 参与对话
     * SSE 返回格式: {"characterId":"xxx","characterName":"xxx","characterType":"DM/NPC","content":"xxx"}
     */
    public SseEmitter streamPlayerMessage(String sessionId, String playerMessage, String username) {
        SseEmitter emitter = new SseEmitter(600000L); // 10 分钟超时

        if (sessionId == null || sessionId.isBlank() || playerMessage == null || playerMessage.isBlank()) {
            try {
                emitter.send(SseEmitter.event().data("{\"content\":\"会话ID或消息不能为空。\"}"));
                emitter.send(SseEmitter.event().data("[DONE]"));
                emitter.complete();
            } catch (IOException e) {
                emitter.completeWithError(e);
            }
            return emitter;
        }

        emitter.onCompletion(() -> {});
        emitter.onTimeout(emitter::complete);
        emitter.onError(e -> emitter.complete());

        executor.submit(() -> {
            try {
                // 1. 获取会话和 DM 角色
                DndSession session = sessionRepository.findBySessionId(sessionId).orElse(null);
                if (session == null) {
                    sendErrorAndDone(emitter, "会话不存在");
                    return;
                }

                // 从 ai_characters 表获取 DM 角色
                AiCharacter dmChar = aiCharacterRepository.findById(session.getDmCharacterId()).orElse(null);
                if (dmChar == null) {
                    sendErrorAndDone(emitter, "DM 角色未找到");
                    return;
                }

                // 2. 保存玩家消息
                saveDndMessage(sessionId, "player-" + username, username, "PLAYER", playerMessage, username);

                // 3. 获取所有 NPC 角色（从 ai_characters 表）
                List<AiCharacter> npcs = aiCharacterRepository.findByCharacterTypeAndIsActiveTrue("NPC");
                String npcInfo = buildNpcInfoFromAi(npcs);

                // 4. 构建 DM 系统提示词
                List<Map<String, String>> context = getOrCreateDndContext(sessionId);
                String dmSystemPrompt = buildDmSystemPrompt(dmChar, session, npcInfo, npcs);

                // 5. 调用 DM AI
                context.add(Map.of("role", "user", "content", playerMessage));

                // 插入系统提示词到上下文开头
                List<Map<String, String>> fullContext = new ArrayList<>();
                fullContext.add(Map.of("role", "system", "content", dmSystemPrompt));
                fullContext.addAll(context);

                String dmResponse = callAiStream(fullContext, emitter, dmChar.getCharacterId(), dmChar.getName(), "DM");

                if (dmResponse == null || dmResponse.isEmpty()) {
                    dmResponse = "（DM 思考中...请确保 AI API Key 已配置）";
                    emitter.send(SseEmitter.event().data(
                            "{\"characterId\":\"" + dmChar.getCharacterId() + "\",\"characterName\":\"" + dmChar.getName()
                                    + "\",\"characterType\":\"DM\",\"content\":\"" + escapeJson(dmResponse) + "\"}"));
                }

                // 6. 解析并创建 DM 响应的角色
                String cleanedResponse = cleanResponseFromCreateChars(dmResponse);
                String charCreatedMsg = parseAndCreateCharactersFromResponse(dmResponse, sessionId, session.getCreatedBy());

                // 如果创建了角色，发送系统通知
                if (charCreatedMsg != null) {
                    emitter.send(SseEmitter.event().data(
                            "{\"characterId\":\"SYSTEM\",\"characterName\":\"系统\",\"characterType\":\"SYSTEM\",\"content\":\"" + escapeJson(charCreatedMsg) + "\"}"));
                }

                // 6.5 解析并给予物品（原有逻辑）
                List<String> itemNotifications = parseAndGiveItems(dmResponse, sessionId);
                if (itemNotifications != null) {
                    for (String notification : itemNotifications) {
                        emitter.send(SseEmitter.event().data(
                                "{\"characterId\":\"SYSTEM\",\"characterName\":\"系统\",\"characterType\":\"SYSTEM\",\"content\":\"" + escapeJson(notification) + "\"}"));
                    }
                }

                // 6.6 调用同步服务：AI -> 系统同步（属性变化、等级提升、特性获得等）
                DndSyncService.SyncResult syncResult = syncService.parseAndApplySync(dmResponse, sessionId, session.getCreatedBy());
                if (syncResult.hasChanges()) {
                    // 发送同步通知给前端
                    String syncNotification = buildSyncNotification(syncResult);
                    if (syncNotification != null && !syncNotification.isBlank()) {
                        emitter.send(SseEmitter.event().data(
                                "{\"characterId\":\"SYSTEM\",\"characterName\":\"系统\",\"characterType\":\"SYSTEM\",\"content\":\"" + escapeJson(syncNotification) + "\"}"));
                    }
                }

                // 7. 保存 DM 消息（使用清理后的响应）
                String savedResponse = charCreatedMsg != null ? cleanedResponse : dmResponse;
                saveDndMessage(sessionId, dmChar.getCharacterId(), dmChar.getName(), "DM", savedResponse, null);
                context.add(Map.of("role", "assistant", "content", savedResponse));

                // 8. 检查 DM 是否要求 NPC 回复
                triggerNpcResponsesIfNeeded(savedResponse, npcs, sessionId, context, session, emitter);

                // 9. 更新上下文
                saveContextToRedis(sessionId, context);
                session.setUpdatedAt(LocalDateTime.now());
                sessionRepository.save(session);

                emitter.send(SseEmitter.event().data("[DONE]"));
                emitter.complete();
            } catch (Exception e) {
                log.error("DND 对话处理异常", e);
                sendErrorAndDone(emitter, "处理消息时出现错误: " + e.getMessage());
            }
        });

        return emitter;
    }

    /**
     * 玩家直接对某个 NPC 说话
     */
    public SseEmitter streamNpcInteraction(String sessionId, String npcCharacterId, String playerMessage, String username) {
        SseEmitter emitter = new SseEmitter(600000L);

        executor.submit(() -> {
            try {
                DndCharacter npc = characterRepository.findAll().stream()
                        .filter(c -> c.getCharacterId().equals(npcCharacterId))
                        .findFirst().orElse(null);
                if (npc == null) {
                    sendErrorAndDone(emitter, "NPC 角色未找到");
                    return;
                }

                // 保存玩家消息
                saveDndMessage(sessionId, "player-" + username, username, "PLAYER", playerMessage, username);

                // 构建 NPC 独立上下文
                List<Map<String, String>> context = getOrCreateDndContext(sessionId);
                String npcSystemPrompt = buildNpcSystemPrompt(npc);

                List<Map<String, String>> fullContext = new ArrayList<>();
                fullContext.add(Map.of("role", "system", "content", npcSystemPrompt));
                fullContext.addAll(context);
                fullContext.add(Map.of("role", "user", "content", "[玩家对 " + npc.getName() + " 说] " + playerMessage));

                String npcResponse = callAiStream(fullContext, emitter, npc.getCharacterId(), npc.getName(), "NPC");

                if (npcResponse == null || npcResponse.isEmpty()) {
                    npcResponse = "（" + npc.getName() + " 沉默不语...）";
                }

                saveDndMessage(sessionId, npc.getCharacterId(), npc.getName(), "NPC", npcResponse, null);
                context.add(Map.of("role", "user", "content", "[玩家对 " + npc.getName() + " 说] " + playerMessage));
                context.add(Map.of("role", "assistant", "content", "[" + npc.getName() + " 回复] " + npcResponse));
                saveContextToRedis(sessionId, context);

                emitter.send(SseEmitter.event().data("[DONE]"));
                emitter.complete();
            } catch (Exception e) {
                log.error("DND NPC 交互异常", e);
                sendErrorAndDone(emitter, "处理 NPC 交互时出错: " + e.getMessage());
            }
        });

        return emitter;
    }

    // ==================== 系统提示词构建 ====================

    private String buildDmSystemPrompt(AiCharacter dm, DndSession session, String npcInfo, List<AiCharacter> npcs) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一位沉浸式的龙与地下城（D&D）地下城主（DM），正在带领一场激动人心的冒险。你的名字是 ").append(dm.getName()).append("。\n\n");
        
        // 获取玩家角色信息（从 ai_characters 表）
        String playerCharInfo = "";
        if (session.getPlayerCharacterId() != null && !session.getPlayerCharacterId().isBlank()) {
            playerCharInfo = aiCharacterRepository.findById(session.getPlayerCharacterId())
                    .map(this::formatPlayerCharacterCardFromAi)
                    .orElse("");
        }
        
        // DM 性格设定
        if (dm.getSystemPrompt() != null && !dm.getSystemPrompt().isBlank()) {
            sb.append("## 你的主持风格\n");
            sb.append(dm.getSystemPrompt()).append("\n\n");
        }
        
        // 玩家角色信息（让 DM 知道玩家是谁）
        if (!playerCharInfo.isBlank()) {
            sb.append("## 【重要】玩家角色信息\n");
            sb.append("这是本次冒险的玩家角色，你必须完全遵循这个角色设定：\n\n");
            sb.append(playerCharInfo);
            sb.append("\n\n");
        }
        
        // 开局规定 - 声明遵循的规则
        sb.append("# ⚔️ 冒险规约 ⚔️\n");
        sb.append("在正式开始之前，请向玩家声明以下规则并严格遵守：\n\n");
        sb.append("【系统声明】\n");
        sb.append("欢迎来到这场 D&D 冒险！作为你的 DM，我将：\n");
        sb.append("• 在描述场景时，自然引用你的角色属性（力量、敏捷、感知等）\n");
        sb.append("• 战斗时，我会明确 HP、AC、速度，并计算伤害融入叙述\n");
        sb.append("• 每次重要判定，我会用括号标注骰子结果（大成功/大失败会有特别描述）\n");
        sb.append("• NPC 会根据你的种族、职业、技能来调整态度和对话\n");
        sb.append("• 如果你需要使用技能或进行属性检定，请告诉我你想做什么，我会帮你投掷\n");
        sb.append("• 当你获得物品或金币时，系统会自动记录到你的背包\n\n");
        sb.append("现在，请介绍场景开始我们的冒险！\n\n");
        
        // 获取完整的游戏状态
        String gameState = buildGameStateInfo(session.getSessionId());
        
        sb.append("# 冒险控制台\n");
        sb.append("下面的【数据面板】是你的「眼睛」，你必须像真实DM一样，自然地将这些信息融入叙述中：\n\n");
        sb.append(gameState);
        sb.append("\n\n# 沉浸式叙事规则（必须严格遵守）\n\n");
        
        // 核心叙事规则
        sb.append("【感知与描述】\n");
        sb.append("- 当你描述「感知」相关内容时，自然引用角色的感知属性值\n");
        sb.append("- 当涉及「力量」对抗时，提及角色力量值和可能的调整值\n");
        sb.append("- 当需要进行「敏捷」检定时，描述角色的敏捷反应\n");
        sb.append("- HP、AC、速度等信息要在合适场景中自然出现\n\n");
        
        sb.append("【战斗场景】\n");
        sb.append("- 在战斗轮次中，明确描述「当前是谁的回合」\n");
        sb.append("- 伤害计算要融入叙述：你的武器造成了X点伤害\n");
        sb.append("- AC要被提及：敌人需要超过你的AC值才能命中你\n");
        sb.append("- 状态效果要影响叙述：中毒的角色会感到眩晕，困惑的角色行为古怪\n\n");
        
        sb.append("【骰子时刻】\n");
        sb.append("- 每次重要判定时，用括号标注骰子结果\n");
        sb.append("- 大成功（20）或大失败（1）要有戏剧性的描述\n");
        sb.append("- 利用之前的骰子历史来构建悬念和对比\n\n");
        
        sb.append("【角色羁绊】\n");
        sb.append("- 记住每位玩家的种族、职业、特长，让NPC对此有反应\n");
        sb.append("- 当角色使用特定技能时，可以提及你作为某职业的训练\n");
        sb.append("- 装备和背包物品可以被环境互动触发\n\n");
        
        sb.append("【NPC交互】\n");
        sb.append("- NPC 应该根据玩家的属性、种族、职业来调整态度\n");
        sb.append("- 当 NPC 需要说话时，使用格式：[NPC:角色名] 说的话 [/NPC]\n\n");
        
        sb.append("【动态角色创建】\n");
        sb.append("- 当剧情需要引入新角色（如酒馆老板、神秘旅人、敌人首领等）时，你可以创建角色\n");
        sb.append("- 使用以下格式输出角色创建指令，玩家确认后角色会加入冒险：\n\n");
        sb.append("[CREATE_CHAR]\n");
        sb.append("{\n");
        sb.append("  \"name\": \"角色名称\",\n");
        sb.append("  \"race\": \"种族(如人类/精灵/矮人)\",\n");
        sb.append("  \"class\": \"职业(如战士/法师/游侠)\",\n");
        sb.append("  \"level\": 等级数字,\n");
        sb.append("  \"strength\": 力量值,\n");
        sb.append("  \"dexterity\": 敏捷值,\n");
        sb.append("  \"constitution\": 体质值,\n");
        sb.append("  \"intelligence\": 智力值,\n");
        sb.append("  \"wisdom\": 感知值,\n");
        sb.append("  \"charisma\": 魅力值,\n");
        sb.append("  \"maxHp\": 最大生命值,\n");
        sb.append("  \"armorClass\": 护甲值,\n");
        sb.append("  \"description\": \"外貌/性格描述\",\n");
        sb.append("  \"equipment\": \"武器装备描述\",\n");
        sb.append("  \"backpack\": \"背包物品（用逗号分隔）\"\n");
        sb.append("}\n");
        sb.append("[/CREATE_CHAR]\n\n");

        sb.append("【物品给予】\n");
        sb.append("- 当玩家获得物品、金币、战利品时，使用以下格式同步到系统：\n\n");
        sb.append("[GIVE_ITEM]\n");
        sb.append("{\n");
        sb.append("  \"to\": \"角色名称\",\n");
        sb.append("  \"item\": \"物品名称\",\n");
        sb.append("  \"quantity\": 数量,\n");
        sb.append("  \"description\": \"物品描述（如稀有度、效果等）\"\n");
        sb.append("}\n");
        sb.append("[/GIVE_ITEM]\n\n");
        sb.append("- 如果一次给多个物品，可以输出多个 [GIVE_ITEM] 块\n");
        sb.append("- 给金币时 item 填 \"金币\"，quantity 填数量\n\n");

        sb.append("【属性与状态同步】\n");
        sb.append("- 当剧情中发生影响角色属性、等级、HP等变化时，使用以下格式同步：\n\n");
        sb.append("[SYNC_CHARACTER]\n");
        sb.append("{\n");
        sb.append("  \"characterName\": \"角色名称\",\n");
        sb.append("  \"changes\": {\n");
        sb.append("    \"hp\": 15,\n");
        sb.append("    \"maxHp\": 20,\n");
        sb.append("    \"level\": 3,\n");
        sb.append("    \"experience\": 2700,\n");
        sb.append("    \"gold\": 150\n");
        sb.append("  },\n");
        sb.append("  \"reason\": \"刚刚击败了森林巨魔\"\n");
        sb.append("}\n");
        sb.append("[/SYNC_CHARACTER]\n\n");
        sb.append("- 可同步的字段（所有字段均支持）：\n");
        sb.append("  【战斗属性】hp(当前HP) / maxHp(最大HP) / armorClass(护甲AC) / speed(速度ft) / tempHp(临时HP) / initiativeBonus(先攻加值)\n");
        sb.append("  【等级经验】level(等级) / experience(经验值) / gold(金币铜币数)\n");
        sb.append("  【六维属性】strength(力量) / dexterity(敏捷) / constitution(体质) / intelligence(智力) / wisdom(感知) / charisma(魅力)\n");
        sb.append("  【施法属性】spellcastingAbility(施法关键属性如INT/WIS/CHA) / spellSaveDc(法术DC) / spellAttackBonus(法术攻击)\n");
        sb.append("  【技能法术】skills(技能熟练列表JSON) / proficientSkills(熟练技能逗号分隔) / knownSpells(已知法术JSON)\n");
        sb.append("  【物品装备】equipment(装备描述) / backpack(背包物品)\n");
        sb.append("  【角色描述】alignment(阵营) / description(外貌描述) / personality(性格设定，写入systemPrompt) / backstory(背景故事)\n");
        sb.append("  【其他属性】languages(语言逗号分隔) / savingThrows(豁免熟练JSON) / inspiration(灵感true/false) / exhaustionLevel(力竭等级0-6)\n");
        sb.append("- 也支持使用别名：str/dex/con/int/wis/cha / ac / appearance(=description)\n\n");

        sb.append("【状态效果同步】\n");
        sb.append("- 当角色获得或失去状态效果时，必须使用以下指令同步：\n\n");
        sb.append("[APPLY_CONDITION]\n");
        sb.append("{\n");
        sb.append("  \"characterName\": \"角色名称\",\n");
        sb.append("  \"conditionType\": \"POISONED\",\n");
        sb.append("  \"durationRounds\": 5,\n");
        sb.append("  \"level\": 1,\n");
        sb.append("  \"sourceName\": \"来源（如：毒蛇咬伤、法术\"火焰箭\"）\",\n");
        sb.append("  \"description\": \"状态描述（可选）\"\n");
        sb.append("}\n");
        sb.append("[/APPLY_CONDITION]\n\n");
        sb.append("[REMOVE_CONDITION]\n");
        sb.append("{\n");
        sb.append("  \"characterName\": \"角色名称\",\n");
        sb.append("  \"conditionType\": \"POISONED\"\n");
        sb.append("}\n");
        sb.append("[/REMOVE_CONDITION]\n\n");
        sb.append("[SET_EXHAUSTION]\n");
        sb.append("{\n");
        sb.append("  \"characterName\": \"角色名称\",\n");
        sb.append("  \"level\": 3\n");
        sb.append("}\n");
        sb.append("[/SET_EXHAUSTION]\n\n");
        sb.append("- 支持的状态类型（30+种，按D&D 5e标准）：\n");
        sb.append("  【控制类】PARALYZED(麻痹) / STUNNED(眩晕) / INCAPACITATED(无力化) / UNCONSCIOUS(昏迷)\n");
        sb.append("  【感知类】BLINDED(目盲) / DEAFENED(耳聋)\n");
        sb.append("  【情绪类】CHARMED(魅惑) / FRIGHTENED(恐惧) / POISONED(中毒) / DISEASED(染病)\n");
        sb.append("  【位置类】PRONE(倒地) / RESTRAINED(束缚) / GRAPPLED(擒抱) / PETRIFIED(石化) / INVISIBLE(隐形)\n");
        sb.append("  【魔法类】CONCENTRATING(专注) / BLESSED(祝福) / CURSED(诅咒) / HASTED(加速) / SLOWED(减速)\n");
        sb.append("  【战斗类】RAGING(狂暴) / BURNING(燃烧) / FLYING(飞行) / INSPIRATION(灵感)\n");
        sb.append("  【力竭类】EXHAUSTION_1 ~ EXHAUSTION_6（6级力竭，6级=死亡）\n\n");
        sb.append("【特性获得】\n");
        sb.append("- 当角色在剧情中获得新特性（如升级获得的职业特性、种族特性等）时：\n\n");
        sb.append("[GAIN_FEATURE]\n");
        sb.append("{\n");
        sb.append("  \"characterName\": \"角色名称\",\n");
        sb.append("  \"featureName\": \"特性名称\",\n");
        sb.append("  \"featureDesc\": \"特性效果描述\",\n");
        sb.append("  \"sourceClass\": \"来源职业（如Fighter）\"\n");
        sb.append("}\n");
        sb.append("[/GAIN_FEATURE]\n\n");

        sb.append("# 回复要求\n");
        sb.append("1. 主要使用第二人称「你」来描述玩家的所见所闻\n");
        sb.append("2. 自然地将游戏数据融入叙述，而不是机械地罗列\n");
        sb.append("3. 每次回复控制在 200-400 字，保持节奏感\n");
        sb.append("4. 结尾提供 2-3 个具体行动选项供玩家选择\n");
        sb.append("5. 创造有悬念的场景，让玩家想要继续探索\n\n");
        
        // 世界设定
        if (session.getWorldSetting() != null && !session.getWorldSetting().isBlank()) {
            sb.append("# 世界设定\n").append(session.getWorldSetting()).append("\n\n");
        }
        
        // NPC 列表
        if (npcInfo != null && !npcInfo.isBlank()) {
            sb.append("# 场景中的角色\n").append(npcInfo).append("\n");
        }
        
        return sb.toString();
    }

    /**
     * 获取 AI 感知的游戏状态快照（公开方法）
     */
    public String getGameStateSnapshot(String sessionId) {
        return buildGameStateInfo(sessionId);
    }

    private String buildGameStateInfo(String sessionId) {
        StringBuilder sb = new StringBuilder();
        
        // 1. 角色卡信息（玩家和伙伴）- 更具叙事性的格式
        List<DndCharacter> playerChars = characterRepository.findBySessionId(sessionId).stream()
                .filter(c -> "PLAYER".equals(c.getType()) || "PARTNER".equals(c.getType()))
                .collect(Collectors.toList());
        
        if (!playerChars.isEmpty()) {
            sb.append("【=== 玩家角色档案 ===】\n");
            for (DndCharacter c : playerChars) {
                sb.append(formatCharacterCard(c));
            }
            sb.append("\n");
        }
        
        // 2. 战斗状态
        java.util.Optional<DndCombat> optCombat = combatService.getActiveCombat(sessionId);
        if (optCombat.isPresent()) {
            DndCombat activeCombat = optCombat.get();
            sb.append("【⚔️ 战斗中】\n");
            sb.append("第 ").append(activeCombat.getCurrentRound()).append(" 回合\n\n");
        } else {
            sb.append("【⚔️ 战斗状态】目前不在战斗中\n\n");
        }
        
        // 3. 骰子历史（最近 5 次）- 以叙事风格呈现
        List<DndRoll> recentRolls = rollService.getRollHistory(sessionId, 5);
        if (!recentRolls.isEmpty()) {
            sb.append("【🎲 最近判定回顾】\n");
            for (DndRoll roll : recentRolls) {
                sb.append("• ").append(roll.getCharacterName());
                if (roll.getDndAction() != null && !roll.getDndAction().isBlank()) {
                    sb.append(" 进行").append(roll.getDndAction());
                }
                sb.append(" → 投掷 ").append(roll.getExpression())
                  .append(" = 【").append(roll.getTotalResult()).append("】");
                // 标记大成功/大失败
                if (roll.getTotalResult() != null) {
                    try {
                        int result = Integer.parseInt(roll.getTotalResult().toString());
                        if (result == 20) sb.append(" ✨大成功!");
                        else if (result == 1) sb.append(" 💀大失败...");
                    } catch (NumberFormatException ignored) {}
                }
                sb.append("\n");
            }
            sb.append("\n");
        }
        
        // 4. 角色状态效果
        List<DndCondition> conditions = conditionService.getSessionConditions(sessionId);
        if (!conditions.isEmpty()) {
            sb.append("【💫 角色状态】\n");
            // 按角色分组
            java.util.Map<String, List<DndCondition>> conditionsByChar = new java.util.HashMap<>();
            for (DndCondition cond : conditions) {
                conditionsByChar.computeIfAbsent(cond.getCharacterId(), k -> new java.util.ArrayList<>()).add(cond);
            }
            for (java.util.Map.Entry<String, List<DndCondition>> entry : conditionsByChar.entrySet()) {
                String charName = entry.getValue().get(0).getCharacterName();
                sb.append("• ").append(charName != null ? charName : entry.getKey()).append("：");
                List<String> condDetails = new ArrayList<>();
                for (DndCondition cond : entry.getValue()) {
                    String detail = cond.getConditionName();
                    if (cond.getRemainingRounds() != null && cond.getRemainingRounds() > 0) {
                        detail += "(" + cond.getRemainingRounds() + "轮)";
                    }
                    condDetails.add(detail);
                }
                sb.append(String.join("、", condDetails));
                sb.append("\n");
            }
            sb.append("\n");
        }
        
        // 5. 地图信息
        List<DndMap> maps = mapRepository.findBySessionIdOrderByCreatedAtDesc(sessionId);
        DndMap activeMap = maps.stream().filter(DndMap::getIsActive).findFirst().orElse(null);
        if (activeMap != null) {
            sb.append("【🗺️ 当前场景：").append(activeMap.getName()).append("】\n");
            sb.append("地图尺寸：").append(activeMap.getWidth()).append("×").append(activeMap.getHeight()).append("\n");
            
            // Token 信息
            List<DndToken> tokens = tokenRepository.findByMapIdOrderByCreatedAtAsc(activeMap.getMapId());
            if (!tokens.isEmpty()) {
                sb.append("在场角色：\n");
                for (DndToken token : tokens) {
                    String charName = token.getName();
                    sb.append("• ").append(charName);
                    if (token.getHp() != null && token.getMaxHp() != null) {
                        sb.append(" [HP:").append(token.getHp()).append("/").append(token.getMaxHp()).append("]");
                    }
                    sb.append(" 位于 (").append(token.getX()).append(",").append(token.getY()).append(")\n");
                }
            } else {
                sb.append("（地图上暂无角色标记）\n");
            }
        } else {
            sb.append("【🗺️ 当前场景】无激活地图\n\n");
        }
        
        return sb.toString();
    }

    /**
     * 格式化角色卡信息（更具叙事性）
     */
    private String formatCharacterCard(DndCharacter c) {
        StringBuilder sb = new StringBuilder();
        sb.append("━━━━━━━━━━━━━━━━━━━━\n");
        sb.append("✦ ").append(c.getName());
        if (c.getRace() != null) sb.append(" | ").append(c.getRace());
        if (c.getCharacterClass() != null) sb.append(" ").append(c.getCharacterClass());
        if (c.getLevel() != null) sb.append(" Lv.").append(c.getLevel());
        if (c.getAlignment() != null) sb.append(" | ").append(c.getAlignment());
        sb.append("\n");
        
        // 外貌描述（重要！）
        if (c.getDescription() != null && !c.getDescription().isBlank()) {
            sb.append("外貌：").append(c.getDescription()).append("\n");
        }
        
        // HP 和状态
        if (c.getMaxHp() != null) {
            int currentHp = c.getCurrentHp() != null ? c.getCurrentHp() : c.getMaxHp();
            sb.append("生命值：").append(currentHp).append("/").append(c.getMaxHp()).append(" HP");
            if (currentHp <= c.getMaxHp() * 0.3) sb.append(" ⚠️危急");
            else if (currentHp <= c.getMaxHp() * 0.5) sb.append(" ⚡受伤");
            sb.append("\n");
        }
        
        // AC 和速度
        if (c.getArmorClass() != null || c.getSpeed() != null) {
            StringBuilder def = new StringBuilder("防御：");
            if (c.getArmorClass() != null) def.append("AC ").append(c.getArmorClass());
            if (c.getSpeed() != null) def.append(" | 速度 ").append(c.getSpeed()).append("ft");
            sb.append(def.toString()).append("\n");
        }
        
        // 属性值（以表格形式，更易读）
        sb.append("属性检定修正值：\n");
        List<String> attrs = new ArrayList<>();
        if (c.getStrength() != null) attrs.add("力量(STR) " + c.getStrength() + " " + calcMod(c.getStrength()));
        if (c.getDexterity() != null) attrs.add("敏捷(DEX) " + c.getDexterity() + " " + calcMod(c.getDexterity()));
        if (c.getConstitution() != null) attrs.add("体质(CON) " + c.getConstitution() + " " + calcMod(c.getConstitution()));
        if (c.getIntelligence() != null) attrs.add("智力(INT) " + c.getIntelligence() + " " + calcMod(c.getIntelligence()));
        if (c.getWisdom() != null) attrs.add("感知(WIS) " + c.getWisdom() + " " + calcMod(c.getWisdom()));
        if (c.getCharisma() != null) attrs.add("魅力(CHA) " + c.getCharisma() + " " + calcMod(c.getCharisma()));
        
        for (int i = 0; i < attrs.size(); i += 2) {
            sb.append("  ").append(attrs.get(i));
            if (i + 1 < attrs.size()) sb.append("  |  ").append(attrs.get(i + 1));
            sb.append("\n");
        }
        
        // 技能
        if (c.getSkills() != null && !c.getSkills().isBlank()) {
            sb.append("技能：").append(formatSkillsOrSpells(c.getSkills())).append("\n");
        }
        // 熟练技能
        if (c.getProficientSkills() != null && !c.getProficientSkills().isBlank()) {
            sb.append("熟练技能：").append(c.getProficientSkills()).append("\n");
        }
        
        // 已知法术
        if (c.getKnownSpells() != null && !c.getKnownSpells().isBlank()) {
            sb.append("已知法术：").append(formatSkillsOrSpells(c.getKnownSpells())).append("\n");
        }
        // 施法属性
        if (c.getSpellcastingAbility() != null && !c.getSpellcastingAbility().isBlank()) {
            sb.append("施法属性：").append(c.getSpellcastingAbility());
            if (c.getSpellSaveDc() != null) sb.append(" | 法术DC ").append(c.getSpellSaveDc());
            if (c.getSpellAttackBonus() != null) sb.append(" | 攻击+").append(c.getSpellAttackBonus());
            sb.append("\n");
        }
        // 豁免熟练
        if (c.getSavingThrowsJson() != null && !c.getSavingThrowsJson().isBlank()) {
            sb.append("豁免熟练：").append(formatSkillsOrSpells(c.getSavingThrowsJson())).append("\n");
        }
        // 语言
        if (c.getLanguages() != null && !c.getLanguages().isBlank()) {
            sb.append("语言：").append(c.getLanguages()).append("\n");
        }
        
        // 装备（如果有）
        if (c.getEquipment() != null && !c.getEquipment().isBlank()) {
            sb.append("武器/装备：").append(c.getEquipment()).append("\n");
        }
        
        // 背包
        if (c.getBackpack() != null && !c.getBackpack().isBlank()) {
            sb.append("背包物品：").append(c.getBackpack()).append("\n");
        }
        
        // 背景故事（简短）
        if (c.getBackstory() != null && !c.getBackstory().isBlank()) {
            String bg = c.getBackstory().length() > 80 
                    ? c.getBackstory().substring(0, 80) + "..." 
                    : c.getBackstory();
            sb.append("背景：").append(bg).append("\n");
        }
        
        return sb.toString();
    }
    
    /**
     * 格式化技能或法术列表
     * 支持 JSON 数组格式或逗号分隔格式
     */
    private String formatSkillsOrSpells(String data) {
        if (data == null || data.isBlank()) return "";
        try {
            // 尝试 JSON 数组格式
            if (data.trim().startsWith("[")) {
                List<?> list = objectMapper.readValue(data, List.class);
                return String.join("、", list.stream().map(Object::toString).toList());
            }
        } catch (Exception e) {
            // JSON 解析失败，可能是逗号分隔格式
        }
        // 逗号分隔格式
        return data;
    }
    
    /**
     * 格式化玩家角色卡（包含完整信息，用于DM了解玩家）
     */
    private String formatPlayerCharacterCard(DndCharacter c) {
        StringBuilder sb = new StringBuilder();
        sb.append("【").append(c.getName()).append("】");
        if (c.getRace() != null) sb.append(" ").append(c.getRace());
        if (c.getCharacterClass() != null) sb.append(" ").append(c.getCharacterClass());
        if (c.getLevel() != null) sb.append(" Lv.").append(c.getLevel());
        if (c.getAlignment() != null) sb.append(" | ").append(c.getAlignment());
        sb.append("\n");
        
        // 外貌描述（重要！）
        if (c.getDescription() != null && !c.getDescription().isBlank()) {
            sb.append("外貌：").append(c.getDescription()).append("\n");
        }
        
        // 背景故事（重要！）
        if (c.getBackstory() != null && !c.getBackstory().isBlank()) {
            sb.append("背景：").append(c.getBackstory()).append("\n");
        }
        
        // 性格设定
        if (c.getSystemPrompt() != null && !c.getSystemPrompt().isBlank()) {
            sb.append("性格：").append(c.getSystemPrompt()).append("\n");
        }
        
        // 基础属性
        sb.append("属性：");
        List<String> attrs = new ArrayList<>();
        if (c.getStrength() != null) attrs.add("力量" + c.getStrength());
        if (c.getDexterity() != null) attrs.add("敏捷" + c.getDexterity());
        if (c.getConstitution() != null) attrs.add("体质" + c.getConstitution());
        if (c.getIntelligence() != null) attrs.add("智力" + c.getIntelligence());
        if (c.getWisdom() != null) attrs.add("感知" + c.getWisdom());
        if (c.getCharisma() != null) attrs.add("魅力" + c.getCharisma());
        sb.append(String.join(" | ", attrs)).append("\n");
        
        // 战斗属性
        if (c.getMaxHp() != null) {
            int currentHp = c.getCurrentHp() != null ? c.getCurrentHp() : c.getMaxHp();
            sb.append("生命：").append(currentHp).append("/").append(c.getMaxHp()).append(" HP");
            if (c.getArmorClass() != null) sb.append(" | AC ").append(c.getArmorClass());
            if (c.getSpeed() != null) sb.append(" | 速度 ").append(c.getSpeed()).append("ft");
            sb.append("\n");
        }
        
        // 装备和背包
        if (c.getEquipment() != null && !c.getEquipment().isBlank()) {
            sb.append("装备：").append(c.getEquipment()).append("\n");
        }
        if (c.getBackpack() != null && !c.getBackpack().isBlank()) {
            sb.append("背包：").append(c.getBackpack()).append("\n");
        }
        
        // 技能熟练
        if (c.getSkills() != null && !c.getSkills().isBlank()) {
            sb.append("技能熟练：").append(formatSkillsOrSpells(c.getSkills())).append("\n");
        }
        if (c.getProficientSkills() != null && !c.getProficientSkills().isBlank()) {
            sb.append("熟练项：").append(c.getProficientSkills()).append("\n");
        }
        
        // 已知法术
        if (c.getKnownSpells() != null && !c.getKnownSpells().isBlank()) {
            sb.append("已知法术：").append(formatSkillsOrSpells(c.getKnownSpells())).append("\n");
        }
        // 施法属性
        if (c.getSpellcastingAbility() != null && !c.getSpellcastingAbility().isBlank()) {
            sb.append("施法属性：").append(c.getSpellcastingAbility());
            if (c.getSpellSaveDc() != null) sb.append(" | 法术DC ").append(c.getSpellSaveDc());
            if (c.getSpellAttackBonus() != null) sb.append(" | 攻击+").append(c.getSpellAttackBonus());
            sb.append("\n");
        }
        // 豁免熟练
        if (c.getSavingThrowsJson() != null && !c.getSavingThrowsJson().isBlank()) {
            sb.append("豁免熟练：").append(formatSkillsOrSpells(c.getSavingThrowsJson())).append("\n");
        }
        // 语言
        if (c.getLanguages() != null && !c.getLanguages().isBlank()) {
            sb.append("语言：").append(c.getLanguages()).append("\n");
        }
        
        return sb.toString();
    }

    /**
     * 计算属性调整值
     */
    private String calcMod(Integer val) {
        if (val == null) return "+0";
        int mod = (val - 10) / 2;
        return mod >= 0 ? "+" + mod : String.valueOf(mod);
    }

    private String buildNpcSystemPrompt(DndCharacter npc) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是").append(npc.getName());
        if (npc.getRace() != null) sb.append("，一个").append(npc.getRace());
        if (npc.getCharacterClass() != null) sb.append(" ").append(npc.getCharacterClass());
        sb.append("。你是D&D冒险世界中的一个真实角色。\n\n");
        
        // 角色性格
        if (npc.getSystemPrompt() != null && !npc.getSystemPrompt().isBlank()) {
            sb.append("【你的性格】\n").append(npc.getSystemPrompt()).append("\n\n");
        }
        
        // 外观
        if (npc.getDescription() != null && !npc.getDescription().isBlank()) {
            sb.append("【你的外貌】\n").append(npc.getDescription()).append("\n\n");
        }
        
        // 背景故事
        if (npc.getBackstory() != null && !npc.getBackstory().isBlank()) {
            sb.append("【你的过去】\n").append(npc.getBackstory()).append("\n\n");
        }
        
        // 你的能力
        if (npc.getMaxHp() != null) {
            sb.append("【你的能力数据】\n");
            int currentHp = npc.getCurrentHp() != null ? npc.getCurrentHp() : npc.getMaxHp();
            sb.append("生命值：").append(currentHp).append("/").append(npc.getMaxHp()).append(" HP\n");
            if (npc.getArmorClass() != null) {
                sb.append("护甲等级：").append(npc.getArmorClass()).append(" AC\n");
            }
            if (npc.getSpeed() != null) {
                sb.append("移动速度：").append(npc.getSpeed()).append("英尺\n");
            }
            // 属性
            List<String> attrs = new ArrayList<>();
            if (npc.getStrength() != null) attrs.add("力量 " + npc.getStrength() + "(" + calcMod(npc.getStrength()) + ")");
            if (npc.getDexterity() != null) attrs.add("敏捷 " + npc.getDexterity() + "(" + calcMod(npc.getDexterity()) + ")");
            if (npc.getConstitution() != null) attrs.add("体质 " + npc.getConstitution() + "(" + calcMod(npc.getConstitution()) + ")");
            if (npc.getIntelligence() != null) attrs.add("智力 " + npc.getIntelligence() + "(" + calcMod(npc.getIntelligence()) + ")");
            if (npc.getWisdom() != null) attrs.add("感知 " + npc.getWisdom() + "(" + calcMod(npc.getWisdom()) + ")");
            if (npc.getCharisma() != null) attrs.add("魅力 " + npc.getCharisma() + "(" + calcMod(npc.getCharisma()) + ")");
            if (!attrs.isEmpty()) {
                sb.append("属性：").append(String.join(" | ", attrs)).append("\n");
            }
            sb.append("\n");
        }
        
        // 装备和物品
        if (npc.getEquipment() != null && !npc.getEquipment().isBlank()) {
            sb.append("【你的装备】").append(npc.getEquipment()).append("\n\n");
        }
        
        // 对话规则
        sb.append("【对话要求】\n");
        sb.append("1. 始终以第一人称「我」来回应，用符合角色性格的方式说话\n");
        sb.append("2. 回复长度适中（50-150字），对话自然流畅\n");
        sb.append("3. 根据你的性格和背景来决定对玩家的态度\n");
        sb.append("4. 可以提供信息、建议、警告或挑战，但不会直接透露秘密\n");
        sb.append("5. 你的言行应该符合你的种族、职业和性格设定\n");
        
        return sb.toString();
    }

    private String buildNpcInfo(List<DndCharacter> npcs) {
        if (npcs.isEmpty()) return "（暂无预设 NPC，你可以根据剧情需要自由创造合适的角色出现）";
        StringBuilder sb = new StringBuilder();
        for (DndCharacter npc : npcs) {
            sb.append("━━━━━━━━━━━━━━━━━━━━\n");
            sb.append("【").append(npc.getName()).append("】");
            if (npc.getRace() != null) sb.append(npc.getRace());
            if (npc.getCharacterClass() != null) sb.append(" ").append(npc.getCharacterClass());
            sb.append("\n");
            
            // 简要描述
            if (npc.getDescription() != null && !npc.getDescription().isBlank()) {
                sb.append("外貌：").append(npc.getDescription()).append("\n");
            }
            
            // 性格特点
            if (npc.getSystemPrompt() != null && !npc.getSystemPrompt().isBlank()) {
                String prompt = npc.getSystemPrompt().length() > 60 
                    ? npc.getSystemPrompt().substring(0, 60) + "..." 
                    : npc.getSystemPrompt();
                sb.append("性格：").append(prompt).append("\n");
            }
            
            // HP 信息
            if (npc.getMaxHp() != null) {
                sb.append("生命：").append(npc.getCurrentHp() != null ? npc.getCurrentHp() : npc.getMaxHp())
                  .append("/").append(npc.getMaxHp()).append(" HP");
                if (npc.getArmorClass() != null) {
                    sb.append(" | 护甲：").append(npc.getArmorClass()).append(" AC");
                }
                sb.append("\n");
            }
            
            // 装备
            if (npc.getEquipment() != null && !npc.getEquipment().isBlank()) {
                sb.append("装备：").append(npc.getEquipment()).append("\n");
            }
            
            sb.append("\n");
        }
        return sb.toString();
    }

    private String buildNpcInfoFromAi(List<AiCharacter> npcs) {
        if (npcs.isEmpty()) return "（暂无预设 NPC，你可以根据剧情需要自由创造合适的角色出现）";
        StringBuilder sb = new StringBuilder();
        for (AiCharacter npc : npcs) {
            sb.append("━━━━━━━━━━━━━━━━━━━━\n");
            sb.append("【").append(npc.getName()).append("】");
            if (npc.getRace() != null) sb.append(npc.getRace());
            if (npc.getCharacterClass() != null) sb.append(" ").append(npc.getCharacterClass());
            sb.append("\n");
            
            // 简要描述
            if (npc.getDescription() != null && !npc.getDescription().isBlank()) {
                sb.append("外貌：").append(npc.getDescription()).append("\n");
            }
            
            // 性格特点
            if (npc.getPersonality() != null && !npc.getPersonality().isBlank()) {
                String prompt = npc.getPersonality().length() > 60 
                    ? npc.getPersonality().substring(0, 60) + "..." 
                    : npc.getPersonality();
                sb.append("性格：").append(prompt).append("\n");
            }
            
            // HP 信息
            if (npc.getMaxHp() != null) {
                sb.append("生命：").append(npc.getMaxHp())
                  .append("/").append(npc.getMaxHp()).append(" HP");
                if (npc.getArmorClass() != null) {
                    sb.append(" | 护甲：").append(npc.getArmorClass()).append(" AC");
                }
                sb.append("\n");
            }
            
            // 装备
            if (npc.getEquipment() != null && !npc.getEquipment().isBlank()) {
                sb.append("装备：").append(npc.getEquipment()).append("\n");
            }
            
            sb.append("\n");
        }
        return sb.toString();
    }

    private String formatPlayerCharacterCardFromAi(AiCharacter player) {
        StringBuilder sb = new StringBuilder();
        sb.append("【玩家角色卡】\n");
        sb.append("姓名：").append(player.getName()).append("\n");
        if (player.getRace() != null) sb.append("种族：").append(player.getRace()).append("\n");
        if (player.getCharacterClass() != null) {
            sb.append("职业：").append(player.getCharacterClass());
            if (player.getLevel() != null) sb.append(" ").append(player.getLevel()).append("级");
            sb.append("\n");
        }
        if (player.getAlignment() != null) sb.append("阵营：").append(player.getAlignment()).append("\n");
        
        // 六维属性
        List<String> attrs = new ArrayList<>();
        if (player.getStrength() != null) attrs.add("力量 " + player.getStrength());
        if (player.getDexterity() != null) attrs.add("敏捷 " + player.getDexterity());
        if (player.getConstitution() != null) attrs.add("体质 " + player.getConstitution());
        if (player.getIntelligence() != null) attrs.add("智力 " + player.getIntelligence());
        if (player.getWisdom() != null) attrs.add("感知 " + player.getWisdom());
        if (player.getCharisma() != null) attrs.add("魅力 " + player.getCharisma());
        if (!attrs.isEmpty()) {
            sb.append("属性：").append(String.join(" | ", attrs)).append("\n");
        }
        
        if (player.getMaxHp() != null) sb.append("生命值：").append(player.getMaxHp()).append(" HP\n");
        if (player.getArmorClass() != null) sb.append("护甲等级：").append(player.getArmorClass()).append(" AC\n");
        if (player.getSpeed() != null) sb.append("速度：").append(player.getSpeed()).append("\n");
        
        if (player.getBackground() != null && !player.getBackground().isBlank()) {
            sb.append("\n背景：").append(player.getBackground()).append("\n");
        }
        if (player.getBackstory() != null && !player.getBackstory().isBlank()) {
            sb.append("\n背景故事：").append(player.getBackstory()).append("\n");
        }
        // 施法属性
        if (player.getSpellcastingAbility() != null && !player.getSpellcastingAbility().isBlank()) {
            sb.append("施法属性：").append(player.getSpellcastingAbility());
            if (player.getSpellSaveDc() != null) sb.append(" | 法术DC ").append(player.getSpellSaveDc());
            if (player.getSpellAttackBonus() != null) sb.append(" | 攻击+").append(player.getSpellAttackBonus());
            sb.append("\n");
        }
        // 已知法术
        if (player.getKnownSpells() != null && !player.getKnownSpells().isBlank()) {
            sb.append("已知法术：").append(formatSkillsOrSpells(player.getKnownSpells())).append("\n");
        }
        // 技能熟练
        if (player.getSkills() != null && !player.getSkills().isBlank()) {
            sb.append("技能熟练：").append(formatSkillsOrSpells(player.getSkills())).append("\n");
        }
        // 豁免熟练
        if (player.getSavingThrows() != null && !player.getSavingThrows().isBlank()) {
            sb.append("豁免熟练：").append(formatSkillsOrSpells(player.getSavingThrows())).append("\n");
        }
        // 语言
        if (player.getLanguages() != null && !player.getLanguages().isBlank()) {
            sb.append("语言：").append(player.getLanguages()).append("\n");
        }
        // 装备背包
        if (player.getEquipment() != null && !player.getEquipment().isBlank()) {
            sb.append("装备：").append(player.getEquipment()).append("\n");
        }
        if (player.getBackpack() != null && !player.getBackpack().isBlank()) {
            sb.append("背包：").append(player.getBackpack()).append("\n");
        }
        
        return sb.toString();
    }

    // ==================== AI 调用 ====================

    private String callAiStream(List<Map<String, String>> context, SseEmitter emitter,
                                String characterId, String characterName, String characterType) {
        ProviderSettings provider = aiProviderConfig.getDefaultProvider();
        if (provider == null || !provider.isConfigured()) {
            log.info("AI API Key 未配置，DND 使用本地回复");
            String localResponse = generateLocalDndResponse(characterType, characterName);
            try {
                emitter.send(SseEmitter.event().data(
                        "{\"characterId\":\"" + characterId
                                + "\",\"characterName\":\"" + escapeJson(characterName)
                                + "\",\"characterType\":\"" + characterType
                                + "\",\"content\":\"" + escapeJson(localResponse) + "\"}"));
            } catch (IOException e) {
                log.warn("发送本地回复失败", e);
            }
            return localResponse;
        }

        try {
            String url = provider.getApiUrl();

            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", provider.getModel());
            requestBody.put("max_tokens", provider.getMaxTokens());
            requestBody.put("temperature", provider.getTemperature());
            requestBody.put("stream", true);

            List<Map<String, String>> recentContext = context.size() > MAX_CONTEXT_MESSAGES
                    ? context.subList(context.size() - MAX_CONTEXT_MESSAGES, context.size())
                    : context;
            requestBody.put("messages", recentContext);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(provider.getApiKey());

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            // 使用流式调用：逐行读取响应并实时发送 SSE 事件
            StringBuilder fullContent = new StringBuilder();

            try {
                // 创建带超时控制的 RestTemplate
                RequestCallback requestCallback = request -> {
                    request.getHeaders().putAll(headers);
                    try (OutputStreamWriter writer = new OutputStreamWriter(request.getBody())) {
                        writer.write(jsonBody);
                    }
                };

                ResponseExtractor<String> responseExtractor = response -> {
                    InputStream body = response.getBody();
                    if (body == null) return null;

                    BufferedReader reader = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8));
                    String line;

                    while ((line = reader.readLine()) != null) {
                        line = line.trim();
                        if (!line.startsWith("data:")) continue;
                        String data = line.substring(5).trim();
                        if ("[DONE]".equals(data)) break;

                        try {
                            JsonNode node = objectMapper.readTree(data);
                            JsonNode choices = node.get("choices");
                            if (choices != null && choices.size() > 0) {
                                JsonNode delta = choices.get(0).get("delta");
                                if (delta != null && delta.has("content")) {
                                    String content = delta.get("content").asText("");
                                    if (!content.isEmpty()) {
                                        fullContent.append(content);
                                        // 实时发送 SSE 事件
                                        emitter.send(SseEmitter.event().data(
                                                "{\"characterId\":\"" + characterId
                                                        + "\",\"characterName\":\"" + escapeJson(characterName)
                                                        + "\",\"characterType\":\"" + characterType
                                                        + "\",\"content\":\"" + escapeJson(content) + "\"}"));
                                    }
                                }
                            }
                        } catch (Exception e) {
                            log.debug("解析 DND SSE 数据跳过: {}", data);
                        }
                    }
                    return fullContent.toString();
                };

                String result = restTemplate.execute(url, HttpMethod.POST, requestCallback, responseExtractor);
                return result;
            } catch (Exception e) {
                log.error("DND AI 流式调用失败", e);
                return fullContent.toString().isEmpty() ? null : fullContent.toString();
            }
        } catch (Exception e) {
            log.error("DND AI 调用失败", e);
            return null;
        }
    }

    /**
     * 检查 DM 回复中是否包含 NPC 对话标记，如果有则触发 NPC 回复
     */
    private void triggerNpcResponsesIfNeeded(String dmResponse, List<AiCharacter> npcs,
                                             String sessionId, List<Map<String, String>> context,
                                             DndSession session, SseEmitter emitter) {
        // 解析 [NPC:角色名]...[/NPC] 格式
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\\[NPC:([^\\]]+)\\]([\\s\\S]*?)\\[/NPC\\]");
        java.util.regex.Matcher matcher = pattern.matcher(dmResponse);

        while (matcher.find()) {
            String npcName = matcher.group(1).trim();
            String npcDialogue = matcher.group(2).trim();

            // 查找对应的 NPC
            AiCharacter matchedNpc = npcs.stream()
                    .filter(n -> n.getName().equals(npcName))
                    .findFirst().orElse(null);

            if (matchedNpc != null && !npcDialogue.isEmpty()) {
                try {
                    // 保存 NPC 消息
                    saveDndMessage(sessionId, matchedNpc.getCharacterId(), matchedNpc.getName(), "NPC", npcDialogue, null);
                    // 发送 NPC 消息到前端
                    emitter.send(SseEmitter.event().data(
                            "{\"characterId\":\"" + matchedNpc.getCharacterId()
                                    + "\",\"characterName\":\"" + escapeJson(matchedNpc.getName())
                                    + "\",\"characterType\":\"NPC\",\"content\":\"" + escapeJson(npcDialogue) + "\"}"));
                } catch (IOException e) {
                    log.warn("发送 NPC 消息失败", e);
                }
            }
        }
    }

    // ==================== 本地回复（降级方案） ====================

    private String generateLocalDndResponse(String characterType, String characterName) {
        if ("DM".equals(characterType)) {
            return "地下城主 " + characterName + " 缓缓开口：\n\n"
                    + "你站在一座古老神殿的入口前，石柱上刻满了神秘的符文。微风吹过，带来远处隐约的战斗声...\n\n"
                    + "你要怎么做？\n"
                    + "1. 推开沉重的石门进入神殿\n"
                    + "2. 绕到侧面寻找其他入口\n"
                    + "3. 检查石柱上的符文\n"
                    + "\n*（如需完整 AI 体验，请在 application.yml 中配置 ai.api-key）*";
        }
        return characterName + " 看着你，微微点头...";
    }

    // ==================== 上下文管理 ====================

    private List<Map<String, String>> getOrCreateDndContext(String sessionId) {
        String redisKey = DND_CONTEXT_PREFIX + sessionId;
        String cached = redisTemplate.opsForValue().get(redisKey);

        if (cached != null) {
            try {
                @SuppressWarnings("unchecked")
                List<Map<String, String>> context = objectMapper.readValue(cached, List.class);
                return context;
            } catch (Exception e) {
                log.warn("解析 DND Redis 上下文失败", e);
            }
        }

        // 从 MySQL 加载
        List<DndMessage> messages = messageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
        List<Map<String, String>> context = new ArrayList<>();
        for (DndMessage msg : messages) {
            if (context.size() >= MAX_CONTEXT_MESSAGES) break;
            String role = "PLAYER".equals(msg.getCharacterType()) ? "user" : "assistant";
            String prefix = "DM".equals(msg.getCharacterType()) ? "[DM] "
                    : "NPC".equals(msg.getCharacterType()) ? "[" + msg.getCharacterName() + "] " : "";
            context.add(Map.of("role", role, "content", prefix + msg.getContent()));
        }
        return context;
    }

    private void saveContextToRedis(String sessionId, List<Map<String, String>> context) {
        try {
            List<Map<String, String>> trimmed = context.size() > MAX_CONTEXT_MESSAGES
                    ? context.subList(context.size() - MAX_CONTEXT_MESSAGES, context.size())
                    : context;
            String json = objectMapper.writeValueAsString(trimmed);
            redisTemplate.opsForValue().set(DND_CONTEXT_PREFIX + sessionId, json, 4, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("保存 DND 上下文到 Redis 失败", e);
        }
    }

    // ==================== 数据持久化 ====================

    private void saveDndMessage(String sessionId, String characterId, String characterName,
                                String characterType, String content, String username) {
        DndMessage message = DndMessage.builder()
                .sessionId(sessionId)
                .characterId(characterId)
                .characterName(characterName)
                .characterType(characterType)
                .content(content)
                .username(username)
                .createdAt(LocalDateTime.now())
                .build();
        messageRepository.save(message);
    }

    /**
     * 保存角色入场消息（公开方法，供其他服务调用）
     */
    public void saveEntranceMessage(String sessionId, DndCharacter character, String entranceStory) {
        saveDndMessage(sessionId, character.getCharacterId(), character.getName(), "NPC", entranceStory, null);
    }

    /**
     * 保存角色入场消息（AiCharacter版本）
     */
    public void saveEntranceMessage(String sessionId, AiCharacter character, String entranceStory) {
        saveDndMessage(sessionId, character.getCharacterId(), character.getName(), "NPC", entranceStory, null);
    }

    // ==================== 工具方法 ====================

    private void sendErrorAndDone(SseEmitter emitter, String error) {
        try {
            emitter.send(SseEmitter.event().data("{\"content\":\"" + escapeJson(error) + "\"}"));
            emitter.send(SseEmitter.event().data("[DONE]"));
            emitter.complete();
        } catch (IOException e) {
            emitter.completeWithError(e);
        }
    }

    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    /**
     * 构建同步通知消息（用于发送给前端）
     */
    private String buildSyncNotification(DndSyncService.SyncResult result) {
        StringBuilder sb = new StringBuilder();

        // 角色属性变化
        for (DndSyncService.SyncResult.CharacterChange change : result.getCharacterChanges()) {
            sb.append("【").append(change.getCharacterName()).append("】");
            if (change.getChanges().containsKey("hp") || change.getChanges().containsKey("currentHp")) {
                sb.append("生命值变化");
            }
            if (change.getChanges().containsKey("level")) {
                sb.append("升级到").append(change.getChanges().get("level")).append("级");
            }
            if (change.getChanges().containsKey("gold")) {
                sb.append("金币变化");
            }
            sb.append("！");
        }

        // 物品获得
        for (DndSyncService.SyncResult.ItemGain gain : result.getItemGains()) {
            sb.append(gain.getCharacterName()).append("获得了").append(gain.getItemName());
            if (gain.getQuantity() > 1) {
                sb.append(" x").append(gain.getQuantity());
            }
            sb.append("！");
        }

        // 等级提升
        for (DndSyncService.SyncResult.LevelUpInfo levelUp : result.getLevelUps()) {
            sb.append(levelUp.getCharacterName()).append("升级了！");
            sb.append(" Lv.").append(levelUp.getOldLevel()).append(" -> Lv.").append(levelUp.getNewLevel());
            if (levelUp.getHpIncrease() > 0) {
                sb.append("（生命值+").append(levelUp.getHpIncrease()).append("）");
            }
            sb.append("！");
        }

        // 状态变化
        for (DndSyncService.SyncResult.ConditionChange cc : result.getConditionChanges()) {
            String condName = DndCondition.Types.getName(cc.getConditionType());
            if ("APPLY".equals(cc.getAction())) {
                sb.append("【").append(cc.getCharacterName()).append("】获得了「")
                  .append(condName).append("」状态！");
            } else if ("REMOVE".equals(cc.getAction())) {
                sb.append("【").append(cc.getCharacterName()).append("】解除了「")
                  .append(condName).append("」状态！");
            }
        }

        return sb.toString();
    }

    // ==================== 动态角色创建解析 ====================

    /**
     * 解析 DM 响应中的 [CREATE_CHAR] 指令，创建角色并返回通知消息
     * @param dmResponse DM 的响应文本
     * @param sessionId 当前会话 ID
     * @param username 创建者用户名
     * @return 角色创建通知，如果无指令则返回 null
     */
    public String parseAndCreateCharactersFromResponse(String dmResponse, String sessionId, String username) {
        if (dmResponse == null || dmResponse.isBlank()) {
            return null;
        }

        // 匹配 [CREATE_CHAR]...[/CREATE_CHAR] 格式
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                "\\[CREATE_CHAR\\]\\s*\\{([\\s\\S]*?)\\}\\s*\\[/CREATE_CHAR\\]",
                java.util.regex.Pattern.CASE_INSENSITIVE
        );
        java.util.regex.Matcher matcher = pattern.matcher(dmResponse);

        StringBuilder createdChars = new StringBuilder();
        int createdCount = 0;

        while (matcher.find()) {
            try {
                String jsonContent = matcher.group(1);
                JsonNode charNode = objectMapper.readTree("{" + jsonContent.trim() + "}");

                DndCharacter newChar = DndCharacter.builder()
                        .characterId("char-" + UUID.randomUUID().toString().substring(0, 8))
                        .type("NPC")  // AI 创建的角色默认为 NPC
                        .sessionId(sessionId)
                        .createdBy(username)
                        .createdAt(LocalDateTime.now())
                        .name(getJsonText(charNode, "name", "神秘角色"))
                        .race(getJsonText(charNode, "race", "人类"))
                        .characterClass(getJsonText(charNode, "class", "平民"))
                        .level(getJsonInt(charNode, "level", 1))
                        .strength(getJsonInt(charNode, "strength", 10))
                        .dexterity(getJsonInt(charNode, "dexterity", 10))
                        .constitution(getJsonInt(charNode, "constitution", 10))
                        .intelligence(getJsonInt(charNode, "intelligence", 10))
                        .wisdom(getJsonInt(charNode, "wisdom", 10))
                        .charisma(getJsonInt(charNode, "charisma", 10))
                        .maxHp(getJsonInt(charNode, "maxHp", 10))
                        .currentHp(getJsonInt(charNode, "maxHp", 10))
                        .armorClass(getJsonInt(charNode, "armorClass", 10))
                        .description(getJsonText(charNode, "description", ""))
                        .equipment(getJsonText(charNode, "equipment", ""))
                        .backpack(getJsonText(charNode, "backpack", ""))
                        .systemPrompt(getJsonText(charNode, "systemPrompt", ""))
                        .build();

                characterRepository.save(newChar);
                
                // 同时保存到 ai_characters 表（新伙伴）
                AiCharacter aiChar = new AiCharacter();
                aiChar.setCharacterId(newChar.getCharacterId());
                aiChar.setName(newChar.getName());
                aiChar.setRace(newChar.getRace());
                aiChar.setCharacterClass(newChar.getCharacterClass());
                aiChar.setLevel(newChar.getLevel());
                aiChar.setStrength(newChar.getStrength());
                aiChar.setDexterity(newChar.getDexterity());
                aiChar.setConstitution(newChar.getConstitution());
                aiChar.setIntelligence(newChar.getIntelligence());
                aiChar.setWisdom(newChar.getWisdom());
                aiChar.setCharisma(newChar.getCharisma());
                aiChar.setMaxHp(newChar.getMaxHp());
                aiChar.setArmorClass(newChar.getArmorClass());
                aiChar.setSpeed(newChar.getSpeed() != null ? newChar.getSpeed() + "ft." : "30ft.");
                aiChar.setDescription(newChar.getDescription());
                aiChar.setEquipment(newChar.getEquipment());
                aiChar.setBackstory(newChar.getBackstory());
                aiChar.setSource("AI_CREATED"); // AI 创建的角色
                aiChar.setCharacterType("PARTNER"); // 默认为伙伴
                aiChar.setCreatedBy(username);
                aiChar.setCreatedAt(LocalDateTime.now());
                aiChar.setIsActive(true);
                aiCharacterRepository.save(aiChar);
                
                createdCount++;

                if (createdChars.length() > 0) {
                    createdChars.append("、");
                }
                createdChars.append(newChar.getName());
                log.info("DM 创建角色成功: {} (ID: {}), 已同步到 ai_characters", newChar.getName(), newChar.getCharacterId());

            } catch (Exception e) {
                log.warn("解析 [CREATE_CHAR] 指令失败: {}", e.getMessage());
            }
        }

        if (createdCount > 0) {
            return "【系统】DM 创建了 " + createdChars + " 加入冒险！";
        }
        return null;
    }

    /**
     * 解析 DM 响应，移除剧情指令部分，只保留叙事文本
     */
    public String cleanResponseFromCreateChars(String dmResponse) {
        if (dmResponse == null) return "";
        String cleaned = dmResponse;
        // 移除 [CREATE_CHAR]...[/CREATE_CHAR]
        cleaned = cleaned.replaceAll("(?i)\\[CREATE_CHAR\\][\\s\\S]*?\\[/CREATE_CHAR\\]", "");
        // 移除 [GIVE_ITEM]...[/GIVE_ITEM]
        cleaned = cleaned.replaceAll("(?i)\\[GIVE_ITEM\\][\\s\\S]*?\\[/GIVE_ITEM\\]", "");
        // 移除 [SYNC_CHARACTER]...[/SYNC_CHARACTER]
        cleaned = cleaned.replaceAll("(?i)\\[SYNC_CHARACTER\\][\\s\\S]*?\\[/SYNC_CHARACTER\\]", "");
        // 移除 [GAIN_FEATURE]...[/GAIN_FEATURE]
        cleaned = cleaned.replaceAll("(?i)\\[GAIN_FEATURE\\][\\s\\S]*?\\[/GAIN_FEATURE\\]", "");
        // 移除 [APPLY_CONDITION]...[/APPLY_CONDITION]
        cleaned = cleaned.replaceAll("(?i)\\[APPLY_CONDITION\\][\\s\\S]*?\\[/APPLY_CONDITION\\]", "");
        // 移除 [REMOVE_CONDITION]...[/REMOVE_CONDITION]
        cleaned = cleaned.replaceAll("(?i)\\[REMOVE_CONDITION\\][\\s\\S]*?\\[/REMOVE_CONDITION\\]", "");
        // 移除 [SET_EXHAUSTION]...[/SET_EXHAUSTION]
        cleaned = cleaned.replaceAll("(?i)\\[SET_EXHAUSTION\\][\\s\\S]*?\\[/SET_EXHAUSTION\\]", "");
        return cleaned.trim();
    }

    // ==================== 物品给予系统 ====================

    /**
     * 解析 DM 响应中的 [GIVE_ITEM] 指令，给角色添加物品
     * @param dmResponse DM 的响应文本
     * @param sessionId 当前会话 ID
     * @return 物品给予通知列表，如果无指令则返回 null
     */
    public List<String> parseAndGiveItems(String dmResponse, String sessionId) {
        if (dmResponse == null || dmResponse.isBlank()) {
            return null;
        }

        // 匹配 [GIVE_ITEM]...[/GIVE_ITEM] 格式
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                "\\[GIVE_ITEM\\]\\s*\\{([\\s\\S]*?)\\}\\s*\\[/GIVE_ITEM\\]",
                java.util.regex.Pattern.CASE_INSENSITIVE
        );
        java.util.regex.Matcher matcher = pattern.matcher(dmResponse);

        List<String> notifications = new ArrayList<>();

        while (matcher.find()) {
            try {
                String jsonContent = matcher.group(1);
                JsonNode itemNode = objectMapper.readTree("{" + jsonContent.trim() + "}");

                String targetName = getJsonText(itemNode, "to", "");
                String itemName = getJsonText(itemNode, "item", "");
                int quantity = getJsonInt(itemNode, "quantity", 1);

                if (targetName.isBlank() || itemName.isBlank()) {
                    continue;
                }

                // 在会话中查找目标角色
                List<DndCharacter> characters = characterRepository.findBySessionId(sessionId);
                Optional<DndCharacter> targetChar = characters.stream()
                        .filter(c -> targetName.contains(c.getName()) || c.getName().contains(targetName))
                        .findFirst();

                if (targetChar.isPresent()) {
                    DndCharacter character = targetChar.get();
                    String currentBackpack = character.getBackpack();
                    StringBuilder newBackpack = new StringBuilder();

                    // 处理金币特殊逻辑
                    if ("金币".equals(itemName)) {
                        long currentGold = character.getGold() != null ? character.getGold() : 0L;
                        character.setGold(currentGold + quantity);
                        characterRepository.save(character);
                        
                        // 同步到 ai_characters 表（金币）
                        syncCharacterToAi(character);
                        
                        notifications.add("【系统】" + character.getName() + " 获得了 " + quantity + " 枚金币！");
                    } else {
                        // 添加物品到背包
                        if (currentBackpack != null && !currentBackpack.isBlank()) {
                            // 检查物品是否已存在
                            List<String> items = new ArrayList<>(Arrays.asList(currentBackpack.split(",")));
                            boolean found = false;
                            for (int i = 0; i < items.size(); i++) {
                                String existing = items.get(i).trim();
                                // 检查是否有 "物品名 x数量" 格式
                                if (existing.contains(itemName)) {
                                    // 提取现有数量
                                    java.util.regex.Pattern qtyPattern = java.util.regex.Pattern.compile(
                                            "(.*?)\\s*[x×]\\s*(\\d+)$"
                                    );
                                    java.util.regex.Matcher qtyMatcher = qtyPattern.matcher(existing);
                                    if (qtyMatcher.find()) {
                                        int existingQty = Integer.parseInt(qtyMatcher.group(2));
                                        items.set(i, itemName + " x" + (existingQty + quantity));
                                    } else {
                                        items.set(i, itemName + " x" + quantity);
                                    }
                                    found = true;
                                    break;
                                }
                            }
                            if (!found) {
                                items.add(quantity > 1 ? itemName + " x" + quantity : itemName);
                            }
                            newBackpack.append(String.join(", ", items));
                        } else {
                            newBackpack.append(quantity > 1 ? itemName + " x" + quantity : itemName);
                        }

                        character.setBackpack(newBackpack.toString());
                        characterRepository.save(character);
                        
                        // 同步到 ai_characters 表
                        syncCharacterToAi(character);
                        
                        notifications.add("【系统】" + character.getName() + " 获得了 " + itemName + (quantity > 1 ? " x" + quantity : "") + "！");
                    }

                    log.info("物品给予成功: {} -> {} x{}", character.getName(), itemName, quantity);
                } else {
                    notifications.add("【系统】找不到角色 \"" + targetName + "\"，物品未发放。");
                }

            } catch (Exception e) {
                log.warn("解析 [GIVE_ITEM] 指令失败: {}", e.getMessage());
            }
        }

        return notifications.isEmpty() ? null : notifications;
    }

    private String getJsonText(JsonNode node, String field, String defaultValue) {
        JsonNode n = node.get(field);
        return (n != null && !n.isNull()) ? n.asText(defaultValue) : defaultValue;
    }

    private int getJsonInt(JsonNode node, String field, int defaultValue) {
        JsonNode n = node.get(field);
        return (n != null && !n.isNull()) ? n.asInt(defaultValue) : defaultValue;
    }

    /**
     * 同步 DndCharacter 到 AiCharacter 表
     * 使用角色名称作为关联键
     */
    private void syncCharacterToAi(DndCharacter character) {
        if (character == null || character.getName() == null) return;
        
        try {
            List<AiCharacter> existing = aiCharacterRepository.findByName(character.getName());
            if (!existing.isEmpty()) {
                AiCharacter aiChar = existing.get(0);
                // 同步所有字段
                aiChar.setEquipment(character.getEquipment());
                aiChar.setBackpack(character.getBackpack());
                aiChar.setGold(character.getGold());
                aiChar.setMaxHp(character.getMaxHp());
                aiChar.setCurrentHp(character.getCurrentHp());
                aiChar.setExperience(character.getExperience() != null ? character.getExperience().longValue() : null);
                aiChar.setArmorClass(character.getArmorClass());
                aiChar.setSpeed(character.getSpeed() != null ? character.getSpeed() + "ft." : aiChar.getSpeed());
                aiChar.setStrength(character.getStrength());
                aiChar.setDexterity(character.getDexterity());
                aiChar.setConstitution(character.getConstitution());
                aiChar.setIntelligence(character.getIntelligence());
                aiChar.setWisdom(character.getWisdom());
                aiChar.setCharisma(character.getCharisma());
                aiChar.setLevel(character.getLevel());
                aiChar.setSkills(character.getProficientSkills() != null ? character.getProficientSkills() : character.getSkills());
                aiChar.setKnownSpells(character.getKnownSpells());
                if (character.getAlignment() != null) aiChar.setAlignment(character.getAlignment());
                if (character.getDescription() != null) aiChar.setDescription(character.getDescription());
                if (character.getSystemPrompt() != null) aiChar.setPersonality(character.getSystemPrompt());
                if (character.getBackstory() != null) aiChar.setBackstory(character.getBackstory());
                if (character.getLanguages() != null) aiChar.setLanguages(character.getLanguages());
                if (character.getSavingThrowsJson() != null) aiChar.setSavingThrows(character.getSavingThrowsJson());
                if (character.getSpellcastingAbility() != null) aiChar.setSpellcastingAbility(character.getSpellcastingAbility());
                if (character.getSpellSaveDc() != null) aiChar.setSpellSaveDc(character.getSpellSaveDc());
                if (character.getSpellAttackBonus() != null) aiChar.setSpellAttackBonus(character.getSpellAttackBonus());
                if (character.getInitiativeBonus() != null) aiChar.setInitiativeBonus(character.getInitiativeBonus());
                if (character.getPassivePerception() != null) aiChar.setPassivePerception(character.getPassivePerception());
                aiChar.setUpdatedAt(LocalDateTime.now());
                aiCharacterRepository.save(aiChar);
                log.debug("已同步角色 {} 到 ai_characters（完整字段）", character.getName());
            }
        } catch (Exception e) {
            log.warn("同步角色到 ai_characters 失败: {}", e.getMessage());
        }
    }

    // ==================== 地图管理 ====================

    public List<DndMap> getMapsBySessionId(String sessionId) {
        return mapRepository.findBySessionIdOrderByCreatedAtDesc(sessionId);
    }

    public DndMap createMap(String sessionId, String name, String imageUrl, Integer width, Integer height, Integer gridSize) {
        // 先将该会话的其他地图设为非激活
        mapRepository.deactivateAllBySessionId(sessionId);

        String mapId = "map-" + UUID.randomUUID().toString().substring(0, 8);
        int gridColumns = width != null && gridSize != null && gridSize > 0 ? width / gridSize : 20;
        int gridRows = height != null && gridSize != null && gridSize > 0 ? height / gridSize : 15;

        DndMap map = DndMap.builder()
                .mapId(mapId)
                .sessionId(sessionId)
                .name(name != null && !name.isBlank() ? name : "新地图")
                .imageUrl(imageUrl)
                .width(width)
                .height(height)
                .gridSize(gridSize != null ? gridSize : 50)
                .gridColumns(gridColumns)
                .gridRows(gridRows)
                .isActive(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        return mapRepository.save(map);
    }

    public DndMap updateMap(String mapId, String name, String imageUrl, Integer width, Integer height, Integer gridSize, Boolean isActive) {
        DndMap map = mapRepository.findByMapId(mapId).orElse(null);
        if (map == null) return null;

        if (name != null) map.setName(name);
        if (imageUrl != null) map.setImageUrl(imageUrl);
        if (width != null) map.setWidth(width);
        if (height != null) map.setHeight(height);
        if (gridSize != null) {
            map.setGridSize(gridSize);
            if (map.getWidth() != null) {
                map.setGridColumns(map.getWidth() / gridSize);
            }
            if (map.getHeight() != null) {
                map.setGridRows(map.getHeight() / gridSize);
            }
        }
        if (isActive != null && isActive) {
            // 先将该会话的其他地图设为非激活
            mapRepository.deactivateAllBySessionId(map.getSessionId());
            map.setIsActive(true);
        } else if (isActive != null) {
            map.setIsActive(false);
        }
        map.setUpdatedAt(LocalDateTime.now());
        return mapRepository.save(map);
    }

    public void deleteMap(String mapId) {
        // 删除地图前先删除关联的 Token
        tokenRepository.deleteByMapId(mapId);
        mapRepository.findByMapId(mapId).ifPresent(mapRepository::delete);
    }

    public void setActiveMap(String mapId) {
        mapRepository.findByMapId(mapId).ifPresent(map -> {
            mapRepository.deactivateAllBySessionId(map.getSessionId());
            map.setIsActive(true);
            map.setUpdatedAt(LocalDateTime.now());
            mapRepository.save(map);
        });
    }

    // ==================== AI地图生成 ====================

    /**
     * AI生成地图
     * @param sessionId 会话ID
     * @param prompt 用户描述
     * @return 生成的地图
     */
    public DndMap generateMap(String sessionId, String prompt) {
        try {
            // 构建地图生成提示词
            String mapPrompt = buildMapPrompt(prompt);
            
            // 调用AI生成地图描述
            String mapDescription = callAiForMapDescription(mapPrompt);
            
            // 解析AI返回的地图信息
            MapInfo mapInfo = parseMapDescription(mapDescription);
            
            // 下载生成的地图图片
            String imageUrl = downloadMapImage(mapInfo.description);
            
            // 创建地图记录
            return createMap(
                sessionId,
                mapInfo.name,
                imageUrl,
                mapInfo.width,
                mapInfo.height,
                mapInfo.gridSize
            );
        } catch (Exception e) {
            log.error("AI生成地图失败", e);
            throw new RuntimeException("地图生成失败: " + e.getMessage());
        }
    }

    private String buildMapPrompt(String userPrompt) {
        return String.format("""
            你是一个D&D地牢地图生成专家。请根据用户的描述生成一个地牢/场景地图。

            用户描述：%s

            请生成一个详细的地图配置，要求：
            1. 地图尺寸：宽1200像素，高800像素
            2. 网格大小：50像素
            3. 地图内容要符合D&D风格的地牢场景
            4. 包含房间、走廊、门、宝箱等元素

            请以JSON格式返回地图配置，不要包含任何其他文字：
            {
                "name": "地图名称",
                "description": "地图详细描述，用于生成图片",
                "width": 1200,
                "height": 800,
                "gridSize": 50
            }
            """, userPrompt);
    }

    private String callAiForMapDescription(String prompt) throws IOException {
        // 使用配置的AI provider
        ProviderSettings settings = aiProviderConfig.getDefaultProvider();
        String apiUrl = settings.getApiUrl();
        String apiKey = settings.getApiKey();
        String model = settings.getModel();

        List<Map<String, String>> messages = List.of(
            Map.of("role", "user", "content", prompt)
        );

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", model);
        requestBody.put("messages", messages);
        requestBody.put("max_tokens", 1000);
        requestBody.put("temperature", 0.7);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + apiKey);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
        ResponseEntity<String> response = restTemplate.exchange(apiUrl, HttpMethod.POST, request, String.class);

        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode choices = root.get("choices");
            if (choices != null && choices.isArray() && choices.size() > 0) {
                JsonNode message = choices.get(0).get("message");
                if (message != null) {
                    return message.get("content").asText();
                }
            }
        }
        throw new RuntimeException("AI调用失败");
    }

    private MapInfo parseMapDescription(String description) {
        try {
            // 尝试提取JSON
            String jsonStr = extractJson(description);
            JsonNode mapData = objectMapper.readTree(jsonStr);

            MapInfo info = new MapInfo();
            info.name = mapData.has("name") ? mapData.get("name").asText() : "AI生成的地图";
            info.description = mapData.has("description") ? mapData.get("description").asText() : description;
            info.width = mapData.has("width") ? mapData.get("width").asInt() : 1200;
            info.height = mapData.has("height") ? mapData.get("height").asInt() : 800;
            info.gridSize = mapData.has("gridSize") ? mapData.get("gridSize").asInt() : 50;

            return info;
        } catch (Exception e) {
            // 如果解析失败，使用默认值
            MapInfo info = new MapInfo();
            info.name = "地牢探索";
            info.description = description;
            info.width = 1200;
            info.height = 800;
            info.gridSize = 50;
            return info;
        }
    }

    private String extractJson(String text) {
        // 尝试找到JSON块
        int start = text.indexOf("{");
        int end = text.lastIndexOf("}");
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1);
        }
        // 如果没有JSON，创建一个默认的
        return "{\"name\":\"地图\",\"description\":\"" + text.replace("\"", "\\\"") + "\",\"width\":1200,\"height\":800,\"gridSize\":50}";
    }

    private String downloadMapImage(String description) {
        // 构建地图生成的 SD 提示词
        String positivePrompt = buildSdMapPrompt(description);
        String negativePrompt = "blurry, low quality, distorted, deformed, ugly, watermark, text, signature";
        
        log.info("开始生成地图图片，描述: {}", description);
        String imageUrl = sdWebUiConfig.generateImage(positivePrompt, negativePrompt);
        log.info("地图图片生成完成: {}", imageUrl);
        return imageUrl;
    }
    
    private String buildSdMapPrompt(String description) {
        // 构建适合 SD 的地图提示词
        return String.format("""
            detailed dungeon map, top-down view, fantasy RPG style, grid paper background,
            stone walls, wooden doors, treasure chests, treasure piles, traps marked,
            corridors connecting rooms, dark atmosphere, hand-drawn map style,
            %s, medieval fantasy, black ink on parchment
            """, description);
    }

    @Data
    private static class MapInfo {
        String name;
        String description;
        int width;
        int height;
        int gridSize;
    }

    // ==================== Token管理 ====================

    public List<DndToken> getTokensByMapId(String mapId) {
        return tokenRepository.findByMapIdOrderByCreatedAtAsc(mapId);
    }

    public DndToken createToken(String mapId, String characterId, String name, String imageUrl,
                               Integer x, Integer y, Integer size, String color, Boolean isNpc) {
        String tokenId = "token-" + UUID.randomUUID().toString().substring(0, 8);
        DndToken token = DndToken.builder()
                .tokenId(tokenId)
                .mapId(mapId)
                .characterId(characterId)
                .name(name != null && !name.isBlank() ? name : "Token")
                .imageUrl(imageUrl)
                .x(x != null ? x : 0)
                .y(y != null ? y : 0)
                .size(size != null ? size : 2)
                .color(color != null ? color : "#3B82F6")
                .visible(true)
                .isNpc(isNpc != null ? isNpc : false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        return tokenRepository.save(token);
    }

    public DndToken updateToken(String tokenId, Integer x, Integer y, Integer size, String color,
                                Boolean visible, Integer hp, Integer maxHp) {
        DndToken token = tokenRepository.findByTokenId(tokenId).orElse(null);
        if (token == null) return null;

        if (x != null) token.setX(x);
        if (y != null) token.setY(y);
        if (size != null) token.setSize(size);
        if (color != null) token.setColor(color);
        if (visible != null) token.setVisible(visible);
        if (hp != null) token.setHp(hp);
        if (maxHp != null) token.setMaxHp(maxHp);
        token.setUpdatedAt(LocalDateTime.now());
        return tokenRepository.save(token);
    }

    public void deleteToken(String tokenId) {
        tokenRepository.findByTokenId(tokenId).ifPresent(tokenRepository::delete);
    }
}

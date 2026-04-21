package com.fengling.remote.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fengling.remote.entity.*;
import com.fengling.remote.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * DND AI与系统同步服务
 * 
 * 负责双向同步：
 * 1. AI -> 系统：解析AI响应中的指令，更新角色属性/物品/等级等
 * 2. 系统 -> AI：在系统提示词中包含角色状态变化
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DndSyncService {

    private final DndCharacterRepository characterRepository;
    private final DndCharacterItemRepository characterItemRepository;
    private final DndCharacterFeatureRepository characterFeatureRepository;
    private final DndItemRepository itemRepository;
    private final DndSyncLogRepository syncLogRepository;
    private final DndSessionRepository sessionRepository;
    private final CharacterRelationRepository characterRelationRepository;
    private final ObjectMapper objectMapper;
    private final DndConditionService conditionService;
    private final ImpressionService impressionService;
    private final DndRollService dndRollService;
    private final EmotionalCharacterService emotionalCharacterService;
    private final SseSessionManager sseSessionManager;

    // ==================== AI -> 系统同步 ====================

    /**
     * 解析AI响应中的同步指令并应用变更
     * 指令格式：[SYNC_CHARACTER]...[/SYNC_CHARACTER]
     */
    @Transactional
    public SyncResult parseAndApplySync(String aiResponse, String sessionId, String username) {
        SyncResult result = new SyncResult();
        
        // 1. 解析角色变更（包括技能、法术等）
        parseCharacterSync(aiResponse, sessionId, username, result);
        
        // 2. 解析物品给予
        parseItemGains(aiResponse, sessionId, username, result);
        
        // 3. 解析等级提升
        parseLevelUp(aiResponse, sessionId, username, result);
        
        // 4. 解析特性获得
        parseFeatureGains(aiResponse, sessionId, username, result);
        
        // 5. 解析技能获得
        parseSkillGains(aiResponse, sessionId, username, result);
        
        // 6. 解析法术获得
        parseSpellGains(aiResponse, sessionId, username, result);

        // 7. 解析状态应用（APPLY_CONDITION）
        parseConditionApply(aiResponse, sessionId, username, result);

        // 8. 解析状态移除（REMOVE_CONDITION）
        parseConditionRemove(aiResponse, sessionId, username, result);

        // 9. 解析印象值更新（UPDATE_IMPRESSION）
        parseImpressionUpdate(aiResponse, sessionId, username, result);

        // 10. 解析骰子检定（ROLL）
        parseRoll(aiResponse, sessionId, username, result);

        // 11. 解析NPC表白（PROPOSAL）
        parseProposal(aiResponse, sessionId, username, result);

        // 12. 解析创建NPC（CREATE_CHAR）
        parseCreateCharacter(aiResponse, sessionId, username, result);

        // 13. 通过SSE广播同步结果到前端
        broadcastSyncResult(sessionId, result);

        return result;
    }

    /**
     * 通过SSE广播同步结果到前端
     */
    private void broadcastSyncResult(String sessionId, SyncResult result) {
        try {
            // 广播角色变更
            for (SyncResult.CharacterChange change : result.getCharacterChanges()) {
                Map<String, Object> attributes = new HashMap<>();
                if (change.getChanges() != null) {
                    attributes.putAll(change.getChanges());
                }
                sseSessionManager.sendAttributeUpdate(sessionId, change.getCharacterId(), attributes);
            }

            // 广播状态效果变更
            for (SyncResult.ConditionChange condition : result.getConditionChanges()) {
                sseSessionManager.sendConditionNotification(sessionId,
                        condition.getCharacterName(),
                        condition.getAction(),
                        condition.getConditionType(),
                        condition.getDescription());
            }

            // 广播物品变更
            for (SyncResult.ItemChange item : result.getItemChanges()) {
                Map<String, Object> itemData = new HashMap<>();
                itemData.put("action", item.getAction());
                itemData.put("itemName", item.getItemName());
                itemData.put("quantity", item.getQuantity());
                itemData.put("description", item.getDescription());
                sseSessionManager.sendEvent(sessionId, "ITEM_UPDATE", itemData);
            }

            log.debug("SSE广播完成: sessionId={}, 角色变更={}, 状态变更={}, 物品变更={}",
                    sessionId, result.getCharacterChanges().size(),
                    result.getConditionChanges().size(), result.getItemChanges().size());
        } catch (Exception e) {
            log.warn("SSE广播失败: sessionId={}, error={}", sessionId, e.getMessage());
        }
    }

    // ==================== AI -> 系统：状态同步 ====================

    /**
     * 解析 [APPLY_CONDITION] 指令
     * 格式：[APPLY_CONDITION]
     * {
     *   "characterName": "角色名",
     *   "conditionType": "POISONED",
     *   "durationRounds": 5,
     *   "level": 1,
     *   "sourceName": "毒蛇咬伤",
     *   "description": "被毒蛇咬伤中毒"
     * }
     * [/APPLY_CONDITION]
     */
    private void parseConditionApply(String response, String sessionId, String username, SyncResult result) {
        String pattern = "\\[APPLY_CONDITION\\](.*?)\\[/APPLY_CONDITION\\]";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern,
                java.util.regex.Pattern.DOTALL).matcher(response);

        while (matcher.find()) {
            try {
                String jsonStr = matcher.group(1).trim();
                Map<String, Object> condData = objectMapper.readValue(jsonStr, Map.class);

                String characterName = (String) condData.get("characterName");
                String conditionType = (String) condData.get("conditionType");
                Integer durationRounds = condData.get("durationRounds") != null
                        ? ((Number) condData.get("durationRounds")).intValue() : -1;
                Integer level = condData.get("level") != null
                        ? ((Number) condData.get("level")).intValue() : 1;
                String sourceName = (String) condData.getOrDefault("sourceName", "DM");
                String description = (String) condData.getOrDefault("description",
                        DndCondition.Types.getDescription(conditionType));

                if (characterName != null && conditionType != null) {
                    DndCharacter character = findCharacter(characterName, sessionId);
                    if (character != null) {
                        DndCondition cond = conditionService.addCondition(
                                sessionId, character.getCharacterId(), character.getName(),
                                conditionType, sourceName, null, durationRounds, level, description);

                        logSync("AI_TO_SYSTEM", "CONDITION", String.valueOf(cond.getId()),
                                "APPLY", "conditionType", "", conditionType,
                                "AI剧情施加", sessionId, username);

                        result.addConditionChange(character.getCharacterId(), characterName,
                                "APPLY", conditionType, description);
                        log.info("AI为角色 {} 施加状态: {}", characterName, conditionType);
                    }
                }
            } catch (JsonProcessingException e) {
                log.warn("解析APPLY_CONDITION指令失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 解析 [REMOVE_CONDITION] 指令
     * 格式：[REMOVE_CONDITION]
     * {
     *   "characterName": "角色名",
     *   "conditionType": "POISONED"
     * }
     * [/REMOVE_CONDITION]
     */
    private void parseConditionRemove(String response, String sessionId, String username, SyncResult result) {
        String pattern = "\\[REMOVE_CONDITION\\](.*?)\\[/REMOVE_CONDITION\\]";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern,
                java.util.regex.Pattern.DOTALL).matcher(response);

        while (matcher.find()) {
            try {
                String jsonStr = matcher.group(1).trim();
                Map<String, Object> condData = objectMapper.readValue(jsonStr, Map.class);

                String characterName = (String) condData.get("characterName");
                String conditionType = (String) condData.get("conditionType");

                if (characterName != null && conditionType != null) {
                    DndCharacter character = findCharacter(characterName, sessionId);
                    if (character != null) {
                        conditionService.removeCondition(sessionId, character.getCharacterId(), conditionType);

                        logSync("AI_TO_SYSTEM", "CONDITION", character.getCharacterId(),
                                "REMOVE", "conditionType", conditionType, "",
                                "AI剧情移除", sessionId, username);

                        result.addConditionChange(character.getCharacterId(), characterName,
                                "REMOVE", conditionType, null);
                        log.info("AI为角色 {} 移除状态: {}", characterName, conditionType);
                    }
                }
            } catch (JsonProcessingException e) {
                log.warn("解析REMOVE_CONDITION指令失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 解析 [SET_EXHAUSTION] 指令
     * 格式：[SET_EXHAUSTION]
     * {
     *   "characterName": "角色名",
     *   "level": 3
     * }
     * [/SET_EXHAUSTION]
     */
    private void parseExhaustionSet(String response, String sessionId, String username, SyncResult result) {
        String pattern = "\\[SET_EXHAUSTION\\](.*?)\\[/SET_EXHAUSTION\\]";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern,
                java.util.regex.Pattern.DOTALL).matcher(response);

        while (matcher.find()) {
            try {
                String jsonStr = matcher.group(1).trim();
                Map<String, Object> data = objectMapper.readValue(jsonStr, Map.class);

                String characterName = (String) data.get("characterName");
                Integer level = data.get("level") != null
                        ? ((Number) data.get("level")).intValue() : 1;

                if (characterName != null) {
                    DndCharacter character = findCharacter(characterName, sessionId);
                    if (character != null) {
                        conditionService.applyExhaustionLevel(sessionId, character.getCharacterId(),
                                character.getName(), level);

                        result.addConditionChange(character.getCharacterId(), characterName,
                                "SET_EXHAUSTION", "EXHAUSTION_" + level,
                                "力竭" + level + "级：" + DndCondition.Types.getExhaustionEffect(level));
                        log.info("AI设置角色 {} 力竭等级: {}", characterName, level);
                    }
                }
            } catch (JsonProcessingException e) {
                log.warn("解析SET_EXHAUSTION指令失败: {}", e.getMessage());
            }
        }
    }

    private DndCharacter findCharacter(String name, String sessionId) {
        List<DndCharacter> chars = characterRepository.findAll().stream()
                .filter(c -> c.getName().equals(name))
                .filter(c -> c.getSessionId() == null || c.getSessionId().equals(sessionId))
                .toList();
        return chars.isEmpty() ? null : chars.get(0);
    }

    /**
     * 解析角色属性变更
     */
    private void parseCharacterSync(String response, String sessionId, String username, SyncResult result) {
        // 匹配 [SYNC_CHARACTER] 或 [SYNC] 指令
        String pattern = "\\[SYNC_CHARACTER\\](.*?)\\[/SYNC_CHARACTER\\]";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.DOTALL)
                .matcher(response);
        
        if (!matcher.find()) {
            // 也尝试 [SYNC] 格式
            pattern = "\\[SYNC\\](.*?)\\[/SYNC\\]";
            matcher = java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.DOTALL).matcher(response);
        }
        
        if (!matcher.find()) {
            // 也尝试 [UPDATE_CHAR] 格式
            pattern = "\\[UPDATE_CHAR\\](.*?)\\[/UPDATE_CHAR\\]";
            matcher = java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.DOTALL).matcher(response);
        }
        
        while (matcher.find()) {
            try {
                String jsonStr = matcher.group(1).trim();
                Map<String, Object> syncData = objectMapper.readValue(jsonStr, Map.class);
                
                String characterName = (String) syncData.get("characterName");
                Map<String, Object> changes = (Map<String, Object>) syncData.get("changes");
                String reason = (String) syncData.getOrDefault("reason", "剧情发展");
                
                if (characterName != null && changes != null) {
                    applyCharacterChanges(characterName, changes, reason, sessionId, username, result);
                }
            } catch (JsonProcessingException e) {
                log.warn("解析SYNC指令失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 应用角色变更
     */
    @Transactional
    public void applyCharacterChanges(String characterName, Map<String, Object> changes, 
                                       String reason, String sessionId, String username, 
                                       SyncResult result) {
        // 查找角色
        List<DndCharacter> chars = characterRepository.findAll().stream()
                .filter(c -> c.getName().equals(characterName))
                .filter(c -> c.getSessionId() == null || c.getSessionId().equals(sessionId))
                .toList();
        
        if (chars.isEmpty()) {
            log.info("未找到角色: {}", characterName);
            return;
        }
        
        DndCharacter character = chars.get(0);
        
        // 应用变更
        for (Map.Entry<String, Object> entry : changes.entrySet()) {
            String field = entry.getKey();
            Object value = entry.getValue();
            
            Object oldValue = getCharacterField(character, field);
            applyCharacterField(character, field, value);
            
            // 记录同步日志
            logSync("AI_TO_SYSTEM", "CHARACTER", character.getCharacterId(), 
                   "UPDATE", field, String.valueOf(oldValue), String.valueOf(value), 
                   reason, sessionId, username);
        }
        
        characterRepository.save(character);
        
        result.addChange(character.getCharacterId(), characterName, changes);
        log.info("角色 {} 变更已同步: {}", characterName, changes);
    }

    private Object getCharacterField(DndCharacter c, String field) {
        return switch (field) {
            case "hp", "currentHp" -> c.getCurrentHp();
            case "maxHp" -> c.getMaxHp();
            case "level" -> c.getLevel();
            case "experience", "xp" -> c.getExperience();
            case "gold" -> c.getGold();
            case "strength", "str" -> c.getStrength();
            case "dexterity", "dex" -> c.getDexterity();
            case "constitution", "con" -> c.getConstitution();
            case "intelligence", "int" -> c.getIntelligence();
            case "wisdom", "wis" -> c.getWisdom();
            case "charisma", "cha" -> c.getCharisma();
            case "armorClass", "ac" -> c.getArmorClass();
            case "speed" -> c.getSpeed();
            case "skills" -> c.getSkills();
            case "proficientSkills" -> c.getProficientSkills();
            case "knownSpells", "spells" -> c.getKnownSpells();
            case "backpack" -> c.getBackpack();
            case "equipment" -> c.getEquipment();
            case "alignment" -> c.getAlignment();
            case "description", "appearance" -> c.getDescription();
            case "personality", "systemPrompt" -> c.getSystemPrompt();
            case "backstory" -> c.getBackstory();
            case "languages" -> c.getLanguages();
            case "savingThrows", "savingThrowsJson" -> c.getSavingThrowsJson();
            case "spellcastingAbility" -> c.getSpellcastingAbility();
            case "spellSaveDc" -> c.getSpellSaveDc();
            case "spellAttackBonus" -> c.getSpellAttackBonus();
            case "initiativeBonus" -> c.getInitiativeBonus();
            case "passivePerception" -> c.getPassivePerception();
            case "tempHp" -> c.getTempHp();
            case "inspiration" -> c.getInspiration();
            case "exhaustionLevel" -> c.getExhaustionLevel();
            default -> null;
        };
    }

    private void applyCharacterField(DndCharacter c, String field, Object value) {
        switch (field) {
            case "hp", "currentHp" -> {
                if (value instanceof Number) {
                    c.setCurrentHp(((Number) value).intValue());
                }
            }
            case "maxHp" -> {
                if (value instanceof Number) {
                    c.setMaxHp(((Number) value).intValue());
                }
            }
            case "level" -> {
                if (value instanceof Number) {
                    c.setLevel(((Number) value).intValue());
                }
            }
            case "experience", "xp" -> {
                if (value instanceof Number) {
                    c.setExperience(((Number) value).intValue());
                }
            }
            case "gold" -> {
                if (value instanceof Number) {
                    c.setGold(((Number) value).longValue());
                }
            }
            case "strength", "str" -> {
                if (value instanceof Number) {
                    c.setStrength(((Number) value).intValue());
                }
            }
            case "dexterity", "dex" -> {
                if (value instanceof Number) {
                    c.setDexterity(((Number) value).intValue());
                }
            }
            case "constitution", "con" -> {
                if (value instanceof Number) {
                    c.setConstitution(((Number) value).intValue());
                }
            }
            case "intelligence", "int" -> {
                if (value instanceof Number) {
                    c.setIntelligence(((Number) value).intValue());
                }
            }
            case "wisdom", "wis" -> {
                if (value instanceof Number) {
                    c.setWisdom(((Number) value).intValue());
                }
            }
            case "charisma", "cha" -> {
                if (value instanceof Number) {
                    c.setCharisma(((Number) value).intValue());
                }
            }
            case "armorClass", "ac" -> {
                if (value instanceof Number) {
                    c.setArmorClass(((Number) value).intValue());
                }
            }
            case "speed" -> {
                c.setSpeed(value != null ? value.toString() : null);
            }
            case "skills" -> {
                if (value instanceof String) {
                    c.setSkills((String) value);
                } else if (value instanceof List) {
                    try {
                        c.setSkills(objectMapper.writeValueAsString(value));
                    } catch (Exception e) {}
                }
            }
            case "knownSpells", "spells" -> {
                if (value instanceof String) {
                    c.setKnownSpells((String) value);
                } else if (value instanceof List) {
                    try {
                        c.setKnownSpells(objectMapper.writeValueAsString(value));
                    } catch (Exception e) {}
                }
            }
            case "backpack" -> {
                if (value instanceof String) {
                    c.setBackpack((String) value);
                } else if (value instanceof List) {
                    try {
                        c.setBackpack(objectMapper.writeValueAsString(value));
                    } catch (Exception e) {}
                }
            }
            case "equipment" -> {
                if (value instanceof String) {
                    c.setEquipment((String) value);
                } else if (value instanceof List) {
                    try {
                        c.setEquipment(objectMapper.writeValueAsString(value));
                    } catch (Exception e) {}
                }
            }
            case "alignment" -> {
                if (value instanceof String) c.setAlignment((String) value);
            }
            case "description", "appearance" -> {
                if (value instanceof String) c.setDescription((String) value);
            }
            case "personality", "systemPrompt" -> {
                if (value instanceof String) c.setSystemPrompt((String) value);
            }
            case "backstory" -> {
                if (value instanceof String) c.setBackstory((String) value);
            }
            case "languages" -> {
                if (value instanceof String) {
                    c.setLanguages((String) value);
                } else if (value instanceof List) {
                    try {
                        c.setLanguages(String.join(",", ((List<?>) value).stream().map(Object::toString).toList()));
                    } catch (Exception e) {}
                }
            }
            case "savingThrows", "savingThrowsJson" -> {
                if (value instanceof String) {
                    c.setSavingThrowsJson((String) value);
                } else if (value instanceof List || value instanceof Map) {
                    try {
                        c.setSavingThrowsJson(objectMapper.writeValueAsString(value));
                    } catch (Exception e) {}
                }
            }
            case "proficientSkills" -> {
                if (value instanceof String) {
                    c.setProficientSkills((String) value);
                } else if (value instanceof List) {
                    try {
                        c.setProficientSkills(String.join(",", ((List<?>) value).stream().map(Object::toString).toList()));
                    } catch (Exception e) {}
                }
            }
            case "spellcastingAbility" -> {
                if (value instanceof String) c.setSpellcastingAbility((String) value);
            }
            case "spellSaveDc" -> {
                if (value instanceof Number) c.setSpellSaveDc(((Number) value).intValue());
            }
            case "spellAttackBonus" -> {
                if (value instanceof Number) c.setSpellAttackBonus(((Number) value).intValue());
            }
            case "initiativeBonus" -> {
                if (value instanceof Number) c.setInitiativeBonus(((Number) value).intValue());
            }
            case "passivePerception" -> {
                if (value instanceof Number) c.setPassivePerception(((Number) value).intValue());
            }
            case "tempHp" -> {
                if (value instanceof Number) c.setTempHp(((Number) value).intValue());
            }
            case "inspiration" -> {
                if (value instanceof Boolean) c.setInspiration((Boolean) value);
                else if (value instanceof Number) c.setInspiration(((Number) value).intValue() != 0);
            }
            case "exhaustionLevel" -> {
                if (value instanceof Number) c.setExhaustionLevel(((Number) value).intValue());
            }
            default -> {}
        }
    }

    /**
     * 解析物品获得指令
     * 格式：[GIVE_ITEM]...[/GIVE_ITEM]
     */
    private void parseItemGains(String response, String sessionId, String username, SyncResult result) {
        String pattern = "\\[GIVE_ITEM\\](.*?)\\[/GIVE_ITEM\\]";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.DOTALL)
                .matcher(response);
        
        while (matcher.find()) {
            try {
                String jsonStr = matcher.group(1).trim();
                Map<String, Object> itemData = objectMapper.readValue(jsonStr, Map.class);
                
                String to = (String) itemData.get("to");
                String itemName = (String) itemData.get("item");
                Integer quantity = itemData.get("quantity") != null ? 
                        ((Number) itemData.get("quantity")).intValue() : 1;
                
                if (to != null && itemName != null) {
                    giveItemToCharacter(to, itemName, quantity, sessionId, username, result);
                }
            } catch (JsonProcessingException e) {
                log.warn("解析GIVE_ITEM指令失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 给予物品
     */
    @Transactional
    public void giveItemToCharacter(String characterName, String itemName, int quantity,
                                      String sessionId, String username, SyncResult result) {
        // 查找角色
        List<DndCharacter> chars = characterRepository.findAll().stream()
                .filter(c -> c.getName().equals(characterName))
                .filter(c -> c.getSessionId() == null || c.getSessionId().equals(sessionId))
                .toList();
        
        if (chars.isEmpty()) {
            log.info("未找到角色给予物品: {}", characterName);
            return;
        }
        
        DndCharacter character = chars.get(0);
        
        // 查找或创建物品
        DndItem item = itemRepository.findByItemId(itemName.toLowerCase().replace(" ", "_"))
                .orElse(null);
        
        if (item == null) {
            // 创建自定义物品
            item = DndItem.builder()
                    .itemId("custom_" + UUID.randomUUID().toString().substring(0, 8))
                    .name(itemName)
                    .type("OTHER")
                    .rarity("COMMON")
                    .build();
            item = itemRepository.save(item);
        }
        
        // 检查是否已拥有
        Optional<DndCharacterItem> existing = characterItemRepository
                .findByCharacterIdAndItemId(character.getCharacterId(), item.getItemId());
        
        if (existing.isPresent()) {
            // 增加数量
            DndCharacterItem ci = existing.get();
            ci.setQuantity(ci.getQuantity() + quantity);
            characterItemRepository.save(ci);
        } else {
            // 新增物品
            DndCharacterItem ci = DndCharacterItem.builder()
                    .characterId(character.getCharacterId())
                    .itemId(item.getItemId())
                    .quantity(quantity)
                    .isMagical(item.getIsMagical())
                    .build();
            characterItemRepository.save(ci);
        }
        
        // 更新角色携带重量
        if (item.getWeight() != null) {
            updateCarryWeight(character.getCharacterId());
        }
        
        result.addItem(itemName, quantity, character.getCharacterId(), characterName);
        log.info("给予 {} x{} 给角色 {}", itemName, quantity, characterName);
    }

    private void updateCarryWeight(String characterId) {
        List<DndCharacterItem> items = characterItemRepository.findByCharacterId(characterId);
        final double totalWeight;
        {
            double tempWeight = 0;
            for (DndCharacterItem ci : items) {
                DndItem item = itemRepository.findByItemId(ci.getItemId()).orElse(null);
                if (item != null && item.getWeight() != null) {
                    tempWeight += item.getWeight().doubleValue() * ci.getQuantity();
                }
            }
            totalWeight = tempWeight;
        }
        
        characterRepository.findByCharacterId(characterId).ifPresent(c -> {
            c.setCurrentWeight(java.math.BigDecimal.valueOf(totalWeight));
            // 计算负重上限 (STR * 15)
            if (c.getStrength() != null) {
                c.setCarryCapacity(c.getStrength() * 15);
            }
            characterRepository.save(c);
        });
    }

    /**
     * 解析等级提升
     */
    private void parseLevelUp(String response, String sessionId, String username, SyncResult result) {
        // 匹配升级相关描述
        if (response.contains("升级") || response.contains("升到") || 
            response.contains("level up") || response.contains("升级到")) {
            
            // 查找玩家角色
            List<DndCharacter> playerChars = characterRepository.findBySessionId(sessionId).stream()
                    .filter(c -> "PLAYER".equals(c.getType()))
                    .toList();
            
            if (!playerChars.isEmpty()) {
                DndCharacter player = playerChars.get(0);
                
                // 尝试从上下文中提取新等级
                java.util.regex.Pattern levelPattern = 
                        java.util.regex.Pattern.compile("(?:升到|达到|第|level\\s*)(\\d+)");
                java.util.regex.Matcher m = levelPattern.matcher(response);
                
                if (m.find()) {
                    int newLevel = Integer.parseInt(m.group(1));
                    if (player.getLevel() == null || newLevel > player.getLevel()) {
                        int oldLevel = player.getLevel() != null ? player.getLevel() : 1;
                        applyLevelUp(player, oldLevel, newLevel, sessionId, username, result);
                    }
                }
            }
        }
    }

    /**
     * 应用等级提升
     */
    @Transactional
    public void applyLevelUp(DndCharacter character, int oldLevel, int newLevel,
                              String sessionId, String username, SyncResult result) {
        // 计算HP增加
        int conMod = calculateModifier(character.getConstitution());
        int hpIncrease = 0;
        String hitDice = getHitDice(character.getCharacterClass());
        
        // 模拟HP增加 (实际应根据生命骰计算)
        for (int i = oldLevel + 1; i <= newLevel; i++) {
            hpIncrease += (int) (Math.random() * 6 + 1) + conMod; // 简化计算
        }
        
        if (character.getMaxHp() != null) {
            character.setMaxHp(character.getMaxHp() + hpIncrease);
        }
        if (character.getCurrentHp() != null) {
            character.setCurrentHp(character.getCurrentHp() + hpIncrease);
        }
        
        // 更新熟练加值
        character.setProficiencyBonus(calculateProficiencyBonus(newLevel));
        
        // 更新经验值（按等级阈值）
        character.setExperience(getXpForLevel(newLevel - 1));
        character.setLevel(newLevel);
        
        characterRepository.save(character);
        
        // 记录等级历史
        logSync("AI_TO_SYSTEM", "CHARACTER", character.getCharacterId(),
               "LEVEL_UP", "level", String.valueOf(oldLevel), String.valueOf(newLevel),
               "剧情升级", sessionId, username);
        
        result.addLevelUp(character.getCharacterId(), character.getName(), oldLevel, newLevel, hpIncrease);
        log.info("角色 {} 升级: {} -> {}", character.getName(), oldLevel, newLevel);
    }

    /**
     * 解析特性获得
     */
    private void parseFeatureGains(String response, String sessionId, String username, SyncResult result) {
        // 匹配 [GAIN_FEATURE] 指令
        String pattern = "\\[GAIN_FEATURE\\](.*?)\\[/GAIN_FEATURE\\]";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.DOTALL)
                .matcher(response);
        
        while (matcher.find()) {
            try {
                String jsonStr = matcher.group(1).trim();
                Map<String, Object> featureData = objectMapper.readValue(jsonStr, Map.class);
                
                String characterName = (String) featureData.get("characterName");
                String featureName = (String) featureData.get("featureName");
                String featureDesc = (String) featureData.getOrDefault("featureDesc", "");
                String sourceClass = (String) featureData.getOrDefault("sourceClass", "");
                Integer sourceLevel = featureData.get("sourceLevel") != null ?
                        ((Number) featureData.get("sourceLevel")).intValue() : null;
                
                if (characterName != null && featureName != null) {
                    giveFeatureToCharacter(characterName, featureName, featureDesc,
                            "CLASS_FEATURE", sourceClass, sourceLevel, sessionId, username);
                }
            } catch (JsonProcessingException e) {
                log.warn("解析GAIN_FEATURE指令失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 给予特性
     */
    @Transactional
    public void giveFeatureToCharacter(String characterName, String featureName, String featureDesc,
                                         String featureType, String sourceClass, Integer sourceLevel,
                                         String sessionId, String username) {
        List<DndCharacter> chars = characterRepository.findAll().stream()
                .filter(c -> c.getName().equals(characterName))
                .filter(c -> c.getSessionId() == null || c.getSessionId().equals(sessionId))
                .toList();
        
        if (chars.isEmpty()) return;
        
        DndCharacter character = chars.get(0);
        
        DndCharacterFeature feature = DndCharacterFeature.builder()
                .characterId(character.getCharacterId())
                .featureName(featureName)
                .featureDesc(featureDesc)
                .featureType(featureType)
                .sourceClass(sourceClass)
                .sourceLevel(sourceLevel)
                .sessionId(sessionId)
                .build();
        
        characterFeatureRepository.save(feature);
        
        logSync("AI_TO_SYSTEM", "CHARACTER", character.getCharacterId(),
               "GAIN_FEATURE", "feature", "", featureName,
               "剧情中获得", sessionId, username);
        
        log.info("角色 {} 获得特性: {}", characterName, featureName);
    }

    /**
     * 解析技能获得指令
     * 格式：[GAIN_SKILL]...[/GAIN_SKILL]
     */
    private void parseSkillGains(String response, String sessionId, String username, SyncResult result) {
        String pattern = "\\[GAIN_SKILL\\](.*?)\\[/GAIN_SKILL\\]";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.DOTALL)
                .matcher(response);
        
        while (matcher.find()) {
            try {
                String jsonStr = matcher.group(1).trim();
                Map<String, Object> skillData = objectMapper.readValue(jsonStr, Map.class);
                
                String characterName = (String) skillData.get("characterName");
                String skillName = (String) skillData.get("skillName");
                
                if (characterName != null && skillName != null) {
                    addSkillToCharacter(characterName, skillName, sessionId, username);
                }
            } catch (JsonProcessingException e) {
                log.warn("解析GAIN_SKILL指令失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 添加技能到角色
     */
    @Transactional
    public void addSkillToCharacter(String characterName, String skillName, String sessionId, String username) {
        List<DndCharacter> chars = characterRepository.findAll().stream()
                .filter(c -> c.getName().equals(characterName))
                .filter(c -> c.getSessionId() == null || c.getSessionId().equals(sessionId))
                .toList();
        
        if (chars.isEmpty()) return;
        
        DndCharacter character = chars.get(0);
        
        // 解析现有技能列表
        List<String> skills = new ArrayList<>();
        if (character.getSkills() != null && !character.getSkills().isBlank()) {
            try {
                if (character.getSkills().trim().startsWith("[")) {
                    skills = objectMapper.readValue(character.getSkills(), List.class);
                } else {
                    // 逗号分隔格式
                    for (String s : character.getSkills().split("[,，、]")) {
                        if (!s.trim().isEmpty()) skills.add(s.trim());
                    }
                }
            } catch (Exception e) {}
        }
        
        // 添加新技能
        if (!skills.contains(skillName)) {
            skills.add(skillName);
            try {
                character.setSkills(objectMapper.writeValueAsString(skills));
                characterRepository.save(character);
                
                logSync("AI_TO_SYSTEM", "CHARACTER", character.getCharacterId(),
                       "GAIN_SKILL", "skill", "", skillName,
                       "剧情中获得", sessionId, username);
                
                log.info("角色 {} 获得技能: {}", characterName, skillName);
            } catch (Exception e) {
                log.warn("保存技能失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 解析法术获得指令
     * 格式：[GAIN_SPELL]...[/GAIN_SPELL]
     */
    private void parseSpellGains(String response, String sessionId, String username, SyncResult result) {
        String pattern = "\\[GAIN_SPELL\\](.*?)\\[/GAIN_SPELL\\]";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.DOTALL)
                .matcher(response);
        
        while (matcher.find()) {
            try {
                String jsonStr = matcher.group(1).trim();
                Map<String, Object> spellData = objectMapper.readValue(jsonStr, Map.class);
                
                String characterName = (String) spellData.get("characterName");
                String spellName = (String) spellData.get("spellName");
                
                if (characterName != null && spellName != null) {
                    addSpellToCharacter(characterName, spellName, sessionId, username);
                }
            } catch (JsonProcessingException e) {
                log.warn("解析GAIN_SPELL指令失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 添加法术到角色
     */
    @Transactional
    public void addSpellToCharacter(String characterName, String spellName, String sessionId, String username) {
        List<DndCharacter> chars = characterRepository.findAll().stream()
                .filter(c -> c.getName().equals(characterName))
                .filter(c -> c.getSessionId() == null || c.getSessionId().equals(sessionId))
                .toList();
        
        if (chars.isEmpty()) return;
        
        DndCharacter character = chars.get(0);
        
        // 解析现有法术列表
        List<String> spells = new ArrayList<>();
        if (character.getKnownSpells() != null && !character.getKnownSpells().isBlank()) {
            try {
                if (character.getKnownSpells().trim().startsWith("[")) {
                    spells = objectMapper.readValue(character.getKnownSpells(), List.class);
                } else {
                    // 逗号分隔格式
                    for (String s : character.getKnownSpells().split("[,，、]")) {
                        if (!s.trim().isEmpty()) spells.add(s.trim());
                    }
                }
            } catch (Exception e) {}
        }
        
        // 添加新法术
        if (!spells.contains(spellName)) {
            spells.add(spellName);
            try {
                character.setKnownSpells(objectMapper.writeValueAsString(spells));
                characterRepository.save(character);
                
                logSync("AI_TO_SYSTEM", "CHARACTER", character.getCharacterId(),
                       "GAIN_SPELL", "spell", "", spellName,
                       "剧情中获得", sessionId, username);
                
                log.info("角色 {} 学会法术: {}", characterName, spellName);
            } catch (Exception e) {
                log.warn("保存法术失败: {}", e.getMessage());
            }
        }
    }

    // ==================== 系统 -> AI同步 ====================

    /**
     * 构建角色状态变化通知（用于AI提示词）
     */
    public String buildSyncNotification(Map<String, Object> changes, DndCharacter character) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n\n## 【重要】玩家角色状态发生变化\n");
        sb.append("角色 ").append(character.getName()).append(" 发生了以下变化：\n");
        
        for (Map.Entry<String, Object> entry : changes.entrySet()) {
            String field = entry.getKey();
            Object newValue = entry.getValue();
            String desc = getFieldDescription(field, newValue);
            if (desc != null) {
                sb.append("- ").append(desc).append("\n");
            }
        }
        
        return sb.toString();
    }

    private String getFieldDescription(String field, Object value) {
        return switch (field) {
            case "hp", "currentHp" -> "生命值变为 " + value + " HP";
            case "maxHp" -> "最大生命值变为 " + value;
            case "level" -> "等级提升到 " + value + " 级";
            case "experience", "xp" -> "获得经验值，当前: " + value;
            case "gold" -> "金币变为 " + value + " 铜币";
            case "ac", "armorClass" -> "护甲等级变为 " + value;
            case "skills" -> "技能列表更新为: " + value;
            case "knownSpells", "spells" -> "已知法术更新为: " + value;
            case "backpack" -> "背包更新为: " + value;
            case "equipment" -> "装备更新为: " + value;
            default -> field + " 变为 " + value;
        };
    }

    /**
     * 构建状态变化通知（AI用）
     */
    public String buildConditionNotification(SyncResult result) {
        if (result.getConditionChanges().isEmpty()) return "";

        StringBuilder sb = new StringBuilder();
        sb.append("\n\n## 【状态变化】\n");
        for (SyncResult.ConditionChange change : result.getConditionChanges()) {
            if ("APPLY".equals(change.getAction())) {
                String desc = change.getDescription() != null && !change.getDescription().isBlank()
                        ? change.getDescription()
                        : DndCondition.Types.getDescription(change.getConditionType());
                sb.append("- ").append(change.getCharacterName()).append(" 获得了「")
                  .append(DndCondition.Types.getName(change.getConditionType())).append("」状态：")
                  .append(desc).append("\n");
            } else if ("REMOVE".equals(change.getAction())) {
                sb.append("- ").append(change.getCharacterName()).append(" 解除了「")
                  .append(DndCondition.Types.getName(change.getConditionType())).append("」状态。\n");
            } else if ("SET_EXHAUSTION".equals(change.getAction())) {
                sb.append("- ").append(change.getCharacterName()).append("：")
                  .append(change.getDescription()).append("\n");
            }
        }
        return sb.toString();
    }

    // ==================== 工具方法 ====================

    /**
     * 记录同步日志
     */
    private void logSync(String syncType, String entityType, String entityId,
                         String changeType, String fieldName, String oldValue, 
                         String newValue, String reason, String sessionId, String username) {
        DndSyncLog log = DndSyncLog.builder()
                .syncType(syncType)
                .entityType(entityType)
                .entityId(entityId)
                .changeType(changeType)
                .fieldName(fieldName)
                .oldValue(oldValue)
                .newValue(newValue)
                .reason(reason)
                .sessionId(sessionId)
                .username(username)
                .build();
        syncLogRepository.save(log);
    }

    /**
     * 计算属性调整值
     */
    public int calculateModifier(Integer attribute) {
        if (attribute == null) return 0;
        return (attribute - 10) / 2;
    }

    /**
     * 计算熟练加值
     */
    public int calculateProficiencyBonus(int level) {
        return (level - 1) / 4 + 2;
    }

    /**
     * 获取生命骰
     */
    private String getHitDice(String characterClass) {
        return switch (characterClass != null ? characterClass.toLowerCase() : "") {
            case "barbarian" -> "1d12";
            case "fighter", "paladin", "ranger" -> "1d10";
            case "bard", "cleric", "druid", "monk", "rogue", "warlock" -> "1d8";
            case "sorcerer", "wizard" -> "1d6";
            default -> "1d8";
        };
    }

    /**
     * 获取指定等级需要的经验值
     */
    private int getXpForLevel(int level) {
        int[] thresholds = {0, 300, 900, 2700, 6500, 14000, 23000, 34000, 48000, 64000,
                85000, 100000, 120000, 140000, 165000, 195000, 225000, 265000, 305000, 355000};
        if (level < thresholds.length) {
            return thresholds[level];
        }
        return 355000 + (level - 19) * 50000;
    }

    // ==================== 内部类 ====================

    /**
     * 同步结果
     */
    @lombok.Data
    public static class SyncResult {
        private List<CharacterChange> characterChanges = new ArrayList<>();
        private List<ItemGain> itemGains = new ArrayList<>();
        private List<ItemChange> itemChanges = new ArrayList<>();
        private List<LevelUpInfo> levelUps = new ArrayList<>();
        private List<ConditionChange> conditionChanges = new ArrayList<>();

        public void addChange(String characterId, String name, Map<String, Object> changes) {
            characterChanges.add(new CharacterChange(characterId, name, changes));
        }

        public void addItem(String itemName, int quantity, String characterId, String characterName) {
            itemGains.add(new ItemGain(itemName, quantity, characterId, characterName));
        }

        public void addItemChange(String action, String itemName, int quantity, String description) {
            itemChanges.add(new ItemChange(action, itemName, quantity, description));
        }

        public void addLevelUp(String characterId, String name, int oldLevel, int newLevel, int hpIncrease) {
            levelUps.add(new LevelUpInfo(characterId, name, oldLevel, newLevel, hpIncrease));
        }

        public void addConditionChange(String characterId, String characterName,
                                       String action, String conditionType, String description) {
            conditionChanges.add(new ConditionChange(characterId, characterName, action, conditionType, description));
        }

        public boolean hasChanges() {
            return !characterChanges.isEmpty() || !itemGains.isEmpty() || !itemChanges.isEmpty()
                   || !levelUps.isEmpty() || !conditionChanges.isEmpty();
        }

        @lombok.Data @lombok.AllArgsConstructor
        public static class CharacterChange {
            private String characterId;
            private String characterName;
            private Map<String, Object> changes;
        }

        @lombok.Data @lombok.AllArgsConstructor
        public static class ItemGain {
            private String itemName;
            private int quantity;
            private String characterId;
            private String characterName;
        }

        @lombok.Data @lombok.AllArgsConstructor
        public static class ItemChange {
            private String action;
            private String itemName;
            private int quantity;
            private String description;
        }

        @lombok.Data @lombok.AllArgsConstructor
        public static class LevelUpInfo {
            private String characterId;
            private String characterName;
            private int oldLevel;
            private int newLevel;
            private int hpIncrease;
        }

        @lombok.Data @lombok.AllArgsConstructor
        public static class ConditionChange {
            private String characterId;
            private String characterName;
            private String action;      // "APPLY" or "REMOVE"
            private String conditionType;
            private String description;
        }
    }

    // ==================== 新指令解析方法 ====================

    /**
     * 解析 [UPDATE_IMPRESSION] 指令
     * 格式：[UPDATE_IMPRESSION]
     * {
     *   "npcName": "NPC名称",
     *   "delta": 10,
     *   "reason": "赠送了玫瑰花"
     * }
     * [/UPDATE_IMPRESSION]
     */
    private void parseImpressionUpdate(String response, String sessionId, String username, SyncResult result) {
        String pattern = "\\[UPDATE_IMPRESSION\\](.*?)\\[/UPDATE_IMPRESSION\\]";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern,
                java.util.regex.Pattern.DOTALL).matcher(response);

        while (matcher.find()) {
            try {
                String jsonStr = matcher.group(1).trim();
                Map<String, Object> data = objectMapper.readValue(jsonStr, Map.class);

                String npcName = (String) data.get("npcName");
                Integer delta = data.get("delta") != null
                        ? ((Number) data.get("delta")).intValue() : 0;
                String reason = (String) data.getOrDefault("reason", "剧情互动");

                if (npcName != null && delta != 0) {
                    // 查找NPC角色
                    List<DndCharacter> chars = characterRepository.findAll().stream()
                            .filter(c -> c.getName().equals(npcName))
                            .filter(c -> c.getSessionId() == null || c.getSessionId().equals(sessionId))
                            .toList();

                    if (!chars.isEmpty()) {
                        DndCharacter character = chars.get(0);
                        String npcId = character.getCharacterId();

                        // 获取主角角色
                        List<DndCharacter> playerChars = characterRepository.findBySessionId(sessionId).stream()
                                .filter(c -> "PLAYER".equals(c.getType()))
                                .toList();

                        if (!playerChars.isEmpty()) {
                            String playerId = playerChars.get(0).getCharacterId();

                            // 查找或创建CharacterRelation
                            var relation = characterRelationRepository
                                    .findByUsernameAndCharacterId(username, npcId)
                                    .orElseGet(() -> {
                                        CharacterRelation newRelation = new CharacterRelation();
                                        newRelation.setRelationId(UUID.randomUUID().toString());
                                        newRelation.setUsername(username);
                                        newRelation.setCharacterId(npcId);
                                        newRelation.setRelationName("初识");
                                        return characterRelationRepository.save(newRelation);
                                    });

                            // 更新印象值
                            impressionService.updateImpression(relation, delta, reason);
                            characterRelationRepository.save(relation);

                            logSync("AI_TO_SYSTEM", "IMPRESSION", npcId,
                                    "UPDATE", "impression", "", String.valueOf(delta),
                                    reason, sessionId, username);

                            result.addConditionChange(npcId, npcName,
                                    "UPDATE_IMPRESSION", "delta=" + delta, reason);
                            log.info("AI更新NPC {} 对主角印象值: {} ({})", npcName, delta, reason);
                        }
                    }
                }
            } catch (JsonProcessingException e) {
                log.warn("解析UPDATE_IMPRESSION指令失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 解析 [ROLL] 指令
     * 格式：[ROLL]
     * {
     *   "characterName": "角色名",
     *   "expression": "1d20+5",
     *   "rollType": "ATTACK",
     *   "action": "攻击哥布林"
     * }
     * [/ROLL]
     */
    private void parseRoll(String response, String sessionId, String username, SyncResult result) {
        String pattern = "\\[ROLL\\](.*?)\\[/ROLL\\]";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern,
                java.util.regex.Pattern.DOTALL).matcher(response);

        while (matcher.find()) {
            try {
                String jsonStr = matcher.group(1).trim();
                Map<String, Object> data = objectMapper.readValue(jsonStr, Map.class);

                String characterName = (String) data.get("characterName");
                String expression = (String) data.get("expression");
                String rollType = (String) data.getOrDefault("rollType", "OTHER");
                String action = (String) data.getOrDefault("action", "");

                if (characterName != null && expression != null) {
                    // 查找角色
                    List<DndCharacter> chars = characterRepository.findAll().stream()
                            .filter(c -> c.getName().equals(characterName))
                            .filter(c -> c.getSessionId() == null || c.getSessionId().equals(sessionId))
                            .toList();

                    String characterId = chars.isEmpty() ? null : chars.get(0).getCharacterId();

                    // 执行骰子投掷
                    DndRollService.RollResult rollResult = dndRollService.roll(
                            sessionId, characterId, characterName,
                            username, expression, rollType, action);

                    // 记录到结果
                    logSync("AI_TO_SYSTEM", "ROLL", characterId != null ? characterId : "NULL",
                            "ROLL", "expression", "", expression,
                            "AI剧情投掷", sessionId, username);

                    log.info("AI记录骰子: {} 投掷 {} = {}", characterName, expression, rollResult.total);
                }
            } catch (JsonProcessingException e) {
                log.warn("解析ROLL指令失败: {}", e.getMessage());
            } catch (Exception e) {
                log.warn("执行ROLL指令失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 解析 [PROPOSAL] 指令
     * 格式：[PROPOSAL]
     * {
     *   "npcName": "NPC名称",
     *   "type": "confession",
     *   "method": "SINCERE",
     *   "success": true
     * }
     * [/PROPOSAL]
     */
    private void parseProposal(String response, String sessionId, String username, SyncResult result) {
        String pattern = "\\[PROPOSAL\\](.*?)\\[/PROPOSAL\\]";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern,
                java.util.regex.Pattern.DOTALL).matcher(response);

        while (matcher.find()) {
            try {
                String jsonStr = matcher.group(1).trim();
                Map<String, Object> data = objectMapper.readValue(jsonStr, Map.class);

                String npcName = (String) data.get("npcName");
                String type = (String) data.getOrDefault("type", "confession");
                String method = (String) data.getOrDefault("method", "SINCERE");
                Boolean success = (Boolean) data.getOrDefault("success", false);

                if (npcName != null) {
                    // 查找NPC角色
                    List<DndCharacter> chars = characterRepository.findAll().stream()
                            .filter(c -> c.getName().equals(npcName))
                            .filter(c -> c.getSessionId() == null || c.getSessionId().equals(sessionId))
                            .toList();

                    if (!chars.isEmpty()) {
                        DndCharacter character = chars.get(0);
                        String npcId = character.getCharacterId();

                        // 获取主角
                        List<DndCharacter> playerChars = characterRepository.findBySessionId(sessionId).stream()
                                .filter(c -> "PLAYER".equals(c.getType()))
                                .toList();

                        if (!playerChars.isEmpty()) {
                            // 使用EmotionalCharacterService处理告白
                            if ("confession".equals(type)) {
                                Map<String, Object> proposalResult = emotionalCharacterService.handleProposal(
                                        username, npcId, false);  // AI剧情中默认不强制

                                Boolean wasSuccess = (Boolean) proposalResult.getOrDefault("success", success);
                                String message = (String) proposalResult.getOrDefault("message", "");

                                logSync("AI_TO_SYSTEM", "PROPOSAL", npcId,
                                        type.toUpperCase(), "result", "", String.valueOf(wasSuccess),
                                        "AI剧情告白: " + message, sessionId, username);

                                log.info("AI处理告白: {} 对 {} 告白, 结果: {}, 消息: {}",
                                        username, npcName, wasSuccess ? "成功" : "失败", message);
                            }
                        }
                    }
                }
            } catch (JsonProcessingException e) {
                log.warn("解析PROPOSAL指令失败: {}", e.getMessage());
            } catch (Exception e) {
                log.warn("执行PROPOSAL指令失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 解析 [CREATE_CHAR] 指令
     * 格式：[CREATE_CHAR]
     * {
     *   "name": "角色名",
     *   "race": "ELF",
     *   "class": "RANGER",
     *   "level": 3,
     *   "hp": 25,
     *   "ac": 15,
     *   "str": 14,
     *   "dex": 16,
     *   "con": 12,
     *   "int": 10,
     *   "wis": 13,
     *   "cha": 8,
     *   "description": "描述",
     *   "role": "NPC"
     * }
     * [/CREATE_CHAR]
     */
    private void parseCreateCharacter(String response, String sessionId, String username, SyncResult result) {
        String pattern = "\\[CREATE_CHAR\\](.*?)\\[/CREATE_CHAR\\]";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern,
                java.util.regex.Pattern.DOTALL).matcher(response);

        while (matcher.find()) {
            try {
                String jsonStr = matcher.group(1).trim();
                Map<String, Object> data = objectMapper.readValue(jsonStr, Map.class);

                String name = (String) data.get("name");
                String race = (String) data.getOrDefault("race", "HUMAN");
                String characterClass = (String) data.getOrDefault("class", "FIGHTER");
                Integer level = data.get("level") != null
                        ? ((Number) data.get("level")).intValue() : 1;
                Integer hp = data.get("hp") != null
                        ? ((Number) data.get("hp")).intValue() : 10;
                Integer ac = data.get("ac") != null
                        ? ((Number) data.get("ac")).intValue() : 10;
                String description = (String) data.getOrDefault("description", "");
                String role = (String) data.getOrDefault("role", "NPC");

                if (name != null && !name.isBlank()) {
                    // 创建新角色
                    DndCharacter character = DndCharacter.builder()
                            .characterId(UUID.randomUUID().toString())
                            .name(name)
                            .race(race)
                            .characterClass(characterClass)
                            .level(level)
                            .maxHp(hp)
                            .currentHp(hp)
                            .armorClass(ac)
                            .type(role)
                            .description(description)
                            .sessionId(sessionId)
                            .username(username)
                            .build();

                    // 设置属性
                    if (data.get("str") != null) character.setStrength(((Number) data.get("str")).intValue());
                    if (data.get("dex") != null) character.setDexterity(((Number) data.get("dex")).intValue());
                    if (data.get("con") != null) character.setConstitution(((Number) data.get("con")).intValue());
                    if (data.get("int") != null) character.setIntelligence(((Number) data.get("int")).intValue());
                    if (data.get("wis") != null) character.setWisdom(((Number) data.get("wis")).intValue());
                    if (data.get("cha") != null) character.setCharisma(((Number) data.get("cha")).intValue());

                    characterRepository.save(character);

                    logSync("AI_TO_SYSTEM", "CHARACTER", character.getCharacterId(),
                            "CREATE", "name", "", name,
                            "AI剧情创建", sessionId, username);

                    result.addChange(character.getCharacterId(), name, Map.of(
                            "race", race,
                            "class", characterClass,
                            "level", level,
                            "hp", hp,
                            "ac", ac
                    ));

                    log.info("AI创建角色: {} ({} {})", name, race, characterClass);
                }
            } catch (JsonProcessingException e) {
                log.warn("解析CREATE_CHAR指令失败: {}", e.getMessage());
            } catch (Exception e) {
                log.warn("执行CREATE_CHAR指令失败: {}", e.getMessage());
            }
        }
    }
}

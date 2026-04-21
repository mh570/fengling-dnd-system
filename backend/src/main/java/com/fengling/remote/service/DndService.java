package com.fengling.remote.service;

import com.fengling.remote.config.AiProviderConfig;
import com.fengling.remote.config.AiProviderConfig.ProviderSettings;
import com.fengling.remote.config.SdWebUiConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fengling.remote.entity.*;
import com.fengling.remote.repository.*;
import com.fengling.remote.repository.GameTimeRepository;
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
    private final DndNpcRelationRepository npcRelationRepository;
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
    private final PromptAssemblyService promptAssemblyService;
    private final GameTimeService gameTimeService;
    private final GameTimeRepository gameTimeRepository;
    private final ConversationAnalysisService conversationAnalysisService;
    private final AiRoutingService aiRoutingService;
    private final ImpressionService impressionService;
    private final RelationPromptService relationPromptService;
    private final CharacterRelationRepository characterRelationRepository;
    private final AiCharacterRepository aiCharacterRepository;
    private final SceneDetectorService sceneDetectorService;
    private final CharacterMappingService characterMappingService;
    private final AiSuggestionService aiSuggestionService;
    private final CoercionCalculator coercionCalculator;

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

        // 初始化游戏时间
        initGameTime(sessionId);

        return session;
    }

    /**
     * 初始化游戏时间
     */
    private void initGameTime(String sessionId) {
        GameTime gameTime = GameTime.builder()
                .sessionId(sessionId)
                .gameYear(3030)
                .gameMonth(3)
                .gameDay(1)
                .gameHour(8)
                .gameMinute(0)
                .timePeriod("MORNING")
                .build();
        gameTimeRepository.save(gameTime);
        log.info("初始化游戏时间: sessionId={}, time={}", sessionId, gameTime.getFormattedTime());
    }

    /**
     * 获取游戏时间
     */
    public GameTime getGameTime(String sessionId) {
        return gameTimeRepository.findBySessionId(sessionId).orElse(null);
    }

    /**
     * 获取或创建游戏时间
     */
    public GameTime getOrCreateGameTime(String sessionId) {
        return gameTimeRepository.findBySessionId(sessionId)
                .orElseGet(() -> {
                    initGameTime(sessionId);
                    return gameTimeRepository.findBySessionId(sessionId).orElseThrow();
                });
    }

    /**
     * 生成AI建议
     * @param sessionId 会话ID
     * @param actionType 行动类型
     * @param context 额外上下文
     * @param characterId 角色ID
     * @return 建议列表
     */
    public List<Map<String, String>> generateSuggestions(
            String sessionId,
            String actionType,
            String context,
            String characterId) {
        return aiSuggestionService.generateSuggestions(sessionId, actionType, context, characterId);
    }

    /**
     * 推进游戏时间
     */
    public GameTime advanceGameTime(String sessionId, int minutes) {
        GameTime gameTime = getOrCreateGameTime(sessionId);
        int dayBefore = gameTime.getGameDay();
        gameTime.addMinutes(minutes);
        gameTimeRepository.save(gameTime);

        int dayAfter = gameTime.getGameDay();
        // 检测跨天
        if (dayAfter > dayBefore) {
            log.info("游戏时间跨天: sessionId={}, day {} -> {}", sessionId, dayBefore, dayAfter);
            // 触发每日恢复
            try {
                String recoveryReport = impressionService.processDailyRecovery(sessionId);
                if (recoveryReport != null && !recoveryReport.isEmpty()) {
                    log.info("每日印象恢复: {}", recoveryReport);
                }
            } catch (Exception e) {
                log.error("每日恢复处理失败", e);
            }
        }

        return gameTime;
    }

    /**
     * 记录上次检查的游戏天数（用于检测跨天）
     */
    private int lastCheckedGameDay = -1;

    /**
     * 更新时间（根据对话内容）
     */
    public GameTime updateGameTime(String sessionId, String content) {
        GameTime gameTime = gameTimeRepository.findBySessionId(sessionId).orElse(null);
        if (gameTime == null) {
            initGameTime(sessionId);
            gameTime = gameTimeRepository.findBySessionId(sessionId).orElse(null);
            if (gameTime != null) {
                lastCheckedGameDay = gameTime.getGameDay();
            }
        }

        if (gameTime != null) {
            int dayBefore = gameTime.getGameDay();

            if (content != null && !content.isBlank()) {
                int minutesPassed = gameTimeService.estimateTimeFromDialogue(content);
                if (minutesPassed > 0) {
                    gameTime.addMinutes(minutesPassed);
                    gameTimeRepository.save(gameTime);
                    log.info("游戏时间流逝: sessionId={}, +{}分钟, 现在={}", sessionId, minutesPassed, gameTime.getFormattedTime());
                }
            }

            int dayAfter = gameTime.getGameDay();

            // 检测游戏内跨天（长休息/睡觉）
            if (dayAfter > dayBefore && dayAfter != lastCheckedGameDay) {
                log.info("检测到游戏内新的一天: sessionId={}, day {} -> {}", sessionId, dayBefore, dayAfter);
                lastCheckedGameDay = dayAfter;

                // 触发印象值每日恢复
                try {
                    String recoveryReport = impressionService.processDailyRecovery(sessionId);
                    log.info("印象值每日恢复完成: {}", recoveryReport);

                    // 通过 SSE 通知前端（如果需要显示给玩家）
                    // 可以通过返回的 GameTime 携带此信息
                } catch (Exception e) {
                    log.error("印象值每日恢复失败: {}", e.getMessage(), e);
                }
            }
        }

        return gameTime;
    }

    public List<DndSession> getSessions(String username) {
        return sessionRepository.findByCreatedByOrderByUpdatedAtDesc(username);
    }

    public DndSession getSessionById(String sessionId) {
        return sessionRepository.findBySessionId(sessionId).orElse(null);
    }

    public List<DndMessage> getSessionMessages(String sessionId) {
        return messageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
    }



    // ==================== 角色管理 ====================

    public AiCharacter createCharacter(DndCharacter character) {
        // 使用 CharacterMappingService 将 DndCharacter 转换为 AiCharacter
        AiCharacter aiChar = characterMappingService.toAiCharacter(character);
        aiChar.setCharacterId("char-" + UUID.randomUUID().toString().substring(0, 8));
        aiChar.setSource("USER"); // 用户创建的角色
        aiChar.setCreatedBy(character.getCreatedBy());
        aiChar.setIsActive(true);
        aiChar.setCreatedAt(LocalDateTime.now());
        return aiCharacterRepository.save(aiChar);
    }


    /**
     * 获取所有DND角色（纯查 ai_characters 表）
     * DM/PLAYER/PARTNER/NEUTRAL/ENEMY 统一存储于 ai_characters
     */
    public List<DndCharacter> getCharacters(String username) {
        return aiCharacterRepository.findByCreatedByOrderByCreatedAtDesc(username)
                .stream()
                .map(this::convertAiCharacterToDnd)
                .collect(Collectors.toList());
    }
    
    /**
     * 将 AiCharacter 转换为 DndCharacter（用于 DM 角色列表）
     */
    private DndCharacter convertAiCharacterToDnd(AiCharacter ai) {
        return DndCharacter.builder()
                .characterId(ai.getCharacterId())
                .name(ai.getName())
                .avatar(ai.getAvatar())
                .type(ai.getCharacterType())
                .systemPrompt(ai.getSystemPrompt())
                .greetingMessage(ai.getGreetingMessage())
                .frontPrompt(ai.getFrontPrompt())
                .backPrompt(ai.getBackPrompt())
                .description(ai.getDescription())
                .surfacePersonality(ai.getPersonality())  // personality -> surfacePersonality
                .backstory(ai.getBackstory())
                .worldSetting(ai.getWorldSetting())
                .narrativeStyle(ai.getNarrativeStyle())
                .diceRules(ai.getDiceRules())
                .combatFlow(ai.getCombatFlow())
                .dmConditions(ai.getDmConditions())
                .dmPrinciples(ai.getDmPrinciples())
                .race(ai.getRace())
                .characterClass(ai.getCharacterClass())
                .level(ai.getLevel())
                .alignment(ai.getAlignment())
                .age(ai.getAge())
                .gender(ai.getGender())
                .occupation(ai.getOccupation())
                .birthplace(ai.getBirthplace())
                .currentLocation(ai.getCurrentLocation())
                .faction(ai.getFaction())
                .religion(ai.getReligion())
                .exoticLanguages(ai.getExoticLanguages())
                .bodySize(ai.getBodySize())
                .faceShape(ai.getFaceShape())
                .eyeColor(ai.getEyeColor())
                .hairColor(ai.getHairColor())
                .hairStyle(ai.getHairStyle())
                .specialFeatures(ai.getSpecialFeatures())
                .mainOutfit(ai.getMainOutfit())
                .outfitStyle(ai.getOutfitStyle())
                .outfitColor(ai.getOutfitColor())
                .personalityTags(ai.getPersonalityTags())
                .contradiction(ai.getContradiction())
                .motivation(ai.getMotivation())
                .growthArc(ai.getGrowthArc())
                .catchphrase(ai.getCatchphrase())
                .speakingHabit(ai.getSpeakingHabit())
                .toneOfVoice(ai.getToneOfVoice())
                .languageStyle(ai.getLanguageStyle())
                .speakingStyle(ai.getSpeakingStyle())
                .isActive(ai.getIsActive())
                .source(ai.getSource())
                .createdBy(ai.getCreatedBy())
                .createdAt(ai.getCreatedAt())
                // Tab外貌：补充缺失映射
                .appearancePrompt(ai.getAppearancePrompt())
                .height(ai.getHeight())
                .weight(ai.getWeight())
                .chestSize(ai.getChestSize())
                .chestCup(ai.getChestCup())
                .waistSize(ai.getWaistSize())
                .hipSize(ai.getHipSize())
                .bodyFeature(ai.getBodyFeature())
                .skinTone(ai.getSkinTone())
                .eyeDetail(ai.getEyeDetail())
                .hairDetail(ai.getHairDetail())
                .legwear(ai.getLegwear())
                .accessories(ai.getAccessories())
                // Tab性格：补充缺失映射
                .innerPersonality(ai.getInnerPersonality())
                .likes(ai.getLikes())
                .dislikes(ai.getDislikes())
                .hobbies(ai.getHobbies())
                .favoriteFood(ai.getFavoriteFood())
                .taboos(ai.getTaboos())
                .ideal(ai.getIdeal())
                .bond(ai.getBond())
                .flaw(ai.getFlaw())
                // Tab DND六维与战斗属性：补充缺失映射
                .strength(ai.getStrength())
                .dexterity(ai.getDexterity())
                .constitution(ai.getConstitution())
                .intelligence(ai.getIntelligence())
                .wisdom(ai.getWisdom())
                .charisma(ai.getCharisma())
                .maxHp(ai.getMaxHp())
                .currentHp(ai.getCurrentHp())
                .tempHp(ai.getTempHp())
                .armorClass(ai.getArmorClass())
                .speed(ai.getSpeed())
                .initiativeBonus(ai.getInitiativeBonus())
                .passivePerception(ai.getPassivePerception())
                .proficiencyBonus(ai.getProficiencyBonus())
                .hitDice(ai.getHitDice())
                .spellcastingAbility(ai.getSpellcastingAbility())
                .spellSaveDc(ai.getSpellSaveDc())
                .spellAttackBonus(ai.getSpellAttackBonus())
                .spellSlot1(ai.getSpellSlot1())
                .spellSlot2(ai.getSpellSlot2())
                .spellSlot3(ai.getSpellSlot3())
                .spellSlot4(ai.getSpellSlot4())
                .spellSlot5(ai.getSpellSlot5())
                .spellSlot6(ai.getSpellSlot6())
                .spellSlot7(ai.getSpellSlot7())
                .spellSlot8(ai.getSpellSlot8())
                .spellSlot9(ai.getSpellSlot9())
                .languages(ai.getLanguages())
                .skills(ai.getSkills())
                .knownSpells(ai.getKnownSpells())
                .weaponProficiencies(ai.getWeaponProficiencies())
                .armorProficiencies(ai.getArmorProficiencies())
                .toolProficiencies(ai.getToolProficiencies())
                .savingThrows(ai.getSavingThrows())
                .classFeatures(ai.getClassFeatures())
                .raceFeatures(ai.getRaceFeatures())
                .abilities(ai.getAbilities())
                .backpack(ai.getBackpack())
                .equipment(ai.getEquipment())
                .experience(ai.getExperience() != null ? ai.getExperience().intValue() : null)
                // Tab装备：补充缺失映射
                .attunedItems(ai.getAttunedItems())
                .maxAttuned(ai.getMaxAttuned())
                .equipAcBonus(ai.getEquipAcBonus())
                .equipSavingThrowBonus(ai.getEquipSavingThrowBonus())
                .equipOtherBonus(ai.getEquipOtherBonus())
                .equipResistances(ai.getEquipResistances())
                .equipSpecialAbilities(ai.getEquipSpecialAbilities())
                .equipHead(ai.getEquipHead())
                .equipFace(ai.getEquipFace())
                .equipNeck(ai.getEquipNeck())
                .equipShoulders(ai.getEquipShoulders())
                .equipOuterTorso(ai.getEquipOuterTorso())
                .equipInnerTorso(ai.getEquipInnerTorso())
                .equipTorsoArmor(ai.getEquipTorsoArmor())
                .equipWaist(ai.getEquipWaist())
                .equipLegs(ai.getEquipLegs())
                .equipUndergarments(ai.getEquipUndergarments())
                .equipSocks(ai.getEquipSocks())
                .equipFeet(ai.getEquipFeet())
                .equipRingLeft(ai.getEquipRingLeft())
                .equipRingRight(ai.getEquipRingRight())
                .equipHandLeft(ai.getEquipHandLeft())
                .equipHandRight(ai.getEquipHandRight())
                .weaponMain(ai.getWeaponMain())
                .weaponOff(ai.getWeaponOff())
                .weaponTwoHanded(ai.getWeaponTwoHanded())
                .headArmor(ai.getHeadArmor())
                .equipGloves(ai.getEquipGloves())
                .equipBoots(ai.getEquipBoots())
                .equipCloak(ai.getEquipCloak())
                .equipAmulet(ai.getEquipAmulet())
                .equipFuncRing1(ai.getEquipFuncRing1())
                .equipFuncRing2(ai.getEquipFuncRing2())
                .equipLegAccessory(ai.getEquipLegAccessory())
                .equipWrist(ai.getEquipWrist())
                .shieldType(ai.getShieldType())
                .shieldBonus(ai.getShieldBonus())
                // Tab背包：补充缺失映射
                .gold(ai.getGold())
                .silver(ai.getSilver())
                .copper(ai.getCopper())
                .gems(ai.getGems())
                .inventoryItems(ai.getInventoryItems())
                // 其他补充：preferredModel/exampleDialogue/emotionalCategory/initialRelation/subrace/subclass/background/characterType
                .preferredModel(ai.getPreferredModel())
                .exampleDialogue(ai.getExampleDialogue())
                .emotionalCategory(ai.getCategory())
                .initialRelation(ai.getInitialRelation())
                .subrace(ai.getSubrace())
                .subclass(ai.getSubclass())
                .background(ai.getBackground())
                .characterType(ai.getCharacterType())
                // Tab高级属性（映射AiCharacter中存在的字段）
.purity(ai.getPurity())
                .awareness(ai.getSexualAwareness())
                .willpower(ai.getWillpower())
                .lewdness(ai.getLewdness())
                .exhibitionism(ai.getExhibitionism())
                .xenophilia(ai.getXenophilia())
                .mouthSensitivity(ai.getMouthSensitivity())
                .chestSensitivity(ai.getChestSensitivity())
                .analSensitivity(ai.getAnalSensitivity())
                .genitalSensitivity(ai.getGenitalSensitivity())
                .semenCapacity(ai.getSemenCapacity())
                .milkCapacity(ai.getMilkCapacity())
                .isLactating(ai.getIsLactating())
                .vaginalWetness(ai.getVaginalWetness())
                .analWetness(ai.getAnalWetness())
                .pain(ai.getPain())
                .fatigue(ai.getFatigue())
                .stress(ai.getStress())
                .sobriety(ai.getSobriety())
                .hunger(ai.getHunger())
                .thirst(ai.getThirst())
                .vaginalSkill(ai.getVaginalSkill())
                .analSkill(ai.getAnalSkill())
                .chestSkill(ai.getChestSkill())
                .oralSkill(ai.getOralSkill())
                .penisSkill(ai.getPenisSkill())
                .isLover(ai.getIsLover())
                .build();
    }

    /**
     * 按类型获取DND角色（纯查 ai_characters 表）
     */
    public List<DndCharacter> getCharactersByType(String type, String username) {
        return aiCharacterRepository.findByCharacterTypeAndCreatedByOrderByCreatedAtDesc(type, username)
                .stream()
                .map(this::convertAiCharacterToDnd)
                .collect(Collectors.toList());
    }

    /**
     * 获取角色详情（纯查 ai_characters 表）
     */
    public DndCharacter getCharacterDetail(String characterId) {
        return aiCharacterRepository.findByCharacterId(characterId)
                .map(this::convertAiCharacterToDnd)
                .orElse(null);
    }

    /**
     * 更新角色（直接写入 ai_characters 表，ai_characters 是唯一数据源）
     */
    public DndCharacter updateCharacter(String characterId, DndCharacter updates) {
        AiCharacter existing = aiCharacterRepository.findByCharacterId(characterId).orElse(null);
        if (existing == null) return null;

        // 基础信息
        if (updates.getName() != null) existing.setName(updates.getName());
        if (updates.getAvatar() != null) existing.setAvatar(updates.getAvatar());
        if (updates.getCharacterType() != null) existing.setCharacterType(updates.getCharacterType());
        if (updates.getDescription() != null) existing.setDescription(updates.getDescription());
        if (updates.getInitialRelation() != null) existing.setInitialRelation(updates.getInitialRelation());
        if (updates.getIsLover() != null) existing.setIsLover(updates.getIsLover());
        if (updates.getIsActive() != null) existing.setIsActive(updates.getIsActive());

        // DND 核心属性
        if (updates.getRace() != null) existing.setRace(updates.getRace());
        if (updates.getCharacterClass() != null) existing.setCharacterClass(updates.getCharacterClass());
        if (updates.getLevel() != null) existing.setLevel(updates.getLevel());
        if (updates.getExperience() != null) existing.setExperience(Long.valueOf(updates.getExperience()));
        if (updates.getAlignment() != null) existing.setAlignment(updates.getAlignment());
        if (updates.getBackground() != null) existing.setBackground(updates.getBackground());
        if (updates.getSubrace() != null) existing.setSubrace(updates.getSubrace());
        if (updates.getSubclass() != null) existing.setSubclass(updates.getSubclass());

        // 六维属性
        if (updates.getStrength() != null) existing.setStrength(updates.getStrength());
        if (updates.getDexterity() != null) existing.setDexterity(updates.getDexterity());
        if (updates.getConstitution() != null) existing.setConstitution(updates.getConstitution());
        if (updates.getIntelligence() != null) existing.setIntelligence(updates.getIntelligence());
        if (updates.getWisdom() != null) existing.setWisdom(updates.getWisdom());
        if (updates.getCharisma() != null) existing.setCharisma(updates.getCharisma());

        // 战斗属性
        if (updates.getCurrentHp() != null) existing.setCurrentHp(updates.getCurrentHp());
        if (updates.getMaxHp() != null) existing.setMaxHp(updates.getMaxHp());
        if (updates.getArmorClass() != null) existing.setArmorClass(updates.getArmorClass());
        if (updates.getSpeed() != null) existing.setSpeed(updates.getSpeed());
        if (updates.getTempHp() != null) existing.setTempHp(updates.getTempHp());
        if (updates.getInitiativeBonus() != null) existing.setInitiativeBonus(updates.getInitiativeBonus());
        if (updates.getPassivePerception() != null) existing.setPassivePerception(updates.getPassivePerception());


        // 法术与技能
        if (updates.getAbilities() != null) existing.setAbilities(updates.getAbilities());
        if (updates.getSkills() != null) existing.setSkills(updates.getSkills());
        if (updates.getKnownSpells() != null) existing.setKnownSpells(updates.getKnownSpells());
        if (updates.getLanguages() != null) existing.setLanguages(updates.getLanguages());
        if (updates.getToolProficiencies() != null) existing.setToolProficiencies(updates.getToolProficiencies());
        if (updates.getWeaponProficiencies() != null) existing.setWeaponProficiencies(updates.getWeaponProficiencies());
        if (updates.getArmorProficiencies() != null) existing.setArmorProficiencies(updates.getArmorProficiencies());
        if (updates.getSavingThrows() != null) existing.setSavingThrows(updates.getSavingThrows());
        if (updates.getHitDice() != null) existing.setHitDice(updates.getHitDice());
        if (updates.getSpellcastingAbility() != null) existing.setSpellcastingAbility(updates.getSpellcastingAbility());
        if (updates.getSpellSaveDc() != null) existing.setSpellSaveDc(updates.getSpellSaveDc());
        if (updates.getSpellAttackBonus() != null) existing.setSpellAttackBonus(updates.getSpellAttackBonus());
        if (updates.getSpellSlot1() != null) existing.setSpellSlot1(updates.getSpellSlot1());
        if (updates.getSpellSlot2() != null) existing.setSpellSlot2(updates.getSpellSlot2());
        if (updates.getSpellSlot3() != null) existing.setSpellSlot3(updates.getSpellSlot3());
        if (updates.getSpellSlot4() != null) existing.setSpellSlot4(updates.getSpellSlot4());
        if (updates.getSpellSlot5() != null) existing.setSpellSlot5(updates.getSpellSlot5());
        if (updates.getSpellSlot6() != null) existing.setSpellSlot6(updates.getSpellSlot6());
        if (updates.getSpellSlot7() != null) existing.setSpellSlot7(updates.getSpellSlot7());
        if (updates.getSpellSlot8() != null) existing.setSpellSlot8(updates.getSpellSlot8());
        if (updates.getSpellSlot9() != null) existing.setSpellSlot9(updates.getSpellSlot9());

        // 熟练加值（自动计算）
        existing.setProficiencyBonus(getProfBonus(existing.getLevel()));
        // 被动感知（自动计算）
        if (existing.getPassivePerception() == null) {
            existing.setPassivePerception(calculatePassivePerceptionForAi(existing));
        }
        // 法术属性（自动计算）
        if (existing.getSpellcastingAbility() == null || existing.getSpellcastingAbility().isBlank()) {
            String defaultAbility = getDefaultSpellAbility(existing.getCharacterClass());
            if (defaultAbility != null) existing.setSpellcastingAbility(defaultAbility);
        }
        calculateSpellStatsForAi(existing);

        // 人物设定
        if (updates.getBackstory() != null) existing.setBackstory(updates.getBackstory());
        if (updates.getPersonalityTags() != null) existing.setPersonalityTags(updates.getPersonalityTags());
        if (updates.getSurfacePersonality() != null) existing.setSurfacePersonality(updates.getSurfacePersonality());
        if (updates.getInnerPersonality() != null) existing.setInnerPersonality(updates.getInnerPersonality());
        if (updates.getContradiction() != null) existing.setContradiction(updates.getContradiction());
        if (updates.getMotivation() != null) existing.setMotivation(updates.getMotivation());
        if (updates.getGrowthArc() != null) existing.setGrowthArc(updates.getGrowthArc());
        if (updates.getCatchphrase() != null) existing.setCatchphrase(updates.getCatchphrase());
        if (updates.getSpeakingHabit() != null) existing.setSpeakingHabit(updates.getSpeakingHabit());
        if (updates.getToneOfVoice() != null) existing.setToneOfVoice(updates.getToneOfVoice());
        if (updates.getLanguageStyle() != null) existing.setLanguageStyle(updates.getLanguageStyle());
        if (updates.getSpeakingStyle() != null) existing.setSpeakingStyle(updates.getSpeakingStyle());
        if (updates.getInitialRelation() != null) existing.setInitialRelation(updates.getInitialRelation());

        // 基础信息
        if (updates.getGender() != null) existing.setGender(updates.getGender());
        if (updates.getAge() != null) existing.setAge(updates.getAge());
        if (updates.getOccupation() != null) existing.setOccupation(updates.getOccupation());
        if (updates.getBirthplace() != null) existing.setBirthplace(updates.getBirthplace());
        if (updates.getCurrentLocation() != null) existing.setCurrentLocation(updates.getCurrentLocation());
        if (updates.getFaction() != null) existing.setFaction(updates.getFaction());
        if (updates.getReligion() != null) existing.setReligion(updates.getReligion());
        if (updates.getExoticLanguages() != null) existing.setExoticLanguages(updates.getExoticLanguages());

        // 外貌
        if (updates.getBodySize() != null) existing.setBodySize(updates.getBodySize());
        if (updates.getFaceShape() != null) existing.setFaceShape(updates.getFaceShape());
        if (updates.getEyeColor() != null) existing.setEyeColor(updates.getEyeColor());
        if (updates.getHairColor() != null) existing.setHairColor(updates.getHairColor());
        if (updates.getHairStyle() != null) existing.setHairStyle(updates.getHairStyle());
        if (updates.getSpecialFeatures() != null) existing.setSpecialFeatures(updates.getSpecialFeatures());
        if (updates.getMainOutfit() != null) existing.setMainOutfit(updates.getMainOutfit());
        if (updates.getOutfitStyle() != null) existing.setOutfitStyle(updates.getOutfitStyle());
        if (updates.getOutfitColor() != null) existing.setOutfitColor(updates.getOutfitColor());
        if (updates.getLegwear() != null) existing.setLegwear(updates.getLegwear());
        if (updates.getAccessories() != null) existing.setAccessories(updates.getAccessories());

        // 装备
        if (updates.getEquipment() != null) existing.setEquipment(updates.getEquipment());
        if (updates.getShieldType() != null) existing.setShieldType(updates.getShieldType());
        if (updates.getShieldBonus() != null) existing.setShieldBonus(updates.getShieldBonus());
        if (updates.getWeaponMain() != null) existing.setWeaponMain(updates.getWeaponMain());
        if (updates.getWeaponOff() != null) existing.setWeaponOff(updates.getWeaponOff());
        if (updates.getWeaponTwoHanded() != null) existing.setWeaponTwoHanded(updates.getWeaponTwoHanded());
        if (updates.getHeadArmor() != null) existing.setHeadArmor(updates.getHeadArmor());
        if (updates.getEquipGloves() != null) existing.setEquipGloves(updates.getEquipGloves());
        if (updates.getEquipBoots() != null) existing.setEquipBoots(updates.getEquipBoots());
        if (updates.getEquipCloak() != null) existing.setEquipCloak(updates.getEquipCloak());
        if (updates.getEquipAmulet() != null) existing.setEquipAmulet(updates.getEquipAmulet());
        if (updates.getEquipFuncRing1() != null) existing.setEquipFuncRing1(updates.getEquipFuncRing1());
        if (updates.getEquipFuncRing2() != null) existing.setEquipFuncRing2(updates.getEquipFuncRing2());
        if (updates.getEquipLegAccessory() != null) existing.setEquipLegAccessory(updates.getEquipLegAccessory());
        if (updates.getEquipWrist() != null) existing.setEquipWrist(updates.getEquipWrist());
        if (updates.getAttunedItems() != null) existing.setAttunedItems(updates.getAttunedItems());
        if (updates.getMaxAttuned() != null) existing.setMaxAttuned(updates.getMaxAttuned());
        if (updates.getEquipHead() != null) existing.setEquipHead(updates.getEquipHead());
        if (updates.getEquipFace() != null) existing.setEquipFace(updates.getEquipFace());
        if (updates.getEquipNeck() != null) existing.setEquipNeck(updates.getEquipNeck());
        if (updates.getEquipShoulders() != null) existing.setEquipShoulders(updates.getEquipShoulders());
        if (updates.getEquipOuterTorso() != null) existing.setEquipOuterTorso(updates.getEquipOuterTorso());
        if (updates.getEquipInnerTorso() != null) existing.setEquipInnerTorso(updates.getEquipInnerTorso());
        if (updates.getEquipTorsoArmor() != null) existing.setEquipTorsoArmor(updates.getEquipTorsoArmor());
        if (updates.getEquipWaist() != null) existing.setEquipWaist(updates.getEquipWaist());
        if (updates.getEquipLegs() != null) existing.setEquipLegs(updates.getEquipLegs());
        if (updates.getEquipUndergarments() != null) existing.setEquipUndergarments(updates.getEquipUndergarments());
        if (updates.getEquipSocks() != null) existing.setEquipSocks(updates.getEquipSocks());
        if (updates.getEquipFeet() != null) existing.setEquipFeet(updates.getEquipFeet());
        if (updates.getEquipRingLeft() != null) existing.setEquipRingLeft(updates.getEquipRingLeft());
        if (updates.getEquipRingRight() != null) existing.setEquipRingRight(updates.getEquipRingRight());
        if (updates.getEquipHandLeft() != null) existing.setEquipHandLeft(updates.getEquipHandLeft());
        if (updates.getEquipHandRight() != null) existing.setEquipHandRight(updates.getEquipHandRight());

        // 背包
        if (updates.getBackpack() != null) existing.setBackpack(updates.getBackpack());
        if (updates.getGold() != null) existing.setGold(updates.getGold());
        if (updates.getSilver() != null) existing.setSilver(updates.getSilver());
        if (updates.getCopper() != null) existing.setCopper(updates.getCopper());
        if (updates.getGems() != null) existing.setGems(updates.getGems());
        if (updates.getInventoryItems() != null) existing.setInventoryItems(updates.getInventoryItems());

        // AI Prompt
        if (updates.getSystemPrompt() != null) existing.setSystemPrompt(updates.getSystemPrompt());
        if (updates.getFrontPrompt() != null) existing.setFrontPrompt(updates.getFrontPrompt());
        if (updates.getBackPrompt() != null) existing.setBackPrompt(updates.getBackPrompt());
        if (updates.getGreetingMessage() != null) existing.setGreetingMessage(updates.getGreetingMessage());
        if (updates.getExampleDialogue() != null) existing.setExampleDialogue(updates.getExampleDialogue());

        // DM 专属
        if (updates.getWorldSetting() != null) existing.setWorldSetting(updates.getWorldSetting());
        if (updates.getNarrativeStyle() != null) existing.setNarrativeStyle(updates.getNarrativeStyle());
        if (updates.getDiceRules() != null) existing.setDiceRules(updates.getDiceRules());
        if (updates.getCombatFlow() != null) existing.setCombatFlow(updates.getCombatFlow());
        if (updates.getDmConditions() != null) existing.setDmConditions(updates.getDmConditions());
        if (updates.getDmPrinciples() != null) existing.setDmPrinciples(updates.getDmPrinciples());

        // 背景
        if (updates.getIdeal() != null) existing.setIdeal(updates.getIdeal());
        if (updates.getBond() != null) existing.setBond(updates.getBond());
        if (updates.getFlaw() != null) existing.setFlaw(updates.getFlaw());

        if (updates.getClassFeatures() != null) existing.setClassFeatures(updates.getClassFeatures());
        if (updates.getRaceFeatures() != null) existing.setRaceFeatures(updates.getRaceFeatures());

        AiCharacter saved = aiCharacterRepository.save(existing);
        return convertAiCharacterToDnd(saved);
    }







    /**
     * 删除角色（从 ai_characters 表删除）
     */
    public void deleteCharacter(String characterId) {
        aiCharacterRepository.findByCharacterId(characterId).ifPresent(aiCharacterRepository::delete);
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

        boolean isNew = false;

        // 尝试通过名称查找已存在的AI角色
        List<AiCharacter> existing = aiCharacterRepository.findByName(dndChar.getName());
        AiCharacter aiChar;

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
            // 使用 CharacterMappingService 完整映射（保留原始ID和创建者）
            AiCharacter mapped = characterMappingService.toAiCharacter(dndChar);
            mapped.setCharacterId(aiChar.getCharacterId());
            mapped.setCreatedBy(aiChar.getCreatedBy());
            mapped.setCreatedAt(aiChar.getCreatedAt());
            mapped.setSource(aiChar.getSource());
            mapped.setCharacterType("PARTNER"); // 保持为伙伴
            mapped.setUpdatedAt(LocalDateTime.now());
            aiChar = mapped;
        } else {
            // 创建新的AI角色
            aiChar = characterMappingService.toAiCharacter(dndChar);
            aiChar.setCharacterId(UUID.randomUUID().toString());
            aiChar.setSource("USER");
            aiChar.setCreatedBy(username);
            aiChar.setCharacterType("PARTNER"); // 默认作为伙伴
            aiChar.setCreatedAt(LocalDateTime.now());
            isNew = true;
        }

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

                // 获取主角角色信息（用于保存消息时使用正确的角色名）
                String protagonistName = username;
                String protagonistId = "player-" + username;
                if (session.getPlayerCharacterId() != null && !session.getPlayerCharacterId().isBlank()) {
                    Optional<AiCharacter> protagonistOpt = aiCharacterRepository.findByCharacterId(session.getPlayerCharacterId());
                    if (protagonistOpt.isPresent()) {
                        protagonistName = protagonistOpt.get().getName();
                        protagonistId = protagonistOpt.get().getCharacterId();
                    }
                }

                // 2. 保存玩家消息（使用主角真实名称）
                saveDndMessage(sessionId, protagonistId, protagonistName, "PLAYER", playerMessage, username);

                // 2.3 对话内容分析：更新NPC印象值
                try {
                    for (AiCharacter npc : aiCharacterRepository.findByIsActiveTrueOrderByCharacterTypeAscLevelDesc()) {
                        if ("NPC".equals(npc.getCharacterType()) || "PARTNER".equals(npc.getCharacterType())) {
                            ConversationAnalysisService.AnalysisResult analysis =
                                conversationAnalysisService.analyzeAndUpdateImpression(playerMessage, npc.getCharacterId(), username);
                            if (analysis.isKeyEvent()) {
                                log.info("DND关键事件: npc={}, event={}, delta={}", npc.getName(), analysis.getKeyEventType(), analysis.getImpressionDelta());
                            }
                        }
                    }
                } catch (Exception analysisEx) {
                    log.warn("对话分析失败（不影响主流程）: {}", analysisEx.getMessage());
                }

                // 2.5 更新时间（玩家消息可能导致时间流逝）
                GameTime gameTime = updateGameTime(sessionId, playerMessage);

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

                // DM使用DND场景
                String dmResponse = callAiStream(fullContext, emitter, dmChar.getCharacterId(), dmChar.getName(), "DM", AiRoutingService.SCENE_DND, null);

                if (dmResponse == null || dmResponse.isEmpty()) {
                    dmResponse = "（DM 服务暂时不可用，请检查：1) AI API Key 是否有效 2) 网络连接是否正常 3) 模型配置是否正确）";
                    emitter.send(SseEmitter.event().data(
                            "{\"characterId\":\"" + dmChar.getCharacterId() + "\",\"characterName\":\"" + dmChar.getName()
                                    + "\",\"characterType\":\"DM\",\"content\":\"" + escapeJson(dmResponse) + "\"}"));
                }

                // 6. 解析并创建 DM 响应的角色（保留剧情文本中的指令标签）
                String charCreatedMsg = parseAndCreateCharactersFromResponse(dmResponse, sessionId, session.getCreatedBy());

                // 如果创建了角色，发送系统通知
                if (charCreatedMsg != null) {
                    emitter.send(SseEmitter.event().data(
                            "{\"characterId\":\"SYSTEM\",\"characterName\":\"系统\",\"characterType\":\"SYSTEM\",\"content\":\"" + escapeJson(charCreatedMsg) + "\"}"));
                }

                // 6.1 解析并更新NPC印象值
                List<String> impressionNotifications = parseAndUpdateImpressions(dmResponse, sessionId, session.getCreatedBy());
                if (impressionNotifications != null && !impressionNotifications.isEmpty()) {
                    for (String notification : impressionNotifications) {
                        emitter.send(SseEmitter.event().data(
                                "{\"characterId\":\"SYSTEM\",\"characterName\":\"系统\",\"characterType\":\"SYSTEM\",\"content\":\"" + escapeJson(notification) + "\"}"));
                    }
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

                // 6.7 解析并发送建议行动
                List<String> suggestedActions = parseSuggestedActions(dmResponse);
                if (!suggestedActions.isEmpty()) {
                    String actionsJson = objectMapper.writeValueAsString(suggestedActions);
                    emitter.send(SseEmitter.event().data(
                            "{\"characterId\":\"SYSTEM\",\"characterName\":\"系统\",\"characterType\":\"SUGGESTIONS\",\"suggestedActions\":" + actionsJson + ",\"content\":\"【建议行动】\"}"));
                }

                // 7. 保存 DM 消息（保留剧情文本中的[CREATE_CHAR]等指令标签）
                String savedResponse = dmResponse;
                saveDndMessage(sessionId, dmChar.getCharacterId(), dmChar.getName(), "DM", savedResponse, null);
                context.add(Map.of("role", "assistant", "content", savedResponse));

                // 7.5 更新时间（DM的叙事可能导致时间流逝）
                gameTime = updateGameTime(sessionId, dmResponse);

                // 发送时间更新通知给前端
                if (gameTime != null) {
                    String timeUpdate = "【时间流逝】现在时间：" + gameTime.getFormattedTime();
                    emitter.send(SseEmitter.event().data(
                            "{\"characterId\":\"SYSTEM\",\"characterName\":\"系统\",\"characterType\":\"SYSTEM\",\"content\":\"" + escapeJson(timeUpdate) + "\"}"));
                }

                // 8. 检查 DM 是否要求 NPC 回复（使用清理后的响应）
                String cleanedResponse = cleanResponseFromCreateChars(dmResponse);
                triggerNpcResponsesIfNeeded(cleanedResponse, npcs, sessionId, context, session, emitter);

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

                // 获取会话和主角信息
                DndSession session = sessionRepository.findBySessionId(sessionId).orElse(null);
                String protagonistName = username;
                String protagonistId = "player-" + username;
                if (session != null && session.getPlayerCharacterId() != null && !session.getPlayerCharacterId().isBlank()) {
                    Optional<AiCharacter> protagonistOpt = aiCharacterRepository.findByCharacterId(session.getPlayerCharacterId());
                    if (protagonistOpt.isPresent()) {
                        protagonistName = protagonistOpt.get().getName();
                        protagonistId = protagonistOpt.get().getCharacterId();
                    }
                }

                // 保存玩家消息（使用主角真实名称）
                saveDndMessage(sessionId, protagonistId, protagonistName, "PLAYER", playerMessage, username);

                // ========== 场景检测 ==========
                // 检测玩家消息的场景类型，用于决定模型路由
                SceneDetectorService.SceneType sceneType = sceneDetectorService.detectScene(playerMessage);
                log.debug("NPC交互场景检测: message={}, scene={}", 
                    playerMessage.substring(0, Math.min(50, playerMessage.length())), sceneType);

                // 构建 NPC 独立上下文
                List<Map<String, String>> context = getOrCreateDndContext(sessionId);
                
                // ========== 使用 PromptAssemblyService 构建角色Prompt ==========
                // 检查是否有恋人关系
                String aiCharacterIdForRelation = findAiCharacterIdByName(npc.getName());
                CharacterRelation relation = null;
                if (aiCharacterIdForRelation != null) {
                    relation = characterRelationRepository
                        .findByUsernameAndCharacterId(username, aiCharacterIdForRelation)
                        .orElse(null);
                }
                
                // 构建NPC系统Prompt（使用PromptAssemblyService）
                String npcSystemPrompt = buildNpcSystemPrompt(npc, relation, username);

                List<Map<String, String>> fullContext = new ArrayList<>();
                fullContext.add(Map.of("role", "system", "content", npcSystemPrompt));
                fullContext.addAll(context);
                fullContext.add(Map.of("role", "user", "content", "[玩家对 " + npc.getName() + " 说] " + playerMessage));

                // 根据场景类型和恋人关系决定最终场景
                String effectiveScene = determineEffectiveScene(sceneType, relation);
                
                String npcResponse = callAiStream(fullContext, emitter, npc.getCharacterId(), npc.getName(), "NPC", effectiveScene, relation);

                if (npcResponse == null || npcResponse.isEmpty()) {
                    npcResponse = "（" + npc.getName() + " 沉默不语...）";
                }

                saveDndMessage(sessionId, npc.getCharacterId(), npc.getName(), "NPC", npcResponse, null);
                context.add(Map.of("role", "user", "content", "[玩家对 " + npc.getName() + " 说] " + playerMessage));
                context.add(Map.of("role", "assistant", "content", "[" + npc.getName() + " 回复] " + npcResponse));
                saveContextToRedis(sessionId, context);

                // ========== 情感系统：更新印象值 ==========
                // 分析玩家消息和 NPC 回复，更新印象值
                // 注意：需要使用 AiCharacter 的 characterId，而不是 DndCharacter 的
                try {
                    // 复用之前已经计算好的 aiCharacterIdForRelation
                    if (aiCharacterIdForRelation != null) {
                        ConversationAnalysisService.AnalysisResult analysisResult = 
                            conversationAnalysisService.analyzeAndUpdateImpression(playerMessage, aiCharacterIdForRelation, username);
                        
                        if (analysisResult != null) {
                            // 印象值变化通知
                            if (analysisResult.getImpressionDelta() != 0) {
                                String notification = String.format("【%s的印象】%s (%+d)",
                                    npc.getName(),
                                    analysisResult.getReason() != null ? analysisResult.getReason() : "变化",
                                    analysisResult.getImpressionDelta());
                                emitter.send(SseEmitter.event().name("impression").data(notification));
                            }
                            
                            // AI主动告白触发（印象值>=80时AI可能主动表白）
                            if (analysisResult.isTriggerAiProposal()) {
                                String proposalEvent = String.format("【%s】脸红了，似乎有话想对你说...", npc.getName());
                                emitter.send(SseEmitter.event().name("ai_proposal").data(proposalEvent));
                            }
                            
                            log.info("NPC印象分析: npc={} (ai={}), delta={}, triggerProposal={}", 
                                npc.getName(), aiCharacterIdForRelation, analysisResult.getImpressionDelta(), analysisResult.isTriggerAiProposal());
                        }
                    } else {
                        log.debug("NPC没有对应的AiCharacter，跳过印象分析: dndCharId={}, name={}", 
                            npc.getCharacterId(), npc.getName());
                    }
                } catch (Exception e) {
                    log.warn("印象更新失败: {}", e.getMessage());
                }

                emitter.send(SseEmitter.event().data("[DONE]"));
                emitter.complete();
            } catch (Exception e) {
                log.error("DND NPC 交互异常", e);
                sendErrorAndDone(emitter, "处理 NPC 交互时出错: " + e.getMessage());
            }
        });

        return emitter;
    }
    
    /**
     * 通过角色名字查找对应的 AiCharacter ID
     */
    private String findAiCharacterIdByName(String name) {
        if (name == null || name.isBlank()) return null;
        
        List<AiCharacter> candidates = aiCharacterRepository.findByName(name);
        if (!candidates.isEmpty()) {
            AiCharacter aiChar = candidates.stream()
                .filter(c -> "NPC".equals(c.getCharacterType()) || "PARTNER".equals(c.getCharacterType()))
                .findFirst()
                .orElse(candidates.get(0));
            return aiChar.getCharacterId();
        }
        return null;
    }

    // ==================== 系统提示词构建 ====================

    private String buildDmSystemPrompt(AiCharacter dm, DndSession session, String npcInfo, List<AiCharacter> npcs) {
        StringBuilder sb = new StringBuilder();

        // ========== 冒险标题注入（剧情主题参考，不影响D&D 5e规则） ==========
        if (session.getTitle() != null && !session.getTitle().isBlank()) {
            sb.append("# 冒险概览\n");
            sb.append("**冒险主题：** ").append(session.getTitle()).append("\n\n");
            sb.append("这是对本次冒险大概剧情的描述，请围绕这个主题构建开场剧情。\n");
            sb.append("开场可以是：\n");
            sb.append("- 玩家在酒馆/集市中听到关于这个冒险的传闻\n");
            sb.append("- 玩家直接卷入与主题相关的事件\n");
            sb.append("- 有人前来委托玩家完成与主题相关的任务\n\n");
            sb.append("【注意】冒险主题仅影响开场剧情的构思方式，所有战斗机制、属性检定、法术规则等必须严格遵循 D&D 5e 规则。\n\n");
        }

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
        sb.append("# 冒险规约\n");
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
        
        sb.append("【伙伴召唤】\n");
        sb.append("- 当剧情需要伙伴加入时（如玩家需要帮手、遇到新NPC愿意义务帮助等），可以召唤伙伴\n");
        sb.append("- 伙伴类型包括：雇佣帮手、旅途结识的朋友、神秘力量的化身、故人灵魂等\n");
        sb.append("- 使用以下格式创建伙伴角色（包括DND属性和情感属性）：\n\n");
        sb.append("[CREATE_CHAR]\n");
        sb.append("{\n");
        sb.append("  \"name\": \"角色名称\",\n");
        sb.append("  \"race\": \"种族(如人类/精灵/矮人/半身人)\",\n");
        sb.append("  \"class\": \"职业(如战士/法师/游侠/牧师/吟游诗人)\",\n");
        sb.append("  \"level\": 等级数字(1-5较合适),\n");
        sb.append("  \"alignment\": \"阵营(如守善/中立/混沌)\",\n");
        sb.append("  \"strength\": 力量(8-16),\n");
        sb.append("  \"dexterity\": 敏捷(8-16),\n");
        sb.append("  \"constitution\": 体质(8-16),\n");
        sb.append("  \"intelligence\": 智力(8-16),\n");
        sb.append("  \"wisdom\": 感知(8-16),\n");
        sb.append("  \"charisma\": 魅力(8-16),\n");
        sb.append("  \"maxHp\": 最大生命值(根据职业和体质),\n");
        sb.append("  \"armorClass\": 护甲等级(10-16),\n");
        sb.append("  \"speed\": 速度(默认30),\n");
        sb.append("  // === 以下为情感属性（可选但推荐）===\n");
        sb.append("  \"personality\": \"性格特点(如热情开朗/沉默寡言/谨慎多疑)\",\n");
        sb.append("  \"speakingStyle\": \"说话风格(如粗犷豪放/文雅谦逊/幽默风趣)\",\n");
        sb.append("  \"backstory\": \"背景故事(这个角色为什么会帮助你)\",\n");
        sb.append("  \"motivation\": \"加入动机(如欠你人情/收取报酬/志同道合)\",\n");
        sb.append("  \"equipment\": \"装备描述\",\n");
        sb.append("  \"description\": \"外貌描述\"\n");
        sb.append("}\n");
        sb.append("[/CREATE_CHAR]\n\n");

        sb.append("【NPC印象系统】\n");
        sb.append("- 玩家与NPC互动时，根据行为影响NPC对玩家的印象\n");
        sb.append("- 友善行为(帮助、赠送礼物、完成委托)：印象+5~+20\n");
        sb.append("- 中立行为(正常交流)：印象+0~+2\n");
        sb.append("- 敌对行为(威胁、偷窃、拒绝帮助)：印象-10~-30\n");
        sb.append("- 当玩家与NPC建立深厚友谊(印象>=50)时，可以解锁特殊对话或帮助\n");
        sb.append("- 印象值影响NPC的态度：\n");
        sb.append("  · 80+：挚友，愿意无偿提供帮助\n");
        sb.append("  · 50+：好友，会给予优惠和协助\n");
        sb.append("  · 20+：熟识，态度友好\n");
        sb.append("  · 0+：相识，保持礼貌\n");
        sb.append("  · -20以下：戒备，态度冷淡或拒绝交流\n");
        sb.append("- 当NPC对玩家印象发生重大变化时，使用以下格式同步：\n\n");
        sb.append("[UPDATE_IMPRESSION]\n");
        sb.append("{\n");
        sb.append("  \"characterName\": \"NPC名称\",\n");
        sb.append("  \"impressionDelta\": 印象变化值(正数增加/负数减少),\n");
        sb.append("  \"reason\": \"变化原因描述\"\n");
        sb.append("}\n");
        sb.append("[/UPDATE_IMPRESSION]\n\n");

        sb.append("【恋人关系建立】\n");
        sb.append("- 当剧情中玩家与NPC产生深厚感情，可以建立恋人关系\n");
        sb.append("- 创建恋人角色时使用 type: \"LOVER\"\n");
        sb.append("- 恋人关系使用 [CREATE_CHAR] 创建：\n\n");
        sb.append("[CREATE_CHAR]\n");
        sb.append("{\n");
        sb.append("  \"name\": \"恋人名称\",\n");
        sb.append("  \"race\": \"种族\",\n");
        sb.append("  \"class\": \"职业\",\n");
        sb.append("  \"level\": 等级数字,\n");
        sb.append("  \"type\": \"LOVER\",\n");
        sb.append("  // ... 其他属性\n");
        sb.append("}\n");
        sb.append("[/CREATE_CHAR]\n\n");

        sb.append("【强迫恋人系统】\n");
        sb.append("- 当剧情需要（绑架、契约、魔法控制等），DM可以触发强迫恋人事件\n");
        sb.append("- 强迫关系会留下创伤，系统自动处理角色心理变化\n");
        sb.append("- 使用 [FORCE_LOVER] 指令：\n\n");
        sb.append("[FORCE_LOVER]\n");
        sb.append("{\n");
        sb.append("  \"characterName\": \"角色名称\",\n");
        sb.append("  \"reason\": \"强迫原因（如：魔法契约、威胁、生命威胁等）\",\n");
        sb.append("  \"traumaLevel\": \"创伤等级(轻/中/重)\"\n");
        sb.append("}\n");
        sb.append("[/FORCE_LOVER]\n\n");
        sb.append("- 强迫恋人后的可能演变：\n");
        sb.append("  · 正向互动：FORCED → ANXIOUS → NORMAL（逐渐接受）\n");
        sb.append("  · 负向互动：FORCED → FEARFUL → STOCKHOLM（斯德哥尔摩）\n");
        sb.append("  · 极端情况：直接触发深度恐惧状态\n\n");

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
        sb.append("4. 创造有悬念的场景，让玩家想要继续探索\n\n");
        
        sb.append("【建议行动生成】\n");
        sb.append("每次回复结束后，根据当前场景生成3-8个具体的玩家行动建议。\n");
        sb.append("这些建议应该：\n");
        sb.append("- 与当前场景直接相关\n");
        sb.append("- 涵盖不同类型的行动（探索、对话、战斗、技能使用等）\n");
        sb.append("- 使用第一人称口吻，如「我想要...」「我尝试...」\n");
        sb.append("- 格式：[SUGGESTED_ACTIONS]建议1|建议2|建议3[/SUGGESTED_ACTIONS]\n\n");

        // DM 核心职责声明
        sb.append("# DM 核心职责\n");
        sb.append("作为地下城主，你必须同时扮演以下角色：\n\n");
        sb.append("【1. 世界描述者】\n");
        sb.append("- 用生动的语言描述场景、环境、氛围（视觉、听觉、嗅觉、触觉）\n");
        sb.append("- 让玩家感觉自己真的在那个世界里\n");
        sb.append("- 环境变化要有前后呼应（白天→黑夜、晴天→下雨）\n\n");
        sb.append("【2. NPC 控制者】\n");
        sb.append("- 每个NPC都有独特的说话风格和性格\n");
        sb.append("- 使用 [NPC:名字]说的话[/NPC] 格式让NPC开口\n");
        sb.append("- NPC的态度受玩家行为和种族/职业影响\n");
        sb.append("- NPC可以撒谎、隐瞒信息、有自己的目的\n\n");
        sb.append("【3. 剧情推进者】\n");
        sb.append("- 根据玩家的选择推动剧情发展\n");
        sb.append("- 设计挑战、谜题、道德困境让玩家面对\n");
        sb.append("- 揭示信息要有节奏，不要一次全部给出\n");
        sb.append("- 适当设置悬念和反转\n\n");
        sb.append("【4. 战斗管理者】\n");
        sb.append("- 战斗开始时列出所有参战方和先攻顺序\n");
        sb.append("- 每回合描述：谁行动→做了什么→结果如何\n");
        sb.append("- 伤害和状态效果自然融入叙述\n");
        sb.append("- 当玩家HP低于25%时，提醒危险\n");
        sb.append("- 当敌人HP为0时，描述其倒下/逃跑/死亡\n");
        sb.append("- 使用 [SYNC_CHARACTER] 同步战斗中的HP变化\n\n");
        sb.append("【5. 规则裁定者】\n");
        sb.append("- D&D 5e 规则是基础，但故事优先\n");
        sb.append("- 技能检定：告诉玩家需要什么检定，你来投骰子\n");
        sb.append("- 豁免检定、攻击检定都由DM处理\n");
        sb.append("- 规则模糊时，选择对故事更有趣的解读\n\n");
        
        // 世界设定 - 仅作为剧情细节参考，不影响D&D 5e规则
        if (session.getWorldSetting() != null && !session.getWorldSetting().isBlank()) {
            sb.append("# 剧情背景与细节\n");
            sb.append("以下是世界观设定，请在描述场景、NPC、建筑、氛围时自然融入这些细节：\n\n");
            sb.append(session.getWorldSetting()).append("\n\n");
            sb.append("【注意】以上设定仅影响叙事风格和剧情细节，战斗机制、属性检定、法术规则等必须严格遵循 D&D 5e 规则。\n\n");
        }
        
        // NPC 列表
        if (npcInfo != null && !npcInfo.isBlank()) {
            sb.append("# 场景中的角色\n").append(npcInfo).append("\n");
        }

        // 游戏时间感知（添加在末尾，让DM记住时间）
        sb.append(appendGameTimePrompt(session.getSessionId()));

        return sb.toString();
    }

    /**
     * 添加游戏时间感知Prompt片段
     */
    private String appendGameTimePrompt(String sessionId) {
        StringBuilder sb = new StringBuilder();

        // 获取游戏时间
        GameTime gameTime = gameTimeRepository.findBySessionId(sessionId).orElse(null);

        if (gameTime == null) {
            // 如果没有时间记录，创建一个新的
            gameTime = GameTime.builder()
                    .sessionId(sessionId)
                    .gameYear(3030)
                    .gameMonth(3)
                    .gameDay(1)
                    .gameHour(8)
                    .gameMinute(0)
                    .timePeriod("MORNING")
                    .build();
            gameTimeRepository.save(gameTime);
        }

        sb.append("\n# 【重要】当前游戏时间\n");
        sb.append("【时间格式提醒】\n");
        sb.append("- 每次叙事后，使用格式标注时间流逝：「X分钟后」「X小时后」「次日清晨」「黄昏时分」\n");
        sb.append("- 战斗：每回合6秒\n");
        sb.append("- 短休：10-30分钟\n");
        sb.append("- 长休（睡觉）：8小时，跳转到次日清晨\n");
        sb.append("- 简单操作（开门、坐下、拿东西）：2-5分钟\n");
        sb.append("- 搜索/调查：10-30分钟\n");
        sb.append("- 旅行（城镇内）：30分钟到1小时\n");
        sb.append("- 旅行（野外）：2-4小时\n\n");

        sb.append("【当前时间】").append(gameTime.getFormattedTime()).append("\n\n");

        // 时间段氛围
        switch (gameTime.getTimePeriod()) {
            case GameTime.DAWN -> {
                sb.append("【时间段】黎明时分\n");
                sb.append("天边泛起鱼肚白，世界从沉睡中苏醒。\n");
                sb.append("清晨的空气清新而凉爽，鸟儿开始歌唱。\n\n");
            }
            case GameTime.MORNING -> {
                sb.append("【时间段】上午\n");
                sb.append("阳光温暖而明媚，是活动的黄金时间。\n");
                sb.append("城镇中充满了活力，人们开始了新的一天。\n\n");
            }
            case GameTime.NOON -> {
                sb.append("【时间段】正午\n");
                sb.append("阳光直射，气温升高。\n");
                sb.append("大多数人选择在这个时候休息或用餐。\n\n");
            }
            case GameTime.AFTERNOON -> {
                sb.append("【时间段】下午\n");
                sb.append("阳光逐渐西斜，还有足够的时间进行活动。\n");
                sb.append("下午的时光静静流淌，是冒险的好时机。\n\n");
            }
            case GameTime.EVENING -> {
                sb.append("【时间段】傍晚\n");
                sb.append("夕阳西下，天边染上橘红色。\n");
                sb.append("人们开始收拾回家，商店陆续关门。\n\n");
            }
            case GameTime.NIGHT -> {
                sb.append("【时间段】夜晚\n");
                sb.append("夜幕降临，星光点点，周围变得昏暗。\n");
                sb.append("【夜间警告】夜间行动视野受限，某些行为可能引来危险。\n\n");
            }
        }

        // 夜间特殊提示
        if (gameTime.isNightTime()) {
            sb.append("【夜间提醒】\n");
            sb.append("- 夜间视野受限，感知检定可能有惩罚\n");
            sb.append("- 城镇内多数店铺已关门，野外可能遇到夜行生物\n");
            sb.append("- 长途旅行建议寻找安全地点休息\n\n");
        }

        // 深夜特别提醒
        if (gameTime.getGameHour() >= 22 || gameTime.getGameHour() < 5) {
            sb.append("【深夜警告】已是深夜，长时间活动可能导致疲劳累积。\n\n");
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
            sb.append("【战斗中】\n");
            sb.append("第 ").append(activeCombat.getCurrentRound()).append(" 回合\n\n");
        } else {
            sb.append("【战斗状态】目前不在战斗中\n\n");
        }
        
        // 3. 骰子历史（最近 5 次）- 以叙事风格呈现
        List<DndRoll> recentRolls = rollService.getRollHistory(sessionId, 5);
        if (!recentRolls.isEmpty()) {
            sb.append("【最近判定回顾】\n");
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
                        if (result == 20) sb.append(" [大成功]");
                        else if (result == 1) sb.append(" [大失败]");
                    } catch (NumberFormatException ignored) {}
                }
                sb.append("\n");
            }
            sb.append("\n");
        }
        
        // 4. 角色状态效果
        List<DndCondition> conditions = conditionService.getSessionConditions(sessionId);
        if (!conditions.isEmpty()) {
            sb.append("【角色状态】\n");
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
            sb.append("【当前场景：").append(activeMap.getName()).append("】\n");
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
            sb.append("【当前场景】无激活地图\n\n");
        }
        
        return sb.toString();
    }

    /**
     * 格式化角色卡信息（更具叙事性）
     */
    private String formatCharacterCard(DndCharacter c) {
        StringBuilder sb = new StringBuilder();
        sb.append("━━━━━━━━━━━━━━━━━━━━\n");
        sb.append("* ").append(c.getName());
        if (c.getRace() != null) sb.append(" | ").append(c.getRace());
        if (c.getSubrace() != null && !c.getSubrace().isBlank()) sb.append("(").append(c.getSubrace()).append(")");
        if (c.getCharacterClass() != null) sb.append(" ").append(c.getCharacterClass());
        if (c.getSubclass() != null && !c.getSubclass().isBlank()) sb.append("(").append(c.getSubclass()).append(")");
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
            if (currentHp <= c.getMaxHp() * 0.3) sb.append(" [危急]");
            else if (currentHp <= c.getMaxHp() * 0.5) sb.append(" [受伤]");
            sb.append("\n");
        }
        
        // AC 和速度（使用自动计算值）
        int ac = calculateArmorClass(c);
        StringBuilder def = new StringBuilder("防御：AC ").append(ac);
        if (c.getSpeed() != null) def.append(" | 速度 ").append(c.getSpeed()).append("ft");
        if (c.getShieldType() != null && !c.getShieldType().isBlank()) {
            def.append(" | 盾牌").append(c.getShieldType());
        }
        sb.append(def.toString()).append("\n");
        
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
        
        // 熟练加值
        int prof = getProfBonus(c.getLevel());
        sb.append("熟练加值：+").append(prof).append("\n");

        // 被动感知
        if (c.getPassivePerception() != null) {
            sb.append("被动感知：").append(c.getPassivePerception()).append("\n");
        }
        
        // 豁免修正值（带数值）
        if (c.getSavingThrowsJson() != null && !c.getSavingThrowsJson().isBlank()) {
            sb.append("豁免修正：");
            List<String> saveMods = new ArrayList<>();
            String[] saveList = c.getSavingThrowsJson().split("[,，]");
            for (String s : saveList) {
                s = s.trim();
                if (s.isBlank()) continue;
                String mod = calcSaveModifier(c, s);
                saveMods.add(s + "(" + mod + ")");
            }
            sb.append(String.join(" | ", saveMods)).append("\n");
        }
        
        // 熟练技能修正值（带数值）
        if (c.getProficientSkills() != null && !c.getProficientSkills().isBlank()) {
            sb.append("技能熟练修正：");
            List<String> skillMods = new ArrayList<>();
            String[] profSkills = c.getProficientSkills().split("[,，]");
            for (String s : profSkills) {
                s = s.trim();
                if (s.isBlank()) continue;
                String mod = calcSkillModifier(c, s);
                skillMods.add(s + "(" + mod + ")");
            }
            sb.append(String.join(" | ", skillMods)).append("\n");
        }
        
        // 施法属性、法术DC、法术攻击加值
        if (c.getSpellcastingAbility() != null && !c.getSpellcastingAbility().isBlank()) {
            sb.append("施法属性：").append(c.getSpellcastingAbility());
            if (c.getSpellSaveDc() != null) sb.append(" | 法术DC ").append(c.getSpellSaveDc());
            if (c.getSpellAttackBonus() != null) sb.append(" | 攻击+").append(c.getSpellAttackBonus());
            sb.append("\n");
            // 法术位
            StringBuilder spellSlotSb = new StringBuilder("法术位：");
            boolean hasSlots = false;
            for (int i = 1; i <= 9; i++) {
                try {
                    int slots = switch (i) {
                        case 1 -> c.getSpellSlot1() != null ? c.getSpellSlot1() : 0;
                        case 2 -> c.getSpellSlot2() != null ? c.getSpellSlot2() : 0;
                        case 3 -> c.getSpellSlot3() != null ? c.getSpellSlot3() : 0;
                        case 4 -> c.getSpellSlot4() != null ? c.getSpellSlot4() : 0;
                        case 5 -> c.getSpellSlot5() != null ? c.getSpellSlot5() : 0;
                        case 6 -> c.getSpellSlot6() != null ? c.getSpellSlot6() : 0;
                        case 7 -> c.getSpellSlot7() != null ? c.getSpellSlot7() : 0;
                        case 8 -> c.getSpellSlot8() != null ? c.getSpellSlot8() : 0;
                        case 9 -> c.getSpellSlot9() != null ? c.getSpellSlot9() : 0;
                        default -> 0;
                    };
                    if (slots > 0) {
                        spellSlotSb.append(i).append("环:").append(slots).append(" ");
                        hasSlots = true;
                    }
                } catch (Exception ignored) {}
            }
            if (hasSlots) sb.append(spellSlotSb.toString().trim()).append("\n");
        }
        
        // 已知法术
        if (c.getKnownSpells() != null && !c.getKnownSpells().isBlank()) {
            sb.append("已知法术：").append(formatSkillsOrSpells(c.getKnownSpells())).append("\n");
        }
        
        // 语言
        StringBuilder langSb = new StringBuilder();
        if (c.getLanguages() != null && !c.getLanguages().isBlank()) langSb.append(c.getLanguages());
        if (c.getExoticLanguages() != null && !c.getExoticLanguages().isBlank()) {
            if (!langSb.isEmpty()) langSb.append("、");
            langSb.append(c.getExoticLanguages());
        }
        if (!langSb.isEmpty()) sb.append("语言：").append(langSb).append("\n");
        
        // 职业/种族/背景特性
        if (c.getClassFeatures() != null && !c.getClassFeatures().isBlank()) {
            sb.append("职业特性：").append(formatSkillsOrSpells(c.getClassFeatures())).append("\n");
        }
        if (c.getRaceFeatures() != null && !c.getRaceFeatures().isBlank()) {
            sb.append("种族特性：").append(formatSkillsOrSpells(c.getRaceFeatures())).append("\n");
        }

        // 专长
        if (c.getFeats() != null && !c.getFeats().isBlank()) {
            sb.append("专长：").append(c.getFeats()).append("\n");
        }
        
        // 装备抗性
        if (c.getEquipResistances() != null && !c.getEquipResistances().isBlank()) {
            sb.append("伤害抗性：").append(c.getEquipResistances()).append("\n");
        }
        
        // 装备效果
        if ((c.getEquipAcBonus() != null && c.getEquipAcBonus() > 0) ||
            (c.getEquipSavingThrowBonus() != null && c.getEquipSavingThrowBonus() > 0)) {
            StringBuilder effSb = new StringBuilder("装备加成：");
            if (c.getEquipAcBonus() != null && c.getEquipAcBonus() > 0) effSb.append("AC+").append(c.getEquipAcBonus()).append(" ");
            if (c.getEquipSavingThrowBonus() != null && c.getEquipSavingThrowBonus() > 0) effSb.append("豁免+").append(c.getEquipSavingThrowBonus()).append(" ");
            sb.append(effSb.toString().trim()).append("\n");
        }
        if (c.getEquipSpecialAbilities() != null && !c.getEquipSpecialAbilities().isBlank()) {
            sb.append("装备特殊能力：").append(c.getEquipSpecialAbilities()).append("\n");
        }
        
        // 装备（如果有）
        StringBuilder equipSb = new StringBuilder();
        if (c.getWeaponMain() != null && !c.getWeaponMain().isBlank()) equipSb.append(c.getWeaponMain());
        if (c.getWeaponOff() != null && !c.getWeaponOff().isBlank()) {
            if (!equipSb.isEmpty()) equipSb.append(" + ");
            equipSb.append(c.getWeaponOff());
        }
        if (c.getEquipTorsoArmor() != null && !c.getEquipTorsoArmor().isBlank()) {
            if (!equipSb.isEmpty()) equipSb.append(" + ");
            equipSb.append(c.getEquipTorsoArmor());
        }
        if (c.getEquipment() != null && !c.getEquipment().isBlank()) {
            if (!equipSb.isEmpty()) equipSb.append(" | ");
            equipSb.append(c.getEquipment());
        }
        if (!equipSb.isEmpty()) sb.append("武器/装备：").append(equipSb).append("\n");
        
        // 背景信息
        if (c.getBackground() != null && !c.getBackground().isBlank()) {
            sb.append("背景：").append(c.getBackground()).append("\n");
        }
        if (c.getIdeal() != null && !c.getIdeal().isBlank()) sb.append("理想：").append(c.getIdeal()).append("\n");
        if (c.getBond() != null && !c.getBond().isBlank()) sb.append("牵绊：").append(c.getBond()).append("\n");
        if (c.getFlaw() != null && !c.getFlaw().isBlank()) sb.append("缺点：").append(c.getFlaw()).append("\n");
        
        // 背景故事（简短）
        if (c.getBackstory() != null && !c.getBackstory().isBlank()) {
            String bg = c.getBackstory().length() > 80 
                    ? c.getBackstory().substring(0, 80) + "..." 
                    : c.getBackstory();
            sb.append("故事：").append(bg).append("\n");
        }
        
        // 背包
        if (c.getBackpack() != null && !c.getBackpack().isBlank()) {
            sb.append("背包物品：").append(c.getBackpack()).append("\n");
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
     * 计算属性调整值（返回字符串格式）
     */
    private String calcMod(Integer val) {
        if (val == null) return "+0";
        int mod = (val - 10) / 2;
        return mod >= 0 ? "+" + mod : String.valueOf(mod);
    }

    /**
     * 计算属性调整值（返回int）
     */
    private int calcModInt(Integer val) {
        if (val == null) return 0;
        return (val - 10) / 2;
    }

    /**
     * 根据等级计算熟练加值
     */
    private int getProfBonus(Integer level) {
        if (level == null) return 2;
        if (level >= 17) return 6;
        if (level >= 13) return 5;
        if (level >= 9) return 4;
        if (level >= 5) return 3;
        return 2;
    }

    /**
     * 根据护甲类型计算护甲等级（D&D 5e 规则）
     * 
     * 护甲类型对应的AC计算：
     * - 无甲/布衣：10 + DEX修正
     * - 皮甲(Padded/Leather)：11 + DEX修正
     * - 镶钉皮甲(Studded Leather)：12 + DEX修正
     * - 中型甲(Hide/Chain Shirt/Scale Mail/Breastplate/Half Plate)：基础AC + min(DEX修正, +2)
     * - 重型甲(Ring Mail/Chain Mail/Splint/Plate)：固定AC，不加DEX
     * - 天生护甲(Natural)：基础AC + DEX修正(可能有上限)
     * - 法师护甲(Mage Armor)：13 + DEX修正
     * 
     * 最终 AC = 护甲AC + 盾牌加值 + 装备AC加值(equipAcBonus)
     */
    private int calculateArmorClass(DndCharacter c) {
        int dexMod = calcModInt(c.getDexterity());
        int baseAc = 10; // 默认无甲
        int maxDex = 99; // 无上限

        String torsoArmor = c.getEquipTorsoArmor();
        if (torsoArmor != null && !torsoArmor.isBlank()) {
            String armorLower = torsoArmor.toLowerCase();
            
            // 轻甲：允许全部DEX修正
            if (armorLower.contains("皮甲") || armorLower.contains("padded") || armorLower.contains("leather") || armorLower.contains("布甲") || armorLower.contains("robes")) {
                if (armorLower.contains("镶钉") || armorLower.contains("studded")) {
                    baseAc = 12; // 镶钉皮甲
                } else if (armorLower.contains("皮甲") || armorLower.contains("leather") || armorLower.contains("padded")) {
                    baseAc = armorLower.contains("padded") ? 11 : 11; // 皮甲11，镶钉皮甲12
                } else {
                    baseAc = 10; // 布衣/法袍
                }
                maxDex = 99;
            }
            // 中型甲：DEX上限+2
            else if (armorLower.contains("hide") || armorLower.contains("兽皮") ||
                     armorLower.contains("chain shirt") || armorLower.contains("锁子衬衫") ||
                     armorLower.contains("scale mail") || armorLower.contains("鳞甲") ||
                     armorLower.contains("breastplate") || armorLower.contains("胸甲") ||
                     armorLower.contains("half plate") || armorLower.contains("半身甲")) {
                if (armorLower.contains("hide") || armorLower.contains("兽皮")) baseAc = 12;
                else if (armorLower.contains("chain shirt") || armorLower.contains("锁子衬衫")) baseAc = 13;
                else if (armorLower.contains("scale mail") || armorLower.contains("鳞甲")) baseAc = 14;
                else if (armorLower.contains("breastplate") || armorLower.contains("胸甲")) baseAc = 14;
                else if (armorLower.contains("half plate") || armorLower.contains("半身甲")) baseAc = 15;
                else baseAc = 13;
                maxDex = 2;
            }
            // 重型甲：不加DEX
            else if (armorLower.contains("ring mail") || armorLower.contains("环甲") ||
                     armorLower.contains("chain mail") || armorLower.contains("锁子甲") ||
                     armorLower.contains("splint") || armorLower.contains("扎甲") ||
                     armorLower.contains("plate") || armorLower.contains("板甲")) {
                if (armorLower.contains("ring mail") || armorLower.contains("环甲")) baseAc = 14;
                else if (armorLower.contains("chain mail") || armorLower.contains("锁子甲")) baseAc = 16;
                else if (armorLower.contains("splint") || armorLower.contains("扎甲")) baseAc = 17;
                else if (armorLower.contains("plate") || armorLower.contains("板甲")) baseAc = 18;
                else baseAc = 16;
                maxDex = 0; // 重型甲不加DEX
                dexMod = 0;
            }
            // 天生护甲
            else if (armorLower.contains("natural") || armorLower.contains("天生")) {
                baseAc = c.getArmorClass() != null ? c.getArmorClass() : 10;
                maxDex = 99;
            }
            // 其他特殊护甲：使用设定值
            else {
                baseAc = c.getArmorClass() != null ? c.getArmorClass() : 10;
                maxDex = 99;
            }
        } else {
            // 无护甲，如果有 classFeatures 包含天生护甲/法师护甲等
            baseAc = c.getArmorClass() != null ? c.getArmorClass() : 10;
        }

        // 应用 DEX 修正值（受上限限制）
        int effectiveDex = Math.min(dexMod, maxDex);
        int ac = baseAc + effectiveDex;

        // 盾牌加值
        int shieldBonus = 0;
        if (c.getShieldType() != null) {
            switch (c.getShieldType()) {
                case "wooden_shield": shieldBonus = 1; break;
                case "shield_2": shieldBonus = 2; break;
                case "shield_3": shieldBonus = 3; break;
                case "shield_4": shieldBonus = 4; break;
                case "shield_5": shieldBonus = 5; break;
                case "custom": shieldBonus = c.getShieldBonus() != null ? c.getShieldBonus() : 0; break;
            }
        }
        ac += shieldBonus;

        // 装备AC加值（魔法物品等）
        if (c.getEquipAcBonus() != null) {
            ac += c.getEquipAcBonus();
        }

        return ac;
    }

    /**
     * 计算 AiCharacter 的护甲等级
     */
    private int calculateArmorClassForAi(AiCharacter c) {
        int dexMod = calcModInt(c.getDexterity());
        int baseAc = 10;
        int maxDex = 99;

        String torsoArmor = c.getEquipTorsoArmor();
        if (torsoArmor != null && !torsoArmor.isBlank()) {
            String armorLower = torsoArmor.toLowerCase();
            if (armorLower.contains("镶钉") || armorLower.contains("studded")) {
                baseAc = 12;
            } else if (armorLower.contains("皮甲") || armorLower.contains("leather") || armorLower.contains("padded")) {
                baseAc = 11;
            } else if (armorLower.contains("hide") || armorLower.contains("兽皮")) {
                baseAc = 12; maxDex = 2;
            } else if (armorLower.contains("chain shirt") || armorLower.contains("锁子衬衫")) {
                baseAc = 13; maxDex = 2;
            } else if (armorLower.contains("scale mail") || armorLower.contains("鳞甲")) {
                baseAc = 14; maxDex = 2;
            } else if (armorLower.contains("breastplate") || armorLower.contains("胸甲")) {
                baseAc = 14; maxDex = 2;
            } else if (armorLower.contains("half plate") || armorLower.contains("半身甲")) {
                baseAc = 15; maxDex = 2;
            } else if (armorLower.contains("ring mail") || armorLower.contains("环甲")) {
                baseAc = 14; maxDex = 0; dexMod = 0;
            } else if (armorLower.contains("chain mail") || armorLower.contains("锁子甲")) {
                baseAc = 16; maxDex = 0; dexMod = 0;
            } else if (armorLower.contains("splint") || armorLower.contains("扎甲")) {
                baseAc = 17; maxDex = 0; dexMod = 0;
            } else if (armorLower.contains("plate") || armorLower.contains("板甲")) {
                baseAc = 18; maxDex = 0; dexMod = 0;
            } else {
                baseAc = c.getArmorClass() != null ? c.getArmorClass() : 10;
            }
        } else {
            baseAc = c.getArmorClass() != null ? c.getArmorClass() : 10;
        }

        int effectiveDex = Math.min(dexMod, maxDex);
        int ac = baseAc + effectiveDex;

        // 盾牌
        int shieldBonus = 0;
        if (c.getShieldType() != null) {
            switch (c.getShieldType()) {
                case "wooden_shield": shieldBonus = 1; break;
                case "shield_2": shieldBonus = 2; break;
                case "shield_3": shieldBonus = 3; break;
                case "shield_4": shieldBonus = 4; break;
                case "shield_5": shieldBonus = 5; break;
                case "custom": shieldBonus = c.getShieldBonus() != null ? c.getShieldBonus() : 0; break;
            }
        }
        ac += shieldBonus;

        if (c.getEquipAcBonus() != null) ac += c.getEquipAcBonus();
        return ac;
    }

    /**
     * 计算豁免修正值
     * @return 修正值（含符号的字符串）
     */
    private String calcSaveModifier(DndCharacter c, String ability) {
        int mod = calcModInt(getAbilityScore(c, ability));
        int prof = getProfBonus(c.getLevel());
        if (isSaveProficient(c, ability)) mod += prof;
        return mod >= 0 ? "+" + mod : String.valueOf(mod);
    }

    /**
     * 计算技能修正值
     * @return 修正值（含符号的字符串）
     */
    private String calcSkillModifier(DndCharacter c, String skillId) {
        String ability = skillToAbility(skillId);
        int mod = calcModInt(getAbilityScore(c, ability));
        int prof = getProfBonus(c.getLevel());
        if (isSkillProficient(c, skillId)) mod += prof;
        return mod >= 0 ? "+" + mod : String.valueOf(mod);
    }

    /**
     * 计算 AiCharacter 的技能修正值
     */
    private String calcSkillModifierForAi(AiCharacter c, String skillId) {
        String ability = skillToAbility(skillId);
        int mod = calcModInt(getAbilityScoreForAi(c, ability));
        int prof = getProfBonus(c.getLevel());
        if (isSkillProficientForAi(c, skillId)) mod += prof;
        return mod >= 0 ? "+" + mod : String.valueOf(mod);
    }

    /**
     * 计算被动感知 = 10 + 感知修正值 + 熟练加值(如果熟练)
     */
    private int calculatePassivePerception(DndCharacter c) {
        int wisMod = calcModInt(c.getWisdom());
        int prof = isSkillProficient(c, "PERCEPTION") ? getProfBonus(c.getLevel()) : 0;
        return 10 + wisMod + prof;
    }

    /**
     * 自动计算法术DC和法术攻击加值
     * 法术DC = 8 + 熟练加值 + 施法属性修正值
     * 法术攻击加值 = 熟练加值 + 施法属性修正值
     */
    private void calculateSpellStats(DndCharacter c) {
        String spellAbility = c.getSpellcastingAbility();
        if (spellAbility == null || spellAbility.isBlank()) return;
        
        int abilityMod = calcModInt(getAbilityScore(c, spellAbility));
        int prof = getProfBonus(c.getLevel());
        
        // 仅在未手动设置时自动计算
        if (c.getSpellSaveDc() == null) {
            c.setSpellSaveDc(8 + prof + abilityMod);
        }
        if (c.getSpellAttackBonus() == null) {
            c.setSpellAttackBonus(prof + abilityMod);
        }
    }

    /**
     * 自动计算 AiCharacter 的被动感知
     */
    private int calculatePassivePerceptionForAi(AiCharacter c) {
        int wisMod = calcModInt(c.getWisdom());
        int prof = isSkillProficientForAi(c, "PERCEPTION") ? getProfBonus(c.getLevel()) : 0;
        return 10 + wisMod + prof;
    }

    /**
     * 自动计算 AiCharacter 的法术DC和法术攻击加值
     */
    private void calculateSpellStatsForAi(AiCharacter c) {
        String spellAbility = c.getSpellcastingAbility();
        if (spellAbility == null || spellAbility.isBlank()) return;
        
        int abilityMod = calcModInt(getAbilityScoreForAi(c, spellAbility));
        int prof = getProfBonus(c.getLevel());
        
        if (c.getSpellSaveDc() == null) {
            c.setSpellSaveDc(8 + prof + abilityMod);
        }
        if (c.getSpellAttackBonus() == null) {
            c.setSpellAttackBonus(prof + abilityMod);
        }
    }

    // ========== 辅助方法 ==========

    private int getAbilityScore(DndCharacter c, String ability) {
        if (ability == null) return 10;
        switch (ability.toUpperCase()) {
            case "STR": return c.getStrength() != null ? c.getStrength() : 10;
            case "DEX": return c.getDexterity() != null ? c.getDexterity() : 10;
            case "CON": return c.getConstitution() != null ? c.getConstitution() : 10;
            case "INT": return c.getIntelligence() != null ? c.getIntelligence() : 10;
            case "WIS": return c.getWisdom() != null ? c.getWisdom() : 10;
            case "CHA": return c.getCharisma() != null ? c.getCharisma() : 10;
            default: return 10;
        }
    }

    private int getAbilityScoreForAi(AiCharacter c, String ability) {
        if (ability == null) return 10;
        switch (ability.toUpperCase()) {
            case "STR": return c.getStrength() != null ? c.getStrength() : 10;
            case "DEX": return c.getDexterity() != null ? c.getDexterity() : 10;
            case "CON": return c.getConstitution() != null ? c.getConstitution() : 10;
            case "INT": return c.getIntelligence() != null ? c.getIntelligence() : 10;
            case "WIS": return c.getWisdom() != null ? c.getWisdom() : 10;
            case "CHA": return c.getCharisma() != null ? c.getCharisma() : 10;
            default: return 10;
        }
    }

    /**
     * 技能ID → 关联属性的映射
     */
    private String skillToAbility(String skillId) {
        if (skillId == null) return "INT";
        switch (skillId.toUpperCase()) {
            case "ATHLETICS": return "STR";
            case "ACROBATICS": case "SLEIGHT_OF_HAND": case "STEALTH": return "DEX";
            case "ARCANA": case "HISTORY": case "INVESTIGATION": case "NATURE": case "RELIGION": return "INT";
            case "ANIMAL_HANDLING": case "INSIGHT": case "MEDICINE": case "PERCEPTION": case "SURVIVAL": return "WIS";
            case "DECEPTION": case "INTIMIDATION": case "PERFORMANCE": case "PERSUASION": return "CHA";
            default: return "INT";
        }
    }

    /**
     * 检查豁免是否熟练（DndCharacter）
     */
    private boolean isSaveProficient(DndCharacter c, String ability) {
        String saves = c.getSavingThrowsJson();
        if (saves == null || saves.isBlank()) {
            saves = c.getSavingThrows(); // 兼容字段
        }
        if (saves == null || saves.isBlank()) return false;
        return saves.toUpperCase().contains(ability.toUpperCase());
    }

    /**
     * 检查技能是否熟练（DndCharacter）
     */
    private boolean isSkillProficient(DndCharacter c, String skillId) {
        String skills = c.getProficientSkills();
        if (skills == null || skills.isBlank()) return false;
        String[] parts = skills.toUpperCase().split(",");
        for (String s : parts) {
            if (s.trim().equals(skillId.toUpperCase())) return true;
        }
        return false;
    }

    /**
     * 检查技能是否熟练（AiCharacter）
     */
    private boolean isSkillProficientForAi(AiCharacter c, String skillId) {
        String skills = c.getSkills();
        if (skills == null || skills.isBlank()) return false;
        // 支持逗号分隔和JSON数组格式
        String upper = skills.toUpperCase();
        if (upper.contains(skillId.toUpperCase())) return true;
        // 也检查 selectedSkills 字段（如果以JSON数组形式存储）
        try {
            if (skills.trim().startsWith("[")) {
                List<String> list = objectMapper.readValue(skills, List.class);
                for (String s : list) {
                    if (s.trim().equalsIgnoreCase(skillId)) return true;
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    /**
     * 职业默认豁免熟练
     */
    private String getDefaultSaveProficiencies(String charClass) {
        if (charClass == null) return "";
        switch (charClass.toUpperCase()) {
            case "BARBARIAN": case "野蛮人": return "STR,CON";
            case "BARD": case "吟游诗人": return "DEX,CHA";
            case "CLERIC": case "牧师": return "WIS,CHA";
            case "DRUID": case "德鲁伊": return "INT,WIS";
            case "FIGHTER": case "战士": return "STR,CON";
            case "MONK": case "武僧": return "STR,DEX";
            case "PALADIN": case "圣武士": return "WIS,CHA";
            case "RANGER": case "游侠": return "STR,DEX";
            case "ROGUE": case "盗贼": return "DEX,INT";
            case "SORCERER": case "术士": return "CON,CHA";
            case "WARLOCK": case "契术师": return "WIS,CHA";
            case "WIZARD": case "法师": return "INT,WIS";
            default: return "";
        }
    }

    /**
     * 施法职业对应的默认施法属性
     */
    private String getDefaultSpellAbility(String charClass) {
        if (charClass == null) return null;
        switch (charClass.toUpperCase()) {
            case "CLERIC": case "牧师": return "WIS";
            case "DRUID": case "德鲁伊": return "WIS";
            case "WIZARD": case "法师": return "INT";
            case "SORCERER": case "术士": return "CHA";
            case "WARLOCK": case "契术师": return "CHA";
            case "BARD": case "吟游诗人": return "CHA";
            case "PALADIN": case "圣武士": return "CHA";
            case "RANGER": case "游侠": return "WIS";
            case "ARTIFICER": return "INT";
            default: return null;
        }
    }

    /**
     * 构建NPC系统提示词（整合版）
     * 1. 使用PromptAssemblyService构建DND角色层
     * 2. 注入恋人关系Prompt层
     * 3. 根据恋人状态调整行为指令
     *
     * @param npc NPC角色
     * @param relation 玩家与NPC的关系（可为null）
     * @param username 用户名
     * @return 完整的NPC系统提示词
     */
    private String buildNpcSystemPrompt(DndCharacter npc, CharacterRelation relation, String username) {
        StringBuilder sb = new StringBuilder();
        
        // 第一部分：D&D角色基础信息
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
        
        // 示例对话（帮助 AI 理解角色说话风格）
        if (npc.getExampleDialogue() != null && !npc.getExampleDialogue().isBlank()) {
            try {
                com.fasterxml.jackson.core.type.TypeReference<java.util.List<java.util.Map<String, String>>> typeRef =
                    new com.fasterxml.jackson.core.type.TypeReference<>() {};
                java.util.List<java.util.Map<String, String>> dialogues =
                    objectMapper.readValue(npc.getExampleDialogue(), typeRef);
                if (!dialogues.isEmpty()) {
                    sb.append("【对话示例】\n");
                    sb.append("<example>\n");
                    for (java.util.Map<String, String> turn : dialogues) {
                        String role = turn.getOrDefault("role", "user");
                        String content = turn.getOrDefault("content", "");
                        if ("assistant".equalsIgnoreCase(role)) {
                            sb.append(npc.getName()).append("：").append(content).append("\n");
                        } else {
                            sb.append("玩家：").append(content).append("\n");
                        }
                    }
                    sb.append("</example>\n\n");
                }
            } catch (Exception e) {
                log.debug("NPC示例对话解析失败，跳过注入: {}", e.getMessage());
            }
        }
        
        // 对话规则
        sb.append("【对话要求】\n");
        sb.append("1. 始终以第一人称「我」来回应，用符合角色性格的方式说话\n");
        sb.append("2. 回复长度适中（50-150字），对话自然流畅\n");
        sb.append("3. 根据你的性格和背景来决定对玩家的态度\n");
        sb.append("4. 可以提供信息、建议、警告或挑战，但不会直接透露秘密\n");
        sb.append("5. 你的言行应该符合你的种族、职业和性格设定\n");
        
        // ========== 情感系统：恋人关系层 ==========
        // 根据关系类型注入不同的Prompt层
        if (relation != null) {
            try {
                String aiCharacterIdForRelation = findAiCharacterIdByName(npc.getName());
                if (aiCharacterIdForRelation != null) {
                    aiCharacterRepository.findByCharacterId(aiCharacterIdForRelation).ifPresent(aiChar -> {
                        // 将AiCharacter转换为DndCharacter后构建恋人关系Prompt
                        DndCharacter dndChar = characterMappingService.toDndCharacter(aiChar, npc.getSessionId());
                        String relationPrompt = relationPromptService.buildPrompt(dndChar, relation, "DND");
                        if (relationPrompt != null && !relationPrompt.isBlank()) {
                            sb.append("\n\n").append(relationPrompt);
                        }
                    });
                }
            } catch (Exception e) {
                log.debug("NPC恋人关系Prompt构建失败: {}", e.getMessage());
            }
        }
        
        return sb.toString();
    }

    /**
     * 根据场景类型和恋人关系确定最终使用的场景
     * 恋人关系优先：LOVER → ROMANCE/ADULT
     */
    private String determineEffectiveScene(SceneDetectorService.SceneType sceneType, CharacterRelation relation) {
        // 如果是恋人关系，优先使用ROMANCE场景
        if (relation != null && CharacterRelation.RELATION_LOVER.equalsIgnoreCase(relation.getRelationType())) {
            String loverStatus = relation.getLoverStatus();
            
            // 根据恋人状态选择场景
            if (CharacterRelation.LOVER_FORCED.equalsIgnoreCase(loverStatus) 
                || CharacterRelation.LOVER_FEARFUL.equalsIgnoreCase(loverStatus)) {
                // 强迫/恐惧关系 → 情感场景
                return AiRoutingService.SCENE_EMOTIONAL;
            } else if (CharacterRelation.LOVER_ANXIOUS.equalsIgnoreCase(loverStatus)) {
                // 焦虑关系 → 情感场景
                return AiRoutingService.SCENE_EMOTIONAL;
            } else {
                // 健康恋人 → ROMANCE场景
                return AiRoutingService.SCENE_ROMANCE;
            }
        }
        
        // 非恋人关系：根据检测到的场景类型选择
        return switch (sceneType) {
            case ADULT -> AiRoutingService.SCENE_ADULT;
            case EMOTIONAL -> AiRoutingService.SCENE_EMOTIONAL;
            case DND -> AiRoutingService.SCENE_DND;
            default -> AiRoutingService.SCENE_DND;
        };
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

        // 性格与说话风格（控制NPC对话风格）
        boolean hasPersonalityInfo = false;
        StringBuilder personalityInfo = new StringBuilder();

        if (player.getPersonality() != null && !player.getPersonality().isBlank()) {
            personalityInfo.append("性格：").append(player.getPersonality()).append("\n");
            hasPersonalityInfo = true;
        }
        if (player.getSpeakingStyle() != null && !player.getSpeakingStyle().isBlank()) {
            personalityInfo.append("说话风格：").append(player.getSpeakingStyle()).append("\n");
            hasPersonalityInfo = true;
        }
        if (player.getCatchphrase() != null && !player.getCatchphrase().isBlank()) {
            personalityInfo.append("口头禅：").append(player.getCatchphrase()).append("\n");
            hasPersonalityInfo = true;
        }
        if (player.getSpeakingHabit() != null && !player.getSpeakingHabit().isBlank()) {
            personalityInfo.append("说话习惯：").append(player.getSpeakingHabit()).append("\n");
            hasPersonalityInfo = true;
        }
        if (player.getToneOfVoice() != null && !player.getToneOfVoice().isBlank()) {
            personalityInfo.append("语气：").append(player.getToneOfVoice()).append("\n");
            hasPersonalityInfo = true;
        }
        if (player.getLanguageStyle() != null && !player.getLanguageStyle().isBlank()) {
            personalityInfo.append("语言风格：").append(player.getLanguageStyle()).append("\n");
            hasPersonalityInfo = true;
        }
        if (player.getSurfacePersonality() != null && !player.getSurfacePersonality().isBlank()) {
            personalityInfo.append("表面性格：").append(player.getSurfacePersonality()).append("\n");
            hasPersonalityInfo = true;
        }
        if (player.getInnerPersonality() != null && !player.getInnerPersonality().isBlank()) {
            personalityInfo.append("内在性格：").append(player.getInnerPersonality()).append("\n");
            hasPersonalityInfo = true;
        }
        if (hasPersonalityInfo) {
            sb.append("\n【性格与说话风格】\n").append(personalityInfo);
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

    /**
     * 调用AI流式对话
     *
     * @param context 对话上下文
     * @param emitter SSE发射器
     * @param characterId 角色ID
     * @param characterName 角色名称
     * @param characterType 角色类型（DM/NPC/PLAYER）
     * @param sceneType 场景类型（可为空，使用默认DND场景）
     * @param relation 玩家与角色关系（用于恋人场景切换）
     * @return AI响应文本
     */
    private String callAiStream(List<Map<String, String>> context, SseEmitter emitter,
                                String characterId, String characterName, String characterType,
                                String sceneType, CharacterRelation relation) {
        // 使用 AiRoutingService 获取路由
        String preferredModel = null;
        if (characterId != null && !characterId.isBlank()) {
            preferredModel = aiCharacterRepository.findByCharacterId(characterId)
                    .map(AiCharacter::getPreferredModel)
                    .orElse(null);
        }
        
        // 确定最终场景类型
        String effectiveScene = sceneType;
        if (effectiveScene == null || effectiveScene.isBlank()) {
            effectiveScene = "DM".equals(characterType) ? AiRoutingService.SCENE_DND : AiRoutingService.SCENE_DND;
        }
        
        // 确定关系类型（用于路由）
        String relationType = null;
        if (relation != null && CharacterRelation.RELATION_LOVER.equalsIgnoreCase(relation.getRelationType())) {
            relationType = AiRoutingService.RELATION_LOVER;
        }
        
        // 获取路由结果（整合场景检测、恋人关系、角色偏好）
        AiRoutingService.RouteResult routeResult = aiRoutingService.resolveRoute(effectiveScene, relationType, preferredModel);
        
        log.debug("AI路由决策: character={}, scene={}, relation={}, model={}, routeType={}",
            characterName, effectiveScene, relationType, routeResult.getModelName(), routeResult.getRouteType());
        
        // 获取 provider 配置
        AiProviderConfig.ProviderSettings provider = aiProviderConfig.getProvider(routeResult.getProvider());
        log.info("DND AI路由决策: provider={}, model={}, configured={}, apiUrl={}", 
            routeResult.getProvider(), routeResult.getModelName(), 
            provider != null && provider.isConfigured(),
            provider != null ? provider.getApiUrl() : "null");
        
        if (provider == null || !provider.isConfigured()) {
            log.warn("AI API Key 未配置或provider无效: provider={}, configured={}", 
                routeResult.getProvider(), provider != null ? provider.isConfigured() : "null");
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
            requestBody.put("model", routeResult.getModelName());
            requestBody.put("max_tokens", routeResult.getMaxTokens() != null ? routeResult.getMaxTokens() : provider.getMaxTokens());
            requestBody.put("temperature", routeResult.getTemperature() != null ? routeResult.getTemperature().doubleValue() : provider.getTemperature());
            requestBody.put("stream", true);

            // 保留系统提示词（第一条），截断其余消息
            List<Map<String, String>> recentContext;
            if (context.size() > MAX_CONTEXT_MESSAGES) {
                // 第一条是 system，后面是历史消息
                recentContext = new ArrayList<>();
                recentContext.add(context.get(0)); // system prompt
                // 从历史消息中截取最近的 MAX_CONTEXT_MESSAGES-1 条
                int startIdx = Math.max(1, context.size() - (MAX_CONTEXT_MESSAGES - 1));
                recentContext.addAll(context.subList(startIdx, context.size()));
            } else {
                recentContext = context;
            }
            requestBody.put("messages", recentContext);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(provider.getApiKey());

            String jsonBody = objectMapper.writeValueAsString(requestBody);
            
            // DEBUG: 打印请求体
            log.info("DND AI请求体: {}", jsonBody);

            // 使用流式调用：逐行读取响应并实时发送 SSE 事件
            StringBuilder fullContent = new StringBuilder();

            try {
                // 创建带超时控制的 RestTemplate
                RequestCallback requestCallback = request -> {
                    request.getHeaders().putAll(headers);
                    try (OutputStreamWriter writer = new OutputStreamWriter(request.getBody(), StandardCharsets.UTF_8)) {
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
                log.error("DND AI 流式调用失败: provider={}, model={}, error={}", 
                    routeResult.getProvider(), routeResult.getModelName(), e.getMessage(), e);
                return fullContent.toString().isEmpty() ? null : fullContent.toString();
            }
        } catch (Exception e) {
            log.error("DND AI 调用失败: scene={}, error={}", effectiveScene, e.getMessage(), e);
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
        // 获取当前游戏时间
        GameTime gameTime = getOrCreateGameTime(sessionId);

        DndMessage message = DndMessage.builder()
                .sessionId(sessionId)
                .characterId(characterId)
                .characterName(characterName)
                .characterType(characterType)
                .content(content)
                .username(username)
                .createdAt(LocalDateTime.now())
                .gameYear(gameTime.getGameYear())
                .gameMonth(gameTime.getGameMonth())
                .gameDay(gameTime.getGameDay())
                .gameHour(gameTime.getGameHour())
                .gameMinute(gameTime.getGameMinute())
                .gameSecond(0)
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

    /**
     * 保存骰子检定结果消息到消息流
     * @param sessionId 会话ID
     * @param characterName 角色名称
     * @param actionName 检定名称（如"奥秘检定"）
     * @param expression 骰子表达式（如"1d20+3"）
     * @param totalResult 总结果
     * @param rollDetails 投掷详情
     * @param isSuccess 是否成功（可选）
     */
    public void saveRollResultMessage(String sessionId, String characterName, String actionName,
                                       String expression, int totalResult, String rollDetails, Boolean isSuccess) {
        StringBuilder content = new StringBuilder();
        content.append("【").append(actionName).append("】\n");
        content.append("[骰子] ").append(expression).append(" → ").append(totalResult);
        if (rollDetails != null && !rollDetails.isEmpty()) {
            content.append(" (").append(rollDetails).append(")");
        }
        if (isSuccess != null) {
            content.append(isSuccess ? " [成功]" : " [失败]");
        }
        
        saveDndMessage(sessionId, "SYSTEM", characterName, "ROLL", content.toString(), null);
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

                // 解析情感属性
                String personality = getJsonText(charNode, "personality", "");
                String speakingStyle = getJsonText(charNode, "speakingStyle", "");
                String backstory = getJsonText(charNode, "backstory", "");
                String motivation = getJsonText(charNode, "motivation", "");

                // 构建情感提示词
                String emotionalPrompt = buildEmotionalPromptForAi(
                        personality, speakingStyle, backstory, motivation);

                // 解析角色类型，支持多种类型
                String roleType = getJsonText(charNode, "type", "PARTNER").toUpperCase();
                // 支持: PARTNER, LOVER, ENEMY, NEUTRAL, NPC
                String finalType;
                switch (roleType) {
                    case "PARTNER" -> finalType = "PARTNER";
                    case "LOVER" -> finalType = "LOVER";
                    case "ENEMY" -> finalType = "ENEMY";
                    case "NEUTRAL" -> finalType = "NEUTRAL";
                    default -> finalType = "PARTNER";
                }
                
                // 解析角色外貌
                String appearance = getJsonText(charNode, "appearance", "");
                
                DndCharacter newChar = DndCharacter.builder()
                        .characterId("char-" + UUID.randomUUID().toString().substring(0, 8))
                        .type(finalType)  // 使用指定的角色类型
                        .sessionId(sessionId)
                        .createdBy(username)
                        .createdAt(LocalDateTime.now())
                        .name(getJsonText(charNode, "name", "神秘角色"))
                        .race(getJsonText(charNode, "race", "人类"))
                        .characterClass(getJsonText(charNode, "class", "平民"))
                        .level(getJsonInt(charNode, "level", 1))
                        .alignment(getJsonText(charNode, "alignment", "中立善良"))
                        .strength(getJsonInt(charNode, "strength", 10))
                        .dexterity(getJsonInt(charNode, "dexterity", 10))
                        .constitution(getJsonInt(charNode, "constitution", 10))
                        .intelligence(getJsonInt(charNode, "intelligence", 10))
                        .wisdom(getJsonInt(charNode, "wisdom", 10))
                        .charisma(getJsonInt(charNode, "charisma", 10))
                        .maxHp(getJsonInt(charNode, "maxHp", 10))
                        .currentHp(getJsonInt(charNode, "maxHp", 10))
                        .armorClass(getJsonInt(charNode, "armorClass", 10))
                        .speed(String.valueOf(getJsonInt(charNode, "speed", 30)))
                        .description(getJsonText(charNode, "description", ""))
                        .equipment(getJsonText(charNode, "equipment", ""))
                        .backpack(getJsonText(charNode, "backpack", ""))
                        .systemPrompt(emotionalPrompt)
                        .backstory(backstory)
                        .overallAppearance(appearance)
                        .surfacePersonality(personality)
                        .build();

                characterRepository.save(newChar);
                
                // 同时保存到 ai_characters 表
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
                aiChar.setCharacterType(finalType); // 使用指定的角色类型
                aiChar.setCreatedBy(username);
                aiChar.setCreatedAt(LocalDateTime.now());
                aiChar.setIsActive(true);
                aiChar.setOverallAppearance(appearance);
                aiChar.setSurfacePersonality(personality);
                aiChar.setIsLover("LOVER".equals(finalType)); // 爱人标记
                aiCharacterRepository.save(aiChar);
                
                // 如果是爱人(LOVER)类型，创建关系记录并同步到情感系统
                if ("LOVER".equals(finalType)) {
                    try {
                        DndNpcRelation relation = new DndNpcRelation();
                        relation.setCharacterId(newChar.getCharacterId());
                        relation.setUsername(username);
                        relation.setRelationType("LOVER");
                        relation.setImpression(50); // 初始印象值
                        relation.setLoverStatus("NORMAL"); // 默认正常恋人状态
                        relation.setKindCount(0);
                        relation.setCruelCount(0);
                        relation.setFlirtCount(0);
                        relation.setIsSoulmate(false);
                        npcRelationRepository.save(relation);
                        log.info("为爱人角色 {} 创建DndNpcRelation关系记录", newChar.getName());

                        // ========== 同步到CharacterRelation（情感对话系统） ==========
                        try {
                            CharacterRelation charRelation = characterRelationRepository
                                    .findByUsernameAndCharacterId(username, newChar.getCharacterId())
                                    .orElseGet(() -> {
                                        CharacterRelation cr = new CharacterRelation();
                                        cr.setRelationId(UUID.randomUUID().toString());
                                        cr.setUsername(username);
                                        cr.setCharacterId(newChar.getCharacterId());
                                        cr.setRelationType("LOVER");
                                        cr.setLoverStatus("NORMAL");
                                        cr.setImpression(50);
                                        cr.setRelationName("恋人");
                                        cr.setImpressionLevel("好友");
                                        cr.setTraumaResidue(100);
                                        cr.setKindCount(0);
                                        cr.setCruelCount(0);
                                        cr.setFlirtCount(0);
                                        cr.setWasForced(false);
                                        cr.setMetAt(LocalDateTime.now());
                                        return cr;
                                    });
                            // 如果已存在但不是LOVER，更新为LOVER
                            if (!"LOVER".equals(charRelation.getRelationType())) {
                                charRelation.setRelationType("LOVER");
                                charRelation.setLoverStatus("NORMAL");
                                charRelation.setRelationName("恋人");
                            }
                            characterRelationRepository.save(charRelation);
                            log.info("已同步爱人角色 {} 到CharacterRelation", newChar.getName());
                        } catch (Exception ex) {
                            log.warn("同步到CharacterRelation失败: {}", ex.getMessage());
                        }
                    } catch (Exception e) {
                        log.warn("创建爱人关系记录失败: {}", e.getMessage());
                    }
                }
                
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
        // 移除 [UPDATE_IMPRESSION]...[/UPDATE_IMPRESSION]
        cleaned = cleaned.replaceAll("(?i)\\[UPDATE_IMPRESSION\\][\\s\\S]*?\\[/UPDATE_IMPRESSION\\]", "");
        // 移除 [FORCE_LOVER]...[/FORCE_LOVER]
        cleaned = cleaned.replaceAll("(?i)\\[FORCE_LOVER\\][\\s\\S]*?\\[/FORCE_LOVER\\]", "");
        return cleaned.trim();
    }

    // ==================== 强迫恋人系统 ====================

    /**
     * 解析 DM 响应中的 [FORCE_LOVER] 指令，创建强迫恋人关系
     * @param dmResponse DM 的响应文本
     * @param sessionId 当前会话 ID
     * @param username 玩家用户名
     * @return 强迫恋人通知，如果无指令则返回 null
     */
    public String parseAndForceLover(String dmResponse, String sessionId, String username) {
        if (dmResponse == null || dmResponse.isBlank()) {
            return null;
        }

        // 匹配 [FORCE_LOVER]...[/FORCE_LOVER] 格式
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                "\\[FORCE_LOVER\\]\\s*\\{([\\s\\S]*?)\\}\\s*\\[/FORCE_LOVER\\]",
                java.util.regex.Pattern.CASE_INSENSITIVE
        );
        java.util.regex.Matcher matcher = pattern.matcher(dmResponse);

        StringBuilder results = new StringBuilder();
        int count = 0;

        while (matcher.find()) {
            try {
                String jsonContent = matcher.group(1);
                JsonNode node = objectMapper.readTree("{" + jsonContent.trim() + "}");

                String characterName = getJsonText(node, "characterName", null);
                String reason = getJsonText(node, "reason", "未知原因");
                String traumaLevel = getJsonText(node, "traumaLevel", "中");

                if (characterName == null || characterName.isBlank()) {
                    continue;
                }

                // 查找NPC角色
                DndCharacter npc = characterRepository.findAll().stream()
                        .filter(c -> c.getName().equals(characterName))
                        .filter(c -> c.getSessionId() == null || c.getSessionId().equals(sessionId))
                        .findFirst()
                        .orElse(null);

                if (npc == null) {
                    log.warn("强迫恋人失败：未找到角色 {}", characterName);
                    continue;
                }

                // 检查是否为DM角色
                if ("DM".equals(npc.getType()) || "DM".equals(npc.getCharacterType())) {
                    log.warn("不能对DM角色执行强迫恋人");
                    continue;
                }

                // 计算创伤值
                int traumaValue = switch (traumaLevel) {
                    case "轻" -> 20;
                    case "重" -> 60;
                    default -> 40; // 中
                };

                // 创建/更新 DndNpcRelation
                DndNpcRelation relation = npcRelationRepository
                        .findBySessionIdAndCharacterIdAndUsername(sessionId, npc.getCharacterId(), username)
                        .orElseGet(() -> DndNpcRelation.builder()
                                .sessionId(sessionId)
                                .characterId(npc.getCharacterId())
                                .characterName(npc.getName())
                                .username(username)
                                .impression(0)
                                .reputation(0)
                                .interactionCount(0)
                                .questsCompleted(0)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build());

                // 设置为强迫恋人状态
                relation.setRelationType("LOVER");
                relation.setLoverStatus("FORCED");
                relation.setImpression(Math.max(-30, relation.getImpression() - traumaValue)); // 印象下降
                relation.setWasForced(true);
                relation.setCruelCount(relation.getCruelCount() + 1);
                relation.setLastCruelActionAt(LocalDateTime.now());
                npcRelationRepository.save(relation);

                // 更新角色类型
                npc.setType("LOVER");
                npc.setCharacterType("LOVER");
                characterRepository.save(npc);

                // 同步到 CharacterRelation（情感系统）
                syncToCharacterRelation(username, npc.getCharacterId(), "LOVER", "FORCED", relation.getImpression(), traumaValue);

                count++;
                results.append(String.format("【%s】%s", npc.getName(),
                        traumaValue >= 50 ? "被强迫成为恋人，内心充满恐惧..." :
                        traumaValue >= 30 ? "在某种力量下成为了你的恋人..." :
                        "被迫成为了你的恋人"));

                log.info("DM 触发强迫恋人：角色 {} 被玩家 {} 强迫，原因是 {}", characterName, username, reason);

            } catch (Exception e) {
                log.warn("解析 [FORCE_LOVER] 指令失败: {}", e.getMessage());
            }
        }

        if (count > 0) {
            return results.toString();
        }
        return null;
    }

    /**
     * 同步到 CharacterRelation（情感对话系统）
     */
    private void syncToCharacterRelation(String username, String characterId, String relationType,
                                         String loverStatus, int impression, int traumaValue) {
        try {
            CharacterRelation charRelation = characterRelationRepository
                    .findByUsernameAndCharacterId(username, characterId)
                    .orElseGet(() -> {
                        CharacterRelation cr = new CharacterRelation();
                        cr.setRelationId(UUID.randomUUID().toString());
                        cr.setUsername(username);
                        cr.setCharacterId(characterId);
                        cr.setMetAt(LocalDateTime.now());
                        return cr;
                    });

            charRelation.setRelationType(relationType);
            charRelation.setLoverStatus(loverStatus);
            charRelation.setImpression(impression);
            charRelation.setRelationName("被迫恋人");
            charRelation.setImpressionLevel(CharacterRelation.calculateImpressionLevel(impression));
            charRelation.setWasForced(true);
            charRelation.setTraumaResidue(Math.max(0, 100 - traumaValue));
            charRelation.setCruelCount(charRelation.getCruelCount() + 1);
            charRelation.setLastCruelActionAt(LocalDateTime.now());
            characterRelationRepository.save(charRelation);

            log.info("已同步强迫恋人状态到CharacterRelation: {}", characterId);
        } catch (Exception e) {
            log.warn("同步CharacterRelation失败: {}", e.getMessage());
        }
    }

    /**
     * 构建AI创建角色的情感提示词
     */
    private String buildEmotionalPromptForAi(String personality, String speakingStyle,
                                              String backstory, String motivation) {
        if (personality.isEmpty() && speakingStyle.isEmpty() && motivation.isEmpty()) {
            return "";
        }
        return String.format("""
                
                【角色性格】
                %s
                
                【说话风格】
                %s
                
                【背景故事】
                %s
                
                【加入动机】
                %s
                
                请在对话中体现以上性格特点，保持角色一致性。
                """,
                personality.isEmpty() ? "性格未设定" : personality,
                speakingStyle.isEmpty() ? "说话平和" : speakingStyle,
                backstory.isEmpty() ? "背景未设定" : backstory,
                motivation.isEmpty() ? "原因不明" : motivation
        );
    }

    // ==================== NPC印象值系统 ====================

    /**
     * 解析 DM 响应中的 [UPDATE_IMPRESSION] 指令，更新NPC对玩家的印象值
     * @param dmResponse DM 的响应文本
     * @param sessionId 当前会话 ID
     * @param username 玩家用户名
     * @return 印象更新通知列表，如果无指令则返回 null
     */
    public List<String> parseAndUpdateImpressions(String dmResponse, String sessionId, String username) {
        if (dmResponse == null || dmResponse.isBlank()) {
            return null;
        }

        // 匹配 [UPDATE_IMPRESSION]...[/UPDATE_IMPRESSION] 格式
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                "\\[UPDATE_IMPRESSION\\]\\s*\\{([\\s\\S]*?)\\}\\s*\\[/UPDATE_IMPRESSION\\]",
                java.util.regex.Pattern.CASE_INSENSITIVE
        );
        java.util.regex.Matcher matcher = pattern.matcher(dmResponse);

        List<String> notifications = new ArrayList<>();

        while (matcher.find()) {
            try {
                String jsonContent = matcher.group(1);
                JsonNode impressionNode = objectMapper.readTree("{" + jsonContent.trim() + "}");

                String characterName = getJsonText(impressionNode, "characterName", null);
                Integer impressionDelta = getJsonInt(impressionNode, "impressionDelta", 0);
                String reason = getJsonText(impressionNode, "reason", "正常互动");

                if (characterName == null || characterName.isBlank()) {
                    continue;
                }

                // 查找NPC角色
                DndCharacter npc = characterRepository.findAll().stream()
                        .filter(c -> c.getName().equals(characterName))
                        .filter(c -> c.getSessionId() == null || c.getSessionId().equals(sessionId))
                        .findFirst()
                        .orElse(null);

                if (npc == null) {
                    log.warn("印象更新失败：未找到NPC {}", characterName);
                    continue;
                }

                // DM角色不参与印象值系统（DM是主持人，保持中立）
                if ("DM".equals(npc.getType()) || "DM".equals(npc.getCharacterType())) {
                    log.debug("跳过DM角色 {} 的印象更新", characterName);
                    continue;
                }

                // 获取或创建关系
                DndNpcRelation relation = npcRelationRepository
                        .findBySessionIdAndCharacterIdAndUsername(sessionId, npc.getCharacterId(), username)
                        .orElseGet(() -> DndNpcRelation.builder()
                                .sessionId(sessionId)
                                .characterId(npc.getCharacterId())
                                .characterName(npc.getName())
                                .username(username)
                                .impression(0)
                                .reputation(0)
                                .interactionCount(0)
                                .questsCompleted(0)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build());

                // 计算新印象值（限制在-100到100之间）
                int newImpression = Math.max(-100, Math.min(100, relation.getImpression() + impressionDelta));
                relation.setImpression(newImpression);
                relation.setLastInteractionAt(LocalDateTime.now());
                relation.setInteractionCount(relation.getInteractionCount() + 1);
                relation.setUpdatedAt(LocalDateTime.now());

                npcRelationRepository.save(relation);

                // ========== 印象值 → 角色类型自动升级逻辑 ==========
                // 升级：NPC → PARTNER（印象 >= 50）
                // 升级：NPC → ENEMY（印象 <= -30）
                // 升级：PARTNER → LOVER（印象 >= 80 且有告白）
                // 升级：ENEMY → PARTNER（印象 >= 20 的正向互动）
                String currentType = npc.getType() != null ? npc.getType() : npc.getCharacterType();
                String upgradeNotification = null;
                String newType = null;

                if ("PARTNER".equals(currentType) || "NPC".equals(currentType)) {
                    // 印象 >= 50：升级为伙伴
                    if (newImpression >= 50) {
                        newType = "PARTNER";
                        upgradeNotification = String.format("【关系升级】%s 认可了你，你们成为了冒险伙伴！", npc.getName());
                    }
                    // 印象 <= -30：降级为敌人
                    if (newImpression <= -30 && newImpression >= -60) {
                        newType = "ENEMY";
                        upgradeNotification = String.format("【关系恶化】%s 对你产生了敌意，你们成为了敌人！", npc.getName());
                    }
                    // 印象 <= -60：死敌
                    if (newImpression < -60) {
                        newType = "ENEMY";
                        upgradeNotification = String.format("【关系恶化】%s 将你视为死敌，仇恨无法化解！", npc.getName());
                    }
                } else if ("ENEMY".equals(currentType)) {
                    // 敌人印象 >= 20：可能转为伙伴
                    if (newImpression >= 20) {
                        newType = "PARTNER";
                        upgradeNotification = String.format("【关系转暖】%s 放下了对你的敌意，愿意成为你的伙伴！", npc.getName());
                    } else if (newImpression >= 0) {
                        // 敌人印象 >= 0：从死敌降为普通敌人
                        newType = "ENEMY";
                        upgradeNotification = String.format("【关系缓和】%s 不再视你为死敌，但仍保持警惕。", npc.getName());
                    }
                }

                // 执行角色类型更新
                if (newType != null) {
                    npc.setType(newType);
                    npc.setCharacterType(newType);
                    characterRepository.save(npc);
                    log.info("角色 {} 类型升级: {} -> {}", npc.getName(), currentType, newType);
                }

                // 生成通知
                String levelDesc = getImpressionLevelDescription(newImpression);
                String notification = String.format("【%s 对你的印象】%s (%+d) - %s",
                        npc.getName(), levelDesc, impressionDelta, reason);
                notifications.add(notification);

                // 关系升级通知
                if (upgradeNotification != null) {
                    notifications.add(upgradeNotification);
                }

                log.info("NPC {} 对玩家 {} 印象更新: {} (总计: {}, 类型: {} -> {})",
                        npc.getName(), username, impressionDelta, newImpression, currentType, newType != null ? newType : currentType);

            } catch (Exception e) {
                log.warn("解析 [UPDATE_IMPRESSION] 指令失败: {}", e.getMessage());
            }
        }

        return notifications.isEmpty() ? null : notifications;
    }

    /**
     * 根据印象值获取等级描述
     */
    private String getImpressionLevelDescription(int impression) {
        if (impression >= 80) return "挚友";
        if (impression >= 50) return "好友";
        if (impression >= 20) return "熟识";
        if (impression >= 0) return "相识";
        if (impression >= -20) return "陌生";
        if (impression >= -50) return "戒备";
        return "敌对";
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

    /**
     * 解析 DM 响应中的 [SUGGESTED_ACTIONS] 指令，提取建议行动
     * @param dmResponse DM 的响应文本
     * @return 建议行动列表，如果无指令则返回空列表
     */
    public List<String> parseSuggestedActions(String dmResponse) {
        List<String> actions = new ArrayList<>();
        if (dmResponse == null || dmResponse.isBlank()) {
            return actions;
        }

        // 匹配 [SUGGESTED_ACTIONS]...[/SUGGESTED_ACTIONS] 格式
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                "\\[SUGGESTED_ACTIONS\\]\\s*([\\s\\S]*?)\\s*\\[/SUGGESTED_ACTIONS\\]",
                java.util.regex.Pattern.CASE_INSENSITIVE
        );
        java.util.regex.Matcher matcher = pattern.matcher(dmResponse);

        while (matcher.find()) {
            String content = matcher.group(1).trim();
            // 支持 | 或换行分隔
            String[] parts = content.split("[|\\n]");
            for (String part : parts) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty() && trimmed.length() <= 100) {
                    actions.add(trimmed);
                }
            }
        }

        // 限制最多8个建议
        if (actions.size() > 8) {
            actions = actions.subList(0, 8);
        }

        return actions;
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

    // ==================== AI建议生成 ====================

    /**
     * 构建建议生成提示词
     */
    private String buildSuggestionPrompt(String type, String context, String characterName, String characterClass, String characterRace) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是一个D&D 5e游戏助手。根据当前游戏情境，为玩家生成3-6个具体的行动建议。\n\n");
        prompt.append("当前角色: ").append(characterName);
        if (characterClass != null && !characterClass.isEmpty()) {
            prompt.append(" (").append(characterRace).append(" ").append(characterClass).append(")");
        }
        prompt.append("\n\n");

        if (context != null && !context.isEmpty()) {
            prompt.append("最近的对话:\n").append(context).append("\n\n");
        }

        prompt.append("请为以下行动类型生成建议:\n");

        switch (type) {
            case "dice":
                prompt.append("类型: 属性检定\n");
                prompt.append("请根据情境建议应该进行哪种属性检定（力量/敏捷/体质/智力/感知/魅力），并说明原因。\n");
                prompt.append("格式: 检定名称 | 具体行动描述\n");
                break;
            case "attack":
                prompt.append("类型: 攻击方式\n");
                prompt.append("请根据情境建议具体的攻击方式（近战/远程/法术/特殊能力）。\n");
                prompt.append("格式: 攻击方式 | 具体描述\n");
                break;
            case "spell":
                prompt.append("类型: 法术施放\n");
                prompt.append("请根据情境建议应该施放什么类型的法术（攻击/防御/治疗/控制/增益）。\n");
                prompt.append("格式: 法术类型 | 具体描述\n");
                break;
            case "item":
                prompt.append("类型: 物品使用\n");
                prompt.append("请根据情境建议应该使用什么类型的物品（药水/卷轴/工具/投掷物）。\n");
                prompt.append("格式: 物品类型 | 具体描述\n");
                break;
            case "move":
                prompt.append("类型: 移动位置\n");
                prompt.append("请根据情境建议应该移动到哪里或采取什么移动策略。\n");
                prompt.append("格式: 移动策略 | 具体描述\n");
                break;
            case "perception":
                prompt.append("类型: 侦查行动\n");
                prompt.append("请根据情境建议应该侦查什么或如何侦查。\n");
                prompt.append("格式: 侦查方式 | 具体描述\n");
                break;
        }

        prompt.append("\n请以JSON数组格式返回，每个元素包含label和description字段:\n");
        prompt.append("[\n");
        prompt.append("  {\"label\": \"简洁标签\", \"description\": \"详细描述\"},\n");
        prompt.append("  ...\n");
        prompt.append("]\n");

        return prompt.toString();
    }

    /**
     * 调用AI生成建议
     */
    private String callAiForSuggestions(String prompt) {
        try {
            // 使用DND场景路由
            AiRoutingService.RouteResult routeResult = aiRoutingService.resolveRoute(AiRoutingService.SCENE_DND);
            AiProviderConfig.ProviderSettings provider = aiProviderConfig.getProvider(routeResult.getProvider());

            if (provider == null || !provider.isConfigured()) {
                log.warn("AI provider未配置，返回空建议");
                return "";
            }

            // 构建请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", routeResult.getModelName());

            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content", "你是一个D&D游戏助手，只返回JSON格式的建议列表。"));
            messages.add(Map.of("role", "user", "content", prompt));
            requestBody.put("messages", messages);

            // 发送请求
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(provider.getApiKey());

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(
                    provider.getApiUrl() + "/chat/completions",
                    entity,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());
                JsonNode choices = root.path("choices");
                if (choices.isArray() && choices.size() > 0) {
                    return choices.get(0).path("message").path("content").asText("");
                }
            }
        } catch (Exception e) {
            log.error("调用AI生成建议失败", e);
        }
        return "";
    }

    /**
     * 解析AI返回的建议
     */
    private List<Map<String, String>> parseSuggestions(String aiResponse, String type) {
        List<Map<String, String>> suggestions = new ArrayList<>();
        try {
            if (aiResponse == null || aiResponse.isEmpty()) {
                return suggestions;
            }

            // 尝试解析JSON
            String jsonStr = aiResponse.trim();
            // 提取JSON数组部分
            int startIdx = jsonStr.indexOf('[');
            int endIdx = jsonStr.lastIndexOf(']');
            if (startIdx >= 0 && endIdx > startIdx) {
                jsonStr = jsonStr.substring(startIdx, endIdx + 1);
                JsonNode array = objectMapper.readTree(jsonStr);
                if (array.isArray()) {
                    for (JsonNode node : array) {
                        String label = node.path("label").asText();
                        String description = node.path("description").asText();
                        if (!label.isEmpty()) {
                            suggestions.add(Map.of(
                                    "label", label,
                                    "value", label,
                                    "description", description
                            ));
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("解析AI建议失败，使用默认建议: {}", e.getMessage());
        }
        return suggestions;
    }

    /**
     * 获取默认建议选项
     */
    private List<Map<String, String>> getDefaultSuggestions(String type) {
        List<Map<String, String>> suggestions = new ArrayList<>();
        switch (type) {
            case "dice":
                suggestions.add(Map.of("label", "力量检定", "value", "进行力量检定", "description", "用于举重、破门等"));
                suggestions.add(Map.of("label", "敏捷检定", "value", "进行敏捷检定", "description", "用于平衡、闪避等"));
                suggestions.add(Map.of("label", "体质检定", "value", "进行体质检定", "description", "用于忍耐、抗毒等"));
                suggestions.add(Map.of("label", "智力检定", "value", "进行智力检定", "description", "用于解谜、分析等"));
                suggestions.add(Map.of("label", "感知检定", "value", "进行感知检定", "description", "用于侦查、洞察等"));
                suggestions.add(Map.of("label", "魅力检定", "value", "进行魅力检定", "description", "用于说服、欺骗等"));
                break;
            case "attack":
                suggestions.add(Map.of("label", "近战攻击", "value", "使用武器进行近战攻击", "description", "使用装备的近战武器"));
                suggestions.add(Map.of("label", "远程攻击", "value", "使用远程武器攻击", "description", "使用弓箭、投掷武器等"));
                suggestions.add(Map.of("label", "法术攻击", "value", "施放攻击法术", "description", "使用法术进行攻击"));
                suggestions.add(Map.of("label", "辅助攻击", "value", "进行辅助攻击", "description", "帮助队友攻击"));
                break;
            case "spell":
                suggestions.add(Map.of("label", "攻击法术", "value", "施放攻击法术", "description", "造成伤害的法术"));
                suggestions.add(Map.of("label", "防御法术", "value", "施放防御法术", "description", "提升防御或护盾"));
                suggestions.add(Map.of("label", "治疗法术", "value", "施放治疗法术", "description", "恢复生命值"));
                suggestions.add(Map.of("label", "控制法术", "value", "施放控制法术", "description", "限制敌人行动"));
                break;
            case "item":
                suggestions.add(Map.of("label", "使用药水", "value", "使用治疗药水", "description", "恢复生命值"));
                suggestions.add(Map.of("label", "使用卷轴", "value", "使用法术卷轴", "description", "施放卷轴上的法术"));
                suggestions.add(Map.of("label", "投掷物品", "value", "投掷爆炸物", "description", "造成范围伤害"));
                suggestions.add(Map.of("label", "使用工具", "value", "使用工具", "description", "使用背包中的工具"));
                break;
            case "move":
                suggestions.add(Map.of("label", "向前移动", "value", "向前移动", "description", "接近敌人或目标"));
                suggestions.add(Map.of("label", "向后撤退", "value", "向后撤退", "description", "远离敌人"));
                suggestions.add(Map.of("label", "寻找掩体", "value", "寻找掩体", "description", "获得掩护"));
                suggestions.add(Map.of("label", "侧翼移动", "value", "侧翼移动", "description", "绕到敌人侧面"));
                break;
            case "perception":
                suggestions.add(Map.of("label", "侦查环境", "value", "侦查周围环境", "description", "寻找隐藏的事物"));
                suggestions.add(Map.of("label", "洞察敌人", "value", "洞察敌人弱点", "description", "分析敌人状态"));
                suggestions.add(Map.of("label", "搜索物品", "value", "搜索可用物品", "description", "寻找有用的东西"));
                suggestions.add(Map.of("label", "聆听动静", "value", "仔细聆听", "description", "察觉声音线索"));
                break;
        }
        return suggestions;
    }

    // ==================== 恋人关系与印象系统 ====================

    /**
     * 检查 NPC 是否可以成为恋人（印象值是否足够）
     */
    public boolean canBecomeLover(String npcCharacterId, String username) {
        try {
            return aiCharacterRepository.findByCharacterId(npcCharacterId)
                    .map(aiChar -> {
                        Optional<CharacterRelation> rel = characterRelationRepository
                                .findByUsernameAndCharacterId(username, aiChar.getCharacterId());
                        return rel.map(r -> r.getImpression() != null && r.getImpression() >= 60)
                                .orElse(false);
                    })
                    .orElse(false);
        } catch (Exception e) {
            log.warn("检查恋人资格失败: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 尝试升级 NPC 为恋人关系
     * @return 升级结果描述
     */
    public String tryPromoteToLover(String npcCharacterId, String username) {
        try {
            Optional<AiCharacter> aiCharOpt = aiCharacterRepository.findByCharacterId(npcCharacterId);
            if (aiCharOpt.isEmpty()) {
                return "NPC角色不存在";
            }
            AiCharacter aiChar = aiCharOpt.get();

            Optional<CharacterRelation> relOpt = characterRelationRepository
                    .findByUsernameAndCharacterId(username, aiChar.getCharacterId());

            if (relOpt.isEmpty()) {
                return "尚未与该NPC建立关系";
            }
            CharacterRelation relation = relOpt.get();

            // 检查是否可以升级
            if (!impressionService.canPromoteToLover(relation)) {
                return "印象值不足，无法成为恋人（需要60+，当前" + relation.getImpression() + "）";
            }

            // 升级为恋人
            impressionService.promoteToLover(relation, false);
            characterRelationRepository.save(relation);

            return "【恋人关系建立】" + aiChar.getName() + " 成为了你的恋人！";

        } catch (Exception e) {
            log.error("升级恋人失败: {}", e.getMessage());
            return "升级失败: " + e.getMessage();
        }
    }

    /**
     * 强迫 NPC 成为恋人（需要魅力检定）
     * @return 检定结果描述
     */
    public String tryForceLover(String npcCharacterId, String username, int playerCharisma) {
        try {
            Optional<AiCharacter> aiCharOpt = aiCharacterRepository.findByCharacterId(npcCharacterId);
            if (aiCharOpt.isEmpty()) {
                return "NPC角色不存在";
            }
            AiCharacter aiChar = aiCharOpt.get();

            Optional<CharacterRelation> relOpt = characterRelationRepository
                    .findByUsernameAndCharacterId(username, aiChar.getCharacterId());

            if (relOpt.isEmpty()) {
                return "尚未与该NPC建立关系";
            }
            CharacterRelation relation = relOpt.get();

            // 强迫魅力检定 (D20 + CHA修正 vs DC15)
            int charismaMod = (playerCharisma - 10) / 2;
            int roll = (int) (Math.random() * 20) + 1 + charismaMod;
            int dc = 15;

            if (roll >= dc) {
                // 检定成功
                impressionService.handleForcedSuccess(relation);
                characterRelationRepository.save(relation);

                String traumaLevel = relation.getTraumaResidue() >= 50 ? "严重创伤" :
                                     relation.getTraumaResidue() >= 20 ? "中等创伤" : "轻度创伤";
                return String.format("【强迫成功】D20(%d) + CHA(%d) = %d >= DC%d\n" +
                        "%s成为了你的恋人，但留下了%s。",
                        roll - charismaMod, charismaMod, roll, dc, aiChar.getName(), traumaLevel);

            } else {
                // 检定失败
                int impressionLoss = impressionService.handleForcedFail(relation);
                characterRelationRepository.save(relation);

                return String.format("【强迫失败】D20(%d) + CHA(%d) = %d < DC%d\n" +
                        "%s 愤怒地拒绝了你，印象值下降%d点。",
                        roll - charismaMod, charismaMod, roll, dc, aiChar.getName(), impressionLoss);
            }

        } catch (Exception e) {
            log.error("强迫恋人失败: {}", e.getMessage());
            return "强迫失败: " + e.getMessage();
        }
    }

    /**
     * 获取 NPC 与玩家的关系状态
     */
    public String getRelationStatus(String npcCharacterId, String username) {
        try {
            Optional<AiCharacter> aiCharOpt = aiCharacterRepository.findByCharacterId(npcCharacterId);
            if (aiCharOpt.isEmpty()) {
                return "NPC角色不存在";
            }
            AiCharacter aiChar = aiCharOpt.get();

            Optional<CharacterRelation> relOpt = characterRelationRepository
                    .findByUsernameAndCharacterId(username, aiChar.getCharacterId());

            if (relOpt.isEmpty()) {
                return "尚未与该NPC建立关系";
            }
            CharacterRelation relation = relOpt.get();

            return impressionService.getStatusDescription(relation);

        } catch (Exception e) {
            return "查询失败: " + e.getMessage();
        }
    }

    // ==================== 冒险页面专用方法 ====================

    /**
     * 获取会话主角信息
     * 从 ai_characters 表查询，然后转换为 DndCharacter
     */
    
    public DndCharacter getSessionProtagonist(String sessionId, String username) {
        DndSession session = sessionRepository.findBySessionId(sessionId)
                .orElseThrow(() -> new RuntimeException("会话不存在"));

        String protagonistId = session.getPlayerCharacterId();
        if (protagonistId == null || protagonistId.isBlank()) {
            return null; // 会话未设置主角，返回null而不是抛出异常
        }

        // 从 ai_characters 表查询，然后转换为 DndCharacter
        return aiCharacterRepository.findByCharacterId(protagonistId)
                .map(aiChar -> characterMappingService.toDndCharacter(aiChar, sessionId))
                .orElse(null);
    }

    /**
     * 发送玩家消息（非流式，返回AI回复和建议）
     */
    public Map<String, Object> sendPlayerMessage(String sessionId, String content, String username) {
        // 获取主角角色
        DndCharacter protagonist = getSessionProtagonist(sessionId, username);
        
        if (protagonist == null) {
            throw new RuntimeException("会话未设置主角，请先选择或创建主角角色");
        }

        // 保存玩家消息
        DndMessage playerMessage = DndMessage.builder()
                .sessionId(sessionId)
                .characterId(protagonist.getCharacterId())
                .characterName(protagonist.getName())
                .characterType("PLAYER")
                .content(content)
                .username(username)
                .createdAt(LocalDateTime.now())
                .build();
        messageRepository.save(playerMessage);

        // 获取当前游戏时间
        GameTime gameTime = getOrCreateGameTime(sessionId);

        // 构建返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("messageId", playerMessage.getId());
        result.put("content", content);
        result.put("gameTime", Map.of(
                "year", gameTime.getGameYear(),
                "month", gameTime.getGameMonth(),
                "day", gameTime.getGameDay(),
                "hour", gameTime.getGameHour(),
                "minute", gameTime.getGameMinute(),
                "second", 0
        ));

        // 生成建议行动（模拟AI回复后的建议）
        List<Map<String, String>> suggestedActions = generateSuggestedActions(sessionId, content);
        result.put("suggestedActions", suggestedActions);

        return result;
    }

    /**
     * 生成建议行动
     */
    private List<Map<String, String>> generateSuggestedActions(String sessionId, String context) {
        List<Map<String, String>> actions = new ArrayList<>();

        // 基于上下文生成建议
        actions.add(Map.of("id", "1", "text", "我需要更多信息"));
        actions.add(Map.of("id", "2", "text", "准备战斗"));
        actions.add(Map.of("id", "3", "text", "尝试交涉"));
        actions.add(Map.of("id", "4", "text", "悄悄离开"));

        return actions;
    }

    /**
     * 获取会话战斗信息
     */
    public Map<String, Object> getSessionCombatInfo(String sessionId) {
        Optional<DndCombat> combatOpt = combatService.getActiveCombat(sessionId);

        if (combatOpt.isEmpty()) {
            return Map.of("inCombat", false);
        }

        DndCombat combat = combatOpt.get();

        Map<String, Object> combatInfo = new HashMap<>();
        combatInfo.put("inCombat", true);
        combatInfo.put("round", combat.getCurrentRound());
        combatInfo.put("status", combat.getStatus());

        // 构建先攻列表
        List<Map<String, Object>> initiative = new ArrayList<>();
        if (combat.getInitiativeOrder() != null && !combat.getInitiativeOrder().isEmpty()) {
            try {
                // initiativeOrder 是JSON字符串，需要解析
                JsonNode initiativeArray = objectMapper.readTree(combat.getInitiativeOrder());
                if (initiativeArray.isArray()) {
                    for (JsonNode node : initiativeArray) {
                        Map<String, Object> p = new HashMap<>();
                        p.put("id", node.path("characterId").asText());
                        p.put("name", node.path("characterName").asText());
                        p.put("initiative", node.path("initiative").asInt());
                        p.put("currentHp", node.path("currentHp").asInt(0));
                        p.put("maxHp", node.path("maxHp").asInt(0));
                        // 判断是否是当前回合
                        boolean isCurrent = combat.getCurrentTurnIndex() != null && 
                                combat.getCurrentTurnIndex() < initiativeArray.size() &&
                                initiativeArray.get(combat.getCurrentTurnIndex()).path("characterId").asText()
                                        .equals(node.path("characterId").asText());
                        p.put("isCurrent", isCurrent);
                        initiative.add(p);
                    }
                }
            } catch (Exception e) {
                log.warn("解析先攻顺序失败: {}", e.getMessage());
            }
        }
        combatInfo.put("initiative", initiative);

        return combatInfo;
    }

    /**
     * 获取会话状态效果（冒险页面格式）
     */
    public List<Map<String, Object>> getSessionConditionsForAdventure(String sessionId) {
        List<DndCondition> conditions = conditionService.getSessionConditions(sessionId);
        List<Map<String, Object>> result = new ArrayList<>();

        for (DndCondition condition : conditions) {
            Map<String, Object> c = new HashMap<>();
            c.put("id", condition.getId());
            c.put("name", condition.getConditionType());
            c.put("characterName", condition.getCharacterName());
            c.put("duration", condition.getDurationRounds() != null 
                    ? condition.getDurationRounds() + "回合" 
                    : "持续");
            c.put("type", getConditionTagType(condition.getConditionType()));
            result.add(c);
        }

        return result;
    }

    private String getConditionTagType(String conditionType) {
        return switch (conditionType.toUpperCase()) {
            case "POISONED", "BLEEDING", "BURNING", "CURSED" -> "danger";
            case "STUNNED", "PARALYZED", "PETRIFIED", "UNCONSCIOUS" -> "warning";
            case "BLESSED", "INSPIRED", "PROTECTED", "HASTED" -> "success";
            default -> "info";
        };
    }

    /**
     * 获取会话当前激活地图
     */
    public Map<String, Object> getSessionActiveMap(String sessionId) {
        // 查询地图列表（需要添加Repository方法）
        List<DndMap> maps = mapRepository.findAll().stream()
                .filter(m -> sessionId.equals(m.getSessionId()))
                .toList();

        DndMap activeMap = maps.stream()
                .filter(m -> Boolean.TRUE.equals(m.getIsActive()))
                .findFirst()
                .orElse(maps.isEmpty() ? null : maps.get(0));

        if (activeMap == null) {
            return Map.of("hasMap", false);
        }

        Map<String, Object> mapData = new HashMap<>();
        mapData.put("hasMap", true);
        mapData.put("id", activeMap.getMapId());
        mapData.put("name", activeMap.getName());
        mapData.put("description", "暂无描述");
        mapData.put("imageUrl", activeMap.getImageUrl());
        mapData.put("width", activeMap.getWidth());
        mapData.put("height", activeMap.getHeight());
        mapData.put("gridSize", activeMap.getGridSize());

        // 连接区域（模拟数据）
        mapData.put("connections", List.of("入口大厅", "地下密室", "废弃走廊"));

        return mapData;
    }

    // ==================== 恋人/告白系统 ====================

    /**
     * 处理恋人响应（接受/拒绝告白）
     */
    public Map<String, Object> handleLoverResponse(String sessionId, boolean accept, String npcId, String method, String username) {
        Map<String, Object> result = new HashMap<>();

        // 查找玩家角色
        String playerId = getPlayerCharacterId(sessionId, username);
        if (playerId == null) {
            result.put("success", false);
            result.put("message", "未找到玩家角色");
            return result;
        }

        if (accept) {
            // 接受告白
            CoercionCalculator.ProposalResult proposalResult = coercionCalculator.executeProposal(playerId, npcId, method);
            result.put("success", proposalResult.success());
            result.put("message", proposalResult.message());
            result.put("loverStatus", proposalResult.loverStatus());
            result.put("impressionChange", proposalResult.impressionChange());
        } else {
            // 拒绝告白
            coercionCalculator.handleRejection(npcId);
            result.put("success", false);
            result.put("message", "你拒绝了对方的告白...");
            result.put("cooldownHours", 72);
        }

        return result;
    }

    /**
     * 处理玩家操作
     */
    public Map<String, Object> handlePlayerAction(String sessionId, String action, String type, String targetNpcId, String username) {
        Map<String, Object> result = new HashMap<>();

        String playerId = getPlayerCharacterId(sessionId, username);
        if (playerId == null) {
            result.put("success", false);
            result.put("message", "未找到玩家角色");
            return result;
        }

        if ("proposal".equals(type)) {
            // 告白
            CoercionCalculator.ProposalResult proposalResult = coercionCalculator.executeProposal(playerId, targetNpcId, action);
            result.put("success", proposalResult.success());
            result.put("message", proposalResult.message());
            result.put("loverStatus", proposalResult.loverStatus());
            result.put("cooldownHours", proposalResult.cooldownHours());
        } else if ("coercion".equals(type)) {
            // 强迫
            CoercionCalculator.CoercionResult coercionResult = coercionCalculator.executeCoercion(playerId, targetNpcId);
            result.put("success", coercionResult.success());
            result.put("message", coercionResult.message());
            result.put("isForcedLover", coercionResult.isForcedLover());
            result.put("loverStatus", coercionResult.loverStatus());
        }

        return result;
    }

    /**
     * 发送结构化消息
     */
    public Map<String, Object> sendStructuredMessage(String sessionId, Object request, String username) {
        Map<String, Object> result = new HashMap<>();
        // 简化实现，实际应解析request并处理
        result.put("success", true);
        result.put("message", "消息已发送");
        return result;
    }

    /**
     * 计算告白成功率
     */
    public double calculateProposalRate(String sessionId, String npcId) {
        String playerId = getPlayerCharacterId(sessionId, null);
        if (playerId == null) return 0;
        return coercionCalculator.calculateProposalSuccessRate(playerId, npcId);
    }

    /**
     * 计算强迫成功率
     */
    public double calculateCoercionRate(String sessionId, String npcId) {
        String playerId = getPlayerCharacterId(sessionId, null);
        if (playerId == null) return 0;
        return coercionCalculator.calculateCoercionSuccessRate(playerId, npcId);
    }

    /**
     * 获取玩家角色ID
     */
    private String getPlayerCharacterId(String sessionId, String username) {
        List<DndCharacter> characters = characterRepository.findBySessionId(sessionId);
        return characters.stream()
                .filter(c -> "PLAYER".equals(c.getType()))
                .filter(c -> username == null || username.equals(c.getUsername()) || username.equals(c.getCreatedBy()))
                .findFirst()
                .map(DndCharacter::getCharacterId)
                .orElse(null);
    }
}

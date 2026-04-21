package com.fengling.remote.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fengling.remote.entity.AiCharacter;
import com.fengling.remote.entity.DndCharacter;
import com.fengling.remote.repository.AiCharacterRepository;
import com.fengling.remote.repository.DndCharacterRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiCharacterService {

    private final AiCharacterRepository aiCharacterRepository;
    private final DndCharacterRepository dndCharacterRepository;
    private final ObjectMapper objectMapper;
    private final DndService dndService;

    // 获取所有可用角色
    public List<AiCharacter> getAllCharacters() {
        return aiCharacterRepository.findByIsActiveTrueOrderByCharacterTypeAscLevelDesc();
    }

    // 根据ID获取
    public Optional<AiCharacter> getById(String characterId) {
        return aiCharacterRepository.findById(characterId);
    }

    // 根据类型获取
    public List<AiCharacter> getByType(String characterType) {
        return aiCharacterRepository.findByCharacterTypeAndIsActiveTrue(characterType);
    }

    // 根据分类获取
    public List<AiCharacter> getByCategory(String category) {
        return aiCharacterRepository.findByCategoryAndIsActiveTrue(category);
    }

    // 搜索角色
    public List<AiCharacter> searchByName(String name) {
        return aiCharacterRepository.searchByName(name);
    }

    // 创建角色
    @Transactional
    public AiCharacter createCharacter(AiCharacter character, String username) {
        if (character.getCharacterId() == null || character.getCharacterId().isBlank()) {
            character.setCharacterId(UUID.randomUUID().toString().substring(0, 20));
        }
        character.setSource("USER");
        character.setCreatedBy(username);
        character.setCreatedAt(LocalDateTime.now());
        character.setUpdatedAt(LocalDateTime.now());
        character.setIsActive(true);
        // 自动计算战斗属性
        autoCalculateCombatStats(character);
        return aiCharacterRepository.save(character);
    }

    // 更新角色
    @Transactional
    public AiCharacter updateCharacter(String characterId, AiCharacter updates, boolean isAdmin) {
        AiCharacter existing = aiCharacterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("角色不存在: " + characterId));

        // 非管理员只能修改用户角色
        if (!isAdmin && "PRESET".equals(existing.getSource())) {
            throw new RuntimeException("预设角色只能由管理员修改");
        }

        // 使用反射拷贝所有非null字段（覆盖全部134列）
        copyNonNullProperties(updates, existing);

        existing.setUpdatedAt(LocalDateTime.now());
        // 自动计算战斗属性（仅当值为0/null时）
        autoCalculateCombatStats(existing);
        return aiCharacterRepository.save(existing);
    }

    /**
     * 自动计算战斗属性
     * 先攻 = floor((敏捷 - 10) / 2)
     * 被动感知 = 10 + floor((感知 - 10) / 2)
     * 护甲等级（未设置时）= 10 + floor((敏捷 - 10) / 2) + 装备加成
     */
    private void autoCalculateCombatStats(AiCharacter c) {
        int dex = c.getDexterity() != null ? c.getDexterity() : 10;
        int wis = c.getWisdom() != null ? c.getWisdom() : 10;
        int dexMod = (dex - 10) / 2;
        int wisMod = (wis - 10) / 2;

        // 先攻：仅当未设置时自动计算
        if (c.getInitiativeBonus() == null || c.getInitiativeBonus() == 0) {
            c.setInitiativeBonus(dexMod);
        }

        // 被动感知：仅当未设置时自动计算
        if (c.getPassivePerception() == null || c.getPassivePerception() == 0) {
            c.setPassivePerception(10 + wisMod);
        }

        // 护甲等级：仅当未设置或为默认值10时自动计算
        if (c.getArmorClass() == null || c.getArmorClass() == 10) {
            int equipBonus = c.getEquipAcBonus() != null ? c.getEquipAcBonus() : 0;
            c.setArmorClass(10 + dexMod + equipBonus);
        }
    }

    // 删除角色（软删除）
    @Transactional
    public void deleteCharacter(String characterId, boolean isAdmin) {
        AiCharacter character = aiCharacterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("角色不存在: " + characterId));

        if (!isAdmin && "PRESET".equals(character.getSource())) {
            throw new RuntimeException("预设角色不能删除");
        }

        character.setIsActive(false);
        aiCharacterRepository.save(character);
    }

    // 获取角色技能列表
    public List<Map<String, String>> getCharacterAbilities(AiCharacter character) {
        try {
            if (character.getAbilities() != null && !character.getAbilities().isBlank()) {
                return objectMapper.readValue(
                    character.getAbilities(),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, Map.class)
                );
            }
        } catch (Exception e) {
            log.warn("解析角色技能失败: {}", e.getMessage());
        }
        return new ArrayList<>();
    }

    // 生成角色召唤提示词
    public String generateSummonPrompt(AiCharacter character, String summonScene) {
        StringBuilder sb = new StringBuilder();
        sb.append("你扮演 ").append(character.getName());

        if (character.getRace() != null) {
            sb.append("，一位").append(character.getRace());
        }
        if (character.getCharacterClass() != null) {
            sb.append(" ").append(character.getCharacterClass());
        }
        if (character.getLevel() != null) {
            sb.append("（等级").append(character.getLevel()).append("）");
        }
        sb.append("。\n\n");

        // 性格
        if (character.getPersonality() != null) {
            sb.append("## 性格特点\n").append(character.getPersonality()).append("\n\n");
        }

        // 背景
        if (character.getBackstory() != null) {
            sb.append("## 背景故事\n").append(character.getBackstory()).append("\n\n");
        }

        // 系统提示词
        if (character.getSystemPrompt() != null) {
            sb.append("## AI设定\n").append(character.getSystemPrompt()).append("\n\n");
        }

        // 出场场景
        if (summonScene != null && !summonScene.isBlank()) {
            sb.append("## 出场场景\n").append(summonScene).append("\n\n");
        }

        sb.append("## 回复规则\n");
        sb.append("1. 始终保持角色性格和说话风格\n");
        sb.append("2. 用第一人称对话\n");
        sb.append("3. 回复简洁有力，符合角色身份\n");
        sb.append("4. 可以根据剧情需要展现角色特有的技能和能力\n");

        return sb.toString();
    }

    // ==================== 召唤到DND冒险（方案B：后端直接创建） ====================

    /**
     * 召唤角色到DND冒险会话
     * @param characterId AI角色ID
     * @param sessionId DND冒险会话ID
     * @param summonScene 出场场景描述
     * @param username 当前用户名
     * @return 召唤结果，包含创建的DND角色和出场剧情
     */
    @Transactional
    public Map<String, Object> summonToDndSession(String characterId, String sessionId, String summonScene, String username) {
        // 1. 获取AI角色
        AiCharacter aiChar = aiCharacterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("AI角色不存在: " + characterId));

        // 1.5 DM角色不能被召唤（DM是主持人，不参与冒险）
        if ("DM".equals(aiChar.getCharacterType())) {
            throw new RuntimeException("DM角色不能被召唤到冒险中，DM是冒险的主持者");
        }

        // 2. 生成召唤提示词
        String systemPrompt = generateSummonPrompt(aiChar, summonScene);

        // 3. 创建DND角色（保留原始角色类型，便于后续业务逻辑判断）
        DndCharacter dndChar = DndCharacter.builder()
                .type(aiChar.getCharacterType() != null ? aiChar.getCharacterType() : "NPC")
                .name(aiChar.getName())
                .avatar(aiChar.getAvatar())
                .systemPrompt(systemPrompt)
                .race(aiChar.getRace())
                .characterClass(aiChar.getCharacterClass())
                .level(aiChar.getLevel() != null ? aiChar.getLevel() : 1)
                .description(aiChar.getPersonality())
                .strength(aiChar.getStrength() != null ? aiChar.getStrength() : 10)
                .dexterity(aiChar.getDexterity() != null ? aiChar.getDexterity() : 10)
                .constitution(aiChar.getConstitution() != null ? aiChar.getConstitution() : 10)
                .intelligence(aiChar.getIntelligence() != null ? aiChar.getIntelligence() : 10)
                .wisdom(aiChar.getWisdom() != null ? aiChar.getWisdom() : 10)
                .charisma(aiChar.getCharisma() != null ? aiChar.getCharisma() : 10)
                .maxHp(aiChar.getMaxHp() != null ? aiChar.getMaxHp() : 10)
                .currentHp(aiChar.getMaxHp() != null ? aiChar.getMaxHp() : 10)
                .armorClass(aiChar.getArmorClass() != null ? aiChar.getArmorClass() : 10)
                .speed(aiChar.getSpeed() != null ? aiChar.getSpeed() : "30")
                .backpack("[]")
                .skills(aiChar.getAbilities())
                .knownSpells(aiChar.getKnownSpells())
                .equipment(aiChar.getEquipment())
                .backstory(aiChar.getBackstory())
                .createdBy(username)
                .build();

        AiCharacter created = dndService.createCharacter(dndChar);

        // 4. 生成出场剧情
        String entranceStory = generateEntranceStory(aiChar, summonScene);

        // 5. 保存出场消息到DND会话
        dndService.saveEntranceMessage(sessionId, created, entranceStory);

        return Map.of(
                "success", true,
                "characterId", created.getCharacterId(),
                "characterName", created.getName(),
                "sessionId", sessionId,
                "entranceStory", entranceStory
        );
    }

    /**
     * 解析速度字符串为整数
     */
    private int parseSpeed(String speed) {
        if (speed == null || speed.isBlank()) return 30;
        // 提取数字
        String num = speed.replaceAll("[^0-9]", "");
        return num.isEmpty() ? 30 : Integer.parseInt(num);
    }

    /**
     * 生成角色出场剧情
     */
    public String generateEntranceStory(AiCharacter character, String summonScene) {
        StringBuilder sb = new StringBuilder();

        // 基础出场描述
        sb.append("【").append(character.getName()).append("】");

        if (character.getRace() != null && character.getCharacterClass() != null) {
            sb.append("（").append(character.getRace()).append(" ").append(character.getCharacterClass());
            if (character.getLevel() != null) {
                sb.append(" Lv.").append(character.getLevel());
            }
            sb.append("）");
        }

        sb.append(" 加入了冒险！\n\n");

        // 出场场景描述
        if (summonScene != null && !summonScene.isBlank()) {
            sb.append(summonScene).append("\n\n");
        }

        // 角色性格/外貌描述
        if (character.getPersonality() != null) {
            sb.append("它给人的第一印象是：").append(character.getPersonality()).append("\n");
        }

        // 阵营信息
        if (character.getAlignment() != null) {
            sb.append("阵营：").append(character.getAlignment()).append("\n");
        }

        return sb.toString();
    }

    // ==================== 剧情阶段推荐 ====================

    /**
     * 根据剧情阶段推荐适合召唤的角色
     * @param phase 剧情阶段：PROLOGUE(序章), EXPLORATION(探索), COMBAT(战斗), SOCIAL(社交), MYSTERY(悬疑), BOSS(Boss战)
     */
    public List<AiCharacter> recommendByPhase(String phase) {
        List<AiCharacter> allChars = getAllCharacters();
        List<AiCharacter> recommended = new ArrayList<>();

        // 根据阶段筛选角色类型和分类
        switch (phase != null ? phase.toUpperCase() : "EXPLORATION") {
            case "PROLOGUE":
                // 序章：推荐初始伙伴
                allChars.stream()
                        .filter(c -> "PARTNER".equals(c.getCharacterType()))
                        .filter(c -> {
                            String cat = c.getCategory();
                            return cat == null || cat.contains("初始") || cat.contains("向导") || cat.contains("伙伴");
                        })
                        .limit(3)
                        .forEach(recommended::add);
                break;

            case "COMBAT":
            case "BOSS":
                // 战斗/Boss：推荐敌人
                allChars.stream()
                        .filter(c -> "ENEMY".equals(c.getCharacterType()))
                        .limit(3)
                        .forEach(recommended::add);
                // 也推荐能战斗的伙伴
                allChars.stream()
                        .filter(c -> "PARTNER".equals(c.getCharacterType()))
                        .filter(c -> {
                            String cls = c.getCharacterClass();
                            return cls != null && (cls.contains("战士") || cls.contains("野蛮人") || cls.contains("圣武士"));
                        })
                        .limit(2)
                        .forEach(recommended::add);
                break;

            case "SOCIAL":
                // 社交：推荐中立和伙伴
                allChars.stream()
                        .filter(c -> "NEUTRAL".equals(c.getCharacterType()) || "PARTNER".equals(c.getCharacterType()))
                        .filter(c -> {
                            String cls = c.getCharacterClass();
                            return cls != null && (cls.contains("吟游") || cls.contains("牧师") || cls.contains("法师"));
                        })
                        .limit(5)
                        .forEach(recommended::add);
                break;

            case "MYSTERY":
                // 悬疑：推荐智者和法师
                allChars.stream()
                        .filter(c -> {
                            String cls = c.getCharacterClass();
                            return cls != null && (cls.contains("法师") || cls.contains("游侠") || cls.contains("诗人"));
                        })
                        .limit(4)
                        .forEach(recommended::add);
                break;

            case "EXPLORATION":
            default:
                // 探索：推荐探索型伙伴
                allChars.stream()
                        .filter(c -> "PARTNER".equals(c.getCharacterType()))
                        .limit(5)
                        .forEach(recommended::add);
                break;
        }

        // 如果推荐为空，返回所有伙伴
        if (recommended.isEmpty()) {
            return allChars.stream()
                    .filter(c -> "PARTNER".equals(c.getCharacterType()))
                    .limit(5)
                    .toList();
        }

        return recommended;
    }

    // ==================== AI角色库 ↔ DND角色 双向同步 ====================

    /**
     * 将AI角色库的角色同步到所有召唤的DND角色
     * 查找所有与该AI角色同名的DND角色并更新它们
     * @param aiCharacterId AI角色ID
     * @return 同步结果
     */
    @Transactional
    public Map<String, Object> syncToDndCharacters(String aiCharacterId) {
        AiCharacter aiChar = aiCharacterRepository.findById(aiCharacterId)
                .orElseThrow(() -> new RuntimeException("AI角色不存在: " + aiCharacterId));

        // 查找所有与该AI角色同名的DND角色
        List<DndCharacter> dndChars = dndCharacterRepository.findByName(aiChar.getName());

        if (dndChars.isEmpty()) {
            return Map.of(
                    "success", true,
                    "message", "当前AI角色尚未召唤到任何冒险中",
                    "syncedCount", 0
            );
        }

        int syncedCount = 0;
        List<String> syncedNames = new ArrayList<>();

        for (DndCharacter dndChar : dndChars) {
            // 同步关键属性到DND角色（不包括动态数据如HP、背包，因为这些在冒险中会变化）
            if (aiChar.getRace() != null) dndChar.setRace(aiChar.getRace());
            if (aiChar.getCharacterClass() != null) dndChar.setCharacterClass(aiChar.getCharacterClass());
            if (aiChar.getLevel() != null) dndChar.setLevel(aiChar.getLevel());
            if (aiChar.getPersonality() != null) dndChar.setSystemPrompt(aiChar.getPersonality());
            if (aiChar.getDescription() != null) dndChar.setDescription(aiChar.getDescription());
            if (aiChar.getBackstory() != null) dndChar.setBackstory(aiChar.getBackstory());
            if (aiChar.getEquipment() != null) dndChar.setEquipment(aiChar.getEquipment());
            if (aiChar.getAbilities() != null) dndChar.setSkills(aiChar.getAbilities());
            if (aiChar.getKnownSpells() != null) dndChar.setKnownSpells(aiChar.getKnownSpells());
            // 六维属性
            if (aiChar.getStrength() != null) dndChar.setStrength(aiChar.getStrength());
            if (aiChar.getDexterity() != null) dndChar.setDexterity(aiChar.getDexterity());
            if (aiChar.getConstitution() != null) dndChar.setConstitution(aiChar.getConstitution());
            if (aiChar.getIntelligence() != null) dndChar.setIntelligence(aiChar.getIntelligence());
            if (aiChar.getWisdom() != null) dndChar.setWisdom(aiChar.getWisdom());
            if (aiChar.getCharisma() != null) dndChar.setCharisma(aiChar.getCharisma());
            // 战斗属性
            if (aiChar.getMaxHp() != null) dndChar.setMaxHp(aiChar.getMaxHp());
            if (aiChar.getArmorClass() != null) dndChar.setArmorClass(aiChar.getArmorClass());
            if (aiChar.getSpeed() != null) {
                dndChar.setSpeed(aiChar.getSpeed());
            }
            // 头像
            if (aiChar.getAvatar() != null) dndChar.setAvatar(aiChar.getAvatar());
            
            // ========== 同步高级属性 ==========
            // 核心属性
            if (aiChar.getPurity() != null) dndChar.setPurity(aiChar.getPurity());
            if (aiChar.getWillpower() != null) dndChar.setWillpower(aiChar.getWillpower());
            if (aiChar.getSexualAwareness() != null) dndChar.setAwareness(aiChar.getSexualAwareness());
            if (aiChar.getLewdness() != null) dndChar.setLewdness(aiChar.getLewdness());
            if (aiChar.getExhibitionism() != null) dndChar.setExhibitionism(aiChar.getExhibitionism());
            if (aiChar.getXenophilia() != null) dndChar.setXenophilia(aiChar.getXenophilia());
            
            // 感知度
            if (aiChar.getMouthSensitivity() != null) dndChar.setMouthSensitivity(aiChar.getMouthSensitivity());
            if (aiChar.getChestSensitivity() != null) dndChar.setChestSensitivity(aiChar.getChestSensitivity());
            if (aiChar.getAnalSensitivity() != null) dndChar.setAnalSensitivity(aiChar.getAnalSensitivity());
            if (aiChar.getGenitalSensitivity() != null) dndChar.setGenitalSensitivity(aiChar.getGenitalSensitivity());
            
            // 体液属性
            if (aiChar.getSemenCapacity() != null) dndChar.setSemenCapacity(aiChar.getSemenCapacity());
            if (aiChar.getMilkCapacity() != null) dndChar.setMilkCapacity(aiChar.getMilkCapacity());
            if (aiChar.getIsLactating() != null) dndChar.setIsLactating(aiChar.getIsLactating());
            if (aiChar.getVaginalWetness() != null) dndChar.setVaginalWetness(aiChar.getVaginalWetness());
            if (aiChar.getAnalWetness() != null) dndChar.setAnalWetness(aiChar.getAnalWetness());

            dndCharacterRepository.save(dndChar);
            syncedCount++;
            syncedNames.add(dndChar.getCharacterId() + ":" + dndChar.getName());
        }

        return Map.of(
                "success", true,
                "message", "已同步到 " + syncedCount + " 个DND角色",
                "syncedCount", syncedCount,
                "syncedCharacters", syncedNames
        );
    }

    /**
     * 反射拷贝非null字段，避免遗漏新增字段
     */
    private void copyNonNullProperties(AiCharacter source, AiCharacter target) {
        try {
            for (Field field : AiCharacter.class.getDeclaredFields()) {
                // 跳过 id 和审计字段
                String name = field.getName();
                if ("characterId".equals(name) || "createdAt".equals(name)
                        || "updatedAt".equals(name) || "createdBy".equals(name)
                        || "source".equals(name) || "isActive".equals(name)) {
                    continue;
                }
                field.setAccessible(true);
                Object value = field.get(source);
                if (value != null) {
                    field.set(target, value);
                }
            }
        } catch (IllegalAccessException e) {
            log.error("反射拷贝字段失败", e);
            throw new RuntimeException("更新角色失败: " + e.getMessage());
        }
    }
}

package com.fengling.remote.service;

import com.fengling.remote.entity.DndCharacter;
import com.fengling.remote.entity.EmotionalCharacter;
import com.fengling.remote.repository.DndCharacterRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * 情感角色转DND角色转换器
 * 将情感角色转换为DND冒险中的NPC/伙伴角色
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmotionalToDndConverter {

    private final DndCharacterRepository characterRepository;

    /**
     * 职业映射规则
     * 根据情感角色分类映射到DND职业和属性
     */
    private static final Map<String, DndMapping> CATEGORY_MAPPINGS = Map.of(
            "ROMANCE", new DndMapping("吟游诗人", "CHA", 10, 12, 12, 14, 10, 18, "bard"),   // 高魅力诗人
            "COMPANION", new DndMapping("牧师", "WIS", 12, 12, 14, 12, 16, 12, "cleric"),  // 感知型治疗
            "FRIEND", new DndMapping("游荡者", "DEX", 12, 18, 12, 14, 10, 12, "rogue"),     // 敏捷型游荡者
            "FANTASY", new DndMapping("法师", "INT", 10, 12, 10, 18, 14, 12, "wizard")      // 智力型法师
    );

    /**
     * 默认映射（朋友型）
     */
    private static final DndMapping DEFAULT_MAPPING = CATEGORY_MAPPINGS.get("FRIEND");

    /**
     * 职业映射数据
     */
    private static class DndMapping {
        String className;      // 职业名称
        String keyAbility;     // 关键属性
        int strength;
        int dexterity;
        int constitution;
        int intelligence;
        int wisdom;
        int charisma;
        String classKey;      // 职业key

        DndMapping(String className, String keyAbility,
                   int str, int dex, int con, int intel, int wis, int cha, String classKey) {
            this.className = className;
            this.keyAbility = keyAbility;
            this.strength = str;
            this.dexterity = dex;
            this.constitution = con;
            this.intelligence = intel;
            this.wisdom = wis;
            this.charisma = cha;
            this.classKey = classKey;
        }
    }

    /**
     * 将情感角色转换为DND角色
     *
     * @param emoChar   情感角色
     * @param sessionId 目标会话ID
     * @return 转换后的DND角色
     */
    public DndCharacter convert(EmotionalCharacter emoChar, String sessionId) {
        DndMapping mapping = CATEGORY_MAPPINGS.getOrDefault(
                emoChar.getCategory(), DEFAULT_MAPPING);

        int level = 3;
        int maxHp = calculateHp(mapping.constitution, level);

        DndCharacter dndChar = DndCharacter.builder()
                .characterId("emotional-" + emoChar.getCharacterId())
                .type("NPC")
                .name(emoChar.getName())
                .avatar(emoChar.getAvatar())
                .race("人类")
                .characterClass(mapping.className)
                .level(level)
                .alignment("中立善良")
                .strength(mapping.strength)
                .dexterity(mapping.dexterity)
                .constitution(mapping.constitution)
                .intelligence(mapping.intelligence)
                .wisdom(mapping.wisdom)
                .charisma(mapping.charisma)
                .maxHp(maxHp)
                .currentHp(maxHp)
                .armorClass(12)
                .speed("30")
                .description(emoChar.getAppearance())
                .systemPrompt(buildEmotionalPrompt(emoChar, mapping))
                .backstory(buildBackstory(emoChar))
                .backpack(buildBackpack(mapping.classKey))
                .equipment(buildEquipment(mapping.classKey))
                .skills(buildSkills(mapping.classKey, mapping.keyAbility))
                .languages("通用语")
                .createdBy(emoChar.getCreatedBy())
                .sessionId(sessionId)
                .createdAt(LocalDateTime.now())
                .build();

        // 保存到数据库
        characterRepository.save(dndChar);
        log.info("情感角色 {} 转换为DND角色 {} (职业: {})",
                emoChar.getName(), dndChar.getName(), mapping.className);

        return dndChar;
    }

    /**
     * 构建情感提示词
     */
    private String buildEmotionalPrompt(EmotionalCharacter emo, DndMapping mapping) {
        return String.format("""
                
                【角色性格】
                %s
                
                【说话风格】
                %s
                
                【兴趣爱好】
                %s
                
                【喜欢的事物】
                %s
                
                【讨厌的事物】
                %s
                
                【特殊设定】
                %s
                
                你原本是一个来自现实世界的角色，现在穿越/被召唤到了这个奇幻世界。
                请保持你原本的性格和说话方式，但愿意接受这个新世界的设定并参与冒险。
                你是 %s %s，作为玩家的伙伴一起冒险。
                """,
                emo.getPersonality() != null ? emo.getPersonality() : "性格温和",
                emo.getSpeakingStyle() != null ? emo.getSpeakingStyle() : "说话平和",
                emo.getHobbies() != null ? emo.getHobbies() : "无",
                emo.getLikes() != null ? emo.getLikes() : "无",
                emo.getDislikes() != null ? emo.getDislikes() : "无",
                emo.getSystemPrompt() != null ? emo.getSystemPrompt() : "",
                emo.getName(),
                mapping.className
        );
    }

    /**
     * 构建背景故事
     */
    private String buildBackstory(EmotionalCharacter emo) {
        String base = emo.getBackground() != null ? emo.getBackground() : "";
        return String.format("""
                %s
                
                【相遇】
                %s
                
                【当前状态】
                被召唤到了这个奇幻世界，成为了冒险者的伙伴。
                """,
                base,
                emo.getScenario() != null ? emo.getScenario() : "命运的安排让你们相遇"
        );
    }

    /**
     * 构建背包
     */
    private String buildBackpack(String classKey) {
        return switch (classKey) {
            case "cleric" -> "治疗药水 x3, 圣徽, 祈祷书, 绳索 50尺, 干粮";
            case "wizard" -> "法术书, 法杖, 羊皮纸, 墨水, 干粮";
            case "rogue" -> "盗贼工具, 陷阱探测包, 绳子 50尺, 毒药 (减速)";
            case "bard" -> "乐器 (鲁特琴), 羽毛笔, 乐谱, 干粮";
            default -> "水袋, 干粮, 毯子";
        };
    }

    /**
     * 构建装备
     */
    private String buildEquipment(String classKey) {
        return switch (classKey) {
            case "cleric" -> "链甲, 木槌, 盾牌, 圣徽";
            case "wizard" -> "法袍, 法杖, 匕首";
            case "rogue" -> "皮甲, 短剑 x2, 飞刀 x6, 盗贼工具";
            case "bard" -> "皮甲, 短剑, 短弓, 乐器";
            default -> "皮甲, 长剑, 盾牌";
        };
    }

    /**
     * 构建技能列表
     */
    private String buildSkills(String classKey, String keyAbility) {
        return switch (classKey) {
            case "cleric" -> "宗教, 说服, 医疗, 洞悉";
            case "wizard" -> "奥秘, 历史, 调查, 魔法学";
            case "rogue" -> "巧手, 隐匿, 察觉, 敏捷, 欺瞒";
            case "bard" -> "表演, 说服, 欺瞒, 历史, 魔法学";
            default -> "运动, 察觉";
        };
    }

    /**
     * 计算HP
     * HP = 8(基础) + (CON调整值) + 2 x (等级-1)
     */
    private int calculateHp(int constitution, int level) {
        int conModifier = (constitution - 10) / 2;
        return 8 + conModifier + 2 * (level - 1);
    }

    /**
     * 生成召唤入场剧情
     */
    public String generateEntranceStory(DndCharacter dndChar, String summonScene) {
        if (summonScene != null && !summonScene.isBlank()) {
            return String.format("""
                    
                    【%s】（%s %s Lv.%d）加入了冒险！
                    
                    %s
                    
                    初见印象：%s
                    阵营：%s
                    """,
                    dndChar.getName(),
                    dndChar.getRace(),
                    dndChar.getCharacterClass(),
                    dndChar.getLevel(),
                    summonScene,
                    dndChar.getDescription() != null ? dndChar.getDescription() : "难以形容",
                    dndChar.getAlignment()
            );
        } else {
            return String.format("""
                    
                    【%s】（%s %s Lv.%d）加入了冒险！
                    
                    命运的指引让你们相遇，这位新伙伴将与你一同踏上冒险之旅。
                    
                    阵营：%s
                    """,
                    dndChar.getName(),
                    dndChar.getRace(),
                    dndChar.getCharacterClass(),
                    dndChar.getLevel(),
                    dndChar.getAlignment()
            );
        }
    }
}

package com.fengling.remote.config;

import lombok.Getter;
import lombok.Setter;

import java.util.*;

/**
 * D&D 5e 完整规则配置
 * 基于玩家手册(PHB)和官方扩展规则
 */
public class DndRulesConfig {

    // ==================== 属性定义 ====================

    @Getter
    public enum Ability {
        STRENGTH("力量", "STR"),
        DEXTERITY("敏捷", "DEX"),
        CONSTITUTION("体质", "CON"),
        INTELLIGENCE("智力", "INT"),
        WISDOM("感知", "WIS"),
        CHARISMA("魅力", "CHA");

        private final String chineseName;
        private final String abbreviation;

        Ability(String chineseName, String abbreviation) {
            this.chineseName = chineseName;
            this.abbreviation = abbreviation;
        }

        /** 属性调整值 = (属性值 - 10) / 2 */
        public static int getModifier(int score) {
            return (score - 10) / 2;
        }

        /** 熟练加值表 */
        public static int getProficiencyBonus(int level) {
            if (level >= 17) return 6;
            if (level >= 13) return 5;
            if (level >= 9) return 4;
            if (level >= 5) return 3;
            return 2;
        }
    }

    // ==================== 技能定义 (18个) ====================

    @Getter
    public enum Skill {
        // 力量技能 (1个)
        ATHLETICS("运动", Ability.STRENGTH, "攀爬墙壁、游泳穿越水域、跳跃距离、摔跤对抗"),

        // 敏捷技能 (3个)
        ACROBATICS("杂技", Ability.DEXTERITY, "保持平衡、翻滚躲避、飞越障碍、逃脱束缚"),
        SLEIGHT_OF_HAND("巧手", Ability.DEXTERITY, "偷窃物品、隐藏物品、解开绳结、操作机关"),
        STEALTH("隐匿", Ability.DEXTERITY, "潜行移动、躲藏藏身、悄悄跟随"),

        // 智力技能 (5个)
        ARCANA("奥秘", Ability.INTELLIGENCE, "识别魔法物品、理解魔法符文、回忆魔法知识"),
        HISTORY("历史", Ability.INTELLIGENCE, "回忆历史事件、识别古代遗迹、了解历史人物"),
        INVESTIGATION("调查", Ability.INTELLIGENCE, "搜寻线索、分析推理、解谜解码、寻找隐藏物品"),
        NATURE("自然", Ability.INTELLIGENCE, "识别动植物、追踪野兽、预测天气、理解生态系统"),
        RELIGION("宗教", Ability.INTELLIGENCE, "识别神祇符号、理解宗教仪式、回忆宗教历史"),

        // 感知技能 (4个)
        ANIMAL_HANDLING("驯兽", Ability.WISDOM, "驯服野生动物、骑乘控制、训练动物、安抚受惊动物"),
        INSIGHT("洞察", Ability.WISDOM, "判断谎言、察觉动机、读取情绪、理解社交暗示"),
        MEDICINE("医疗", Ability.WISDOM, "诊断疾病、稳定濒死、识别毒药、评估伤势"),
        PERCEPTION("察觉", Ability.WISDOM, "发现隐藏敌人、听到脚步声、闻到危险、发现陷阱"),
        SURVIVAL("求生", Ability.WISDOM, "追踪猎物、寻找食物、野外导航、识别危险植物"),

        // 魅力技能 (5个)
        DECEPTION("欺瞒", Ability.CHARISMA, "撒谎欺骗、伪装身份、隐藏真相、误导他人"),
        INTIMIDATION("威吓", Ability.CHARISMA, "恐吓敌人、获取信息、逼问供词、建立威信"),
        PERFORMANCE("表演", Ability.CHARISMA, "舞台表演、音乐演奏、讲述故事、哄骗观众"),
        PERSUASION("说服", Ability.CHARISMA, "说服他人、谈判交易、请求帮助、改变主意");

        private final String chineseName;
        private final Ability associatedAbility;
        private final String description;

        Skill(String chineseName, Ability associatedAbility, String description) {
            this.chineseName = chineseName;
            this.associatedAbility = associatedAbility;
            this.description = description;
        }
    }

    // ==================== 职业定义 ====================

    @Getter
    public enum DndClass {
        BARBARIAN("野蛮人", Ability.STRENGTH, "d12", List.of(Ability.STRENGTH, Ability.CONSTITUTION), 2,
                List.of(Skill.ATHLETICS, Skill.ANIMAL_HANDLING, Skill.INSIGHT, Skill.INTIMIDATION, Skill.NATURE, Skill.PERCEPTION, Skill.SURVIVAL)),
        BARD("吟游诗人", Ability.CHARISMA, "d8", List.of(Ability.DEXTERITY, Ability.CHARISMA), 4,
                List.of(Skill.ACROBATICS, Skill.ANIMAL_HANDLING, Skill.ARCANA, Skill.ATHLETICS, Skill.DECEPTION, Skill.HISTORY, Skill.INSIGHT, Skill.INTIMIDATION, Skill.INVESTIGATION, Skill.MEDICINE, Skill.NATURE, Skill.PERCEPTION, Skill.PERFORMANCE, Skill.PERSUASION, Skill.RELIGION, Skill.SLEIGHT_OF_HAND, Skill.STEALTH, Skill.SURVIVAL)),
        CLERIC("牧师", Ability.WISDOM, "d8", List.of(Ability.WISDOM, Ability.CHARISMA), 2,
                List.of(Skill.HISTORY, Skill.INSIGHT, Skill.MEDICINE, Skill.PERSUASION, Skill.RELIGION)),
        DRUID("德鲁伊", Ability.WISDOM, "d8", List.of(Ability.INTELLIGENCE, Ability.WISDOM), 2,
                List.of(Skill.ARCANA, Skill.ANIMAL_HANDLING, Skill.INSIGHT, Skill.MEDICINE, Skill.NATURE, Skill.PERCEPTION, Skill.RELIGION, Skill.SURVIVAL)),
        FIGHTER("战士", Ability.STRENGTH, "d10", List.of(Ability.STRENGTH, Ability.DEXTERITY), 2,
                List.of(Skill.ACROBATICS, Skill.ANIMAL_HANDLING, Skill.ATHLETICS, Skill.HISTORY, Skill.INSIGHT, Skill.INTIMIDATION, Skill.PERCEPTION, Skill.SURVIVAL)),
        MONK("武僧", Ability.DEXTERITY, "d8", List.of(Ability.STRENGTH, Ability.DEXTERITY), 2,
                List.of(Skill.ACROBATICS, Skill.ATHLETICS, Skill.HISTORY, Skill.INSIGHT, Skill.RELIGION, Skill.SLEIGHT_OF_HAND, Skill.STEALTH)),
        PALADIN("圣武士", Ability.STRENGTH, "d10", List.of(Ability.WISDOM, Ability.CHARISMA), 2,
                List.of(Skill.ATHLETICS, Skill.INSIGHT, Skill.INTIMIDATION, Skill.MEDICINE, Skill.PERSUASION, Skill.RELIGION)),
        RANGER("游侠", Ability.DEXTERITY, "d10", List.of(Ability.DEXTERITY, Ability.WISDOM), 3,
                List.of(Skill.ANIMAL_HANDLING, Skill.ATHLETICS, Skill.ACROBATICS, Skill.ARCANA, Skill.HISTORY, Skill.INSIGHT, Skill.INVESTIGATION, Skill.NATURE, Skill.PERCEPTION, Skill.SLEIGHT_OF_HAND, Skill.STEALTH, Skill.SURVIVAL)),
        ROGUE("游荡者", Ability.DEXTERITY, "d8", List.of(Ability.DEXTERITY, Ability.INTELLIGENCE), 4,
                List.of(Skill.ACROBATICS, Skill.ATHLETICS, Skill.DECEPTION, Skill.INSIGHT, Skill.INTIMIDATION, Skill.INVESTIGATION, Skill.PERCEPTION, Skill.PERFORMANCE, Skill.PERSUASION, Skill.SLEIGHT_OF_HAND, Skill.STEALTH)),
        SORCERER("术士", Ability.CHARISMA, "d6", List.of(Ability.CONSTITUTION, Ability.CHARISMA), 0,
                List.of(Skill.ARCANA, Skill.DECEPTION, Skill.INSIGHT, Skill.INTIMIDATION, Skill.PERSUASION, Skill.RELIGION)),
        WARLOCK("术士", Ability.CHARISMA, "d8", List.of(Ability.WISDOM, Ability.CHARISMA), 0,
                List.of(Skill.ARCANA, Skill.DECEPTION, Skill.HISTORY, Skill.INSIGHT, Skill.INVESTIGATION, Skill.INTIMIDATION, Skill.NATURE, Skill.RELIGION)),
        WIZARD("法师", Ability.INTELLIGENCE, "d6", List.of(Ability.INTELLIGENCE, Ability.WISDOM), 0,
                List.of(Skill.ARCANA, Skill.HISTORY, Skill.INSIGHT, Skill.INVESTIGATION, Skill.MEDICINE, Skill.RELIGION));

        private final String chineseName;
        private final Ability primaryAbility;
        private final String hitDie;
        private final List<Ability> savingThrows;
        private final int skillChoices;
        private final List<Skill> availableSkills;

        DndClass(String chineseName, Ability primary, String hitDie, List<Ability> savingThrows, int skillChoices, List<Skill> availableSkills) {
            this.chineseName = chineseName;
            this.primaryAbility = primary;
            this.hitDie = hitDie;
            this.savingThrows = savingThrows;
            this.skillChoices = skillChoices;
            this.availableSkills = availableSkills;
        }
    }

    // ==================== 种族定义 (含亚种) ====================

    @Getter
    public enum Race {
        // === 人类 ===
        HUMAN("人类", "全属性+1，通用语+1门额外语言", 30,
                Map.of(Ability.STRENGTH, 1, Ability.DEXTERITY, 1, Ability.CONSTITUTION, 1, Ability.INTELLIGENCE, 1, Ability.WISDOM, 1, Ability.CHARISMA, 1),
                List.of("黑暗视觉60尺"), List.of("吟游诗人", "牧师", "德鲁伊", "战士", "武僧", "圣武士", "游侠", "游荡者")),
        VARIANT_HUMAN("变体人类", "两项属性+1，技能熟练+1项，1个自选专长", 30,
                Map.of(Ability.STRENGTH, 1, Ability.DEXTERITY, 1, Ability.CONSTITUTION, 1, Ability.INTELLIGENCE, 1, Ability.WISDOM, 1, Ability.CHARISMA, 1),
                List.of("黑暗视觉60尺"), List.of("吟游诗人", "牧师", "德鲁伊", "战士", "武僧", "圣武士", "游侠", "游荡者")),

        // === 矮人 ===
        HILL_DWARF("山丘矮人", "体质+2，感知+1，每级+1最大HP", 30,
                Map.of(Ability.CONSTITUTION, 2, Ability.WISDOM, 1),
                List.of("黑暗视觉60尺", "毒素豁免优势", "毒素伤害抗性", "武器熟练：战斧、手斧、锤、轻锤"),
        List.of("野蛮人", "牧师", "德鲁伊", "战士", "圣武士", "游侠")),
        MOUNTAIN_DWARF("山地矮人", "体质+2，力量+2，中甲/重甲熟练", 30,
                Map.of(Ability.CONSTITUTION, 2, Ability.STRENGTH, 2),
                List.of("黑暗视觉60尺", "毒素豁免优势", "毒素伤害抗性", "武器熟练：战斧、手斧、锤、轻重甲"),
                List.of("野蛮人", "牧师", "德鲁伊", "战士", "圣武士", "游侠")),
        DUERGAR("杜尔伽矮人", "体质+2，力量+1，幽暗魔法，超级黑暗视觉120尺", 30,
                Map.of(Ability.CONSTITUTION, 2, Ability.STRENGTH, 1),
                List.of("超级黑暗视觉120尺", "毒素豁免优势", "毒素伤害抗性", "幽暗种族：放大术、隐形术"),
                List.of("野蛮人", "牧师", "德鲁伊", "战士", "圣武士", "游侠")),

        // === 精灵 ===
        HIGH_ELF("高等精灵", "敏捷+2，智力+1，1个法师戏法，1个1环法术", 30,
                Map.of(Ability.DEXTERITY, 2, Ability.INTELLIGENCE, 1),
                List.of("黑暗视觉60尺", "魅惑/麻痹豁免优势", "武器熟练：长剑、细剑、短弓、长弓"),
                List.of("法师")),
        WOOD_ELF("木精灵", "敏捷+2，感知+1，速度35尺，隐蔽优势", 35,
                Map.of(Ability.DEXTERITY, 2, Ability.WISDOM, 1),
                List.of("黑暗视觉60尺", "魅惑/麻痹豁免优势", "隐蔽优势", "武器熟练：长剑、细剑、短弓、长弓"),
                List.of("游侠")),
        DROW("卓尔精灵", "敏捷+2，魅力+1，舞光术戏法，阳光敏感", 30,
                Map.of(Ability.DEXTERITY, 2, Ability.CHARISMA, 1),
                List.of("超级黑暗视觉120尺", "魅惑/麻痹豁免优势", "阳光敏感", "舞光术戏法"),
                List.of("吟游诗人")),
        ELADRIN("伊拉夫人", "敏捷+2，魅力+1，附赠动作传送30尺，心灵伤害抗性", 30,
                Map.of(Ability.DEXTERITY, 2, Ability.CHARISMA, 1),
                List.of("黑暗视觉60尺", "魅惑/麻痹豁免优势", "心灵伤害抗性", "附赠动作传送30尺"),
                List.of("法师")),
        SEA_ELF("海精灵", "敏捷+2，体质+1，水下呼吸，游泳速度30尺", 30,
                Map.of(Ability.DEXTERITY, 2, Ability.CONSTITUTION, 1),
                List.of("黑暗视觉60尺", "水下呼吸", "游泳速度30尺"),
                List.of("德鲁伊")),

        // === 半身人 ===
        LIGHTFOOT("高半身人", "敏捷+2，魅力+1，欺瞒、隐匿熟练", 25,
                Map.of(Ability.DEXTERITY, 2, Ability.CHARISMA, 1),
                List.of("25尺速度", "d20掷1时重投", "恐惧豁免优势", "可穿过更大生物空间", "潜行熟练"),
                List.of("吟游诗人", "牧师", "德鲁伊", "战士", "武僧", "圣武士", "游侠", "游荡者")),
        STOUT("胖半身人", "敏捷+2，体质+1，伤害减少", 25,
                Map.of(Ability.DEXTERITY, 2, Ability.CONSTITUTION, 1),
                List.of("25尺速度", "d20掷1时重投", "恐惧豁免优势", "毒素抗性"),
                List.of("吟游诗人", "牧师", "德鲁伊", "战士", "武僧", "圣武士", "游侠", "游荡者")),
        GHOSTWISE("鬼智者半身人", "敏捷+2，感知+1，心灵感应30尺", 25,
                Map.of(Ability.DEXTERITY, 2, Ability.WISDOM, 1),
                List.of("25尺速度", "d20掷1时重投", "恐惧豁免优势", "心灵感应30尺"),
                List.of("游侠")),

        // === 半精灵 ===
        HALF_ELF("半精灵", "魅力+2，两项自选+1，黑暗视觉60尺，魅惑豁免优势，两项额外技能熟练", 30,
                Map.of(Ability.CHARISMA, 2),
                List.of("黑暗视觉60尺", "魅惑/麻痹豁免优势"),
                List.of("吟游诗人", "牧师", "德鲁伊", "战士", "圣武士", "游侠", "游荡者")),

        // === 半兽人 ===
        HALF_ORC("半兽人", "力量+2，体质+1，顽强特性，暴击额外1d10伤害", 30,
                Map.of(Ability.STRENGTH, 2, Ability.CONSTITUTION, 1),
                List.of("黑暗视觉60尺", "顽强：HP归0时恢复1HP(长休一次)", "蛮力攻击+1", "野蛮袭击：暴击额外1d10伤害"),
                List.of("野蛮人", "牧师", "德鲁伊", "战士", "圣武士", "游侠", "游荡者")),

        // === 侏儒 ===
        FOREST_GNOME("森林侏儒", "智力+2，敏捷+1，隐蔽优势，小动作幻影戏法", 25,
                Map.of(Ability.INTELLIGENCE, 2, Ability.DEXTERITY, 1),
                List.of("黑暗视觉60尺", "隐蔽优势", "小动作幻影戏法"),
                List.of("法师", "术士", "游荡者")),
        ROCK_GNOME("石矮人", "智力+2，体质+1，构造体知识，npo戏法", 25,
                Map.of(Ability.INTELLIGENCE, 2, Ability.CONSTITUTION, 1),
                List.of("黑暗视觉60尺", "智力/感知/魅力魔法豁免优势", "构造体知识：鉴定魔法装置时熟练", "npo戏法"),
                List.of("法师", "术士", "游荡者")),
        DEEP_GNOME("深半侏", "智力+2，敏捷+1，超级黑暗视觉120尺，石栖优势", 25,
                Map.of(Ability.INTELLIGENCE, 2, Ability.DEXTERITY, 1),
                List.of("超级黑暗视觉120尺", "石栖优势", "天生隐形：土中"),
                List.of("法师")),

        // === 提夫林 ===
        ASMODAI_TIEFLING("阿斯莫蒂尔斯提夫林", "魅力+2，智力+1，地狱斥责戏法，火焰抗性", 30,
                Map.of(Ability.CHARISMA, 2, Ability.INTELLIGENCE, 1),
                List.of("黑暗视觉60尺", "火焰抗性", "地狱斥责戏法"),
                List.of("吟游诗人", "术士", "法师")),
        MEPHISTO_TIEFLING("梅菲斯托费勒斯提夫林", "魅力+2，智力+1，灼热辐射戏法，火焰抗性", 30,
                Map.of(Ability.CHARISMA, 2, Ability.INTELLIGENCE, 1),
                List.of("黑暗视觉60尺", "火焰抗性", "灼热辐射戏法"),
                List.of("吟游诗人", "术士", "法师")),
        ZARIEL_TIEFLING("扎里尔提夫林", "魅力+2，力量+1，神导术戏法，火焰抗性", 30,
                Map.of(Ability.CHARISMA, 2, Ability.STRENGTH, 1),
                List.of("黑暗视觉60尺", "火焰抗性", "神导术戏法"),
                List.of("吟游诗人", "圣武士")),
        DISPATER_TIEFLING("迪斯帕特提夫林", "魅力+2，敏捷+1，巧手戏法，火焰抗性", 30,
                Map.of(Ability.CHARISMA, 2, Ability.DEXTERITY, 1),
                List.of("黑暗视觉60尺", "火焰抗性", "巧手戏法"),
                List.of("吟游诗人", "游荡者", "法师")),
        FIERNA_TIEFLING("菲尔娜提夫林", "魅力+2，感知+1，魅力修正加心灵感应", 30,
                Map.of(Ability.CHARISMA, 2, Ability.WISDOM, 1),
                List.of("黑暗视觉60尺", "火焰抗性", "魅力修正心灵感应60尺"),
                List.of("吟游诗人", "术士")),
        LEYONLINE_TIEFLING("利刃提夫林", "敏捷+1，魅力+2，暗影领域戏法，火焰抗性", 30,
                Map.of(Ability.CHARISMA, 2, Ability.DEXTERITY, 1),
                List.of("黑暗视觉60尺", "火焰抗性", "暗影领域戏法"),
                List.of("游荡者", "法师")),

        // === 龙裔 ===
        BLACK_DRAGONBORN("黑龙裔", "力量+2，魅力+1，酸液伤害抗性，喷吐攻击(5d8酸液30尺线型)", 30,
                Map.of(Ability.STRENGTH, 2, Ability.CHARISMA, 1),
                List.of("酸液伤害抗性", "喷吐攻击：5d8酸液30尺线型(短休恢复)"),
                List.of("野蛮人", "战士", "圣武士")),
        BLUE_DRAGONBORN("蓝龙裔", "力量+2，魅力+1，闪电伤害抗性，喷吐攻击(5d8闪电30尺线型)", 30,
                Map.of(Ability.STRENGTH, 2, Ability.CHARISMA, 1),
                List.of("闪电伤害抗性", "喷吐攻击：5d8闪电30尺线型(短休恢复)"),
                List.of("野蛮人", "战士", "圣武士")),
        BRASS_DRAGONBORN("黄铜龙裔", "力量+2，魅力+1，火焰伤害抗性，喷吐攻击(5d8火焰30尺线型)", 30,
                Map.of(Ability.STRENGTH, 2, Ability.CHARISMA, 1),
                List.of("火焰伤害抗性", "喷吐攻击：5d8火焰30尺线型(短休恢复)"),
                List.of("野蛮人", "战士", "圣武士")),
        BRONZE_DRAGONBORN("青铜龙裔", "力量+2，魅力+1，闪电伤害抗性，喷吐攻击(5d8闪电30尺线型)", 30,
                Map.of(Ability.STRENGTH, 2, Ability.CHARISMA, 1),
                List.of("闪电伤害抗性", "喷吐攻击：5d8闪电30尺线型(短休恢复)"),
                List.of("野蛮人", "战士", "圣武士")),
        COPPER_DRAGONBORN("铜龙裔", "力量+2，魅力+1，酸液伤害抗性，喷吐攻击(5d8酸液30尺线型)", 30,
                Map.of(Ability.STRENGTH, 2, Ability.CHARISMA, 1),
                List.of("酸液伤害抗性", "喷吐攻击：5d8酸液30尺线型(短休恢复)"),
                List.of("野蛮人", "战士", "圣武士")),
        GOLD_DRAGONBORN("金龙裔", "力量+2，魅力+1，火焰伤害抗性，喷吐攻击(5d8火焰15尺锥形)", 30,
                Map.of(Ability.STRENGTH, 2, Ability.CHARISMA, 1),
                List.of("火焰伤害抗性", "喷吐攻击：5d8火焰15尺锥形(短休恢复)"),
                List.of("野蛮人", "战士", "圣武士")),
        GREEN_DRAGONBORN("绿龙裔", "力量+2，魅力+1，毒素伤害抗性，喷吐攻击(5d8毒素15尺锥形)", 30,
                Map.of(Ability.STRENGTH, 2, Ability.CHARISMA, 1),
                List.of("毒素伤害抗性", "喷吐攻击：5d8毒素15尺锥形(短休恢复)"),
                List.of("野蛮人", "战士", "圣武士")),
        RED_DRAGONBORN("红龙裔", "力量+2，魅力+1，火焰伤害抗性，喷吐攻击(5d8火焰15尺锥形)", 30,
                Map.of(Ability.STRENGTH, 2, Ability.CHARISMA, 1),
                List.of("火焰伤害抗性", "喷吐攻击：5d8火焰15尺锥形(短休恢复)"),
                List.of("野蛮人", "战士", "圣武士")),
        SILVER_DRAGONBORN("银龙裔", "力量+2，魅力+1，寒冷伤害抗性，喷吐攻击(5d8寒冷15尺锥形)", 30,
                Map.of(Ability.STRENGTH, 2, Ability.CHARISMA, 1),
                List.of("寒冷伤害抗性", "喷吐攻击：5d8寒冷15尺锥形(短休恢复)"),
                List.of("野蛮人", "战士", "圣武士")),
        WHITE_DRAGONBORN("白龙裔", "力量+2，魅力+1，寒冷伤害抗性，喷吐攻击(5d8寒冷15尺锥形)", 30,
                Map.of(Ability.STRENGTH, 2, Ability.CHARISMA, 1),
                List.of("寒冷伤害抗性", "喷吐攻击：5d8寒冷15尺锥形(短休恢复)"),
                List.of("野蛮人", "战士", "圣武士")),

        // === 元素裔 ===
        AIR_GENASI("风元素裔", "体质+2，敏捷+1，悬浮特性，闪电抗性，塑风术戏法", 30,
                Map.of(Ability.CONSTITUTION, 2, Ability.DEXTERITY, 1),
                List.of("黑暗视觉60尺", "悬浮：漂浮10尺", "闪电抗性", "塑风术戏法"),
                List.of("野蛮人", "牧师", "德鲁伊", "战士", "法师")),
        EARTH_GENASI("土元素裔", "体质+2，敏捷+1，困难地形无消耗，毒素抗性，石形状戏法", 30,
                Map.of(Ability.CONSTITUTION, 2, Ability.DEXTERITY, 1),
                List.of("黑暗视觉60尺", "困难地形无消耗", "毒素抗性", "石形状戏法"),
                List.of("野蛮人", "牧师", "德鲁伊", "战士", "圣武士")),
        FIRE_GENASI("火元素裔", "体质+2，智力+1，火焰抗性，控制火焰戏法", 30,
                Map.of(Ability.CONSTITUTION, 2, Ability.INTELLIGENCE, 1),
                List.of("黑暗视觉60尺", "火焰抗性", "控制火焰戏法"),
                List.of("野蛮人", "牧师", "德鲁伊", "战士", "法师")),
        WATER_GENASI("水元素裔", "体质+2，感知+1，水下呼吸，游泳30尺，酸液抗性", 30,
                Map.of(Ability.CONSTITUTION, 2, Ability.WISDOM, 1),
                List.of("黑暗视觉60尺", "水下呼吸", "游泳速度30尺", "酸液抗性"),
                List.of("德鲁伊", "战士")),

        // === 特殊种族 ===
        GOLIATH("巨人裔", "力量+2，体质+1，巨大身躯，岩肤，知识：巨人", 30,
                Map.of(Ability.STRENGTH, 2, Ability.CONSTITUTION, 1),
                List.of("巨大身躯：5-8尺", "岩肤：被重击伤害-1", "知识(巨人)熟练"),
                List.of("野蛮人", "战士", "游侠")),
        AASIMAR("阿斯姆裔", "魅力+2，光明传承，伤害抗性，疗伤术戏法", 30,
                Map.of(Ability.CHARISMA, 2),
                List.of("黑暗视觉60尺", "火焰/毒素/死灵抗性", "疗伤术戏法", "光明/防护/治愈1/日"),
                List.of("牧师", "圣武士", "吟游诗人"));

        private final String chineseName;
        private final String description;
        private final int speed;
        private final Map<Ability, Integer> abilityScoreIncrease;
        private final List<String> features;
        private final List<String> recommendedClasses;

        Race(String chineseName, String description, int speed, Map<Ability, Integer> increases,
             List<String> features, List<String> recommendedClasses) {
            this.chineseName = chineseName;
            this.description = description;
            this.speed = speed;
            this.abilityScoreIncrease = increases;
            this.features = features;
            this.recommendedClasses = recommendedClasses;
        }
    }

    // ==================== 法术学派 ====================

    @Getter
    public enum SpellSchool {
        ABJURATION("防护", "防护系", "创造魔法屏障、抵消能量、阻止伤害"),
        CONJURATION("咒法", "咒法系", "召唤生物、传送、创造物品和传送门"),
        DIVINATION("预言", "预言系", "揭示信息、感知过去、预知未来"),
        ENCHANTMENT("惑控", "惑控系", "影响头脑、操纵思想、魅惑生物"),
        EVOCATION("塑能", "塑能系", "创造能量、火焰、冰霜、闪电等元素伤害"),
        ILLUSION("幻术", "幻术系", "创造幻象、欺骗感官、隐藏真实"),
        NECROMANCY("死灵", "死灵系", "操纵生命能量、召唤不死生物、造成负面状态"),
        TRANSMUTATION("变化", "变化系", "改变物质形态、变形、加速时间");

        private final String englishName;
        private final String chineseName;
        private final String description;

        SpellSchool(String en, String cn, String description) {
            this.englishName = en;
            this.chineseName = cn;
            this.description = description;
        }
    }

    // ==================== 法术定义 ====================

    @Setter
    @Getter
    public static class Spell {
        private String id;
        private String englishName;
        private String chineseName;
        private int level;
        private SpellSchool school;
        private String castingTime;
        private String range;
        private String components;
        private String duration;
        private String description;
        private boolean concentration;
        private List<String> classes;
        private String higherLevel;
        private String materialComponent;

        public String getLevelText() {
            return level == 0 ? "戏法" : "等级 " + level;
        }
    }

    /** 完整法术数据库 */
    public static final Map<Integer, List<Spell>> SPELL_BY_LEVEL = new HashMap<>();

    /** 职业法术映射 */
    public static final Map<String, Set<String>> SPELLS_BY_CLASS = new HashMap<>();

    static {
        initSpells();
    }

    private static void initSpells() {
        // ==================== 戏法 (0级) ====================
        List<Spell> cantrips = new ArrayList<>();

        // 塑能戏法
        addSpell(cantrips, "fire-bolt", "Fire Bolt", "火焰箭", 0, SpellSchool.EVOCATION,
                "1动作", "120英尺", "V, S", "立即", false,
                "远程法术攻击，命中1d10火焰伤害。", List.of("法师", "术士"), null, null);
        addSpell(cantrips, "ray-of-frost", "Ray of Frost", "冻寒射线", 0, SpellSchool.EVOCATION,
                "1动作", "60英尺", "V, S", "立即", false,
                "远程法术攻击，命中1d8寒冷伤害，速度降低10英尺直到你的下一回合。", List.of("法师", "术士"), null, null);
        addSpell(cantrips, "shocking-grasp", "Shocking Grasp", "电击掌握", 0, SpellSchool.EVOCATION,
                "1动作", "触及", "V, S", "立即", false,
                "近战法术攻击，命中2d8闪电伤害。你在目标身上有优势如果它正在穿戴盔甲。", List.of("法师", "术士"), null, null);
        addSpell(cantrips, "acid-splash", "Acid Splash", "酸液溅射", 0, SpellSchool.EVOCATION,
                "1动作", "60英尺", "V, S", "立即", false,
                "向一个生物或一个方块投掷酸液。命中1d6酸液伤害。", List.of("法师", "术士"), null, null);
        addSpell(cantrips, "poison-spray", "Poison Spray", "毒液喷射", 0, SpellSchool.EVOCATION,
                "1动作", "10英尺", "V, S", "立即", false,
                "向一个生物喷出毒气。目标必须进行体质豁免，失败受到1d12毒素伤害。", List.of("德鲁伊", "术士", "法师"), null, null);
        addSpell(cantrips, "produce-flame", "Produce Flame", "火焰掌握", 0, SpellSchool.EVOCATION,
                "1动作", "触及", "V, S", "立即", false,
                "创造一团火焰，对一个生物造成1d8火焰伤害。", List.of("德鲁伊"), null, null);
        addSpell(cantrips, "sacred-flame", "Sacred Flame", "圣火", 0, SpellSchool.EVOCATION,
                "1动作", "60英尺", "V, S", "立即", false,
                "目标头顶降下神圣火焰。目标进行敏捷豁免，失败受到1d8光耀伤害。", List.of("牧师"), null, null);
        addSpell(cantrips, "thorn-whip", "Thorn Whip", "荆棘之鞭", 0, SpellSchool.TRANSMUTATION,
                "1动作", "30英尺", "V, M", "立即", false,
                "创造荆棘之鞭进行近战法术攻击，将目标拉近10英尺。", List.of("德鲁伊"), null, null);

        // 防护戏法
        addSpell(cantrips, "blade-ward", "Blade Ward", "剑刃护盾", 0, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S", "1轮", false,
                "近战武器伤害对你的抗性直到你的下一回合。", List.of("吟游诗人", "术士"), null, null);
        addSpell(cantrips, "resistance", "Resistance", "抵抗术", 0, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S, M", "立即", false,
                "一个自愿生物投一个d4并加上投掷结果作为一次豁免的加成。", List.of("牧师", "德鲁伊"), null, null);
        addSpell(cantrips, "spare-the-dying", "Spare the Dying", "垂死保命", 0, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S", "立即", false,
                "稳定一个濒死生物的生命。", List.of("牧师"), null, null);

        // 预言戏法
        addSpell(cantrips, "guidance", "Guidance", "神导术", 0, SpellSchool.DIVINATION,
                "1动作", "触及", "V, S", "立即", false,
                "一个生物在一次属性检定上投一个d4并加上投掷结果作为加成。", List.of("牧师", "德鲁伊"), null, null);
        addSpell(cantrips, "light", "Light", "光亮术", 0, SpellSchool.EVOCATION,
                "1动作", "触及", "V, M", "1小时", false,
                "使一个物体在60英尺内发光照明。", List.of("牧师", "法师", "术士"), null, null);
        addSpell(cantrips, "mending", "Mending", "修复术", 0, SpellSchool.TRANSMUTATION,
                "1动作", "触及", "V, S, M", "立即", false,
                "修复一个破损物体的一处破损。", List.of("牧师", "法师", "德鲁伊"), null, null);
        addSpell(cantrips, "message", "Message", "传讯术", 0, SpellSchool.TRANSMUTATION,
                "1动作", "120英尺", "V, S, M", "立即", false,
                "向一个生物低声耳语，只有目标能听到并可以回复。", List.of("吟游诗人", "法师"), null, null);
        addSpell(cantrips, "prestidigitation", "Prestidigitation", "法师戏法", 0, SpellSchool.TRANSMUTATION,
                "1动作", "10英尺", "V, S", "立即", false,
                "执行各种小魔法效果：清洁、染色、冷却、加热、轻度物品等。", List.of("吟游诗人", "术士", "法师"), null, null);
        addSpell(cantrips, "true-strike", "True Strike", "精准打击", 0, SpellSchool.DIVINATION,
                "1动作", "30英尺", "V, S", "立即", false,
                "在下一个回合中，你对一个目标的攻击投骰获得优势。", List.of("吟游诗人", "术士", "法师"), null, null);

        // 幻术戏法
        addSpell(cantrips, "dancing-lights", "Dancing Lights", "舞光术", 0, SpellSchool.ILLUSION,
                "1动作", "120英尺", "V, M", "立即", false,
                "创造最多四个光球或光柱，在范围内自由移动。", List.of("吟游诗人", "术士", "法师"), null, null);
        addSpell(cantrips, "ghost-sound", "Ghost Sound", "幻音声响", 0, SpellSchool.ILLUSION,
                "1动作", "60英尺", "V, M", "立即", false,
                "创造微弱的声音，在范围内复制噪音。", List.of("吟游诗人", "法师"), null, null);
        addSpell(cantrips, "minor-illusion", "Minor Illusion", "次级幻影", 0, SpellSchool.ILLUSION,
                "1动作", "30英尺", "V, S, M", "立即", false,
                "在30英尺内创造一个幻音或幻象图像。", List.of("吟游诗人", "术士", "法师"), null, null);

        // 惑控戏法
        addSpell(cantrips, "friends", "Friends", "友情术", 0, SpellSchool.ENCHANTMENT,
                "1动作", "触及", "V, S, M", "立即", false,
                "在一次魅力检定上对一个生物获得优势。目标会察觉到你试图影响它。", List.of("吟游诗人", "术士", "法师"), null, null);

        // 死灵戏法
        addSpell(cantrips, "chill-touch", "Chill Touch", "冻寒之触", 0, SpellSchool.NECROMANCY,
                "1动作", "120英尺", "V, S", "立即", false,
                "远程攻击造成1d8黯蚀伤害，目标下个回合对你攻击有劣势。", List.of("法师", "术士"), null, null);
        addSpell(cantrips, "spare-the-dying", "Spare the Dying", "稳定伤势", 0, SpellSchool.NECROMANCY,
                "1动作", "触及", "V, S", "立即", false,
                "稳定一个濒死生物的生命。", List.of("牧师"), null, null);

        SPELL_BY_LEVEL.put(0, cantrips);

        // ==================== 1级法术 ====================
        List<Spell> level1 = new ArrayList<>();

        // 塑能
        addSpell(level1, "magic-missile", "Magic Missile", "魔法飞弹", 1, SpellSchool.EVOCATION,
                "1动作", "120英尺", "V, S", "立即", false,
                "创造1-4枚魔法飞弹，每枚自动命中1个生物造成1d4+1力场伤害。", List.of("法师", "术士"), null, null);
        addSpell(level1, "burning-hands", "Burning Hands", "燃烧之手", 1, SpellSchool.EVOCATION,
                "1动作", "自身(15尺锥形)", "V, S", "立即", false,
                "火焰从你手中喷出。范围内生物进行敏捷豁免，失败受到3d6火焰伤害。", List.of("法师", "术士"), null, "每高一环多2d6");
        addSpell(level1, "thunderwave", "Thunderwave", "雷鸣波", 1, SpellSchool.EVOCATION,
                "1动作", "自身(15尺立方)", "V, S", "立即", false,
                "雷鸣能量从你身上爆发。生物进行体质豁免，失败受到2d8雷鸣伤害并被推开10英尺。", List.of("法师", "术士", "德鲁伊"), null, "每高一环多1d8");
        addSpell(level1, "chromatic-orb", "Chromatic Orb", "彩色宝珠", 1, SpellSchool.EVOCATION,
                "1动作", "30英尺", "V, S, M", "立即", false,
                "创造一个能量球，选择 acid/cold/fire/lightning/poison/thunder 对一个生物造成3d8对应伤害。", List.of("法师", "术士"), null, "每高一环多1d8");
        addSpell(level1, "guiding-bolt", "Guiding Bolt", "导向螺栓", 1, SpellSchool.EVOCATION,
                "1动作", "30英尺", "V, S", "立即", true,
                "远程攻击命中造成4d6光耀伤害，下个攻击对目标有优势。", List.of("牧师"), null, "每高一环多1d6");
        addSpell(level1, "cure-wounds", "Cure Wounds", "疗伤术", 1, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S", "立即", false,
                "触碰一个生物治疗1d8+属性调整值的生命值。", List.of("牧师", "德鲁伊", "圣武士", "吟游诗人"), null, "每高一环多1d8");
        addSpell(level1, "healing-word", "Healing Word", "治疗真言", 1, SpellSchool.ABJURATION,
                "1附赠动作", "60英尺", "V", "立即", false,
                "说出一个治疗词语，让一个生物恢复1d4+属性调整值HP。", List.of("牧师", "德鲁伊", "吟游诗人"), null, "每高一环多1d4");
        addSpell(level1, "inflict-wounds", "Inflict Wounds", "致病打击", 1, SpellSchool.NECROMANCY,
                "1动作", "触及", "V, S", "立即", false,
                "近战法术攻击命中造成3d10黯蚀伤害。", List.of("牧师"), null, "每高一环多1d10");

        // 防护
        addSpell(level1, "shield", "Shield", "护盾术", 1, SpellSchool.ABJURATION,
                "1反应", "自身", "V, S", "1轮", false,
                "因攻击或魔法飞弹导致被击中时使用。你的AC+5直到你的下一回合结束。", List.of("法师", "术士"), null, null);
        addSpell(level1, "mage-armor", "Mage Armor", "法师护甲", 1, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S, M", "8小时", false,
                "触碰一个自愿生物。在其AC上获得13+敏捷调整值直到法术终止。", List.of("法师"), null, null);
        addSpell(level1, "protection-from-evil-and-good", "Protection from Evil and Good", "防护善恶", 1, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S, M", "立即", true,
                "目标在对抗异怪、精类、精灵、不死生物和异界生物时获得保护。", List.of("牧师", "法师", "圣武士"), null, null);
        addSpell(level1, "shield-of-faith", "Shield of Faith", "信仰护盾", 1, SpellSchool.ABJURATION,
                "1反应", "60英尺", "V, S, M", "立即", true,
                "一个可见目标获得+2AC加值。", List.of("牧师", "圣武士"), null, null);
        addSpell(level1, "detect-magic", "Detect Magic", "侦测魔法", 1, SpellSchool.DIVINATION,
                "1动作(仪式)", "自身(30尺半径)", "V, S", "立即", true,
                "感知30英尺内魔法物品、结界或魔法效果的存在。", List.of("牧师", "法师", "德鲁伊", "吟游诗人"), null, null);
        addSpell(level1, "identify", "Identify", "鉴定术", 1, SpellSchool.DIVINATION,
                "1分钟(仪式)", "触及", "V, S, M", "立即", false,
                "鉴定一个魔法物品或一个生物身上最多3个魔法。", List.of("法师", "吟游诗人"), null, null);
        addSpell(level1, "sleep", "Sleep", "睡眠术", 1, SpellSchool.ILLUSION,
                "1动作", "90英尺", "V, S, M", "立即", false,
                "创造一个5d8 HP的睡眠区域。受影响的生物按生命值从低到高沉睡。", List.of("法师", "吟游诗人", "术士"), null, "每高一环多2d8");
        addSpell(level1, "charm-person", "Charm Person", "魅惑人类", 1, SpellSchool.ENCHANTMENT,
                "1动作", "30英尺", "V, S", "1小时", false,
                "让一个人类类生物将你视为朋友。在社交检定上有优势。", List.of("吟游诗人", "术士", "法师", "德鲁伊"), null, null);
        addSpell(level1, "bless", "Bless", "祝福术", 1, SpellSchool.ENCHANTMENT,
                "1动作", "30英尺", "V, S, M", "立即", true,
                "祝福最多三个生物。它们在攻击投骰和豁免上获得d4加值。", List.of("牧师", "圣武士"), null, null);
        addSpell(level1, "bane", "Bane", "降祸术", 1, SpellSchool.ENCHANTMENT,
                "1动作", "30英尺", "V, S, M", "立即", true,
                "诅咒最多三个生物。它们在攻击投骰和豁免上受到d4减值。", List.of("吟游诗人", "牧师"), null, null);
        addSpell(level1, "command", "Command", "指令术", 1, SpellSchool.ENCHANTMENT,
                "1动作", "60英尺", "V", "立即", false,
                "对一个人类类生物喊出指令：Approach/Away/Fall/Drop/Flee/Halt。", List.of("牧师", "圣武士"), null, null);
        addSpell(level1, "entangle", "Entangle", "纠缠术", 1, SpellSchool.CONJURATION,
                "1动作", "90英尺", "V, S", "立即", true,
                "在20英尺方块内创造荆棘。生物进行力量豁免，失败被束缚。", List.of("德鲁伊"), null, null);
        addSpell(level1, "faerie-fire", "Faerie Fire", "精灵之火", 1, SpellSchool.EVOCATION,
                "1动作", "60英尺", "V", "立即", true,
                "照亮20英尺立方区域。被照亮的生物攻击劣势，所有人对它们攻击有优势。", List.of("德鲁伊", "吟游诗人"), null, null);
        addSpell(level1, "fog-cloud", "Fog Cloud", "云雾术", 1, SpellSchool.CONJURATION,
                "1动作", "120英尺", "V, S", "立即", true,
                "在半径20英尺的球状区域创造浓雾。区域内重度遮蔽。", List.of("德鲁伊", "游侠", "法师", "术士"), null, "每高一环多两尺半径");
        addSpell(level1, "goodberry", "Goodberry", "好浆果", 1, SpellSchool.TRANSMUTATION,
                "1动作", "触及", "V, S, M", "立即", false,
                "创造3个浆果，治疗1点HP，可维持一天。", List.of("德鲁伊", "游侠"), null, null);
        addSpell(level1, "jump", "Jump", "跳跃术", 1, SpellSchool.TRANSMUTATION,
                "1动作", "触及", "V, S, M", "1分钟", false,
                "目标跳跃距离三倍。", List.of("德鲁伊", "游侠", "法师"), null, null);
        addSpell(level1, "longstrider", "Longstrider", "移速术", 1, SpellSchool.TRANSMUTATION,
                "1动作", "触及", "V, S, M", "1小时", false,
                "目标速度增加10英尺。", List.of("德鲁伊", "游侠", "法师", "牧师"), null, null);
        addSpell(level1, "speak-with-animals", "Speak with Animals", "动物交谈", 1, SpellSchool.DIVINATION,
                "1动作(仪式)", "自身", "V, S", "立即", false,
                "理解并与动物交流1分钟。", List.of("德鲁伊", "游侠", "吟游诗人"), null, null);

        SPELL_BY_LEVEL.put(1, level1);

        // ==================== 2级法术 ====================
        List<Spell> level2 = new ArrayList<>();

        addSpell(level2, "scorching-ray", "Scorching Ray", "灼热射线", 2, SpellSchool.EVOCATION,
                "1动作", "120英尺", "V, S", "立即", false,
                "发射3道射线。每道射线作为远程法术攻击造成2d6火焰伤害。", List.of("法师", "术士"), null, "每高一环多一道射线");
        addSpell(level2, "mirror-image", "Mirror Image", "镜像术", 2, SpellSchool.ILLUSION,
                "1动作", "触及", "V, S", "立即", false,
                "创造3个你自己的幻象副本。攻击必须通过AC对抗它们。", List.of("法师", "术士"), null, null);
        addSpell(level2, "misty-step", "Misty Step", "迷雾步", 2, SpellSchool.CONJURATION,
                "1附赠动作", "触及", "V", "立即", false,
                "被一道闪光包围，传送到30英尺内的可见位置。", List.of("法师", "术士", "德鲁伊", "吟游诗人", "游侠"), null, null);
        addSpell(level2, "invisibility", "Invisibility", "隐形术", 2, SpellSchool.ILLUSION,
                "1动作", "触及", "V, S, M", "立即", true,
                "一个生物或物品变得隐形直到它攻击或施法。", List.of("法师", "术士", "吟游诗人"), null, "每高一环多一个目标");
        addSpell(level2, "shatter", "Shatter", "碎裂术", 2, SpellSchool.EVOCATION,
                "1动作", "60英尺", "V, S, M", "立即", false,
                "创造一声震耳欲聋的噪音。范围内生物进行体质豁免，失败受到4d8雷鸣伤害。", List.of("法师", "术士", "术士"), null, "每高一环多1d8");
        addSpell(level2, "darkness", "Darkness", "黑暗术", 2, SpellSchool.EVOCATION,
                "1动作", "60英尺", "V, M", "立即", true,
                "在指定位置创造半径20英尺的黑暗区域。黑暗区域内生物有黑暗视觉。", List.of("法师", "术士"), null, null);
        addSpell(level2, "hold-person", "Hold Person", "定身术", 2, SpellSchool.ENCHANTMENT,
                "1动作", "60英尺", "V, S, M", "立即", true,
                "一个人类类生物麻痹。目标每回合可以重试豁免。", List.of("法师", "德鲁伊", "牧师", "吟游诗人", "术士"), null, "每高一环多一个目标");
        addSpell(level2, "web", "Web", "蛛网术", 2, SpellSchool.CONJURATION,
                "1动作", "60英尺", "V, S, M", "立即", true,
                "在20英尺立方内创造厚实的蛛网。陷入网中的生物被束缚。", List.of("法师", "德鲁伊", "游侠"), null, null);
        addSpell(level2, "flame-blade", "Flame Blade", "焰刃术", 2, SpellSchool.EVOCATION,
                "1附赠动作", "触及", "V, S, M", "立即", true,
                "创造一把燃烧的剑造成3d6火焰伤害。", List.of("德鲁伊"), null, null);
        addSpell(level2, "heat-metal", "Heat Metal", "灼热金属", 2, SpellSchool.TRANSMUTATION,
                "1动作", "60英尺", "V, S, M", "立即", true,
                "使一件金属物品热得发光。穿戴它的人受到2d8火焰伤害。", List.of("德鲁伊", "吟游诗人"), null, "每高一环多1d8");
        addSpell(level2, "spike-growth", "Spike Growth", "荆棘丛生", 2, SpellSchool.TRANSMUTATION,
                "1动作", "150英尺", "V, S, M", "立即", true,
                "15英尺半径区域内布满荆棘。进入或区域内移动造成2d4穿刺伤害。", List.of("德鲁伊", "游侠"), null, null);
        addSpell(level2, "spiritual-weapon", "Spiritual Weapon", "幽灵武器", 2, SpellSchool.EVOCATION,
                "1附赠动作", "60英尺", "V, S", "1分钟", false,
                "创造一个幽灵武器进行攻击造成2d8+属性调整值力场伤害。", List.of("牧师"), null, "每高一环多1d8");
        addSpell(level2, "aid", "Aid", "援护术", 2, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S, M", "8小时", false,
                "最多三个目标的最大HP和当前HP增加5点。", List.of("牧师", "圣武士"), null, "每高一环多5 HP");
        addSpell(level2, "lesser-restoration", "Lesser Restoration", "次级复原术", 2, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S", "立即", false,
                "终止一个疾病或一种属性伤害，或减少一个生物的麻痹或中毒状态。", List.of("牧师", "德鲁伊", "圣武士", "游侠"), null, null);
        addSpell(level2, "protection-from-poison", "Protection from Poison", "防护毒素", 2, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S", "立即", false,
                "中和目标身上的毒素。目标获得毒素伤害抗性和优势对抗中毒状态。", List.of("牧师", "德鲁伊", "圣武士", "游侠"), null, null);
        addSpell(level2, "zone-of-truth", "Zone of Truth", "诚实领域", 2, SpellSchool.ENCHANTMENT,
                "1动作", "30英尺", "V, S", "立即", false,
                "创造一个30英尺球状区域。在区域内生物无法主动说谎。", List.of("牧师", "圣武士", "吟游诗人"), null, null);
        addSpell(level2, "calm-emotions", "Calm Emotions", "安定心神", 2, SpellSchool.ENCHANTMENT,
                "1动作", "60英尺", "V, S", "立即", true,
                "让一个区域内的生物停止恐慌或魅惑状态。", List.of("吟游诗人", "牧师"), null, null);
        addSpell(level2, "detect-traps", "Detect Traps", "侦测陷阱", 2, SpellSchool.DIVINATION,
                "1动作", "120英尺", "V, S", "立即", false,
                "感知30英尺内的陷阱。", List.of("游侠", "牧师"), null, null);
        addSpell(level2, "locate-object", "Locate Object", "位置感知", 2, SpellSchool.DIVINATION,
                "1动作(仪式)", "自身(1000英尺)", "V, S, M", "立即", true,
                "感知附近特定物体或某种物体的位置。", List.of("法师", "德鲁伊", "游侠", "牧师"), null, null);
        addSpell(level2, "see-invisibility", "See Invisibility", "侦测隐形", 2, SpellSchool.DIVINATION,
                "1动作", "触及", "V, S, M", "1小时", false,
                "看穿隐形生物和物体。", List.of("法师", "吟游诗人", "术士"), null, null);

        SPELL_BY_LEVEL.put(2, level2);

        // ==================== 3级法术 ====================
        List<Spell> level3 = new ArrayList<>();

        addSpell(level3, "fireball", "Fireball", "火球术", 3, SpellSchool.EVOCATION,
                "1动作", "150英尺", "V, S, M", "立即", false,
                "创造一个火球爆发。范围内生物进行敏捷豁免，失败受到8d6火焰伤害。", List.of("法师", "术士"), null, "每高一环多1d6");
        addSpell(level3, "lightning-bolt", "Lightning Bolt", "闪电束", 3, SpellSchool.EVOCATION,
                "1动作", "自身(100尺线型)", "V, S, M", "立即", false,
                "创造一道100尺长5尺宽的闪电。范围内生物进行敏捷豁免，失败受到8d6闪电伤害。", List.of("法师", "术士"), null, "每高一环多1d6");
        addSpell(level3, "fly", "Fly", "飞行术", 3, SpellSchool.TRANSMUTATION,
                "1动作", "触及", "V, S, M", "立即", true,
                "给予一个自愿生物60尺飞行速度。", List.of("法师", "术士", "术士"), null, "每高一环多一个目标");
        addSpell(level3, "haste", "Haste", "加速术", 3, SpellSchool.TRANSMUTATION,
                "1动作", "触及", "V, S, M", "立即", true,
                "目标双倍速度，获得+2AC，一回合额外一次动作。", List.of("法师", "术士"), null, null);
        addSpell(level3, "slow", "Slow", "缓慢术", 3, SpellSchool.TRANSMUTATION,
                "1动作", "120英尺", "V, S, M", "立即", true,
                "减慢最多6个生物。它们速度减半，AC-2，敏捷豁免劣势。", List.of("法师", "术士"), null, null);
        addSpell(level3, "counterspell", "Counterspell", "反魔法", 3, SpellSchool.ABJURATION,
                "1反应", "60英尺", "V, S", "立即", false,
                "尝试打断一个正在施法的生物。打断成功则法术失败。", List.of("法师", "术士", "术士"), null, null);
        addSpell(level3, "dispel-magic", "Dispel Magic", "解除魔法", 3, SpellSchool.ABJURATION,
                "1动作", "120英尺", "V, S", "立即", false,
                "尝试结束一个生物、物品或地点上的一个魔法效果。", List.of("法师", "牧师", "德鲁伊", "吟游诗人", "术士", "游侠"), null, null);
        addSpell(level3, "mass-healing-word", "Mass Healing Word", "群体疗伤真言", 3, SpellSchool.ABJURATION,
                "1附赠动作", "60英尺", "V", "立即", false,
                "最多6个生物各恢复1d4+属性调整值HP。", List.of("吟游诗人", "牧师"), null, "每高一环多1d4");
        addSpell(level3, "mass-cure-wounds", "Mass Cure Wounds", "群体疗伤术", 3, SpellSchool.ABJURATION,
                "1动作", "60英尺", "V, S", "立即", false,
                "最多6个生物各恢复4d8+属性调整值HP。", List.of("吟游诗人", "牧师", "德鲁伊"), null, "每高一环多1d8");
        addSpell(level3, "remove-curse", "Remove Curse", "移除诅咒", 3, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S", "立即", false,
                "移除一个生物或物品身上的所有诅咒效果。", List.of("牧师", "法师", "术士"), null, null);
        addSpell(level3, "bestow-curse", "Bestow Curse", "降灾术", 3, SpellSchool.NECROMANCY,
                "1动作", "触及", "V, S, M", "立即", true,
                "诅咒一个生物。减值攻击/豁免，减值对它的攻击，或每回合失去动作。", List.of("牧师", "法师", "术士"), null, null);
        addSpell(level3, "speak-with-dead", "Speak with Dead", "与死人交谈", 3, SpellSchool.NECROMANCY,
                "1动作", "10英尺", "V, S, M", "10分钟", false,
                "向一具不死生物提问。获得+5加值说谎。", List.of("牧师"), null, null);
        addSpell(level3, "animate-dead", "Animate Dead", "操纵死尸", 3, SpellSchool.NECROMANCY,
                "1分钟", "10英尺", "V, S, M", "立即", false,
                "将一具骷髅或僵尸复活为不死生物为你服务。", List.of("法师", "牧师", "术士"), null, null);
        addSpell(level3, "vampiric-touch", "Vampiric Touch", "吸血鬼之触", 3, SpellSchool.NECROMANCY,
                "1动作", "触及", "V, S", "立即", true,
                "近战法术攻击造成3d6黯蚀伤害，并恢复等量HP。", List.of("法师", "术士"), null, "每高一环多1d6");
        addSpell(level3, "call-lightning", "Call Lightning", "呼唤闪电", 3, SpellSchool.EVOCATION,
                "1动作", "120英尺", "V, S", "立即", true,
                "在云层中召唤闪电。30尺范围内生物受到3d10闪电伤害。", List.of("德鲁伊"), null, "每高一环多1d10");
        addSpell(level3, "plant-growth", "Plant Growth", "植树术", 3, SpellSchool.TRANSMUTATION,
                "1动作或1分钟", "150英尺", "V, S", "立即", false,
                "使一片植物异常生长或创造一个永久的困难地形。", List.of("德鲁伊", "游侠", "吟游诗人"), null, null);
        addSpell(level3, "wind-wall", "Wind Wall", "风墙术", 3, SpellSchool.EVOCATION,
                "1动作", "120英尺", "V, S, M", "立即", true,
                "创造一道防风屏障。保护免受火焰伤害，阻挡气体和飞行物。", List.of("德鲁伊", "游侠", "圣武士"), null, null);
        addSpell(level3, "protection-from-energy", "Protection from Energy", "防护能量", 3, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S", "立即", true,
                "选择一个伤害类型(酸/寒/火/雷/锤)。目标对该类型伤害有抗性。", List.of("牧师", "法师", "德鲁伊", "游侠"), null, null);
        addSpell(level3, "gaseous-form", "Gaseous Form", "气化形体", 3, SpellSchool.TRANSMUTATION,
                "1动作", "触及", "V, S, M", "立即", true,
                "一个自愿生物和它的装备变成半透明云雾。免疫地面效果。", List.of("法师", "术士", "术士"), null, null);
        addSpell(level3, "fear", "Fear", "恐惧波", 3, SpellSchool.ILLUSION,
                "1动作", "自身(30尺锥形)", "V, S, M", "立即", true,
                "创造一个恐惧景象。范围内的生物进行感知豁免，失败则恐惧并逃跑。", List.of("吟游诗人", "法师", "术士", "术士"), null, null);
        addSpell(level3, "hypnotic-pattern", "Hypnotic Pattern", "催眠图纹", 3, SpellSchool.ILLUSION,
                "1动作", "120英尺", "S, M", "立即", true,
                "创造一个吸引注意力的光纹。生物看着它进入魅惑状态。", List.of("吟游诗人", "法师", "术士"), null, null);
        addSpell(level3, "major-image", "Major Image", "高等幻影", 3, SpellSchool.ILLUSION,
                "1动作", "120英尺", "V, S, M", "立即", true,
                "在40尺立方内创造一个大型幻象图像。可交互。", List.of("吟游诗人", "法师", "术士"), null, null);
        addSpell(level3, "phantom-steed", "Phantom Steed", "幻影战马", 3, SpellSchool.ILLUSION,
                "1分钟", "30英尺", "V, S", "1小时", false,
                "创造一匹魔法马幻影。速度100尺，可以奔跑。", List.of("法师", "吟游诗人"), null, null);
        addSpell(level3, "nondetection", "Nondetection", "防侦测", 3, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S, M", "8小时", false,
                "保护一个生物或物品免受侦测魔法。", List.of("吟游诗人", "德鲁伊", "法师", "游侠"), null, null);
        addSpell(level3, "protection-from-energy", "Protection from Energy", "防护能量", 3, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S", "立即", true,
                "目标获得选定的能量类型伤害抗性。", List.of("牧师", "法师", "德鲁伊", "游侠"), null, null);

        SPELL_BY_LEVEL.put(3, level3);

        // ==================== 4级法术 ====================
        List<Spell> level4 = new ArrayList<>();

        addSpell(level4, "dimension-door", "Dimension Door", "任意门", 4, SpellSchool.CONJURATION,
                "1动作", "500英尺", "V", "立即", false,
                "传送到500英尺内的任何可见位置。可携带一个人。", List.of("法师", "术士", "吟游诗人", "游侠"), null, null);
        addSpell(level4, "greater-invisibility", "Greater Invisibility", "高等隐形", 4, SpellSchool.ILLUSION,
                "1动作", "触及", "V, S", "立即", true,
                "一个生物隐形直到它攻击。不需要专注。", List.of("法师", "术士", "吟游诗人"), null, null);
        addSpell(level4, "banishment", "Banishment", "放逐术", 4, SpellSchool.ABJURATION,
                "1动作", "60英尺", "V, S, M", "立即", true,
                "尝试将最多两个生物送往它们的原位位面。", List.of("牧师", "法师", "术士", "术士"), null, "每高一环多一个目标");
        addSpell(level4, "stone-skin", "Stoneskin", "石肤术", 4, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S, M", "立即", true,
                "目标获得非魔法钝击/穿刺/切割伤害的抗性。", List.of("法师", "德鲁伊"), null, null);
        addSpell(level4, "polymorph", "Polymorph", "变形术", 4, SpellSchool.TRANSMUTATION,
                "1动作", "60英尺", "V, S, M", "立即", true,
                "将一个生物变成另一种生物形态。如果新形态有更多HP，保持当前HP。", List.of("法师", "德鲁伊"), null, null);
        addSpell(level4, "wall-of-fire", "Wall of Fire", "火墙术", 4, SpellSchool.EVOCATION,
                "1动作", "120英尺", "V, S, M", "立即", true,
                "创造一道火墙。穿过它的生物受到5d8火焰伤害。", List.of("法师", "德鲁伊", "术士"), null, "每高一环多1d8");
        addSpell(level4, "ice-storm", "Ice Storm", "冰风暴", 4, SpellSchool.EVOCATION,
                "1动作", "300英尺", "V, S, M", "立即", false,
                "在20尺圆柱区域召唤冰雹和碎片。造成4d8钝击和2d8寒冷伤害。", List.of("法师", "德鲁伊", "术士"), null, "每高一环各多1d8");
        addSpell(level4, "dominate-beast", "Dominate Beast", "支配野兽", 4, SpellSchool.ENCHANTMENT,
                "1动作", "60英尺", "V, S", "立即", true,
                "魅惑一个野兽。它听从你的命令。", List.of("德鲁伊", "吟游诗人"), null, null);
        addSpell(level4, "charm-monster", "Charm Monster", "魅惑怪物", 4, SpellSchool.ENCHANTMENT,
                "1动作", "60英尺", "V, S", "立即", false,
                "魅惑一个任意类型的生物。", List.of("吟游诗人", "法师", "术士"), null, null);
        addSpell(level4, "confusion", "Confusion", "困惑术", 4, SpellSchool.ENCHANTMENT,
                "1动作", "90英尺", "V, S, M", "立即", true,
                "使区域内生物困惑，漫无目的地游荡。", List.of("吟游诗人", "法师", "德鲁伊"), null, null);
        addSpell(level4, "dimension-door", "Dimension Door", "异界之门", 4, SpellSchool.CONJURATION,
                "1动作", "500英尺", "V", "立即", false,
                "传送至500尺内可见位置。", List.of("吟游诗人", "法师", "术士", "游侠"), null, null);
        addSpell(level4, "hallucinatory-terrain", "Hallucinatory Terrain", "虚假地形", 4, SpellSchool.ILLUSION,
                "10分钟", "300英尺", "V, S, M", "立即", false,
                "使自然地形看起来像另一种地形类型。", List.of("吟游诗人", "德鲁伊", "法师"), null, null);
        addSpell(level4, "locate-creature", "Locate Creature", "追踪生物", 4, SpellSchool.DIVINATION,
                "1动作(仪式)", "自身(1000英尺)", "V, S, M", "立即", true,
                "定位一个特定的生物或一种类型的生物。", List.of("吟游诗人", "法师", "德鲁伊", "游侠"), null, null);
        addSpell(level4, "freedom-of-movement", "Freedom of Movement", "行动自如", 4, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S, M", "1小时", false,
                "目标可以自由移动，不受羁绊、束缚或减速影响。", List.of("牧师", "德鲁伊", "游侠"), null, null);
        addSpell(level4, "death-ward", "Death Ward", "防死结界", 4, SpellSchool.NECROMANCY,
                "1动作", "触及", "V, S", "8小时", false,
                "在法术持续时间内，目标第一次HP降为0时降至1HP。", List.of("牧师", "圣武士"), null, null);

        SPELL_BY_LEVEL.put(4, level4);

        // ==================== 5级法术 ====================
        List<Spell> level5 = new ArrayList<>();

        addSpell(level5, "cone-of-cold", "Cone of Cold", "寒冰锥", 5, SpellSchool.EVOCATION,
                "1动作", "自身(60尺锥形)", "V, S, M", "立即", false,
                "创造一道寒冷气流。生物进行敏捷豁免，失败受到8d8寒冷伤害。", List.of("法师", "术士"), null, "每高一环多1d8");
        addSpell(level5, "hold-monster", "Hold Monster", "怪物定身", 5, SpellSchool.ENCHANTMENT,
                "1动作", "90英尺", "V, S, M", "立即", true,
                "麻痹一个任意类型生物。", List.of("吟游诗人", "法师", "术士", "术士"), null, "每高一环多一个目标");
        addSpell(level5, "flame-strike", "Flame Strike", "火焰打击", 5, SpellSchool.EVOCATION,
                "1动作", "60英尺", "V, S, M", "立即", false,
                "从天上召唤火焰柱。生物进行敏捷豁免，失败受到4d6火焰和4d6神圣伤害。", List.of("牧师", "圣武士"), null, "每高一环各多1d6");
        addSpell(level5, "mass-suggestion", "Mass Suggestion", "群体暗示", 5, SpellSchool.ENCHANTMENT,
                "1动作", "120英尺", "V, M", "立即", true,
                "对最多12个生物施加暗示。", List.of("吟游诗人", "法师"), null, null);
        addSpell(level5, "mislead", "Mislead", "伪装术", 5, SpellSchool.ILLUSION,
                "1动作", "触及", "V, S", "立即", true,
                "变得隐形并创造一个你的幻象分身。", List.of("吟游诗人", "法师"), null, null);
        addSpell(level5, "seeming", "Seeming", "变颜术", 5, SpellSchool.ILLUSION,
                "1动作", "30英尺", "V, S", "8小时", false,
                "改变最多8个生物的外观。", List.of("吟游诗人", "法师"), null, null);
        addSpell(level5, "greater-restoration", "Greater Restoration", "高等复原术", 5, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S, M", "立即", false,
                "移除一个生物的任意一个状态：附魔/魅惑/恐惧/麻痹/中毒。或者减少一个属性值为2d6。", List.of("牧师", "德鲁伊"), null, null);
        addSpell(level5, "raise-dead", "Raise Dead", "死者复活", 5, SpellSchool.NECROMANCY,
                "1小时", "触及", "V, S, M", "立即", false,
                "复活一个死亡不超过10天的生物。", List.of("牧师", "圣武士"), null, null);
        addSpell(level5, "telekinesis", "Telekinesis", "心灵遥控", 5, SpellSchool.TRANSMUTATION,
                "1动作", "60英尺", "V, S", "立即", true,
                "获得一个物体或生物(至多1000磅)的遥控能力。", List.of("法师", "术士"), null, null);
        addSpell(level5, "wall-of-force", "Wall of Force", "力墙", 5, SpellSchool.EVOCATION,
                "1动作", "120英尺", "V, S", "立即", true,
                "创造一道无形力墙。不可摧毁。", List.of("法师"), null, null);
        addSpell(level5, "wall-of-stones", "Wall of Stone", "石墙术", 5, SpellSchool.EVOCATION,
                "1动作", "120英尺", "V, S, M", "立即", true,
                "创造一道石墙。", List.of("法师", "德鲁伊"), null, null);
        addSpell(level5, "insect-plague", "Insect Plague", "虫群风暴", 5, SpellSchool.CONJURATION,
                "1动作", "300英尺", "V, S, M", "立即", true,
                "召唤一群蝗虫。范围内生物受到4d10穿刺伤害。", List.of("德鲁伊", "吟游诗人"), null, "每高一环多1d10");
        addSpell(level5, "awaken", "Awaken", "唤醒术", 5, SpellSchool.TRANSMUTATION,
                "8小时", "触及", "V, S, M", "立即", false,
                "给一株植物或动物智力。", List.of("德鲁伊"), null, null);
        addSpell(level5, " Commune with Nature", "Commune with Nature", "自然沟通", 5, SpellSchool.DIVINATION,
                "1分钟(仪式)", "自身", "V, S", "立即", false,
                "了解一片区域的地形、动植物、建筑和过往历史。", List.of("德鲁伊", "游侠"), null, null);
        addSpell(level5, "tree-stride", "Tree Stride", "穿树术", 5, SpellSchool.CONJURATION,
                "1动作", "触及", "V, S", "立即", true,
                "进入一颗树并从另一颗树出来。", List.of("德鲁伊", "游侠"), null, null);

        SPELL_BY_LEVEL.put(5, level5);

        // ==================== 6级法术 ====================
        List<Spell> level6 = new ArrayList<>();

        addSpell(level6, "chain-lightning", "Chain Lightning", "连锁闪电", 6, SpellSchool.EVOCATION,
                "1动作", "150英尺", "V, S, M", "立即", false,
                "闪电跳向最多三个额外目标。", List.of("法师"), null, null);
        addSpell(level6, "disintegrate", "Disintegrate", "解离术", 6, SpellSchool.EVOCATION,
                "1动作", "60英尺", "V, S, M", "立即", false,
                "细粒化光束造成10d6+40力场伤害。HP降为0则化为灰尘。", List.of("法师"), null, null);
        addSpell(level6, "heal", "Heal", "治愈术", 6, SpellSchool.ABJURATION,
                "1动作", "60英尺", "V, S", "立即", false,
                "一个生物恢复70HP。", List.of("牧师", "德鲁伊"), null, "每高一环多10 HP");
        addSpell(level6, "dispel-magic-greater", "Dispel Magic", "高等解除魔法", 6, SpellSchool.ABJURATION,
                "1动作", "120英尺", "V, S", "立即", false,
                "高环解除魔法。自动成功解除3环及以下法术。", List.of("牧师", "法师", "德鲁伊", "吟游诗人"), null, null);
        addSpell(level6, "globe-of-invulnerability", "Globe of Invulnerability", "反魔法力场", 6, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S, M", "立即", true,
                "创造一个屏障，阻止低于5环的法术进入。", List.of("法师"), null, null);
        addSpell(level6, "flesh-to-stone", "Flesh to Stone", "化石为泥", 6, SpellSchool.TRANSMUTATION,
                "1动作", "60英尺", "V, S, M", "立即", true,
                "尝试将一个生物变为石像。", List.of("法师", "德鲁伊"), null, null);
        addSpell(level6, "wall-of-ice", "Wall of Ice", "冰墙术", 6, SpellSchool.EVOCATION,
                "1动作", "120英尺", "V, S, M", "立即", true,
                "创造一道冰墙。", List.of("法师"), null, null);
        addSpell(level6, "true-seeing", "True Seeing", "真视术", 6, SpellSchool.DIVINATION,
                "1动作", "触及", "V, S, M", "1小时", false,
                "看穿隐形、黑暗，看清所有事物原本的样子。", List.of("吟游诗人", "牧师", "法师"), null, null);
        addSpell(level6, "eyebite", "Eyebite", "眼击术", 6, SpellSchool.NECROMANCY,
                "1动作", "触及", "V, S", "立即", true,
                "对每个在范围内的生物选择：沉睡/恐惧/疾病。", List.of("吟游诗人", "法师", "术士"), null, null);
        addSpell(level6, "word-of-recall", "Word of Recall", "回返术", 6, SpellSchool.CONJURATION,
                "1动作", "5英尺", "V", "立即", false,
                "将你和一个自愿生物传送到圣地。", List.of("牧师"), null, null);
        addSpell(level6, "find-the-path", "Find the Path", "寻路术", 6, SpellSchool.DIVINATION,
                "1动作", "触及", "V, S, M", "立即", true,
                "指引前往一个地点的最短路线。", List.of("牧师", "德鲁伊"), null, null);
        addSpell(level6, "heroes-feast", "Heroes' Feast", "英雄宴", 6, SpellSchool.CONJURATION,
                "10分钟", "30英尺", "V, S", "立即", false,
                "12个生物获得：治疗2d10+10HP，免疫恐慌/恐惧，吃到美味食物。", List.of("牧师", "德鲁伊"), null, null);
        addSpell(level6, "conjure-fey", "Conjure Fey", "召唤精类", 6, SpellSchool.CONJURATION,
                "1分钟", "90英尺", "V, S", "立即", true,
                "召唤一个精类生物为你战斗。", List.of("德鲁伊"), null, null);
        addSpell(level6, "summon-fiend", "Summon Fiend", "召唤邪魔", 6, SpellSchool.CONJURATION,
                "1动作", "90英尺", "V, S, M", "立即", true,
                "召唤一个邪魔为你战斗。", List.of("术士", "法师", "术士"), null, null);

        SPELL_BY_LEVEL.put(6, level6);

        // ==================== 7级法术 ====================
        List<Spell> level7 = new ArrayList<>();

        addSpell(level7, "plane-shift", "Plane Shift", "异界之门", 7, SpellSchool.CONJURATION,
                "1动作", "触及", "V, S, M", "立即", false,
                "将你和一个生物送往另一个位面。", List.of("牧师", "法师", "德鲁伊", "术士"), null, null);
        addSpell(level7, "mirage-arcane", "Mirage Arcane", "幻象伟业", 7, SpellSchool.ILLUSION,
                "10分钟", "Sight", "V, S", "立即", false,
                "使一片区域看起来像任何地形类型。", List.of("吟游诗人", "法师", "德鲁伊"), null, null);
        addSpell(level7, "project-image", "Project Image", "投影术", 7, SpellSchool.ILLUSION,
                "1动作", "500英里", "V, S, M", "立即", true,
                "创造一个你的幻象分身在别处行动。", List.of("吟游诗人", "法师"), null, null);
        addSpell(level7, "simulacrum", "Simulacrum", "镜像分身", 7, SpellSchool.ILLUSION,
                "12小时", "30英尺", "V, S, M", "立即", false,
                "创造一个生物的完全复制品。", List.of("法师"), null, null);
        addSpell(level7, "regenerate", "Regenerate", "再生术", 7, SpellSchool.TRANSMUTATION,
                "1分钟", "触及", "V, S, M", "1小时", false,
                "目标恢复4d8+15HP，每回合恢复1HP。", List.of("牧师", "德鲁伊"), null, null);
        addSpell(level7, "resurrection", "Resurrection", "复活术", 7, SpellSchool.NECROMANCY,
                "1小时", "触及", "V, S, M", "立即", false,
                "复活一个死亡不超过一个世纪的生物。", List.of("牧师"), null, null);
        addSpell(level7, "symbol", "Symbol", "符文术", 7, SpellSchool.ABJURATION,
                "1分钟", "触及", "V, S, M", "立即", false,
                "创造一个强大的魔法符号。触发时造成伤害或状态效果。", List.of("牧师", "吟游诗人", "法师"), null, null);
        addSpell(level7, "delayed-blast-fireball", "Delayed Blast Fireball", "延迟爆裂火球", 7, SpellSchool.EVOCATION,
                "1动作", "150英尺", "V, S, M", "立即", true,
                "创造一个悬浮火球。在7分钟内对区域造成伤害。", List.of("法师"), null, null);
        addSpell(level7, "finger-of-death", "Finger of Death", "死亡一指", 7, SpellSchool.NECROMANCY,
                "1动作", "60英尺", "V, S", "立即", false,
                "对生物造成7d8+30黯蚀伤害。活着的目标可能死亡。", List.of("法师", "术士", "术士"), null, null);
        addSpell(level7, "reverse-gravity", "Reverse Gravity", "反转重力", 7, SpellSchool.TRANSMUTATION,
                "1动作", "100英尺", "V, S, M", "立即", true,
                "反转100尺圆柱区域的重力。", List.of("德鲁伊", "法师"), null, null);
        addSpell(level7, "etherealness", "Etherealness", "灵甲", 7, SpellSchool.TRANSMUTATION,
                "1动作", "自身", "V, S", "立即", true,
                "移动到或从灵质位面。", List.of("吟游诗人", "牧师", "法师", "德鲁伊", "术士"), null, null);
        addSpell(level7, "teleport", "Teleport", "传送术", 7, SpellSchool.CONJURATION,
                "1动作", "10英尺", "V", "立即", false,
                "将你和最多8个自愿生物传送到已知地点。", List.of("吟游诗人", "法师"), null, null);

        SPELL_BY_LEVEL.put(7, level7);

        // ==================== 8级法术 ====================
        List<Spell> level8 = new ArrayList<>();

        addSpell(level8, "earthquake", "Earthquake", "地震术", 8, SpellSchool.EVOCATION,
                "1动作", "500英尺", "V, S, M", "立即", true,
                "在区域内创造地震效果。", List.of("牧师", "德鲁伊", "术士"), null, null);
        addSpell(level8, "feeblemind", "Feeblemind", "弱智术", 8, SpellSchool.ENCHANTMENT,
                "1动作", "150英尺", "V, S, M", "立即", false,
                "目标智力降低为1。", List.of("法师", "德鲁伊", "吟游诗人"), null, null);
        addSpell(level8, "mind-blank", "Mind Blank", "心灵屏障", 8, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S", "立即", false,
                "目标免疫心灵阅读、恐惧、惑控。", List.of("吟游诗人", "法师"), null, null);
        addSpell(level8, "dominate-monster", "Dominate Monster", "支配怪物", 8, SpellSchool.ENCHANTMENT,
                "1动作", "60英尺", "V, S", "立即", true,
                "完全控制一个生物。它听从你的命令。", List.of("吟游诗人", "法师", "术士"), null, null);
        addSpell(level8, "incendiary-cloud", "Incendiary Cloud", "燃烧云团", 8, SpellSchool.CONJURATION,
                "1动作", "90英尺", "V, S", "立即", true,
                "创造燃烧的云团。生物在其中每轮受到10d8火焰伤害。", List.of("吟游诗人", "法师", "德鲁伊"), null, null);
        addSpell(level8, "sunburst", "Sunburst", "日光绽放", 8, SpellSchool.EVOCATION,
                "1动作", "150英尺", "V, S, M", "立即", false,
                "耀眼的光芒。生物受到12d6光耀伤害，失明1分钟。", List.of("德鲁伊", "法师"), null, null);
        addSpell(level8, "true-polymorph", "True Polymorph", "完全变形", 8, SpellSchool.TRANSMUTATION,
                "1动作", "30英尺", "V, S, M", "立即", true,
                "将一个生物或物体完全变成另一种形态。", List.of("吟游诗人", "法师", "德鲁伊"), null, null);
        addSpell(level8, "antimagic-field", "Antimagic Field", "反魔法力场", 8, SpellSchool.ABJURATION,
                "1动作", "自身(10尺球形)", "V, S, M", "立即", true,
                "阻止所有魔法进入。", List.of("牧师", "法师"), null, null);
        addSpell(level8, "antipathy-sympathy", "Antipathy/Sympathy", "嫌恶/吸引", 8, SpellSchool.ENCHANTMENT,
                "1小时", "60英尺", "V, S, M", "立即", false,
                "使一个地点吸引或排斥一种生物类型。", List.of("吟游诗人", "法师", "德鲁伊"), null, null);
        addSpell(level8, "glibness", "Glibness", "花言巧语", 8, SpellSchool.TRANSMUTATION,
                "1动作", "触及", "V", "1小时", false,
                "魅力检定永久获得+15加值。说任何语言。", List.of("吟游诗人", "术士"), null, null);
        addSpell(level8, "holy-aura", "Holy Aura", "神圣光环", 8, SpellSchool.ABJURATION,
                "1动作", "触及", "V, S, M", "立即", true,
                "区域内生物AC+2，豁免+5，对邪恶生物攻击有优势。", List.of("牧师"), null, null);
        addSpell(level8, "infernal-calling", "Infernal Calling", "炼狱召唤", 8, SpellSchool.CONJURATION,
                "1分钟", "90英尺", "V, S, M", "立即", true,
                "召唤一个邪魔为你服务。", List.of("术士", "法师", "术士"), null, null);

        SPELL_BY_LEVEL.put(8, level8);

        // ==================== 9级法术 ====================
        List<Spell> level9 = new ArrayList<>();

        addSpell(level9, "wish", "Wish", "许愿术", 9, SpellSchool.CONJURATION,
                "1动作", "自身", "V", "立即", false,
                "模仿任何8环或更低环法术的效果。或者实现任何合理愿望。", List.of("法师"), null, null);
        addSpell(level9, "true-resurrection", "True Resurrection", "完全复活", 9, SpellSchool.NECROMANCY,
                "1小时", "触及", "V, S, M", "立即", false,
                "复活任何死亡不超过200年的生物。", List.of("牧师"), null, null);
        addSpell(level9, "gate", "Gate", "异界之门", 9, SpellSchool.CONJURATION,
                "1动作", "60英尺", "V, S, M", "立即", true,
                "创造一个通往另一个位面的传送门。", List.of("牧师", "法师", "术士"), null, null);
        addSpell(level9, "time-stop", "Time Stop", "时间静止", 9, SpellSchool.TRANSMUTATION,
                "1动作", "自身", "V", "立即", false,
                "时间停止1d4+1轮。只有你可以行动。", List.of("法师"), null, null);
        addSpell(level9, "mass-heal", "Mass Heal", "群体疗愈", 9, SpellSchool.ABJURATION,
                "1动作", "60英尺", "V, S", "立即", false,
                "最多700HP在区域内生物间分配治疗。", List.of("牧师"), null, null);
        addSpell(level9, "meteor-swarm", "Meteor Swarm", "流星暴", 9, SpellSchool.EVOCATION,
                "1动作", "1英里", "V, S", "立即", false,
                "降下四颗火球。每颗造成40d6火焰和40d6钝击伤害。", List.of("法师"), null, null);
        addSpell(level9, "power-word-kill", "Power Word Kill", "死亡言语", 9, SpellSchool.ENCHANTMENT,
                "1动作", "60英尺", "V", "立即", false,
                "目标HP降至0。", List.of("吟游诗人", "法师"), null, null);
        addSpell(level9, "power-word-heal", "Power Word Heal", "治疗言语", 9, SpellSchool.ENCHANTMENT,
                "1动作", "触及", "V, S", "立即", false,
                "目标恢复所有HP。移除所有状态。", List.of("吟游诗人"), null, null);
        addSpell(level9, "shapechange", "Shapechange", "变形态", 9, SpellSchool.TRANSMUTATION,
                "1动作", "自身", "V, S, M", "立即", true,
                "变形为另一个生物。获得它的能力。", List.of("法师"), null, null);
        addSpell(level9, "foresight", "Foresight", "预知术", 9, SpellSchool.DIVINATION,
                "1动作", "触及", "V, S", "立即", false,
                "一个生物获得先攻优势，所有攻击对它有劣势。", List.of("吟游诗人", "德鲁伊", "法师"), null, null);
        addSpell(level9, "imprisonment", "Imprisonment", "禁锢术", 9, SpellSchool.NECROMANCY,
                "1分钟", "30英尺", "V, S, M", "立即", false,
                "将一个生物禁锢在各种方式之一。", List.of("法师"), null, null);
        addSpell(level9, "prismatic-spray", "Prismatic Spray", "虹光喷射", 9, SpellSchool.EVOCATION,
                "1动作", "自身(60尺锥形)", "V, S", "立即", false,
                "喷射七彩光线。每道光线造成不同效果。", List.of("吟游诗人", "法师", "术士"), null, null);
        addSpell(level9, "astral-projection", "Astral Projection", "星界投影", 9, SpellSchool.NECROMANCY,
                "1小时", "10英尺", "V, S, M", "立即", false,
                "将你和一个生物投影到星界。", List.of("牧师", "法师", "德鲁伊"), null, null);

        SPELL_BY_LEVEL.put(9, level9);

        // 构建职业法术映射
        for (Map.Entry<Integer, List<Spell>> entry : SPELL_BY_LEVEL.entrySet()) {
            for (Spell spell : entry.getValue()) {
                for (String className : spell.getClasses()) {
                    SPELLS_BY_CLASS.computeIfAbsent(className, k -> new HashSet<>()).add(spell.getId());
                }
            }
        }
    }

    private static void addSpell(List<Spell> list, String id, String englishName, String chineseName,
                                 int level, SpellSchool school, String castingTime, String range,
                                 String components, String duration, boolean concentration,
                                 String description, List<String> classes, String higherLevel, String material) {
        Spell spell = new Spell();
        spell.setId(id);
        spell.setEnglishName(englishName);
        spell.setChineseName(chineseName);
        spell.setLevel(level);
        spell.setSchool(school);
        spell.setCastingTime(castingTime);
        spell.setRange(range);
        spell.setComponents(components);
        spell.setDuration(duration);
        spell.setConcentration(concentration);
        spell.setDescription(description);
        spell.setClasses(classes);
        spell.setHigherLevel(higherLevel);
        spell.setMaterialComponent(material);
        list.add(spell);
    }

    /** 获取所有技能 */
    public static List<Map<String, Object>> getAllSkills() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Skill skill : Skill.values()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", skill.name());
            map.put("name", skill.name());
            map.put("chineseName", skill.getChineseName());
            map.put("ability", skill.getAssociatedAbility().name());
            map.put("abilityChinese", skill.getAssociatedAbility().getChineseName());
            map.put("description", skill.getDescription());
            result.add(map);
        }
        return result;
    }

    /** 获取所有种族 */
    public static List<Map<String, Object>> getAllRaces() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Race race : Race.values()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", race.name());
            map.put("name", race.name());
            map.put("chineseName", race.getChineseName());
            map.put("description", race.getDescription());
            map.put("speed", race.getSpeed());
            map.put("abilityIncrease", race.getAbilityScoreIncrease().entrySet().stream()
                    .collect(java.util.stream.Collectors.toMap(
                            e -> e.getKey().name(),
                            Map.Entry::getValue
                    )));
            map.put("features", race.getFeatures());
            map.put("recommendedClasses", race.getRecommendedClasses());
            result.add(map);
        }
        return result;
    }

    /** 获取所有职业 */
    public static List<Map<String, Object>> getAllClasses() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (DndClass dndClass : DndClass.values()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", dndClass.name());
            map.put("name", dndClass.name());
            map.put("chineseName", dndClass.getChineseName());
            map.put("primaryAbility", dndClass.getPrimaryAbility().name());
            map.put("hitDie", dndClass.getHitDie());
            map.put("savingThrows", dndClass.getSavingThrows().stream().map(Ability::name).toList());
            map.put("skillChoices", dndClass.getSkillChoices());
            map.put("availableSkills", dndClass.getAvailableSkills().stream().map(Skill::name).toList());
            result.add(map);
        }
        return result;
    }

    /** 获取所有法术 */
    public static List<Map<String, Object>> getAllSpells() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<Integer, List<Spell>> entry : SPELL_BY_LEVEL.entrySet()) {
            for (Spell spell : entry.getValue()) {
                result.add(convertSpell(spell));
            }
        }
        return result;
    }

    /** 获取特定职业的法术 */
    public static List<Map<String, Object>> getSpellsForClass(String className) {
        Set<String> spellIds = SPELLS_BY_CLASS.get(className);
        if (spellIds == null) return Collections.emptyList();

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<Integer, List<Spell>> entry : SPELL_BY_LEVEL.entrySet()) {
            for (Spell spell : entry.getValue()) {
                if (spellIds.contains(spell.getId())) {
                    result.add(convertSpell(spell));
                }
            }
        }
        return result;
    }

    /** 获取法术学派 */
    public static List<Map<String, Object>> getSpellSchools() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (SpellSchool school : SpellSchool.values()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", school.name());
            map.put("englishName", school.getEnglishName());
            map.put("chineseName", school.getChineseName());
            map.put("description", school.getDescription());
            result.add(map);
        }
        return result;
    }

    /** 获取属性列表 */
    public static List<Map<String, Object>> getAbilities() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Ability ability : Ability.values()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", ability.name());
            map.put("name", ability.name());
            map.put("chineseName", ability.getChineseName());
            map.put("abbreviation", ability.getAbbreviation());
            result.add(map);
        }
        return result;
    }

    private static Map<String, Object> convertSpell(Spell spell) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", spell.getId());
        map.put("name", spell.getEnglishName());
        map.put("chineseName", spell.getChineseName());
        map.put("level", spell.getLevel());
        map.put("levelText", spell.getLevelText());
        map.put("school", spell.getSchool().name());
        map.put("schoolChinese", spell.getSchool().getChineseName());
        map.put("castingTime", spell.getCastingTime());
        map.put("range", spell.getRange());
        map.put("components", spell.getComponents());
        map.put("duration", spell.getDuration());
        map.put("description", spell.getDescription());
        map.put("concentration", spell.isConcentration());
        map.put("classes", spell.getClasses());
        map.put("higherLevel", spell.getHigherLevel());
        map.put("materialComponent", spell.getMaterialComponent());
        return map;
    }
}

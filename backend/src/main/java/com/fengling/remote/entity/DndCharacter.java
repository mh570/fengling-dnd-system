package com.fengling.remote.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DND 角色（DM / NPC / 玩家角色）
 * 包含完整角色卡属性、背包系统
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dnd_characters")
public class DndCharacter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 角色唯一标识 */
    @Column(nullable = false, unique = true)
    private String characterId;

    /** 角色类型: DM, NPC, PLAYER */
    @Column(nullable = false, length = 20)
    private String type;

    /** 前端使用的角色类型字段（JSON 反序列化时映射到 type） */
    @Transient
    @JsonProperty("characterType")
    private String characterType;

    /** 角色名称 */
    @Column(nullable = false, length = 100)
    private String name;

    /** 角色头像路径（相对 resources/avatars/） */
    private String avatar;

    /** 角色设定/系统提示词 */
    @Column(columnDefinition = "TEXT")
    private String systemPrompt;

    /** 角色种族 */
    private String race;

    /** 角色职业 */
    private String characterClass;

    /** 角色等级 */
    private Integer level;

    /** 角色阵营 */
    @Column(length = 50)
    private String alignment;

    /** 角色经验值 */
    private Integer experience;

    /** 角色描述/外貌描述 */
    @Column(columnDefinition = "TEXT")
    private String description;

    // ==================== 属性值 ====================

    /** 力量 STR */
    private Integer strength;
    /** 敏捷 DEX */
    private Integer dexterity;
    /** 体质 CON */
    private Integer constitution;
    /** 智力 INT */
    private Integer intelligence;
    /** 感知 WIS */
    private Integer wisdom;
    /** 魅力 CHA */
    private Integer charisma;

    /** 当前生命值 HP */
    private Integer currentHp;
    /** 最大生命值 */
    private Integer maxHp;
    /** 护甲值 AC */
    private Integer armorClass;
    /** 速度（如 30ft） - 保留String类型支持多种格式 */
    private String speed;
    /** 先攻加值 */
    private Integer initiativeBonus;
    /** 被动感知 */
    private Integer passivePerception;

    /** 金币（铜币） */
    private Long gold;

    /** 背包物品（JSON 格式存储） */
    @Column(columnDefinition = "TEXT")
    private String backpack;

    /** 技能列表（JSON 格式存储） */
    @Column(columnDefinition = "TEXT")
    private String skills;

    /** 熟练技能ID列表（逗号分隔，如 ATHLETICS,STEALTH） */
    @Column(columnDefinition = "TEXT")
    private String proficientSkills;

    /** 已知法术ID列表（JSON 数组格式） */
    @Column(columnDefinition = "TEXT")
    private String knownSpells;

    /** 装备列表（JSON 格式存储） */
    @Column(columnDefinition = "TEXT")
    private String equipment;

    /** 背景故事 */
    @Column(columnDefinition = "TEXT")
    private String backstory;

    /** 创建者用户名 */
    @Column(nullable = false, length = 50)
    private String createdBy;

    /** 用户名（兼容字段，与 createdBy 相同） */
    private String username;

    /** 所属冒险会话ID */
    @Column(length = 50)
    private String sessionId;

    /** 熟练加值 */
    private Integer proficiencyBonus;

    /** 生命骏 */
    private String hitDice;

    /** 剩余生命骏 */
    private String hitDiceRemaining;

    /** 熟练项JSON */
    @Column(columnDefinition = "TEXT")
    private String proficiencyJson;

    /** 豁免熟练JSON */
    @Column(columnDefinition = "TEXT")
    private String savingThrowsJson;

    /** 施法关键属性 */
    private String spellcastingAbility;

    /** 法术豁免DC */
    private Integer spellSaveDc;

    /** 法术攻击加值 */
    private Integer spellAttackBonus;

    /** 语言 */
    private String languages;

    /** 死亡豁免成功 */
    private Integer deathSaveSuccess;

    /** 死亡豁免失败 */
    private Integer deathSaveFail;

    /** 力竭等级 */
    private Integer exhaustionLevel;

    /** 灵感 */
    private Boolean inspiration;

    /** 临时HP */
    private Integer tempHp;

    /** 负重上限 */
    private Integer carryCapacity;

    /** 当前携带重量 */
    @Column(precision = 8, scale = 2)
    private java.math.BigDecimal currentWeight;

    // ==================== 情感/角色属性 ====================

    /** 情感分类: COMPANION/ROMANCE/FRIEND/FANTASY */
    @Column(length = 50)
    private String emotionalCategory;

    /** 角色标记: IS_LOVER,IS_SUMMONED,IS_DM_CONTROL */
    @Column(length = 500)
    private String roleFlags;

    /** 是否被召唤的角色 */
    private Boolean isSummoned;

    /** 是否为恋人 */
    private Boolean isLover;

    /** 恋人状态: NORMAL/FORCED/ANXIOUS/FEARFUL */
    @Column(length = 50)
    private String loverStatus;

    /** 偏好的AI模型 */
    @Column(length = 100)
    private String preferredModel;

    /** 打招呼消息 */
    @Column(columnDefinition = "TEXT")
    private String greetingMessage;

    /** 前置词-Prompt */
    @Column(columnDefinition = "TEXT")
    private String frontPrompt;

    /** 后置词-Prompt */
    @Column(columnDefinition = "TEXT")
    private String backPrompt;

    /** 示例对话-JSON */
    @Column(columnDefinition = "TEXT")
    private String exampleDialogue;

    // ==================== 外貌相关字段 ====================

    /** 整体外貌描述 */
    @Column(columnDefinition = "TEXT")
    private String overallAppearance;

    /** SD绘图提示词 */
    @Column(columnDefinition = "TEXT")
    private String appearancePrompt;

    /** 身高(cm) - String类型保持单位 */
    private String height;

    /** 体重(kg) - String类型保持单位 */
    private String weight;

    /** 体型 */
    @Column(length = 50)
    private String bodySize;

    /** 胸部大小 */
    @Column(length = 50)
    private String chestSize;

    /** 罩杯 */
    @Column(length = 10)
    private String chestCup;

    /** 腰围 - String类型保持单位 */
    private String waistSize;

    /** 臀部大小 */
    @Column(length = 50)
    private String hipSize;

    /** 肤色 */
    @Column(length = 50)
    private String skinTone;

    /** 脸型 */
    @Column(length = 50)
    private String faceShape;

    /** 瞳色 */
    @Column(length = 50)
    private String eyeColor;

    /** 眼睛细节 */
    @Column(length = 100)
    private String eyeDetail;

    /** 发色 */
    @Column(length = 50)
    private String hairColor;

    /** 发型 */
    @Column(length = 100)
    private String hairStyle;

    /** 头发细节 */
    @Column(length = 100)
    private String hairDetail;

    /** 身体特征 */
    @Column(columnDefinition = "TEXT")
    private String bodyFeature;

    /** 特殊特征(猫耳/翅膀等) */
    @Column(length = 500)
    private String specialFeatures;

    /** 主要服装 */
    @Column(length = 200)
    private String mainOutfit;

    /** 服装风格 */
    @Column(length = 50)
    private String outfitStyle;

    /** 服装色调 */
    @Column(length = 100)
    private String outfitColor;

    /** 腿部穿着 */
    @Column(length = 200)
    private String legwear;

    /** 配饰 */
    @Column(length = 500)
    private String accessories;

    // ==================== 性格相关字段 ====================

    /** 性格概述 */
    @Column(columnDefinition = "TEXT")
    private String personality;

    /** 表层性格 */
    @Column(columnDefinition = "TEXT")
    private String surfacePersonality;

    /** 内在性格 */
    @Column(columnDefinition = "TEXT")
    private String innerPersonality;

    /** 矛盾点 */
    @Column(columnDefinition = "TEXT")
    private String contradiction;

    /** 动机目标 */
    @Column(columnDefinition = "TEXT")
    private String motivation;

    /** 成长轨迹 */
    @Column(columnDefinition = "TEXT")
    private String growthArc;

    /** 口头禅 */
    @Column(length = 200)
    private String catchphrase;

    /** 说话习惯 */
    @Column(length = 200)
    private String speakingHabit;

    /** 语气 */
    @Column(length = 50)
    private String toneOfVoice;

    /** 语言风格 */
    @Column(length = 100)
    private String languageStyle;

    /** 喜欢的事物 */
    @Column(columnDefinition = "TEXT")
    private String likes;

    /** 讨厌的事物 */
    @Column(columnDefinition = "TEXT")
    private String dislikes;

    /** 兴趣爱好 */
    @Column(columnDefinition = "TEXT")
    private String hobbies;

    /** 最喜欢的食物 */
    @Column(length = 200)
    private String favoriteFood;

    /** 禁忌话题 */
    @Column(columnDefinition = "TEXT")
    private String taboos;

    /** 说话风格（与前端兼容） */
    @Column(length = 200)
    private String speakingStyle;

    // ==================== DND 扩展字段 ====================

    /** 亚种 */
    private String subrace;

    /** 子职业 */
    private String subclass;

    /** DND背景 */
    private String background;

    /** 年龄 */
    private String age;

    /** 性别 */
    private String gender;

    /** 社会身份/职业描述 */
    private String occupation;

    /** 异种语言 */
    private String exoticLanguages;

    /** 特殊能力描述（TEXT） */
    @Column(columnDefinition = "TEXT")
    private String abilities;

    /** 工具熟练（TEXT） */
    @Column(columnDefinition = "TEXT")
    private String toolProficiencies;

    /** 武器熟练（TEXT） */
    @Column(columnDefinition = "TEXT")
    private String weaponProficiencies;

    /** 护甲熟练（TEXT） */
    @Column(columnDefinition = "TEXT")
    private String armorProficiencies;

    /** 豁免熟练（TEXT，兼容 AiCharacter） */
    @Column(columnDefinition = "TEXT")
    private String savingThrows;

    /** 经验值（Long） */
    private Long experienceLong;

    // ========== 法术位 (1-9环) ==========

    private Integer spellSlot1;
    private Integer spellSlot2;
    private Integer spellSlot3;
    private Integer spellSlot4;
    private Integer spellSlot5;
    private Integer spellSlot6;
    private Integer spellSlot7;
    private Integer spellSlot8;
    private Integer spellSlot9;

    // ========== 装备系统（外观槽位）- 使用TEXT避免行大小超限 ==========

    @Column(columnDefinition = "TEXT")
    private String equipHead;
    @Column(columnDefinition = "TEXT")
    private String equipFace;
    @Column(columnDefinition = "TEXT")
    private String equipNeck;
    @Column(columnDefinition = "TEXT")
    private String equipShoulders;
    @Column(columnDefinition = "TEXT")
    private String equipOuterTorso;
    @Column(columnDefinition = "TEXT")
    private String equipInnerTorso;
    @Column(columnDefinition = "TEXT")
    private String equipTorsoArmor;
    @Column(columnDefinition = "TEXT")
    private String equipWaist;
    @Column(columnDefinition = "TEXT")
    private String equipLegs;
    @Column(columnDefinition = "TEXT")
    private String equipUndergarments;
    @Column(columnDefinition = "TEXT")
    private String equipSocks;
    @Column(columnDefinition = "TEXT")
    private String equipFeet;
    @Column(columnDefinition = "TEXT")
    private String equipRingLeft;
    @Column(columnDefinition = "TEXT")
    private String equipRingRight;
    @Column(columnDefinition = "TEXT")
    private String equipHandLeft;
    @Column(columnDefinition = "TEXT")
    private String equipHandRight;

    // ========== DND 功能装备专用字段 - 使用TEXT避免行大小超限 ==========

    @Column(columnDefinition = "TEXT")
    private String weaponMain;
    @Column(columnDefinition = "TEXT")
    private String weaponOff;
    @Column(columnDefinition = "TEXT")
    private String weaponTwoHanded;
    @Column(columnDefinition = "TEXT")
    private String headArmor;
    @Column(columnDefinition = "TEXT")
    private String equipGloves;
    @Column(columnDefinition = "TEXT")
    private String equipBoots;
    @Column(columnDefinition = "TEXT")
    private String equipCloak;
    @Column(columnDefinition = "TEXT")
    private String equipAmulet;
    @Column(columnDefinition = "TEXT")
    private String equipFuncRing1;
    @Column(columnDefinition = "TEXT")
    private String equipFuncRing2;
    @Column(columnDefinition = "TEXT")
    private String equipLegAccessory;
    @Column(columnDefinition = "TEXT")
    private String equipWrist;

    /** 盾牌类型 */
    private String shieldType;

    /** 盾牌加值 */
    private Integer shieldBonus;

    /** 奇物同调数量 */
    private Integer attunedItems;

    /** 最大同调数 */
    private Integer maxAttuned;

    // ========== 装备效果 ==========

    private Integer equipAcBonus;
    private Integer equipSavingThrowBonus;

    /** 抗性/免疫（TEXT） */
    @Column(columnDefinition = "TEXT")
    private String equipResistances;

    private Integer equipOtherBonus;

    /** 特殊能力（TEXT） */
    @Column(columnDefinition = "TEXT")
    private String equipSpecialAbilities;

    // ========== 特性系统 ==========

    /** 职业特性（TEXT） */
    @Column(columnDefinition = "TEXT")
    private String classFeatures;

    /** 种族特性（TEXT） */
    @Column(columnDefinition = "TEXT")
    private String raceFeatures;

    // ========== 背景人格特质 (D&D 5e) ==========

    /** 理想 */
    @Column(columnDefinition = "TEXT")
    private String ideal;

    /** 牵绊 */
    @Column(columnDefinition = "TEXT")
    private String bond;

    /** 缺点 */
    @Column(columnDefinition = "TEXT")
    private String flaw;

    /** 性格特质 (D&D 5e personalityTrait) */
    @Column(columnDefinition = "TEXT")
    private String personalityTrait;

    // ========== 专长系统 ==========

    /** 专长列表（TEXT，逗号分隔） */
    @Column(columnDefinition = "TEXT")
    private String feats;

    // ========== 背包扩展 ==========

    /** 银币 */
    private Long silver;

    /** 铜币 */
    private Long copper;

    /** 宝石 */
    private Long gems;

    /** 背包物品（JSON数组格式） */
    @Column(columnDefinition = "TEXT")
    private String inventoryItems;

    // ========== DM 专属字段 ==========

    /** 世界观设定 */
    @Column(columnDefinition = "TEXT")
    private String worldSetting;

    /** 叙事风格 */
    @Column(columnDefinition = "TEXT")
    private String narrativeStyle;

    /** 骰子规则 */
    @Column(columnDefinition = "TEXT")
    private String diceRules;

    /** 战斗流程 */
    @Column(columnDefinition = "TEXT")
    private String combatFlow;

    /** DM状态效果 */
    @Column(columnDefinition = "TEXT")
    private String dmConditions;

    /** DM准则 */
    @Column(columnDefinition = "TEXT")
    private String dmPrinciples;

    // ========== 元数据 ==========

    /** 来源：PRESET / USER */
    private String source;

    /** 初始关系：FRIENDLY / NEUTRAL / HOSTILE */
    private String initialRelation;

    /** 是否启用 */
    private Boolean isActive;

    // ==================== 背景相关字段 ====================

    /** 出生地 */
    @Column(length = 200)
    private String birthplace;

    /** 现所在地 */
    @Column(length = 200)
    private String currentLocation;

    /** 所属势力 */
    @Column(length = 200)
    private String faction;

    /** 宗教信仰 */
    @Column(length = 200)
    private String religion;

    /** 性格标签-JSON */
    @Column(columnDefinition = "TEXT")
    private String personalityTags;

    // ==================== 核心属性（与DND六维整合） ====================

    /** 天真度 0-7 */
    private Integer purity;

    /** 意志 0-6 */
    private Integer willpower;

    /** 认知广度 0-7 */
    private Integer awareness;

    /** 解放度 0-6 */
    private Integer lewdness;

    /** 展示欲 0-6 */
    private Integer exhibitionism;

    /** 探索欲 0-6 */
    private Integer xenophilia;

    // ==================== 感知度属性 ====================

    /** 口部感知度 0.5-4.0 */
    private Double mouthSensitivity;

    /** 胸部感知度 */
    private Double chestSensitivity;

    /** 后部感知度 */
    private Double analSensitivity;

    /** 核心感知度 */
    private Double genitalSensitivity;

    // ==================== 体液属性 ====================

    /** 体液储量A(ml) */
    private Integer semenCapacity;

    /** 体液储量B(ml) */
    private Integer milkCapacity;

    /** 分泌状态 */
    private Boolean isLactating;

    /** 前部湿润度 0-120 */
    private Integer vaginalWetness;

    /** 后部湿润度 0-120 */
    private Integer analWetness;

    // ========== 身体状态 ==========
    /** 痛感阈值 0-100 */
    private Integer pain;
    /** 疲劳值 0-100 */
    private Integer fatigue;
    /** 压力值 0-100 */
    private Integer stress;
    /** 清醒度 0-100 */
    private Integer sobriety;
    /** 饥饿度 0-100 */
    private Integer hunger;
    /** 口渴度 0-100 */
    private Integer thirst;

    // ========== 亲密技能 ==========
    /** 腔穴技能 0=无, F=初学者, D, C, B, A, S=大师 */
    private String vaginalSkill;
    /** 后庭技能 0=无, F=初学者, D, C, B, A, S=大师 */
    private String analSkill;
    /** 胸部技能 0=无, F=初学者, D, C, B, A, S=大师 */
    private String chestSkill;
    /** 口技 0=无, F=初学者, D, C, B, A, S=大师 */
    private String oralSkill;
    /** 阳具技能 0=无, F=初学者, D, C, B, A, S=大师 */
    private String penisSkill;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // ========== JSON别名方法（适配前端字段名） ==========

    /** 角色类型 - 返回PROTAGONIST */
    @Transient
    @JsonProperty("roleType")
    public String getRoleType() {
        return "PROTAGONIST";
    }

    /** 理想 - 前端字段名ideals */
    @Transient
    @JsonProperty("ideals")
    public String getIdeals() {
        return this.ideal;
    }

    /** 牵绊 - 前端字段名bonds */
    @Transient
    @JsonProperty("bonds")
    public String getBonds() {
        return this.bond;
    }

    /** 缺点 - 前端字段名flaws */
    @Transient
    @JsonProperty("flaws")
    public String getFlaws() {
        return this.flaw;
    }
}

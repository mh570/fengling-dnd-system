package com.fengling.remote.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 统一角色实体 - DND角色 + 情感角色合并
 *
 * 设计说明：
 * 1. 角色类型通过 type 字段区分：DM/NPC/PLAYER/PARTNER
 * 2. 情感相关属性独立存储，支持角色扮演和DND两种场景
 * 3. 所有字段统一存储，前端和AI共享同一数据源
 *
 * @author 凌
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dnd_characters")
public class UnifiedCharacter {

    // ==================== 核心标识 ====================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 角色唯一标识（UUID） */
    @Column(nullable = false, unique = true, length = 100)
    private String characterId;

    // ==================== 角色类型标记 ====================

    /**
     * 角色类型
     * DM - 地下城主
     * PLAYER - 玩家角色（主角）
     * NPC - 非玩家角色（可被AI控制）
     * PARTNER - AI伙伴（可建立情感关系）
     */
    @Column(nullable = false, length = 20)
    private String type;

    /**
     * 角色标记（逗号分隔）
     * IS_LOVER - 恋人标记
     * IS_SUMMONED - 被召唤的角色
     * IS_DM_CONTROL - DM控制的角色
     */
    @Column(length = 500)
    private String roleFlags;

    /**
     * 情感分类
     * COMPANION - 陪伴
     * ROMANCE - 恋爱
     * FRIEND - 朋友
     * FANTASY - 幻想
     */
    @Column(length = 50)
    private String emotionalCategory;

    // ==================== 基础信息 ====================

    /** 角色名称 */
    @Column(nullable = false, length = 100)
    private String name;

    /** 头像路径 */
    private String avatar;

    /** 种族 */
    private String race;

    /** 职业 */
    private String characterClass;

    /** 等级 */
    private Integer level;

    /** 阵营 */
    @Column(length = 50)
    private String alignment;

    /** 经验值 */
    private Integer experience;

    /** 年龄 */
    private String age;

    /** 性别 */
    private String gender;

    /** 职业/身份 */
    private String occupation;

    // ==================== 外貌描写 ====================

    /** 整体外貌描述（用于AI理解） */
    @Column(columnDefinition = "TEXT")
    private String overallAppearance;

    /** SD绘图提示词 */
    @Column(columnDefinition = "TEXT")
    private String appearancePrompt;

    /** 身高(cm) */
    private Integer height;

    /** 体重(kg) */
    private Integer weight;

    /** 体型 */
    private String bodySize;

    /** 胸部大小 */
    private String chestSize;

    /** 腰围 */
    private Integer waistSize;

    /** 臀部大小 */
    private String hipSize;

    /** 肤色 */
    private String skinTone;

    /** 脸型 */
    private String faceShape;

    /** 瞳色 */
    private String eyeColor;

    /** 眼睛细节 */
    private String eyeDetail;

    /** 发色 */
    private String hairColor;

    /** 发型 */
    private String hairStyle;

    /** 头发细节 */
    private String hairDetail;

    /** 特殊特征（猫耳/翅膀等） */
    private String specialFeatures;

    /** 主要服装 */
    private String mainOutfit;

    /** 服装风格 */
    private String outfitStyle;

    /** 服装色调 */
    private String outfitColor;

    /** 腿部穿着 */
    private String legwear;

    /** 配饰 */
    private String accessories;

    // ==================== 性格设定 ====================

    /** 性格标签（JSON数组格式） */
    @Column(columnDefinition = "TEXT")
    private String personalityTags;

    /** 表层性格 */
    @Column(columnDefinition = "TEXT")
    private String surfacePersonality;

    /** 内在性格 */
    @Column(columnDefinition = "TEXT")
    private String innerPersonality;

    /** 矛盾点 */
    private String contradiction;

    /** 动机目标 */
    private String motivation;

    /** 成长轨迹 */
    private String growthArc;

    /** 说话风格 */
    private String speakingStyle;

    /** 口头禅 */
    private String catchphrase;

    /** 说话习惯 */
    private String speakingHabit;

    /** 语气 */
    private String toneOfVoice;

    /** 语言风格 */
    private String languageStyle;

    /** 喜欢的事物 */
    private String likes;

    /** 讨厌的事物 */
    private String dislikes;

    /** 兴趣爱好 */
    private String hobbies;

    /** 最喜欢的食物 */
    private String favoriteFood;

    /** 禁忌话题 */
    private String taboos;

    // ==================== 背景故事 ====================

    /** 背景故事 */
    @Column(columnDefinition = "TEXT")
    private String backstory;

    /** 出生地 */
    private String birthplace;

    /** 现所在地 */
    private String currentLocation;

    /** 所属势力 */
    private String faction;

    /** 宗教信仰 */
    private String religion;

    /** 掌握语言 */
    private String languages;

    // ==================== DND六维属性 ====================

    /** 力量STR */
    private Integer strength;
    /** 敏捷DEX */
    private Integer dexterity;
    /** 体质CON */
    private Integer constitution;
    /** 智力INT */
    private Integer intelligence;
    /** 感知WIS */
    private Integer wisdom;
    /** 魅力CHA */
    private Integer charisma;

    // ==================== DND战斗属性 ====================

    /** 当前生命值 */
    private Integer currentHp;
    /** 最大生命值 */
    private Integer maxHp;
    /** 护甲值AC */
    private Integer armorClass;
    /** 速度 */
    private String speed;
    /** 先攻加值 */
    private Integer initiativeBonus;
    /** 被动感知 */
    private Integer passivePerception;
    /** 熟练加值 */
    private Integer proficiencyBonus;
    /** 临时HP */
    private Integer tempHp;
    /** 金币 */
    private Long gold;

    // ==================== DND法术属性 ====================

    /** 生命骰 */
    private String hitDice;
    /** 剩余生命骰 */
    private String hitDiceRemaining;
    /** 施法关键属性 */
    private String spellcastingAbility;
    /** 法术豁免DC */
    private Integer spellSaveDc;
    /** 法术攻击加值 */
    private Integer spellAttackBonus;
    /** 法术列表（JSON） */
    private String knownSpells;

    // ==================== DND技能与熟练 ====================

    /** 技能列表 */
    private String skills;
    /** 熟练技能 */
    private String proficientSkills;
    /** 熟练项JSON */
    private String proficiencyJson;
    /** 豁免熟练JSON */
    private String savingThrowsJson;

    // ==================== DND其他属性 ====================

    /** 死亡豁免成功 */
    private Integer deathSaveSuccess;
    /** 死亡豁免失败 */
    private Integer deathSaveFail;
    /** 力竭等级 */
    private Integer exhaustionLevel;
    /** 灵感 */
    private Boolean inspiration;
    /** 负重上限 */
    private Integer carryCapacity;
    /** 当前携带重量 */
    private BigDecimal currentWeight;

    /** 背包物品（JSON） */
    @Column(columnDefinition = "TEXT")
    private String backpack;

    /** 装备列表（JSON） */
    @Column(columnDefinition = "TEXT")
    private String equipment;

    // ==================== 核心属性（与DND六维整合） ====================

    /**
     * 天真度 0-7
     * 7 = 天真无邪
     * 0 = 经历丰富
     */
    private Integer purity;

    /**
     * 容貌 0-6
     * 1 = 可爱动人
     * 6 = 惊为天人
     */
    private Integer beauty;

    /**
     * 体能 0-6
     * 0 = 虚弱不堪
     * 6 = 健美强大
     */
    private Integer physique;

    /**
     * 意志 0-6
     * 0 = 毫无主见
     * 6 = 坚如钢铁
     */
    private Integer willpower;

    /**
     * 认知广度 0-7
     * 0 = 单纯懵懂
     * 7 = 超然于世
     */
    private Integer awareness;

    /**
     * 解放度 0-6
     * 0 = 克制内敛
     * 6 = 彻底解放
     */
    private Integer lewdness;

    /**
     * 展示欲 0-6
     * 0 = 腼腆羞涩
     * 6 = 坦然展示
     */
    private Integer exhibitionism;

    /**
     * 探索欲 0-6
     * 0 = 循规蹈矩
     * 6 = 勇于探索
     */
    private Integer xenophilia;

    // ==================== 感知度属性 ====================

    /** 口部感知度 0.5-4.0 */
    private BigDecimal mouthSensitivity;
    /** 胸部感知度 */
    private BigDecimal chestSensitivity;
    /** 后部感知度 */
    private BigDecimal analSensitivity;
    /** 核心感知度 */
    private BigDecimal genitalSensitivity;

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

    // ==================== AI配置 ====================

    /** 打招呼消息 */
    @Column(columnDefinition = "TEXT")
    private String greetingMessage;

    /** 前置词 */
    @Column(columnDefinition = "TEXT")
    private String frontPrompt;

    /** 系统提示词 */
    @Column(columnDefinition = "TEXT")
    private String systemPrompt;

    /** 后置词 */
    @Column(columnDefinition = "TEXT")
    private String backPrompt;

    /** 示例对话（JSON数组） */
    @Column(columnDefinition = "TEXT")
    private String exampleDialogue;

    /** 偏好的AI模型 */
    private String preferredModel;

    // ==================== 关系系统 ====================

    /** 是否为恋人 */
    private Boolean isLover;

    /** 恋人状态：NORMAL/FORCED/ANXIOUS/FEARFUL */
    private String loverStatus;

    // ==================== 元数据 ====================

    /** 是否被召唤（AI伙伴用） */
    private Boolean isSummoned;

    /** 是否激活 */
    private Boolean isActive;

    /** 创建者 */
    @Column(nullable = false, length = 50)
    private String createdBy;

    /** 所属冒险会话 */
    private String sessionId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // ==================== 生命周期回调 ====================

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (updatedAt == null) updatedAt = LocalDateTime.now();
        if (isActive == null) isActive = true;
        if (isSummoned == null) isSummoned = false;
        if (isLover == null) isLover = false;
        if (loverStatus == null) loverStatus = "NORMAL";
        if (emotionalCategory == null) emotionalCategory = "COMPANION";
        // 默认核心属性
        if (purity == null) purity = 5;
        if (beauty == null) beauty = 3;
        if (physique == null) physique = 3;
        if (willpower == null) willpower = 3;
        if (awareness == null) awareness = 4;
        if (lewdness == null) lewdness = 0;
        if (exhibitionism == null) exhibitionism = 0;
        if (xenophilia == null) xenophilia = 0;
        // 默认感知度
        if (mouthSensitivity == null) mouthSensitivity = BigDecimal.valueOf(1.0);
        if (chestSensitivity == null) chestSensitivity = BigDecimal.valueOf(1.0);
        if (analSensitivity == null) analSensitivity = BigDecimal.valueOf(1.0);
        if (genitalSensitivity == null) genitalSensitivity = BigDecimal.valueOf(1.0);
        // 默认体液
        if (semenCapacity == null) semenCapacity = 90;
        if (milkCapacity == null) milkCapacity = 30;
        if (isLactating == null) isLactating = false;
        if (vaginalWetness == null) vaginalWetness = 30;
        if (analWetness == null) analWetness = 0;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // ==================== 辅助方法 ====================

    /**
     * 检查角色是否具有指定标记
     */
    public boolean hasRoleFlag(String flag) {
        if (roleFlags == null || roleFlags.isBlank()) return false;
        for (String f : roleFlags.split(",")) {
            if (f.trim().equalsIgnoreCase(flag)) return true;
        }
        return false;
    }

    /**
     * 添加角色标记
     */
    public void addRoleFlag(String flag) {
        if (!hasRoleFlag(flag)) {
            if (roleFlags == null || roleFlags.isBlank()) {
                roleFlags = flag;
            } else {
                roleFlags += "," + flag;
            }
        }
    }

    /**
     * 移除角色标记
     */
    public void removeRoleFlag(String flag) {
        if (roleFlags != null && !roleFlags.isBlank()) {
            StringBuilder sb = new StringBuilder();
            for (String f : roleFlags.split(",")) {
                if (!f.trim().equalsIgnoreCase(flag)) {
                    if (sb.length() > 0) sb.append(",");
                    sb.append(f.trim());
                }
            }
            roleFlags = sb.toString();
        }
    }

    /**
     * 是否为DM
     */
    @JsonIgnore
    public boolean isDM() {
        return "DM".equalsIgnoreCase(type);
    }

    /**
     * 是否为玩家角色
     */
    @JsonIgnore
    public boolean isPlayer() {
        return "PLAYER".equalsIgnoreCase(type);
    }

    /**
     * 是否为AI伙伴
     */
    @JsonIgnore
    public boolean isPartner() {
        return "PARTNER".equalsIgnoreCase(type);
    }

    /**
     * 是否为NPC
     */
    @JsonIgnore
    public boolean isNPC() {
        return "NPC".equalsIgnoreCase(type);
    }

    /**
     * 是否为恋人
     */
    @JsonIgnore
    public boolean isLoverCharacter() {
        return Boolean.TRUE.equals(isLover) || "LOVER".equalsIgnoreCase(loverStatus);
    }

    /**
     * 获取HP描述
     */
    @JsonProperty("hpDisplay")
    public String getHpDisplay() {
        return currentHp + "/" + maxHp;
    }

    /**
     * 获取外貌描述摘要
     */
    @JsonProperty("appearanceSummary")
    public String getAppearanceSummary() {
        if (overallAppearance != null && !overallAppearance.isBlank()) {
            return overallAppearance.length() > 100
                ? overallAppearance.substring(0, 100) + "..."
                : overallAppearance;
        }
        StringBuilder sb = new StringBuilder();
        if (hairColor != null) sb.append(hairColor).append("发");
        if (eyeColor != null) sb.append(sb.length() > 0 ? "，" : "").append(eyeColor).append("眼");
        if (race != null) sb.append(sb.length() > 0 ? "，" : "").append(race);
        if (characterClass != null) sb.append(sb.length() > 0 ? "，" : "").append(characterClass);
        return sb.length() > 0 ? sb.toString() : "暂无描述";
    }
}

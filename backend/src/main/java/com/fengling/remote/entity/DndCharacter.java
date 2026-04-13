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
    /** 速度 */
    private Integer speed;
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

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}

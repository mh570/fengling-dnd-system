package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "ai_characters")
public class AiCharacter {

    @Id
    @Column(name = "character_id")
    private String characterId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "avatar")
    private String avatar;

    @Column(name = "source")
    private String source; // PRESET / USER

    @Column(name = "category")
    private String category;

    @Column(name = "character_type")
    private String characterType; // PARTNER / ENEMY / NEUTRAL

    // DND 基础属性
    @Column(name = "race")
    private String race;

    @Column(name = "character_class")
    private String characterClass;

    @Column(name = "level")
    private Integer level;

    @Column(name = "alignment")
    private String alignment;

    // 六维属性
    @Column(name = "strength")
    private Integer strength;

    @Column(name = "dexterity")
    private Integer dexterity;

    @Column(name = "constitution")
    private Integer constitution;

    @Column(name = "intelligence")
    private Integer intelligence;

    @Column(name = "wisdom")
    private Integer wisdom;

    @Column(name = "charisma")
    private Integer charisma;

    // 战斗属性
    @Column(name = "max_hp")
    private Integer maxHp;

    @Column(name = "armor_class")
    private Integer armorClass;

    @Column(name = "speed")
    private String speed;

    // 角色描述
    @Column(name = "description", columnDefinition = "TEXT")
    private String description; // 外貌描述

    @Column(name = "personality", columnDefinition = "TEXT")
    private String personality;

    @Column(name = "backstory", columnDefinition = "TEXT")
    private String backstory;

    @Column(name = "abilities", columnDefinition = "TEXT")
    private String abilities; // 特殊能力（JSON数组）

    @Column(name = "skills", columnDefinition = "TEXT")
    private String skills; // 技能熟练列表（JSON数组）

    @Column(name = "system_prompt", columnDefinition = "TEXT")
    private String systemPrompt;

    @Column(name = "equipment", columnDefinition = "TEXT")
    private String equipment;

    /** 背包物品 */
    @Column(name = "backpack", columnDefinition = "TEXT")
    private String backpack;

    /** 金币数量 */
    @Column(name = "gold")
    private Long gold;

    /** 当前HP */
    @Column(name = "current_hp")
    private Integer currentHp;

    /** 经验值 */
    @Column(name = "experience")
    private Long experience;

    /** 已知法术（JSON 数组格式） */
    @Column(name = "known_spells", columnDefinition = "TEXT")
    private String knownSpells;

    /** 背景 */
    @Column(name = "background")
    private String background;

    /** 语言（JSON 数组格式） */
    @Column(name = "languages", columnDefinition = "TEXT")
    private String languages;

    /** 工具熟练（JSON 数组格式） */
    @Column(name = "tool_proficiencies", columnDefinition = "TEXT")
    private String toolProficiencies;

    /** 武器熟练（JSON 数组格式） */
    @Column(name = "weapon_proficiencies", columnDefinition = "TEXT")
    private String weaponProficiencies;

    /** 护甲熟练（JSON 数组格式） */
    @Column(name = "armor_proficiencies", columnDefinition = "TEXT")
    private String armorProficiencies;

    /** 豁免熟练（JSON 数组格式） */
    @Column(name = "saving_throws", columnDefinition = "TEXT")
    private String savingThrows;

    /** 生命骰（如 d8、d10） */
    @Column(name = "hit_dice")
    private String hitDice;

    /** 施法关键属性（INT/WIS/CHA） */
    @Column(name = "spellcasting_ability")
    private String spellcastingAbility;

    /** 法术豁免DC */
    @Column(name = "spell_save_dc")
    private Integer spellSaveDc;

    /** 法术攻击加值 */
    @Column(name = "spell_attack_bonus")
    private Integer spellAttackBonus;

    /** 先攻加值 */
    @Column(name = "initiative_bonus")
    private Integer initiativeBonus;

    /** 被动感知 */
    @Column(name = "passive_perception")
    private Integer passivePerception;

    // 元数据
    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (updatedAt == null) updatedAt = LocalDateTime.now();
        if (isActive == null) isActive = true;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

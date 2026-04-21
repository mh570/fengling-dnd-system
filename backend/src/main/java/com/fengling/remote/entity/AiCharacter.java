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
    private String category; // 情感分类: COMPANION/ROMANCE/FRIEND/FANTASY

    @Column(name = "role_type")
    private String roleType; // 角色类型: PARTNER/DM/PLAYER/ENEMY/NEUTRAL

    @Column(name = "character_type")
    private String characterType; // PARTNER / ENEMY / NEUTRAL / DM / PLAYER

    @Column(name = "initial_relation")
    private String initialRelation; // FRIENDLY / NEUTRAL / HOSTILE

    // ========== 基础描述字段 ==========

    @Column(name = "age")
    private String age;

    @Column(name = "gender")
    private String gender;

    @Column(name = "occupation")
    private String occupation;

    // ========== 外貌描述 ==========

    @Column(name = "overall_appearance", columnDefinition = "TEXT")
    private String overallAppearance;

    @Column(name = "appearance_prompt", columnDefinition = "TEXT")
    private String appearancePrompt;

    @Column(name = "body_size")
    private String bodySize; // PETITE/SLIM/AVERAGE/TALL

    @Column(name = "height")
    private String height;

    @Column(name = "weight")
    private String weight;

    @Column(name = "chest_size")
    private String chestSize; // FLAT/MICRO/SMALL/MEDIUM/FULL/LARGE/VOLUMINOUS

    @Column(name = "chest_cup")
    private String chestCup; // A/B/C/D/E/F

    @Column(name = "waist_size")
    private String waistSize;

    @Column(name = "hip_size")
    private String hipSize; // SLENDER/THIN/AVERAGE/SOFT/ROUND/FULL/LARGE

    @Column(name = "skin_tone")
    private String skinTone; // FAIR/NATURAL/WHEATEN/BRONZE

    @Column(name = "body_feature")
    private String bodyFeature;

    // 面部特征
    @Column(name = "face_shape")
    private String faceShape;

    @Column(name = "eye_color")
    private String eyeColor;

    @Column(name = "eye_detail")
    private String eyeDetail;

    @Column(name = "hair_color")
    private String hairColor;

    @Column(name = "hair_style")
    private String hairStyle;

    @Column(name = "hair_detail")
    private String hairDetail;

    @Column(name = "special_features")
    private String specialFeatures;

    // 穿着打扮
    @Column(name = "main_outfit")
    private String mainOutfit;

    @Column(name = "outfit_style")
    private String outfitStyle; // CASUAL/GOTHIC/UNIFORM/KIMONO/LOLITA/BUSINESS

    @Column(name = "outfit_color")
    private String outfitColor;

    @Column(name = "legwear")
    private String legwear;

    @Column(name = "accessories")
    private String accessories;

    // ========== 性格设定 ==========

    @Column(name = "personality", columnDefinition = "TEXT")
    private String personality;

    @Column(name = "personality_tags")
    private String personalityTags;

    @Column(name = "surface_personality")
    private String surfacePersonality;

    @Column(name = "inner_personality")
    private String innerPersonality;

    @Column(name = "contradiction")
    private String contradiction;

    @Column(name = "motivation")
    private String motivation;

    @Column(name = "growth_arc", columnDefinition = "TEXT")
    private String growthArc;

    // 说话风格
    @Column(name = "speaking_style")
    private String speakingStyle;

    @Column(name = "catchphrase")
    private String catchphrase;

    @Column(name = "speaking_habit")
    private String speakingHabit;

    @Column(name = "tone_of_voice")
    private String toneOfVoice; // GENTLE/ROUGH/COLD/WARM/PLAYFUL

    @Column(name = "language_style")
    private String languageStyle;

    // 兴趣爱好
    @Column(name = "likes")
    private String likes;

    @Column(name = "dislikes")
    private String dislikes;

    @Column(name = "hobbies")
    private String hobbies;

    @Column(name = "favorite_food")
    private String favoriteFood;

    @Column(name = "taboos")
    private String taboos;

    // ========== 背景故事 ==========

    @Column(name = "description", columnDefinition = "TEXT")
    private String description; // 外貌描述（兼容旧字段）

    @Column(name = "backstory", columnDefinition = "TEXT")
    private String backstory;

    @Column(name = "birthplace")
    private String birthplace;

    @Column(name = "current_location")
    private String currentLocation;

    @Column(name = "faction")
    private String faction;

    @Column(name = "religion")
    private String religion;

    @Column(name = "exotic_languages")
    private String exoticLanguages;

    // ========== DND 基础属性 ==========

    @Column(name = "race")
    private String race;

    @Column(name = "character_class")
    private String characterClass;

    @Column(name = "level")
    private Integer level;

    @Column(name = "alignment")
    private String alignment;

    @Column(name = "background")
    private String background;

    @Column(name = "subrace")
    private String subrace;

    @Column(name = "subclass")
    private String subclass;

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

    @Column(name = "current_hp")
    private Integer currentHp;

    @Column(name = "experience")
    private Long experience;

    @Column(name = "initiative_bonus")
    private Integer initiativeBonus;

    @Column(name = "passive_perception")
    private Integer passivePerception;

    @Column(name = "temp_hp")
    private Integer tempHp;

    @Column(name = "proficiency_bonus")
    private Integer proficiencyBonus;

    // ========== 法术与技能 ==========

    @Column(name = "abilities", columnDefinition = "TEXT")
    private String abilities;

    @Column(name = "skills", columnDefinition = "TEXT")
    private String skills;

    @Column(name = "known_spells", columnDefinition = "TEXT")
    private String knownSpells;

    @Column(name = "languages", columnDefinition = "TEXT")
    private String languages;

    @Column(name = "tool_proficiencies", columnDefinition = "TEXT")
    private String toolProficiencies;

    @Column(name = "weapon_proficiencies", columnDefinition = "TEXT")
    private String weaponProficiencies;

    @Column(name = "armor_proficiencies", columnDefinition = "TEXT")
    private String armorProficiencies;

    @Column(name = "saving_throws", columnDefinition = "TEXT")
    private String savingThrows;

    @Column(name = "hit_dice")
    private String hitDice;

    @Column(name = "spellcasting_ability")
    private String spellcastingAbility;

    @Column(name = "spell_save_dc")
    private Integer spellSaveDc;

    @Column(name = "spell_attack_bonus")
    private Integer spellAttackBonus;

    // 法术位 (1-9环)
    @Column(name = "spell_slot_1")
    private Integer spellSlot1;

    @Column(name = "spell_slot_2")
    private Integer spellSlot2;

    @Column(name = "spell_slot_3")
    private Integer spellSlot3;

    @Column(name = "spell_slot_4")
    private Integer spellSlot4;

    @Column(name = "spell_slot_5")
    private Integer spellSlot5;

    @Column(name = "spell_slot_6")
    private Integer spellSlot6;

    @Column(name = "spell_slot_7")
    private Integer spellSlot7;

    @Column(name = "spell_slot_8")
    private Integer spellSlot8;

    @Column(name = "spell_slot_9")
    private Integer spellSlot9;

    // ========== AI Prompt ==========

    @Column(name = "system_prompt", columnDefinition = "TEXT")
    private String systemPrompt;

    @Column(name = "front_prompt", columnDefinition = "TEXT")
    private String frontPrompt;

    @Column(name = "back_prompt", columnDefinition = "TEXT")
    private String backPrompt;

    @Column(name = "greeting_message", columnDefinition = "TEXT")
    private String greetingMessage;

    @Column(name = "example_dialogue", columnDefinition = "TEXT")
    private String exampleDialogue; // JSON数组格式

    // ========== 装备系统 ==========

    @Column(name = "equipment", columnDefinition = "TEXT")
    private String equipment;

    @Column(name = "shield_type")
    private String shieldType;

    @Column(name = "shield_bonus")
    private Integer shieldBonus;

    // 装备槽位
    @Column(name = "equip_head")
    private String equipHead;

    @Column(name = "equip_face")
    private String equipFace;

    @Column(name = "equip_neck")
    private String equipNeck;

    @Column(name = "equip_shoulders")
    private String equipShoulders;

    @Column(name = "equip_outer_torso")
    private String equipOuterTorso;

    @Column(name = "equip_inner_torso")
    private String equipInnerTorso;

    @Column(name = "equip_torso_armor")
    private String equipTorsoArmor;

    @Column(name = "equip_waist")
    private String equipWaist;

    @Column(name = "equip_legs")
    private String equipLegs;

    @Column(name = "equip_undergarments")
    private String equipUndergarments;

    @Column(name = "equip_socks")
    private String equipSocks;

    @Column(name = "equip_feet")
    private String equipFeet;

    @Column(name = "equip_ring_left")
    private String equipRingLeft;

    @Column(name = "equip_ring_right")
    private String equipRingRight;

    @Column(name = "equip_hand_left")
    private String equipHandLeft;

    @Column(name = "equip_hand_right")
    private String equipHandRight;

    // DND 功能装备专用字段
    @Column(name = "weapon_main")
    private String weaponMain;

    @Column(name = "weapon_off")
    private String weaponOff;

    @Column(name = "weapon_two_handed")
    private String weaponTwoHanded;

    @Column(name = "head_armor")
    private String headArmor;

    @Column(name = "equip_gloves")
    private String equipGloves;

    @Column(name = "equip_boots")
    private String equipBoots;

    @Column(name = "equip_cloak")
    private String equipCloak;

    @Column(name = "equip_amulet")
    private String equipAmulet;

    @Column(name = "equip_func_ring1")
    private String equipFuncRing1;

    @Column(name = "equip_func_ring2")
    private String equipFuncRing2;

    @Column(name = "equip_leg_accessory")
    private String equipLegAccessory;

    @Column(name = "equip_wrist")
    private String equipWrist;

    // 奇物同调
    @Column(name = "attuned_items")
    private Integer attunedItems;

    @Column(name = "max_attuned")
    private Integer maxAttuned;

    // 装备效果
    @Column(name = "equip_ac_bonus")
    private Integer equipAcBonus;

    @Column(name = "equip_saving_throw_bonus")
    private Integer equipSavingThrowBonus;

    @Column(name = "equip_resistances", columnDefinition = "TEXT")
    private String equipResistances;

    @Column(name = "equip_other_bonus")
    private Integer equipOtherBonus;

    @Column(name = "equip_special_abilities", columnDefinition = "TEXT")
    private String equipSpecialAbilities;

    // 特性列表
    @Column(name = "class_features", columnDefinition = "TEXT")
    private String classFeatures;

    @Column(name = "race_features", columnDefinition = "TEXT")
    private String raceFeatures;

    // 性格特质 (D&D 5e: Personality Trait)
    @Column(name = "personality_trait", columnDefinition = "TEXT")
    private String personalityTrait;

    // 背景人格特质 (D&D 5e: Ideal/Bond/Flaw)
    @Column(name = "ideal", columnDefinition = "TEXT")
    private String ideal;

    @Column(name = "bond", columnDefinition = "TEXT")
    private String bond;

    @Column(name = "flaw", columnDefinition = "TEXT")
    private String flaw;

    // ========== AI模型偏好 ==========
    @Column(name = "preferred_model")
    private String preferredModel; // qwen / ollama-adult / deepseek 等

    // ========== 高级属性（情感/成人场景） ==========

    // 核心属性
    @Column(name = "purity")
    private Integer purity;

    @Column(name = "sexual_awareness")
    private Integer sexualAwareness; // 认知广度

    @Column(name = "willpower")
    private Integer willpower;

    @Column(name = "lewdness")
    private Integer lewdness; // 解放度

    @Column(name = "exhibitionism")
    private Integer exhibitionism; // 展示欲

    @Column(name = "xenophilia")
    private Integer xenophilia; // 探索欲

    // 感知度
    @Column(name = "mouth_sensitivity")
    private Double mouthSensitivity;

    @Column(name = "chest_sensitivity")
    private Double chestSensitivity;

    @Column(name = "anal_sensitivity")
    private Double analSensitivity;

    @Column(name = "genital_sensitivity")
    private Double genitalSensitivity;

    // 体液属性
    @Column(name = "semen_capacity")
    private Integer semenCapacity; // 体液储量A(ml)

    @Column(name = "milk_capacity")
    private Integer milkCapacity; // 体液储量B(ml)

    @Column(name = "is_lactating")
    private Boolean isLactating; // 分泌状态

    @Column(name = "vaginal_wetness")
    private Integer vaginalWetness; // 前部湿润度

    @Column(name = "anal_wetness")
    private Integer analWetness; // 后部湿润度

    // 当前状况
    @Column(name = "pain")
    private Integer pain;

    @Column(name = "fatigue")
    private Integer fatigue;

    @Column(name = "stress")
    private Integer stress;

    @Column(name = "sobriety")
    private Integer sobriety;

    @Column(name = "hunger")
    private Integer hunger;

    @Column(name = "thirst")
    private Integer thirst;

    // 亲密技能（0=无, F/D/C/B/A/S）
    @Column(name = "vaginal_skill", length = 4)
    private String vaginalSkill;

    @Column(name = "anal_skill", length = 4)
    private String analSkill;

    @Column(name = "chest_skill", length = 4)
    private String chestSkill;

    @Column(name = "oral_skill", length = 4)
    private String oralSkill;

    @Column(name = "penis_skill", length = 4)
    private String penisSkill;

    // ========== 背包系统 ==========

    @Column(name = "backpack", columnDefinition = "TEXT")
    private String backpack;

    @Column(name = "gold")
    private Long gold;

    @Column(name = "silver")
    private Long silver;

    @Column(name = "copper")
    private Long copper;

    @Column(name = "gems")
    private Long gems;

    @Column(name = "inventory_items", columnDefinition = "TEXT")
    private String inventoryItems; // JSON数组格式

    // ========== 关系系统 ==========

    @Column(name = "is_lover")
    private Boolean isLover;

    // ========== DM 专属字段 ==========

    @Column(name = "world_setting", columnDefinition = "TEXT")
    private String worldSetting;

    @Column(name = "narrative_style", columnDefinition = "TEXT")
    private String narrativeStyle;

    @Column(name = "dice_rules", columnDefinition = "TEXT")
    private String diceRules;

    @Column(name = "combat_flow", columnDefinition = "TEXT")
    private String combatFlow;

    @Column(name = "dm_conditions", columnDefinition = "TEXT")
    private String dmConditions;

    @Column(name = "dm_principles", columnDefinition = "TEXT")
    private String dmPrinciples;

    // ========== 元数据 ==========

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
        if (level == null) level = 1;
        if (gold == null) gold = 0L;
        if (silver == null) silver = 0L;
        if (copper == null) copper = 0L;
        if (gems == null) gems = 0L;
        if (tempHp == null) tempHp = 0;
        if (attunedItems == null) attunedItems = 0;
        if (maxAttuned == null) maxAttuned = 3;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

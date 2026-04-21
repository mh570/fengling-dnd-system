package com.fengling.remote.service;

import com.fengling.remote.config.DndRulesConfig;
import com.fengling.remote.entity.AiCharacter;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * DND 角色属性计算服务
 * 负责装备效果解析、技能修正值计算、豁免计算等业务逻辑
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DndCalcService {

    // ========== 装备效果解析 ==========

    /**
     * 装备效果解析结果
     */
    @Data
    public static class ParsedEffect {
        private int acBonus = 0;
        private int strBonus = 0;
        private int dexBonus = 0;
        private int conBonus = 0;
        private int intBonus = 0;
        private int wisBonus = 0;
        private int chaBonus = 0;
        private int spellAttackBonus = 0;
        private int spellDcBonus = 0;
        private int savingThrowBonus = 0;
        private int initiativeBonus = 0;
        private int stealthDisadvantage = 0; // 护甲隐匿减值
        private List<String> resistances = new ArrayList<>();
        private List<String> bonuses = new ArrayList<>(); // 其他加成描述

        public void addResistance(String res) {
            if (res != null && !res.isBlank()) resistances.add(res);
        }

        public void addBonus(String desc) {
            if (desc != null && !desc.isBlank()) bonuses.add(desc);
        }
    }

    // 属性中英文映射
    private static final Map<String, String> ABILITY_CN_MAP = Map.of(
            "力量", "str", "敏捷", "dex", "体质", "con",
            "智力", "int", "感知", "wis", "魅力", "cha"
    );

    // 匹配 "+N 属性名" 或 "属性名+N" 模式
    private static final Pattern ABILITY_BONUS_PATTERN = Pattern.compile(
            "([+＋]?\\d+)\\s*(力量|敏捷|体质|智力|感知|魅力|STR|DEX|CON|INT|WIS|CHA)",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern REVERSE_ABILITY_BONUS_PATTERN = Pattern.compile(
            "(力量|敏捷|体质|智力|感知|魅力|STR|DEX|CON|INT|WIS|CHA)\\s*([+＋]?\\d+)",
            Pattern.CASE_INSENSITIVE
    );
    // 匹配 "+N 法术攻击" 或 "+N 法术DC"
    private static final Pattern SPELL_BONUS_PATTERN = Pattern.compile(
            "([+＋]?\\d+)\\s*(法术攻击|法术DC|施法攻击|施法DC)"
    );
    // 匹配 "+N AC" 或 "护甲等级+N"
    private static final Pattern AC_BONUS_PATTERN = Pattern.compile(
            "([+＋]?\\d+)\\s*(AC|护甲|护甲等级|护甲类|Armor Class)",
            Pattern.CASE_INSENSITIVE
    );
    // 匹配 "+N 豁免" 或 "豁免+N"
    private static final Pattern SAVE_BONUS_PATTERN = Pattern.compile(
            "([+＋]?\\d+)\\s*(豁免|所有豁免|全豁免|saving throw)",
            Pattern.CASE_INSENSITIVE
    );
    // 匹配抗性
    private static final Pattern RESISTANCE_PATTERN = Pattern.compile(
            "(火|冰|雷|电|毒|酸|光|暗|辐射| necrotic| radiant| psychic| thunder| cold| fire| lightning| poison| acid| force)\\s*伤害?抗性",
            Pattern.CASE_INSENSITIVE
    );
    // 匹配隐匿减值
    private static final Pattern STEALTH_DISADV_PATTERN = Pattern.compile(
            "隐匿减值|隐匿劣势|stealth disadvantage|隐匿检定减值",
            Pattern.CASE_INSENSITIVE
    );

    /**
     * 从所有装备槽位中解析效果
     */
    public ParsedEffect parseAllEquipmentEffects(AiCharacter ch) {
        ParsedEffect effect = new ParsedEffect();

        List<String> allEquip = new ArrayList<>();
        // 功能装备
        if (ch.getWeaponMain() != null) allEquip.add(ch.getWeaponMain());
        if (ch.getWeaponOff() != null) allEquip.add(ch.getWeaponOff());
        if (ch.getWeaponTwoHanded() != null) allEquip.add(ch.getWeaponTwoHanded());
        if (ch.getHeadArmor() != null) allEquip.add(ch.getHeadArmor());
        if (ch.getEquipTorsoArmor() != null) allEquip.add(ch.getEquipTorsoArmor());
        if (ch.getEquipGloves() != null) allEquip.add(ch.getEquipGloves());
        if (ch.getEquipBoots() != null) allEquip.add(ch.getEquipBoots());
        if (ch.getEquipCloak() != null) allEquip.add(ch.getEquipCloak());
        if (ch.getEquipAmulet() != null) allEquip.add(ch.getEquipAmulet());
        if (ch.getEquipWrist() != null) allEquip.add(ch.getEquipWrist());
        if (ch.getEquipFuncRing1() != null) allEquip.add(ch.getEquipFuncRing1());
        if (ch.getEquipFuncRing2() != null) allEquip.add(ch.getEquipFuncRing2());
        if (ch.getEquipLegAccessory() != null) allEquip.add(ch.getEquipLegAccessory());
        if (ch.getShieldType() != null && !ch.getShieldType().isBlank()) {
            allEquip.add("盾牌(" + ch.getShieldType() + ")");
        }

        for (String equip : allEquip) {
            parseEquipmentEffect(equip, effect);
        }

        // 叠加手动填写的装备效果数值
        if (ch.getEquipAcBonus() != null) effect.acBonus += ch.getEquipAcBonus();
        if (ch.getEquipSavingThrowBonus() != null) effect.savingThrowBonus += ch.getEquipSavingThrowBonus();
        if (ch.getEquipOtherBonus() != null && ch.getEquipOtherBonus() != 0) {
            effect.addBonus("其他加值: +" + ch.getEquipOtherBonus());
        }

        return effect;
    }

    /**
     * 解析单个装备字符串中的效果
     * 示例: "秘法法杖（施法焦点，+1 法术攻击，猫眼石镶嵌）"
     * 示例: "命运护符（感知+1，夜间蓝光）"
     * 示例: "秘银链甲（AC+2，隐匿减值）"
     */
    public void parseEquipmentEffect(String equipDesc, ParsedEffect effect) {
        if (equipDesc == null || equipDesc.isBlank()) return;

        // 属性加值 (感知+1 或 +1 感知)
        parseAbilityBonus(equipDesc, effect);

        // 法术攻击/DC加值
        Matcher spellMatcher = SPELL_BONUS_PATTERN.matcher(equipDesc);
        while (spellMatcher.find()) {
            int val = parseNumber(spellMatcher.group(1));
            String type = spellMatcher.group(2);
            if (type.contains("DC")) {
                effect.spellDcBonus += val;
            } else {
                effect.spellAttackBonus += val;
            }
        }

        // AC加值
        Matcher acMatcher = AC_BONUS_PATTERN.matcher(equipDesc);
        while (acMatcher.find()) {
            effect.acBonus += parseNumber(acMatcher.group(1));
        }

        // 豁免加值
        Matcher saveMatcher = SAVE_BONUS_PATTERN.matcher(equipDesc);
        while (saveMatcher.find()) {
            effect.savingThrowBonus += parseNumber(saveMatcher.group(1));
        }

        // 抗性
        Matcher resMatcher = RESISTANCE_PATTERN.matcher(equipDesc);
        while (resMatcher.find()) {
            effect.addResistance(resMatcher.group(1));
        }

        // 隐匿减值
        Matcher stealthMatcher = STEALTH_DISADV_PATTERN.matcher(equipDesc);
        if (stealthMatcher.find()) {
            effect.stealthDisadvantage = 1;
        }
    }

    private void parseAbilityBonus(String text, ParsedEffect effect) {
        // "感知+1" 模式
        Matcher reverseMatcher = REVERSE_ABILITY_BONUS_PATTERN.matcher(text);
        while (reverseMatcher.find()) {
            String ability = reverseMatcher.group(1);
            int val = parseNumber(reverseMatcher.group(2));
            applyAbilityBonus(ability, val, effect);
        }

        // "+1 感知" 模式
        Matcher forwardMatcher = ABILITY_BONUS_PATTERN.matcher(text);
        while (forwardMatcher.find()) {
            int val = parseNumber(forwardMatcher.group(1));
            String ability = forwardMatcher.group(2);
            applyAbilityBonus(ability, val, effect);
        }
    }

    private void applyAbilityBonus(String ability, int val, ParsedEffect effect) {
        String key = ability.toUpperCase();
        switch (key) {
            case "力量", "STR" -> effect.strBonus += val;
            case "敏捷", "DEX" -> effect.dexBonus += val;
            case "体质", "CON" -> effect.conBonus += val;
            case "智力", "INT" -> effect.intBonus += val;
            case "感知", "WIS" -> effect.wisBonus += val;
            case "魅力", "CHA" -> effect.chaBonus += val;
        }
    }

    private int parseNumber(String s) {
        if (s == null || s.isBlank()) return 0;
        s = s.replace("＋", "+").replace("－", "-");
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ========== 属性计算 ==========

    /**
     * 角色完整属性计算结果
     */
    @Data
    public static class CharacterStats {
        // 基础能力值（含装备加成）
        private int strength;
        private int dexterity;
        private int constitution;
        private int intelligence;
        private int wisdom;
        private int charisma;

        // 能力修正值
        private int strMod;
        private int dexMod;
        private int conMod;
        private int intMod;
        private int wisMod;
        private int chaMod;

        // 熟练加值
        private int proficiencyBonus;

        // 战斗属性
        private int ac;
        private int initiative;
        private int passivePerception;
        private int spellSaveDc;
        private int spellAttackBonus;

        // 豁免修正值
        private int strSave;
        private int dexSave;
        private int conSave;
        private int intSave;
        private int wisSave;
        private int chaSave;

        // 技能修正值
        private Map<String, Integer> skillModifiers = new LinkedHashMap<>();

        // 装备效果详情
        private ParsedEffect equipmentEffects;
    }

    /**
     * 计算角色完整属性（含装备加成）
     */
    public CharacterStats calculateFullStats(AiCharacter ch) {
        CharacterStats stats = new CharacterStats();

        // 1. 熟练加值
        int level = ch.getLevel() != null ? ch.getLevel() : 1;
        int profBonus = DndRulesConfig.Ability.getProficiencyBonus(level);
        stats.setProficiencyBonus(profBonus);

        // 2. 装备效果
        ParsedEffect eqEffect = parseAllEquipmentEffects(ch);
        stats.setEquipmentEffects(eqEffect);

        // 3. 能力值 = 基础值 + 装备加成
        stats.setStrength((ch.getStrength() != null ? ch.getStrength() : 10) + eqEffect.getStrBonus());
        stats.setDexterity((ch.getDexterity() != null ? ch.getDexterity() : 10) + eqEffect.getDexBonus());
        stats.setConstitution((ch.getConstitution() != null ? ch.getConstitution() : 10) + eqEffect.getConBonus());
        stats.setIntelligence((ch.getIntelligence() != null ? ch.getIntelligence() : 10) + eqEffect.getIntBonus());
        stats.setWisdom((ch.getWisdom() != null ? ch.getWisdom() : 10) + eqEffect.getWisBonus());
        stats.setCharisma((ch.getCharisma() != null ? ch.getCharisma() : 10) + eqEffect.getChaBonus());

        // 4. 能力修正值
        stats.setStrMod(DndRulesConfig.Ability.getModifier(stats.getStrength()));
        stats.setDexMod(DndRulesConfig.Ability.getModifier(stats.getDexterity()));
        stats.setConMod(DndRulesConfig.Ability.getModifier(stats.getConstitution()));
        stats.setIntMod(DndRulesConfig.Ability.getModifier(stats.getIntelligence()));
        stats.setWisMod(DndRulesConfig.Ability.getModifier(stats.getWisdom()));
        stats.setChaMod(DndRulesConfig.Ability.getModifier(stats.getCharisma()));

        // 5. 豁免熟练列表
        Set<String> proficientSaves = parseSavingThrows(ch.getSavingThrows());

        // 6. 豁免修正值
        stats.setStrSave(stats.getStrMod() + (proficientSaves.contains("STR") ? profBonus : 0) + eqEffect.getSavingThrowBonus());
        stats.setDexSave(stats.getDexMod() + (proficientSaves.contains("DEX") ? profBonus : 0) + eqEffect.getSavingThrowBonus());
        stats.setConSave(stats.getConMod() + (proficientSaves.contains("CON") ? profBonus : 0) + eqEffect.getSavingThrowBonus());
        stats.setIntSave(stats.getIntMod() + (proficientSaves.contains("INT") ? profBonus : 0) + eqEffect.getSavingThrowBonus());
        stats.setWisSave(stats.getWisMod() + (proficientSaves.contains("WIS") ? profBonus : 0) + eqEffect.getSavingThrowBonus());
        stats.setChaSave(stats.getChaMod() + (proficientSaves.contains("CHA") ? profBonus : 0) + eqEffect.getSavingThrowBonus());

        // 7. 技能修正值
        Set<String> proficientSkills = parseSkills(ch.getSkills());
        Map<String, Integer> skillMods = new LinkedHashMap<>();
        for (DndRulesConfig.Skill skill : DndRulesConfig.Skill.values()) {
            int abilityMod = getAbilityModifierForSkill(skill, stats);
            int skillMod = abilityMod + (proficientSkills.contains(skill.name()) ? profBonus : 0);
            skillMods.put(skill.name(), skillMod);
        }
        stats.setSkillModifiers(skillMods);

        // 8. AC
        int baseAc = ch.getArmorClass() != null ? ch.getArmorClass() : 10;
        int shieldBonus = ch.getShieldBonus() != null ? ch.getShieldBonus() : 0;
        stats.setAc(baseAc + eqEffect.getAcBonus() + shieldBonus);

        // 9. 先攻
        int initBonus = ch.getInitiativeBonus() != null ? ch.getInitiativeBonus() : 0;
        stats.setInitiative(stats.getDexMod() + initBonus + eqEffect.getInitiativeBonus());

        // 10. 被动感知
        int passivePerc = ch.getPassivePerception() != null ? ch.getPassivePerception() : 10;
        stats.setPassivePerception(10 + stats.getWisMod() + (proficientSkills.contains("PERCEPTION") ? profBonus : 0));
        // 如果角色手动设置了且和计算不同，以手动为准（兼容旧数据）

        // 11. 法术DC和攻击加值
        if (ch.getSpellSaveDc() != null) {
            stats.setSpellSaveDc(ch.getSpellSaveDc() + eqEffect.getSpellDcBonus());
        }
        if (ch.getSpellAttackBonus() != null) {
            stats.setSpellAttackBonus(ch.getSpellAttackBonus() + eqEffect.getSpellAttackBonus());
        }

        return stats;
    }

    private int getAbilityModifierForSkill(DndRulesConfig.Skill skill, CharacterStats stats) {
        return switch (skill.getAssociatedAbility()) {
            case STRENGTH -> stats.getStrMod();
            case DEXTERITY -> stats.getDexMod();
            case CONSTITUTION -> stats.getConMod();
            case INTELLIGENCE -> stats.getIntMod();
            case WISDOM -> stats.getWisMod();
            case CHARISMA -> stats.getChaMod();
        };
    }

    /**
     * 解析技能熟练列表
     */
    private Set<String> parseSkills(String skills) {
        Set<String> result = new HashSet<>();
        if (skills == null || skills.isBlank()) return result;
        // 支持JSON数组或逗号分隔
        if (skills.startsWith("[")) {
            try {
                // 简单JSON解析
                skills = skills.replaceAll("[\\[\\]\"]", "");
                for (String s : skills.split(",")) {
                    String trimmed = s.trim();
                    if (!trimmed.isBlank()) result.add(trimmed);
                }
            } catch (Exception e) {
                log.warn("解析技能列表失败: {}", skills);
            }
        } else {
            for (String s : skills.split("[,，]")) {
                String trimmed = s.trim();
                if (!trimmed.isBlank()) result.add(trimmed);
            }
        }
        return result;
    }

    /**
     * 解析豁免熟练列表
     */
    private Set<String> parseSavingThrows(String savingThrows) {
        return parseSkills(savingThrows); // 格式相同
    }

    // ========== 法术位表 ==========

    /**
     * D&D 5e 全职业法术位表
     * key: 职业ID, value: level -> [1环, 2环, 3环, 4环, 5环, 6环, 7环, 8环, 9环]
     */
    private static final Map<String, Map<Integer, int[]>> SPELL_SLOT_TABLE = new HashMap<>();

    static {
        // 法师
        SPELL_SLOT_TABLE.put("WIZARD", buildSlots(
                new int[]{1,1,0,0,0,0,0,0,0}, new int[]{2,0,0,0,0,0,0,0,0},
                new int[]{2,2,0,0,0,0,0,0,0}, new int[]{3,2,0,0,0,0,0,0,0},
                new int[]{3,2,1,0,0,0,0,0,0}, new int[]{3,3,2,0,0,0,0,0,0},
                new int[]{4,3,2,0,0,0,0,0,0}, new int[]{4,3,3,0,0,0,0,0,0},
                new int[]{4,3,3,2,0,0,0,0,0}, new int[]{4,3,3,3,0,0,0,0,0},
                new int[]{4,3,3,3,1,0,0,0,0}, new int[]{4,3,3,3,1,1,0,0,0},
                new int[]{4,3,3,3,2,1,0,0,0}, new int[]{4,3,3,3,2,1,1,0,0},
                new int[]{4,3,3,3,2,2,1,0,0}, new int[]{4,3,3,3,2,2,1,1,0},
                new int[]{4,3,3,3,2,2,1,1,1}, new int[]{4,3,3,3,2,2,1,1,1},
                new int[]{4,3,3,3,3,2,1,1,1}, new int[]{4,3,3,3,3,3,2,1,1}
        ));
        // 牧师
        SPELL_SLOT_TABLE.put("CLERIC", SPELL_SLOT_TABLE.get("WIZARD"));
        // 德鲁伊
        SPELL_SLOT_TABLE.put("DRUID", SPELL_SLOT_TABLE.get("WIZARD"));

        // 术士 (Warlock - Pact Magic, 不同)
        SPELL_SLOT_TABLE.put("WARLOCK", buildSlots(
                new int[]{1,0,0,0,0,0,0,0,0}, new int[]{1,0,0,0,0,0,0,0,0},
                new int[]{2,0,0,0,0,0,0,0,0}, new int[]{2,0,0,0,0,0,0,0,0},
                new int[]{2,0,0,0,0,0,0,0,0}, new int[]{2,0,0,0,0,0,0,0,0},
                new int[]{2,0,0,0,0,0,0,0,0}, new int[]{2,0,0,0,0,0,0,0,0},
                new int[]{2,0,0,0,0,0,0,0,0}, new int[]{2,0,0,0,0,0,0,0,0},
                new int[]{3,0,0,0,0,0,0,0,0}, new int[]{3,0,0,0,0,0,0,0,0},
                new int[]{3,0,0,0,0,0,0,0,0}, new int[]{3,0,0,0,0,0,0,0,0},
                new int[]{3,0,0,0,0,0,0,0,0}, new int[]{3,0,0,0,0,0,0,0,0},
                new int[]{4,0,0,0,0,0,0,0,0}, new int[]{4,0,0,0,0,0,0,0,0},
                new int[]{4,0,0,0,0,0,0,0,0}, new int[]{4,0,0,0,0,0,0,0,0}
        ));

        // 吟游诗人
        SPELL_SLOT_TABLE.put("BARD", buildSlots(
                new int[]{2,0,0,0,0,0,0,0,0}, new int[]{2,0,0,0,0,0,0,0,0},
                new int[]{2,0,0,0,0,0,0,0,0}, new int[]{3,2,0,0,0,0,0,0,0},
                new int[]{3,2,0,0,0,0,0,0,0}, new int[]{3,3,2,0,0,0,0,0,0},
                new int[]{3,3,2,0,0,0,0,0,0}, new int[]{3,3,2,1,0,0,0,0,0},
                new int[]{4,3,2,1,0,0,0,0,0}, new int[]{4,3,2,1,0,0,0,0,0},
                new int[]{4,3,3,1,1,0,0,0,0}, new int[]{4,3,3,2,1,0,0,0,0},
                new int[]{4,3,3,2,1,1,0,0,0}, new int[]{4,3,3,2,1,1,0,0,0},
                new int[]{4,3,3,2,2,1,1,0,0}, new int[]{4,3,3,2,2,1,1,0,0},
                new int[]{4,3,3,2,2,2,1,1,0}, new int[]{4,3,3,2,2,2,1,1,0},
                new int[]{4,3,3,2,2,2,2,1,1}, new int[]{4,3,3,2,2,2,2,1,1}
        ));

        // 圣武士
        SPELL_SLOT_TABLE.put("PALADIN", buildSlots(
                new int[]{0,0,0,0,0,0,0,0,0}, new int[]{0,0,0,0,0,0,0,0,0},
                new int[]{2,0,0,0,0,0,0,0,0}, new int[]{2,0,0,0,0,0,0,0,0},
                new int[]{2,0,0,0,0,0,0,0,0}, new int[]{2,0,0,0,0,0,0,0,0},
                new int[]{2,0,0,0,0,0,0,0,0}, new int[]{2,0,0,0,0,0,0,0,0},
                new int[]{2,0,0,0,0,0,0,0,0}, new int[]{2,0,0,0,0,0,0,0,0},
                new int[]{2,2,0,0,0,0,0,0,0}, new int[]{2,2,0,0,0,0,0,0,0},
                new int[]{2,2,0,0,0,0,0,0,0}, new int[]{2,2,2,0,0,0,0,0,0},
                new int[]{2,2,2,0,0,0,0,0,0}, new int[]{2,2,2,2,0,0,0,0,0},
                new int[]{2,2,2,2,0,0,0,0,0}, new int[]{2,2,2,2,0,0,0,0,0},
                new int[]{2,2,2,2,2,0,0,0,0}, new int[]{2,2,2,2,2,0,0,0,0}
        ));

        // 游侠
        SPELL_SLOT_TABLE.put("RANGER", buildSlots(
                new int[]{0,0,0,0,0,0,0,0,0}, new int[]{2,0,0,0,0,0,0,0,0},
                new int[]{2,0,0,0,0,0,0,0,0}, new int[]{3,2,0,0,0,0,0,0,0},
                new int[]{3,2,0,0,0,0,0,0,0}, new int[]{3,3,2,0,0,0,0,0,0},
                new int[]{3,3,2,0,0,0,0,0,0}, new int[]{3,3,2,1,0,0,0,0,0},
                new int[]{4,3,2,1,0,0,0,0,0}, new int[]{4,3,2,1,0,0,0,0,0},
                new int[]{4,3,3,1,1,0,0,0,0}, new int[]{4,3,3,2,1,0,0,0,0},
                new int[]{4,3,3,2,1,1,0,0,0}, new int[]{4,3,3,2,1,1,0,0,0},
                new int[]{4,3,3,2,2,1,1,0,0}, new int[]{4,3,3,2,2,1,1,0,0},
                new int[]{4,3,3,2,2,2,1,1,0}, new int[]{4,3,3,2,2,2,1,1,0},
                new int[]{4,3,3,2,2,2,2,1,1}, new int[]{4,3,3,2,2,2,2,1,1}
        ));

        // 术士 (Sorcerer)
        SPELL_SLOT_TABLE.put("SORCERER", SPELL_SLOT_TABLE.get("WIZARD"));
    }

    private static Map<Integer, int[]> buildSlots(int[]... levelSlots) {
        Map<Integer, int[]> map = new HashMap<>();
        for (int i = 0; i < levelSlots.length; i++) {
            map.put(i + 1, levelSlots[i]);
        }
        return map;
    }

    /**
     * 根据职业和等级获取法术位
     * @return [1环, 2环, 3环, 4环, 5环, 6环, 7环, 8环, 9环]
     */
    public int[] getSpellSlots(String className, int level) {
        if (className == null || className.isBlank()) return new int[9];
        String key = className.toUpperCase();
        // 中文名映射
        Map<String, String> cnMap = Map.of(
                "法师", "WIZARD", "牧师", "CLERIC", "德鲁伊", "DRUID",
                "吟游诗人", "BARD", "术士", "SORCERER", "邪术师", "WARLOCK",
                "圣武士", "PALADIN", "游侠", "RANGER"
        );
        if (cnMap.containsKey(className)) key = cnMap.get(className);
        if (cnMap.containsKey(className.toUpperCase())) key = cnMap.get(className.toUpperCase());

        Map<Integer, int[]> slots = SPELL_SLOT_TABLE.get(key);
        if (slots == null) return new int[9];
        return slots.getOrDefault(level, new int[9]);
    }

    /**
     * 获取所有支持法术的职业列表
     */
    public List<String> getSpellcastingClasses() {
        return List.of("BARD", "CLERIC", "DRUID", "PALADIN", "RANGER", "SORCERER", "WARLOCK", "WIZARD");
    }
}

package com.fengling.remote.controller;

import com.fengling.remote.config.DndRulesConfig;
import com.fengling.remote.entity.ApiResponse;
import com.fengling.remote.entity.AiCharacter;
import com.fengling.remote.repository.AiCharacterRepository;
import com.fengling.remote.service.DndCalcService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * D&D 规则配置 API
 * 提供技能、法术、职业、种族等规则数据
 */
@RestController
@RequestMapping("/api/dnd-rules")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DndRulesController {

    private final AiCharacterRepository aiCharacterRepository;
    private final DndCalcService dndCalcService;

    /**
     * 获取所有技能列表
     */
    @GetMapping("/skills")
    public ApiResponse<?> getAllSkills() {
        return ApiResponse.success(DndRulesConfig.getAllSkills());
    }

    /**
     * 获取所有种族列表
     */
    @GetMapping("/races")
    public ApiResponse<?> getAllRaces() {
        return ApiResponse.success(DndRulesConfig.getAllRaces());
    }

    /**
     * 获取所有职业列表
     */
    @GetMapping("/classes")
    public ApiResponse<?> getAllClasses() {
        return ApiResponse.success(DndRulesConfig.getAllClasses());
    }

    /**
     * 获取所有法术列表
     */
    @GetMapping("/spells")
    public ApiResponse<?> getAllSpells() {
        return ApiResponse.success(DndRulesConfig.getAllSpells());
    }

    /**
     * 获取职业可用的法术列表
     * @param className 职业名称 (WIZARD, CLERIC, etc.)
     */
    @GetMapping("/spells/{className}")
    public ApiResponse<?> getSpellsForClass(@PathVariable String className) {
        return ApiResponse.success(DndRulesConfig.getSpellsForClass(className));
    }

    /**
     * 获取属性信息
     */
    @GetMapping("/abilities")
    public ApiResponse<?> getAbilities() {
        List<Map<String, Object>> abilities = new ArrayList<>();
        for (DndRulesConfig.Ability ability : DndRulesConfig.Ability.values()) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", ability.name());
            m.put("name", ability.name());
            m.put("chineseName", ability.getChineseName());
            m.put("abbreviation", ability.getAbbreviation());
            abilities.add(m);
        }
        return ApiResponse.success(abilities);
    }

    /**
     * 计算属性调整值
     * @param score 属性值 (1-30)
     */
    @GetMapping("/modifier/{score}")
    public ApiResponse<?> getModifier(@PathVariable int score) {
        int modifier = DndRulesConfig.Ability.getModifier(score);
        return ApiResponse.success(Map.of("score", score, "modifier", modifier));
    }

    /**
     * 计算熟练加值
     * @param level 角色等级 (1-20)
     */
    @GetMapping("/proficiency/{level}")
    public ApiResponse<?> getProficiencyBonus(@PathVariable int level) {
        int bonus = DndRulesConfig.Ability.getProficiencyBonus(level);
        return ApiResponse.success(Map.of("level", level, "bonus", bonus));
    }

    /**
     * 获取法术学派列表
     */
    @GetMapping("/spell-schools")
    public ApiResponse<?> getSpellSchools() {
        List<Map<String, Object>> schools = new ArrayList<>();
        for (DndRulesConfig.SpellSchool school : DndRulesConfig.SpellSchool.values()) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", school.name());
            m.put("englishName", school.getEnglishName());
            m.put("chineseName", school.getChineseName());
            schools.add(m);
        }
        return ApiResponse.success(schools);
    }

    /**
     * 计算角色完整属性（含装备加成）
     * @param characterId 角色ID
     */
    @GetMapping("/calc-stats/{characterId}")
    public ApiResponse<?> calcCharacterStats(@PathVariable String characterId) {
        Optional<AiCharacter> opt = aiCharacterRepository.findById(characterId);
        if (opt.isEmpty()) {
            return ApiResponse.error("角色不存在");
        }
        DndCalcService.CharacterStats stats = dndCalcService.calculateFullStats(opt.get());
        return ApiResponse.success(stats);
    }

    /**
     * 获取法术位表
     * @param className 职业名（如 WIZARD, 法师）
     * @param level 等级
     */
    @GetMapping("/spell-slots")
    public ApiResponse<?> getSpellSlots(@RequestParam String className, @RequestParam int level) {
        int[] slots = dndCalcService.getSpellSlots(className, level);
        Map<String, Object> result = new HashMap<>();
        String[] labels = {"1环", "2环", "3环", "4环", "5环", "6环", "7环", "8环", "9环"};
        for (int i = 0; i < 9; i++) {
            result.put("slot_" + (i + 1), slots[i]);
            result.put(labels[i], slots[i]);
        }
        result.put("className", className);
        result.put("level", level);
        return ApiResponse.success(result);
    }

    /**
     * 获取支持施法的职业列表
     */
    @GetMapping("/spellcasting-classes")
    public ApiResponse<?> getSpellcastingClasses() {
        return ApiResponse.success(dndCalcService.getSpellcastingClasses());
    }

    /**
     * 解析装备效果（单个装备描述）
     * @param desc 装备描述
     */
    @GetMapping("/parse-equip")
    public ApiResponse<?> parseEquipmentEffect(@RequestParam String desc) {
        DndCalcService.ParsedEffect effect = new DndCalcService.ParsedEffect();
        dndCalcService.parseEquipmentEffect(desc, effect);
        return ApiResponse.success(effect);
    }

    /**
     * 长休恢复 - 所有法术位恢复满
     * @param characterId 角色ID
     */
    @PostMapping("/long-rest/{characterId}")
    public ApiResponse<?> longRest(@PathVariable String characterId) {
        Optional<AiCharacter> opt = aiCharacterRepository.findById(characterId);
        if (opt.isEmpty()) {
            return ApiResponse.error("角色不存在");
        }
        AiCharacter character = opt.get();
        String className = character.getCharacterClass();
        int level = character.getLevel() != null ? character.getLevel() : 1;
        int[] maxSlots = dndCalcService.getSpellSlots(className, level);

        // 恢复所有法术位到最大值
        character.setSpellSlot1(maxSlots[0]);
        character.setSpellSlot2(maxSlots[1]);
        character.setSpellSlot3(maxSlots[2]);
        character.setSpellSlot4(maxSlots[3]);
        character.setSpellSlot5(maxSlots[4]);
        character.setSpellSlot6(maxSlots[5]);
        character.setSpellSlot7(maxSlots[6]);
        character.setSpellSlot8(maxSlots[7]);
        character.setSpellSlot9(maxSlots[8]);

        aiCharacterRepository.save(character);

        Map<String, Object> result = new HashMap<>();
        String[] labels = {"1环", "2环", "3环", "4环", "5环", "6环", "7环", "8环", "9环"};
        for (int i = 0; i < 9; i++) {
            result.put(labels[i], maxSlots[i]);
        }
        result.put("message", "长休完成，所有法术位已恢复");
        return ApiResponse.success(result);
    }

    /**
     * 短休恢复 - 仅邪术师恢复魔能祈唤法术位
     * 其他职业不受短休影响（短休可恢复生命骰等，但不涉及法术位）
     * @param characterId 角色ID
     */
    @PostMapping("/short-rest/{characterId}")
    public ApiResponse<?> shortRest(@PathVariable String characterId) {
        Optional<AiCharacter> opt = aiCharacterRepository.findById(characterId);
        if (opt.isEmpty()) {
            return ApiResponse.error("角色不存在");
        }
        AiCharacter character = opt.get();
        String className = character.getCharacterClass();

        // 判断是否是邪术师
        boolean isWarlock = false;
        if (className != null) {
            String normalized = className.toUpperCase();
            if (normalized.equals("WARLOCK") || normalized.equals("邪术师")) {
                isWarlock = true;
            }
        }

        if (!isWarlock) {
            Map<String, Object> result = new HashMap<>();
            result.put("message", "短休完成（当前职业法术位仅长休恢复）");
            result.put("warlock", false);
            return ApiResponse.success(result);
        }

        // 邪术师：恢复魔能祈唤法术位
        int level = character.getLevel() != null ? character.getLevel() : 1;
        int[] maxSlots = dndCalcService.getSpellSlots(className, level);

        character.setSpellSlot1(maxSlots[0]);
        // 邪术师只有1个法术位等级（魔能祈唤）
        aiCharacterRepository.save(character);

        Map<String, Object> result = new HashMap<>();
        result.put("pactSlots", maxSlots[0]);
        result.put("message", "短休完成，邪术师魔能祈唤法术位已恢复");
        result.put("warlock", true);
        return ApiResponse.success(result);
    }
}

package com.fengling.remote.controller;

import com.fengling.remote.config.DndRulesConfig;
import com.fengling.remote.entity.ApiResponse;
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
}

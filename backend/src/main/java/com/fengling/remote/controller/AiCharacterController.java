package com.fengling.remote.controller;

import com.fengling.remote.entity.AiCharacter;
import com.fengling.remote.service.AiCharacterService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * AI角色管理接口
 * 
 * ⚠️ 注意：这是DND系统创建角色的【真正接口】
 * DndController 中的 /dnd/characters 接口仅用于内部同步，此接口是创建角色的标准入口
 */
@RestController
@RequestMapping("/api/ai-characters")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AiCharacterController {

    private final AiCharacterService aiCharacterService;

    // 获取所有角色
    @GetMapping
    public ResponseEntity<?> getAllCharacters(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search) {

        List<AiCharacter> characters;

        if (search != null && !search.isBlank()) {
            characters = aiCharacterService.searchByName(search);
        } else if (type != null && !type.isBlank()) {
            characters = aiCharacterService.getByType(type);
        } else if (category != null && !category.isBlank()) {
            characters = aiCharacterService.getByCategory(category);
        } else {
            characters = aiCharacterService.getAllCharacters();
        }

        return ResponseEntity.ok(Map.of("code", 200, "data", characters));
    }

    // 根据ID获取角色详情
    @GetMapping("/{id}")
    public ResponseEntity<?> getCharacter(@PathVariable String id) {
        return aiCharacterService.getById(id)
                .map(character -> ResponseEntity.ok(Map.of("code", 200, "data", character)))
                .orElse(ResponseEntity.notFound().build());
    }

    // 获取角色技能
    @GetMapping("/{id}/abilities")
    public ResponseEntity<?> getCharacterAbilities(@PathVariable String id) {
        return aiCharacterService.getById(id)
                .map(character -> ResponseEntity.ok(Map.of(
                    "code", 200,
                    "data", aiCharacterService.getCharacterAbilities(character)
                )))
                .orElse(ResponseEntity.notFound().build());
    }

    // 创建角色（仅限用户角色）
    @PostMapping
    public ResponseEntity<?> createCharacter(
            @RequestBody AiCharacter character,
            Authentication auth) {
        try {
            String username = auth != null ? auth.getName() : "anonymous";
            AiCharacter created = aiCharacterService.createCharacter(character, username);
            return ResponseEntity.ok(Map.of("code", 200, "message", "创建成功", "data", created));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", e.getMessage()));
        }
    }

    // 更新角色
    @PutMapping("/{id}")
    public ResponseEntity<?> updateCharacter(
            @PathVariable String id,
            @RequestBody AiCharacter updates,
            Authentication auth) {
        try {
            boolean isAdmin = auth != null && auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            AiCharacter updated = aiCharacterService.updateCharacter(id, updates, isAdmin);
            return ResponseEntity.ok(Map.of("code", 200, "message", "更新成功", "data", updated));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", e.getMessage()));
        }
    }

    // 删除角色
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCharacter(
            @PathVariable String id,
            Authentication auth) {
        try {
            boolean isAdmin = auth != null && auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            aiCharacterService.deleteCharacter(id, isAdmin);
            return ResponseEntity.ok(Map.of("code", 200, "message", "删除成功"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", e.getMessage()));
        }
    }

    // 生成召唤提示词（用于召唤角色到DND冒险）
    @PostMapping("/{id}/summon")
    public ResponseEntity<?> generateSummonPrompt(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, String> body) {
        try {
            AiCharacter character = aiCharacterService.getById(id)
                    .orElseThrow(() -> new RuntimeException("角色不存在"));
            String summonScene = body != null ? body.get("scene") : null;
            String prompt = aiCharacterService.generateSummonPrompt(character, summonScene);
            return ResponseEntity.ok(Map.of("code", 200, "data", Map.of(
                "characterId", character.getCharacterId(),
                "characterName", character.getName(),
                "systemPrompt", prompt,
                "characterType", character.getCharacterType()
            )));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", e.getMessage()));
        }
    }

    // 召唤角色到DND冒险会话（方案B：后端直接创建）
    @PostMapping("/{id}/summon-to-session")
    public ResponseEntity<?> summonToSession(
            @PathVariable String id,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        try {
            String username = auth != null ? auth.getName() : "anonymous";
            String sessionId = body.get("sessionId");
            String summonScene = body.get("scene");

            if (sessionId == null || sessionId.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("code", 400, "message", "请选择目标冒险"));
            }

            Map<String, Object> result = aiCharacterService.summonToDndSession(id, sessionId, summonScene, username);
            return ResponseEntity.ok(Map.of("code", 200, "message", "召唤成功！角色已添加到冒险中", "data", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", e.getMessage()));
        }
    }

    // 根据剧情阶段推荐角色
    @GetMapping("/recommend")
    public ResponseEntity<?> recommendCharacters(@RequestParam String phase) {
        try {
            List<AiCharacter> recommended = aiCharacterService.recommendByPhase(phase);
            return ResponseEntity.ok(Map.of("code", 200, "data", recommended));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", e.getMessage()));
        }
    }

    // ==================== AI角色库 ↔ DND角色 双向同步 ====================

    /**
     * 将AI角色库的角色同步到所有召唤的DND角色
     * 查找所有与该AI角色同名的DND角色并更新它们
     */
    @PostMapping("/{id}/sync-to-dnd")
    public ResponseEntity<?> syncToDndCharacters(@PathVariable String id) {
        try {
            Map<String, Object> result = aiCharacterService.syncToDndCharacters(id);
            return ResponseEntity.ok(Map.of("code", 200, "message", result.get("message"), "data", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", e.getMessage()));
        }
    }
}

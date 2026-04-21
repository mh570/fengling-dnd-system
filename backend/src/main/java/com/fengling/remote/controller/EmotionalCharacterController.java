package com.fengling.remote.controller;

import com.fengling.remote.entity.CharacterRelation;
import com.fengling.remote.entity.DndCharacter;
import com.fengling.remote.entity.EmotionalCharacter;
import com.fengling.remote.service.EmotionalCharacterService;
import com.fengling.remote.service.EmotionalToDndConverter;
import com.fengling.remote.service.ImpressionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 情感角色管理 API
 */
@RestController
@RequestMapping("/api/emotional")
@RequiredArgsConstructor
public class EmotionalCharacterController {

    private final EmotionalCharacterService emotionalCharacterService;
    private final EmotionalToDndConverter emotionalToDndConverter;

    /** ========== 角色管理 ========== */

    /** 获取可用角色列表 */
    @GetMapping("/characters")
    public ResponseEntity<ApiResult<List<EmotionalCharacter>>> getCharacters(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword) {
        String username = user != null ? user.getUsername() : "anonymous";
        List<EmotionalCharacter> characters;
        if (keyword != null && !keyword.isBlank()) {
            characters = emotionalCharacterService.searchCharacters(keyword, username);
        } else {
            characters = emotionalCharacterService.getCharactersByCategory(category, username);
        }
        return ResponseEntity.ok(ApiResult.success(characters));
    }

    /** 获取单个角色 */
    @GetMapping("/characters/{id}")
    public ResponseEntity<ApiResult<EmotionalCharacter>> getCharacter(
            @PathVariable String id) {
        return emotionalCharacterService.getCharacter(id)
                .map(c -> ResponseEntity.ok(ApiResult.success(c)))
                .orElse(ResponseEntity.notFound().build());
    }

    /** 创建角色 */
    @PostMapping("/characters")
    public ResponseEntity<ApiResult<EmotionalCharacter>> createCharacter(
            @AuthenticationPrincipal UserDetails user,
            @RequestBody EmotionalCharacter character) {
        try {
            String username = user != null ? user.getUsername() : "anonymous";
            EmotionalCharacter created = emotionalCharacterService.createCharacter(character, username);
            return ResponseEntity.ok(ApiResult.success(created));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResult.error(e.getMessage()));
        }
    }

    /** 更新角色 */
    @PutMapping("/characters/{id}")
    public ResponseEntity<ApiResult<EmotionalCharacter>> updateCharacter(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String id,
            @RequestBody EmotionalCharacter updates) {
        try {
            String username = user != null ? user.getUsername() : "anonymous";
            EmotionalCharacter updated = emotionalCharacterService.updateCharacter(id, updates, username);
            return ResponseEntity.ok(ApiResult.success(updated));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResult.error(e.getMessage()));
        }
    }

    /** 删除角色 */
    @DeleteMapping("/characters/{id}")
    public ResponseEntity<ApiResult<Void>> deleteCharacter(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String id) {
        try {
            String username = user != null ? user.getUsername() : "anonymous";
            emotionalCharacterService.deleteCharacter(id, username);
            return ResponseEntity.ok(ApiResult.success(null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResult.error(e.getMessage()));
        }
    }

    /** ========== SD头像生成 ========== */

    /** 生成角色头像 */
    @PostMapping("/characters/{id}/generate-avatar")
    public ResponseEntity<ApiResult<Map<String, String>>> generateAvatar(
            @PathVariable String id) {
        try {
            EmotionalCharacter character = emotionalCharacterService.getCharacter(id)
                    .orElseThrow(() -> new RuntimeException("角色不存在"));
            String avatar = emotionalCharacterService.generateAvatar(character);
            // 保存头像
            character.setAvatar(avatar);
            emotionalCharacterService.updateCharacter(id, character, character.getCreatedBy());
            return ResponseEntity.ok(ApiResult.success(Map.of("avatar", avatar)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResult.error(e.getMessage()));
        }
    }

    /** ========== 关系管理 ========== */

    /** 获取用户的所有关系 */
    @GetMapping("/relations")
    public ResponseEntity<ApiResult<List<CharacterRelation>>> getRelations(Principal principal) {
        if (principal == null) {
            return ResponseEntity.ok(ApiResult.success(List.of()));
        }
        List<CharacterRelation> relations = emotionalCharacterService.getUserRelations(principal.getName());
        return ResponseEntity.ok(ApiResult.success(relations));
    }

    /** 获取与特定角色的关系 */
    @GetMapping("/relations/{characterId}")
    public ResponseEntity<ApiResult<CharacterRelation>> getRelation(Principal principal,
            @PathVariable String characterId) {
        if (principal == null) {
            return ResponseEntity.status(401).body(ApiResult.error("请先登录"));
        }
        CharacterRelation relation = emotionalCharacterService.getOrCreateRelation(principal.getName(), characterId);
        return ResponseEntity.ok(ApiResult.success(relation));
    }

    /** 更新关系 */
    @PutMapping("/relations/{id}")
    public ResponseEntity<ApiResult<Void>> updateRelation(
            @PathVariable String id,
            @RequestBody Map<String, Object> updates) {
        try {
            Integer intimacy = updates.containsKey("intimacy") ? ((Number) updates.get("intimacy")).intValue() : null;
            Integer trust = updates.containsKey("trust") ? ((Number) updates.get("trust")).intValue() : null;
            String memory = (String) updates.get("memory");
            emotionalCharacterService.updateRelation(id, intimacy, trust, memory);
            return ResponseEntity.ok(ApiResult.success(null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResult.error(e.getMessage()));
        }
    }

    /** 记录互动 */
    @PostMapping("/relations/{characterId}/interact")
    public ResponseEntity<ApiResult<Void>> recordInteraction(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String characterId) {
        emotionalCharacterService.recordInteraction(user.getUsername(), characterId);
        return ResponseEntity.ok(ApiResult.success(null));
    }

    /** ========== 表白升级 ========== */

    /**
     * 表白升级为恋人
     * @param characterId 角色ID
     * @param forceUpgrade 是否强制升级（触发魅力检定）
     */
    @PostMapping("/relations/{characterId}/propose")
    public ResponseEntity<ApiResult<Map<String, Object>>> propose(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String characterId,
            @RequestParam(defaultValue = "false") boolean forceUpgrade) {
        try {
            Map<String, Object> result = emotionalCharacterService.handleProposal(
                    user.getUsername(), characterId, forceUpgrade);
            return ResponseEntity.ok(ApiResult.success(result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResult.error(e.getMessage()));
        }
    }

    /**
     * 获取表白提示（根据当前印象值显示是否可以表白）
     */
    @GetMapping("/relations/{characterId}/proposal-hint")
    public ResponseEntity<ApiResult<Map<String, Object>>> getProposalHint(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String characterId) {
        try {
            String username = user != null ? user.getUsername() : "anonymous";
            CharacterRelation relation = emotionalCharacterService.getOrCreateRelation(
                    username, characterId);
            EmotionalCharacter character = emotionalCharacterService.getCharacter(characterId)
                    .orElseThrow(() -> new RuntimeException("角色不存在"));

            int impression = relation.getImpression() != null ? relation.getImpression() : 0;
            String relationType = relation.getRelationType();

            Map<String, Object> hint = new HashMap<>();
            hint.put("relationType", relationType);
            hint.put("loverStatus", relation.getLoverStatus());
            hint.put("impression", impression);
            hint.put("requiredImpression", ImpressionService.PROMOTE_THRESHOLD);
            hint.put("canPropose", impression >= ImpressionService.PROMOTE_THRESHOLD && !"LOVER".equals(relationType));
            hint.put("canForcePropose", impression < 0 && !"LOVER".equals(relationType));
            hint.put("isAlreadyLover", "LOVER".equals(relationType));

            // 生成提示文字
            if ("LOVER".equals(relationType)) {
                hint.put("hintMessage", "你们已经是恋人关系了~");
                hint.put("hintType", "lover");
            } else if (impression >= ImpressionService.PROMOTE_THRESHOLD) {
                hint.put("hintMessage", "她对你印象很好，可以尝试表白~");
                hint.put("hintType", "can_propose");
            } else if (impression >= 0) {
                int needed = ImpressionService.PROMOTE_THRESHOLD - impression;
                hint.put("hintMessage", String.format("再努力一下，还需要 %d 点印象值...", needed));
                hint.put("hintType", "need_more");
            } else {
                hint.put("hintMessage", "她对你的印象不太好...（强制表白会触发魅力检定）");
                hint.put("hintType", "negative");
            }

            return ResponseEntity.ok(ApiResult.success(hint));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResult.error(e.getMessage()));
        }
    }

    /** ========== 对话上下文 ========== */

    /** 获取角色系统提示词 */
    @GetMapping("/characters/{id}/system-prompt")
    public ResponseEntity<ApiResult<Map<String, Object>>> getSystemPrompt(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String id) {
        try {
            String username = user != null ? user.getUsername() : "anonymous";
            EmotionalCharacter character = emotionalCharacterService.getCharacter(id)
                    .orElseThrow(() -> new RuntimeException("角色不存在"));
            CharacterRelation relation = emotionalCharacterService.getOrCreateRelation(username, id);
            String systemPrompt = emotionalCharacterService.buildSystemPrompt(character, relation);
            String greeting = character.getGreetingMessage();
            return ResponseEntity.ok(ApiResult.success(Map.of(
                    "systemPrompt", systemPrompt,
                    "greeting", greeting != null ? greeting : "你好~"
            )));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResult.error(e.getMessage()));
        }
    }

    /** ========== DND召唤 ========== */

    /**
     * 召唤情感角色到DND冒险
     * 将情感角色转换为DND NPC并加入冒险会话
     */
    @PostMapping("/characters/{id}/summon-to-dnd")
    public ResponseEntity<ApiResult<Map<String, Object>>> summonToDnd(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String id,
            @RequestParam String sessionId,
            @RequestParam(required = false) String summonScene) {
        try {
            // 获取情感角色
            EmotionalCharacter emoChar = emotionalCharacterService.getCharacter(id)
                    .orElseThrow(() -> new RuntimeException("情感角色不存在"));

            // 转换为DND角色
            DndCharacter dndChar = emotionalToDndConverter.convert(emoChar, sessionId);

            // 生成入场剧情
            String entranceStory = emotionalToDndConverter.generateEntranceStory(dndChar, summonScene);

            return ResponseEntity.ok(ApiResult.success(Map.of(
                    "dndCharacter", dndChar,
                    "entranceStory", entranceStory
            )));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResult.error(e.getMessage()));
        }
    }

    /** ========== 管理员接口 ========== */

    /** 初始化预设角色 */
    @PostMapping("/admin/init-presets")
    public ResponseEntity<ApiResult<Void>> initPresets() {
        emotionalCharacterService.initPresetCharacters();
        return ResponseEntity.ok(ApiResult.success(null));
    }

    // ========== 内部类 ==========

    public static class ApiResult<T> {
        private boolean success;
        private T data;
        private String message;

        public static <T> ApiResult<T> success(T data) {
            ApiResult<T> r = new ApiResult<>();
            r.success = true;
            r.data = data;
            return r;
        }

        public static <T> ApiResult<T> error(String message) {
            ApiResult<T> r = new ApiResult<>();
            r.success = false;
            r.message = message;
            return r;
        }

        // getters and setters
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public T getData() { return data; }
        public void setData(T data) { this.data = data; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}

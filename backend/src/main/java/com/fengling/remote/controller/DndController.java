package com.fengling.remote.controller;

import com.fengling.remote.entity.ApiResponse;
import com.fengling.remote.entity.DndCharacter;
import com.fengling.remote.entity.DndCombat;
import com.fengling.remote.entity.DndCondition;
import com.fengling.remote.entity.DndMap;
import com.fengling.remote.entity.DndRoll;
import com.fengling.remote.entity.DndSession;
import com.fengling.remote.entity.DndToken;
import com.fengling.remote.entity.GameTime;
import com.fengling.remote.service.DndCombatService;
import com.fengling.remote.service.DndConditionService;
import com.fengling.remote.service.DndItemService;
import com.fengling.remote.service.DndRollService;
import com.fengling.remote.service.DndService;
import com.fengling.remote.service.GameTimeService;
import com.fengling.remote.service.SseSessionManager;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/dnd")
@RequiredArgsConstructor
public class DndController {

    private final DndService dndService;
    private final DndRollService dndRollService;
    private final DndConditionService dndConditionService;
    private final DndCombatService dndCombatService;
    private final DndItemService dndItemService;
    private final SseSessionManager sseSessionManager;
    private final GameTimeService gameTimeService;

    // ==================== 会话管理 ====================

    @PostMapping("/sessions")
    public ApiResponse<?> createSession(@RequestBody CreateSessionRequest request, Authentication auth) {
        String username = auth.getName();
        DndSession session = dndService.createSession(
                request.getTitle(), request.getDmCharacterId(), request.getPlayerCharacterId(), request.getWorldSetting(), username);
        return ApiResponse.success(session);
    }

    @GetMapping("/sessions")
    public ApiResponse<?> getSessions(Authentication auth) {
        return ApiResponse.success(dndService.getSessions(auth.getName()));
    }

    @GetMapping("/sessions/{sessionId}")
    public ApiResponse<?> getSession(@PathVariable String sessionId) {
        return ApiResponse.success(dndService.getSessionById(sessionId));
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public ApiResponse<?> getSessionMessages(@PathVariable String sessionId) {
        return ApiResponse.success(dndService.getSessionMessages(sessionId));
    }

    @PutMapping("/sessions/{sessionId}")
    public ApiResponse<?> updateSession(@PathVariable String sessionId, @RequestBody UpdateSessionRequest request) {
        dndService.updateSession(sessionId, request.getTitle(), request.getStatus(), request.getWorldSetting());
        return ApiResponse.success("会话已更新");
    }

    @DeleteMapping("/sessions/{sessionId}")
    public ApiResponse<?> deleteSession(@PathVariable String sessionId) {
        dndService.deleteSession(sessionId);
        return ApiResponse.success("会话已删除");
    }

    /**
     * 注册SSE连接（用于接收状态变化等系统通知）
     */
    @GetMapping(value = "/sessions/{sessionId}/subscribe", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeSession(@PathVariable String sessionId) {
        return sseSessionManager.register(sessionId);
    }

    /**
     * 注销SSE连接
     */
    @DeleteMapping("/sessions/{sessionId}/subscribe")
    public ApiResponse<?> unsubscribeSession(@PathVariable String sessionId) {
        sseSessionManager.unregister(sessionId);
        return ApiResponse.success("已断开订阅");
    }

    // ==================== 角色管理 ====================
    // ⚠️ 注意：此模块的 /characters 接口为【内部接口】，不推荐前端直接调用
    // 创建角色的真正入口是 /api/ai-characters

    /**
     * @deprecated 此接口为内部同步接口，推荐使用 POST /api/ai-characters 创建角色
     */
    @Deprecated
    @PostMapping("/characters")
    public ApiResponse<?> createCharacter(@RequestBody DndCharacter character, Authentication auth) {
        // 处理 characterType -> type 的映射（前端使用 characterType）
        String charType = character.getType();
        if ((charType == null || charType.isBlank()) && character.getCharacterType() != null) {
            charType = character.getCharacterType();
        }
        if (charType == null || charType.isBlank()) {
            return ApiResponse.error("角色类型不能为空");
        }
        character.setType(charType);
        character.setCreatedBy(auth.getName());
        // 确保 sessionId 被正确设置（用于 AI 对话时检索角色）
        if (character.getSessionId() == null || character.getSessionId().isBlank()) {
            // 如果前端没有传 sessionId，从 URL 参数或其他方式获取
            // 这里暂时不处理，前端应该在创建时传递 sessionId
        }
        return ApiResponse.success(dndService.createCharacter(character));
    }

    /**
     * @deprecated 推荐使用 GET /api/ai-characters 获取角色列表
     */
    @Deprecated
    @GetMapping("/characters")
    public ApiResponse<?> getCharacters(Authentication auth) {
        return ApiResponse.success(dndService.getCharacters(auth.getName()));
    }

    /**
     * @deprecated 推荐使用 GET /api/ai-characters/{id} 获取角色详情
     */
    @Deprecated
    @GetMapping("/characters/{type}")
    public ApiResponse<?> getCharactersByType(@PathVariable String type, Authentication auth) {
        return ApiResponse.success(dndService.getCharactersByType(type, auth.getName()));
    }

    /**
     * @deprecated 推荐使用 GET /api/ai-characters/{id} 获取角色详情
     */
    @Deprecated
    @GetMapping("/characters/detail/{characterId}")
    public ApiResponse<?> getCharacterDetail(@PathVariable String characterId) {
        return ApiResponse.success(dndService.getCharacterDetail(characterId));
    }

    /**
     * @deprecated 推荐使用 PUT /api/ai-characters/{id} 更新角色
     */
    @Deprecated
    @PutMapping("/characters/{characterId}")
    public ApiResponse<?> updateCharacter(@PathVariable String characterId, @RequestBody DndCharacter character) {
        return ApiResponse.success(dndService.updateCharacter(characterId, character));
    }

    /**
     * @deprecated 推荐使用 DELETE /api/ai-characters/{id} 删除角色
     */
    @Deprecated
    @DeleteMapping("/characters/{characterId}")
    public ApiResponse<?> deleteCharacter(@PathVariable String characterId) {
        dndService.deleteCharacter(characterId);
        return ApiResponse.success("角色已删除");
    }

    // ==================== 对话接口 ====================

    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@RequestBody PlayerMessageRequest request, Authentication auth) {
        String username = auth != null ? auth.getName() : "anonymous";
        return dndService.streamPlayerMessage(request.getSessionId(), request.getMessage(), username);
    }

    @PostMapping(value = "/chat/npc", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatWithNpc(@RequestBody NpcMessageRequest request, Authentication auth) {
        String username = auth != null ? auth.getName() : "anonymous";
        return dndService.streamNpcInteraction(request.getSessionId(), request.getNpcCharacterId(), request.getMessage(), username);
    }

    /**
     * 获取 AI 感知的游戏状态快照
     * 包含角色卡、战斗、骰子历史、状态效果等信息
     */
    @GetMapping("/game-state/{sessionId}")
    public ApiResponse<?> getGameState(@PathVariable String sessionId) {
        try {
            String gameState = dndService.getGameStateSnapshot(sessionId);
            return ApiResponse.success(Map.of("gameState", gameState));
        } catch (Exception e) {
            return ApiResponse.error("获取游戏状态失败: " + e.getMessage());
        }
    }

    // ==================== 地图管理 ====================

    @GetMapping("/maps/session/{sessionId}")
    public ApiResponse<?> getMaps(@PathVariable String sessionId) {
        return ApiResponse.success(dndService.getMapsBySessionId(sessionId));
    }

    @PostMapping("/maps")
    public ApiResponse<?> createMap(@RequestBody CreateMapRequest request, Authentication auth) {
        DndMap map = dndService.createMap(
                request.getSessionId(), request.getName(), request.getImageUrl(),
                request.getWidth(), request.getHeight(), request.getGridSize());
        return ApiResponse.success(map);
    }

    @PutMapping("/maps/{mapId}")
    public ApiResponse<?> updateMap(@PathVariable String mapId, @RequestBody UpdateMapRequest request, Authentication auth) {
        DndMap map = dndService.updateMap(mapId, request.getName(), request.getImageUrl(),
                request.getWidth(), request.getHeight(), request.getGridSize(), request.getIsActive());
        return ApiResponse.success(map);
    }

    @DeleteMapping("/maps/{mapId}")
    public ApiResponse<?> deleteMap(@PathVariable String mapId, Authentication auth) {
        dndService.deleteMap(mapId);
        return ApiResponse.success("地图已删除");
    }

    @PutMapping("/maps/{mapId}/activate")
    public ApiResponse<?> activateMap(@PathVariable String mapId, Authentication auth) {
        dndService.setActiveMap(mapId);
        return ApiResponse.success("地图已激活");
    }

    /**
     * AI生成地图
     */
    @PostMapping("/maps/generate")
    public ApiResponse<?> generateMap(@RequestBody GenerateMapRequest request, Authentication auth) {
        try {
            DndMap map = dndService.generateMap(request.getSessionId(), request.getPrompt());
            return ApiResponse.success(map);
        } catch (Exception e) {
            return ApiResponse.error("地图生成失败: " + e.getMessage());
        }
    }

    // ==================== Token管理 ====================

    @GetMapping("/tokens/map/{mapId}")
    public ApiResponse<?> getTokens(@PathVariable String mapId) {
        return ApiResponse.success(dndService.getTokensByMapId(mapId));
    }

    @PostMapping("/tokens")
    public ApiResponse<?> createToken(@RequestBody CreateTokenRequest request, Authentication auth) {
        DndToken token = dndService.createToken(
                request.getMapId(), request.getCharacterId(), request.getName(), request.getImageUrl(),
                request.getX(), request.getY(), request.getSize(), request.getColor(), request.getIsNpc());
        return ApiResponse.success(token);
    }

    @PutMapping("/tokens/{tokenId}")
    public ApiResponse<?> updateToken(@PathVariable String tokenId, @RequestBody UpdateTokenRequest request, Authentication auth) {
        DndToken token = dndService.updateToken(tokenId, request.getX(), request.getY(),
                request.getSize(), request.getColor(), request.getVisible(), request.getHp(), request.getMaxHp());
        return ApiResponse.success(token);
    }

    @DeleteMapping("/tokens/{tokenId}")
    public ApiResponse<?> deleteToken(@PathVariable String tokenId, Authentication auth) {
        dndService.deleteToken(tokenId);
        return ApiResponse.success("Token已删除");
    }

    // ==================== AI建议生成 ====================

    /**
     * 根据当前情境生成AI建议选项
     */
    @PostMapping("/sessions/{sessionId}/suggestions")
    public ApiResponse<?> generateSuggestions(
            @PathVariable String sessionId,
            @RequestBody SuggestionRequest request,
            Authentication auth) {
        try {
            List<Map<String, String>> suggestions = dndService.generateSuggestions(
                    sessionId, request.getType(), request.getContext(), request.getCharacterId());
            return ApiResponse.success(Map.of("suggestions", suggestions));
        } catch (Exception e) {
            log.error("生成AI建议失败", e);
            return ApiResponse.error("生成建议失败: " + e.getMessage());
        }
    }

    // ==================== 请求 DTO ====================

    @Data
    public static class CreateSessionRequest {
        private String title;
        private String dmCharacterId;
        private String playerCharacterId;
        private String worldSetting;
    }

    @Data
    public static class UpdateSessionRequest {
        private String title;
        private String status;
        private String worldSetting;
    }

    @Data
    public static class PlayerMessageRequest {
        private String sessionId;
        private String message;
    }

    @Data
    public static class NpcMessageRequest {
        private String sessionId;
        private String npcCharacterId;
        private String message;
    }

    @Data
    public static class CreateMapRequest {
        private String sessionId;
        private String name;
        private String imageUrl;
        private Integer width;
        private Integer height;
        private Integer gridSize;
    }

    @Data
    public static class UpdateMapRequest {
        private String name;
        private String imageUrl;
        private Integer width;
        private Integer height;
        private Integer gridSize;
        private Boolean isActive;
    }

    @Data
    public static class GenerateMapRequest {
        private String sessionId;
        private String prompt;
    }

    @Data
    public static class CreateTokenRequest {
        private String mapId;
        private String characterId;
        private String name;
        private String imageUrl;
        private Integer x;
        private Integer y;
        private Integer size;
        private String color;
        private Boolean isNpc;
    }

    @Data
    public static class UpdateTokenRequest {
        private Integer x;
        private Integer y;
        private Integer size;
        private String color;
        private Boolean visible;
        private Integer hp;
        private Integer maxHp;
    }

    @Data
    public static class SuggestionRequest {
        private String type;        // dice, attack, spell, item, move, perception
        private String context;     // 最近的消息上下文
        private String characterId; // 当前角色ID
    }

    // ==================== 骰子系统 ====================

    /**
     * 投掷骰子
     */
    @PostMapping("/roll")
    public ApiResponse<?> roll(@RequestBody RollRequest request, Authentication auth) {
        String username = auth.getName();
        try {
            DndRollService.RollResult result = dndRollService.roll(
                    request.getSessionId(),
                    request.getCharacterId(),
                    request.getCharacterName(),
                    username,
                    request.getExpression(),
                    request.getRollType(),
                    request.getDndAction()
            );
            
            // 保存骰子结果到消息流
            String actionName = request.getDndAction() != null && !request.getDndAction().isEmpty()
                    ? request.getDndAction()
                    : getDefaultRollTypeName(request.getRollType());
            dndService.saveRollResultMessage(
                    request.getSessionId(),
                    request.getCharacterName() != null ? request.getCharacterName() : username,
                    actionName,
                    request.getExpression(),
                    result.total,
                    result.details,
                    request.getDc() != null ? result.total >= request.getDc() : null
            );
            
            return ApiResponse.success(result);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(e.getMessage());
        }
    }
    
    private String getDefaultRollTypeName(String rollType) {
        if (rollType == null) return "骰子投掷";
        return switch (rollType.toUpperCase()) {
            case "ATTACK" -> "攻击投掷";
            case "DAMAGE" -> "伤害投掷";
            case "SAVE" -> "豁免投掷";
            case "CHECK" -> "属性检定";
            case "INITIATIVE" -> "先攻投掷";
            case "SKILL" -> "技能检定";
            default -> "骰子投掷";
        };
    }

    /**
     * 获取骰子历史
     */
    @GetMapping("/rolls/{sessionId}")
    public ApiResponse<?> getRollHistory(@PathVariable String sessionId,
                                        @RequestParam(defaultValue = "50") int limit) {
        return ApiResponse.success(dndRollService.getRollHistory(sessionId, limit));
    }

    /**
     * 批量快速投掷
     */
    @PostMapping("/roll/batch")
    public ApiResponse<?> batchRoll(@RequestBody BatchRollRequest request, Authentication auth) {
        String username = auth.getName();
        List<DndRollService.RollResult> results = new java.util.ArrayList<>();

        for (String expr : request.getExpressions()) {
            try {
                DndRollService.RollResult result = dndRollService.roll(
                        request.getSessionId(),
                        request.getCharacterId(),
                        request.getCharacterName(),
                        username,
                        expr,
                        request.getRollType(),
                        request.getDndAction()
                );
                results.add(result);
            } catch (IllegalArgumentException e) {
                results.add(new DndRollService.RollResult() {{
                    expression = expr;
                    total = 0;
                    details = "错误: " + e.getMessage();
                }});
            }
        }

        return ApiResponse.success(results);
    }

    @Data
    public static class RollRequest {
        private String sessionId;
        private String characterId;
        private String characterName;
        private String expression;
        private String rollType;  // ATTACK, DAMAGE, SAVE, CHECK, INITIATIVE, SKILL, OTHER
        private String dndAction;
        private Integer dc;  // 难度等级（可选），用于判断成功/失败
    }

    @Data
    public static class BatchRollRequest {
        private String sessionId;
        private String characterId;
        private String characterName;
        private List<String> expressions;
        private String rollType;
        private String dndAction;
    }

    // ==================== 条件状态系统 ====================

    /**
     * 添加状态效果
     */
    @PostMapping("/conditions")
    public ApiResponse<?> addCondition(@RequestBody AddConditionRequest request, Authentication auth) {
        DndCondition condition = dndConditionService.addCondition(
                request.getSessionId(),
                request.getCharacterId(),
                request.getCharacterName(),
                request.getConditionType(),
                request.getSourceName(),
                request.getSourceCharacterId(),
                request.getDurationRounds(),
                request.getLevel(),
                request.getDescription()
        );
        
        // 发送SSE系统通知
        sseSessionManager.sendConditionNotification(
                request.getSessionId(),
                request.getCharacterName(),
                "APPLY",
                request.getConditionType(),
                request.getDescription()
        );
        
        return ApiResponse.success(condition);
    }

    /**
     * 移除状态效果
     */
    @DeleteMapping("/conditions")
    public ApiResponse<?> removeCondition(@RequestBody RemoveConditionRequest request) {
        dndConditionService.removeCondition(request.getSessionId(), request.getCharacterId(), request.getConditionType());
        
        // 发送SSE系统通知
        if (request.getCharacterName() != null) {
            sseSessionManager.sendConditionNotification(
                    request.getSessionId(),
                    request.getCharacterName(),
                    "REMOVE",
                    request.getConditionType(),
                    null
            );
        }
        
        return ApiResponse.success("状态已移除");
    }

    /**
     * 获取角色状态列表
     */
    @GetMapping("/conditions/{sessionId}/{characterId}")
    public ApiResponse<?> getCharacterConditions(@PathVariable String sessionId, @PathVariable String characterId) {
        return ApiResponse.success(dndConditionService.getCharacterConditions(sessionId, characterId));
    }

    /**
     * 获取会话所有状态
     */
    @GetMapping("/conditions/{sessionId}")
    public ApiResponse<?> getSessionConditions(@PathVariable String sessionId) {
        return ApiResponse.success(dndConditionService.getSessionConditions(sessionId));
    }

    /**
     * 获取角色状态效果影响
     */
    @GetMapping("/conditions/{sessionId}/{characterId}/effects")
    public ApiResponse<?> getConditionEffects(@PathVariable String sessionId, @PathVariable String characterId) {
        return ApiResponse.success(dndConditionService.getConditionEffects(sessionId, characterId));
    }

    /**
     * 清除角色所有状态
     */
    @DeleteMapping("/conditions/{sessionId}/{characterId}/all")
    public ApiResponse<?> clearAllConditions(@PathVariable String sessionId, @PathVariable String characterId) {
        dndConditionService.clearAllConditions(sessionId, characterId);
        return ApiResponse.success("所有状态已清除");
    }

    /**
     * 批量应用状态
     */
    @PostMapping("/conditions/batch")
    public ApiResponse<?> batchApplyConditions(@RequestBody BatchConditionRequest request) {
        dndConditionService.applyConditions(
                request.getSessionId(),
                request.getCharacterId(),
                request.getCharacterName(),
                request.getConditions()
        );
        return ApiResponse.success("状态已应用");
    }

    @Data
    public static class AddConditionRequest {
        private String sessionId;
        private String characterId;
        private String characterName;
        private String conditionType;
        private String sourceName;
        private String sourceCharacterId;
        private Integer durationRounds;
        private Integer level;
        private String description;
    }

    @Data
    public static class RemoveConditionRequest {
        private String sessionId;
        private String characterId;
        private String characterName;  // 用于通知显示
        private String conditionType;
    }

    @Data
    public static class BatchConditionRequest {
        private String sessionId;
        private String characterId;
        private String characterName;
        private List<DndConditionService.ApplyConditionRequest> conditions;
    }

    // ==================== 战斗流程系统 ====================

    /**
     * 开始战斗
     */
    @PostMapping("/combat/start")
    public ApiResponse<?> startCombat(@RequestBody StartCombatRequest request, Authentication auth) {
        try {
            DndCombat combat = dndCombatService.startCombat(
                    request.getSessionId(),
                    request.getCombatName(),
                    auth.getName(),
                    request.getParticipantIds(),
                    request.getCombatType(),
                    request.getDescription()
            );
            return ApiResponse.success(combat);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 获取当前战斗
     */
    @GetMapping("/combat/{sessionId}")
    public ApiResponse<?> getActiveCombat(@PathVariable String sessionId) {
        return dndCombatService.getActiveCombat(sessionId)
                .map(ApiResponse::success)
                .orElse(ApiResponse.success(null));
    }

    /**
     * 下一回合
     */
    @PostMapping("/combat/{sessionId}/next-turn")
    public ApiResponse<?> nextTurn(@PathVariable String sessionId) {
        try {
            DndCombat combat = dndCombatService.nextTurn(sessionId);
            return ApiResponse.success(combat);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 跳过当前回合
     */
    @PostMapping("/combat/{sessionId}/skip-turn")
    public ApiResponse<?> skipTurn(@PathVariable String sessionId) {
        try {
            DndCombat combat = dndCombatService.skipTurn(sessionId);
            return ApiResponse.success(combat);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 更新角色HP
     */
    @PostMapping("/combat/{sessionId}/hp")
    public ApiResponse<?> updateHp(@PathVariable String sessionId, @RequestBody UpdateHpRequest request) {
        try {
            DndCombat combat = dndCombatService.updateHp(sessionId, request.getCharacterId(), request.getHpChange());
            return ApiResponse.success(combat);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 治疗角色
     */
    @PostMapping("/combat/{sessionId}/heal")
    public ApiResponse<?> healCharacter(@PathVariable String sessionId, @RequestBody HealRequest request) {
        try {
            DndCombat combat = dndCombatService.healCharacter(sessionId, request.getCharacterId(), request.getHealing());
            return ApiResponse.success(combat);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 标记角色被击败
     */
    @PostMapping("/combat/{sessionId}/defeat")
    public ApiResponse<?> defeatCharacter(@PathVariable String sessionId, @RequestBody DefeatRequest request) {
        try {
            DndCombat combat = dndCombatService.defeatCharacter(sessionId, request.getCharacterId());
            return ApiResponse.success(combat);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 暂停战斗
     */
    @PostMapping("/combat/{sessionId}/pause")
    public ApiResponse<?> pauseCombat(@PathVariable String sessionId) {
        try {
            DndCombat combat = dndCombatService.pauseCombat(sessionId);
            return ApiResponse.success(combat);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 继续战斗
     */
    @PostMapping("/combat/{sessionId}/resume")
    public ApiResponse<?> resumeCombat(@PathVariable String sessionId) {
        try {
            DndCombat combat = dndCombatService.resumeCombat(sessionId);
            return ApiResponse.success(combat);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 结束战斗
     */
    @PostMapping("/combat/{sessionId}/end")
    public ApiResponse<?> endCombat(@PathVariable String sessionId) {
        try {
            DndCombat combat = dndCombatService.endCombat(sessionId);
            return ApiResponse.success(combat);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 添加战斗参与者
     */
    @PostMapping("/combat/{sessionId}/add-participant")
    public ApiResponse<?> addParticipant(@PathVariable String sessionId, @RequestBody AddParticipantRequest request) {
        try {
            DndCombat combat = dndCombatService.addParticipant(sessionId, request.getCharacterId());
            return ApiResponse.success(combat);
        } catch (Exception e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /**
     * 获取战斗统计
     */
    @GetMapping("/combat/{sessionId}/stats")
    public ApiResponse<?> getCombatStats(@PathVariable String sessionId) {
        return ApiResponse.success(dndCombatService.getCombatStats(sessionId));
    }

    @Data
    public static class StartCombatRequest {
        private String sessionId;
        private String combatName;
        private List<String> participantIds;
        private String combatType;
        private String description;
    }

    @Data
    public static class UpdateHpRequest {
        private String characterId;
        private Integer hpChange;
    }

    @Data
    public static class HealRequest {
        private String characterId;
        private Integer healing;
    }

    @Data
    public static class DefeatRequest {
        private String characterId;
    }

    @Data
    public static class AddParticipantRequest {
        private String characterId;
    }

    // ==================== 物品系统 ====================

    /**
     * 获取所有物品
     */
    @GetMapping("/items")
    public ApiResponse<?> getAllItems() {
        return ApiResponse.success(dndItemService.getAllItems());
    }

    /**
     * 按类型获取物品
     */
    @GetMapping("/items/type/{type}")
    public ApiResponse<?> getItemsByType(@PathVariable String type) {
        return ApiResponse.success(dndItemService.getItemsByType(type));
    }

    /**
     * 搜索物品
     */
    @GetMapping("/items/search")
    public ApiResponse<?> searchItems(@RequestParam String keyword) {
        return ApiResponse.success(dndItemService.searchItems(keyword));
    }

    /**
     * 获取物品详情
     */
    @GetMapping("/items/{itemId}")
    public ApiResponse<?> getItem(@PathVariable String itemId) {
        return ApiResponse.success(dndItemService.getItem(itemId));
    }

    /**
     * 获取角色背包
     */
    @GetMapping("/backpack/{characterId}")
    public ApiResponse<?> getBackpack(@PathVariable String characterId) {
        return ApiResponse.success(dndItemService.getCharacterBackpack(characterId));
    }

    /**
     * 获取角色装备
     */
    @GetMapping("/backpack/{characterId}/equipped")
    public ApiResponse<?> getEquippedItems(@PathVariable String characterId) {
        return ApiResponse.success(dndItemService.getCharacterEquippedItems(characterId));
    }

    /**
     * 添加物品到背包
     */
    @PostMapping("/backpack/{characterId}/items")
    public ApiResponse<?> addToBackpack(@PathVariable String characterId, @RequestBody AddItemRequest request) {
        return ApiResponse.success(dndItemService.addItemToBackpack(characterId, request.getItemId(), request.getQuantity()));
    }

    /**
     * 从背包移除物品
     */
    @DeleteMapping("/backpack/{characterId}/items/{itemId}")
    public ApiResponse<?> removeFromBackpack(@PathVariable String characterId, @PathVariable String itemId,
                                              @RequestParam(defaultValue = "1") int quantity) {
        return ApiResponse.success(dndItemService.removeItemFromBackpack(characterId, itemId, quantity));
    }

    /**
     * 装备物品
     */
    @PostMapping("/backpack/{characterId}/equip/{itemId}")
    public ApiResponse<?> equipItem(@PathVariable String characterId, @PathVariable String itemId,
                                      @RequestBody(required = false) EquipItemRequest request) {
        String slot = request != null ? request.getSlot() : null;
        return ApiResponse.success(dndItemService.equipItem(characterId, itemId, slot));
    }

    /**
     * 卸下装备
     */
    @PostMapping("/backpack/{characterId}/unequip/{itemId}")
    public ApiResponse<?> unequipItem(@PathVariable String characterId, @PathVariable String itemId) {
        return ApiResponse.success(dndItemService.unequipItem(characterId, itemId));
    }

    /**
     * 同调物品
     */
    @PostMapping("/backpack/{characterId}/attune/{itemId}")
    public ApiResponse<?> attuneItem(@PathVariable String characterId, @PathVariable String itemId) {
        return ApiResponse.success(dndItemService.attuneItem(characterId, itemId));
    }

    /**
     * 计算负重
     */
    @GetMapping("/backpack/{characterId}/encumbrance")
    public ApiResponse<?> getEncumbrance(@PathVariable String characterId) {
        return ApiResponse.success(dndItemService.calculateEncumbrance(characterId));
    }

    @Data
    public static class AddItemRequest {
        private String itemId;
        private Integer quantity;
    }

    @Data
    public static class EquipItemRequest {
        private String slot;
    }

    // ==================== 游戏时间系统 ====================

    /**
     * 获取会话当前游戏时间
     */
    @GetMapping("/game-time/{sessionId}")
    public ApiResponse<?> getGameTime(@PathVariable String sessionId) {
        GameTime gameTime = dndService.getOrCreateGameTime(sessionId);
        return ApiResponse.success(Map.of(
            "year", gameTime.getGameYear(),
            "month", gameTime.getGameMonth(),
            "day", gameTime.getGameDay(),
            "hour", gameTime.getGameHour(),
            "minute", gameTime.getGameMinute(),
            "second", 0,
            "timePeriod", gameTime.getTimePeriod(),
            "timePeriodChinese", gameTime.getTimePeriodChinese(),
            "formattedTime", gameTime.getFormattedTime(),
            "isNightTime", gameTime.isNightTime()
        ));
    }

    /**
     * 推进游戏时间（分钟）
     */
    @PostMapping("/game-time/{sessionId}/advance")
    public ApiResponse<?> advanceGameTime(@PathVariable String sessionId, @RequestBody AdvanceTimeRequest request) {
        GameTime gameTime = dndService.advanceGameTime(sessionId, request.getMinutes());
        return ApiResponse.success(Map.of(
            "year", gameTime.getGameYear(),
            "month", gameTime.getGameMonth(),
            "day", gameTime.getGameDay(),
            "hour", gameTime.getGameHour(),
            "minute", gameTime.getGameMinute(),
            "timePeriod", gameTime.getTimePeriod(),
            "timePeriodChinese", gameTime.getTimePeriodChinese(),
            "formattedTime", gameTime.getFormattedTime()
        ));
    }

    @Data
    public static class AdvanceTimeRequest {
        private Integer minutes;
    }

    // ==================== 冒险页面专用API ====================

    /**
     * 获取会话主角信息
     */
    @GetMapping("/sessions/{sessionId}/protagonist")
    public ApiResponse<?> getSessionProtagonist(@PathVariable String sessionId, Authentication auth) {
        try {
            String username = auth != null ? auth.getName() : "anonymous";
            DndCharacter protagonist = dndService.getSessionProtagonist(sessionId, username);
            return ApiResponse.success(protagonist);
        } catch (Exception e) {
            log.error("获取主角信息失败", e);
            return ApiResponse.error("获取主角信息失败: " + e.getMessage());
        }
    }

    /**
     * 发送玩家消息（非流式，返回AI回复和建议）
     */
    @PostMapping("/sessions/{sessionId}/messages")
    public ApiResponse<?> sendMessage(
            @PathVariable String sessionId,
            @RequestBody SendMessageRequest request,
            Authentication auth) {
        try {
            Map<String, Object> result = dndService.sendPlayerMessage(
                    sessionId, request.getContent(), auth.getName());
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("发送消息失败", e);
            return ApiResponse.error("发送消息失败: " + e.getMessage());
        }
    }

    /**
     * 获取会话战斗信息
     */
    @GetMapping("/sessions/{sessionId}/combat-info")
    public ApiResponse<?> getSessionCombatInfo(@PathVariable String sessionId) {
        try {
            Map<String, Object> combatInfo = dndService.getSessionCombatInfo(sessionId);
            return ApiResponse.success(combatInfo);
        } catch (Exception e) {
            log.error("获取战斗信息失败", e);
            return ApiResponse.error("获取战斗信息失败: " + e.getMessage());
        }
    }

    /**
     * 获取会话所有状态效果
     */
    @GetMapping("/sessions/{sessionId}/conditions")
    public ApiResponse<?> getSessionConditionsForAdventure(@PathVariable String sessionId) {
        try {
            List<Map<String, Object>> conditions = dndService.getSessionConditionsForAdventure(sessionId);
            return ApiResponse.success(conditions);
        } catch (Exception e) {
            log.error("获取状态效果失败", e);
            return ApiResponse.error("获取状态效果失败: " + e.getMessage());
        }
    }

    /**
     * 获取当前激活地图
     */
    @GetMapping("/sessions/{sessionId}/map")
    public ApiResponse<?> getSessionActiveMap(@PathVariable String sessionId) {
        try {
            Map<String, Object> mapData = dndService.getSessionActiveMap(sessionId);
            return ApiResponse.success(mapData);
        } catch (Exception e) {
            log.error("获取地图信息失败", e);
            return ApiResponse.error("获取地图信息失败: " + e.getMessage());
        }
    }

    // ==================== 恋人系统API ====================

    /**
     * 处理玩家对恋人请求的响应
     */
    @PostMapping("/sessions/{sessionId}/lover-response")
    public ApiResponse<?> handleLoverResponse(
            @PathVariable String sessionId,
            @RequestBody LoverResponseRequest request,
            Authentication auth) {
        try {
            Map<String, Object> result = dndService.handleLoverResponse(
                    sessionId,
                    request.isAccept(),
                    request.getNpcId(),
                    request.getMethod(),
                    auth.getName()
            );
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("处理恋人响应失败", e);
            return ApiResponse.error("处理失败: " + e.getMessage());
        }
    }

    /**
     * 处理待处理操作（接受/拒绝）
     */
    @PostMapping("/sessions/{sessionId}/action")
    public ApiResponse<?> handleAction(
            @PathVariable String sessionId,
            @RequestBody ActionRequest request,
            Authentication auth) {
        try {
            Map<String, Object> result = dndService.handlePlayerAction(
                    sessionId,
                    request.getAction(),
                    request.getType(),
                    request.getTargetNpcId(),
                    auth.getName()
            );
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("处理操作失败", e);
            return ApiResponse.error("处理失败: " + e.getMessage());
        }
    }

    /**
     * 发送结构化消息（包含行动指令）
     */
    @PostMapping("/sessions/{sessionId}/structured-message")
    public ApiResponse<?> sendStructuredMessage(
            @PathVariable String sessionId,
            @RequestBody StructuredMessageRequest request,
            Authentication auth) {
        try {
            Map<String, Object> result = dndService.sendStructuredMessage(
                    sessionId,
                    request,
                    auth.getName()
            );
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("发送结构化消息失败", e);
            return ApiResponse.error("发送失败: " + e.getMessage());
        }
    }

    /**
     * 获取告白成功率
     */
    @GetMapping("/sessions/{sessionId}/proposal-rate/{npcId}")
    public ApiResponse<?> getProposalRate(
            @PathVariable String sessionId,
            @PathVariable String npcId,
            Authentication auth) {
        try {
            double rate = dndService.calculateProposalRate(sessionId, npcId);
            return ApiResponse.success(Map.of("successRate", rate));
        } catch (Exception e) {
            log.error("计算告白成功率失败", e);
            return ApiResponse.error("计算失败: " + e.getMessage());
        }
    }

    /**
     * 获取强迫成功率
     */
    @GetMapping("/sessions/{sessionId}/coercion-rate/{npcId}")
    public ApiResponse<?> getCoercionRate(
            @PathVariable String sessionId,
            @PathVariable String npcId,
            Authentication auth) {
        try {
            double rate = dndService.calculateCoercionRate(sessionId, npcId);
            return ApiResponse.success(Map.of("successRate", rate));
        } catch (Exception e) {
            log.error("计算强迫成功率失败", e);
            return ApiResponse.error("计算失败: " + e.getMessage());
        }
    }

    @Data
    public static class SendMessageRequest {
        private String content;
    }

    @Data
    public static class LoverResponseRequest {
        private boolean accept;      // true=接受, false=拒绝
        private String npcId;        // NPC ID
        private String method;       // CONFESSION/FORCED/HIGH_IMPRESSION
    }

    @Data
    public static class ActionRequest {
        private String action;        // ACCEPT/REJECT/DELAY
        private String type;          // PROPOSAL/DEAL/SURRENDER/FLEE/INVITATION/PLOT_CHOICE
        private String targetNpcId;   // 目标NPC
    }

    @Data
    public static class StructuredMessageRequest {
        private String content;
        private String action;                // CHAT/ROLL_CHECK/ATTACK/CAST_SPELL/USE_ITEM/MOVE/LOVER_PROPOSE等
        private String ability;                // STRENGTH/DEXTERITY等
        private String skill;                 // ATHLETICS/PERCEPTION等
        private String attackType;             // MELEE/RANGED/PRECISE
        private String weaponType;            // SIMPLE/MARTIAL
        private String spellName;             // 火球术等
        private Integer spellLevel;           // 法术等级
        private String itemName;             // 物品名
        private String direction;              // 移动方向
        private String loverMethod;           // SINCERE/ROMANTIC/FORCED
        private String giftType;              // 礼物类型
        private Integer intimateLevel;        // 亲密等级
        private String actionContext;         // 上下文
        private Boolean advantage;            // 是否有优势
    }

    /**
     * 获取告白状态（是否正在等待告白回复等）
     */
    @GetMapping("/sessions/{sessionId}/confession-status")
    public ApiResponse<?> getConfessionStatus(@PathVariable String sessionId, Authentication auth) {
        try {
            // 获取当前会话的告白相关状态
            Map<String, Object> status = Map.of(
                    "waitingForResponse", false,
                    "pendingNpcId", "",
                    "cooldownHours", 0
            );
            return ApiResponse.success(status);
        } catch (Exception e) {
            log.error("获取告白状态失败", e);
            return ApiResponse.error("获取失败: " + e.getMessage());
        }
    }
}

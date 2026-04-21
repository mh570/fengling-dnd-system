package com.fengling.remote.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fengling.remote.entity.CharacterRelation;
import com.fengling.remote.repository.CharacterRelationRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.UUID;

/**
 * 对话内容分析引擎
 *
 * 功能：
 * 1. 分析消息情感，动态调整印象值
 * 2. AI主动告白触发器（impression>=100时）
 * 3. 时间积累系统（每N次对话自动+印象值）
 * 4. 关键剧情加成（生死相救/袒露心声等特殊事件）
 *
 * @author 凌
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConversationAnalysisService {

    private final CharacterRelationRepository relationRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    // Redis 前缀
    private static final String MSG_COUNT_PREFIX = "analysis:msg_count:";
    private static final String LAST_ANALYSIS_PREFIX = "analysis:last:";
    private static final String COOLDOWN_PREFIX = "analysis:cooldown:";

    // ========== 情感分析常量 ==========

    /** 正面情感关键词（中文） */
    private static final String[] POSITIVE_KEYWORDS = {
        "喜欢", "爱", "开心", "高兴", "谢谢", "感谢", "美丽", "漂亮", "可爱",
        "温柔", "好", "棒", "厉害", "保护", "关心", "在乎", "想念", "思念",
        "拥抱", "牵手", "陪伴", "信任", "温暖", "幸福", "甜蜜", "珍惜",
        "帮助", "照顾", "理解", "支持", "鼓励", "安慰", "抱歉", "对不起",
        "你真好", "谢谢你", "辛苦了", "没关系", "别怕", "有我在",
        "在一起", "永远", "重要", "唯一", "宝贝", "亲爱的"
    };

    /** 负面情感关键词（中文） */
    private static final String[] NEGATIVE_KEYWORDS = {
        "讨厌", "烦", "滚", "走开", "闭嘴", "废物", "没用", "蠢", "笨",
        "丑", "恶心", "恶心", "不配", "别来", "离我远点", "多管闲事",
        "骗子", "背叛", "欺骗", "利用", "抛弃", "不要", "拒绝", "不喜欢",
        "无聊", "差劲", "可笑", "可悲", "无所谓", "随便", "冷漠", "冰冷",
        "威胁", "强迫", "命令", "服从", "卑微", "奴", "奴隶"
    };

    /** 告白相关关键词 */
    private static final String[] CONFESSION_KEYWORDS = {
        "告白", "表白", "喜欢你", "爱上你", "在一起", "做我女朋友", "做我女朋友",
        "做我对象", "交往", "恋爱", "喜欢你", "对我有感觉吗"
    };

    /** 关键剧情关键词（影响大幅印象值） */
    private static final Map<String, int[]> KEY_EVENT_KEYWORDS = new LinkedHashMap<>();

    static {
        // 关键词 -> [印象变化值, 权重(用于判断是否触发)]
        KEY_EVENT_KEYWORDS.put("救命", new int[]{30, 1});
        KEY_EVENT_KEYWORDS.put("保护", new int[]{20, 1});
        KEY_EVENT_KEYWORDS.put("挡住", new int[]{25, 1});
        KEY_EVENT_KEYWORDS.put("受伤", new int[]{15, 1});
        KEY_EVENT_KEYWORDS.put("流血", new int[]{20, 1});
        KEY_EVENT_KEYWORDS.put("为你死", new int[]{40, 1});
        KEY_EVENT_KEYWORDS.put("袒露心声", new int[]{15, 1});
        KEY_EVENT_KEYWORDS.put("真心话", new int[]{15, 1});
        KEY_EVENT_KEYWORDS.put("秘密", new int[]{10, 1});
        KEY_EVENT_KEYWORDS.put("信任", new int[]{10, 1});
        KEY_EVENT_KEYWORDS.put("不信任", new int[]{-15, 1});
        KEY_EVENT_KEYWORDS.put("欺骗", new int[]{-20, 1});
        KEY_EVENT_KEYWORDS.put("背叛", new int[]{-30, 1});
        KEY_EVENT_KEYWORDS.put("抛弃", new int[]{-25, 1});
        KEY_EVENT_KEYWORDS.put("牺牲", new int[]{25, 1});
        KEY_EVENT_KEYWORDS.put("重逢", new int[]{15, 1});
        KEY_EVENT_KEYWORDS.put("离别", new int[]{-10, 1});
    }

    // ========== 时间积累常量 ==========

    /** 每N次普通对话自动增加印象值 */
    private static final int CONVERSATION_COUNT_FOR_BONUS = 10;

    /** 自动增加的印象值 */
    private static final int CONVERSATION_BONUS_IMPRESSION = 2;

    // ========== 告白相关常量 ==========

    /** 触发AI主动告白的印象值阈值 */
    private static final int AI_PROPOSAL_THRESHOLD = 80;
    
    /** 必定触发告白的印象值（印象值满） */
    private static final int CERTAIN_PROPOSAL_THRESHOLD = 100;

    /** 告白冷却时间（小时）- 印象80~99 */
    private static final int PROPOSAL_COOLDOWN_HOURS = 24;

    /** 印象100时准备告白冷却（小时）- 需要时间"考虑" */
    private static final int PROPOSAL_READY_COOLDOWN_HOURS = 6;
    
    /** 告白准备状态Key前缀 - 印象100后先进"准备"状态 */
    private static final String PROPOSAL_READY_PREFIX = "proposal_ready:";

    // ========== 分析结果 ==========

    @Data
    public static class AnalysisResult {
        private int impressionDelta;
        private String sentiment; // POSITIVE / NEGATIVE / NEUTRAL
        private String reason;
        private boolean keyEvent;
        private String keyEventType; // 如果是关键事件，标记类型
        private boolean triggerAiProposal; // 是否触发AI主动告白
    }

    // ========== 核心方法 ==========

    /**
     * 分析用户消息并更新印象值
     *
     * @param message 用户消息
     * @param characterId 角色ID
     * @param username 用户名
     * @return 分析结果
     */
    public AnalysisResult analyzeAndUpdateImpression(String message, String characterId, String username) {
        AnalysisResult result = new AnalysisResult();
        result.setSentiment("NEUTRAL");
        result.setKeyEvent(false);
        result.setImpressionDelta(0);
        result.setTriggerAiProposal(false);

        if (message == null || message.isBlank() || characterId == null) {
            return result;
        }

        String lowerMessage = message.toLowerCase();

        // 1. 检测关键剧情事件（最高优先级）
        for (Map.Entry<String, int[]> entry : KEY_EVENT_KEYWORDS.entrySet()) {
            if (lowerMessage.contains(entry.getKey())) {
                int delta = entry.getValue()[0];
                result.setImpressionDelta(delta);
                result.setKeyEvent(true);
                result.setKeyEventType(entry.getKey());
                result.setSentiment(delta > 0 ? "POSITIVE" : "NEGATIVE");
                result.setReason("关键剧情事件: " + entry.getKey());

                // 直接更新印象值
                applyImpressionChange(characterId, username, delta, result.getReason());
                log.info("关键剧情事件: characterId={}, event={}, delta={}", characterId, entry.getKey(), delta);
                break; // 关键事件只触发第一个匹配
            }
        }

        // 2. 如果没有关键事件，进行情感分析
        if (!result.isKeyEvent()) {
            int positiveScore = countKeywordMatches(lowerMessage, POSITIVE_KEYWORDS);
            int negativeScore = countKeywordMatches(lowerMessage, NEGATIVE_KEYWORDS);

            int delta = 0;
            String reason = "";

            if (positiveScore > 0 && negativeScore == 0) {
                // 纯正面
                delta = Math.min(positiveScore * 3, 10); // 最多+10
                result.setSentiment("POSITIVE");
                reason = "积极对话";
            } else if (negativeScore > 0 && positiveScore == 0) {
                // 纯负面
                delta = Math.max(negativeScore * -3, -15); // 最多-15
                result.setSentiment("NEGATIVE");
                reason = "消极对话";
            } else if (positiveScore > 0 && negativeScore > 0) {
                // 混合情感
                delta = (positiveScore - negativeScore) * 2;
                if (delta > 0) {
                    result.setSentiment("POSITIVE");
                    reason = "复杂情感（偏正面）";
                } else if (delta < 0) {
                    result.setSentiment("NEGATIVE");
                    reason = "复杂情感（偏负面）";
                } else {
                    result.setSentiment("NEUTRAL");
                    reason = "矛盾对话";
                }
                delta = Math.max(-10, Math.min(5, delta));
            } else {
                // 普通对话 -> 走时间积累
                result.setSentiment("NEUTRAL");
                result.setReason("普通对话");
            }

            result.setImpressionDelta(delta);

            // 应用印象值变化（普通对话走时间积累逻辑）
            if (delta != 0) {
                applyImpressionChange(characterId, username, delta, reason);
            }
        }

        // 3. 时间积累系统：更新消息计数
        incrementMessageCount(characterId, username);
        int msgCount = getMessageCount(characterId, username);
        if (msgCount > 0 && msgCount % CONVERSATION_COUNT_FOR_BONUS == 0) {
            applyImpressionChange(characterId, username, CONVERSATION_BONUS_IMPRESSION,
                "长时间陪伴（每" + CONVERSATION_COUNT_FOR_BONUS + "次对话）");
            log.info("时间积累印象值: characterId={}, count={}, bonus={}", characterId, msgCount, CONVERSATION_BONUS_IMPRESSION);
        }

        // 4. 检查是否触发AI主动告白
        if (checkAiProposalCondition(characterId, username)) {
            result.setTriggerAiProposal(true);
            log.info("触发AI主动告白: characterId={}, username={}", characterId, username);
        }

        // 5. 记录分析时间
        String lastKey = LAST_ANALYSIS_PREFIX + characterId + ":" + username;
        redisTemplate.opsForValue().set(lastKey, LocalDateTime.now().toString(), 1, TimeUnit.HOURS);

        return result;
    }

    /**
     * 检测是否为告白消息
     */
    public boolean isConfessionMessage(String message) {
        if (message == null || message.isBlank()) return false;
        String lower = message.toLowerCase();
        for (String keyword : CONFESSION_KEYWORDS) {
            if (lower.contains(keyword)) return true;
        }
        return false;
    }

    /**
     * 处理告白被玩家拒绝
     * 模拟正常人类被拒绝后的反应：
     * - 印象值下降（-15~-30）
     * - 关系退回
     * - 进入72小时疗伤期（冷却延长）
     * - AI后续表现失落、心碎、但可能偷偷在意
     *
     * @param characterId 角色ID
     * @param username 用户名
     * @return 处理结果描述
     */
    public String handleProposalRejected(String characterId, String username) {
        CharacterRelation relation = relationRepository
            .findByUsernameAndCharacterId(username, characterId).orElse(null);
        if (relation == null) {
            return "关系不存在";
        }

        // 记录被拒绝
        relation.recordProposalRejected();
        relationRepository.save(relation);

        // 清除之前的告白准备状态
        clearProposalReady(characterId, username);

        // 设置延长的冷却期（72小时）
        String cooldownKey = COOLDOWN_PREFIX + characterId + ":" + username;
        redisTemplate.opsForValue().set(cooldownKey, "1", CharacterRelation.REJECTION_COOLDOWN_HOURS, TimeUnit.HOURS);

        log.info("【告白被拒绝】characterId={}, username={}, rejectedCount={}, newImpression={}",
            characterId, username, relation.getRejectedCount(), relation.getImpression());

        return String.format("【心碎】%d次告白均被拒绝，印象值降至%d，进入%d小时疗伤期...",
            relation.getRejectedCount(), relation.getImpression(), CharacterRelation.REJECTION_COOLDOWN_HOURS);
    }

    /**
     * 检查是否在疗伤期
     * @param characterId 角色ID
     * @param username 用户名
     * @return 是否在疗伤期
     */
    public boolean isInHealingPeriod(String characterId, String username) {
        CharacterRelation relation = relationRepository
            .findByUsernameAndCharacterId(username, characterId).orElse(null);
        return relation != null && relation.isInHealingPeriod();
    }

    /**
     * 获取被拒绝后的心理状态提示
     * AI在被拒绝后的回复中需要表现这些元素
     */
    public String getRejectedHealingHint(String characterId, String username) {
        CharacterRelation relation = relationRepository
            .findByUsernameAndCharacterId(username, characterId).orElse(null);
        if (relation == null || !relation.getProposalRejected()) {
            return "";
        }

        int rejectedCount = relation.getRejectedCount() != null ? relation.getRejectedCount() : 1;

        // 根据被拒绝次数和疗伤期阶段返回不同提示
        if (relation.isInHealingPeriod()) {
            // 还在疗伤期，表现心碎和挣扎
            if (rejectedCount == 1) {
                return "[系统提示：你刚刚向玩家告白却被拒绝了。" +
                    "作为正常人类，你现在应该感到心碎、失落、尴尬。" +
                    "但你仍然在意对方，只是需要时间整理心情。" +
                    "请在回复中表现出：努力掩饰失落、假装若无其事、眼眶微红、" +
                    "对对方的反应格外敏感、偶尔的沉默或转移话题。]";
            } else {
                // 多次被拒绝
                return "[系统提示：你的告白再次被拒绝了（已被拒绝" + rejectedCount + "次）。" +
                    "作为正常人类，你应该感到深深的沮丧和自我怀疑。" +
                    "但奇怪的是，你发现自己仍然无法放下对方。" +
                    "请在回复中表现出：明显的情绪低落、强颜欢笑、欲言又止、" +
                    "偶尔流露的脆弱、对对方的一举一动格外在意但又刻意保持距离。]";
            }
        } else {
            // 疗伤期结束，可以重新尝试
            return "[系统提示：你已经度过了被拒绝后的疗伤期。" +
                "虽然心还隐隐作痛，但你决定给这段感情再一个机会。" +
                "请在回复中表现出：小心翼翼的试探、害怕再次受伤的敏感、" +
                "努力表现更好的决心、对对方的关注。]";
        }
    }

    /**
     * 获取告白相关提示（用于AI Prompt注入）
     * 模拟正常人类的感情发展节奏
     */
    public String getConfessionHint(String characterId, String username) {
        CharacterRelation relation = relationRepository
            .findByUsernameAndCharacterId(username, characterId).orElse(null);
        if (relation == null) return "";

        int impression = relation.getImpression() != null ? relation.getImpression() : 0;

        // ====== 印象值100：进入"准备告白"状态 ======
        // AI需要时间考虑，不能立刻告白
        if (impression >= CERTAIN_PROPOSAL_THRESHOLD) {
            if (isProposalReady(characterId, username)) {
                // 还在准备阶段/冷却中，表现内心挣扎和考虑
                return "[系统提示：你对玩家的感情已经无法抑制（印象值100），" +
                    "但作为正常人类，你需要时间整理自己的心情和思绪。" +
                    "在冷却期间，请在回复中表现出：内心纠结、小鹿乱撞、难以掩饰的在意、" +
                    "欲言又止、心跳加速等真实的心理状态。" +
                    "不要直接告白，但要让人感受到你快要说出口了。]";
            }
        }
        
        // ====== 印象值80~99：可以告白（有冷却） ======
        if (impression >= AI_PROPOSAL_THRESHOLD) {
            if (!isProposalOnCooldown(characterId, username)) {
                return "[系统提示：你对玩家产生了深厚的感情，印象值已达" + impression +
                    "。如果剧情自然，你可以主动向玩家表达你的感情（使用[PROPOSAL]指令）。" +
                    "但不要突兀，要让情感流露自然。]";
            }
        } else if (impression >= 60) {
            return "[系统提示：你对玩家产生了好感，印象值" + impression +
                "。可以在互动中流露出更多关心和在意。]";
        } else if (impression >= 30) {
            return "[系统提示：你开始对玩家产生好感，印象值" + impression +
                "。态度可以稍微友好一些。]";
        }

        return "";
    }

    // ========== 私有方法 ==========

    /**
     * 统计关键词匹配数
     */
    private int countKeywordMatches(String message, String[] keywords) {
        int count = 0;
        for (String keyword : keywords) {
            if (message.contains(keyword)) {
                count++;
            }
        }
        return count;
    }

    /**
     * 应用印象值变化到数据库
     * 如果关系不存在，自动创建新的 CharacterRelation
     */
    private void applyImpressionChange(String characterId, String username, int delta, String reason) {
        if (delta == 0) return;

        // 查找或创建关系
        CharacterRelation relation = relationRepository
            .findByUsernameAndCharacterId(username, characterId)
            .orElseGet(() -> createNewRelation(characterId, username));

        if (relation == null) {
            log.warn("无法创建角色关系: characterId={}, username={}", characterId, username);
            return;
        }

        int current = relation.getImpression() != null ? relation.getImpression() : 0;
        int newImpression = Math.max(ImpressionService.MIN_IMPRESSION,
            Math.min(ImpressionService.MAX_IMPRESSION, current + delta));

        if (newImpression != current) {
            relation.setImpression(newImpression);
            relation.setUpdatedAt(LocalDateTime.now());
            relationRepository.save(relation);
            log.info("印象值更新: characterId={}, username={}, {} -> {}, delta={}, reason={}",
                characterId, username, current, newImpression, delta, reason);
            
            // 检查是否进入可表白窗口（不会自动升级恋人）
            checkProposalWindow(relation);
        }
    }
    
    /**
     * 创建新的角色关系
     */
    private CharacterRelation createNewRelation(String characterId, String username) {
        try {
            CharacterRelation newRelation = CharacterRelation.builder()
                .relationId("rel-" + UUID.randomUUID().toString().substring(0, 8))
                .username(username)
                .characterId(characterId)
                .relationType("FRIEND")
                .relationName("相识")
                .impression(0)
                .impressionLevel("相识")
                .loverStatus("NORMAL")
                .wasForced(false)
                .kindCount(0)
                .cruelCount(0)
                .flirtCount(0)
                .traumaResidue(100)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
            
            newRelation = relationRepository.save(newRelation);
            log.info("【DND首次互动】创建新角色关系: relationId={}, characterId={}, username={}", 
                newRelation.getRelationId(), characterId, username);
            return newRelation;
        } catch (Exception e) {
            log.error("创建角色关系失败: characterId={}, username={}, error={}", 
                characterId, username, e.getMessage());
            return null;
        }
    }
    
    /**
     * 检查是否进入可表白窗口
     * 印象值≥30时，关系进入"挚友"阶段，可以告白
     * 注意：不会自动升级为恋人，必须通过告白动作
     */
    private void checkProposalWindow(CharacterRelation relation) {
        if (CharacterRelation.RELATION_LOVER.equals(relation.getRelationType())) {
            return; // 已经是恋人
        }
        
        int impression = relation.getImpression() != null ? relation.getImpression() : 0;
        
        // 印象值≥30进入可表白窗口，更新关系名称为"挚友"
        if (impression >= 30 && impression < 60) {
            if (!"挚友".equals(relation.getRelationName())) {
                relation.setRelationName("挚友");
                relationRepository.save(relation);
                log.info("【进入可表白窗口】characterId={}, username={}, impression={}", 
                    relation.getCharacterId(), relation.getUsername(), impression);
            }
        }
        // 印象值≥60进入"深爱预备"状态
        else if (impression >= 60 && impression < 80) {
            if (!"深爱预备".equals(relation.getRelationName())) {
                relation.setRelationName("深爱预备");
                relationRepository.save(relation);
                log.info("【深爱预备】characterId={}, username={}, impression={}", 
                    relation.getCharacterId(), relation.getUsername(), impression);
            }
        }
    }

    /**
     * 递增消息计数
     */
    private void incrementMessageCount(String characterId, String username) {
        String key = MSG_COUNT_PREFIX + characterId + ":" + username;
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1) {
            redisTemplate.expire(key, 7, TimeUnit.DAYS); // 7天过期
        }
    }

    /**
     * 获取消息计数
     */
    private int getMessageCount(String characterId, String username) {
        String key = MSG_COUNT_PREFIX + characterId + ":" + username;
        String val = redisTemplate.opsForValue().get(key);
        return val != null ? Integer.parseInt(val) : 0;
    }

    /**
     * 检查AI主动告白条件
     * 印象值>=80 且 非恋人关系时触发AI主动告白
     * 印象值=100 时先进"准备告白"状态，冷却后触发正式告白
     * 模拟正常人类：需要时间"考虑"，不能立刻告白
     * 如果在疗伤期（被拒绝后），不触发告白
     */
    private boolean checkAiProposalCondition(String characterId, String username) {
        // 查找或创建关系
        CharacterRelation relation = relationRepository
            .findByUsernameAndCharacterId(username, characterId).orElse(null);
        if (relation == null) return false;

        int impression = relation.getImpression() != null ? relation.getImpression() : 0;

        // 必须不是恋人关系（已经是恋人就不需要再告白）
        if (CharacterRelation.RELATION_LOVER.equals(relation.getRelationType())) return false;

        // ====== 被拒绝后的疗伤期：不触发告白 ======
        if (relation.getProposalRejected() != null && relation.getProposalRejected()) {
            if (relation.isInHealingPeriod()) {
                log.debug("【疗伤期】characterId={}, username={} 处于疗伤期，不触发告白", characterId, username);
                return false;
            } else {
                // 疗伤期结束，更新状态
                relation.endHealingPeriod();
                relationRepository.save(relation);
                log.info("【疗伤期结束】characterId={}, username={}", characterId, username);
            }
        }

        // ====== 印象值100：先进入"准备告白"状态 ======
        if (impression >= CERTAIN_PROPOSAL_THRESHOLD) {
            // 检查是否已经在"准备告白"状态
            if (!isProposalReady(characterId, username)) {
                // 进入准备告白状态 + 6小时冷却（正常人需要时间考虑）
                setProposalReady(characterId, username);
                log.info("【AI准备告白】印象值100，进入准备状态，6小时后可正式告白: characterId={}, username={}", 
                    characterId, username);
                return false; // 这次不告白，等待冷却
            }
            
            // 已经在准备状态，检查冷却是否结束
            if (!isProposalReadyOnCooldown(characterId, username)) {
                // 冷却结束，正式告白
                clearProposalReady(characterId, username);
                log.info("【AI必定告白】冷却结束，正式告白: characterId={}, username={}, impression={}", 
                    characterId, username, impression);
                return true;
            }
            
            // 还在冷却中，不告白
            return false;
        }
        
        // ====== 印象值80~99：需要冷却 ======
        if (impression < AI_PROPOSAL_THRESHOLD) return false;
        if (isProposalOnCooldown(characterId, username)) return false;

        // 设置冷却
        String cooldownKey = COOLDOWN_PREFIX + characterId + ":" + username;
        redisTemplate.opsForValue().set(cooldownKey, "1", PROPOSAL_COOLDOWN_HOURS, TimeUnit.HOURS);

        log.info("【AI告白触发】characterId={}, username={}, impression={}", 
            characterId, username, impression);
        return true;
    }

    /**
     * 检查是否处于"准备告白"状态
     */
    private boolean isProposalReady(String characterId, String username) {
        String readyKey = PROPOSAL_READY_PREFIX + characterId + ":" + username;
        return Boolean.TRUE.equals(redisTemplate.hasKey(readyKey));
    }

    /**
     * 设置"准备告白"状态（印象100时触发）
     */
    private void setProposalReady(String characterId, String username) {
        String readyKey = PROPOSAL_READY_PREFIX + characterId + ":" + username;
        // 设置标记 + 6小时冷却（正常人需要时间考虑）
        redisTemplate.opsForValue().set(readyKey, "1", PROPOSAL_READY_COOLDOWN_HOURS, TimeUnit.HOURS);
    }

    /**
     * 检查"准备告白"冷却是否结束
     */
    private boolean isProposalReadyOnCooldown(String characterId, String username) {
        String readyKey = PROPOSAL_READY_PREFIX + characterId + ":" + username;
        return Boolean.TRUE.equals(redisTemplate.hasKey(readyKey));
    }

    /**
     * 清除"准备告白"状态
     */
    private void clearProposalReady(String characterId, String username) {
        String readyKey = PROPOSAL_READY_PREFIX + characterId + ":" + username;
        redisTemplate.delete(readyKey);
    }

    /**
     * 检查告白是否在冷却中
     */
    private boolean isProposalOnCooldown(String characterId, String username) {
        String cooldownKey = COOLDOWN_PREFIX + characterId + ":" + username;
        return Boolean.TRUE.equals(redisTemplate.hasKey(cooldownKey));
    }
}

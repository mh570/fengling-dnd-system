package com.fengling.remote.constant;

/**
 * 印象值阈值常量类
 * 集中管理所有与印象值相关的阈值定义
 */
public final class ImpressionThresholds {

    private ImpressionThresholds() {
        // 工具类，禁止实例化
    }

    // ========== 基础范围 ==========
    public static final int MIN_IMPRESSION = -100;
    public static final int MAX_IMPRESSION = 100;

    // ========== 关系等级阈值 ==========
    public static final int LOVER_DEEP = 95;      // 深爱
    public static final int LOVER_LOVE = 80;      // 热恋
    public static final int LOVER_LIKE = 60;      // 喜爱
    public static final int FRIEND_CLOSE = 50;    // 挚友
    public static final int FRIEND_GOOD = 20;     // 好友
    public static final int NEUTRAL = 0;          // 中立
    public static final int STRANGER = -20;       // 陌生/戒备起点
    public static final int HOSTILE = -50;        // 敌对起点

    // ========== 恋人状态细分（基于印象值） ==========
    // 正向关系
    public static final int LOVER_LEVEL_DEEP = 95;     // 深爱
    public static final int LOVER_LEVEL_LOVE = 80;     // 热恋
    public static final int LOVER_LEVEL_LIKE = 60;     // 喜爱

    // 负向关系（被迫/恐惧/斯德哥尔摩）
    public static final int FEAR_LIGHT_END = -1;       // 轻度恐惧结束
    public static final int FEAR_LIGHT_START = -20;    // 轻度恐惧开始
    public static final int FEAR_DEEP_END = -21;       // 深度恐惧结束
    public static final int FEAR_DEEP_START = -50;     // 深度恐惧开始
    public static final int STOCKHOLM_EARLY_END = -51; // 斯德哥尔摩初期结束
    public static final int STOCKHOLM_EARLY_START = -80; // 斯德哥尔摩初期开始
    public static final int STOCKHOLM_DEEP_END = -81;  // 斯德哥尔摩固化结束
    public static final int STOCKHOLM_DEEP_START = -100; // 斯德哥尔摩固化开始

    // ========== AI 行为阈值 ==========
    public static final int AI_PROPOSAL_THRESHOLD = 80;     // AI主动表白阈值
    public static final int AI_FLIRT_THRESHOLD = 60;        // AI主动调情阈值
    public static final int AI_INTIMATE_THRESHOLD = 40;     // AI接受亲密互动阈值

    // ========== 对话奖励 ==========
    public static final int CONVERSATION_BONUS = 2;         // 每次对话基础加成
    public static final int CONVERSATION_BONUS_INTERVAL = 10; // 每10次对话额外奖励
    public static final int CONVERSATION_EXTRA_BONUS = 5;   // 额外奖励值

    // ========== 创伤恢复 ==========
    public static final int TRAUMA_DECAY_DAILY = -5;        // 每日自然衰减
    public static final int TRAUMA_RECOVERY_POSITIVE = -10; // 正向互动恢复
    public static final int TRAUMA_INCREASE_NEGATIVE = 15;  // 负面事件加重

    // ========== 强迫关系恢复阈值 ==========
    public static final int RECOVERY_TO_FEAR_LIGHT = -20;   // 恢复到轻度恐惧
    public static final int RECOVERY_TO_NEUTRAL = 0;        // 恢复到中立
    public static final int RECOVERY_TO_FRIEND = 20;        // 恢复到朋友

    /**
     * 根据印象值获取恋人等级描述
     */
    public static String getLoverLevelDescription(int impression) {
        if (impression >= LOVER_LEVEL_DEEP) return "深爱";
        if (impression >= LOVER_LEVEL_LOVE) return "热恋";
        if (impression >= LOVER_LEVEL_LIKE) return "喜爱";
        if (impression >= FRIEND_CLOSE) return "挚友";
        if (impression >= FRIEND_GOOD) return "好友";
        if (impression > NEUTRAL) return "认识";
        if (impression >= FEAR_LIGHT_START) return "轻度恐惧依赖";
        if (impression >= FEAR_DEEP_START) return "深度恐惧顺从";
        if (impression >= STOCKHOLM_EARLY_START) return "斯德哥尔摩初期";
        return "斯德哥尔摩固化";
    }

    /**
     * 根据印象值获取关系状态类型
     */
    public static String getRelationStatus(int impression) {
        if (impression >= LOVER_LEVEL_LIKE) return "NORMAL";
        if (impression >= NEUTRAL) return "FRIEND";
        if (impression >= FEAR_LIGHT_START) return "FEAR_LIGHT";
        if (impression >= FEAR_DEEP_START) return "FEAR_DEEP";
        if (impression >= STOCKHOLM_EARLY_START) return "STOCKHOLM_EARLY";
        return "STOCKHOLM_DEEP";
    }
}

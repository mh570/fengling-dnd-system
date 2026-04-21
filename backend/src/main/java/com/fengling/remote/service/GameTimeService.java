package com.fengling.remote.service;

import com.fengling.remote.entity.GameTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 游戏时间服务
 * 管理 DND 冒险世界的日期和时间流逝
 *
 * @author 凌
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GameTimeService {

    // ========== 常见操作的时间消耗 ==========
    /** 短暂交谈/查看物品信息 */
    public static final int TALK_BRIEF = 5;           // 5分钟

    /** 普通对话/询问 */
    public static final int TALK_NORMAL = 15;         // 15分钟

    /** 详细对话/剧情对话 */
    public static final int TALK_LONG = 30;           // 30分钟

    /** 简单操作（开门、坐下、拿东西） */
    public static final int ACTION_SIMPLE = 2;         // 2分钟

    /** 中等操作（翻箱倒柜、搜索房间） */
    public static final int ACTION_MEDIUM = 10;        // 10分钟

    /** 复杂操作（解除陷阱、研究魔法物品） */
    public static final int ACTION_COMPLEX = 30;       // 30分钟

    /** 战斗回合 */
    public static final int COMBAT_ROUND = 6;         // 6秒 = 0.1分钟

    /** 短休息（喝口水、简单包扎） */
    public static final int REST_SHORT = 10;           // 10分钟

    /** 长休息（吃饭睡觉） */
    public static final int REST_LONG = 480;           // 8小时

    /** 旅行（城镇内移动） */
    public static final int TRAVEL_LOCAL = 30;         // 30分钟

    /** 旅行（野外移动） */
    public static final int TRAVEL_WILD = 120;          // 2小时

    /**
     * 根据对话内容估算时间流逝
     */
    public int estimateTimeFromDialogue(String content) {
        if (content == null || content.isBlank()) {
            return 0;
        }

        String lowerContent = content.toLowerCase();

        // 查询操作 → 不消耗时间
        if (isQueryAction(lowerContent)) {
            return 0;
        }

        // 时间敏感关键词
        if (containsAny(lowerContent, "打开", "开启", "关闭", "触发", "战斗", "攻击")) {
            return ACTION_SIMPLE;
        }

        if (containsAny(lowerContent, "搜索", "检查", "调查", "仔细查看", "研究")) {
            return ACTION_MEDIUM;
        }

        if (containsAny(lowerContent, "解除", "施法", "施放", "施展")) {
            return ACTION_COMPLEX;
        }

        if (containsAny(lowerContent, "休息", "睡觉", "用餐", "吃饭")) {
            return REST_SHORT;
        }

        // 默认普通对话
        return TALK_NORMAL;
    }

    /**
     * 判断是否为查询操作（不消耗时间）
     */
    public boolean isQueryAction(String content) {
        if (content == null || content.isBlank()) {
            return false;
        }

        String lowerContent = content.toLowerCase();

        return containsAny(lowerContent,
            "查看物品", "查看信息", "查看属性", "查看状态",
            "查看背包", "查看装备", "查看技能", "查看法术",
            "查看生命值", "查看hp", "查看金币",
            "查看人物", "查看角色", "查看npc", "查看怪物",
            "我的", "我的状态", "我的属性",
            "查询", "询问", "请问",
            "这是什么", "这是什么物品", "这是谁"
        );
    }

    /**
     * 判断是否为休息操作
     */
    public boolean isRestAction(String content) {
        if (content == null || content.isBlank()) {
            return false;
        }

        String lowerContent = content.toLowerCase();
        return containsAny(lowerContent,
            "休息", "睡觉", "睡眠", "用餐", "吃饭",
            "扎营", "露营", "安营", "扎寨"
        );
    }

    /**
     * 判断是否为战斗操作
     */
    public boolean isCombatAction(String content) {
        if (content == null || content.isBlank()) {
            return false;
        }

        String lowerContent = content.toLowerCase();
        return containsAny(lowerContent,
            "战斗", "攻击", "防御", "施法", "施放",
            "使用", "喝药", "使用物品", "逃跑"
        );
    }

    /**
     * 获取时间消耗描述（用于DM描述）
     */
    public String getTimeDescription(int minutes) {
        if (minutes == 0) {
            return "时间仿佛静止了一瞬";
        }

        if (minutes < 60) {
            return String.format("%d分钟", minutes);
        }

        int hours = minutes / 60;
        int mins = minutes % 60;

        if (mins == 0) {
            return String.format("%d小时", hours);
        }

        return String.format("%d小时%d分钟", hours, mins);
    }

    /**
     * 获取DM时间感知Prompt片段
     */
    public String buildTimePrompt(GameTime gameTime) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n【游戏时间】\n");
        sb.append("当前时间：").append(gameTime.getFormattedTime()).append("\n");

        // 时间段氛围描述
        switch (gameTime.getTimePeriod()) {
            case GameTime.DAWN -> sb.append("黎明时分，天边泛起鱼肚白，世界从沉睡中苏醒。\n");
            case GameTime.MORNING -> sb.append("上午的阳光温暖而明媚，是活动的黄金时间。\n");
            case GameTime.NOON -> sb.append("正午时分，阳光直射，气温升高。\n");
            case GameTime.AFTERNOON -> sb.append("下午时分，阳光逐渐西斜，还有足够的时间。\n");
            case GameTime.EVENING -> sb.append("傍晚时分，夕阳西下，天边染上橘红色。\n");
            case GameTime.NIGHT -> sb.append("夜幕降临，星光点点，周围变得昏暗。\n");
        }

        // 是否夜间提醒
        if (gameTime.isNightTime()) {
            sb.append("【注意】现在是夜间/傍晚，视野受限，某些行动可能受影响。\n");
        }

        // 休息提醒
        if (gameTime.getGameHour() >= 22 || gameTime.getGameHour() < 6) {
            sb.append("已是深夜，长时间活动可能导致疲劳。\n");
        }

        return sb.toString();
    }

    /**
     * 时间流逝后的DM叙事
     */
    public String buildTimePassedNarrative(GameTime gameTime, int minutesBefore, int minutesAfter) {
        if (minutesAfter == 0) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("\n*「").append(getTimeDescription(minutesAfter)).append("后」*\n");
        sb.append("现在时间：").append(gameTime.getFormattedTime()).append("\n");

        // 时间段变化描述
        String periodBefore = getPeriodFromHour(minutesBefore);
        String periodAfter = gameTime.getTimePeriod();

        if (!periodBefore.equals(periodAfter)) {
            switch (periodAfter) {
                case GameTime.DAWN -> sb.append("东方的天际渐渐泛白，新的一天开始了。\n");
                case GameTime.MORNING -> sb.append("阳光透过窗户洒入，温暖而舒适。\n");
                case GameTime.NOON -> sb.append("太阳高悬，是一天中最明亮的时刻。\n");
                case GameTime.AFTERNOON -> sb.append("下午的时光静静流淌。\n");
                case GameTime.EVENING -> sb.append("夕阳西沉，天边染上了绚丽的晚霞。\n");
                case GameTime.NIGHT -> sb.append("夜幕降临，星光在头顶闪烁。\n");
            }
        }

        return sb.toString();
    }

    private String getPeriodFromHour(int hour) {
        if (hour >= 5 && hour < 7) return GameTime.DAWN;
        if (hour >= 7 && hour < 12) return GameTime.MORNING;
        if (hour >= 12 && hour < 13) return GameTime.NOON;
        if (hour >= 13 && hour < 18) return GameTime.AFTERNOON;
        if (hour >= 18 && hour < 20) return GameTime.EVENING;
        return GameTime.NIGHT;
    }

    /**
     * 辅助方法：检查是否包含任意关键词
     */
    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword.toLowerCase())) {
                return true;
            }
        }
        return false;
    }
}

package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 游戏时间系统
 * 记录冒险世界的日期和时间
 *
 * @author 凌
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "game_times")
public class GameTime {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 关联的会话ID */
    @Column(name = "session_id", nullable = false, unique = true)
    private String sessionId;

    // ========== 日期（游戏内日期，非现实日期）==========
    /** 游戏内年份 */
    @Column(name = "game_year")
    @Builder.Default
    private Integer gameYear = 3030;

    /** 游戏内月份 */
    @Column(name = "game_month")
    @Builder.Default
    private Integer gameMonth = 3;

    /** 游戏内日期 */
    @Column(name = "game_day")
    @Builder.Default
    private Integer gameDay = 1;

    // ========== 时间（24小时制，中国时间 UTC+8）==========
    /** 游戏内小时 (0-23) */
    @Column(name = "game_hour")
    @Builder.Default
    private Integer gameHour = 8;

    /** 游戏内分钟 (0-59) */
    @Column(name = "game_minute")
    @Builder.Default
    private Integer gameMinute = 0;

    // ========== 时间段判定 ==========
    /** 当前时间段: DAWN(黎明)/MORNING(上午)/NOON(中午)/AFTERNOON(下午)/EVENING(傍晚)/NIGHT(深夜) */
    @Column(name = "time_period")
    @Builder.Default
    private String timePeriod = "MORNING";

    // ========== 时间流逝记录 ==========
    /** 上次操作的时间戳 */
    @Column(name = "last_action_at")
    private LocalDateTime lastActionAt;

    /** 创建时间 */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /** 更新时间 */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // ========== 常量 ==========
    public static final String DAWN = "DAWN";      // 黎明 5:00-6:59
    public static final String MORNING = "MORNING"; // 上午 7:00-11:59
    public static final String NOON = "NOON";       // 中午 12:00-12:59
    public static final String AFTERNOON = "AFTERNOON"; // 下午 13:00-17:59
    public static final String EVENING = "EVENING"; // 傍晚 18:00-19:59
    public static final String NIGHT = "NIGHT";     // 深夜 20:00-4:59

    // ========== 生命周期 ==========
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (updatedAt == null) updatedAt = LocalDateTime.now();
        if (lastActionAt == null) lastActionAt = LocalDateTime.now();
        updateTimePeriod();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // ========== 核心方法 ==========

    /**
     * 时间段判定（基于中国时间）
     * 5:00-6:59 黎明
     * 7:00-11:59 上午
     * 12:00-12:59 中午
     * 13:00-17:59 下午
     * 18:00-19:59 傍晚
     * 20:00-4:59 深夜
     */
    public void updateTimePeriod() {
        if (gameHour >= 5 && gameHour < 7) {
            this.timePeriod = DAWN;
        } else if (gameHour >= 7 && gameHour < 12) {
            this.timePeriod = MORNING;
        } else if (gameHour >= 12 && gameHour < 13) {
            this.timePeriod = NOON;
        } else if (gameHour >= 13 && gameHour < 18) {
            this.timePeriod = AFTERNOON;
        } else if (gameHour >= 18 && gameHour < 20) {
            this.timePeriod = EVENING;
        } else {
            this.timePeriod = NIGHT;
        }
    }

    /**
     * 获取时间段中文名称
     */
    public String getTimePeriodChinese() {
        return switch (timePeriod) {
            case DAWN -> "黎明";
            case MORNING -> "早上";
            case NOON -> "中午";
            case AFTERNOON -> "下午";
            case EVENING -> "傍晚";
            case NIGHT -> "晚上";
            default -> "未知";
        };
    }

    /**
     * 获取格式化时间字符串
     * 格式：3030年3月1日 早上 08:00
     */
    public String getFormattedTime() {
        return String.format("%d年%d月%d日 %s %02d:%02d",
            gameYear, gameMonth, gameDay,
            getTimePeriodChinese(), gameHour, gameMinute);
    }

    /**
     * 获取简化时间字符串（用于Prompt）
     * 格式：3030/3/1 早上 08:00
     */
    public String getSimpleTime() {
        return String.format("%d/%d/%d %s %02d:%02d",
            gameYear, gameMonth, gameDay,
            getTimePeriodChinese(), gameHour, gameMinute);
    }

    /**
     * 增加分钟数
     */
    public void addMinutes(int minutes) {
        if (minutes <= 0) return;

        int totalMinutes = gameHour * 60 + gameMinute + minutes;
        int daysToAdd = totalMinutes / (24 * 60);
        int remainingMinutes = totalMinutes % (24 * 60);

        this.gameDay += daysToAdd;
        this.gameHour = remainingMinutes / 60;
        this.gameMinute = remainingMinutes % 60;

        // 处理月份溢出
        while (gameDay > getDaysInMonth()) {
            gameDay -= getDaysInMonth();
            gameMonth++;
            if (gameMonth > 12) {
                gameMonth = 1;
                gameYear++;
            }
        }

        updateTimePeriod();
        this.lastActionAt = LocalDateTime.now();
    }

    /**
     * 增加小时数
     */
    public void addHours(int hours) {
        addMinutes(hours * 60);
    }

    /**
     * 增加天数
     */
    public void addDays(int days) {
        addMinutes(days * 24 * 60);
    }

    /**
     * 跳转时间到指定时刻
     */
    public void jumpTo(int hour, int minute) {
        this.gameHour = hour;
        this.gameMinute = minute;
        updateTimePeriod();
        this.lastActionAt = LocalDateTime.now();
    }

    /**
     * 跳转时间到指定日期时刻
     */
    public void jumpTo(int year, int month, int day, int hour, int minute) {
        this.gameYear = year;
        this.gameMonth = month;
        this.gameDay = day;
        this.gameHour = hour;
        this.gameMinute = minute;
        updateTimePeriod();
        this.lastActionAt = LocalDateTime.now();
    }

    /**
     * 获取当月天数
     */
    private int getDaysInMonth() {
        return switch (gameMonth) {
            case 1, 3, 5, 7, 8, 10, 12 -> 31;
            case 4, 6, 9, 11 -> 30;
            case 2 -> isLeapYear() ? 29 : 28;
            default -> 30;
        };
    }

    /**
     * 判断是否闰年
     */
    private boolean isLeapYear() {
        return (gameYear % 4 == 0 && gameYear % 100 != 0) || (gameYear % 400 == 0);
    }

    /**
     * 判断是否为夜间（休息时间）
     */
    public boolean isNightTime() {
        return NIGHT.equals(timePeriod) || EVENING.equals(timePeriod);
    }

    /**
     * 判断是否为白天（活动时间）
     */
    public boolean isDaytime() {
        return !isNightTime();
    }
}

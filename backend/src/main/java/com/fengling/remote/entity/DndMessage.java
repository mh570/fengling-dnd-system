package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DND 对话消息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dnd_messages")
public class DndMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属会话 ID */
    @Column(nullable = false, length = 50)
    private String sessionId;

    /** 发送角色 ID */
    @Column(nullable = false, length = 50)
    private String characterId;

    /** 发送角色名称 */
    @Column(nullable = false, length = 100)
    private String characterName;

    /** 发送角色类型: DM, NPC, PLAYER, SYSTEM */
    @Column(nullable = false, length = 20)
    private String characterType;

    /** 消息内容 */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** 玩家用户名（仅 PLAYER 类型） */
    private String username;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // ========== 游戏内时间 ==========
    /** 游戏内年份 */
    private Integer gameYear;

    /** 游戏内月份 */
    private Integer gameMonth;

    /** 游戏内日期 */
    private Integer gameDay;

    /** 游戏内小时 */
    private Integer gameHour;

    /** 游戏内分钟 */
    private Integer gameMinute;

    /** 游戏内秒 */
    private Integer gameSecond;

    /**
     * 获取格式化游戏时间
     * 格式：2023年5月3天 14:25 56秒
     */
    public String getFormattedGameTime() {
        if (gameYear == null || gameMonth == null || gameDay == null) {
            return null;
        }
        return String.format("%d年%d月%d天 %02d:%02d %02d秒",
                gameYear, gameMonth, gameDay,
                gameHour != null ? gameHour : 0,
                gameMinute != null ? gameMinute : 0,
                gameSecond != null ? gameSecond : 0);
    }

    /**
     * 获取发送者名称（兼容方法）
     */
    public String getSenderName() {
        return characterName;
    }
}

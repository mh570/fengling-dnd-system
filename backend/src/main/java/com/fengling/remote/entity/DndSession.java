package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DND 跑团会话
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dnd_sessions")
public class DndSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 会话唯一标识 */
    @Column(nullable = false, unique = true)
    private String sessionId;

    /** 会话名称/冒险标题 */
    @Column(nullable = false, length = 200)
    private String title;

    /** DM 角色 ID */
    @Column(nullable = false, length = 50)
    private String dmCharacterId;

    /** 玩家角色 ID */
    @Column(length = 50)
    private String playerCharacterId;

    /** 世界观/背景设定 */
    @Column(columnDefinition = "TEXT")
    private String worldSetting;

    /** 当前状态: ACTIVE, PAUSED, ENDED */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "ACTIVE";

    /** 创建者 */
    @Column(nullable = false, length = 50)
    private String createdBy;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}

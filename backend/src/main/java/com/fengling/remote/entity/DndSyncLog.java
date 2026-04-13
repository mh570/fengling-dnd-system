package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 同步日志实体
 * 记录AI与系统之间的双向同步
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dnd_sync_log")
public class DndSyncLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 同步类型: AI_TO_SYSTEM / SYSTEM_TO_AI */
    @Column(nullable = false, length = 20)
    private String syncType;

    /** 实体类型: CHARACTER / ITEM / COMBAT / CONDITION */
    @Column(nullable = false, length = 50)
    private String entityType;

    private String entityId;

    /** 变更类型: CREATE / UPDATE / DELETE */
    @Column(nullable = false, length = 30)
    private String changeType;

    /** 变更字段名 */
    private String fieldName;

    /** 旧值 */
    @Column(columnDefinition = "TEXT")
    private String oldValue;

    /** 新值 */
    @Column(columnDefinition = "TEXT")
    private String newValue;

    /** 变更原因（剧情描述） */
    @Column(columnDefinition = "TEXT")
    private String reason;

    private String sessionId;
    private String username;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}

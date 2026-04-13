package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 系统日志实体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "sys_logs", indexes = {
        @Index(name = "idx_log_time", columnList = "timestamp"),
        @Index(name = "idx_log_level", columnList = "level"),
        @Index(name = "idx_log_module", columnList = "module")
})
public class SysLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 日志级别: INFO, WARN, ERROR, DEBUG, SUCCESS */
    @Column(nullable = false, length = 16)
    private String level;

    /** 模块/来源 */
    @Column(length = 64)
    private String module;

    /** 日志消息 */
    @Column(length = 1024, nullable = false)
    private String message;

    /** 详细信息 */
    @Column(length = 4096)
    private String detail;

    /** 时间戳 */
    @Column(nullable = false)
    private LocalDateTime timestamp;
}

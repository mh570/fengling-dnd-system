package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 进程快照实体 - 定时记录进程数据到数据库
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "process_snapshots", indexes = {
        @Index(name = "idx_snapshot_time", columnList = "snapshotTime"),
        @Index(name = "idx_process_pid", columnList = "pid")
})
public class ProcessSnapshot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 进程 ID */
    @Column(nullable = false)
    private int pid;

    /** 进程名称 */
    @Column(length = 256)
    private String name;

    /** CPU 使用率 (%) */
    private double cpuPercent;

    /** 内存使用量 (bytes) */
    private long memoryBytes;

    /** 内存使用率 (%) */
    private double memoryPercent;

    /** 进程状态 */
    @Column(length = 32)
    private String state;

    /** 启动时间（毫秒时间戳） */
    private long startTime;

    /** 进程路径 */
    @Column(length = 1024)
    private String path;

    /** 用户 */
    @Column(length = 128)
    private String user;

    /** 线程数 */
    private int threadCount;

    /** 快照时间 */
    @Column(nullable = false)
    private LocalDateTime snapshotTime;
}

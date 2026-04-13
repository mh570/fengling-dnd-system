package com.fengling.remote.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 进程信息实体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProcessInfo {
    /** 进程 ID */
    private int pid;
    /** 进程名称 */
    private String name;
    /** CPU 使用率 (%) */
    private double cpuPercent;
    /** 内存使用量 (bytes) */
    private long memoryBytes;
    /** 内存使用率 (%) */
    private double memoryPercent;
    /** 进程状态 */
    private String state;
    /** 启动时间（毫秒时间戳） */
    private long startTime;
    /** 进程路径 */
    private String path;
    /** 用户 */
    private String user;
    /** 线程数 */
    private int threadCount;
}

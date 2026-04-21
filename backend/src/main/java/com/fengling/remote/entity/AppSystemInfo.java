package com.fengling.remote.entity;

import lombok.Data;

/**
 * 系统资源信息实体
 */
@Data
public class AppSystemInfo {
    // CPU
    private double cpuUsage;
    private int cpuCores;
    private String cpuName;

    // 内存
    private long totalMemory;
    private long usedMemory;
    private long freeMemory;
    private double memoryUsage;

    // 系统
    private String osName;
    private String osVersion;
    private String hostName;
    private long uptime;

    // 磁盘
    private long totalDisk;
    private long usedDisk;
    private long freeDisk;
    private double diskUsage;

    // 网络（累计）
    private long networkBytesSent;
    private long networkBytesRecv;
}

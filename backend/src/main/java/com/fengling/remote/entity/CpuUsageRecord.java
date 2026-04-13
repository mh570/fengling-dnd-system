package com.fengling.remote.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 系统资源使用率历史记录（CPU/内存/GPU/磁盘/网络）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpuUsageRecord {
    private LocalDateTime timestamp;

    // CPU
    private double cpuUsage;

    // 内存
    private double memoryUsage;
    private double memoryUsed;
    private double memoryTotal;

    // GPU（可选，未检测到时为 null）
    private Double gpuUsage;
    private String gpuName;
    private Double gpuMemoryUsed;
    private Double gpuMemoryTotal;
    private Double gpuTemperature;

    // 磁盘
    private double diskUsage;
    private double diskUsed;
    private double diskTotal;

    // 网络（实时速率 Bytes/s）
    private double networkSentRate;
    private double networkRecvRate;
}

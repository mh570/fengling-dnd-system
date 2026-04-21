package com.fengling.remote.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DND数据导入结果DTO
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class DndImportResult {

    /**
     * 导入类型: ITEMS / CLASS_FEATURES
     */
    private String importType;

    /**
     * 是否成功
     */
    private Boolean success;

    /**
     * 总数量
     */
    private Integer totalCount;

    /**
     * 成功导入数量
     */
    private Integer importedCount;

    /**
     * 跳过数量（已存在）
     */
    private Integer skippedCount;

    /**
     * 失败数量
     */
    private Integer failedCount;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 导入耗时（毫秒）
     */
    private Long durationMs;

    /**
     * 导入时间
     */
    private LocalDateTime importTime;

    /**
     * 创建成功结果
     */
    public static DndImportResult success(String importType, int total, int imported, int skipped) {
        return DndImportResult.builder()
                .importType(importType)
                .success(true)
                .totalCount(total)
                .importedCount(imported)
                .skippedCount(skipped)
                .failedCount(0)
                .importTime(LocalDateTime.now())
                .build();
    }

    /**
     * 创建失败结果
     */
    public static DndImportResult error(String importType, String errorMessage) {
        return DndImportResult.builder()
                .importType(importType)
                .success(false)
                .errorMessage(errorMessage)
                .importTime(LocalDateTime.now())
                .build();
    }
}

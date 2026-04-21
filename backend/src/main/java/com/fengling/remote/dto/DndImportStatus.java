package com.fengling.remote.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DND数据导入状态DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DndImportStatus {

    /**
     * 物品总数
     */
    private Long totalItems;

    /**
     * 职业特性总数
     */
    private Long totalClassFeatures;

    /**
     * 是否正在导入中
     */
    private Boolean isImporting;

    /**
     * 当前导入类型
     */
    private String currentImportType;

    /**
     * 当前导入进度（0-100）
     */
    private Integer progress;

    /**
     * 导入功能是否启用
     */
    private Boolean importEnabled;
}

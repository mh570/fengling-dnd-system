package com.fengling.remote.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 场景模型配置 DTO
 */
@Data
public class SceneModelConfigDTO {

    private Long id;
    private String sceneType;
    private String sceneName;
    private String sceneDescription;
    private String providerKey;
    private String modelName;
    private Boolean isActive;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;

    /**
     * 可用的模型列表（用于前端下拉选择）
     */
    private java.util.List<ProviderOptionDTO> availableProviders;

    @Data
    public static class ProviderOptionDTO {
        private String key;
        private String name;
        private String icon;
        private String description;
    }
}

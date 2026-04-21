package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 场景模型配置 - 用于前端动态修改场景路由配置
 */
@Data
@Entity
@Table(name = "scene_model_config")
public class SceneModelConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 场景类型: EMOTIONAL, ROMANCE, ADULT, DND, DM, NORMAL, DEFAULT
     */
    @Column(name = "scene_type", nullable = false, unique = true, length = 50)
    private String sceneType;

    /**
     * 场景显示名称
     */
    @Column(name = "scene_name", length = 100)
    private String sceneName;

    /**
     * 场景描述
     */
    @Column(name = "scene_description", length = 500)
    private String sceneDescription;

    /**
     * 使用的模型 provider key
     */
    @Column(name = "provider_key", nullable = false, length = 50)
    private String providerKey;

    /**
     * 模型显示名称
     */
    @Column(name = "model_name", length = 100)
    private String modelName;

    /**
     * 是否启用
     */
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    /**
     * 排序优先级
     */
    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "created_by", length = 50)
    private String createdBy;

    @Column(name = "updated_by", length = 50)
    private String updatedBy;
}

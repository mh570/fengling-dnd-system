package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * AI模型路由配置实体
 * 支持场景和关系类型的动态路由
 *
 * 路由优先级：
 * 1. 角色指定的 preferredModel
 * 2. 关系类型 + 场景 的特定路由
 * 3. 场景的默认路由
 * 4. 系统默认模型
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "ai_model_routing")
public class AiModelRoute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 场景类型
     * NORMAL - 普通对话
     * EMOTIONAL - 情感对话
     * ROMANCE - 恋人对话
     * ADULT - 成人/亲密场景
     * DND - DND战斗/剧情
     * CREATIVE - 创意写作
     */
    @Column(nullable = false, length = 50)
    private String sceneType;

    /**
     * 关系类型（可选）
     * LOVER - 恋人
     * FRIEND - 朋友
     * ENEMY - 敌人
     * 空字符串表示不限定关系
     */
    @Column(length = 50)
    private String relationType = "";

    /**
     * 模型名称
     * qwen / deepseek / dolphin-mistral / hermes3 / qwen2.5-1.5b-sex
     */
    @Column(nullable = false, length = 100)
    private String modelName;

    /**
     * 提供商
     * qwen - 通义千问
     * deepseek - DeepSeek
     * ollama - 本地Ollama
     * siliconflow - 硅基流动
     */
    @Column(nullable = false, length = 50)
    private String provider;

    /**
     * 温度参数 0.0-2.0
     */
    @Builder.Default
    @Column(precision = 3, scale = 2)
    private BigDecimal temperature = BigDecimal.valueOf(0.7);

    /**
     * 最大token数
     */
    @Builder.Default
    private Integer maxTokens = 4096;

    /**
     * 优先级（数字越大优先级越高）
     */
    @Builder.Default
    private Integer priority = 0;

    /**
     * 是否启用
     */
    @Builder.Default
    private Boolean isActive = true;

    /**
     * 描述
     */
    private String description;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (updatedAt == null) updatedAt = LocalDateTime.now();
        if (isActive == null) isActive = true;
        if (temperature == null) temperature = BigDecimal.valueOf(0.7);
        if (maxTokens == null) maxTokens = 4096;
        if (priority == null) priority = 0;
        if (relationType == null) relationType = "";
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * 获取API端点URL
     */
    public String getApiEndpoint() {
        return switch (provider.toLowerCase()) {
            case "qwen" -> "https://dashscope.aliyuncs.com/compatible-mode/v1";
            case "deepseek" -> "https://api.deepseek.com/v1";
            case "siliconflow" -> "https://api.siliconflow.cn/v1";
            case "ollama" -> "http://10.40.147.6:11434";
            default -> "";
        };
    }

    /**
     * 是否为本地Ollama模型
     */
    public boolean isOllama() {
        return "ollama".equalsIgnoreCase(provider);
    }
}

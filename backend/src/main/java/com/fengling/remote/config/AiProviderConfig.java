package com.fengling.remote.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * AI 多模型配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "ai")
public class AiProviderConfig {

    private String defaultProvider = "deepseek";
    private Map<String, ProviderSettings> providers = new HashMap<>();
    
    /**
     * 场景路由配置：场景 → 模型provider映射
     * 可在 application.yml 中配置，覆盖默认行为
     * 
     * 示例：
     *   scene-routing:
     *     EMOTIONAL: qwen
     *     ROMANCE: ollama
     *     DND: deepseek
     */
    private Map<String, String> sceneRouting = new HashMap<>();

    @Data
    public static class ProviderSettings {
        private String name;
        private String apiKey;
        private String baseUrl;
        private String model;
        private int maxTokens = 4096;
        private double temperature = 0.7;
        private String icon;

        /** 是否已配置 API Key */
        public boolean isConfigured() {
            return apiKey != null && !apiKey.isBlank();
        }

        /** 获取 API 地址（处理已有 /v1 前缀的情况） */
        public String getApiUrl() {
            String base = baseUrl != null ? baseUrl : "";
            if (base.endsWith("/")) base = base.substring(0, base.length() - 1);
            if (base.endsWith("/v1") || base.endsWith("/v1/")) {
                return base + "/chat/completions";
            }
            return base + "/v1/chat/completions";
        }
    }

    /** 获取指定 provider 的配置 */
    public ProviderSettings getProvider(String providerId) {
        ProviderSettings settings = providers.get(providerId);
        if (settings == null) {
            settings = providers.get(defaultProvider);
        }
        return settings;
    }

    /** 获取默认 provider 配置 */
    public ProviderSettings getDefaultProvider() {
        return providers.get(defaultProvider);
    }

    /** 获取指定 provider 配置（getProvider 的别名） */
    public ProviderSettings getSettings(String providerId) {
        return getProvider(providerId);
    }

    /** 获取默认 provider 的 ID */
    public String getDefaultProviderKey() {
        return defaultProvider;
    }

    /** 获取所有可用的 provider 列表（前端展示用） */
    public Map<String, ProviderSettings> getAllProviders() {
        return providers;
    }
    
    /**
     * 获取场景路由映射
     */
    public Map<String, String> getSceneRouting() {
        return sceneRouting;
    }
    
    /**
     * 根据场景获取对应的provider key（支持配置覆盖）
     */
    public String getProviderKeyForScene(String scene) {
        if (sceneRouting != null && sceneRouting.containsKey(scene)) {
            return sceneRouting.get(scene);
        }
        // 返回默认provider
        return defaultProvider;
    }
}

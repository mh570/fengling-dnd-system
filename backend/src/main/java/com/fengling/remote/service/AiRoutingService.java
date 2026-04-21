package com.fengling.remote.service;

import com.fengling.remote.config.AiProviderConfig;
import com.fengling.remote.entity.AiModelRoute;
import com.fengling.remote.repository.AiModelRouteRepository;
import lombok.Data;
import lombok.Builder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * AI模型路由服务
 *
 * 功能：
 * 1. 根据场景和关系类型动态选择AI模型
 * 2. 支持角色指定的 preferredModel
 * 3. 配置化路由规则，优先使用 application.yml 配置
 * 4. 数据库表作为可选覆盖
 *
 * 路由优先级：
 * 1. 角色 preferredModel（最高优先级）
 * 2. application.yml 中的 ai.scene-routing 配置
 * 3. 数据库表 ai_model_routing（可选覆盖）
 * 4. 系统默认模型
 *
 * @author 凌
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiRoutingService {

    private final AiModelRouteRepository routeRepository;
    private final AiProviderConfig providerConfig;

    // ==================== 场景类型常量 ====================

    /** 普通对话场景 */
    public static final String SCENE_NORMAL = "NORMAL";

    /** 情感对话场景 */
    public static final String SCENE_EMOTIONAL = "EMOTIONAL";

    /** 恋人对话场景 */
    public static final String SCENE_ROMANCE = "ROMANCE";

    /** 成人/亲密场景 */
    public static final String SCENE_ADULT = "ADULT";

    /** DND战斗/剧情场景 */
    public static final String SCENE_DND = "DND";

    /** DM主持场景 */
    public static final String SCENE_DM = "DM";

    /** 创意写作场景 */
    public static final String SCENE_CREATIVE = "CREATIVE";

    // ==================== 关系类型常量 ====================

    /** 恋人关系 */
    public static final String RELATION_LOVER = "LOVER";

    /** 朋友关系 */
    public static final String RELATION_FRIEND = "FRIEND";

    /** 敌对关系 */
    public static final String RELATION_ENEMY = "ENEMY";

    /** 中立关系 */
    public static final String RELATION_NEUTRAL = "NEUTRAL";

    private final SceneModelConfigService sceneModelConfigService;

    /**
     * 根据场景和关系解析路由
     *
     * 优先级：
     * 1. 角色 preferredModel
     * 2. 数据库 scene_model_config 配置（前端可动态修改）
     * 3. application.yml scene-routing 配置
     * 4. 旧数据库表 ai_model_routing（兼容）
     * 5. 系统默认
     *
     * @param sceneType 场景类型
     * @param relationType 关系类型（可为空）
     * @param preferredModel 角色偏好的模型（优先使用）
     * @return 路由结果
     */
    public RouteResult resolveRoute(String sceneType, String relationType, String preferredModel) {
        // 1. 检查角色是否有指定的 preferredModel
        if (preferredModel != null && !preferredModel.isBlank()) {
            RouteResult preferredResult = buildRouteFromProviderConfig(preferredModel, "PREFERRED");
            if (preferredResult != null) {
                log.info("路由[角色偏好]: scene={}, model={}", sceneType, preferredModel);
                return preferredResult;
            }
            // 如果 providerConfig 中没有，尝试从数据库查找
            AiModelRoute modelConfig = findModelRoute(preferredModel);
            if (modelConfig != null) {
                log.info("路由[角色偏好/数据库]: scene={}, model={}", sceneType, preferredModel);
                return convertToRouteResult(modelConfig, "PREFERRED");
            }
        }

        // 2. 关系类型路由（恋人优先使用 ROMANCE 场景配置）
        String effectiveScene = sceneType;
        if (RELATION_LOVER.equalsIgnoreCase(relationType)) {
            effectiveScene = SCENE_ROMANCE;
            log.debug("恋人关系，切换场景: {} -> {}", sceneType, SCENE_ROMANCE);
        }

        // 3. 优先使用数据库中的 scene_model_config 配置（前端可动态修改）
        Map<String, String> dbRouting = sceneModelConfigService.getEffectiveSceneRouting();
        if (dbRouting.containsKey(effectiveScene)) {
            String dbProvider = dbRouting.get(effectiveScene);
            RouteResult dbResult = buildRouteFromProviderConfig(dbProvider, "DB_CONFIG");
            if (dbResult != null) {
                log.info("路由[数据库配置]: scene={} -> provider={}", effectiveScene, dbProvider);
                return dbResult;
            }
        }

        // 4. 使用 application.yml 中的 scene-routing 配置
        String configuredProvider = providerConfig.getProviderKeyForScene(effectiveScene);
        if (configuredProvider != null && !configuredProvider.isBlank()) {
            RouteResult configResult = buildRouteFromProviderConfig(configuredProvider, "CONFIG");
            if (configResult != null) {
                log.info("路由[配置]: scene={} -> provider={}", effectiveScene, configuredProvider);
                return configResult;
            }
        }

        // 5. 旧数据库表作为兼容覆盖
        Optional<AiModelRoute> dbRoute = routeRepository.findBestRoute(effectiveScene, relationType);
        if (dbRoute.isPresent()) {
            AiModelRoute route = dbRoute.get();
            log.info("路由[旧数据库]: scene={} -> model={}", effectiveScene, route.getModelName());
            return convertToRouteResult(route, "DATABASE");
        }

        // 6. 降级到系统默认
        AiProviderConfig.ProviderSettings defaultProvider = providerConfig.getDefaultProvider();
        String defaultProviderKey = providerConfig.getDefaultProviderKey();
        log.warn("路由[默认]: scene={} -> provider={}", effectiveScene, defaultProviderKey);
        return RouteResult.builder()
                .modelName(defaultProvider.getModel())
                .provider(defaultProviderKey)
                .temperature(BigDecimal.valueOf(defaultProvider.getTemperature()))
                .maxTokens(defaultProvider.getMaxTokens())
                .routeType("DEFAULT")
                .build();
    }

    /**
     * 根据场景解析路由（简化版）
     */
    public RouteResult resolveRoute(String sceneType) {
        return resolveRoute(sceneType, "", null);
    }

    /**
     * 从 AiProviderConfig 构建路由结果
     */
    private RouteResult buildRouteFromProviderConfig(String providerKey, String routeType) {
        AiProviderConfig.ProviderSettings settings = providerConfig.getProvider(providerKey);
        if (settings == null) {
            return null;
        }
        return RouteResult.builder()
                .modelName(settings.getModel())
                .provider(providerKey)
                .temperature(BigDecimal.valueOf(settings.getTemperature()))
                .maxTokens(settings.getMaxTokens())
                .routeType(routeType)
                .build();
    }

    /**
     * 将 AiModelRoute 转换为 RouteResult
     */
    private RouteResult convertToRouteResult(AiModelRoute route, String routeType) {
        return RouteResult.builder()
                .modelName(route.getModelName())
                .provider(route.getProvider())
                .temperature(route.getTemperature())
                .maxTokens(route.getMaxTokens())
                .routeType(routeType)
                .build();
    }

    /**
     * 获取模型配置详情（优先从 providerConfig 查找）
     */
    public AiModelRoute findModelRoute(String modelName) {
        // 1. 先从 providerConfig 查找
        AiProviderConfig.ProviderSettings settings = providerConfig.getProvider(modelName);
        if (settings != null) {
            return AiModelRoute.builder()
                    .modelName(settings.getModel())
                    .provider(modelName)
                    .temperature(BigDecimal.valueOf(settings.getTemperature()))
                    .maxTokens(settings.getMaxTokens())
                    .isActive(true)
                    .build();
        }
        // 2. 从数据库查找
        return routeRepository.findAll().stream()
                .filter(r -> r.getModelName().equalsIgnoreCase(modelName) && r.getIsActive())
                .findFirst()
                .orElse(null);
    }

    /**
     * 获取指定场景的所有可用模型（合并配置和数据库）
     */
    public List<AiModelRoute> getAvailableModels(String sceneType) {
        return routeRepository.findBySceneTypeAndIsActiveTrueOrderByPriorityDesc(sceneType);
    }

    /**
     * 获取所有启用的路由配置
     */
    public List<AiModelRoute> getAllActiveRoutes() {
        return routeRepository.findByIsActiveTrueOrderByPriorityDesc();
    }

    /**
     * 获取指定模型的API端点（优先从 providerConfig 获取）
     */
    public String getModelEndpoint(String modelName) {
        // 1. 先从 providerConfig 查找
        for (String key : providerConfig.getAllProviders().keySet()) {
            AiProviderConfig.ProviderSettings settings = providerConfig.getProvider(key);
            if (settings != null && settings.getModel().equalsIgnoreCase(modelName)) {
                return settings.getApiUrl();
            }
        }
        // 2. 从数据库查找
        AiModelRoute route = findModelRoute(modelName);
        if (route != null) {
            return route.getApiEndpoint();
        }
        // 3. 回退到默认
        return providerConfig.getDefaultProvider().getApiUrl();
    }

    /**
     * 检查模型是否为Ollama本地模型
     */
    public boolean isOllamaModel(String modelName) {
        // 1. 先从 providerConfig 查找
        for (String key : providerConfig.getAllProviders().keySet()) {
            AiProviderConfig.ProviderSettings settings = providerConfig.getProvider(key);
            if (settings != null && settings.getModel().equalsIgnoreCase(modelName)) {
                return "ollama".equalsIgnoreCase(key) || key.startsWith("ollama");
            }
        }
        // 2. 从数据库查找
        AiModelRoute route = findModelRoute(modelName);
        return route != null && route.isOllama();
    }

    /**
     * 路由结果
     */
    @Data
    @Builder
    public static class RouteResult {
        /** 模型名称 */
        private String modelName;

        /** 提供商 */
        private String provider;

        /** 温度参数 */
        private BigDecimal temperature;

        /** 最大token数 */
        private Integer maxTokens;

        /** 路由类型：PREFERRED/CONFIG/DATABASE/DEFAULT */
        private String routeType;

        /** 是否为Ollama本地模型 */
        public boolean isOllama() {
            return "ollama".equalsIgnoreCase(provider) || provider.startsWith("ollama");
        }
    }
}

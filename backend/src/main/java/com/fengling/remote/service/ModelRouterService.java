package com.fengling.remote.service;

import com.fengling.remote.config.AiProviderConfig;
import com.fengling.remote.entity.CharacterRelation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * AI 模型路由服务
 * 根据场景自动选择合适的模型
 * 数据库配置优先级最高，支持前端动态修改
 *
 * @author 凌
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelRouterService {

    private final AiProviderConfig aiProviderConfig;
    private final SceneModelConfigService sceneModelConfigService;

    // ========== 场景常量 ==========
    public static final String SCENE_EMOTIONAL = "EMOTIONAL";    // 普通情感场景
    public static final String SCENE_ROMANCE = "ROMANCE";         // 18+亲密场景
    public static final String SCENE_DND = "DND";                 // D&D跑团场景
    public static final String SCENE_ADULT = "ADULT";            // 成人场景
    public static final String SCENE_DM = "DM";                  // DM主持场景
    public static final String SCENE_DEFAULT = "DEFAULT";        // 默认场景
    
    // ========== 默认模型配置键名（当 sceneRouting 未配置时使用）==========
    private static final String MODEL_KEY_EMOTIONAL = "qwen";          // 普通情感 → 通义千问
    private static final String MODEL_KEY_ROMANCE = "qwen";           // 亲密场景 → 通义千问
    private static final String MODEL_KEY_DND = "qwen";                // D&D场景 → 通义千问
    private static final String MODEL_KEY_DM = "qwen";                 // DM场景 → 通义千问
    private static final String MODEL_KEY_DEFAULT = "qwen";            // 默认 → 通义千问

    /**
     * 根据场景获取模型配置
     */
    public AiProviderConfig.ProviderSettings getModelForScene(String scene) {
        return getModelForSceneWithPreference(scene, null);
    }
    
    /**
     * 根据场景获取模型配置（支持角色偏好覆盖）
     * @param scene 场景类型
     * @param preferredModel 角色偏好的模型provider key（可为空）
     */
    public AiProviderConfig.ProviderSettings getModelForSceneWithPreference(String scene, String preferredModel) {
        String providerKey;
        
        // 1. 优先使用角色偏好模型
        if (preferredModel != null && !preferredModel.isBlank()) {
            providerKey = preferredModel;
            log.info("模型路由[角色偏好]: scene={} -> provider={} (覆盖场景路由)", scene, providerKey);
        } else {
            // 2. 使用场景路由
            providerKey = getProviderKeyForScene(scene);
            log.info("模型路由: scene={} -> provider={}", scene, providerKey);
        }
        
        AiProviderConfig.ProviderSettings settings = aiProviderConfig.getProvider(providerKey);

        if (settings == null) {
            log.warn("未找到模型配置: scene={}, providerKey={}, 使用默认", scene, providerKey);
            return aiProviderConfig.getDefaultProvider();
        }

        log.info("最终模型: provider={}, model={}", providerKey, settings.getModel());
        return settings;
    }

    /**
     * 根据恋人关系获取模型
     */
    public AiProviderConfig.ProviderSettings getModelForRelation(CharacterRelation relation) {
        if (relation == null) {
            return getModelForScene(SCENE_DEFAULT);
        }

        String relationType = relation.getRelationType();

        if (CharacterRelation.RELATION_LOVER.equals(relationType)) {
            String loverStatus = relation.getLoverStatus();

            // 亲密恋人状态 → 18+模型
            if (CharacterRelation.LOVER_NORMAL.equals(loverStatus)) {
                // 正常恋人 → 亲密场景
                return getModelForScene(SCENE_ROMANCE);
            }
            // 其他恋人状态（FORCED/ANXIOUS/FEARFUL）也走亲密场景
            return getModelForScene(SCENE_ROMANCE);
        }

        // 朋友/敌人/中立 → 普通情感
        return getModelForScene(SCENE_EMOTIONAL);
    }

    /**
     * 根据场景获取provider key（数据库配置 > application.yml > 默认映射）
     */
    private String getProviderKeyForScene(String scene) {
        if (scene == null) {
            scene = SCENE_DEFAULT;
        }
        scene = scene.toUpperCase();
        
        // 1. 优先从数据库读取场景路由配置（前端动态修改的配置）
        try {
            Map<String, String> effectiveRouting = sceneModelConfigService.getEffectiveSceneRouting();
            String dbProvider = effectiveRouting.get(scene);
            if (dbProvider != null && !dbProvider.isBlank()) {
                log.debug("场景路由[数据库]: {} -> {}", scene, dbProvider);
                return dbProvider;
            }
        } catch (Exception e) {
            log.warn("读取数据库场景配置失败，使用配置文件: {}", e.getMessage());
        }
        
        // 2. 从 application.yml 配置文件读取
        String configuredProvider = aiProviderConfig.getProviderKeyForScene(scene);
        if (configuredProvider != null && !configuredProvider.isBlank()) {
            log.debug("场景路由[配置文件]: {} -> {}", scene, configuredProvider);
            return configuredProvider;
        }
        
        // 3. 使用内置默认映射
        return switch (scene) {
            case SCENE_EMOTIONAL -> MODEL_KEY_EMOTIONAL;
            case SCENE_ROMANCE, SCENE_ADULT -> MODEL_KEY_ROMANCE;
            case SCENE_DND -> MODEL_KEY_DND;
            case SCENE_DM -> MODEL_KEY_DM;
            default -> MODEL_KEY_DEFAULT;
        };
    }

    /**
     * 获取恋人场景的模型（支持切换为成人模型）
     */
    public AiProviderConfig.ProviderSettings getRomanceModel() {
        // 检查配置文件是否有专门的成人模型配置
        AiProviderConfig.ProviderSettings adultProvider = aiProviderConfig.getProvider("adult");
        if (adultProvider != null && adultProvider.isConfigured()) {
            return adultProvider;
        }

        // 默认使用通义千问
        return getModelForScene(SCENE_ROMANCE);
    }

    /**
     * 获取模型名称（用于日志）
     */
    public String getModelNameForScene(String scene) {
        AiProviderConfig.ProviderSettings settings = getModelForScene(scene);
        return settings != null ? settings.getModel() : "unknown";
    }

    /**
     * 获取模型提供商名称
     */
    public String getProviderNameForScene(String scene) {
        AiProviderConfig.ProviderSettings settings = getModelForScene(scene);
        return settings != null ? settings.getName() : "unknown";
    }

    /**
     * 判断是否使用本地模型
     */
    public boolean isLocalModel(String scene) {
        String providerKey = getProviderKeyForScene(scene);
        return "ollama".equalsIgnoreCase(providerKey);
    }

    /**
     * 获取所有可用场景列表
     */
    public java.util.List<String> getAvailableScenes() {
        return java.util.List.of(
            SCENE_EMOTIONAL,
            SCENE_ROMANCE,
            SCENE_DND,
            SCENE_DM,
            SCENE_DEFAULT
        );
    }
}

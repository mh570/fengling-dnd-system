package com.fengling.remote.service;

import com.fengling.remote.config.AiProviderConfig;
import com.fengling.remote.dto.SceneModelConfigDTO;
import com.fengling.remote.dto.UpdateSceneModelRequest;
import com.fengling.remote.entity.SceneModelConfig;
import com.fengling.remote.repository.SceneModelConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 场景模型配置服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SceneModelConfigService {

    private final SceneModelConfigRepository configRepository;
    private final AiProviderConfig aiProviderConfig;

    // 场景定义（内置）
    private static final Map<String, SceneDefinition> SCENE_DEFINITIONS = new LinkedHashMap<>();

    static {
        SCENE_DEFINITIONS.put("EMOTIONAL", new SceneDefinition("EMOTIONAL", "情感场景", "普通情感对话、角色扮演", 1));
        SCENE_DEFINITIONS.put("ROMANCE", new SceneDefinition("ROMANCE", "恋人场景", "恋人亲密互动、浪漫剧情", 2));
        SCENE_DEFINITIONS.put("ADULT", new SceneDefinition("ADULT", "成人场景", "成人内容、18+剧情", 3));
        SCENE_DEFINITIONS.put("DND", new SceneDefinition("DND", "D&D跑团", "龙与地下城跑团、战斗", 4));
        SCENE_DEFINITIONS.put("DM", new SceneDefinition("DM", "DM主持", "地下城主叙事、剧情推进", 5));
        SCENE_DEFINITIONS.put("NORMAL", new SceneDefinition("NORMAL", "普通对话", "日常对话、无特殊场景", 6));
        SCENE_DEFINITIONS.put("DEFAULT", new SceneDefinition("DEFAULT", "默认场景", "未匹配场景时的默认模型", 7));
        SCENE_DEFINITIONS.put("SUGGESTIONS", new SceneDefinition("SUGGESTIONS", "AI建议生成", "DND快捷操作建议生成", 8));
    }

    /**
     * 初始化默认配置
     */
    @PostConstruct
    public void init() {
        log.info("初始化场景模型配置...");
        
        Map<String, String> sceneRouting = aiProviderConfig.getSceneRouting();
        
        for (Map.Entry<String, SceneDefinition> entry : SCENE_DEFINITIONS.entrySet()) {
            String sceneType = entry.getKey();
            SceneDefinition def = entry.getValue();
            
            configRepository.findBySceneType(sceneType).ifPresentOrElse(
                config -> {
                    // 已存在，检查是否需要同步 application.yml 的变更
                    String yamlProvider = sceneRouting.get(sceneType);
                    if (yamlProvider != null && !yamlProvider.equals(config.getProviderKey())) {
                        log.info("同步 application.yml 变更: {} -> {}", sceneType, yamlProvider);
                        config.setProviderKey(yamlProvider);
                        config.setModelName(getProviderDisplayName(yamlProvider));
                        configRepository.save(config);
                    }
                },
                () -> {
                    // 不存在，创建默认配置
                    String defaultProvider = sceneRouting.getOrDefault(sceneType, aiProviderConfig.getDefaultProviderKey());
                    SceneModelConfig config = new SceneModelConfig();
                    config.setSceneType(sceneType);
                    config.setSceneName(def.name);
                    config.setSceneDescription(def.description);
                    config.setProviderKey(defaultProvider);
                    config.setModelName(getProviderDisplayName(defaultProvider));
                    config.setIsActive(true);
                    config.setSortOrder(def.sortOrder);
                    configRepository.save(config);
                    log.info("创建默认场景配置: {} -> {}", sceneType, defaultProvider);
                }
            );
        }
    }

    /**
     * 获取所有场景配置
     */
    public List<SceneModelConfigDTO> getAllConfigs() {
        List<SceneModelConfig> configs = configRepository.findByIsActiveTrueOrderBySortOrderAsc();
        
        return configs.stream()
            .map(this::convertToDTO)
            .peek(dto -> dto.setAvailableProviders(getAvailableProviders()))
            .collect(Collectors.toList());
    }

    /**
     * 获取单个场景配置
     */
    public SceneModelConfigDTO getConfig(String sceneType) {
        SceneModelConfig config = configRepository.findBySceneType(sceneType)
            .orElseThrow(() -> new IllegalArgumentException("场景类型不存在: " + sceneType));
        
        SceneModelConfigDTO dto = convertToDTO(config);
        dto.setAvailableProviders(getAvailableProviders());
        return dto;
    }

    /**
     * 更新场景模型配置
     */
    @Transactional
    public SceneModelConfigDTO updateConfig(UpdateSceneModelRequest request, String username) {
        SceneModelConfig config = configRepository.findBySceneType(request.getSceneType())
            .orElseThrow(() -> new IllegalArgumentException("场景类型不存在: " + request.getSceneType()));
        
        // 验证 provider 是否有效
        String providerKey = request.getProviderKey();
        if (!aiProviderConfig.getAllProviders().containsKey(providerKey)) {
            throw new IllegalArgumentException("无效的模型provider: " + providerKey);
        }
        
        config.setProviderKey(providerKey);
        config.setModelName(request.getModelName() != null ? request.getModelName() : getProviderDisplayName(providerKey));
        if (request.getIsActive() != null) {
            config.setIsActive(request.getIsActive());
        }
        config.setUpdatedBy(username);
        
        SceneModelConfig saved = configRepository.save(config);
        log.info("用户 {} 更新场景配置: {} -> {}", username, request.getSceneType(), providerKey);
        
        return convertToDTO(saved);
    }

    /**
     * 批量更新场景配置
     */
    @Transactional
    public List<SceneModelConfigDTO> batchUpdateConfigs(List<UpdateSceneModelRequest> requests, String username) {
        return requests.stream()
            .map(req -> updateConfig(req, username))
            .collect(Collectors.toList());
    }

    /**
     * 重置为 application.yml 默认配置
     */
    @Transactional
    public void resetToDefaults(String username) {
        Map<String, String> sceneRouting = aiProviderConfig.getSceneRouting();
        
        for (Map.Entry<String, SceneDefinition> entry : SCENE_DEFINITIONS.entrySet()) {
            String sceneType = entry.getKey();
            SceneDefinition def = entry.getValue();
            String defaultProvider = sceneRouting.getOrDefault(sceneType, aiProviderConfig.getDefaultProviderKey());
            
            configRepository.findBySceneType(sceneType).ifPresent(config -> {
                config.setProviderKey(defaultProvider);
                config.setModelName(getProviderDisplayName(defaultProvider));
                config.setIsActive(true);
                config.setUpdatedBy(username);
                configRepository.save(config);
            });
        }
        
        log.info("用户 {} 重置所有场景配置为默认值", username);
    }

    /**
     * 获取当前生效的场景路由映射（合并 application.yml 和数据库配置）
     * 数据库配置优先级更高
     */
    public Map<String, String> getEffectiveSceneRouting() {
        Map<String, String> routing = new HashMap<>();
        
        // 先加载 application.yml 配置
        routing.putAll(aiProviderConfig.getSceneRouting());
        
        // 数据库配置覆盖
        List<SceneModelConfig> configs = configRepository.findByIsActiveTrueOrderBySortOrderAsc();
        for (SceneModelConfig config : configs) {
            routing.put(config.getSceneType(), config.getProviderKey());
        }
        
        return routing;
    }

    /**
     * 获取可用的模型列表
     */
    public List<SceneModelConfigDTO.ProviderOptionDTO> getAvailableProviders() {
        return aiProviderConfig.getAllProviders().entrySet().stream()
            .map(entry -> {
                SceneModelConfigDTO.ProviderOptionDTO dto = new SceneModelConfigDTO.ProviderOptionDTO();
                dto.setKey(entry.getKey());
                dto.setName(entry.getValue().getName());
                dto.setIcon(entry.getValue().getIcon());
                dto.setDescription(entry.getValue().getModel());
                return dto;
            })
            .collect(Collectors.toList());
    }

    private SceneModelConfigDTO convertToDTO(SceneModelConfig config) {
        SceneModelConfigDTO dto = new SceneModelConfigDTO();
        dto.setId(config.getId());
        dto.setSceneType(config.getSceneType());
        dto.setSceneName(config.getSceneName());
        dto.setSceneDescription(config.getSceneDescription());
        dto.setProviderKey(config.getProviderKey());
        dto.setModelName(config.getModelName());
        dto.setIsActive(config.getIsActive());
        dto.setSortOrder(config.getSortOrder());
        dto.setCreatedAt(config.getCreatedAt());
        dto.setUpdatedAt(config.getUpdatedAt());
        dto.setCreatedBy(config.getCreatedBy());
        dto.setUpdatedBy(config.getUpdatedBy());
        return dto;
    }

    private String getProviderDisplayName(String providerKey) {
        AiProviderConfig.ProviderSettings settings = aiProviderConfig.getProvider(providerKey);
        return settings != null ? settings.getName() : providerKey;
    }

    private record SceneDefinition(String type, String name, String description, int sortOrder) {}
}

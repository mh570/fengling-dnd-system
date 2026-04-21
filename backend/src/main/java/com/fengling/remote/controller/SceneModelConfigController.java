package com.fengling.remote.controller;

import com.fengling.remote.dto.SceneModelConfigDTO;
import com.fengling.remote.dto.UpdateSceneModelRequest;
import com.fengling.remote.entity.ApiResponse;
import com.fengling.remote.service.SceneModelConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * 场景模型配置管理接口
 */
@Slf4j
@RestController
@RequestMapping("/api/scene-model-config")
@RequiredArgsConstructor
public class SceneModelConfigController {

    private final SceneModelConfigService configService;

    /**
     * 获取所有场景模型配置
     */
    @GetMapping("/list")
    public ApiResponse<List<SceneModelConfigDTO>> getAllConfigs() {
        return ApiResponse.success(configService.getAllConfigs());
    }

    /**
     * 获取单个场景配置
     */
    @GetMapping("/{sceneType}")
    public ApiResponse<SceneModelConfigDTO> getConfig(@PathVariable String sceneType) {
        return ApiResponse.success(configService.getConfig(sceneType));
    }

    /**
     * 更新场景模型配置
     */
    @PutMapping("/update")
    public ApiResponse<SceneModelConfigDTO> updateConfig(@Valid @RequestBody UpdateSceneModelRequest request) {
        String username = getCurrentUsername();
        return ApiResponse.success(configService.updateConfig(request, username));
    }

    /**
     * 批量更新场景配置
     */
    @PutMapping("/batch-update")
    public ApiResponse<List<SceneModelConfigDTO>> batchUpdateConfigs(
            @Valid @RequestBody List<UpdateSceneModelRequest> requests) {
        String username = getCurrentUsername();
        return ApiResponse.success(configService.batchUpdateConfigs(requests, username));
    }

    /**
     * 重置为默认配置
     */
    @PostMapping("/reset")
    public ApiResponse<String> resetToDefaults() {
        String username = getCurrentUsername();
        configService.resetToDefaults(username);
        return ApiResponse.success("已重置为默认配置");
    }

    /**
     * 获取当前生效的场景路由映射
     */
    @GetMapping("/effective-routing")
    public ApiResponse<Map<String, String>> getEffectiveRouting() {
        return ApiResponse.success(configService.getEffectiveSceneRouting());
    }

    /**
     * 获取可用的模型列表
     */
    @GetMapping("/available-providers")
    public ApiResponse<List<SceneModelConfigDTO.ProviderOptionDTO>> getAvailableProviders() {
        return ApiResponse.success(configService.getAvailableProviders());
    }

    private String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "system";
    }
}

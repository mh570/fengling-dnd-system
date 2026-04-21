package com.fengling.remote.controller;

import com.fengling.remote.dto.DndImportResult;
import com.fengling.remote.dto.DndImportStatus;
import com.fengling.remote.entity.ApiResponse;
import com.fengling.remote.service.DndDataImportService;
import com.fengling.remote.repository.DndItemRepository;
import com.fengling.remote.repository.DndClassFeatureRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * DND数据导入控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/dnd/import")
@RequiredArgsConstructor
public class DndDataImportController {

    private final DndDataImportService importService;
    private final DndItemRepository itemRepository;
    private final DndClassFeatureRepository featureRepository;

    @Value("${dnd.data.import.enabled:true}")
    private boolean importEnabled;

    /**
     * 获取导入状态
     */
    @GetMapping("/status")
    public ApiResponse<DndImportStatus> getImportStatus() {
        long totalItems = itemRepository.count();
        long totalFeatures = featureRepository.count();

        DndImportStatus status = DndImportStatus.builder()
                .totalItems(totalItems)
                .totalClassFeatures(totalFeatures)
                .isImporting(false)
                .progress(0)
                .importEnabled(importEnabled)
                .build();

        return ApiResponse.success(status);
    }

    /**
     * 导入物品数据
     */
    @PostMapping("/items")
    @PreAuthorize("hasRole('ADMIN') or @dndImportPermissionChecker.checkImportEnabled()")
    public ApiResponse<DndImportResult> importItems() {
        if (!importEnabled) {
            return ApiResponse.error(403, "数据导入功能已禁用");
        }

        log.info("Starting items import via API");
        DndImportResult result = importService.importItems();

        if (result.getSuccess()) {
            return ApiResponse.success(result);
        } else {
            return ApiResponse.error(500, result.getErrorMessage());
        }
    }

    /**
     * 导入职业特性数据
     */
    @PostMapping("/features")
    @PreAuthorize("hasRole('ADMIN') or @dndImportPermissionChecker.checkImportEnabled()")
    public ApiResponse<DndImportResult> importClassFeatures() {
        if (!importEnabled) {
            return ApiResponse.error(403, "数据导入功能已禁用");
        }

        log.info("Starting class features import via API");
        DndImportResult result = importService.importClassFeatures();

        if (result.getSuccess()) {
            return ApiResponse.success(result);
        } else {
            return ApiResponse.error(500, result.getErrorMessage());
        }
    }

    /**
     * 导入所有数据（物品+职业特性）
     */
    @PostMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<String> importAll() {
        if (!importEnabled) {
            return ApiResponse.error(403, "数据导入功能已禁用");
        }

        log.info("Starting full import via API");

        new Thread(() -> {
            DndImportResult itemsResult = importService.importItems();
            log.info("Items import result: {}", itemsResult);

            DndImportResult featuresResult = importService.importClassFeatures();
            log.info("Features import result: {}", featuresResult);
        }).start();

        return ApiResponse.success("导入任务已启动，请稍后查看状态");
    }
}

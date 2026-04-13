package com.fengling.remote.controller;

import com.fengling.remote.entity.ApiResponse;
import com.fengling.remote.entity.TextMenu;
import com.fengling.remote.service.TextMenuService;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 文本菜单控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/text-menu")
@RequiredArgsConstructor
public class TextMenuController {

    private final TextMenuService textMenuService;

    /**
     * 获取所有文本菜单
     */
    @GetMapping
    public ApiResponse<List<TextMenu>> getAllMenus(Authentication auth) {
        return ApiResponse.success(textMenuService.getAllMenus(auth.getName()));
    }

    /**
     * 根据分类获取文本菜单
     */
    @GetMapping("/category")
    public ApiResponse<List<TextMenu>> getMenusByCategory(
            @RequestParam(required = false) String category,
            Authentication auth) {
        return ApiResponse.success(textMenuService.getMenusByCategory(auth.getName(), category));
    }

    /**
     * 创建文本菜单
     */
    @PostMapping
    public ApiResponse<TextMenu> createMenu(
            @Valid @RequestBody TextMenuRequest request,
            Authentication auth) {
        TextMenu menu = new TextMenu();
        menu.setTitle(request.getTitle());
        menu.setContent(request.getContent());
        menu.setCategory(request.getCategory());
        menu.setSortOrder(request.getSortOrder());
        
        return ApiResponse.success(textMenuService.createMenu(menu, auth.getName()));
    }

    /**
     * 更新文本菜单
     */
    @PutMapping("/{id}")
    public ApiResponse<TextMenu> updateMenu(
            @PathVariable Long id,
            @Valid @RequestBody TextMenuRequest request,
            Authentication auth) {
        TextMenu menu = new TextMenu();
        menu.setTitle(request.getTitle());
        menu.setContent(request.getContent());
        menu.setCategory(request.getCategory());
        menu.setSortOrder(request.getSortOrder());
        
        return ApiResponse.success(textMenuService.updateMenu(id, menu, auth.getName()));
    }

    /**
     * 删除文本菜单
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteMenu(@PathVariable Long id, Authentication auth) {
        textMenuService.deleteMenu(id, auth.getName());
        return ApiResponse.success(null);
    }

    @Data
    public static class TextMenuRequest {
        private String title;
        private String content;
        private String category;
        private Integer sortOrder;
    }
}
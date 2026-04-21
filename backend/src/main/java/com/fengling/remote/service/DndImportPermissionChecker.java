package com.fengling.remote.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * DND数据导入权限检查器
 */
@Component("dndImportPermissionChecker")
public class DndImportPermissionChecker {

    @Value("${dnd.data.import.enabled:true}")
    private boolean importEnabled;

    /**
     * 检查导入功能是否启用
     */
    public boolean checkImportEnabled() {
        return importEnabled;
    }

    /**
     * 检查当前用户是否有导入权限
     */
    public boolean hasImportPermission() {
        if (!importEnabled) {
            return false;
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        // 所有已登录用户都可以导入（当功能启用时）
        return true;
    }
}

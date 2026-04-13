package com.fengling.remote.service;

import com.fengling.remote.entity.TextMenu;
import com.fengling.remote.repository.TextMenuRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TextMenuService {

    private final TextMenuRepository textMenuRepository;

    /**
     * 获取所有文本菜单
     */
    public List<TextMenu> getAllMenus(String username) {
        return textMenuRepository.findByCreatedByOrderBySortOrderAsc(username);
    }

    /**
     * 根据分类获取文本菜单
     */
    public List<TextMenu> getMenusByCategory(String username, String category) {
        if (category == null || category.isEmpty()) {
            return textMenuRepository.findByCreatedByAndCategoryIsNullOrderBySortOrderAsc(username);
        }
        return textMenuRepository.findByCreatedByAndCategoryOrderBySortOrderAsc(username, category);
    }

    /**
     * 创建文本菜单
     */
    @Transactional
    public TextMenu createMenu(TextMenu menu, String username) {
        menu.setCreatedBy(username);
        return textMenuRepository.save(menu);
    }

    /**
     * 更新文本菜单
     */
    @Transactional
    public TextMenu updateMenu(Long id, TextMenu menu, String username) {
        TextMenu existing = textMenuRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("菜单不存在"));
        
        if (!existing.getCreatedBy().equals(username)) {
            throw new RuntimeException("无权限修改");
        }
        
        existing.setTitle(menu.getTitle());
        existing.setContent(menu.getContent());
        existing.setCategory(menu.getCategory());
        existing.setSortOrder(menu.getSortOrder());
        
        return textMenuRepository.save(existing);
    }

    /**
     * 删除文本菜单
     */
    @Transactional
    public void deleteMenu(Long id, String username) {
        TextMenu existing = textMenuRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("菜单不存在"));
        
        if (!existing.getCreatedBy().equals(username)) {
            throw new RuntimeException("无权限删除");
        }
        
        textMenuRepository.delete(existing);
    }
}
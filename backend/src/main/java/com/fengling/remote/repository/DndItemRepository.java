package com.fengling.remote.repository;

import com.fengling.remote.entity.DndItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * DND物品数据访问层
 */
@Repository
public interface DndItemRepository extends JpaRepository<DndItem, Long> {

    /**
     * 根据物品ID查找
     */
    Optional<DndItem> findByItemId(String itemId);

    /**
     * 判断物品是否存在
     */
    boolean existsByItemId(String itemId);

    /**
     * 根据类型查找物品
     */
    java.util.List<DndItem> findByType(String type);

    /**
     * 根据关键词搜索物品（名称或描述）
     */
    @org.springframework.data.jpa.repository.Query("SELECT d FROM DndItem d WHERE d.name LIKE %:keyword% OR d.description LIKE %:keyword%")
    java.util.List<DndItem> search(String keyword);
}

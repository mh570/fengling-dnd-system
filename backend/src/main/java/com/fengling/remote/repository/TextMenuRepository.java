package com.fengling.remote.repository;

import com.fengling.remote.entity.TextMenu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TextMenuRepository extends JpaRepository<TextMenu, Long> {
    
    List<TextMenu> findByCreatedByOrderBySortOrderAsc(String createdBy);
    
    List<TextMenu> findByCreatedByAndCategoryOrderBySortOrderAsc(String createdBy, String category);
    
    List<TextMenu> findByCreatedByAndCategoryIsNullOrderBySortOrderAsc(String createdBy);
}
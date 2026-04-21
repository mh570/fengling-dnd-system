package com.fengling.remote.repository;

import com.fengling.remote.entity.DndClassFeature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 职业特性数据访问层
 */
@Repository
public interface DndClassFeatureRepository extends JpaRepository<DndClassFeature, Long> {

    /**
     * 根据职业、等级、特性名称查找
     */
    Optional<DndClassFeature> findByClassNameAndLevelAndFeatureName(String className, Integer level, String featureName);

    /**
     * 判断特性是否存在
     */
    boolean existsByClassNameAndLevelAndFeatureName(String className, Integer level, String featureName);

    /**
     * 根据职业查找所有特性
     */
    List<DndClassFeature> findByClassNameOrderByLevelAsc(String className);

    /**
     * 根据职业和等级查找特性
     */
    List<DndClassFeature> findByClassNameAndLevel(String className, Integer level);
}

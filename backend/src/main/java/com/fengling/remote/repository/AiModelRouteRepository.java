package com.fengling.remote.repository;

import com.fengling.remote.entity.AiModelRoute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * AI模型路由配置 Repository
 */
@Repository
public interface AiModelRouteRepository extends JpaRepository<AiModelRoute, Long> {

    /**
     * 获取所有启用的路由，按优先级排序
     */
    List<AiModelRoute> findByIsActiveTrueOrderByPriorityDesc();

    /**
     * 根据场景类型获取启用的路由
     */
    List<AiModelRoute> findBySceneTypeAndIsActiveTrueOrderByPriorityDesc(String sceneType);

    /**
     * 根据场景和关系获取路由
     */
    Optional<AiModelRoute> findBySceneTypeAndRelationTypeAndIsActiveTrue(
            String sceneType, String relationType);

    /**
     * 根据场景获取路由（忽略关系）
     */
    Optional<AiModelRoute> findFirstBySceneTypeAndIsActiveTrueOrderByPriorityDesc(String sceneType);

    /**
     * 获取指定场景的最高优先级路由
     */
    @Query("SELECT r FROM AiModelRoute r WHERE r.sceneType = :sceneType " +
           "AND (r.relationType = :relationType OR r.relationType = '') " +
           "AND r.isActive = true ORDER BY r.priority DESC LIMIT 1")
    Optional<AiModelRoute> findBestRoute(
            @Param("sceneType") String sceneType,
            @Param("relationType") String relationType);

    /**
     * 获取所有模型名称
     */
    @Query("SELECT DISTINCT r.modelName FROM AiModelRoute r WHERE r.isActive = true")
    List<String> findAllActiveModelNames();

    /**
     * 获取所有启用的提供商
     */
    @Query("SELECT DISTINCT r.provider FROM AiModelRoute r WHERE r.isActive = true")
    List<String> findAllActiveProviders();
}

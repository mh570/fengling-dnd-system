package com.fengling.remote.repository;

import com.fengling.remote.entity.SceneModelConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SceneModelConfigRepository extends JpaRepository<SceneModelConfig, Long> {

    /**
     * 根据场景类型查找配置
     */
    Optional<SceneModelConfig> findBySceneType(String sceneType);

    /**
     * 查找所有启用的配置
     */
    List<SceneModelConfig> findByIsActiveTrueOrderBySortOrderAsc();

    /**
     * 检查场景类型是否已存在
     */
    boolean existsBySceneType(String sceneType);
}

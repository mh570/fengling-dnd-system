package com.fengling.remote.repository;

import com.fengling.remote.entity.DndCombat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * DND 战斗会话数据访问层
 */
@Repository
public interface DndCombatRepository extends JpaRepository<DndCombat, Long> {

    /**
     * 根据会话ID查找战斗
     */
    Optional<DndCombat> findBySessionId(String sessionId);

    /**
     * 获取会话当前战斗
     */
    @Query("SELECT c FROM DndCombat c WHERE c.sessionId = :sessionId AND c.status IN ('ACTIVE', 'PAUSED')")
    Optional<DndCombat> findActiveBySessionId(@Param("sessionId") String sessionId);

    /**
     * 获取会话所有战斗历史
     */
    List<DndCombat> findBySessionIdOrderByCreatedAtDesc(String sessionId);

    /**
     * 检查是否有进行中的战斗
     */
    boolean existsBySessionIdAndStatusIn(String sessionId, List<String> statuses);

    /**
     * 结束会话所有战斗
     */
    @Modifying
    @Query("UPDATE DndCombat c SET c.status = 'ENDED', c.endedAt = CURRENT_TIMESTAMP WHERE c.sessionId = :sessionId AND c.status IN ('ACTIVE', 'PAUSED')")
    int endAllCombats(@Param("sessionId") String sessionId);
}

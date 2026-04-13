package com.fengling.remote.repository;

import com.fengling.remote.entity.DndCondition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * DND 条件状态数据访问层
 */
@Repository
public interface DndConditionRepository extends JpaRepository<DndCondition, Long> {

    /**
     * 获取角色所有有效状态
     */
    List<DndCondition> findBySessionIdAndCharacterId(String sessionId, String characterId);

    /**
     * 获取会话中所有有效状态
     */
    List<DndCondition> findBySessionId(String sessionId);

    /**
     * 检查角色是否有特定状态
     */
    boolean existsBySessionIdAndCharacterIdAndConditionType(String sessionId, String characterId, String conditionType);

    /**
     * 查找特定状态
     */
    Optional<DndCondition> findBySessionIdAndCharacterIdAndConditionType(String sessionId, String characterId, String conditionType);

    /**
     * 删除角色特定状态
     */
    @Modifying
    @Query("DELETE FROM DndCondition c WHERE c.sessionId = :sessionId AND c.characterId = :characterId AND c.conditionType = :conditionType")
    void deleteBySessionIdAndCharacterIdAndConditionType(
            @Param("sessionId") String sessionId,
            @Param("characterId") String characterId,
            @Param("conditionType") String conditionType);

    /**
     * 删除角色所有状态
     */
    @Modifying
    @Query("DELETE FROM DndCondition c WHERE c.sessionId = :sessionId AND c.characterId = :characterId")
    void deleteAllBySessionIdAndCharacterId(
            @Param("sessionId") String sessionId,
            @Param("characterId") String characterId);

    /**
     * 清除会话所有状态（战斗结束）
     */
    @Modifying
    @Query("DELETE FROM DndCondition c WHERE c.sessionId = :sessionId")
    void deleteAllBySessionId(@Param("sessionId") String sessionId);

    /**
     * 减少所有状态1轮（回合结束时调用）
     */
    @Modifying
    @Query("UPDATE DndCondition c SET c.remainingRounds = c.remainingRounds - 1, c.updatedAt = CURRENT_TIMESTAMP WHERE c.sessionId = :sessionId AND c.remainingRounds > 0")
    int decrementRounds(@Param("sessionId") String sessionId);

    /**
     * 清除已失效的状态（remainingRounds <= 0 且不为永久）
     */
    @Modifying
    @Query("DELETE FROM DndCondition c WHERE c.sessionId = :sessionId AND c.remainingRounds <= 0 AND c.durationRounds > 0")
    int removeExpiredConditions(@Param("sessionId") String sessionId);
}

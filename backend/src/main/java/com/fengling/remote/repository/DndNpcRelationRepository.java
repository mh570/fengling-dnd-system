package com.fengling.remote.repository;

import com.fengling.remote.entity.DndNpcRelation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * DND NPC关系 Repository
 */
@Repository
public interface DndNpcRelationRepository extends JpaRepository<DndNpcRelation, Long> {

    /**
     * 查找会话中某NPC与某玩家的关系
     */
    Optional<DndNpcRelation> findBySessionIdAndCharacterIdAndUsername(
            String sessionId, String characterId, String username);

    /**
     * 查找玩家在某个会话中的所有NPC关系
     */
    List<DndNpcRelation> findBySessionIdAndUsernameOrderByLastInteractionAtDesc(
            String sessionId, String username);

    /**
     * 查找玩家与某NPC的所有关系
     */
    List<DndNpcRelation> findByCharacterIdAndUsername(String characterId, String username);

    /**
     * 检查关系是否存在
     */
    boolean existsBySessionIdAndCharacterIdAndUsername(
            String sessionId, String characterId, String username);

    /**
     * 更新印象值
     */
    @Modifying
    @Query("UPDATE DndNpcRelation r SET r.impression = :impression, " +
           "r.updatedAt = :now, r.lastInteractionAt = :now " +
           "WHERE r.sessionId = :sessionId AND r.characterId = :characterId AND r.username = :username")
    void updateImpression(@Param("sessionId") String sessionId,
                          @Param("characterId") String characterId,
                          @Param("username") String username,
                          @Param("impression") Integer impression,
                          @Param("now") LocalDateTime now);

    /**
     * 增加互动次数
     */
    @Modifying
    @Query("UPDATE DndNpcRelation r SET r.interactionCount = r.interactionCount + 1, " +
           "r.updatedAt = :now, r.lastInteractionAt = :now " +
           "WHERE r.sessionId = :sessionId AND r.characterId = :characterId AND r.username = :username")
    void incrementInteraction(@Param("sessionId") String sessionId,
                               @Param("characterId") String characterId,
                               @Param("username") String username,
                               @Param("now") LocalDateTime now);

    /**
     * 增加声望值
     */
    @Modifying
    @Query("UPDATE DndNpcRelation r SET r.reputation = r.reputation + :delta, " +
           "r.updatedAt = :now " +
           "WHERE r.sessionId = :sessionId AND r.characterId = :characterId AND r.username = :username")
    void addReputation(@Param("sessionId") String sessionId,
                       @Param("characterId") String characterId,
                       @Param("username") String username,
                       @Param("delta") Integer delta,
                       @Param("now") LocalDateTime now);

    /**
     * 增加已完成委托数
     */
    @Modifying
    @Query("UPDATE DndNpcRelation r SET r.questsCompleted = r.questsCompleted + 1, " +
           "r.reputation = r.reputation + :reputationBonus, " +
           "r.updatedAt = :now " +
           "WHERE r.sessionId = :sessionId AND r.characterId = :characterId AND r.username = :username")
    void completeQuest(@Param("sessionId") String sessionId,
                       @Param("characterId") String characterId,
                       @Param("username") String username,
                       @Param("reputationBonus") Integer reputationBonus,
                       @Param("now") LocalDateTime now);

    /**
     * 删除会话的所有关系
     */
    void deleteBySessionId(String sessionId);

    /**
     * 删除NPC的所有关系
     */
    void deleteByCharacterId(String characterId);

    /**
     * 删除玩家的所有关系
     */
    void deleteByUsername(String username);
}

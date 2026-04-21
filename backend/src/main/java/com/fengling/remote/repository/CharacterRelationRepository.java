package com.fengling.remote.repository;

import com.fengling.remote.entity.CharacterRelation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CharacterRelationRepository extends JpaRepository<CharacterRelation, String> {

    /** 查询用户的所有关系 */
    List<CharacterRelation> findByUsernameOrderByLastInteractionAtDesc(String username);

    /** 查询用户与特定角色的关系 */
    Optional<CharacterRelation> findByUsernameAndCharacterId(String username, String characterId);

    /** 查询角色的所有粉丝/用户 */
    List<CharacterRelation> findByCharacterIdOrderByIntimacyDesc(String characterId);

    /** 检查关系是否存在 */
    boolean existsByUsernameAndCharacterId(String username, String characterId);

    /** 更新亲密度 */
    @Modifying
    @Query("UPDATE CharacterRelation r SET r.intimacy = :intimacy, r.updatedAt = :now WHERE r.relationId = :id")
    void updateIntimacy(@Param("id") String relationId, @Param("intimacy") Integer intimacy, @Param("now") LocalDateTime now);

    /** 更新信任度 */
    @Modifying
    @Query("UPDATE CharacterRelation r SET r.trust = :trust, r.updatedAt = :now WHERE r.relationId = :id")
    void updateTrust(@Param("id") String relationId, @Param("trust") Integer trust, @Param("now") LocalDateTime now);

    /** 增加互动次数 */
    @Modifying
    @Query("UPDATE CharacterRelation r SET r.interactionCount = r.interactionCount + 1, r.lastInteractionAt = :now WHERE r.relationId = :id")
    void incrementInteraction(@Param("id") String relationId, @Param("now") LocalDateTime now);

    /** 增加消息数 */
    @Modifying
    @Query("UPDATE CharacterRelation r SET r.totalMessages = r.totalMessages + :count WHERE r.relationId = :id")
    void addMessageCount(@Param("id") String relationId, @Param("count") Integer count);

    /** 更新记忆 */
    @Modifying
    @Query("UPDATE CharacterRelation r SET r.memory = :memory, r.updatedAt = :now WHERE r.relationId = :id")
    void updateMemory(@Param("id") String relationId, @Param("memory") String memory, @Param("now") LocalDateTime now);

    /** 查询高亲密度关系 */
    @Query("SELECT r FROM CharacterRelation r WHERE r.username = :username AND r.intimacy >= :threshold ORDER BY r.intimacy DESC")
    List<CharacterRelation> findHighIntimacyByUser(@Param("username") String username, @Param("threshold") Integer threshold);

    /** 删除用户的所有关系 */
    void deleteByUsername(String username);

    /** 删除角色的所有关系 */
    void deleteByCharacterId(String characterId);

    /** 根据角色ID和用户名查询关系 */
    Optional<CharacterRelation> findByCharacterIdAndUsername(String characterId, String username);

    /** 根据角色ID查询关系（仅查询单个） */
    Optional<CharacterRelation> findByCharacterId(String characterId);
}

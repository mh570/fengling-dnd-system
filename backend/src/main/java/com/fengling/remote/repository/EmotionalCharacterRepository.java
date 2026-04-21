package com.fengling.remote.repository;

import com.fengling.remote.entity.EmotionalCharacter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmotionalCharacterRepository extends JpaRepository<EmotionalCharacter, String> {

    /** 根据来源查询 */
    List<EmotionalCharacter> findBySource(String source);

    /** 根据分类查询 */
    List<EmotionalCharacter> findByCategory(String category);

    /** 查询用户创建的角色 */
    List<EmotionalCharacter> findByCreatedBy(String createdBy);

    /** 查询公开角色 */
    List<EmotionalCharacter> findByIsPublicTrue();

    /** 根据名称搜索 */
    List<EmotionalCharacter> findByNameContainingIgnoreCase(String name);

    /** 根据标签查询 */
    @Query("SELECT e FROM EmotionalCharacter e WHERE e.tags LIKE %:tag%")
    List<EmotionalCharacter> findByTag(@Param("tag") String tag);

    /** 查询用户可用的角色（预设 + 用户自己创建的） */
    @Query("SELECT e FROM EmotionalCharacter e WHERE e.isActive = true AND (e.source = 'PRESET' OR e.createdBy = :username)")
    List<EmotionalCharacter> findAvailableByUser(@Param("username") String username);

    /** 增加使用次数 */
    @Modifying
    @Query("UPDATE EmotionalCharacter e SET e.usageCount = e.usageCount + 1 WHERE e.characterId = :id")
    void incrementUsageCount(@Param("id") String characterId);

    /** 根据分类和来源查询 */
    List<EmotionalCharacter> findByCategoryAndSource(String category, String source);
}

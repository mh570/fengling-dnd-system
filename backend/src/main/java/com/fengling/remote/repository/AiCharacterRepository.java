package com.fengling.remote.repository;

import com.fengling.remote.entity.AiCharacter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AiCharacterRepository extends JpaRepository<AiCharacter, String> {

    // 根据characterId查询
    java.util.Optional<AiCharacter> findByCharacterId(String characterId);

    // 根据类型查询
    List<AiCharacter> findByCharacterTypeAndIsActiveTrue(String characterType);

    // 根据来源查询
    List<AiCharacter> findBySourceAndIsActiveTrue(String source);

    // 根据分类查询
    List<AiCharacter> findByCategoryAndIsActiveTrue(String category);

    // 根据类型和分类查询
    List<AiCharacter> findByCharacterTypeAndCategoryAndIsActiveTrue(String characterType, String category);

    // 获取所有可用角色
    List<AiCharacter> findByIsActiveTrueOrderByCharacterTypeAscLevelDesc();

    // 模糊搜索名称
    @Query("SELECT c FROM AiCharacter c WHERE c.isActive = true AND c.name LIKE %?1%")
    List<AiCharacter> searchByName(String name);

    // 获取预设角色
    @Query("SELECT c FROM AiCharacter c WHERE c.source = 'PRESET' AND c.isActive = true")
    List<AiCharacter> findAllPresets();

    // 根据名称查询
    List<AiCharacter> findByName(String name);

    // 根据角色类型和创建者查询（同时返回用户创建的和无创建者的角色，用于DND角色查询）
    @org.springframework.data.jpa.repository.Query(
        "SELECT c FROM AiCharacter c WHERE c.characterType = :characterType AND (c.createdBy = :createdBy OR c.createdBy IS NULL) ORDER BY c.createdAt DESC")
    List<AiCharacter> findByCharacterTypeAndCreatedByOrderByCreatedAtDesc(String characterType, String createdBy);

    // 根据创建者查询
    @org.springframework.data.jpa.repository.Query(
        "SELECT c FROM AiCharacter c WHERE c.createdBy = :createdBy ORDER BY c.createdAt DESC")
    List<AiCharacter> findByCreatedByOrderByCreatedAtDesc(String createdBy);
}

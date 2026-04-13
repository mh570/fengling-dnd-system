package com.fengling.remote.repository;

import com.fengling.remote.entity.DndCharacter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DndCharacterRepository extends JpaRepository<DndCharacter, Long> {

    boolean existsByCharacterId(String characterId);

    List<DndCharacter> findByCreatedByOrderByCreatedAtDesc(String createdBy);

    List<DndCharacter> findByTypeAndCreatedByOrderByCreatedAtDesc(String type, String createdBy);

    java.util.Optional<DndCharacter> findByCharacterId(String characterId);

    List<DndCharacter> findBySessionId(String sessionId);

    List<DndCharacter> findBySessionIdAndCharacterIdIn(String sessionId, List<String> characterIds);

    // 根据名称查询
    List<DndCharacter> findByName(String name);

}

package com.fengling.remote.repository;

import com.fengling.remote.entity.DndCharacterItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DndCharacterItemRepository extends JpaRepository<DndCharacterItem, Long> {

    List<DndCharacterItem> findByCharacterId(String characterId);

    List<DndCharacterItem> findByCharacterIdAndEquipped(String characterId, Boolean equipped);

    Optional<DndCharacterItem> findByCharacterIdAndItemId(String characterId, String itemId);

    void deleteByCharacterId(String characterId);

    void deleteByCharacterIdAndItemId(String characterId, String itemId);
}

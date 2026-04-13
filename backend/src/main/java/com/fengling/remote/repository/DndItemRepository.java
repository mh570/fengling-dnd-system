package com.fengling.remote.repository;

import com.fengling.remote.entity.DndItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DndItemRepository extends JpaRepository<DndItem, Long> {

    Optional<DndItem> findByItemId(String itemId);

    List<DndItem> findByType(String type);

    List<DndItem> findByRarity(String rarity);

    @Query("SELECT i FROM DndItem i WHERE i.type = :type AND i.rarity = :rarity")
    List<DndItem> findByTypeAndRarity(String type, String rarity);

    @Query("SELECT i FROM DndItem i WHERE i.name LIKE %:keyword% OR i.description LIKE %:keyword%")
    List<DndItem> search(String keyword);

    List<DndItem> findByIsMagical(Boolean isMagical);
}

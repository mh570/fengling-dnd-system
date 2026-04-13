package com.fengling.remote.repository;

import com.fengling.remote.entity.DndCharacterFeature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DndCharacterFeatureRepository extends JpaRepository<DndCharacterFeature, Long> {

    List<DndCharacterFeature> findByCharacterId(String characterId);

    List<DndCharacterFeature> findByCharacterIdAndFeatureType(String characterId, String featureType);

    void deleteByCharacterId(String characterId);
}

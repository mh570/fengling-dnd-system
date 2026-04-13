package com.fengling.remote.repository;

import com.fengling.remote.entity.DndToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DndTokenRepository extends JpaRepository<DndToken, Long> {

    Optional<DndToken> findByTokenId(String tokenId);

    List<DndToken> findByMapIdOrderByCreatedAtAsc(String mapId);

    void deleteByMapId(String mapId);

    void deleteByCharacterId(String characterId);
}

package com.fengling.remote.repository;

import com.fengling.remote.entity.DndMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface DndMapRepository extends JpaRepository<DndMap, Long> {

    Optional<DndMap> findByMapId(String mapId);

    List<DndMap> findBySessionIdOrderByCreatedAtDesc(String sessionId);

    Optional<DndMap> findBySessionIdAndIsActiveTrue(String sessionId);

    @Modifying
    @Transactional
    @Query("UPDATE DndMap m SET m.isActive = false WHERE m.sessionId = :sessionId")
    void deactivateAllBySessionId(@Param("sessionId") String sessionId);

    @Modifying
    @Transactional
    void deleteBySessionId(String sessionId);
}

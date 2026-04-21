package com.fengling.remote.repository;

import com.fengling.remote.entity.DndMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DndMessageRepository extends JpaRepository<DndMessage, Long> {

    List<DndMessage> findBySessionIdOrderByCreatedAtAsc(String sessionId);

    List<DndMessage> findTop30BySessionIdOrderByCreatedAtDesc(String sessionId);

    List<DndMessage> findTop30BySessionIdOrderByCreatedAtAsc(String sessionId);

    long countBySessionId(String sessionId);

    @Modifying
    @Query("DELETE FROM DndMessage m WHERE m.sessionId = :sessionId")
    void deleteBySessionId(@Param("sessionId") String sessionId);
}

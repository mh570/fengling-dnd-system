package com.fengling.remote.repository;

import com.fengling.remote.entity.DndSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DndSessionRepository extends JpaRepository<DndSession, Long> {

    boolean existsBySessionId(String sessionId);

    Optional<DndSession> findBySessionId(String sessionId);

    List<DndSession> findByCreatedByOrderByUpdatedAtDesc(String createdBy);

    List<DndSession> findByStatusAndCreatedByOrderByUpdatedAtDesc(String status, String createdBy);
}

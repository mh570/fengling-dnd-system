package com.fengling.remote.repository;

import com.fengling.remote.entity.DndSyncLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DndSyncLogRepository extends JpaRepository<DndSyncLog, Long> {

    List<DndSyncLog> findBySessionIdOrderByCreatedAtDesc(String sessionId);

    List<DndSyncLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, String entityId);

    List<DndSyncLog> findBySyncTypeOrderByCreatedAtDesc(String syncType);
}

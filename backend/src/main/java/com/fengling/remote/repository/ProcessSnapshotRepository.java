package com.fengling.remote.repository;

import com.fengling.remote.entity.ProcessSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 进程快照 Repository
 */
@Repository
public interface ProcessSnapshotRepository extends JpaRepository<ProcessSnapshot, Long> {

    /** 查询指定时间之后的快照 */
    List<ProcessSnapshot> findBySnapshotTimeAfter(LocalDateTime time);

    /** 清理指定时间之前的旧快照 */
    @Modifying
    void deleteBySnapshotTimeBefore(LocalDateTime time);
}

package com.fengling.remote.repository;

import com.fengling.remote.entity.SysLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 系统日志 Repository
 */
@Repository
public interface SysLogRepository extends JpaRepository<SysLog, Long> {

    /** 按级别和模块查询，分页 */
    @Query("SELECT l FROM SysLog l WHERE " +
           "(:level IS NULL OR l.level = :level) AND " +
           "(:module IS NULL OR l.module = :module) AND " +
           "(:startTime IS NULL OR l.timestamp >= :startTime) AND " +
           "(:endTime IS NULL OR l.timestamp <= :endTime) " +
           "ORDER BY l.timestamp DESC")
    Page<SysLog> findFiltered(@Param("level") String level,
                              @Param("module") String module,
                              @Param("startTime") LocalDateTime startTime,
                              @Param("endTime") LocalDateTime endTime,
                              Pageable pageable);

    /** 查询最新 N 条日志 */
    List<SysLog> findTop50ByOrderByTimestampDesc();

    /** 清理过期日志 */
    long deleteByTimestampBefore(LocalDateTime before);

    /** 统计各级别数量 */
    @Query("SELECT l.level, COUNT(l) FROM SysLog l WHERE l.timestamp >= :since GROUP BY l.level")
    List<Object[]> countByLevelSince(@Param("since") LocalDateTime since);

    /** 清空所有日志 */
    @Modifying
    @Transactional
    @Query("DELETE FROM SysLog l")
    void deleteAllLogs();
}

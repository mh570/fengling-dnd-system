package com.fengling.remote.repository;

import com.fengling.remote.entity.ProtagonistContext;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 主角上下文 Repository
 */
@Repository
public interface ProtagonistContextRepository extends JpaRepository<ProtagonistContext, Long> {

    /**
     * 根据会话ID获取主角上下文
     */
    Optional<ProtagonistContext> findBySessionId(String sessionId);

    /**
     * 根据用户ID获取主角上下文列表
     */
    List<ProtagonistContext> findByUserId(String userId);

    /**
     * 根据会话ID和用户ID获取
     */
    Optional<ProtagonistContext> findBySessionIdAndUserId(String sessionId, String userId);

    /**
     * 检查会话是否有主角
     */
    boolean existsBySessionId(String sessionId);

    /**
     * 删除会话的主角上下文
     */
    void deleteBySessionId(String sessionId);
}

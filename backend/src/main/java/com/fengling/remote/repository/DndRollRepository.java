package com.fengling.remote.repository;

import com.fengling.remote.entity.DndRoll;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DndRollRepository extends JpaRepository<DndRoll, Long> {

    /**
     * 获取会话的骰子投掷历史
     */
    List<DndRoll> findBySessionIdOrderByCreatedAtDesc(String sessionId);

    /**
     * 获取用户在某会话的投掷记录
     */
    List<DndRoll> findBySessionIdAndUsernameOrderByCreatedAtDesc(String sessionId, String username);

    /**
     * 获取最近的投掷记录
     */
    List<DndRoll> findTop20BySessionIdOrderByCreatedAtDesc(String sessionId);

    /**
     * 按角色获取投掷历史
     */
    List<DndRoll> findBySessionIdAndCharacterIdOrderByCreatedAtDesc(String sessionId, String characterId);

    /**
     * 删除会话的所有投掷记录
     */
    void deleteBySessionId(String sessionId);
}

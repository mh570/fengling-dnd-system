package com.fengling.remote.repository;

import com.fengling.remote.entity.GameTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 游戏时间 Repository
 */
@Repository
public interface GameTimeRepository extends JpaRepository<GameTime, Long> {

    Optional<GameTime> findBySessionId(String sessionId);

    void deleteBySessionId(String sessionId);
}

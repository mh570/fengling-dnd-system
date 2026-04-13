package com.fengling.remote.repository;

import com.fengling.remote.entity.KugouUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface KuGouUserRepository extends JpaRepository<KugouUser, Long> {

    /**
     * 获取当前活跃的酷狗用户
     */
    Optional<KugouUser> findFirstByStatus(String status);

    /**
     * 获取所有活跃的酷狗用户
     */
    List<KugouUser> findByStatus(String status);

    /**
     * 根据用户名查找
     */
    Optional<KugouUser> findByUsername(String username);
}
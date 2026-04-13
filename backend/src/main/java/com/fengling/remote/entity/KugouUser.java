package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 酷狗用户账号信息
 */
@Data
@Entity
@Table(name = "kugou_user")
public class KugouUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 酷狗用户ID
     */
    @Column(name = "user_id")
    private String userId;

    /**
     * 用户名/手机号
     */
    @Column(name = "username")
    private String username;

    /**
     * 访问Token
     */
    @Column(name = "token", length = 1024)
    private String token;

    /**
     * 刷新Token
     */
    @Column(name = "refresh_token", length = 1024)
    private String refreshToken;

    /**
     * 用户昵称
     */
    @Column(name = "nickname")
    private String nickname;

    /**
     * 是否VIP
     */
    @Column(name = "is_vip")
    private Boolean isVip;

    /**
     * VIP过期时间
     */
    @Column(name = "vip_expire_time")
    private LocalDateTime vipExpireTime;

    /**
     * Cookie（用于VIP请求）
     */
    @Column(name = "cookie", length = 2048)
    private String cookie;

    /**
     * 创建时间
     */
    @Column(name = "create_time")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @Column(name = "update_time")
    private LocalDateTime updateTime;

    /**
     * 登录状态：active（活跃）、expired（过期）、error（错误）
     */
    @Column(name = "status")
    private String status;

    @PrePersist
    public void prePersist() {
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
        if (this.status == null) {
            this.status = "active";
        }
    }

    @PreUpdate
    public void preUpdate() {
        this.updateTime = LocalDateTime.now();
    }
}
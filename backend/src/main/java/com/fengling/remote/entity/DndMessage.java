package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DND 对话消息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dnd_messages")
public class DndMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属会话 ID */
    @Column(nullable = false, length = 50)
    private String sessionId;

    /** 发送角色 ID */
    @Column(nullable = false, length = 50)
    private String characterId;

    /** 发送角色名称 */
    @Column(nullable = false, length = 100)
    private String characterName;

    /** 发送角色类型: DM, NPC, PLAYER, SYSTEM */
    @Column(nullable = false, length = 20)
    private String characterType;

    /** 消息内容 */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** 玩家用户名（仅 PLAYER 类型） */
    private String username;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}

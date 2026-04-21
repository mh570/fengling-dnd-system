package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 情感角色实体 - 用于AI情感陪伴/角色扮演场景
 */
@Data
@Entity
@Table(name = "emotional_characters")
public class EmotionalCharacter {

    @Id
    @Column(name = "character_id")
    private String characterId;

    /** 角色名称 */
    @Column(name = "name", nullable = false)
    private String name;

    /** 头像URL */
    @Column(name = "avatar")
    private String avatar;

    /** 来源：PRESET-预设 / USER-用户创建 */
    @Column(name = "source")
    private String source;

    /** 分类：COMPANION-陪伴 / ROMANCE-恋爱 / FRIEND-朋友 / FANTASY-幻想 */
    @Column(name = "category")
    private String category;

    /** ========== 外貌描述 ========== */
    @Column(name = "appearance", columnDefinition = "TEXT")
    private String appearance; // 外貌详细描述（用于SD生成）

    /** ========== 性格设定 ========== */
    @Column(name = "personality", columnDefinition = "TEXT")
    private String personality; // 性格特点描述

    @Column(name = "speaking_style", columnDefinition = "TEXT")
    private String speakingStyle; // 说话风格/语气特点

    @Column(name = "hobbies", columnDefinition = "TEXT")
    private String hobbies; // 兴趣爱好

    @Column(name = "likes", columnDefinition = "TEXT")
    private String likes; // 喜欢的事物

    @Column(name = "dislikes", columnDefinition = "TEXT")
    private String dislikes; // 讨厌的事物

    /** ========== 背景设定 ========== */
    @Column(name = "background", columnDefinition = "TEXT")
    private String background; // 背景故事

    @Column(name = "scenario", columnDefinition = "TEXT")
    private String scenario; // 场景设定/相遇场景

    /** ========== AI设定 ========== */
    @Column(name = "system_prompt", columnDefinition = "TEXT")
    private String systemPrompt; // 系统提示词

    @Column(name = "greeting_message", columnDefinition = "TEXT")
    private String greetingMessage; // 打招呼的消息

    /** 年龄设定 */
    @Column(name = "age")
    private String age;

    /** 职业设定 */
    @Column(name = "occupation")
    private String occupation;

    /** 性格标签（逗号分隔） */
    @Column(name = "tags")
    private String tags;

    /** ========== 元数据 ========== */
    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "is_public")
    private Boolean isPublic; // 是否公开分享

    @Column(name = "usage_count")
    private Integer usageCount; // 被使用次数

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (updatedAt == null) updatedAt = LocalDateTime.now();
        if (isActive == null) isActive = true;
        if (isPublic == null) isPublic = false;
        if (usageCount == null) usageCount = 0;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

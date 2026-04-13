package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 音乐曲目
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "music_tracks")
public class MusicTrack {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 曲目唯一标识 */
    @Column(nullable = false, unique = true, length = 50)
    private String trackId;

    /** 歌曲名称 */
    @Column(nullable = false, length = 200)
    private String name;

    /** 艺术家 */
    @Column(length = 100)
    private String artist;

    /** 播放URL */
    @Column(nullable = false, length = 500)
    private String url;

    /** 时长（秒） */
    @Builder.Default
    private Integer duration = 0;

    /** 所属文件夹ID */
    @Column(nullable = false, length = 50)
    private String folderId;

    /** 来源: ONLINE(在线)/LOCAL(本地) */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String source = "LOCAL";

    /** 在线音乐hash（仅在线音乐使用） */
    @Column(length = 100)
    private String onlineHash;

    /** 排序顺序 */
    @Builder.Default
    private Integer sortOrder = 0;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
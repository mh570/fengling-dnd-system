package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 音乐文件夹
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "music_folders")
public class MusicFolder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 文件夹唯一标识 */
    @Column(nullable = false, unique = true, length = 50)
    private String folderId;

    /** 文件夹名称 */
    @Column(nullable = false, length = 100)
    private String name;

    /** 文件夹类型: DEFAULT(默认)/LOCAL(本地)/DND(DND音乐) */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String type = "DEFAULT";

    /** 父文件夹ID */
    @Column(length = 50)
    private String parentId;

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
package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DND 地图
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dnd_maps")
public class DndMap {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 地图唯一标识 */
    @Column(name = "map_id", nullable = false, unique = true, length = 50)
    private String mapId;

    /** 所属会话ID */
    @Column(name = "session_id", nullable = false, length = 50)
    private String sessionId;

    /** 地图名称 */
    @Column(nullable = false, length = 100)
    private String name;

    /** 地图图片URL */
    @Column(name = "image_url", columnDefinition = "TEXT")
    private String imageUrl;

    /** 地图宽度（像素） */
    private Integer width;

    /** 地图高度（像素） */
    private Integer height;

    /** 网格大小（像素） */
    @Builder.Default
    @Column(name = "grid_size")
    private Integer gridSize = 50;

    /** 网格列数 */
    @Column(name = "grid_columns")
    private Integer gridColumns;

    /** 网格行数 */
    @Column(name = "grid_rows")
    private Integer gridRows;

    /** 是否是当前激活的地图 */
    @Builder.Default
    @Column(name = "is_active")
    private Boolean isActive = false;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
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

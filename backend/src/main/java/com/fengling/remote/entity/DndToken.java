package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DND 地图Token（角色标记）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dnd_tokens")
public class DndToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Token唯一标识 */
    @Column(name = "token_id", nullable = false, unique = true, length = 50)
    private String tokenId;

    /** 所属地图ID */
    @Column(name = "map_id", nullable = false, length = 50)
    private String mapId;

    /** 关联的角色ID（可选） */
    @Column(name = "character_id", length = 50)
    private String characterId;

    /** Token名称 */
    @Column(nullable = false, length = 100)
    private String name;

    /** Token图片URL（可选） */
    @Column(name = "image_url")
    private String imageUrl;

    /** 网格列位置 */
    @Builder.Default
    private Integer x = 0;

    /** 网格行位置 */
    @Builder.Default
    private Integer y = 0;

    /** Token大小（1=小型，2=中型，3=大型，4=巨型） */
    @Builder.Default
    private Integer size = 2;

    /** 标记颜色 */
    @Builder.Default
    private String color = "#3B82F6";

    /** 是否可见 */
    @Builder.Default
    private Boolean visible = true;

    /** 当前HP */
    private Integer hp;

    /** 最大HP */
    private Integer maxHp;

    /** 是否是NPC */
    @Builder.Default
    @Column(name = "is_npc")
    private Boolean isNpc = false;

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

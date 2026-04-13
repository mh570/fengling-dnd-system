package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 职业特性实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dnd_class_features")
public class DndClassFeature {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String className;

    @Column(nullable = false)
    private Integer level;

    @Column(nullable = false, length = 100)
    private String featureName;

    @Column(columnDefinition = "TEXT")
    private String featureDesc;

    /** 是否为法术 */
    private Boolean isSpell;

    /** 法术等级 */
    private Integer spellLevel;

    /** 施法类型: PREPARED / ATWILL / SPELLSLOT */
    private String spellcastingType;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}

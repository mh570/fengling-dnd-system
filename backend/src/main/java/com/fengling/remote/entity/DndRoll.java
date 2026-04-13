package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "dnd_rolls")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DndRoll {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false)
    private String sessionId;

    @Column(name = "character_id")
    private String characterId;

    @Column(name = "character_name")
    private String characterName;

    @Column(name = "username", nullable = false)
    private String username;

    @Column(name = "expression", nullable = false)
    private String expression;  // 例如 "2d6+3"

    @Column(name = "total_result")
    private Integer totalResult;  // 最终结果

    @Column(name = "roll_details", length = 1000)
    private String rollDetails;  // 详细投掷结果，例如 "[4, 2]+3"

    @Column(name = "roll_type")
    private String rollType;  // ATTACK, DAMAGE, SAVE, CHECK, OTHER

    @Column(name = "dnd_action")
    private String dndAction;  // 动作名称，例如 "攻击投掷", "火焰球伤害"

    @Column(name = "modifier")
    private Integer modifier;  // 调整值

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}

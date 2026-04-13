package com.fengling.remote.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DND 条件状态效果
 * 存储角色的各种状态效果（中毒、麻痹、眩晕等）
 */
@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "dnd_conditions")
public class DndCondition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属会话ID */
    @Column(name = "session_id", nullable = false)
    private String sessionId;

    /** 角色ID */
    @Column(name = "character_id", nullable = false)
    private String characterId;

    /** 角色名称 */
    @Column(name = "character_name")
    private String characterName;

    /** 状态类型 */
    @Column(name = "condition_type", nullable = false, length = 50)
    private String conditionType;

    /** 状态名称（中文显示名） */
    @Column(name = "condition_name", nullable = false, length = 100)
    private String conditionName;

    /** 状态来源（谁施加的） */
    @Column(name = "source_name", length = 100)
    private String sourceName;

    /** 来源角色ID */
    @Column(name = "source_character_id")
    private String sourceCharacterId;

    /** 持续轮数（-1表示永久，0表示立即失效） */
    @Column(name = "duration_rounds")
    @Builder.Default
    private Integer durationRounds = -1;

    /** 剩余轮数 */
    @Column(name = "remaining_rounds")
    private Integer remainingRounds;

    /** 状态等级/层数 */
    @Column(name = "level")
    @Builder.Default
    private Integer level = 1;

    /** 状态描述 */
    @Column(name = "description", length = 500)
    private String description;

    /** 状态效果JSON（存储额外效果参数） */
    @Column(name = "effects", columnDefinition = "TEXT")
    private String effects;

    /** 标记状态（如：连锁状态、触发状态等） */
    @Column(name = "tags", length = 200)
    private String tags;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (remainingRounds == null) {
            remainingRounds = durationRounds;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // ==================== 预设状态类型（按D&D 5e官方标准） ====================
    public static class Types {
        // ========== 控制类（无法行动） ==========
        public static final String PARALYZED = "PARALYZED";           // 麻痹
        public static final String STUNNED = "STUNNED";               // 眩晕
        public static final String INCAPACITATED = "INCAPACITATED";   // 无力化
        public static final String UNCONSCIOUS = "UNCONSCIOUS";       // 昏迷

        // ========== 感知类 ==========
        public static final String BLINDED = "BLINDED";               // 目盲
        public static final String DEAFENED = "DEAFENED";             // 耳聋

        // ========== 情绪类 ==========
        public static final String CHARMED = "CHARMED";               // 魅惑
        public static final String FRIGHTENED = "FRIGHTENED";         // 恐惧
        public static final String POISONED = "POISONED";             // 中毒
        public static final String DISEASED = "DISEASED";             // 染病

        // ========== 移动/位置类 ==========
        public static final String PRONE = "PRONE";                   // 倒地
        public static final String RESTRAINED = "RESTRAINED";         // 束缚
        public static final String GRAPPLED = "GRAPPLED";             // 擒抱
        public static final String PETRIFIED = "PETRIFIED";           // 石化
        public static final String INVISIBLE = "INVISIBLE";           // 隐形

        // ========== 魔法效果类 ==========
        public static final String CONCENTRATING = "CONCENTRATING";   // 专注施法
        public static final String BLESSED = "BLESSED";               // 祝福
        public static final String CURSED = "CURSED";                 // 诅咒
        public static final String HASTED = "HASTED";                 // 加速
        public static final String SLOWED = "SLOWED";                 // 减速
        public static final String RAGING = "RAGING";                 // 狂暴

        // ========== 特殊状态 ==========
        public static final String EXHAUSTION = "EXHAUSTION";         // 力竭标记（实际用level区分）
        public static final String BURNING = "BURNING";               // 燃烧（持续伤害）
        public static final String FLYING = "FLYING";                 // 飞行
        public static final String INSPIRATION = "INSPIRATION";       // 灵感

        // ========== 复合状态（层级叠加） ==========
        // EXHAUSTION_1 ~ EXHAUSTION_6 由力竭等级决定具体效果

        /**
         * 获取状态中文名称
         */
        public static String getName(String type) {
            return switch (type) {
                case PARALYZED -> "麻痹";
                case STUNNED -> "眩晕";
                case INCAPACITATED -> "无力化";
                case UNCONSCIOUS -> "昏迷";
                case BLINDED -> "目盲";
                case DEAFENED -> "耳聋";
                case CHARMED -> "魅惑";
                case FRIGHTENED -> "恐惧";
                case POISONED -> "中毒";
                case DISEASED -> "染病";
                case PRONE -> "倒地";
                case RESTRAINED -> "束缚";
                case GRAPPLED -> "擒抱";
                case PETRIFIED -> "石化";
                case INVISIBLE -> "隐形";
                case CONCENTRATING -> "专注";
                case BLESSED -> "祝福";
                case CURSED -> "诅咒";
                case HASTED -> "加速";
                case SLOWED -> "减速";
                case RAGING -> "狂暴";
                case BURNING -> "燃烧";
                case FLYING -> "飞行";
                case INSPIRATION -> "灵感";
                default -> {
                    if (type.startsWith("EXHAUSTION")) {
                        int lvl = type.length() > 10 ? Integer.parseInt(type.substring(10)) : 1;
                        yield "力竭" + lvl + "级";
                    }
                    yield type;
                }
            };
        }

        /**
         * 获取状态英文类型（剥离数字后缀）
         */
        public static String getBaseType(String type) {
            if (type.startsWith("EXHAUSTION")) {
                return EXHAUSTION;
            }
            return type;
        }

        /**
         * 获取D&D官方完整效果描述
         */
        public static String getDescription(String type) {
            return switch (type) {
                // 控制类
                case PARALYZED -> "无法移动或行动。你陷入瘫痪，所有攻击对你的攻击骰有优势，且来自你周围5尺内敌人的攻击造成暴击。";
                case STUNNED -> "无法移动或行动。你陷入眩晕状态，你失能（incapacitated），所有攻击对你的攻击骰有优势，且来自你周围5尺内敌人的攻击造成暴击。";
                case INCAPACITATED -> "无法移动或行动。你无法进行任何动作、反应或移动。";
                case UNCONSCIOUS -> "无法移动或行动。你陷入昏迷，你失能且无法举起或举起任何感官。你会摔倒（prone），对你视作处于5尺范围内的生物进行的攻击都具有优势，对不在范围内的生物进行的攻击则有劣势。";

                // 感知类
                case BLINDED -> "无法看见。你完全看不见，对任何看不到你的生物，你所有攻击骰有优势，你所有攻击检定有劣势。此外，你对抗你不可以看到生物的攻击时，AC有劣势。";
                case DEAFENED -> "无法听见。你完全听不见，任何需要听觉的检定自动失败。";

                // 情绪类
                case CHARMED -> "你无法对你的魅惑来源发动攻击或以有害方式针对它。该生物对你的恐惧检定有优势（如果有的话）。";
                case FRIGHTENED -> "你无法主动靠近你恐惧来源的方向移动。你进行攻击检定和力量/敏捷豁免时，若恐惧来源在你周围30尺内则有劣势。";
                case POISONED -> "你进行攻击检定和依赖敏捷、智力或魅力的豁免检定时有劣势。";
                case DISEASED -> "你被感染了一种疾病。持续时间取决于疾病严重程度，期间你可能无法恢复生命值或能力值，且可能传染他人。";

                // 移动/位置类
                case PRONE -> "你只能趴在地上。你只能用爬行或消耗1尺移动力站起来。近战攻击对你有优势，远程攻击对你有劣势。";
                case RESTRAINED -> "你的速度变为0，无法受益于任何敏捷加值。你所有攻击有劣势，你受到的所有攻击AC有劣势（但敏捷加成不计入AC）。此外，你受到的攻击对你有优势。";
                case GRAPPLED -> "你的速度下降至0，无法受益于任何敏捷加值。如果你被擒抱时处于飞行状态且无支撑，则会立即坠落。";
                case PETRIFIED -> "你被转化为一硬化的物质石像。你陷入失能状态，无法移动或感知。你对所有攻击有劣势，AC变为10+你的敏捷调整值+你的熟练加值。你的重量变为原来的10倍。";
                case INVISIBLE -> "你无法被看见。你对你看不到的生物进行攻击时有优势，而对你看不到你的生物进行攻击则有劣势。此状态不影响对抗看不见生物的察觉检定。";

                // 魔法效果类
                case CONCENTRATING -> "你正在保持一个需要专注的法术。中断专注会导致该法术结束。你在进行伤害检定时需要进行体质豁免，DC为10或受到伤害的一半（取较高者）。";
                case BLESSED -> "你进行攻击检定和豁免检定时获得一次优势投掷机会。";
                case CURSED -> "你进行攻击检定和豁免检定时受到劣势。";
                case HASTED -> "你的速度翻倍，你获得+2 AC加值。你每回合可以额外执行一个动作。此外，你进行近战武器攻击时可以进行额外的一次攻击，但必须使用完整动作来执行该攻击。";
                case SLOWED -> "你的速度减半，你的AC和敏捷豁免DC有劣势。你在一个回合中只能执行一个动作，不能执行反应，且不能用双武器攻击。";
                case RAGING -> "你进行力量检定和力量豁免时有优势。你进行近战武器攻击的伤害掷骰获得+2加值。此外，你进行对抗动摇（frighten）你的豁免时有优势。";

                // 特殊状态
                case BURNING -> "每回合受到1d6火焰伤害。你可以用一个动作进行DC 10敏捷豁免以扑灭火焰。";
                case FLYING -> "你拥有飞行速度，可以在空中移动。失去此能力时（如被击落）你会立即坠落。";
                case INSPIRATION -> "你在下一次攻击检定、属性检定或豁免检定时可投掷一颗额外的d20，你可以选择使用较高的结果。此优势只能用一次。";

                default -> "";
            };
        }

        /**
         * 获取状态图标（用于前端显示）
         */
        public static String getIcon(String type) {
            return switch (type) {
                case PARALYZED -> "⚡";
                case STUNNED -> "💫";
                case INCAPACITATED -> "💤";
                case UNCONSCIOUS -> "😵";
                case BLINDED -> "👁";
                case DEAFENED -> "🔇";
                case CHARMED -> "💕";
                case FRIGHTENED -> "😱";
                case POISONED -> "☠";
                case DISEASED -> "🦠";
                case PRONE -> "⬇";
                case RESTRAINED -> "⛓";
                case GRAPPLED -> "🤜";
                case PETRIFIED -> "🗿";
                case INVISIBLE -> "👻";
                case CONCENTRATING -> "🎯";
                case BLESSED -> "✨";
                case CURSED -> "💀";
                case HASTED -> "⚡";
                case SLOWED -> "🐢";
                case RAGING -> "🔥";
                case BURNING -> "🔥";
                case FLYING -> "🦅";
                case INSPIRATION -> "⭐";
                default -> {
                    if (type.startsWith("EXHAUSTION")) yield "😩";
                    yield "❓";
                }
            };
        }

        /**
         * 获取状态分类（用于前端分组显示）
         * 0=负面/减益, 1=正面/增益, 2=中立/特殊
         */
        public static int getCategory(String type) {
            String base = getBaseType(type);
            return switch (base) {
                case BLESSED, HASTED, INVISIBLE, RAGING, FLYING, INSPIRATION, CONCENTRATING -> 1;
                case DEAFENED, DISEASED -> 2;
                default -> 0;
            };
        }

        /**
         * 获取状态对AC的修正
         */
        public static int getAcModifier(String type, int level) {
            String base = getBaseType(type);
            return switch (base) {
                case PARALYZED, STUNNED, UNCONSCIOUS -> 2;  // 被攻击暴击
                case RESTRAINED -> -2;
                case HASTED -> 2;
                case PETRIFIED -> {
                    int dexMod = (level - 10) / 2;
                    yield Math.max(0, 10 + dexMod) - level; // PETRIFIED AC=10+DEX+PROF vs normal
                }
                default -> 0;
            };
        }

        /**
         * 获取状态对速度的修正(百分比)
         */
        public static int getSpeedModifier(String type) {
            return switch (type) {
                case HASTED -> 100;   // 翻倍
                case SLOWED -> -50;   // 减半
                case RESTRAINED, GRAPPLED, PARALYZED, STUNNED, UNCONSCIOUS, PETRIFIED -> -100; // 归零
                default -> 0;
            };
        }

        /**
         * 获取力竭等级对应的效果描述
         */
        public static String getExhaustionEffect(int level) {
            return switch (level) {
                case 1 -> "速度减半。";
                case 2 -> "攻击检定和力量/敏捷豁免有劣势。";
                case 3 -> "攻击检定和力量/敏捷豁免有劣势；对抗毒素的豁免有优势。";
                case 4 -> "最大生命值减半。";
                case 5 -> "速度变为1尺。";
                case 6 -> "死亡。";
                default -> level > 0 ? "力竭" + level + "级效果。" : "";
            };
        }

        /**
         * 获取所有可用状态类型列表
         */
        public static java.util.List<String> getAllTypes() {
            java.util.List<String> types = new java.util.ArrayList<>();
            types.add(PARALYZED); types.add(STUNNED); types.add(INCAPACITATED); types.add(UNCONSCIOUS);
            types.add(BLINDED); types.add(DEAFENED);
            types.add(CHARMED); types.add(FRIGHTENED); types.add(POISONED); types.add(DISEASED);
            types.add(PRONE); types.add(RESTRAINED); types.add(GRAPPLED); types.add(PETRIFIED); types.add(INVISIBLE);
            types.add(CONCENTRATING); types.add(BLESSED); types.add(CURSED); types.add(HASTED); types.add(SLOWED); types.add(RAGING);
            types.add(BURNING); types.add(FLYING); types.add(INSPIRATION);
            // 力竭1-6级
            for (int i = 1; i <= 6; i++) types.add("EXHAUSTION_" + i);
            return types;
        }

        /**
         * 判断状态是否自动解除
         */
        public static boolean isAutoRemove(String type) {
            return switch (type) {
                case BURNING, DEAFENED -> true;
                default -> false;
            };
        }
    }
}

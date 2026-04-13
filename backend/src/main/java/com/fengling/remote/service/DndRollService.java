package com.fengling.remote.service;

import com.fengling.remote.entity.DndRoll;
import com.fengling.remote.repository.DndRollRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class DndRollService {

    private final DndRollRepository dndRollRepository;

    /**
     * 骰子表达式正则
     * 支持格式: "d20", "2d6+3", "1d8+5", "d100", "4d6k3" (保留最高3个骰子)
     */
    private static final Pattern DICE_PATTERN = Pattern.compile("(\\d+)d(\\d+)(k(\\d+))?([+-]\\d+)?");

    /**
     * 投掷骰子
     * @param sessionId 会话ID
     * @param characterId 角色ID（可选）
     * @param characterName 角色名称
     * @param username 用户名
     * @param expression 骰子表达式，如 "2d6+3"
     * @param rollType 投掷类型
     * @param dndAction DND动作描述
     * @return 投掷结果
     */
    @Transactional
    public RollResult roll(String sessionId, String characterId, String characterName,
                          String username, String expression, String rollType, String dndAction) {
        try {
            // 解析表达式
            ParsedRoll parsed = parseRollExpression(expression);

            // 执行投掷
            RollResult result = executeRoll(parsed);

            // 添加描述性动作名
            String actionName = dndAction != null && !dndAction.isEmpty()
                    ? dndAction
                    : getDefaultActionName(rollType);

            // 保存到数据库
            DndRoll rollRecord = DndRoll.builder()
                    .sessionId(sessionId)
                    .characterId(characterId)
                    .characterName(characterName)
                    .username(username)
                    .expression(expression.toLowerCase())
                    .totalResult(result.total)
                    .rollDetails(result.details)
                    .rollType(rollType != null ? rollType : "OTHER")
                    .dndAction(actionName)
                    .modifier(parsed.modifier)
                    .build();

            dndRollRepository.save(rollRecord);

            return result;
        } catch (IllegalArgumentException e) {
            log.error("骰子表达式解析错误: {}", expression, e);
            throw e;
        }
    }

    /**
     * 解析骰子表达式
     */
    public ParsedRoll parseRollExpression(String expression) {
        if (expression == null || expression.trim().isEmpty()) {
            throw new IllegalArgumentException("骰子表达式不能为空");
        }

        String expr = expression.trim().toLowerCase().replace(" ", "");

        // 特殊处理：只有数字d结尾，如 "1d20" 或 "d20"
        if (expr.matches("^d\\d+$")) {
            expr = "1" + expr;
        }

        ParsedRoll result = new ParsedRoll();
        result.original = expr;

        // 如果包含多个骰子表达式（用+或-分隔），递归解析
        String[] parts = expr.split("(?=[+-])");
        if (parts.length > 1) {
            result.isCompound = true;
            int totalMod = 0;
            StringBuilder details = new StringBuilder();

            for (int i = 0; i < parts.length; i++) {
                String part = parts[i];
                if (i > 0 && part.charAt(0) == '+') {
                    part = part.substring(1);
                    details.append(" + ");
                } else if (i > 0 && part.charAt(0) == '-') {
                    part = part.substring(1);
                    details.append(" - ");
                }

                ParsedRoll subRoll = parseSingleExpression(part);
                details.append("[");
                details.append(String.join(",", subRoll.rolls.stream().map(String::valueOf).toList()));
                details.append("]");
                totalMod += subRoll.total;

                if (i < parts.length - 1) {
                    int nextMod = 0;
                    String next = parts[i + 1];
                    if (next.startsWith("+")) {
                        nextMod = Integer.parseInt(next.substring(1));
                    } else if (next.startsWith("-")) {
                        nextMod = -Integer.parseInt(next.substring(1));
                    }
                    if (nextMod != 0 && !next.matches("^\\d+d\\d+.*$")) {
                        // 下一个是纯数字调整值
                    }
                }
            }

            // 简单复合表达式解析
            int total = 0;
            int currentSign = 1;
            for (String part : parts) {
                if (part.startsWith("+")) {
                    currentSign = 1;
                    part = part.substring(1);
                } else if (part.startsWith("-")) {
                    currentSign = -1;
                    part = part.substring(1);
                }

                if (part.matches("^\\d+$")) {
                    total += currentSign * Integer.parseInt(part);
                } else if (part.matches("^\\d+d\\d+.*$")) {
                    ParsedRoll sub = parseSingleExpression(part);
                    total += currentSign * sub.total;
                }
            }
            result.total = total;
            result.details = details.toString();
            result.modifier = total;
            return result;
        }

        return parseSingleExpression(expr);
    }

    private ParsedRoll parseSingleExpression(String expr) {
        ParsedRoll result = new ParsedRoll();
        result.original = expr;

        Matcher matcher = DICE_PATTERN.matcher(expr);

        if (!matcher.matches()) {
            // 尝试纯数字
            if (expr.matches("^[+-]?\\d+$")) {
                result.total = Integer.parseInt(expr);
                result.modifier = result.total;
                result.details = String.valueOf(result.total);
                return result;
            }
            throw new IllegalArgumentException("无效的骰子表达式: " + expr);
        }

        int count = Integer.parseInt(matcher.group(1));
        int sides = Integer.parseInt(matcher.group(2));
        Integer keep = matcher.group(4) != null ? Integer.parseInt(matcher.group(4)) : null;
        String modStr = matcher.group(5);

        if (count <= 0 || count > 100) {
            throw new IllegalArgumentException("骰子数量必须在1-100之间");
        }
        if (sides <= 0 || sides > 1000) {
            throw new IllegalArgumentException("骰子面数必须在1-1000之间");
        }

        // 执行投掷
        List<Integer> rolls = new ArrayList<>();
        Random random = new Random();

        for (int i = 0; i < count; i++) {
            int roll = random.nextInt(sides) + 1;
            rolls.add(roll);
        }

        // 处理保留最高骰子 (如 4d6k3)
        if (keep != null && keep > 0 && keep < count) {
            rolls.sort(Comparator.reverseOrder());
            rolls = rolls.subList(0, keep);
        }

        int diceTotal = rolls.stream().mapToInt(Integer::intValue).sum();

        // 解析调整值
        int modifier = 0;
        if (modStr != null) {
            modifier = Integer.parseInt(modStr);
        }

        result.rolls = rolls;
        result.diceCount = count;
        result.diceSides = sides;
        result.keepHighest = keep;
        result.modifier = modifier;
        result.total = diceTotal + modifier;

        // 构建详情字符串
        if (keep != null) {
            result.details = String.format("%dd%d(%d取%d) %s%d",
                    count, sides, rolls.stream().mapToInt(Integer::intValue).sum(), keep,
                    modifier >= 0 ? "+" : "", modifier);
        } else if (modifier != 0) {
            result.details = String.format("%dd%d:[%s] %s%d",
                    count, sides,
                    rolls.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")),
                    modifier >= 0 ? "+" : "", modifier);
        } else {
            result.details = String.format("%dd%d:[%s] = %d",
                    count, sides,
                    rolls.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")),
                    diceTotal);
        }

        return result;
    }

    /**
     * 执行投掷
     */
    private RollResult executeRoll(ParsedRoll parsed) {
        RollResult result = new RollResult();
        result.expression = parsed.original;
        result.total = parsed.total;
        result.details = parsed.details;
        result.rolls = parsed.rolls;
        result.isCritical = isCritical(parsed);
        result.isFumble = isFumble(parsed);
        return result;
    }

    /**
     * 判断是否大成功 (d20投出20)
     */
    private boolean isCritical(ParsedRoll roll) {
        if (roll.diceSides == 20 && roll.diceCount == 1) {
            return roll.rolls.get(0) == 20;
        }
        return false;
    }

    /**
     * 判断是否大失败 (d20投出1)
     */
    private boolean isFumble(ParsedRoll roll) {
        if (roll.diceSides == 20 && roll.diceCount == 1) {
            return roll.rolls.get(0) == 1;
        }
        return false;
    }

    /**
     * 获取默认动作名称
     */
    private String getDefaultActionName(String rollType) {
        if (rollType == null) return "骰子投掷";
        return switch (rollType.toUpperCase()) {
            case "ATTACK" -> "攻击投掷";
            case "DAMAGE" -> "伤害投掷";
            case "SAVE" -> "豁免投掷";
            case "CHECK" -> "属性检定";
            case "INITIATIVE" -> "先攻投掷";
            case "SKILL" -> "技能检定";
            default -> "骰子投掷";
        };
    }

    /**
     * 获取会话的骰子历史
     */
    public List<DndRoll> getRollHistory(String sessionId, int limit) {
        if (limit > 0 && limit <= 100) {
            return dndRollRepository.findTop20BySessionIdOrderByCreatedAtDesc(sessionId);
        }
        return dndRollRepository.findBySessionIdOrderByCreatedAtDesc(sessionId);
    }

    /**
     * 内部类：解析后的骰子表达式
     */
    public static class ParsedRoll {
        public String original;
        public int total;
        public String details;
        public List<Integer> rolls = new ArrayList<>();
        public int diceCount;
        public int diceSides;
        public Integer keepHighest;
        public int modifier;
        public boolean isCompound;
    }

    /**
     * 投掷结果
     */
    public static class RollResult {
        public String expression;
        public int total;
        public String details;
        public List<Integer> rolls;
        public boolean isCritical;
        public boolean isFumble;
    }
}

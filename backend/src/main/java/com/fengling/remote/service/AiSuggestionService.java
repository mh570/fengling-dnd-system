package com.fengling.remote.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fengling.remote.config.AiProviderConfig;
import com.fengling.remote.entity.*;
import com.fengling.remote.repository.*;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * AI建议生成服务
 * 根据当前场景上下文，动态生成3-6个行动建议
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiSuggestionService {

    private final AiProviderConfig aiProviderConfig;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;

    private final DndCharacterRepository characterRepository;
    private final DndMessageRepository messageRepository;
    private final DndCombatService combatService;
    private final DndConditionService conditionService;
    private final SceneModelConfigRepository sceneModelConfigRepository;
    private final DndCharacterItemRepository characterItemRepository;
    private final DndItemRepository itemRepository;

    private static final String CONTEXT_PREFIX = "dnd:context:";
    private static final String SUGGESTIONS_SCENE_TYPE = "SUGGESTIONS";

    /**
     * 生成AI建议
     * @param sessionId 会话ID
     * @param actionType 行动类型：dice, attack, spell, item, move, perception
     * @param context 额外上下文（可选）
     * @param characterId 玩家角色ID
     * @return 建议列表
     */
    public List<Map<String, String>> generateSuggestions(
            String sessionId,
            String actionType,
            String context,
            String characterId) {

        try {
            // 1. 获取游戏状态上下文
            GameContext gameContext = buildGameContext(sessionId, characterId);

            // 2. 调用AI生成建议
            return callAiForSuggestions(actionType, gameContext, context);

        } catch (Exception e) {
            log.error("生成AI建议失败: sessionId={}, actionType={}", sessionId, actionType, e);
            // 返回备用建议
            return getFallbackSuggestions(actionType);
        }
    }

    /**
     * 构建游戏上下文
     */
    private GameContext buildGameContext(String sessionId, String characterId) {
        GameContext ctx = new GameContext();

        // 获取玩家角色
        if (characterId != null && !characterId.isBlank()) {
            characterRepository.findByCharacterId(characterId).ifPresent(c -> {
                // 基本信息
                ctx.setCharacterName(c.getName());
                ctx.setCharacterClass(c.getCharacterClass());
                ctx.setCharacterLevel(c.getLevel());
                ctx.setCharacterRace(c.getRace());
                
                // 六维属性
                ctx.setStrength(c.getStrength());
                ctx.setDexterity(c.getDexterity());
                ctx.setConstitution(c.getConstitution());
                ctx.setIntelligence(c.getIntelligence());
                ctx.setWisdom(c.getWisdom());
                ctx.setCharisma(c.getCharisma());
                
                // 战斗属性
                ctx.setCurrentHp(c.getCurrentHp());
                ctx.setMaxHp(c.getMaxHp());
                ctx.setArmorClass(c.getArmorClass());
                ctx.setProficiencyBonus(c.getProficiencyBonus());
                
                // 技能熟练
                ctx.setProficientSkills(c.getProficientSkills());
                
                // 法术信息
                ctx.setSpellcastingAbility(c.getSpellcastingAbility());
                ctx.setSpellSaveDc(c.getSpellSaveDc());
                ctx.setSpellAttackBonus(c.getSpellAttackBonus());
                ctx.setKnownSpells(c.getKnownSpells());
                ctx.setSpellSlot1(c.getSpellSlot1());
                ctx.setSpellSlot2(c.getSpellSlot2());
                ctx.setSpellSlot3(c.getSpellSlot3());
                ctx.setSpellSlot4(c.getSpellSlot4());
                ctx.setSpellSlot5(c.getSpellSlot5());
                ctx.setSpellSlot6(c.getSpellSlot6());
                ctx.setSpellSlot7(c.getSpellSlot7());
                ctx.setSpellSlot8(c.getSpellSlot8());
                ctx.setSpellSlot9(c.getSpellSlot9());
                
                // 装备信息
                ctx.setEquipHead(c.getEquipHead());
                ctx.setEquipHandRight(c.getEquipHandRight());
                ctx.setEquipHandLeft(c.getEquipHandLeft());
                ctx.setEquipTorsoArmor(c.getEquipTorsoArmor());
                ctx.setEquipOuterTorso(c.getEquipOuterTorso());
                
                // 金钱 (Long类型)
                ctx.setGold(c.getGold());
                ctx.setSilver(c.getSilver());
                ctx.setCopper(c.getCopper());
            });
            
            // 获取物品栏
            try {
                List<DndCharacterItem> items = characterItemRepository.findByCharacterId(characterId);
                ctx.setInventoryItems(items);
            } catch (Exception e) {
                log.warn("获取角色物品栏失败: {}", e.getMessage());
            }
        }

        // 获取最近的消息上下文（场景描述）
        List<DndMessage> recentMessages = messageRepository.findTop30BySessionIdOrderByCreatedAtDesc(sessionId);
        if (recentMessages.isEmpty()) {
            recentMessages = messageRepository.findTop30BySessionIdOrderByCreatedAtAsc(sessionId);
        }
        ctx.setRecentMessages(new ArrayList<>(recentMessages));

        // 从Redis获取对话历史
        String redisKey = CONTEXT_PREFIX + sessionId;
        try {
            String historyJson = redisTemplate.opsForValue().get(redisKey);
            if (historyJson != null) {
                ctx.setAiHistory(historyJson);
            }
        } catch (Exception e) {
            log.warn("获取Redis对话历史失败: {}", e.getMessage());
        }

        // 获取战斗状态
        try {
            Optional<DndCombat> combat = combatService.getActiveCombat(sessionId);
            combat.ifPresent(c -> ctx.setInCombat(true));
        } catch (Exception e) {
            // 忽略
        }

        // 获取状态效果
        try {
            List<DndCondition> conditions = conditionService.getActiveConditions(sessionId, characterId);
            ctx.setConditions(conditions);
        } catch (Exception e) {
            // 忽略
        }

        return ctx;
    }

    /**
     * 调用AI生成建议
     */
    private List<Map<String, String>> callAiForSuggestions(
            String actionType,
            GameContext context,
            String extraContext) {

        // 构建Prompt
        String prompt = buildSuggestionPrompt(actionType, context, extraContext);

        try {
            // 获取SUGGESTIONS场景的模型配置
            AiProviderConfig.ProviderSettings settings = getSuggestionsProviderSettings();
            if (settings == null || !settings.isConfigured()) {
                log.warn("AI provider 未配置，使用备用建议");
                return getFallbackSuggestions(actionType);
            }

            String response = callAiApi(settings, prompt);

            // 解析AI响应
            List<Map<String, String>> suggestions = parseAiResponse(response, actionType);
            
            // 如果AI返回空或解析失败，使用备用建议
            if (suggestions.isEmpty()) {
                log.warn("AI未返回有效建议，使用备用建议");
                return getFallbackSuggestions(actionType);
            }
            
            return suggestions;

        } catch (Exception e) {
            log.error("调用AI生成建议失败: {}", e.getMessage());
            return getFallbackSuggestions(actionType);
        }
    }

    /**
     * 获取SUGGESTIONS场景的模型配置
     * 优先从数据库读取，如果没有则使用默认配置
     */
    private AiProviderConfig.ProviderSettings getSuggestionsProviderSettings() {
        try {
            // 尝试从数据库读取SUGGESTIONS场景的配置
            Optional<SceneModelConfig> config = sceneModelConfigRepository.findBySceneType(SUGGESTIONS_SCENE_TYPE);
            if (config.isPresent() && config.get().getProviderKey() != null) {
                String providerKey = config.get().getProviderKey();
                log.debug("使用SUGGESTIONS场景配置: provider={}", providerKey);
                AiProviderConfig.ProviderSettings settings = aiProviderConfig.getSettings(providerKey);
                if (settings != null && settings.isConfigured()) {
                    return settings;
                }
            }
        } catch (Exception e) {
            log.warn("读取SUGGESTIONS场景配置失败: {}", e.getMessage());
        }
        
        // 回退到默认配置
        log.debug("使用默认provider配置生成建议");
        return aiProviderConfig.getDefaultProvider();
    }

    /**
     * 构建建议Prompt
     */
    private String buildSuggestionPrompt(String actionType, GameContext context, String extraContext) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是DND 5e游戏的AI助手。请根据当前游戏情境，生成").append(getSuggestionCount(actionType)).append("个具体的、符合当前场景的行动建议。\n\n");
        prompt.append("重要：建议必须基于当前场景描述和角色实际能力，不能是通用的模板建议。要具体到当前剧情中可能采取的行动。\n\n");

        // 角色基本信息
        if (context.getCharacterName() != null) {
            prompt.append("【玩家角色】\n");
            prompt.append("- 名字: ").append(context.getCharacterName()).append("\n");
            prompt.append("- 职业: ").append(context.getCharacterClass()).append("\n");
            prompt.append("- 等级: ").append(context.getCharacterLevel()).append("\n");
            prompt.append("- 种族: ").append(context.getCharacterRace()).append("\n");
            prompt.append("- 六维: STR ").append(context.getStrength())
                    .append(" / DEX ").append(context.getDexterity())
                    .append(" / CON ").append(context.getConstitution())
                    .append(" / INT ").append(context.getIntelligence())
                    .append(" / WIS ").append(context.getWisdom())
                    .append(" / CHA ").append(context.getCharisma()).append("\n");
            
            // 战斗属性
            if (context.getCurrentHp() != null) {
                prompt.append("- 生命值: ").append(context.getCurrentHp()).append("/").append(context.getMaxHp()).append("\n");
            }
            if (context.getArmorClass() != null) {
                prompt.append("- 护甲等级: ").append(context.getArmorClass()).append("\n");
            }
            if (context.getProficiencyBonus() != null) {
                prompt.append("- 熟练加值: +").append(context.getProficiencyBonus()).append("\n");
            }
        }

        // 根据行动类型注入特定信息
        switch (actionType.toLowerCase()) {
            case "spell" -> appendSpellInfo(prompt, context);
            case "item" -> appendItemInfo(prompt, context);
            case "attack" -> appendAttackInfo(prompt, context);
            case "dice" -> appendSkillInfo(prompt, context);
        }

        // 场景上下文 - 这是最重要的部分
        prompt.append("\n【当前场景 - 重点分析】\n");
        if (context.getRecentMessages() != null && !context.getRecentMessages().isEmpty()) {
            // 倒序排列，最新的在前面
            List<DndMessage> messages = new ArrayList<>(context.getRecentMessages());
            int count = 0;
            for (DndMessage msg : messages) {
                if (count >= 10) break; // 增加消息数量以获得更多上下文
                String content = msg.getContent();
                if (content != null && !content.isBlank()) {
                    if (content.length() > 300) {
                        content = content.substring(0, 300) + "...";
                    }
                    prompt.append("- [").append(msg.getSenderName()).append("]: ").append(content).append("\n");
                    count++;
                }
            }
        } else {
            prompt.append("（暂无场景描述）\n");
        }

        // 战斗状态
        if (context.isInCombat()) {
            prompt.append("\n【战斗状态】当前正处于战斗中！建议应围绕战斗策略。\n");
        }

        // 状态效果
        if (context.getConditions() != null && !context.getConditions().isEmpty()) {
            prompt.append("\n【状态效果】\n");
            for (DndCondition cond : context.getConditions()) {
                prompt.append("- ").append(cond.getConditionType())
                        .append(": ").append(cond.getDescription()).append("\n");
            }
        }

        // 额外上下文
        if (extraContext != null && !extraContext.isBlank()) {
            prompt.append("\n【额外信息】").append(extraContext).append("\n");
        }

        // 行动类型特定指导
        prompt.append("\n【行动类型】").append(getActionTypeName(actionType)).append("\n");
        prompt.append(getActionTypeGuide(actionType)).append("\n");
        prompt.append("基于以上场景和角色能力，生成").append(getSuggestionCount(actionType)).append("个具体的行动建议。\n");
        prompt.append("每个建议应该：\n");
        prompt.append("1. 直接回应当前场景中的具体情况\n");
        prompt.append("2. 描述玩家可以采取的具体行动\n");
        prompt.append("3. 说明这个行动可能带来的效果\n");
        prompt.append("4. **必须基于角色实际拥有的法术/物品/技能，不要建议角色没有的能力**\n");

        prompt.append("\n请以JSON数组格式返回，格式如下：\n");
        prompt.append("[\n");
        prompt.append("  {\n");
        prompt.append("    \"icon\": \"表情符号\",\n");
        prompt.append("    \"text\": \"简洁的行动描述（如：检查门锁）\",\n");
        prompt.append("    \"desc\": \"详细说明这个行动在当前场景中的意义\",\n");
        prompt.append("    \"action\": \"").append(getActionCode(actionType)).append("\"\n");
        prompt.append("  }\n");
        prompt.append("]\n");
        prompt.append("\n只返回JSON数组，不要其他解释。确保建议与当前场景和角色能力高度相关。");

        return prompt.toString();
    }

    /**
     * 添加法术信息到Prompt
     */
    private void appendSpellInfo(StringBuilder prompt, GameContext context) {
        prompt.append("\n【法术能力】\n");
        if (context.getSpellcastingAbility() != null) {
            prompt.append("- 施法属性: ").append(context.getSpellcastingAbility()).append("\n");
        }
        if (context.getSpellSaveDc() != null) {
            prompt.append("- 法术豁免DC: ").append(context.getSpellSaveDc()).append("\n");
        }
        if (context.getSpellAttackBonus() != null) {
            prompt.append("- 法术攻击加值: +").append(context.getSpellAttackBonus()).append("\n");
        }
        
        // 法术位
        prompt.append("- 法术位总数:\n");
        if (context.getSpellSlot1() != null && context.getSpellSlot1() > 0) {
            prompt.append("  1环: ").append(context.getSpellSlot1()).append("\n");
        }
        if (context.getSpellSlot2() != null && context.getSpellSlot2() > 0) {
            prompt.append("  2环: ").append(context.getSpellSlot2()).append("\n");
        }
        if (context.getSpellSlot3() != null && context.getSpellSlot3() > 0) {
            prompt.append("  3环: ").append(context.getSpellSlot3()).append("\n");
        }
        if (context.getSpellSlot4() != null && context.getSpellSlot4() > 0) {
            prompt.append("  4环: ").append(context.getSpellSlot4()).append("\n");
        }
        if (context.getSpellSlot5() != null && context.getSpellSlot5() > 0) {
            prompt.append("  5环: ").append(context.getSpellSlot5()).append("\n");
        }
        if (context.getSpellSlot6() != null && context.getSpellSlot6() > 0) {
            prompt.append("  6环: ").append(context.getSpellSlot6()).append("\n");
        }
        if (context.getSpellSlot7() != null && context.getSpellSlot7() > 0) {
            prompt.append("  7环: ").append(context.getSpellSlot7()).append("\n");
        }
        if (context.getSpellSlot8() != null && context.getSpellSlot8() > 0) {
            prompt.append("  8环: ").append(context.getSpellSlot8()).append("\n");
        }
        if (context.getSpellSlot9() != null && context.getSpellSlot9() > 0) {
            prompt.append("  9环: ").append(context.getSpellSlot9()).append("\n");
        }
        
        // 已知法术（JSON格式）
        if (context.getKnownSpells() != null && !context.getKnownSpells().isBlank()) {
            prompt.append("- 已知法术: ").append(context.getKnownSpells()).append("\n");
            
            // 尝试解析JSON并输出更友好的格式
            try {
                var spellsArray = objectMapper.readTree(context.getKnownSpells());
                if (spellsArray.isArray() && spellsArray.size() > 0) {
                    prompt.append("- 可用法术列表:\n");
                    for (var spell : spellsArray) {
                        String spellId = spell.asText();
                        // 将法术ID转换为可读格式（如 fire-bolt → Fire Bolt）
                        String spellName = formatSpellName(spellId);
                        prompt.append("  • ").append(spellName).append(" (").append(spellId).append(")\n");
                    }
                }
            } catch (Exception e) {
                // JSON解析失败，使用原始格式
                prompt.append("- 原始法术数据: ").append(context.getKnownSpells()).append("\n");
            }
            
            prompt.append("\n⚠️ 严格限制：你只能建议上述列表中的法术！\n");
            prompt.append("如果角色没有某个法术，绝对不要建议该法术。\n");
        } else {
            prompt.append("\n⚠️ 该角色目前没有已知法术记录。\n");
        }
    }

    /**
     * 将法术ID格式化为可读名称
     */
    private String formatSpellName(String spellId) {
        if (spellId == null || spellId.isBlank()) return "";
        // 将 kebab-case 转换为 Title Case
        String[] words = spellId.split("-");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                result.append(Character.toUpperCase(word.charAt(0)))
                      .append(word.substring(1).toLowerCase())
                      .append(" ");
            }
        }
        return result.toString().trim();
    }

    /**
     * 添加物品信息到Prompt
     */
    private void appendItemInfo(StringBuilder prompt, GameContext context) {
        prompt.append("\n【物品栏】\n");
        
        // 金钱
        if (context.getGold() != null || context.getSilver() != null || context.getCopper() != null) {
            prompt.append("- 金钱: ");
            if (context.getGold() != null && context.getGold() > 0) prompt.append(context.getGold()).append("GP ");
            if (context.getSilver() != null && context.getSilver() > 0) prompt.append(context.getSilver()).append("SP ");
            if (context.getCopper() != null && context.getCopper() > 0) prompt.append(context.getCopper()).append("CP");
            prompt.append("\n");
        }
        
        // 物品列表
        if (context.getInventoryItems() != null && !context.getInventoryItems().isEmpty()) {
            prompt.append("- 携带物品:\n");
            for (DndCharacterItem item : context.getInventoryItems()) {
                if (item.getQuantity() != null && item.getQuantity() > 0) {
                    // 使用自定义名称或物品ID
                    String itemName = item.getCustomName() != null ? item.getCustomName() : "物品(" + item.getItemId() + ")";
                    prompt.append("  • ").append(itemName);
                    if (item.getQuantity() > 1) {
                        prompt.append(" x").append(item.getQuantity());
                    }
                    if (item.getEquipped() != null && item.getEquipped()) {
                        prompt.append(" [已装备]");
                    }
                    prompt.append("\n");
                }
            }
            prompt.append("\n⚠️ 严格限制：你只能建议上述列表中的物品！\n");
            prompt.append("如果角色没有某个物品，绝对不要建议该物品。\n");
        } else {
            prompt.append("- 携带物品: （暂无）\n");
            prompt.append("\n⚠️ 该角色目前没有携带任何物品。\n");
        }
    }

    /**
     * 添加攻击信息到Prompt
     */
    private void appendAttackInfo(StringBuilder prompt, GameContext context) {
        prompt.append("\n【装备与攻击】\n");
        
        // 装备
        boolean hasEquipment = false;
        if (context.getEquipHandRight() != null) {
            prompt.append("- 主手武器: ").append(context.getEquipHandRight()).append("\n");
            hasEquipment = true;
        }
        if (context.getEquipHandLeft() != null) {
            prompt.append("- 副手/盾牌: ").append(context.getEquipHandLeft()).append("\n");
            hasEquipment = true;
        }
        if (context.getEquipTorsoArmor() != null) {
            prompt.append("- 护甲: ").append(context.getEquipTorsoArmor()).append("\n");
            hasEquipment = true;
        }
        if (context.getEquipHead() != null) {
            prompt.append("- 头部装备: ").append(context.getEquipHead()).append("\n");
            hasEquipment = true;
        }
        
        if (hasEquipment) {
            prompt.append("\n⚠️ 严格限制：攻击建议必须基于上述装备！\n");
            prompt.append("如果角色没有装备武器，建议徒手攻击或寻找武器。\n");
        } else {
            prompt.append("- 装备: （暂无装备）\n");
            prompt.append("\n⚠️ 该角色目前没有装备任何武器或护甲。\n");
        }
        
        // 六维中的相关属性
        if (context.getStrength() != null) {
            prompt.append("- 力量调整值: ").append(getAbilityModifier(context.getStrength())).append(" (用于近战攻击)\n");
        }
        if (context.getDexterity() != null) {
            prompt.append("- 敏捷调整值: ").append(getAbilityModifier(context.getDexterity())).append(" (用于远程攻击和敏捷武器)\n");
        }
    }

    /**
     * 添加技能信息到Prompt
     */
    private void appendSkillInfo(StringBuilder prompt, GameContext context) {
        prompt.append("\n【技能熟练】\n");
        if (context.getProficientSkills() != null && !context.getProficientSkills().isBlank()) {
            prompt.append("- 熟练技能: ").append(context.getProficientSkills()).append("\n");
            prompt.append("\n⚠️ 注意：熟练技能检定有熟练加值(+").append(context.getProficiencyBonus() != null ? context.getProficiencyBonus() : "?").append(")加成。\n");
        } else {
            prompt.append("- 熟练技能: （暂无记录，根据职业和背景决定）\n");
        }
        
        prompt.append("- 属性调整值:\n");
        if (context.getStrength() != null) {
            prompt.append("  • 力量: ").append(getAbilityModifier(context.getStrength())).append(" - 用于运动(ATHLETICS)检定\n");
        }
        if (context.getDexterity() != null) {
            prompt.append("  • 敏捷: ").append(getAbilityModifier(context.getDexterity())).append(" - 用于杂技(ACROBATICS)、巧手(SLEIGHT_OF_HAND)、隐匿(STEALTH)检定\n");
        }
        if (context.getIntelligence() != null) {
            prompt.append("  • 智力: ").append(getAbilityModifier(context.getIntelligence())).append(" - 用于奥秘(ARCANA)、历史(HISTORY)、调查(INVESTIGATION)、自然(NATURE)、宗教(RELIGION)检定\n");
        }
        if (context.getWisdom() != null) {
            prompt.append("  • 感知: ").append(getAbilityModifier(context.getWisdom())).append(" - 用于驯兽(ANIMAL_HANDLING)、洞悉(INSIGHT)、医药(MEDICINE)、察觉(PERCEPTION)、生存(SURVIVAL)检定\n");
        }
        if (context.getCharisma() != null) {
            prompt.append("  • 魅力: ").append(getAbilityModifier(context.getCharisma())).append(" - 用于欺瞒(DECEPTION)、威吓(INTIMIDATION)、表演(PERFORMANCE)、说服(PERSUASION)检定\n");
        }
        prompt.append("\n💡 提示：根据当前场景选择合适的技能进行检定。\n");
    }

    /**
     * 计算属性调整值
     */
    private int getAbilityModifier(int score) {
        return (score - 10) / 2;
    }

    private String getActionTypeName(String actionType) {
        return switch (actionType.toLowerCase()) {
            case "dice" -> "骰子检定";
            case "attack" -> "攻击行动";
            case "spell" -> "法术施放";
            case "item" -> "物品使用";
            case "move" -> "移动行动";
            case "perception" -> "侦查感知";
            default -> "通用行动";
        };
    }

    private int getSuggestionCount(String actionType) {
        return switch (actionType.toLowerCase()) {
            case "spell" -> 6;  // 法术可以有更多选项
            case "perception" -> 4;
            default -> 4;
        };
    }

    private String getActionTypeGuide(String actionType) {
        return switch (actionType.toLowerCase()) {
            case "dice" -> """
                建议包含：
                - 力量检定(ATHLETICS)：推拉重物、攀爬
                - 敏捷检定(ACROBATICS/SLEIGHT_OF_HAND)：保持平衡、解除机关
                - 智力检定(INVESTIGATION/ARCANA)：分析线索、识别魔法
                - 感知检定(PERCEPTION/INSIGHT)：察觉危险、洞察谎言
                - 魅力检定(PERSUASION/DECEPTION/INTIMIDATION)：说服、欺骗、威胁
                """;
            case "attack" -> """
                建议包含：
                - 近战武器攻击
                - 远程武器攻击
                - 特殊攻击（偷袭、夹击等）
                - 制服/非致命攻击
                """;
            case "spell" -> """
                建议包含：
                - 攻击性法术（火球、闪电等）
                - 防御性法术（护盾、防护等）
                - 控制性法术（人类定身、隐形等）
                - 治疗/增益法术
                """;
            case "item" -> """
                建议包含：
                - 消耗品（药水、卷轴、炸弹）
                - 工具（钥匙、绳索、陷阱工具）
                - 投掷物（油脂、火把）
                """;
            case "move" -> """
                建议包含：
                - 前进/后退
                - 寻找掩体
                - 脱离战斗
                - 攀爬/跳跃
                """;
            case "perception" -> """
                建议包含：
                - 被动感知
                - 主动侦查
                - 聆听
                - 搜索
                """;
            default -> "";
        };
    }

    /**
     * 调用AI API
     */
    private String callAiApi(AiProviderConfig.ProviderSettings settings, String prompt) {
        // 使用HTTP客户端调用AI
        try {
            // 检查配置是否有效
            if (!settings.isConfigured()) {
                log.warn("AI provider 未配置 API Key，跳过AI调用");
                return "[]";
            }
            
            // 构建请求体（使用可变集合避免UnsupportedOperationException）
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", settings.getModel() != null ? settings.getModel() : "qwen-turbo");
            
            Map<String, String> messageMap = new HashMap<>();
            messageMap.put("role", "user");
            messageMap.put("content", prompt);
            
            List<Map<String, String>> messagesList = new ArrayList<>();
            messagesList.add(messageMap);
            requestBody.put("messages", messagesList);
            requestBody.put("temperature", 0.7);
            
            // 构建请求头
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("Authorization", "Bearer " + settings.getApiKey());
            headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
            
            var request = new org.springframework.http.HttpEntity<>(requestBody, headers);

            String apiUrl = settings.getApiUrl();
            log.debug("调用AI生成建议: model={}, url={}", settings.getModel(), apiUrl);
            
            var restTemplate = new org.springframework.web.client.RestTemplate();
            restTemplate.getMessageConverters().add(new org.springframework.http.converter.StringHttpMessageConverter());
            
            var response = restTemplate.postForEntity(apiUrl, request, String.class);

            // 检查响应
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                log.warn("AI API返回非成功状态或空响应: {}", response.getStatusCode());
                return "[]";
            }

            // 解析响应
            var jsonNode = objectMapper.readTree(response.getBody());
            var choices = jsonNode.path("choices");
            if (choices.isArray() && !choices.isEmpty()) {
                String content = choices.get(0).path("message").path("content").asText();
                log.debug("AI响应: {}", content.substring(0, Math.min(200, content.length())));
                return content;
            }
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            log.error("AI API HTTP错误: status={}, body={}, provider={}, model={}", 
                e.getStatusCode(),
                e.getResponseBodyAsString(),
                settings.getName(),
                settings.getModel());
        } catch (Exception e) {
            log.error("AI API调用失败: {} - {}, provider={}, model={}, url={}", 
                e.getClass().getSimpleName(),
                e.getMessage() != null ? e.getMessage() : "null",
                settings.getName(),
                settings.getModel(),
                settings.getApiUrl());
        }
        return "[]";
    }

    /**
     * 解析AI响应
     */
    private List<Map<String, String>> parseAiResponse(String response, String actionType) {
        List<Map<String, String>> suggestions = new ArrayList<>();

        try {
            // 尝试解析JSON
            if (response.startsWith("[") || response.startsWith("```json")) {
                String jsonStr = response.trim();
                if (jsonStr.startsWith("```json")) {
                    jsonStr = jsonStr.substring(7);
                }
                if (jsonStr.endsWith("```")) {
                    jsonStr = jsonStr.substring(0, jsonStr.length() - 3);
                }
                jsonStr = jsonStr.trim();

                var array = objectMapper.readTree(jsonStr);
                if (array.isArray()) {
                    for (var item : array) {
                        Map<String, String> suggestion = new HashMap<>();
                        suggestion.put("icon", item.has("icon") ? item.get("icon").asText() : "🎲");
                        suggestion.put("text", item.has("text") ? item.get("text").asText() : item.has("name") ? item.get("name").asText() : "");
                        suggestion.put("desc", item.has("desc") ? item.get("desc").asText() : item.has("description") ? item.get("description").asText() : "");
                        suggestion.put("action", getActionCode(actionType));
                        suggestions.add(suggestion);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("解析AI响应失败: {}", e.getMessage());
        }

        // 如果解析失败或为空，返回备用建议
        if (suggestions.isEmpty()) {
            return getFallbackSuggestions(actionType);
        }

        return suggestions;
    }

    private String getActionCode(String actionType) {
        return switch (actionType.toLowerCase()) {
            case "dice" -> "ROLL_CHECK";
            case "attack" -> "ATTACK";
            case "spell" -> "CAST_SPELL";
            case "item" -> "USE_ITEM";
            case "move" -> "MOVE";
            case "perception" -> "ROLL_CHECK";
            default -> "CHAT";
        };
    }

    /**
     * 备用建议（当AI调用失败时）
     */
    private List<Map<String, String>> getFallbackSuggestions(String actionType) {
        List<Map<String, String>> suggestions = new ArrayList<>();

        switch (actionType.toLowerCase()) {
            case "dice" -> {
                suggestions.add(createSuggestion("🎲", "力量检定", "尝试推开沉重的石门", "ROLL_CHECK", "ability", "STRENGTH"));
                suggestions.add(createSuggestion("🎲", "敏捷检定", "躲避滚落的巨石", "ROLL_CHECK", "ability", "DEXTERITY"));
                suggestions.add(createSuggestion("🎲", "感知检定", "察觉隐藏的陷阱", "ROLL_CHECK", "ability", "WISDOM"));
                suggestions.add(createSuggestion("🎲", "魅力检定", "说服守卫放行", "ROLL_CHECK", "ability", "CHARISMA"));
            }
            case "attack" -> {
                suggestions.add(createSuggestion("⚔️", "近战攻击", "使用武器进行近战打击", "ATTACK", "attackType", "MELEE"));
                suggestions.add(createSuggestion("🏹", "远程攻击", "使用弓箭远程射击", "ATTACK", "attackType", "RANGED"));
                suggestions.add(createSuggestion("🎯", "精准射击", "瞄准弱点攻击", "ATTACK", "advantage", "true"));
                suggestions.add(createSuggestion("🛡️", "防御姿态", "举盾防御，等待时机", "DEFEND", "", ""));
            }
            case "spell" -> {
                suggestions.add(createSuggestion("🔥", "火焰箭", "对敌人造成火焰伤害", "CAST_SPELL", "spellName", "fire-bolt"));
                suggestions.add(createSuggestion("❄️", "冷冻射线", "冻结敌人并造成伤害", "CAST_SPELL", "spellName", "ray-of-frost"));
                suggestions.add(createSuggestion("⚡", "闪电术", "对单一目标造成电击", "CAST_SPELL", "spellName", "lightning-bolt"));
                suggestions.add(createSuggestion("🛡️", "护盾术", "提升自身护甲等级", "CAST_SPELL", "spellName", "shield"));
                suggestions.add(createSuggestion("✨", "魅惑人类", "使敌人暂时友好", "CAST_SPELL", "spellName", "charm-person"));
                suggestions.add(createSuggestion("💨", "加速术", "提升自身速度", "CAST_SPELL", "spellName", "expeditious-retreat"));
            }
            case "item" -> {
                suggestions.add(createSuggestion("🧪", "治疗药水", "恢复生命值", "USE_ITEM", "itemName", "healing-potion"));
                suggestions.add(createSuggestion("💣", "炼金炸弹", "对敌人造成范围伤害", "USE_ITEM", "itemName", "alchemical-fire"));
                suggestions.add(createSuggestion("📜", "魔法卷轴", "使用卷轴施放法术", "USE_ITEM", "itemName", "scroll"));
                suggestions.add(createSuggestion("🔑", "使用钥匙", "打开锁住的门", "USE_ITEM", "itemName", "key"));
            }
            case "move" -> {
                suggestions.add(createSuggestion("🏃", "向前移动", "接近敌人或目标", "MOVE", "direction", "forward"));
                suggestions.add(createSuggestion("🔄", "侧翼移动", "绕到敌人侧面", "MOVE", "direction", "flank"));
                suggestions.add(createSuggestion("🛡️", "寻找掩体", "移动到掩护位置", "MOVE", "direction", "cover"));
                suggestions.add(createSuggestion("⬆️", "攀爬高处", "获得视野优势", "MOVE", "direction", "climb"));
            }
            case "perception" -> {
                suggestions.add(createSuggestion("👁️", "侦查环境", "检查周围环境", "ROLL_CHECK", "skill", "PERCEPTION"));
                suggestions.add(createSuggestion("🔍", "搜索物品", "寻找隐藏物品", "ROLL_CHECK", "skill", "INVESTIGATION"));
                suggestions.add(createSuggestion("👂", "聆听动静", "察觉隐藏敌人", "ROLL_CHECK", "skill", "PERCEPTION"));
                suggestions.add(createSuggestion("🔮", "侦测魔法", "感知魔法波动", "CAST_SPELL", "spellName", "detect-magic"));
            }
            default -> {
                suggestions.add(createSuggestion("💬", "自由行动", "描述你想做什么", "CHAT", "", ""));
            }
        }

        return suggestions;
    }

    private Map<String, String> createSuggestion(String icon, String text, String desc, String action, String paramKey, String paramValue) {
        Map<String, String> suggestion = new HashMap<>();
        suggestion.put("icon", icon);
        suggestion.put("text", text);
        suggestion.put("desc", desc);
        suggestion.put("action", action);
        if (!paramKey.isEmpty() && !paramValue.isEmpty()) {
            suggestion.put(paramKey, paramValue);
        }
        return suggestion;
    }

    /**
     * 游戏上下文
     */
    @Data
    private static class GameContext {
        private String characterName;
        private String characterClass;
        private Integer characterLevel;
        private String characterRace;
        private Integer strength;
        private Integer dexterity;
        private Integer constitution;
        private Integer intelligence;
        private Integer wisdom;
        private Integer charisma;
        private Integer currentHp;
        private Integer maxHp;
        private Integer armorClass;
        private Integer proficiencyBonus;
        
        // 技能熟练
        private String proficientSkills;
        
        // 法术信息
        private String spellcastingAbility;
        private Integer spellSaveDc;
        private Integer spellAttackBonus;
        private String knownSpells;  // JSON格式，包含所有已知法术
        private Integer spellSlot1;
        private Integer spellSlot2;
        private Integer spellSlot3;
        private Integer spellSlot4;
        private Integer spellSlot5;
        private Integer spellSlot6;
        private Integer spellSlot7;
        private Integer spellSlot8;
        private Integer spellSlot9;
        
        // 装备信息
        private String equipHead;
        private String equipHandRight;
        private String equipHandLeft;
        private String equipTorsoArmor;
        private String equipOuterTorso;
        
        // 物品栏
        private List<DndCharacterItem> inventoryItems;
        private Long gold;
        private Long silver;
        private Long copper;
        
        // 上下文信息
        private List<DndMessage> recentMessages;
        private String aiHistory;
        private boolean inCombat;
        private List<DndCondition> conditions;
    }
}

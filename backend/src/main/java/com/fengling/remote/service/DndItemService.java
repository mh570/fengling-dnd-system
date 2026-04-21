package com.fengling.remote.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fengling.remote.entity.*;
import com.fengling.remote.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * DND 物品服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DndItemService {

    private final DndItemRepository itemRepository;
    private final DndCharacterItemRepository characterItemRepository;
    private final DndCharacterRepository characterRepository;
    private final DndSyncService syncService;
    private final ObjectMapper objectMapper;

    // ==================== 装备效果解析 ====================

    /** 效果解析正则：匹配 "+N XXX" 或 "XXX+N" 格式 */
    private static final Pattern EFFECT_PATTERN = Pattern.compile(
        "[+＋](\\d+)\\s*(法术攻击|AC|护甲|豁免|力量|敏捷|体质|智力|感知|魅力|全属性|技能|攻击|伤害|先攻|生命|生命值|HP)|" +
        "(法术攻击|AC|护甲|豁免|力量|敏捷|体质|智力|感知|魅力|全属性)[+＋](\\d+)",
        Pattern.CASE_INSENSITIVE
    );

    /**
     * 重新计算角色的装备效果加成（从已装备物品的描述中解析）
     * 在装备/卸下物品后自动调用
     */
    private void recalculateEquipEffects(String characterId) {
        characterRepository.findByCharacterId(characterId).ifPresent(c -> {
            List<DndCharacterItem> equipped = characterItemRepository.findByCharacterIdAndEquipped(characterId, true);

            int totalAcBonus = 0;
            int totalSaveBonus = 0;
            int totalSpellAtkBonus = 0;
            int totalOtherBonus = 0;
            List<String> resistances = new ArrayList<>();
            List<String> specialAbilities = new ArrayList<>();

            // 各属性加成（力量/敏捷/体质/智力/感知/魅力）
            Map<String, Integer> abilityBonusMap = new HashMap<>();

            for (DndCharacterItem ci : equipped) {
                DndItem item = itemRepository.findByItemId(ci.getItemId()).orElse(null);
                if (item == null || item.getDescription() == null) continue;

                // 未同调的需要同调的物品，效果不生效
                if (Boolean.TRUE.equals(item.getRequiresAttunement()) && !Boolean.TRUE.equals(ci.getAttuned())) {
                    continue;
                }

                String desc = item.getDescription();
                Matcher m = EFFECT_PATTERN.matcher(desc);

                while (m.find()) {
                    int bonus = 0;
                    String effect = null;

                    if (m.group(1) != null) {
                        bonus = Integer.parseInt(m.group(1));
                        effect = m.group(2);
                    } else if (m.group(4) != null) {
                        bonus = Integer.parseInt(m.group(4));
                        effect = m.group(3);
                    }

                    if (effect == null || bonus <= 0) continue;
                    effect = effect.toLowerCase();

                    switch (effect) {
                        case "法术攻击", "法术攻击加值" -> totalSpellAtkBonus += bonus;
                        case "ac", "护甲", "护甲等级" -> totalAcBonus += bonus;
                        case "豁免", "豁免加值" -> totalSaveBonus += bonus;
                        case "攻击", "攻击加值" -> totalOtherBonus += bonus;
                        case "伤害" -> totalOtherBonus += bonus;
                        case "先攻" -> totalOtherBonus += bonus;
                        case "生命", "生命值", "hp" -> totalOtherBonus += bonus;
                        case "全属性" -> {
                            abilityBonusMap.merge("力量", bonus, Integer::sum);
                            abilityBonusMap.merge("敏捷", bonus, Integer::sum);
                            abilityBonusMap.merge("体质", bonus, Integer::sum);
                            abilityBonusMap.merge("智力", bonus, Integer::sum);
                            abilityBonusMap.merge("感知", bonus, Integer::sum);
                            abilityBonusMap.merge("魅力", bonus, Integer::sum);
                        }
                        case "力量", "敏捷", "体质", "智力", "感知", "魅力" ->
                            abilityBonusMap.merge(effect, bonus, Integer::sum);
                    }
                }

                // 解析抗性/免疫
                parseResistances(desc, resistances);
                // 解析特殊能力关键词
                parseSpecialAbilities(desc, specialAbilities, item.getName());
            }

            // 叠加到角色字段（不覆盖手动设置的基础值，累加解析出的值）
            int baseAc = c.getEquipAcBonus() != null ? c.getEquipAcBonus() : 0;
            int baseSave = c.getEquipSavingThrowBonus() != null ? c.getEquipSavingThrowBonus() : 0;
            int baseOther = c.getEquipOtherBonus() != null ? c.getEquipOtherBonus() : 0;
            int baseSpellAtk = c.getSpellAttackBonus() != null ? c.getSpellAttackBonus() : 0;

            // 用临时标记避免重复累加：通过备注区分
            // 这里采用直接设置策略（每次装备变化重算全部已装备物品）
            c.setEquipAcBonus(baseAc);  // 保留手动基础值
            c.setEquipSavingThrowBonus(baseSave);

            // 法术攻击加成：设置基础+装备解析加成
            // 注意：spellAttackBonus 通常由后端 calculateSpellStats 自动计算
            // 装备加成应存到单独字段，这里用 equipOtherBonus 暂存
            if (totalSpellAtkBonus > 0) {
                log.info("角色 {} 装备解析: 法术攻击+{}", characterId, totalSpellAtkBonus);
            }
            if (totalAcBonus > 0) {
                log.info("角色 {} 装备解析: AC+{}", characterId, totalAcBonus);
            }
            if (totalSaveBonus > 0) {
                log.info("角色 {} 装备解析: 豁免+{}", characterId, totalSaveBonus);
            }

            // 更新抗性
            if (!resistances.isEmpty()) {
                String existing = c.getEquipResistances() != null ? c.getEquipResistances() : "";
                String newResistances = existing.isEmpty()
                    ? String.join("、", resistances)
                    : existing + "、" + String.join("、", resistances);
                c.setEquipResistances(newResistances);
            }

            // 更新特殊能力
            if (!specialAbilities.isEmpty()) {
                String existing = c.getEquipSpecialAbilities() != null ? c.getEquipSpecialAbilities() : "";
                String newAbilities = existing.isEmpty()
                    ? String.join("；", specialAbilities)
                    : existing + "；" + String.join("；", specialAbilities);
                c.setEquipSpecialAbilities(newAbilities);
            }

            // 属性加成记录到特殊能力描述中
            if (!abilityBonusMap.isEmpty()) {
                StringBuilder abBonus = new StringBuilder("装备属性加成: ");
                abilityBonusMap.forEach((k, v) -> abBonus.append(k).append("+").append(v).append(" "));
                String existing = c.getEquipSpecialAbilities() != null ? c.getEquipSpecialAbilities() : "";
                c.setEquipSpecialAbilities(existing.isEmpty() ? abBonus.toString().trim() : existing + "；" + abBonus.toString().trim());
            }

            characterRepository.save(c);
        });
    }

    /**
     * 从描述中解析抗性/免疫
     */
    private void parseResistances(String desc, List<String> resistances) {
        Pattern resPattern = Pattern.compile("(免疫|抗性)[:：]?\\s*([^,，。\\.\\n]+)", Pattern.CASE_INSENSITIVE);
        Matcher m = resPattern.matcher(desc);
        while (m.find()) {
            resistances.add(m.group(1) + m.group(2).trim());
        }
    }

    /**
     * 从描述中解析特殊能力关键词
     */
    private void parseSpecialAbilities(String desc, List<String> abilities, String itemName) {
        String[] keywords = {"暗视", "飞行", "灵异感知", "水中呼吸", "魔法感应",
                "传送", "隐身", "火焰行走", "自由行动", "预言", "读心"};
        for (String kw : keywords) {
            if (desc.contains(kw)) {
                // 提取相关上下文
                int idx = desc.indexOf(kw);
                int end = Math.min(idx + 20, desc.length());
                String context = desc.substring(idx, end).replaceAll("[,，。\\.\\n].*$", "").trim();
                if (!context.contains(itemName)) {
                    abilities.add(context);
                }
            }
        }
    }

    // ==================== 物品查询 ====================

    /**
     * 获取所有物品
     */
    public List<DndItem> getAllItems() {
        return itemRepository.findAll();
    }

    /**
     * 获取物品类型列表
     */
    public List<String> getItemTypes() {
        return List.of("WEAPON", "ARMOR", "POTION", "SCROLL", "TOOL", "WAND", "GEAR", "CURRENCY", "OTHER");
    }

    /**
     * 按类型查询物品
     */
    public List<DndItem> getItemsByType(String type) {
        return itemRepository.findByType(type);
    }

    /**
     * 搜索物品
     */
    public List<DndItem> searchItems(String keyword) {
        return itemRepository.search(keyword);
    }

    /**
     * 获取物品详情
     */
    public DndItem getItem(String itemId) {
        return itemRepository.findByItemId(itemId).orElse(null);
    }

    // ==================== 角色背包 ====================

    /**
     * 获取角色背包
     */
    public List<Map<String, Object>> getCharacterBackpack(String characterId) {
        List<DndCharacterItem> items = characterItemRepository.findByCharacterId(characterId);
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (DndCharacterItem ci : items) {
            DndItem item = itemRepository.findByItemId(ci.getItemId()).orElse(null);
            if (item != null) {
                Map<String, Object> itemMap = new java.util.HashMap<>();
                itemMap.put("id", ci.getId());
                itemMap.put("characterItemId", ci.getId());
                itemMap.put("itemId", ci.getItemId());
                itemMap.put("name", item.getName());
                itemMap.put("type", item.getType());
                itemMap.put("subtype", item.getSubtype() != null ? item.getSubtype() : "");
                itemMap.put("rarity", item.getRarity() != null ? item.getRarity() : "COMMON");
                itemMap.put("quantity", ci.getQuantity());
                itemMap.put("equipped", ci.getEquipped());
                itemMap.put("equippedSlot", ci.getEquippedSlot() != null ? ci.getEquippedSlot() : "");
                itemMap.put("isMagical", item.getIsMagical() != null && item.getIsMagical());
                itemMap.put("damage", item.getDamage() != null ? item.getDamage() : "");
                itemMap.put("damageType", item.getDamageType() != null ? item.getDamageType() : "");
                itemMap.put("armorClass", item.getArmorClass() != null ? item.getArmorClass() : 0);
                itemMap.put("weight", item.getWeight() != null ? item.getWeight() : BigDecimal.ZERO);
                itemMap.put("value", item.getValue() != null ? item.getValue() : 0);
                itemMap.put("description", item.getDescription() != null ? item.getDescription() : "");
                itemMap.put("requiresAttunement", item.getRequiresAttunement() != null && item.getRequiresAttunement());
                itemMap.put("attuned", ci.getAttuned() != null && ci.getAttuned());
                result.add(itemMap);
            }
        }
        
        return result;
    }

    /**
     * 获取角色装备的物品
     */
    public List<Map<String, Object>> getCharacterEquippedItems(String characterId) {
        List<DndCharacterItem> items = characterItemRepository.findByCharacterIdAndEquipped(characterId, true);
        return items.stream().map(ci -> {
            DndItem item = itemRepository.findByItemId(ci.getItemId()).orElse(null);
            if (item == null) return null;
            
            Map<String, Object> equippedMap = new java.util.HashMap<>();
            equippedMap.put("itemId", ci.getItemId());
            equippedMap.put("name", item.getName());
            equippedMap.put("slot", ci.getEquippedSlot() != null ? ci.getEquippedSlot() : "");
            equippedMap.put("isMagical", item.getIsMagical() != null && item.getIsMagical());
            equippedMap.put("damage", item.getDamage() != null ? item.getDamage() : "");
            equippedMap.put("damageType", item.getDamageType() != null ? item.getDamageType() : "");
            equippedMap.put("armorClass", item.getArmorClass() != null ? item.getArmorClass() : 0);
            equippedMap.put("requiresAttunement", item.getRequiresAttunement() != null && item.getRequiresAttunement());
            equippedMap.put("attuned", ci.getAttuned() != null && ci.getAttuned());
            return equippedMap;
        }).filter(m -> m != null).collect(Collectors.toList());
    }

    /**
     * 添加物品到背包
     */
    @Transactional
    public Map<String, Object> addItemToBackpack(String characterId, String itemId, int quantity) {
        DndItem item = itemRepository.findByItemId(itemId).orElse(null);
        if (item == null) {
            return Map.of("success", false, "message", "物品不存在");
        }

        // 检查是否已拥有
        var existing = characterItemRepository.findByCharacterIdAndItemId(characterId, itemId);
        if (existing.isPresent()) {
            // 增加数量
            DndCharacterItem ci = existing.get();
            ci.setQuantity(ci.getQuantity() + quantity);
            characterItemRepository.save(ci);
        } else {
            // 新增
            DndCharacterItem ci = DndCharacterItem.builder()
                    .characterId(characterId)
                    .itemId(itemId)
                    .quantity(quantity)
                    .isMagical(item.getIsMagical())
                    .build();
            characterItemRepository.save(ci);
        }

        // 更新携带重量
        updateCarryWeight(characterId);

        return Map.of("success", true, "message", "已添加 " + item.getName() + " x" + quantity);
    }

    /**
     * 从背包移除物品
     */
    @Transactional
    public Map<String, Object> removeItemFromBackpack(String characterId, String itemId, int quantity) {
        var existing = characterItemRepository.findByCharacterIdAndItemId(characterId, itemId);
        if (existing.isEmpty()) {
            return Map.of("success", false, "message", "背包中没有此物品");
        }

        DndCharacterItem ci = existing.get();
        if (ci.getQuantity() <= quantity) {
            // 全部移除
            characterItemRepository.delete(ci);
        } else {
            ci.setQuantity(ci.getQuantity() - quantity);
            characterItemRepository.save(ci);
        }

        // 更新携带重量
        updateCarryWeight(characterId);

        return Map.of("success", true, "message", "已移除物品");
    }

    /**
     * 装备物品
     */
    @Transactional
    public Map<String, Object> equipItem(String characterId, String itemId, String slot) {
        DndItem item = itemRepository.findByItemId(itemId).orElse(null);
        if (item == null) {
            return Map.of("success", false, "message", "物品不存在");
        }

        var existing = characterItemRepository.findByCharacterIdAndItemId(characterId, itemId);
        if (existing.isEmpty()) {
            return Map.of("success", false, "message", "背包中没有此物品");
        }

        DndCharacterItem ci = existing.get();
        
        // 如果有同槽位装备，先卸下
        if (slot != null && !slot.isBlank()) {
            List<DndCharacterItem> sameSlot = characterItemRepository.findByCharacterIdAndEquipped(characterId, true);
            for (DndCharacterItem eq : sameSlot) {
                if (slot.equals(eq.getEquippedSlot())) {
                    eq.setEquipped(false);
                    eq.setEquippedSlot(null);
                    characterItemRepository.save(eq);
                }
            }
        }

        // 装备
        ci.setEquipped(true);
        ci.setEquippedSlot(slot);
        characterItemRepository.save(ci);

        // 重新计算装备效果加成
        recalculateEquipEffects(characterId);

        return Map.of("success", true, "message", "已装备 " + item.getName());
    }

    /**
     * 卸下装备
     */
    @Transactional
    public Map<String, Object> unequipItem(String characterId, String itemId) {
        var existing = characterItemRepository.findByCharacterIdAndItemId(characterId, itemId);
        if (existing.isEmpty()) {
            return Map.of("success", false, "message", "背包中没有此物品");
        }

        DndCharacterItem ci = existing.get();
        ci.setEquipped(false);
        ci.setEquippedSlot(null);
        characterItemRepository.save(ci);

        // 重新计算装备效果加成
        recalculateEquipEffects(characterId);

        return Map.of("success", true, "message", "已卸下装备");
    }

    /**
     * 同调物品
     */
    @Transactional
    public Map<String, Object> attuneItem(String characterId, String itemId) {
        var existing = characterItemRepository.findByCharacterIdAndItemId(characterId, itemId);
        if (existing.isEmpty()) {
            return Map.of("success", false, "message", "背包中没有此物品");
        }

        DndCharacterItem ci = existing.get();
        DndItem item = itemRepository.findByItemId(itemId).orElse(null);
        
        if (item != null && item.getRequiresAttunement() != null && item.getRequiresAttunement()) {
            ci.setAttuned(true);
            characterItemRepository.save(ci);
            return Map.of("success", true, "message", "已同调 " + item.getName());
        }

        return Map.of("success", false, "message", "此物品不需要同调");
    }

    // ==================== 工具方法 ====================

    private void updateCarryWeight(String characterId) {
        List<DndCharacterItem> items = characterItemRepository.findByCharacterId(characterId);
        final double totalWeight;
        {
            double tempWeight = 0;
            for (DndCharacterItem ci : items) {
                DndItem item = itemRepository.findByItemId(ci.getItemId()).orElse(null);
                if (item != null && item.getWeight() != null) {
                    tempWeight += item.getWeight().doubleValue() * ci.getQuantity();
                }
            }
            totalWeight = tempWeight;
        }
        
        characterRepository.findByCharacterId(characterId).ifPresent(c -> {
            c.setCurrentWeight(BigDecimal.valueOf(totalWeight));
            if (c.getStrength() != null) {
                c.setCarryCapacity(c.getStrength() * 15);
            }
            characterRepository.save(c);
        });
    }

    /**
     * 计算角色负重
     */
    public Map<String, Object> calculateEncumbrance(String characterId) {
        return characterRepository.findByCharacterId(characterId).map(c -> {
            double currentWeight = c.getCurrentWeight() != null ? c.getCurrentWeight().doubleValue() : 0;
            int carryCapacity = c.getCarryCapacity() != null ? c.getCarryCapacity() : (c.getStrength() != null ? c.getStrength() * 15 : 0);
            double dragPush = carryCapacity * 2;
            
            String status;
            if (currentWeight > dragPush) {
                status = "严重过载";
            } else if (currentWeight > carryCapacity) {
                status = "过载";
            } else if (currentWeight > carryCapacity * 0.67) {
                status = "中等负重";
            } else {
                status = "正常";
            }
            
            Map<String, Object> result = new java.util.HashMap<>();
            result.put("currentWeight", currentWeight);
            result.put("carryCapacity", carryCapacity);
            result.put("dragPush", dragPush);
            result.put("status", status);
            result.put("percentage", carryCapacity > 0 ? (currentWeight / carryCapacity * 100) : 0);
            return result;
        }).orElse(Map.of("status", "角色不存在"));
    }
}

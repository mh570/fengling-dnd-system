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
import java.util.List;
import java.util.Map;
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

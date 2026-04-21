package com.fengling.remote.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fengling.remote.dto.DndImportResult;
import com.fengling.remote.entity.DndClassFeature;
import com.fengling.remote.entity.DndItem;
import com.fengling.remote.repository.DndClassFeatureRepository;
import com.fengling.remote.repository.DndItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * DND数据导入服务
 * 从D&D 5e API导入物品和职业特性数据
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DndDataImportService {

    private final DndApiClient apiClient;
    private final DndItemRepository itemRepository;
    private final DndClassFeatureRepository featureRepository;

    /**
     * 导入所有物品数据
     */
    @Transactional
    public DndImportResult importItems() {
        long startTime = System.currentTimeMillis();
        log.info("Starting DND items import...");

        AtomicInteger totalCount = new AtomicInteger(0);
        AtomicInteger importedCount = new AtomicInteger(0);
        AtomicInteger skippedCount = new AtomicInteger(0);
        AtomicInteger failedCount = new AtomicInteger(0);

        try {
            // 获取物品列表
            List<JsonNode> equipmentList = apiClient.fetchEquipmentList();
            totalCount.set(equipmentList.size());
            log.info("Found {} equipment items to import", totalCount.get());

            // 逐个获取详情并导入
            for (int i = 0; i < equipmentList.size(); i++) {
                JsonNode itemSummary = equipmentList.get(i);
                String index = itemSummary.get("index").asText();

                try {
                    // 检查是否已存在
                    if (itemRepository.existsByItemId(index)) {
                        skippedCount.incrementAndGet();
                        log.debug("Item {} already exists, skipping", index);
                        continue;
                    }

                    // 获取详情
                    JsonNode detail = apiClient.fetchEquipmentDetail(index);
                    DndItem item = convertToDndItem(detail);

                    // 保存
                    itemRepository.save(item);
                    importedCount.incrementAndGet();

                    if ((i + 1) % 50 == 0) {
                        log.info("Imported {}/{} items...", i + 1, totalCount.get());
                    }

                    // 延迟避免请求过快
                    Thread.sleep(50);

                } catch (Exception e) {
                    failedCount.incrementAndGet();
                    log.error("Failed to import item {}: {}", index, e.getMessage());
                }
            }

            long duration = System.currentTimeMillis() - startTime;
            log.info("Items import completed. Total: {}, Imported: {}, Skipped: {}, Failed: {}, Duration: {}ms",
                    totalCount.get(), importedCount.get(), skippedCount.get(), failedCount.get(), duration);

            return DndImportResult.success("ITEMS", totalCount.get(), importedCount.get(), skippedCount.get())
                    .toBuilder()
                    .failedCount(failedCount.get())
                    .durationMs(duration)
                    .build();

        } catch (Exception e) {
            log.error("Items import failed: {}", e.getMessage(), e);
            return DndImportResult.error("ITEMS", e.getMessage());
        }
    }

    /**
     * 导入所有职业特性数据
     */
    @Transactional
    public DndImportResult importClassFeatures() {
        long startTime = System.currentTimeMillis();
        log.info("Starting DND class features import...");

        AtomicInteger totalCount = new AtomicInteger(0);
        AtomicInteger importedCount = new AtomicInteger(0);
        AtomicInteger skippedCount = new AtomicInteger(0);
        AtomicInteger failedCount = new AtomicInteger(0);

        try {
            // 获取职业列表
            List<JsonNode> classesList = apiClient.fetchClassesList();
            log.info("Found {} classes to process", classesList.size());

            for (JsonNode classSummary : classesList) {
                String classIndex = classSummary.get("index").asText();
                String className = classSummary.get("name").asText();

                log.info("Processing class: {}", className);

                // 获取每个等级的数据
                for (int level = 1; level <= 20; level++) {
                    try {
                        JsonNode levelData = apiClient.fetchClassLevel(classIndex, level);

                        // 处理特性
                        JsonNode features = levelData.get("features");
                        if (features != null && features.isArray()) {
                            for (JsonNode feature : features) {
                                totalCount.incrementAndGet();

                                String featureName = feature.get("name").asText();

                                // 检查是否已存在
                                if (featureRepository.existsByClassNameAndLevelAndFeatureName(className, level, featureName)) {
                                    skippedCount.incrementAndGet();
                                    continue;
                                }

                                // 获取特性详情
                                String featureIndex = feature.get("index").asText();
                                DndClassFeature featureEntity = convertToClassFeature(className, level, feature, featureIndex);

                                featureRepository.save(featureEntity);
                                importedCount.incrementAndGet();
                            }
                        }

                        // 处理法术位
                        JsonNode spellcasting = levelData.get("spellcasting");
                        final int currentLevel = level; // 用于 lambda 的 final 变量
                        if (spellcasting != null) {
                            spellcasting.fields().forEachRemaining(entry -> {
                                String key = entry.getKey();
                                JsonNode value = entry.getValue();

                                if (key.startsWith("spell_slots_level_") && value.isNumber() && value.asInt() > 0) {
                                    totalCount.incrementAndGet();

                                    int spellLevel = Integer.parseInt(key.replace("spell_slots_level_", ""));
                                    int slots = value.asInt();
                                    String featureName = "Spell Slots Level " + spellLevel + ": " + slots + " slots";

                                    if (!featureRepository.existsByClassNameAndLevelAndFeatureName(className, currentLevel, featureName)) {
                                        DndClassFeature slotFeature = DndClassFeature.builder()
                                                .className(className)
                                                .level(currentLevel)
                                                .featureName(featureName)
                                                .featureDesc("Gain " + slots + " level " + spellLevel + " spell slots")
                                                .isSpell(true)
                                                .spellLevel(spellLevel)
                                                .spellcastingType("SPELLSLOT")
                                                .build();

                                        featureRepository.save(slotFeature);
                                        importedCount.incrementAndGet();
                                    } else {
                                        skippedCount.incrementAndGet();
                                    }
                                }
                            });
                        }

                        Thread.sleep(50);

                    } catch (Exception e) {
                        failedCount.incrementAndGet();
                        log.error("Failed to process level {} for {}: {}", level, className, e.getMessage());
                    }
                }
            }

            long duration = System.currentTimeMillis() - startTime;
            log.info("Class features import completed. Total: {}, Imported: {}, Skipped: {}, Failed: {}, Duration: {}ms",
                    totalCount.get(), importedCount.get(), skippedCount.get(), failedCount.get(), duration);

            return DndImportResult.success("CLASS_FEATURES", totalCount.get(), importedCount.get(), skippedCount.get())
                    .toBuilder()
                    .failedCount(failedCount.get())
                    .durationMs(duration)
                    .build();

        } catch (Exception e) {
            log.error("Class features import failed: {}", e.getMessage(), e);
            return DndImportResult.error("CLASS_FEATURES", e.getMessage());
        }
    }

    /**
     * 将API数据转换为DndItem实体
     */
    private DndItem convertToDndItem(JsonNode data) {
        String index = data.get("index").asText();
        String name = data.get("name").asText();

        // 确定类型
        String type = determineItemType(data);

        // 子类型
        String subtype = "";
        if (data.has("weapon_category")) {
            subtype = data.get("weapon_category").asText();
        } else if (data.has("armor_category")) {
            subtype = data.get("armor_category").asText();
        } else if (data.has("gear_category")) {
            JsonNode gearCat = data.get("gear_category");
            if (gearCat.isObject() && gearCat.has("name")) {
                subtype = gearCat.get("name").asText();
            }
        }

        // 重量
        BigDecimal weight = BigDecimal.ZERO;
        if (data.has("weight") && !data.get("weight").isNull()) {
            weight = BigDecimal.valueOf(data.get("weight").asDouble());
        }

        // 价格（转换为铜币）
        Integer value = 0;
        if (data.has("cost") && !data.get("cost").isNull()) {
            JsonNode cost = data.get("cost");
            int quantity = cost.has("quantity") ? cost.get("quantity").asInt() : 0;
            String unit = cost.has("unit") ? cost.get("unit").asText() : "cp";
            value = convertToCopper(quantity, unit);
        }

        // 伤害
        String damage = "";
        String damageType = "";
        if (data.has("damage") && !data.get("damage").isNull()) {
            JsonNode dmg = data.get("damage");
            if (dmg.has("damage_dice")) {
                damage = dmg.get("damage_dice").asText();
            }
            if (dmg.has("damage_type") && dmg.get("damage_type").has("name")) {
                damageType = dmg.get("damage_type").get("name").asText();
            }
        }

        // 护甲值
        Integer armorClass = null;
        String armorType = null;
        if (data.has("armor_class") && !data.get("armor_class").isNull()) {
            JsonNode ac = data.get("armor_class");
            if (ac.isObject() && ac.has("base")) {
                armorClass = ac.get("base").asInt();
            } else if (ac.isNumber()) {
                armorClass = ac.asInt();
            }
            if (data.has("armor_category")) {
                armorType = data.get("armor_category").asText().toUpperCase();
            }
        }

        // 射程
        String rangeReach = "";
        if (data.has("range") && !data.get("range").isNull()) {
            JsonNode range = data.get("range");
            int normal = range.has("normal") ? range.get("normal").asInt() : 0;
            int longRange = range.has("long") ? range.get("long").asInt() : 0;
            rangeReach = normal + "/" + longRange;
        }

        // 属性
        List<String> properties = new ArrayList<>();
        if (data.has("properties") && data.get("properties").isArray()) {
            for (JsonNode prop : data.get("properties")) {
                if (prop.has("name")) {
                    properties.add(prop.get("name").asText());
                }
            }
        }

        // 描述
        StringBuilder description = new StringBuilder();
        if (data.has("desc") && data.get("desc").isArray()) {
            for (JsonNode desc : data.get("desc")) {
                description.append(desc.asText()).append(" ");
            }
        }

        return DndItem.builder()
                .itemId(index)
                .name(name)
                .type(type)
                .subtype(subtype)
                .rarity("COMMON")
                .weight(weight)
                .value(value)
                .damage(damage)
                .damageType(damageType)
                .armorClass(armorClass)
                .armorType(armorType)
                .rangeReach(rangeReach)
                .properties(String.join(", ", properties))
                .description(description.toString().trim())
                .requiresAttunement(false)
                .source("PHB")
                .isMagical(false)
                .build();
    }

    /**
     * 确定物品类型
     */
    private String determineItemType(JsonNode data) {
        if (data.has("equipment_category")) {
            JsonNode cat = data.get("equipment_category");
            if (cat.has("index")) {
                String category = cat.get("index").asText();
                return switch (category) {
                    case "weapon" -> "WEAPON";
                    case "armor" -> "ARMOR";
                    case "adventuring-gear" -> "GEAR";
                    case "tool" -> "TOOL";
                    case "mounts-and-vehicles" -> "GEAR";
                    case "equipment-pack" -> "GEAR";
                    case "treasure" -> "CURRENCY";
                    default -> "OTHER";
                };
            }
        }
        return "OTHER";
    }

    /**
     * 将价格转换为铜币
     */
    private int convertToCopper(int quantity, String unit) {
        return switch (unit.toLowerCase()) {
            case "cp" -> quantity;
            case "sp" -> quantity * 10;
            case "ep" -> quantity * 50;
            case "gp" -> quantity * 100;
            case "pp" -> quantity * 1000;
            default -> quantity;
        };
    }

    /**
     * 将API数据转换为DndClassFeature实体
     */
    private DndClassFeature convertToClassFeature(String className, int level, JsonNode feature, String featureIndex) {
        String featureName = feature.get("name").asText();

        // 尝试获取特性详情（描述）
        String description = "";
        try {
            JsonNode detail = apiClient.fetchFeatureDetail(featureIndex);
            if (detail.has("desc") && detail.get("desc").isArray()) {
                StringBuilder sb = new StringBuilder();
                for (JsonNode desc : detail.get("desc")) {
                    sb.append(desc.asText()).append(" ");
                }
                description = sb.toString().trim();
            }
        } catch (Exception e) {
            log.debug("Could not fetch feature detail for {}: {}", featureIndex, e.getMessage());
        }

        return DndClassFeature.builder()
                .className(className)
                .level(level)
                .featureName(featureName)
                .featureDesc(description)
                .isSpell(false)
                .spellLevel(null)
                .spellcastingType(null)
                .build();
    }
}

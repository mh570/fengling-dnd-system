package com.fengling.remote.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fengling.remote.entity.AiCharacter;
import com.fengling.remote.entity.DndCharacter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * AiCharacter ↔ DndCharacter 双向映射服务
 *
 * 实现两个实体之间的字段映射转换
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CharacterMappingService {

    private final ObjectMapper objectMapper;

    /**
     * AiCharacter → DndCharacter 转换
     * 用于：将AI角色转换为DND角色，在DND冒险中使用
     *
     * @param aiChar 源AI角色
     * @param sessionId 目标会话ID
     * @return 转换后的DND角色
     */
    public DndCharacter toDndCharacter(AiCharacter aiChar, String sessionId) {
        if (aiChar == null) {
            return null;
        }

        // 确定角色类型
        String type = mapCharacterType(aiChar.getCharacterType());

        DndCharacter dndChar = DndCharacter.builder()
                // 基础信息
                .characterId(aiChar.getCharacterId())
                .type(type)
                .name(aiChar.getName())
                .avatar(aiChar.getAvatar())
                .source(aiChar.getSource())

                // DND属性
                .race(aiChar.getRace())
                .characterClass(aiChar.getCharacterClass())
                .level(aiChar.getLevel())
                .alignment(aiChar.getAlignment())
                .background(aiChar.getBackground())
                .subrace(aiChar.getSubrace())
                .subclass(aiChar.getSubclass())
                .age(aiChar.getAge())
                .gender(aiChar.getGender())
                .occupation(aiChar.getOccupation())

                // 六维属性
                .strength(aiChar.getStrength())
                .dexterity(aiChar.getDexterity())
                .constitution(aiChar.getConstitution())
                .intelligence(aiChar.getIntelligence())
                .wisdom(aiChar.getWisdom())
                .charisma(aiChar.getCharisma())

                // 战斗属性
                .currentHp(aiChar.getCurrentHp())
                .maxHp(aiChar.getMaxHp())
                .armorClass(aiChar.getArmorClass())
                .speed(aiChar.getSpeed())
                .initiativeBonus(aiChar.getInitiativeBonus())
                .passivePerception(aiChar.getPassivePerception())
                .tempHp(aiChar.getTempHp())
                .proficiencyBonus(aiChar.getProficiencyBonus())
                .hitDice(aiChar.getHitDice())
                .experience(aiChar.getExperience() != null ? aiChar.getExperience().intValue() : null)
                .experienceLong(aiChar.getExperience())

                // 法术系统
                .spellcastingAbility(aiChar.getSpellcastingAbility())
                .spellSaveDc(aiChar.getSpellSaveDc())
                .spellAttackBonus(aiChar.getSpellAttackBonus())
                .spellSlot1(aiChar.getSpellSlot1())
                .spellSlot2(aiChar.getSpellSlot2())
                .spellSlot3(aiChar.getSpellSlot3())
                .spellSlot4(aiChar.getSpellSlot4())
                .spellSlot5(aiChar.getSpellSlot5())
                .spellSlot6(aiChar.getSpellSlot6())
                .spellSlot7(aiChar.getSpellSlot7())
                .spellSlot8(aiChar.getSpellSlot8())
                .spellSlot9(aiChar.getSpellSlot9())

                // 技能与熟练
                .skills(aiChar.getSkills())
                .knownSpells(aiChar.getKnownSpells())
                .languages(aiChar.getLanguages())
                .toolProficiencies(aiChar.getToolProficiencies())
                .weaponProficiencies(aiChar.getWeaponProficiencies())
                .armorProficiencies(aiChar.getArmorProficiencies())
                .savingThrows(aiChar.getSavingThrows())
                .proficientSkills(aiChar.getSavingThrows()) // 复用

                // 金钱
                .gold(aiChar.getGold())
                .silver(aiChar.getSilver())
                .copper(aiChar.getCopper())
                .gems(aiChar.getGems())

                // 背包与装备
                .backpack(aiChar.getBackpack())
                .inventoryItems(aiChar.getInventoryItems())
                .equipment(aiChar.getEquipment())

                // 装备槽位
                .equipHead(aiChar.getEquipHead())
                .equipFace(aiChar.getEquipFace())
                .equipNeck(aiChar.getEquipNeck())
                .equipShoulders(aiChar.getEquipShoulders())
                .equipOuterTorso(aiChar.getEquipOuterTorso())
                .equipInnerTorso(aiChar.getEquipInnerTorso())
                .equipTorsoArmor(aiChar.getEquipTorsoArmor())
                .equipWaist(aiChar.getEquipWaist())
                .equipLegs(aiChar.getEquipLegs())
                .equipUndergarments(aiChar.getEquipUndergarments())
                .equipSocks(aiChar.getEquipSocks())
                .equipFeet(aiChar.getEquipFeet())
                .equipRingLeft(aiChar.getEquipRingLeft())
                .equipRingRight(aiChar.getEquipRingRight())
                .equipHandLeft(aiChar.getEquipHandLeft())
                .equipHandRight(aiChar.getEquipHandRight())

                // 功能装备
                .weaponMain(aiChar.getWeaponMain())
                .weaponOff(aiChar.getWeaponOff())
                .weaponTwoHanded(aiChar.getWeaponTwoHanded())
                .headArmor(aiChar.getHeadArmor())
                .equipGloves(aiChar.getEquipGloves())
                .equipBoots(aiChar.getEquipBoots())
                .equipCloak(aiChar.getEquipCloak())
                .equipAmulet(aiChar.getEquipAmulet())
                .equipFuncRing1(aiChar.getEquipFuncRing1())
                .equipFuncRing2(aiChar.getEquipFuncRing2())
                .equipLegAccessory(aiChar.getEquipLegAccessory())
                .equipWrist(aiChar.getEquipWrist())
                .shieldType(aiChar.getShieldType())
                .shieldBonus(aiChar.getShieldBonus())

                // 装备效果
                .attunedItems(aiChar.getAttunedItems())
                .maxAttuned(aiChar.getMaxAttuned())
                .equipAcBonus(aiChar.getEquipAcBonus())
                .equipSavingThrowBonus(aiChar.getEquipSavingThrowBonus())
                .equipResistances(aiChar.getEquipResistances())
                .equipOtherBonus(aiChar.getEquipOtherBonus())
                .equipSpecialAbilities(aiChar.getEquipSpecialAbilities())

                // 特性
                .abilities(aiChar.getAbilities())
                .classFeatures(aiChar.getClassFeatures())
                .raceFeatures(aiChar.getRaceFeatures())
                .feats("")

                // 背景特质
                .ideal(aiChar.getIdeal())
                .bond(aiChar.getBond())
                .flaw(aiChar.getFlaw())
                .personalityTrait(aiChar.getPersonalityTrait())

                // 外貌描述
                .description(aiChar.getDescription())
                .overallAppearance(aiChar.getOverallAppearance())
                .appearancePrompt(aiChar.getAppearancePrompt())
                .height(aiChar.getHeight())
                .weight(aiChar.getWeight())
                .bodySize(aiChar.getBodySize())
                .chestSize(aiChar.getChestSize())
                .chestCup(aiChar.getChestCup())
                .waistSize(aiChar.getWaistSize())
                .hipSize(aiChar.getHipSize())
                .skinTone(aiChar.getSkinTone())
                .bodyFeature(aiChar.getBodyFeature())
                .faceShape(aiChar.getFaceShape())
                .eyeColor(aiChar.getEyeColor())
                .eyeDetail(aiChar.getEyeDetail())
                .hairColor(aiChar.getHairColor())
                .hairStyle(aiChar.getHairStyle())
                .hairDetail(aiChar.getHairDetail())
                .specialFeatures(aiChar.getSpecialFeatures())
                .mainOutfit(aiChar.getMainOutfit())
                .outfitStyle(aiChar.getOutfitStyle())
                .outfitColor(aiChar.getOutfitColor())
                .legwear(aiChar.getLegwear())
                .accessories(aiChar.getAccessories())

                // 性格设定
                .personality(aiChar.getPersonality())
                .personalityTags(aiChar.getPersonalityTags())
                .surfacePersonality(aiChar.getSurfacePersonality())
                .innerPersonality(aiChar.getInnerPersonality())
                .contradiction(aiChar.getContradiction())
                .motivation(aiChar.getMotivation())
                .growthArc(aiChar.getGrowthArc())
                .speakingStyle(aiChar.getSpeakingStyle())
                .catchphrase(aiChar.getCatchphrase())
                .speakingHabit(aiChar.getSpeakingHabit())
                .toneOfVoice(aiChar.getToneOfVoice())
                .languageStyle(aiChar.getLanguageStyle())
                .likes(aiChar.getLikes())
                .dislikes(aiChar.getDislikes())
                .hobbies(aiChar.getHobbies())
                .favoriteFood(aiChar.getFavoriteFood())
                .taboos(aiChar.getTaboos())

                // 背景
                .backstory(aiChar.getBackstory())
                .birthplace(aiChar.getBirthplace())
                .currentLocation(aiChar.getCurrentLocation())
                .faction(aiChar.getFaction())
                .religion(aiChar.getReligion())
                .exoticLanguages(aiChar.getExoticLanguages())

                // AI Prompt
                .systemPrompt(aiChar.getSystemPrompt())
                .frontPrompt(aiChar.getFrontPrompt())
                .backPrompt(aiChar.getBackPrompt())
                .greetingMessage(aiChar.getGreetingMessage())
                .exampleDialogue(aiChar.getExampleDialogue())

                // 情感系统
                .emotionalCategory(aiChar.getCategory())
                .initialRelation(aiChar.getInitialRelation())
                .isLover(aiChar.getIsLover())
                .preferredModel(aiChar.getPreferredModel())

                // 高级属性 - 核心属性
                .purity(aiChar.getPurity())
                .awareness(aiChar.getSexualAwareness())
                .willpower(aiChar.getWillpower())
                .lewdness(aiChar.getLewdness())
                .exhibitionism(aiChar.getExhibitionism())
                .xenophilia(aiChar.getXenophilia())

                // 高级属性 - 感知度
                .mouthSensitivity(aiChar.getMouthSensitivity())
                .chestSensitivity(aiChar.getChestSensitivity())
                .analSensitivity(aiChar.getAnalSensitivity())
                .genitalSensitivity(aiChar.getGenitalSensitivity())

                // 高级属性 - 体液属性
                .semenCapacity(aiChar.getSemenCapacity())
                .milkCapacity(aiChar.getMilkCapacity())
                .isLactating(aiChar.getIsLactating())
                .vaginalWetness(aiChar.getVaginalWetness())
                .analWetness(aiChar.getAnalWetness())

                // 高级属性 - 身体状态
                .pain(aiChar.getPain())
                .fatigue(aiChar.getFatigue())
                .stress(aiChar.getStress())
                .sobriety(aiChar.getSobriety())
                .hunger(aiChar.getHunger())
                .thirst(aiChar.getThirst())

                // 高级属性 - 亲密技能
                .vaginalSkill(aiChar.getVaginalSkill())
                .analSkill(aiChar.getAnalSkill())
                .chestSkill(aiChar.getChestSkill())
                .oralSkill(aiChar.getOralSkill())
                .penisSkill(aiChar.getPenisSkill())

                // DM专属
                .worldSetting(aiChar.getWorldSetting())
                .narrativeStyle(aiChar.getNarrativeStyle())
                .diceRules(aiChar.getDiceRules())
                .combatFlow(aiChar.getCombatFlow())
                .dmConditions(aiChar.getDmConditions())
                .dmPrinciples(aiChar.getDmPrinciples())

                // 元数据
                .isActive(aiChar.getIsActive())
                .createdBy(aiChar.getCreatedBy())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .sessionId(sessionId)
                .build();

        log.info("AiCharacter [{}] → DndCharacter [{}] 转换完成",
                aiChar.getName(), dndChar.getName());
        return dndChar;
    }

    /**
     * DndCharacter → AiCharacter 转换
     * 用于：将DND角色保存/同步回AI角色
     *
     * @param dndChar 源DND角色
     * @return 转换后的AI角色
     */
    public AiCharacter toAiCharacter(DndCharacter dndChar) {
        if (dndChar == null) {
            return null;
        }

        AiCharacter aiChar = new AiCharacter();
        aiChar.setCharacterId(dndChar.getCharacterId());
        aiChar.setName(dndChar.getName());
        aiChar.setAvatar(dndChar.getAvatar());
        aiChar.setSource(dndChar.getSource());
        aiChar.setCategory(dndChar.getEmotionalCategory());
        aiChar.setRoleType(dndChar.getType());
        aiChar.setCharacterType(dndChar.getType());
        aiChar.setInitialRelation(dndChar.getInitialRelation());

        // 基础信息
        aiChar.setAge(dndChar.getAge());
        aiChar.setGender(dndChar.getGender());
        aiChar.setOccupation(dndChar.getOccupation());

        // DND属性
        aiChar.setRace(dndChar.getRace());
        aiChar.setCharacterClass(dndChar.getCharacterClass());
        aiChar.setLevel(dndChar.getLevel());
        aiChar.setAlignment(dndChar.getAlignment());
        aiChar.setBackground(dndChar.getBackground());
        aiChar.setSubrace(dndChar.getSubrace());
        aiChar.setSubclass(dndChar.getSubclass());

        // 六维属性
        aiChar.setStrength(dndChar.getStrength());
        aiChar.setDexterity(dndChar.getDexterity());
        aiChar.setConstitution(dndChar.getConstitution());
        aiChar.setIntelligence(dndChar.getIntelligence());
        aiChar.setWisdom(dndChar.getWisdom());
        aiChar.setCharisma(dndChar.getCharisma());

        // 战斗属性
        aiChar.setCurrentHp(dndChar.getCurrentHp());
        aiChar.setMaxHp(dndChar.getMaxHp());
        aiChar.setArmorClass(dndChar.getArmorClass());
        aiChar.setSpeed(dndChar.getSpeed());
        aiChar.setInitiativeBonus(dndChar.getInitiativeBonus());
        aiChar.setPassivePerception(dndChar.getPassivePerception());
        aiChar.setTempHp(dndChar.getTempHp());
        aiChar.setProficiencyBonus(dndChar.getProficiencyBonus());
        aiChar.setHitDice(dndChar.getHitDice());
        aiChar.setExperience(dndChar.getExperienceLong());
        aiChar.setExperience(dndChar.getExperience() != null ? dndChar.getExperience().longValue() : null);

        // 法术系统
        aiChar.setSpellcastingAbility(dndChar.getSpellcastingAbility());
        aiChar.setSpellSaveDc(dndChar.getSpellSaveDc());
        aiChar.setSpellAttackBonus(dndChar.getSpellAttackBonus());
        aiChar.setSpellSlot1(dndChar.getSpellSlot1());
        aiChar.setSpellSlot2(dndChar.getSpellSlot2());
        aiChar.setSpellSlot3(dndChar.getSpellSlot3());
        aiChar.setSpellSlot4(dndChar.getSpellSlot4());
        aiChar.setSpellSlot5(dndChar.getSpellSlot5());
        aiChar.setSpellSlot6(dndChar.getSpellSlot6());
        aiChar.setSpellSlot7(dndChar.getSpellSlot7());
        aiChar.setSpellSlot8(dndChar.getSpellSlot8());
        aiChar.setSpellSlot9(dndChar.getSpellSlot9());

        // 技能与熟练
        aiChar.setSkills(dndChar.getSkills());
        aiChar.setKnownSpells(dndChar.getKnownSpells());
        aiChar.setLanguages(dndChar.getLanguages());
        aiChar.setToolProficiencies(dndChar.getToolProficiencies());
        aiChar.setWeaponProficiencies(dndChar.getWeaponProficiencies());
        aiChar.setArmorProficiencies(dndChar.getArmorProficiencies());
        aiChar.setSavingThrows(dndChar.getSavingThrows());

        // 金钱
        aiChar.setGold(dndChar.getGold());
        aiChar.setSilver(dndChar.getSilver());
        aiChar.setCopper(dndChar.getCopper());
        aiChar.setGems(dndChar.getGems());

        // 背包与装备
        aiChar.setBackpack(dndChar.getBackpack());
        aiChar.setInventoryItems(dndChar.getInventoryItems());
        aiChar.setEquipment(dndChar.getEquipment());

        // 装备槽位
        aiChar.setEquipHead(dndChar.getEquipHead());
        aiChar.setEquipFace(dndChar.getEquipFace());
        aiChar.setEquipNeck(dndChar.getEquipNeck());
        aiChar.setEquipShoulders(dndChar.getEquipShoulders());
        aiChar.setEquipOuterTorso(dndChar.getEquipOuterTorso());
        aiChar.setEquipInnerTorso(dndChar.getEquipInnerTorso());
        aiChar.setEquipTorsoArmor(dndChar.getEquipTorsoArmor());
        aiChar.setEquipWaist(dndChar.getEquipWaist());
        aiChar.setEquipLegs(dndChar.getEquipLegs());
        aiChar.setEquipUndergarments(dndChar.getEquipUndergarments());
        aiChar.setEquipSocks(dndChar.getEquipSocks());
        aiChar.setEquipFeet(dndChar.getEquipFeet());
        aiChar.setEquipRingLeft(dndChar.getEquipRingLeft());
        aiChar.setEquipRingRight(dndChar.getEquipRingRight());
        aiChar.setEquipHandLeft(dndChar.getEquipHandLeft());
        aiChar.setEquipHandRight(dndChar.getEquipHandRight());

        // 功能装备
        aiChar.setWeaponMain(dndChar.getWeaponMain());
        aiChar.setWeaponOff(dndChar.getWeaponOff());
        aiChar.setWeaponTwoHanded(dndChar.getWeaponTwoHanded());
        aiChar.setHeadArmor(dndChar.getHeadArmor());
        aiChar.setEquipGloves(dndChar.getEquipGloves());
        aiChar.setEquipBoots(dndChar.getEquipBoots());
        aiChar.setEquipCloak(dndChar.getEquipCloak());
        aiChar.setEquipAmulet(dndChar.getEquipAmulet());
        aiChar.setEquipFuncRing1(dndChar.getEquipFuncRing1());
        aiChar.setEquipFuncRing2(dndChar.getEquipFuncRing2());
        aiChar.setEquipLegAccessory(dndChar.getEquipLegAccessory());
        aiChar.setEquipWrist(dndChar.getEquipWrist());
        aiChar.setShieldType(dndChar.getShieldType());
        aiChar.setShieldBonus(dndChar.getShieldBonus());

        // 装备效果
        aiChar.setAttunedItems(dndChar.getAttunedItems());
        aiChar.setMaxAttuned(dndChar.getMaxAttuned());
        aiChar.setEquipAcBonus(dndChar.getEquipAcBonus());
        aiChar.setEquipSavingThrowBonus(dndChar.getEquipSavingThrowBonus());
        aiChar.setEquipResistances(dndChar.getEquipResistances());
        aiChar.setEquipOtherBonus(dndChar.getEquipOtherBonus());
        aiChar.setEquipSpecialAbilities(dndChar.getEquipSpecialAbilities());

        // 特性
        aiChar.setAbilities(dndChar.getAbilities());
        aiChar.setClassFeatures(dndChar.getClassFeatures());
        aiChar.setRaceFeatures(dndChar.getRaceFeatures());
        aiChar.setPersonalityTrait(dndChar.getSurfacePersonality());
        aiChar.setIdeal(dndChar.getIdeal());
        aiChar.setBond(dndChar.getBond());
        aiChar.setFlaw(dndChar.getFlaw());

        // 外貌描述
        aiChar.setDescription(dndChar.getDescription());
        aiChar.setOverallAppearance(dndChar.getOverallAppearance());
        aiChar.setAppearancePrompt(dndChar.getAppearancePrompt());
        aiChar.setHeight(dndChar.getHeight());
        aiChar.setWeight(dndChar.getWeight());
        aiChar.setBodySize(dndChar.getBodySize());
        aiChar.setChestSize(dndChar.getChestSize());
        aiChar.setChestCup(dndChar.getChestCup());
        aiChar.setWaistSize(dndChar.getWaistSize());
        aiChar.setHipSize(dndChar.getHipSize());
        aiChar.setBodyFeature(dndChar.getBodyFeature());
        aiChar.setSkinTone(dndChar.getSkinTone());
        aiChar.setFaceShape(dndChar.getFaceShape());
        aiChar.setEyeColor(dndChar.getEyeColor());
        aiChar.setEyeDetail(dndChar.getEyeDetail());
        aiChar.setHairColor(dndChar.getHairColor());
        aiChar.setHairStyle(dndChar.getHairStyle());
        aiChar.setHairDetail(dndChar.getHairDetail());
        aiChar.setSpecialFeatures(dndChar.getSpecialFeatures());
        aiChar.setMainOutfit(dndChar.getMainOutfit());
        aiChar.setOutfitStyle(dndChar.getOutfitStyle());
        aiChar.setOutfitColor(dndChar.getOutfitColor());
        aiChar.setLegwear(dndChar.getLegwear());
        aiChar.setAccessories(dndChar.getAccessories());

        // 性格设定
        aiChar.setPersonalityTags(dndChar.getPersonalityTags());
        aiChar.setPersonality(dndChar.getSurfacePersonality());
        aiChar.setSurfacePersonality(dndChar.getSurfacePersonality());
        aiChar.setInnerPersonality(dndChar.getInnerPersonality());
        aiChar.setContradiction(dndChar.getContradiction());
        aiChar.setMotivation(dndChar.getMotivation());
        aiChar.setGrowthArc(dndChar.getGrowthArc());
        aiChar.setSpeakingStyle(dndChar.getSpeakingStyle());
        aiChar.setCatchphrase(dndChar.getCatchphrase());
        aiChar.setSpeakingHabit(dndChar.getSpeakingHabit());
        aiChar.setToneOfVoice(dndChar.getToneOfVoice());
        aiChar.setLanguageStyle(dndChar.getLanguageStyle());
        aiChar.setLikes(dndChar.getLikes());
        aiChar.setDislikes(dndChar.getDislikes());
        aiChar.setHobbies(dndChar.getHobbies());
        aiChar.setFavoriteFood(dndChar.getFavoriteFood());
        aiChar.setTaboos(dndChar.getTaboos());

        // 背景
        aiChar.setBackstory(dndChar.getBackstory());
        aiChar.setBirthplace(dndChar.getBirthplace());
        aiChar.setCurrentLocation(dndChar.getCurrentLocation());
        aiChar.setFaction(dndChar.getFaction());
        aiChar.setReligion(dndChar.getReligion());
        aiChar.setExoticLanguages(dndChar.getExoticLanguages());

        // AI Prompt
        aiChar.setSystemPrompt(dndChar.getSystemPrompt());
        aiChar.setFrontPrompt(dndChar.getFrontPrompt());
        aiChar.setBackPrompt(dndChar.getBackPrompt());
        aiChar.setGreetingMessage(dndChar.getGreetingMessage());
        aiChar.setExampleDialogue(dndChar.getExampleDialogue());

        // 情感系统
        aiChar.setIsLover(dndChar.getIsLover());
        aiChar.setPreferredModel(dndChar.getPreferredModel());

        // 高级属性 - 核心属性
        aiChar.setPurity(dndChar.getPurity());
        aiChar.setSexualAwareness(dndChar.getAwareness());
        aiChar.setWillpower(dndChar.getWillpower());
        aiChar.setLewdness(dndChar.getLewdness());
        aiChar.setExhibitionism(dndChar.getExhibitionism());
        aiChar.setXenophilia(dndChar.getXenophilia());

        // 高级属性 - 感知度
        aiChar.setMouthSensitivity(dndChar.getMouthSensitivity());
        aiChar.setChestSensitivity(dndChar.getChestSensitivity());
        aiChar.setAnalSensitivity(dndChar.getAnalSensitivity());
        aiChar.setGenitalSensitivity(dndChar.getGenitalSensitivity());

        // 高级属性 - 体液属性
        aiChar.setSemenCapacity(dndChar.getSemenCapacity());
        aiChar.setMilkCapacity(dndChar.getMilkCapacity());
        aiChar.setIsLactating(dndChar.getIsLactating());
        aiChar.setVaginalWetness(dndChar.getVaginalWetness());
        aiChar.setAnalWetness(dndChar.getAnalWetness());

        // 高级属性 - 身体状态
        aiChar.setPain(dndChar.getPain());
        aiChar.setFatigue(dndChar.getFatigue());
        aiChar.setStress(dndChar.getStress());
        aiChar.setSobriety(dndChar.getSobriety());
        aiChar.setHunger(dndChar.getHunger());
        aiChar.setThirst(dndChar.getThirst());

        // 高级属性 - 亲密技能
        aiChar.setVaginalSkill(dndChar.getVaginalSkill());
        aiChar.setAnalSkill(dndChar.getAnalSkill());
        aiChar.setChestSkill(dndChar.getChestSkill());
        aiChar.setOralSkill(dndChar.getOralSkill());
        aiChar.setPenisSkill(dndChar.getPenisSkill());

        // DM专属
        aiChar.setWorldSetting(dndChar.getWorldSetting());
        aiChar.setNarrativeStyle(dndChar.getNarrativeStyle());
        aiChar.setDiceRules(dndChar.getDiceRules());
        aiChar.setCombatFlow(dndChar.getCombatFlow());
        aiChar.setDmConditions(dndChar.getDmConditions());
        aiChar.setDmPrinciples(dndChar.getDmPrinciples());

        // 元数据
        aiChar.setIsActive(dndChar.getIsActive());
        aiChar.setCreatedBy(dndChar.getCreatedBy());
        aiChar.setCreatedAt(dndChar.getCreatedAt());
        aiChar.setUpdatedAt(dndChar.getUpdatedAt());

        log.info("DndCharacter [{}] → AiCharacter [{}] 转换完成",
                dndChar.getName(), aiChar.getName());
        return aiChar;
    }

    /**
     * 映射角色类型
     * AiCharacter.characterType → DndCharacter.type
     */
    private String mapCharacterType(String characterType) {
        if (characterType == null) {
            return "NPC";
        }
        return switch (characterType.toUpperCase()) {
            case "PARTNER", "PLAYER" -> "PLAYER";
            case "ENEMY" -> "NPC";
            case "DM" -> "DM";
            default -> "NPC";
        };
    }
}

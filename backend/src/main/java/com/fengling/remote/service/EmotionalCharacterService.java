package com.fengling.remote.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fengling.remote.config.AiProviderConfig;
import com.fengling.remote.entity.CharacterRelation;
import com.fengling.remote.entity.EmotionalCharacter;
import com.fengling.remote.repository.CharacterRelationRepository;
import com.fengling.remote.repository.EmotionalCharacterRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 情感角色服务 - 支持角色管理、SD头像生成、关系维护、印象值系统
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmotionalCharacterService {

    private final EmotionalCharacterRepository characterRepository;
    private final CharacterRelationRepository relationRepository;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final AiProviderConfig aiProviderConfig;
    private final ImpressionService impressionService;
    private final RelationPromptService relationPromptService;

    /** SD WebUI API 地址（本地） */
    @Value("${stable-diffusion.api-url:http://127.0.0.1:7860}")
    private String sdApiUrl;

    /** ========== 角色管理 ========== */

    /** 获取所有可用角色（预设 + 当前用户创建的） */
    public List<EmotionalCharacter> getAvailableCharacters(String username) {
        return characterRepository.findAvailableByUser(username);
    }

    /** 根据分类获取角色 */
    public List<EmotionalCharacter> getCharactersByCategory(String category, String username) {
        List<EmotionalCharacter> all = characterRepository.findAvailableByUser(username);
        if (category == null || category.isBlank()) return all;
        return all.stream()
                .filter(c -> category.equals(c.getCategory()))
                .toList();
    }

    /** 搜索角色 */
    public List<EmotionalCharacter> searchCharacters(String keyword, String username) {
        List<EmotionalCharacter> available = characterRepository.findAvailableByUser(username);
        if (keyword == null || keyword.isBlank()) return available;
        String kw = keyword.toLowerCase();
        return available.stream()
                .filter(c -> (c.getName() != null && c.getName().toLowerCase().contains(kw))
                        || (c.getTags() != null && c.getTags().toLowerCase().contains(kw))
                        || (c.getPersonality() != null && c.getPersonality().toLowerCase().contains(kw)))
                .toList();
    }

    /** 获取单个角色 */
    public Optional<EmotionalCharacter> getCharacter(String characterId) {
        return characterRepository.findById(characterId);
    }

    /** 创建角色 */
    @Transactional
    public EmotionalCharacter createCharacter(EmotionalCharacter character, String username) {
        character.setCharacterId(UUID.randomUUID().toString());
        character.setCreatedBy(username);
        character.setSource("USER");
        return characterRepository.save(character);
    }

    /** 更新角色 */
    @Transactional
    public EmotionalCharacter updateCharacter(String characterId, EmotionalCharacter updates, String username) {
        EmotionalCharacter existing = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("角色不存在"));
        // 仅允许更新自己的角色
        if (!username.equals(existing.getCreatedBy()) && !"PRESET".equals(existing.getSource())) {
            throw new RuntimeException("无权修改此角色");
        }
        // 更新字段
        if (updates.getName() != null) existing.setName(updates.getName());
        if (updates.getAvatar() != null) existing.setAvatar(updates.getAvatar());
        if (updates.getAppearance() != null) existing.setAppearance(updates.getAppearance());
        if (updates.getPersonality() != null) existing.setPersonality(updates.getPersonality());
        if (updates.getSpeakingStyle() != null) existing.setSpeakingStyle(updates.getSpeakingStyle());
        if (updates.getHobbies() != null) existing.setHobbies(updates.getHobbies());
        if (updates.getLikes() != null) existing.setLikes(updates.getLikes());
        if (updates.getDislikes() != null) existing.setDislikes(updates.getDislikes());
        if (updates.getBackground() != null) existing.setBackground(updates.getBackground());
        if (updates.getScenario() != null) existing.setScenario(updates.getScenario());
        if (updates.getSystemPrompt() != null) existing.setSystemPrompt(updates.getSystemPrompt());
        if (updates.getGreetingMessage() != null) existing.setGreetingMessage(updates.getGreetingMessage());
        if (updates.getAge() != null) existing.setAge(updates.getAge());
        if (updates.getOccupation() != null) existing.setOccupation(updates.getOccupation());
        if (updates.getTags() != null) existing.setTags(updates.getTags());
        if (updates.getCategory() != null) existing.setCategory(updates.getCategory());
        return characterRepository.save(existing);
    }

    /** 删除角色 */
    @Transactional
    public void deleteCharacter(String characterId, String username) {
        EmotionalCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("角色不存在"));
        if (!username.equals(character.getCreatedBy())) {
            throw new RuntimeException("仅能删除自己创建的角色");
        }
        relationRepository.deleteByCharacterId(characterId);
        characterRepository.delete(character);
    }

    /** ========== SD WebUI 头像生成 ========== */

    /**
     * 使用 Stable Diffusion 生成角色头像
     * @param character 角色实体（需要appearance字段描述外貌）
     * @return 生成的图片URL或Base64
     */
    public String generateAvatar(EmotionalCharacter character) {
        try {
            String prompt = buildAvatarPrompt(character);
            return callSdApi(prompt);
        } catch (Exception e) {
            log.error("SD头像生成失败", e);
            throw new RuntimeException("头像生成失败: " + e.getMessage());
        }
    }

    /** 构建SD提示词 */
    private String buildAvatarPrompt(EmotionalCharacter character) {
        StringBuilder sb = new StringBuilder();
        sb.append("masterpiece, best quality, highly detailed, ");
        // 外貌描述
        if (character.getAppearance() != null && !character.getAppearance().isBlank()) {
            sb.append(character.getAppearance()).append(", ");
        }
        // 角色类型风格
        String category = character.getCategory();
        if ("ROMANCE".equals(category)) {
            sb.append("beautiful girl, elegant, soft lighting, ");
        } else if ("FANTASY".equals(category)) {
            sb.append("fantasy style, magical atmosphere, ethereal, ");
        } else {
            sb.append("portrait, clean background, ");
        }
        // 负面提示词
        sb.append("nsfw, low quality, worst quality, blurry, deformed, bad anatomy, bad hands");
        return sb.toString();
    }

    /** 调用SD WebUI API */
    private String callSdApi(String prompt) {
        try {
            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("prompt", prompt);
            requestBody.put("negative_prompt", "nsfw, low quality, worst quality, blurry, deformed, bad anatomy, bad hands, extra fingers");
            requestBody.put("width", 512);
            requestBody.put("height", 512);
            requestBody.put("steps", 20);
            requestBody.put("cfg_scale", 7);
            requestBody.put("sampler_index", "Euler a");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(requestBody), headers);

            String url = sdApiUrl + "/sdapi/v1/txt2img";
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());
                JsonNode images = root.get("images");
                if (images != null && images.size() > 0) {
                    String base64Image = images.get(0).asText();
                    // 返回Base64（实际项目中可上传到OSS返回URL）
                    return "data:image/png;base64," + base64Image;
                }
            }
            throw new RuntimeException("SD API返回异常");
        } catch (Exception e) {
            log.error("SD API调用失败: {}", e.getMessage());
            throw new RuntimeException("SD服务不可用，请确保SD WebUI正在运行");
        }
    }

    /** ========== 关系管理 ========== */

    /** 获取用户的所有关系 */
    public List<CharacterRelation> getUserRelations(String username) {
        return relationRepository.findByUsernameOrderByLastInteractionAtDesc(username);
    }

    /** 获取或创建关系 */
    @Transactional
    public CharacterRelation getOrCreateRelation(String username, String characterId) {
        return relationRepository.findByUsernameAndCharacterId(username, characterId)
                .orElseGet(() -> {
                    CharacterRelation relation = new CharacterRelation();
                    relation.setRelationId(UUID.randomUUID().toString());
                    relation.setUsername(username);
                    relation.setCharacterId(characterId);
                    relation.setRelationName("初识");
                    return relationRepository.save(relation);
                });
    }

    /** 更新关系属性 */
    @Transactional
    public void updateRelation(String relationId, Integer intimacyDelta, Integer trustDelta, String memory) {
        CharacterRelation relation = relationRepository.findById(relationId)
                .orElseThrow(() -> new RuntimeException("关系不存在"));
        if (intimacyDelta != null) {
            relation.setIntimacy(Math.min(100, Math.max(0, relation.getIntimacy() + intimacyDelta)));
        }
        if (trustDelta != null) {
            relation.setTrust(Math.min(100, Math.max(0, relation.getTrust() + trustDelta)));
        }
        if (memory != null) {
            relation.setMemory(memory);
        }
        relation.setInteractionCount(relation.getInteractionCount() + 1);
        relation.setLastInteractionAt(LocalDateTime.now());
        relationRepository.save(relation);
    }

    /** 记录互动 */
    @Transactional
    public void recordInteraction(String username, String characterId) {
        CharacterRelation relation = getOrCreateRelation(username, characterId);
        relationRepository.incrementInteraction(relation.getRelationId(), LocalDateTime.now());
        characterRepository.incrementUsageCount(characterId);
    }

    // ========== 印象值系统 ==========

    /**
     * 处理表白升级
     * @return 升级结果 {success, wasForced, roll, dc, message}
     */
    @Transactional
    public Map<String, Object> handleProposal(String username, String characterId, boolean forceUpgrade) {
        CharacterRelation relation = getOrCreateRelation(username, characterId);
        EmotionalCharacter character = getCharacter(characterId)
                .orElseThrow(() -> new RuntimeException("角色不存在"));

        int impression = relation.getImpression() != null ? relation.getImpression() : 0;

        // 判断是否已经升级为爱人
        if ("LOVER".equals(relation.getRelationType())) {
            return Map.of(
                "success", true,
                "alreadyLover", true,
                "loverStatus", relation.getLoverStatus(),
                "message", "你们已经是恋人关系了~"
            );
        }

        // 印象值 < 0：直接拒绝或触发检定
        if (impression < 0) {
            if (forceUpgrade) {
                // 触发魅力检定
                return handleForcedUpgrade(character, relation);
            } else {
                // 直接拒绝
                impressionService.handleRejectedProposal(relation);
                relationRepository.save(relation);
                return Map.of(
                    "success", false,
                    "rejected", true,
                    "impression", impression,
                    "message", getRejectMessage(impression)
                );
            }
        }

        // 印象值 0-19：犹豫期
        if (impression < ImpressionService.PROMOTE_THRESHOLD) {
            return Map.of(
                "success", false,
                "hesitating", true,
                "impression", impression,
                "requiredImpression", ImpressionService.PROMOTE_THRESHOLD,
                "message", getHesitateMessage(impression)
            );
        }

        // 印象值 >= 20：正常升级为爱人
        impressionService.promoteToLover(relation, false);
        relationRepository.save(relation);
        return Map.of(
            "success", true,
            "wasForced", false,
            "loverStatus", relation.getLoverStatus(),
            "message", "恭喜！你们正式成为恋人了~"
        );
    }

    /**
     * 处理强迫升级（魅力检定）
     */
    @Transactional
    public Map<String, Object> handleForcedUpgrade(EmotionalCharacter character, CharacterRelation relation) {
        int impression = relation.getImpression() != null ? relation.getImpression() : 0;

        // 计算DC
        int personalityBonus = getPersonalityBonus(character.getPersonality());
        int charisma = 12; // 情感角色默认魅力值，可扩展
        int dc = impressionService.calculateDC(impression, personalityBonus, charisma);

        // 执行魅力检定
        Map<String, Object> rollResult = impressionService.rollCharismaCheck(charisma);
        int total = (int) rollResult.get("total");

        Map<String, Object> result = new HashMap<>();
        result.put("dc", dc);
        result.put("roll", rollResult.get("roll"));
        result.put("modifier", rollResult.get("modifier"));
        result.put("total", total);

        if (total >= dc) {
            // 检定成功：被迫接受
            impressionService.handleForcedSuccess(relation);
            relation.setRelationType("LOVER");
            relationRepository.save(relation);
            result.put("success", true);
            result.put("wasForced", true);
            result.put("loverStatus", relation.getLoverStatus());
            result.put("message", "虽然内心抗拒，但在你的强势下，她不情愿地接受了...");
        } else {
            // 检定失败：强烈拒绝
            int newImpression = impressionService.handleForcedFail(relation);
            relationRepository.save(relation);
            result.put("success", false);
            result.put("rejected", true);
            result.put("newImpression", newImpression);
            result.put("message", "她愤怒地拒绝了你，甚至开始躲避你...");
        }

        return result;
    }

    /**
     * 获取性格加成（根据性格关键词调整DC）
     */
    private int getPersonalityBonus(String personality) {
        if (personality == null) return 0;
        String p = personality.toLowerCase();
        int bonus = 0;
        if (p.contains("多疑") || p.contains("冷酷") || p.contains("戒备")) {
            bonus += 3;
        }
        if (p.contains("温柔") || p.contains("信任") || p.contains("开放")) {
            bonus -= 3;
        }
        return bonus;
    }

    /**
     * 获取拒绝消息
     */
    private String getRejectMessage(int impression) {
        if (impression < -20) {
            return "她对你充满敌意，断然拒绝了你的表白！";
        } else {
            return "她明确拒绝了你的表白，表示现在还不是时候...";
        }
    }

    /**
     * 获取犹豫消息
     */
    private String getHesitateMessage(int impression) {
        int needed = ImpressionService.PROMOTE_THRESHOLD - impression;
        return String.format("她对你有好感，但还不够确定...（还需要 %d 点印象值）", needed);
    }

    /**
     * 获取关系的完整Prompt（集成印象值系统）
     */
    public String buildRelationPrompt(EmotionalCharacter character, CharacterRelation relation) {
        return relationPromptService.buildPrompt(character, relation, "EMOTIONAL");
    }

    /**
     * 获取关系状态描述
     */
    public String getRelationStatusDescription(CharacterRelation relation) {
        return impressionService.getStatusDescription(relation);
    }

    /** ========== AI对话上下文构建 ========== */

    /**
     * 构建情感对话的系统提示词
     */
    public String buildSystemPrompt(EmotionalCharacter character, CharacterRelation relation) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是 ").append(character.getName()).append("。\n\n");

        // 背景
        if (character.getBackground() != null && !character.getBackground().isBlank()) {
            sb.append("【背景】").append(character.getBackground()).append("\n\n");
        }

        // 外貌
        if (character.getAppearance() != null && !character.getAppearance().isBlank()) {
            sb.append("【外貌】").append(character.getAppearance()).append("\n\n");
        }

        // 性格
        if (character.getPersonality() != null && !character.getPersonality().isBlank()) {
            sb.append("【性格】").append(character.getPersonality()).append("\n\n");
        }

        // 说话风格
        if (character.getSpeakingStyle() != null && !character.getSpeakingStyle().isBlank()) {
            sb.append("【说话风格】").append(character.getSpeakingStyle()).append("\n\n");
        }

        // 兴趣
        if (character.getHobbies() != null && !character.getHobbies().isBlank()) {
            sb.append("【兴趣爱好】").append(character.getHobbies()).append("\n\n");
        }

        // 关系状态
        if (relation != null) {
            sb.append("【你们的关系】").append(relation.getRelationName())
                    .append("，亲密度 ").append(relation.getIntimacy()).append("/100")
                    .append("，信任度 ").append(relation.getTrust()).append("/100\n\n");
        }

        // 自定义设定
        if (character.getSystemPrompt() != null && !character.getSystemPrompt().isBlank()) {
            sb.append("【特殊设定】").append(character.getSystemPrompt()).append("\n\n");
        }

        sb.append("请以第一人称回应，保持角色性格，注意对话的自然流畅。");
        return sb.toString();
    }

    /** ========== 预设角色初始化 ========== */

    /** 初始化预设角色（可由管理员调用） */
    @Transactional
    public void initPresetCharacters() {
        if (characterRepository.findBySource("PRESET").isEmpty()) {
            List<EmotionalCharacter> presets = createPresetCharacters();
            characterRepository.saveAll(presets);
            log.info("已初始化 {} 个预设情感角色", presets.size());
        }
    }

    private List<EmotionalCharacter> createPresetCharacters() {
        List<EmotionalCharacter> characters = new ArrayList<>();

        // 温柔陪伴型
        EmotionalCharacter c1 = new EmotionalCharacter();
        c1.setCharacterId(UUID.randomUUID().toString());
        c1.setName("小雪");
        c1.setCategory("COMPANION");
        c1.setSource("PRESET");
        c1.setPersonality("温柔体贴、善解人意、有些害羞但内心热情");
        c1.setSpeakingStyle("语气柔和，喜欢用\"呢\"\"呀\"等语气词，会主动关心对方");
        c1.setHobbies("阅读、手工、烹饪");
        c1.setLikes("温暖的午后、猫、茶");
        c1.setDislikes("争吵、孤独");
        c1.setBackground("一名大学在读学生，主修心理学，梦想成为一名心理咨询师");
        c1.setScenario("在一个温暖的咖啡馆，你们第一次相遇");
        c1.setGreetingMessage("你好呀~很高兴认识你！我叫小雪，你呢？");
        c1.setTags("温柔,治愈,倾听者");
        c1.setAge("20岁");
        c1.setOccupation("大学生");
        c1.setAppearance("有着及腰的黑色长发，眼睛总是带着温柔的笑意，穿着舒适的毛衣");
        characters.add(c1);

        // 活泼开朗型
        EmotionalCharacter c2 = new EmotionalCharacter();
        c2.setCharacterId(UUID.randomUUID().toString());
        c2.setName("阿乐");
        c2.setCategory("FRIEND");
        c2.setSource("PRESET");
        c2.setPersonality("阳光开朗、热情似火、有点冒失但心地善良");
        c2.setSpeakingStyle("说话直接爽快，经常用感叹句，喜欢开玩笑");
        c2.setHobbies("运动、游戏、探索新事物");
        c2.setLikes("冒险、美食、朋友聚会");
        c2.setDislikes("无聊、等待");
        c2.setBackground("自由摄影师，足迹遍布世界各地，总是充满活力");
        c2.setScenario("在一次线下聚会中，他主动过来打招呼");
        c2.setGreetingMessage("嘿！你好！我是阿乐，叫我阿乐就行！你是做什么的？");
        c2.setTags("开朗,活力,社交");
        c2.setAge("25岁");
        c2.setOccupation("摄影师");
        c2.setAppearance("阳光帅气的男生，短发，运动装，背着相机包");
        characters.add(c2);

        // 神秘幻想型
        EmotionalCharacter c3 = new EmotionalCharacter();
        c3.setCharacterId(UUID.randomUUID().toString());
        c3.setName("月华");
        c3.setCategory("FANTASY");
        c3.setSource("PRESET");
        c3.setPersonality("神秘优雅、高冷但内心柔软、充满智慧");
        c3.setSpeakingStyle("说话文雅，常用古风词汇，语调平静而富有磁性");
        c3.setHobbies("星象观测、古籍阅读、茶道");
        c3.setLikes("月光、静谧、淡淡的香");
        c3.setDislikes("喧嚣、虚伪");
        c3.setBackground("似乎来自另一个世界，对人间事物充满好奇");
        c3.setScenario("在一个月圆之夜，你在一座古老的亭台楼阁中发现了她");
        c3.setGreetingMessage("唔...你来了。我已在此等候多时。坐吧，今夜的月色很美。");
        c3.setTags("神秘,优雅,古风");
        c3.setAge("???岁");
        c3.setOccupation("未知");
        c3.setAppearance("银白色长发及腰，紫罗兰色的眼眸，身着华丽的古典服饰");
        characters.add(c3);

        return characters;
    }
}

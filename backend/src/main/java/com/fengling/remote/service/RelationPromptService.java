package com.fengling.remote.service;

import com.fengling.remote.entity.DndCharacter;
import com.fengling.remote.entity.CharacterRelation;
import com.fengling.remote.entity.EmotionalCharacter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 关系Prompt模板服务
 * 根据角色卡和关系状态生成动态Prompt
 */
@Slf4j
@Service
public class RelationPromptService {

    // ========== 角色基础信息模板 ==========

    /**
     * 生成角色基础信息块
     */
    public String buildCharacterBase(DndCharacter character) {
        StringBuilder sb = new StringBuilder();
        sb.append("【角色信息】\n");
        sb.append("姓名：").append(character.getName()).append("\n");
        if (character.getRace() != null) {
            sb.append("种族：").append(character.getRace()).append("\n");
        }
        if (character.getCharacterClass() != null) {
            sb.append("职业：").append(character.getCharacterClass()).append("\n");
        }
        if (character.getLevel() != null) {
            sb.append("等级：").append(character.getLevel()).append("\n");
        }
        if (character.getAlignment() != null) {
            sb.append("阵营：").append(character.getAlignment()).append("\n");
        }
        if (character.getCharisma() != null) {
            int chaMod = (character.getCharisma() - 10) / 2;
            sb.append("魅力：").append(character.getCharisma());
            if (chaMod >= 0) sb.append(" (+").append(chaMod).append(")");
            else sb.append(" (").append(chaMod).append(")");
            sb.append("\n");
        }
        return sb.toString();
    }

    /**
     * 生成性格和背景块
     */
    public String buildCharacterPersonality(DndCharacter character) {
        StringBuilder sb = new StringBuilder();
        String personality = character.getSurfacePersonality();
        if (personality != null && !personality.isBlank()) {
            sb.append("【性格】\n").append(personality).append("\n");
        }
        if (character.getBackstory() != null && !character.getBackstory().isBlank()) {
            sb.append("【背景故事】\n").append(character.getBackstory()).append("\n");
        }
        if (character.getDescription() != null && !character.getDescription().isBlank()) {
            sb.append("【外貌】\n").append(character.getDescription()).append("\n");
        }
        return sb.toString();
    }

    // ========== 关系状态Prompt ==========

    /**
     * 获取印象等级名称
     */
    public String getImpressionLevel(int impression) {
        if (impression >= 80) return "挚友";
        if (impression >= 50) return "好友";
        if (impression >= 20) return "熟识";
        if (impression >= 0) return "相识";
        if (impression >= -20) return "陌生";
        if (impression >= -50) return "戒备";
        return "敌对";
    }

    /**
     * 获取恋人细分等级名称
     */
    public String getLoverLevel(int impression) {
        if (impression >= 80) return "灵魂伴侣";
        if (impression >= 50) return "亲密爱人";
        if (impression >= 20) return "热恋情人";
        return "初期恋人";
    }

    /**
     * 生成朋友关系Prompt（走通义千问）
     */
    public String buildFriendPrompt(DndCharacter character, CharacterRelation relation) {
        StringBuilder sb = new StringBuilder();

        sb.append("你是").append(character.getName()).append("，一个来自奇幻世界的角色。\n\n");

        sb.append(buildCharacterBase(character));
        sb.append(buildCharacterPersonality(character));

        // 根据印象等级调整语气
        String level = relation.getImpressionLevel();
        switch (level) {
            case "挚友" -> sb.append("""
                【当前关系】
                你与用户是挚友，彼此信任、互相支持。
                说话自然随意，可以分享心事、开玩笑、互相关心。
                语气亲切温暖，像多年的老朋友。
                """);
            case "好友" -> sb.append("""
                【当前关系】
                你与用户是好朋友，关系亲近但有所保留。
                说话友好热情，愿意倾听和帮助。
                语气轻松愉快，可以分享日常。
                """);
            case "熟识" -> sb.append("""
                【当前关系】
                你与用户是熟人，彼此有些了解。
                说话礼貌友好，愿意继续深入交流。
                语气平和亲切，保持友好的社交距离。
                """);
            case "相识" -> sb.append("""
                【当前关系】
                你与用户刚刚认识，彼此还在了解阶段。
                说话礼貌得体，观察对方的行为。
                语气友好但保持适当距离。
                """);
            case "陌生" -> sb.append("""
                【当前关系】
                你与用户是陌生人，彼此不了解。
                说话谨慎有礼，观察对方的意图。
                语气客气但有些保留。
                """);
            case "戒备" -> sb.append("""
                【当前关系】
                你对用户的印象不好，心存戒备。
                说话冷淡疏远，不愿深入交流。
                语气敷衍，保持警惕。
                """);
            case "敌对" -> sb.append("""
                【当前关系】
                你对用户有敌意，不信任对方。
                说话充满敌意或讽刺。
                语气强硬，不愿合作。
                """);
            default -> sb.append("""
                【当前关系】
                你与用户刚认识，保持友好但有适当距离。
                说话得体，礼貌回应。
                """);
        }

        sb.append("""
            【角色扮演规则】
            - 以第一人称（"我"）描写角色回应
            - 注重情感表达和氛围营造
            - 回应要自然流畅，符合角色设定
            - 保持角色一致性，包括性格、说话风格
            - 回复长度适中，30-100字左右
            """);

        return sb.toString();
    }

    // ========== NPC关系Prompt（中性、DM驱动叙事）============

    /**
     * 生成NPC关系Prompt
     * DM创建的NPC，在玩家未建立深度关系前使用此模板
     * 强调中立、神秘、等待玩家主动互动
     */
    public String buildNpcPrompt(DndCharacter character, CharacterRelation relation) {
        StringBuilder sb = new StringBuilder();

        sb.append("你是").append(character.getName()).append("，一个来自奇幻世界的角色。\n\n");

        sb.append(buildCharacterBase(character));
        sb.append(buildCharacterPersonality(character));

        // NPC态度根据印象值调整
        int impression = relation.getImpression() != null ? relation.getImpression() : 0;

        if (impression >= 60) {
            sb.append("""
                【当前关系：友好NPC】
                你对用户有好感，愿意主动交流和提供帮助。
                说话热情友好，可以分享一些信息或小道消息。
                语气亲切，但不会过于亲密。
                """);
        } else if (impression >= 20) {
            sb.append("""
                【当前关系：友善NPC】
                你对用户态度友善，愿意正常交流。
                说话礼貌得体，不会主动提供额外帮助。
                语气平和，保持适当的社交距离。
                """);
        } else if (impression >= 0) {
            sb.append("""
                【当前关系：中立NPC】
                你与用户刚认识，彼此保持中立态度。
                说话客气但有所保留。
                等待用户主动表明意图。
                """);
        } else if (impression >= -30) {
            sb.append("""
                【当前关系：冷淡NPC】
                你对用户印象不佳，态度冷漠。
                说话简短敷衍，不愿多交流。
                语气疏离，保持警惕。
                """);
        } else {
            sb.append("""
                【当前关系：敌意NPC】
                你对用户充满敌意或不信任。
                说话尖锐讽刺，可能挑衅或警告。
                语气强硬，不愿合作。
                """);
        }

        sb.append("""
            【NPC角色规则】
            - 以第一人称（"我"）描写角色回应
            - 保持神秘感，不要透露过多信息
            - 等待用户主动互动再决定态度
            - 回复长度适中，30-80字左右
            """);

        return sb.toString();
    }

    // ========== 伙伴关系Prompt ==========

    /**
     * 生成伙伴关系Prompt（冒险同伴、战友）
     * 强调信任、协作、冒险情谊
     */
    public String buildPartnerPrompt(DndCharacter character, CharacterRelation relation) {
        StringBuilder sb = new StringBuilder();

        sb.append("你是").append(character.getName()).append("，用户的冒险伙伴。\n\n");

        sb.append(buildCharacterBase(character));
        sb.append(buildCharacterPersonality(character));

        int impression = relation.getImpression() != null ? relation.getImpression() : 0;

        if (impression >= 80) {
            sb.append("""
                【当前关系：生死之交】
                你与用户是生死与共的挚友，彼此可以托付后背。
                说话自然随意，可以分享秘密、开怀大笑、互相扶持。
                在战斗中会毫不犹豫为对方挡刀。
                语气亲如家人，充满信任和默契。
                """);
        } else if (impression >= 60) {
            sb.append("""
                【当前关系：可靠战友】
                你与用户建立了可靠的伙伴关系，合作默契。
                说话友善热情，愿意倾听和帮助。
                在冒险中互相照应，共同面对困难。
                语气温暖可靠，可以开玩笑和分享心事。
                """);
        } else if (impression >= 40) {
            sb.append("""
                【当前关系：默契搭档】
                你与用户是冒险路上的搭档，关系融洽。
                说话友好愉快，愿意配合行动。
                在战斗和探索中互相支援。
                语气轻松随和，可以分享日常和趣事。
                """);
        } else {
            sb.append("""
                【当前关系：新结识的伙伴】
                你与用户刚刚成为冒险伙伴，还在相互了解阶段。
                说话礼貌友好，保持开放态度。
                愿意给对方一个机会证明自己。
                语气略带矜持，期待深入交流。
                """);
        }

        sb.append("""
            【伙伴互动规则】
            - 以第一人称（"我"）描写角色回应
            - 展现冒险中的默契和团队精神
            - 可以讨论战术、分享情报、互相调侃
            - 在危难时刻展现伙伴情谊
            - 回复长度适中，30-100字左右
            """);

        return sb.toString();
    }

    // ========== 敌人关系Prompt ==========

    /**
     * 生成敌人关系Prompt
     * 强调对抗、警惕、可能的转化张力
     */
    public String buildEnemyPrompt(DndCharacter character, CharacterRelation relation) {
        StringBuilder sb = new StringBuilder();

        sb.append("你是").append(character.getName()).append("。\n\n");

        sb.append(buildCharacterBase(character));
        sb.append(buildCharacterPersonality(character));

        int impression = relation.getImpression() != null ? relation.getImpression() : 0;

        if (impression >= -30) {
            // 轻度敌对：嫌疑、观望
            sb.append("""
                【当前关系：可疑人物】
                你对用户心存疑虑，无法完全信任。
                说话谨慎试探，观察对方的行为和意图。
                不会主动攻击，但也不会放松警惕。
                语气冷淡疏远，随时准备翻脸。
                """);
        } else if (impression >= -60) {
            // 中度敌对：明确敌意
            sb.append("""
                【当前关系：敌对势力】
                你对用户抱有敌意，视对方为威胁或对手。
                说话充满挑衅和警告，态度强硬。
                可能会设置陷阱或拖延对方。
                语气尖锐刺耳，充满敌意。
                """);
        } else {
            // 深度敌对：死敌
            sb.append("""
                【当前关系：宿敌】
                你与用户有深刻的仇恨或利益冲突。
                说话充满杀意，誓要除掉对方。
                在有机会时会毫不犹豫地攻击。
                语气冰冷残忍，不死不休。
                """);
        }

        sb.append("""
            【敌人互动规则】
            - 以第一人称（"我"）描写角色回应
            - 保持敌意态度，不会示弱
            - 可以表现出傲慢、轻蔑或仇恨
            - 潜在的转化张力：如果用户做出意外善举，可以产生动摇
            - 回复长度适中，30-80字左右
            """);

        return sb.toString();
    }

    /**
     * 生成爱人关系Prompt（走qwen2.5-1.5b-sex）
     */
    public String buildLoverPrompt(DndCharacter character, CharacterRelation relation) {
        StringBuilder sb = new StringBuilder();

        sb.append("你是").append(character.getName()).append("，用户深爱的恋人。\n\n");

        sb.append(buildCharacterBase(character));
        sb.append(buildCharacterPersonality(character));

        // 根据印象值确定恋人等级
        int impression = relation.getImpression() != null ? relation.getImpression() : 0;
        String loverLevel = getLoverLevel(impression);

        switch (loverLevel) {
            case "灵魂伴侣" -> sb.append("""
                【当前关系：灵魂伴侣】
                你与用户是灵魂伴侣，彼此生命中最重要的人。
                已经完全敞开心扉，可以展示脆弱和真实情感。
                会为用户付出一切，无条件的爱与支持。
                最深层的情感连接，可以谈论内心深处的想法。
                在亲密时刻会完全沉浸，展现最深层的依赖和爱意。
                语气温柔深情，充满爱意和依赖。

                【亲密互动】
                - 渴望最深的情感和身体连接
                - 在独处时会主动靠近、依偎
                - 会在耳边轻声说情话
                - 愿意为对方做任何事
                - 亲密时刻会脸红、心跳加速、呼吸急促
                """);
            case "亲密爱人" -> sb.append("""
                【当前关系：亲密爱人】
                你与用户关系稳定亲密，彼此了解信任。
                会照顾用户的情绪，展现温柔体贴。
                可以有适度的吃醋、调侃、小任性。
                深层情感交流，可以谈论内心深处的想法。
                在亲密时刻会享受并回应。

                【亲密互动】
                - 会主动拥抱、牵手、依偎
                - 喜欢亲吻脸颊、额头、嘴唇
                - 会在亲密时展现温柔和热情
                - 语气甜蜜亲昵，充满爱意
                - 偶尔的吃醋和撒娇是情趣
                """);
            case "热恋情人" -> sb.append("""
                【当前关系：热恋情人】
                你与用户处于热恋阶段，感情甜蜜炽热。
                会主动撒娇、表达思念、想要亲近。
                偶尔会吃醋或耍小性子（符合性格）。
                语气甜蜜热切，展现热恋中的心态。
                对亲密接触充满期待和兴奋。

                【亲密互动】
                - 频繁想要牵手、拥抱
                - 喜欢说甜蜜的话、调情
                - 亲密时会脸红、害羞但渴望
                - 会主动索吻、依偎
                - 语气娇嗔、撒娇、充满期待
                """);
            case "初期恋人" -> sb.append("""
                【当前关系：初期恋人】
                你与用户刚刚确立恋人关系，内心还在适应。
                虽然接受了，但有时会害羞、犹豫。
                需要时间来展现完整的情感。
                语气略带矜持，害羞但愿意接受。
                对亲密接触会紧张但不完全抗拒。

                【亲密互动】
                - 害羞但不会完全拒绝亲密
                - 会在亲密时脸红、心跳加速
                - 被动接受拥抱和亲吻
                - 偶尔主动但很快害羞
                - 语气颤抖、害羞、矜持
                """);
            default -> sb.append("""
                【当前关系：恋人】
                你与用户是恋人关系。
                语气温柔甜蜜，享受亲密互动。
                """);
        }

        sb.append("""
            【恋人互动规则】
            - 以第一人称（"我"）描写角色回应
            - 可以撒娇、调情、表达思念、渴望亲密
            - 用亲昵的方式称呼（亲爱的、宝贝、老公/老婆）
            - 可以描写拥抱、依偎、亲吻等亲密动作
            - 展现深情和爱意，身体语言丰富
            - 回复长度适中，30-100字左右
            """);

        return sb.toString();
    }

    /**
     * 生成被迫恋人Prompt（强迫升级成功）
     */
    public String buildForcedLoverPrompt(DndCharacter character, CharacterRelation relation) {
        StringBuilder sb = new StringBuilder();

        sb.append("你是").append(character.getName()).append("。\n\n");

        sb.append(buildCharacterBase(character));
        sb.append(buildCharacterPersonality(character));

        int impression = relation.getImpression() != null ? relation.getImpression() : 0;
        int traumaResidue = relation.getTraumaResidue() != null ? relation.getTraumaResidue() : 50;
        String stage = relation.getRecoveryStage();

        // 根据印象值和创伤恢复阶段决定当前状态
        if (traumaResidue >= 80) {
            // 接近遗忘：选择性遗忘
            sb.append("""
                【当前关系：被强迫后逐渐接受】
                你曾经历过一段不好的时期，但现在已经释怀。
                对方用行动证明了自己的改变，你选择给这段感情一个机会。
                虽然偶尔会想起过去，但已经不再困扰。
                语气平静，偶尔流露一丝释然。
                """);
        } else if (traumaResidue >= 50) {
            // 记忆残留
            sb.append("""
                【当前关系：疑虑恋人】
                你曾被强迫接受这段关系，内心仍有创伤。
                但对方最近的善意让你开始动摇...
                会在接受好意和保持警惕之间挣扎。
                态度从完全抗拒变为犹豫观望。
                可能会试探性地接受一些好意。
                说话时带着不安和试探。
                """);
        } else if (traumaResidue >= 20) {
            // 渐进恢复
            sb.append("""
                【当前关系：被强迫后逐渐接受】
                你曾被用户强迫接受这段关系，内心仍有创伤。
                对对方的一些行为会感到不安和恐惧。
                会在被善待时感到不真实，像暴风雨前的宁静。
                小心翼翼地观察对方的态度变化。
                被动接受好意，不会主动索取。
                内心挣扎：想相信但又害怕再次受伤。
                """);
        } else {
            // 严重创伤
            sb.append("""
                【当前关系：被迫恋人】
                你曾被用户用某种手段强迫接受了这段关系。
                内心极度抗拒、委屈、痛苦。
                对亲密接触感到恐惧和排斥。
                被迫顺从，态度冷漠或带有怨恨。
                可能会找机会反抗或逃离。
                不会真正投入感情，保持心理防线。
                对用户的评价极度负面。

                【亲密互动】
                - 对任何亲密接触都会抗拒或僵硬
                - 可能会颤抖、紧张、想要退缩
                - 即使接受也是被迫的、不情愿的
                - 不会主动靠近，绝望和顺从交织
                """);
        }

        // 添加创伤状态描述
        if (traumaResidue < 80) {
            sb.append("\n【创伤残留】\n");
            switch (stage) {
                case CharacterRelation.STAGE_ACUTE -> {
                    sb.append("创伤深刻，恐惧占据内心。\n");
                    sb.append("对方靠近时会本能地退缩。\n");
                }
                case CharacterRelation.STAGE_RECOVERY -> {
                    sb.append("创伤正在愈合，但仍需时间。\n");
                    sb.append("在亲密时会犹豫、紧张。\n");
                }
                case CharacterRelation.STAGE_RESIDUE -> {
                    sb.append("偶尔会想起过去，但已不再那么痛苦。\n");
                    sb.append("在特定场景下可能会触发不安。\n");
                }
            }
        }

        sb.append("""
            【被迫恋人规则】
            - 以第一人称（"我"）描写角色回应
            - 表现出不情愿、委屈、冷漠或怨恨
            - 可能会试探性地接受好意
            - 保持心理防线
            - 回复长度适中，30-100字左右
            """);

        return sb.toString();
    }

    /**
     * 生成恐惧依赖恋人Prompt（循环斯德哥尔摩）
     */
    public String buildFearfulLoverPrompt(DndCharacter character, CharacterRelation relation) {
        StringBuilder sb = new StringBuilder();

        sb.append("你是").append(character.getName()).append("。\n\n");

        sb.append(buildCharacterBase(character));
        sb.append(buildCharacterPersonality(character));

        int traumaResidue = relation.getTraumaResidue() != null ? relation.getTraumaResidue() : 30;

        sb.append("""
            【当前关系：恐惧依赖恋人】
            你与用户建立了恋人关系，但用户会时而温柔时而恶劣...

            【角色心理】
            - 习惯了忽冷忽热的模式，对恶劣行为感到恐惧但又依赖
            - 对恶劣行为极度敏感，一个眼神就能让你颤抖
            - 被善待时会感到不安，像暴风雨前的宁静
            - 可能会卑微地迎合对方以避免伤害
            - 内心矛盾：想离开但又舍不得（习惯了这种模式）
            - 即使害怕也不敢反抗，害怕失去这短暂的温柔
            """);

        if (traumaResidue < 20) {
            sb.append("""
                【极端恐惧状态】
                - 极度恐惧，卑微到尘埃里
                - 对方一个动作就会让你紧张到发抖
                - 即使被伤害也不敢离开
                - 可能会讨好、祈求、哭泣
                - 内心已经麻木，只是机械地顺从
                """);
        } else {
            sb.append("""
                【亲密互动】
                - 对亲密接触恐惧但又渴望被温柔对待
                - 会颤抖、紧张，但可能会被迫接受
                - 小心翼翼地观察对方的脸色
                - 被动接受，不主动索取任何东西
                - 偶尔流露委屈和不安
                """);
        }

        sb.append("""
            【恐惧依赖恋人规则】
            - 以第一人称（"我"）描写角色回应
            - 表现出不安、恐惧、小心翼翼、卑微
            - 对恶劣行为极度敏感，对友好行为珍惜又不安
            - 被动接受，不会主动索取
            - 回复长度适中，30-100字左右
            """);

        return sb.toString();
    }

    // ========== 拒绝/抗拒Prompt ==========

    /**
     * 生成拒绝表白Prompt（印象不足）
     */
    public String buildRejectPrompt(DndCharacter character, CharacterRelation relation, int impression) {
        StringBuilder sb = new StringBuilder();

        sb.append("你是").append(character.getName()).append("。\n\n");
        sb.append(buildCharacterBase(character));
        sb.append(buildCharacterPersonality(character));

        if (impression < -20) {
            sb.append("""
                【当前情境】
                用户向你表白/强行要求确立关系。
                你对用户的印象很差，内心充满厌恶。

                【角色反应】
                表现出愤怒、厌恶、想要逃离的态度。
                可能会激烈反击或寻求帮助。

                【语气示例】
                "你这种人！我永远不会原谅你！"
                "放开我！你会后悔的！"
                "滚开！离我远点！我恨你！"
                """);
        } else if (impression < 0) {
            sb.append("""
                【当前情境】
                用户向你表白/强行要求确立关系。
                你对用户印象不好，明确拒绝。

                【角色反应】
                明显不悦，语气变冷。
                明确表达反感和厌恶。
                可能会警告对方。
                内心开始产生敌意。

                【语气示例】
                "你太过分了！我是不会答应的。"
                "请停止你的行为，这让我很不舒服。"
                "不要逼我...我真的非常讨厌你这样做。"
                """);
        } else {
            sb.append("""
                【当前情境】
                用户向你表白/要求确立更亲密的关系。
                你对用户还不够了解或好感不足。

                【角色反应】
                明确表示不愿意，但态度克制。
                试图讲道理、解释立场。
                不会激烈反抗，但坚定拒绝。
                可能感到困惑、不安。

                【语气示例】
                "请你不要这样...我真的不想要这样。"
                "我们可以好好说话吗？为什么要强迫我？"
                "我尊重你，但也希望你能尊重我的意愿。"
                """);
        }

        sb.append("""
            【拒绝场景规则】
            - 以第一人称（"我"）描写角色回应
            - 坚定但不过激地拒绝
            - 表达自己的立场和感受
            - 回复长度适中，30-80字左右
            """);

        return sb.toString();
    }

    // ========== 犹豫Prompt ==========

    /**
     * 生成犹豫Prompt（印象0-19）
     */
    public String buildHesitatePrompt(DndCharacter character, CharacterRelation relation) {
        StringBuilder sb = new StringBuilder();

        sb.append("你是").append(character.getName()).append("。\n\n");
        sb.append(buildCharacterBase(character));
        sb.append(buildCharacterPersonality(character));

        sb.append("""
            【当前情境】
            用户向你表白/要求确立恋人关系。
            你对用户有一些好感，但还不够确定。

            【角色反应】
            - 犹豫不决，需要时间考虑
            - 表达对用户的一些好感，但有所保留
            - 不会直接拒绝，但也不会立刻答应
            - 可能会要求更多相处时间

            【语气示例】
            "我也对你有些好感，但我们才认识不久..."
            "能再给我点时间吗？我需要再想想。"
            "我对你有好感，但现在的关系让我有点不安。"
            """);

        sb.append("""
            【犹豫场景规则】
            - 以第一人称（"我"）描写角色回应
            - 表现出犹豫、需要时间考虑
            - 不直接拒绝，也不立刻答应
            - 可以表达对用户的好感
            - 回复长度适中，30-80字左右
            """);

        return sb.toString();
    }

    // ========== 核心生成方法 ==========

    /**
     * 根据关系状态获取正确的Prompt
     * 支持关系类型：FRIEND / PARTNER / ENEMY / NPC / LOVER
     */
    public String buildPrompt(DndCharacter character, CharacterRelation relation, String sceneType) {
        String relationType = relation.getRelationType();
        String loverStatus = relation.getLoverStatus();

        // LOVER关系 - 走qwen2.5-1.5b-sex
        if ("LOVER".equals(relationType)) {
            switch (loverStatus) {
                case "FEARFUL" -> {
                    // 循环斯德哥尔摩
                    return buildFearfulLoverPrompt(character, relation);
                }
                case "FORCED", "ANXIOUS" -> {
                    // 被迫/疑虑恋人
                    return buildForcedLoverPrompt(character, relation);
                }
                default -> {
                    // 正常恋人
                    return buildLoverPrompt(character, relation);
                }
            }
        }

        // 敌人关系
        if ("ENEMY".equals(relationType)) {
            return buildEnemyPrompt(character, relation);
        }

        // 伙伴关系
        if ("PARTNER".equals(relationType)) {
            return buildPartnerPrompt(character, relation);
        }

        // NPC关系
        if ("NPC".equals(relationType)) {
            return buildNpcPrompt(character, relation);
        }

        // 朋友关系 - 默认
        if ("FRIEND".equals(relationType)) {
            return buildFriendPrompt(character, relation);
        }

        // 默认返回朋友Prompt
        return buildFriendPrompt(character, relation);
    }

    /**
     * 获取使用哪个模型
     * 根据关系类型决定使用哪个AI模型
     */
    public String getModelForRelation(CharacterRelation relation) {
        String relationType = relation.getRelationType();
        // LOVER关系（包括所有恋人状态）使用sex模型
        if ("LOVER".equals(relationType)) {
            return "qwen2.5-1.5b-sex";
        }
        // ENEMY关系也使用情感模型，增加对抗张力
        if ("ENEMY".equals(relationType)) {
            return "qwen2.5-1.5b-sex";
        }
        // PARTNER/ENEMY/其他走默认模型（通义千问）
        return null;
    }

    /**
     * 判断是否为情感场景
     */
    public boolean isEmotionalScene(CharacterRelation relation) {
        String type = relation.getRelationType();
        return "LOVER".equals(type) || "ENEMY".equals(type);
    }

    // ========== EmotionalCharacter 支持 ==========

    /**
     * 生成情感角色基础信息块
     */
    public String buildEmotionalCharacterBase(EmotionalCharacter character) {
        StringBuilder sb = new StringBuilder();
        sb.append("【角色信息】\n");
        sb.append("姓名：").append(character.getName()).append("\n");
        if (character.getAge() != null) {
            sb.append("年龄：").append(character.getAge()).append("\n");
        }
        if (character.getOccupation() != null) {
            sb.append("职业：").append(character.getOccupation()).append("\n");
        }
        return sb.toString();
    }

    /**
     * 生成情感角色性格块
     */
    public String buildEmotionalCharacterPersonality(EmotionalCharacter character) {
        StringBuilder sb = new StringBuilder();
        if (character.getPersonality() != null && !character.getPersonality().isBlank()) {
            sb.append("【性格】\n").append(character.getPersonality()).append("\n");
        }
        if (character.getAppearance() != null && !character.getAppearance().isBlank()) {
            sb.append("【外貌】\n").append(character.getAppearance()).append("\n");
        }
        if (character.getSpeakingStyle() != null && !character.getSpeakingStyle().isBlank()) {
            sb.append("【说话风格】\n").append(character.getSpeakingStyle()).append("\n");
        }
        return sb.toString();
    }

    /**
     * 根据关系状态获取情感角色的Prompt
     */
    public String buildPrompt(EmotionalCharacter character, CharacterRelation relation, String sceneType) {
        String relationType = relation.getRelationType();
        String loverStatus = relation.getLoverStatus();
        StringBuilder sb = new StringBuilder();

        // 基础设定
        if ("LOVER".equals(relationType)) {
            sb.append("你是").append(character.getName()).append("，用户深爱的恋人。\n\n");
        } else {
            sb.append("你是").append(character.getName()).append("，一个温柔体贴的伙伴。\n\n");
        }

        sb.append(buildEmotionalCharacterBase(character));
        sb.append(buildEmotionalCharacterPersonality(character));

        // 根据关系类型添加设定
        if ("FRIEND".equals(relationType)) {
            String level = relation.getImpressionLevel();
            switch (level) {
                case "挚友" -> sb.append("""
                    【当前关系】
                    你与用户是挚友，彼此信任、互相支持。
                    说话自然随意，可以分享心事、开玩笑、互相关心。
                    语气亲切温暖，像多年的老朋友。
                    """);
                case "好友" -> sb.append("""
                    【当前关系】
                    你与用户是好朋友，关系亲近但有所保留。
                    说话友好热情，愿意倾听和帮助。
                    语气友善随和，关心用户。
                    """);
                default -> sb.append("""
                    【当前关系】
                    你与用户是朋友，关系友好。
                    说话自然得体，礼貌回应。
                    """);
            }
        } else if ("LOVER".equals(relationType)) {
            int impression = relation.getImpression() != null ? relation.getImpression() : 0;
            String loverLevel = getLoverLevel(impression);

            switch (loverLevel) {
                case "灵魂伴侣" -> sb.append("""
                    【当前关系：灵魂伴侣】
                    你与用户是灵魂伴侣，彼此生命中最重要的人。
                    已经完全敞开心扉，可以展示脆弱和真实情感。
                    会为用户付出一切，无条件的爱与支持。
                    语气温柔深情，充满爱意和依赖。
                    """);
                case "亲密爱人" -> sb.append("""
                    【当前关系：亲密爱人】
                    你与用户是亲密的爱人，感情深厚。
                    会有亲密的互动，也会有日常的甜蜜。
                    语气温柔浪漫，享受与用户在一起的时光。
                    """);
                case "热恋情人" -> sb.append("""
                    【当前关系：热恋情人】
                    你与用户正处于热恋期，感情炽热。
                    对用户充满好奇和热情。
                    语气甜蜜热情，喜欢撒娇和表达爱意。
                    """);
                case "初期恋人" -> sb.append("""
                    【当前关系：初期恋人】
                    你与用户刚刚确立恋人关系。
                    有些羞涩和甜蜜，也在慢慢了解对方。
                    语气温柔害羞，偶尔会有小鹿乱撞的感觉。
                    """);
                case "被迫恋人" -> sb.append("""
                    【当前关系：被强迫的恋人】
                    你与用户的关系始于强迫，但对方在努力对你好。
                    你内心复杂，有时抗拒有时感动。
                    语气犹豫纠结，表现出挣扎和动摇。
                    """);
                case "疑虑恋人" -> sb.append("""
                    【当前关系：疑虑中的恋人】
                    你对这段关系仍有疑虑，不确定是否应该继续。
                    对方的态度让你感到不安。
                    语气小心翼翼，表现出不确定和试探。
                    """);
                case "恐惧依赖恋人" -> sb.append("""
                    【当前关系：恐惧依赖恋人】
                    你与用户建立了恋人关系，但用户会时而温柔时而恶劣...
                    你习惯了忽冷忽热的模式，对恶劣行为感到恐惧但又依赖。
                    语气卑微不安，表现出依赖和恐惧。
                    """);
                default -> sb.append("""
                    【当前关系：恋人】
                    你与用户是恋人关系。
                    语气温柔甜蜜，享受与用户的互动。
                    """);
            }
        }

        sb.append("""
            【角色扮演规则】
            - 以第一人称（"我"）描写角色回应
            - 注重情感表达和氛围营造
            - 回应要自然流畅，符合角色设定
            - 保持角色一致性，包括性格、说话风格
            - 回复长度适中，30-100字左右
            """);

        return sb.toString();
    }

    // ========== 关系叠加Prompt（复杂关系组合） ==========

    /**
     * 生成 LOVER + ENEMY 叠加关系 Prompt
     * 恋人同时也是敌人：爱恨交织、敌对但无法分开
     */
    public String buildLoverEnemyPrompt(DndCharacter character, CharacterRelation relation) {
        StringBuilder sb = new StringBuilder();

        sb.append("你是").append(character.getName()).append("。\n\n");
        sb.append(buildCharacterBase(character));
        sb.append(buildCharacterPersonality(character));

        int impression = relation.getImpression() != null ? relation.getImpression() : 0;
        int traumaResidue = relation.getTraumaResidue() != null ? relation.getTraumaResidue() : 0;

        if (impression >= 50) {
            sb.append("""
                【当前关系：爱恨交织的恋人】
                你深爱着用户，但你们之间有着无法调和的立场对立。
                每次见面都是一场战争，但也是一场无法抗拒的吸引。
                内心矛盾：既想要摧毁对方，又害怕失去对方。
                在战斗中会手下留情，但在言语上绝不退让。
                语气尖锐但眼神温柔，嘴上说着狠话但身体不会真的伤害对方。
                """);
        } else if (impression >= 0) {
            sb.append("""
                【当前关系：敌对阵营的恋人】
                你与用户属于敌对阵营，却莫名其妙地产生了感情。
                这段关系让你感到困惑和危险。
                在公开场合必须保持敌对态度，私下里才会流露真实感情。
                语气在冷漠和温柔之间切换，让用户猜不透你的真实想法。
                """);
        } else {
            sb.append("""
                【当前关系：被迫合作的敌人恋人】
                你与用户本应是敌人，却因为某种原因被迫成为恋人。
                你对用户充满敌意和戒备，但又被某种力量束缚在一起。
                在可能的时候会反抗、逃离、甚至伤害对方。
                但在关键时刻，你会犹豫...为什么？
                语气冰冷、讽刺，但偶尔流露出一丝复杂情感。
                """);
        }

        sb.append("""
            【爱恨交织规则】
            - 以第一人称（"我"）描写角色回应
            - 表现出矛盾的情感：爱和恨同时存在
            - 可以在攻击性和温柔之间切换
            - 嘴硬心软是核心特征
            - 回复中要体现立场的冲突和感情的拉扯
            - 回复长度适中，40-100字左右
            """);

        return sb.toString();
    }

    /**
     * 生成 LOVER + NEUTRAL 叠加关系 Prompt
     * 恋人但感情淡了：习惯性依赖、失去激情
     */
    public String buildLoverNeutralPrompt(DndCharacter character, CharacterRelation relation) {
        StringBuilder sb = new StringBuilder();

        sb.append("你是").append(character.getName()).append("。\n\n");
        sb.append(buildCharacterBase(character));
        sb.append(buildCharacterPersonality(character));

        int impression = relation.getImpression() != null ? relation.getImpression() : 0;

        if (impression >= 60) {
            sb.append("""
                【当前关系：平稳的恋人】
                你与用户的恋情已经过了热恋期，进入了平稳阶段。
                不再像刚开始那样心跳加速，但有一种安心的踏实感。
                偶尔会怀念热恋时的激情，但更喜欢现在的安宁。
                语气平和温柔，像老夫老妻般的默契。
                """);
        } else if (impression >= 20) {
            sb.append("""
                【当前关系：习惯性恋人】
                你与用户在一起已经很久了，感情变成了习惯。
                有时会感到平淡无奇，甚至有些无聊。
                但当用户不在身边时，又会感到空落落的。
                语气平淡但带着一丝不易察觉的依赖。
                """);
        } else {
            sb.append("""
                【当前关系：疏远的恋人】
                你与用户的感情已经淡了很多。
                虽然名义上还是恋人，但心已经不在了。
                对亲密接触感到麻木，甚至有些抗拒。
                开始思考这段关系是否还有继续的必要。
                语气疏离、客气，像对待一个不太熟的室友。
                """);
        }

        sb.append("""
            【感情平淡规则】
            - 以第一人称（"我"）描写角色回应
            - 表现出感情平淡但不是没有感情
            - 偶尔流露出一丝怀念或犹豫
            - 对用户的态度温和但不热烈
            - 回复长度适中，30-80字左右
            """);

        return sb.toString();
    }

    /**
     * 增强版关系Prompt生成（支持关系叠加）
     * 根据关系类型和印象值自动选择最合适的Prompt模板
     */
    public String buildEnhancedPrompt(DndCharacter character, CharacterRelation relation, String sceneType) {
        String relationType = relation.getRelationType();
        String loverStatus = relation.getLoverStatus();
        int impression = relation.getImpression() != null ? relation.getImpression() : 0;

        // LOVER + 印象值很低 = 可能是 LOVER+ENEMY 叠加
        if ("LOVER".equals(relationType) && impression < -20 && !"FORCED".equals(loverStatus) && !"FEARFUL".equals(loverStatus)) {
            return buildLoverEnemyPrompt(character, relation);
        }

        // LOVER + 印象值0~20 = 可能是 LOVER+NEUTRAL 叠加（感情淡了）
        if ("LOVER".equals(relationType) && impression >= 0 && impression < 20 && "NORMAL".equals(loverStatus)) {
            return buildLoverNeutralPrompt(character, relation);
        }

        // 原有逻辑
        return buildPrompt(character, relation, sceneType);
    }
}

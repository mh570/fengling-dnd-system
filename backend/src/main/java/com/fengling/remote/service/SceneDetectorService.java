package com.fengling.remote.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * AI 场景检测服务
 * 自动识别消息类型并路由到合适的 AI 模型
 */
@Slf4j
@Service
public class SceneDetectorService {

    // 18+ 敏感关键词（扩充版，覆盖成人网站常见分类词）
    private static final Set<String> ADULT_KEYWORDS = Set.of(
            // 中文基础词
            // 中文基础词
            "色情", "黄色", "AV", "成人", "情色", "成人内容", "成人向",
            "性爱", "性交", "做爱", "啪啪", "上床", "艳情", "香艳",
            "裸体", "裸露", "全裸", "半裸", "裸照", "裸泳",
            "性感", "撩人", "情欲", "欲火", "发情",
            "撩拨", "挑逗", "勾引", "诱惑", "迷奸", "迷药",
            "援交", "约炮", "一夜情", "炮友",
            "人妻", "熟女", "少妇", "御姐", "萝莉", "正太",
            "肛交", "口交", "乳交", "颜射", "颜啪",
            "丝袜", "腿交", "足交", "足控", "腿控",
            "精液", "射精", "自慰", "手淫", "打飞机", "撸管",
            "高潮", "潮吹", "阴道", "阴茎", "乳头",
            "胸部", "臀部", "阴部", "屁股",
            "变性", "扶她",
            "乱伦", "兄妹", "母子", "父女", "姐弟",
            "SM", "BDSM", "捆绑", "滴蜡", "鞭打", "调教", "主人", "奴隶", "宠物",
            "露点", "露毛", "走光", "偷拍", "偷窥",
            "买春", "卖春", "嫖娼", "妓女", "鸡巴", "小穴",
            // Ehentai 热门分类 - 体位/行为
            "中出", "子宫", "子宫踩", "肛内", "膣内", "骑乘", "后背位", "侧位",
            "69", "颜面骑乘", "足叶", "足舔", "颜射", "口内",
            "母乳", "母乳喂养", "乳汁", " lactation",
            "胎子", "孕", "妊娠", "孕婦", "孕妈", "怀孕",
            "触手", "触手姦", "触手系", "触手play",
            "药物", "媚药", "催情", "春药", "致幻", "迷奸", "安眠药",
            "催眠", "洗脑", "精神控制", "奴隷", "奴役",
            "监禁", "拘束", "绳艺", "龟甲", "紧缚",
            "轮奸", "群交", "乱交", "NTR", "寝取", "寝取られ", "寝取",
            "陵辱", "凌辱", "侮辱", "羞辱", "調教",
            "强奸", "強姦", " Rape",
            // Ehentai 热门分类 - 身体/特征
            "巨乳", "爆乳", "巨根", "长茎", "微乳", "贫乳", "美乳",
            "美脚", "美尻", "美乳", "美女性", "美形",
            "肥满", "丰腴", "肥胖", " Chubby",
            "筋肉", "肌肉", " Muscle",
            "腋", "腋毛", "腋窩", " Armpit",
            "多毛", "陰毛", " Hairy",
            "单片眼镜", "眼镜", "巨尻", "肥尻", "爆尻",
            "黒髪", "金发", "银发", "碧眼", "红眼", "异色瞳",
            // Ehentai 热门分类 - 角色/职业
            "女仆", "女傧", "女服务员", " OL", "office lady",
            "护士", "看护", "空姐", "空乘", "空中小姐",
            "教师", "老师", "讲师", " 教授", "教官",
            "警察", "警官", "女警", "警服",
            "军人", "军装", "自卫队", "特警",
            "偶像", "歌手", "声优", "演员", "女优",
            "巫女", "修女", "尼僧", "神职人员",
            "大小姐", "令嫒", "お嬢様", "令嬢",
            "女神", "天使", "恶魔", "魅魔", "精灵",
            // Ehentai 热门分类 - 服装/装扮
            "水着", "泳装", "比基尼", "学校泳装", "死库水",
            "和服", "浴衣", "振袖", "巫女服", "袴",
            "旗袍", "唐装", "韩服", "越服",
            "兔装", "兔女郎", "猫咪装", "猫耳",
            "护士服", "女仆装", "情趣内衣", "丝袜装", "紧身衣",
            "制服", "学生服", "水手服", "JK", "JK制服",
            "洛丽塔", "Lolita", "哥特", "萝莉塔",
            "胶衣", "乳胶", "胶乳", "latex",
            "皮衣", "皮革", "皮革装", "朋克",
            "迷你裙", "超短裙", "热裤",
            // Ehentai 热门分类 - 身份/关系
            "义姊妹", "姉弟",
            "近亲", "家族", " Family",
            "夫妇", "夫妻", "嫁", "新婚",
            "义母", "义父", "干妈", "干爹",
            "老师学生", "师生", " Instructor",
            "上司下属", "职场", " Office",
            // Ehentai 热门分类 - 风格/类型
            "百合", " GL", " Girls Love",
            "耽美", " BL", " Boys Love", "腐",
            "男娘", " MTF", " 女装子",
            " futa", " futanari", " FT", "二形",
            "跨性别", "性转",
            "女性向", " 女性", "女性向け",
            "男性向", " 男性", "男性向け",
            "全年龄", "一般向", " R-15", " R-18",
            // Ehentai 热门分类 - 作品类型
            "同人", "同人志", " doujin",
            "单本", "短篇", "长篇", "系列",
            "漫画", " manga", " CG", "画集",
            "动画", " anime", "肉番", "成人动画",
            "游戏", " game", " galgame", "黄油", "erogame", "拔作",
            "3D", "3DCG", "3D CG", "3d",
            "像素", " pixel art", "像素艺术",
            "写真", " photo", "照片", "摄影",
            // 英文基础词
            "sex", "porn", "erotic", "nsfw", "explicit", "xxx", "nude", "naked",
            "fuck", "shit", "damn", "ass", "boobs", "tits", "pussy", "dick",
            "cock", "penis", "vagina", "anal", "Oral", "suck", "jerk",
            "blowjob", "handjob", "milf", "teen", "sister", "mom", "father",
            "incest", "fetish", "bondage", "latex", "leather", "hardcore",
            "pornhub", "xvideos", "xhamster", "redtube", "youporn",
            "squirting", "creampie", "lactation", " tentacles", "gangbang",
            "rape", "hypnosis", "brainwashing", "mind control", "maids",
            "nurse", "schoolgirl", "swimsuit", "cheongsam", "kimono",
            "pantyhose",
            "lolita", "gothic", "trap", "futanari", "futa",
            "doujinshi", "manga", "anime", "eroge", "visual novel",
            // 数字/符号变体
            "18+", "18禁", "一八禁", "r18", "R18", "R-18", "r-18",
            // 隐晦词
            "开车", "飙车", "上车", "修车", "车震",
            "草", "操", "艹", "日", "干你", "干她",
            "打炮", "炮机", "炮友", "炮图", "色图", "涩图",
            "黄图", "毛片", "A片", "成人片", "av女优", "步兵", "骑兵",
            "无码", "有码", "一本", "东京热", "一本道", "加勒比",
            "seGA", "sega", "galgame", "erogame", "拔作", "黄油",
            "黄暴", "重口",
            // Ehentai 同人志常见配对/系列
            "Fate", "fate", "进击", "巨人", "Ero", "ero",
            "舰娘", "舰これ", "碧蓝航线", "アズレン",
            "原神", "Genshin", "明日方舟", "Arknights", "粥",
            "赛马娘", "Uma Musume", "Love Live", "BanG Dream",
            "东方", "Touhou", "ZUN",
            "Re:Zero", "ReZero", "刀剑神域", "SAO",
            "约会大作战", "Date A Live", "DAL",
            "路人女主", "不起眼", "路人女主人公", "不起眼女主",
            "俺妹", "我的妹妹", "俺の妹",
            "刀剑", "ALO", "Gun Gale",
            // 更多 Ehentai 高频词
            "陵辱", "凌辱", "盲", "药物", "媚药",
            "痴女", "痴汉", "暴露", "オナニー", "onan",
            "二穴", "中出し", "孕ませ", "妊娠", "潮吹き",
            "电击", "电车", "教室", "图书室", "保健室",
            "玩具", "按摩棒", "跳蛋", "乳夹", "贞操带",
            "兽交", " Bestiality", " animal",
            "呕吐", " vore", "吞精", "颜后退", "顔后退"
    );

    // D&D 场景关键词
    private static final Set<String> DND_KEYWORDS = Set.of(
            "D&D", "DnD", "dnd", "龙与地下城", "跑团", "TRPG", "trpg",
            "d20", "d4", "d6", "d8", "d10", "d12", "d100",
            "dungeon", "dungeon master", "DM", "dm模式", "dm说",
            "地下城主", "城主", "KP", "剧本", "模组",
            "克苏鲁", "coc", "COC", "跑克",
            "龙枪", "被遗忘的国度", "剑与魔法", "费伦", "艾伯尔",
            "TRPG", "角色卡", "角色卡", "属性", "六维", "敏捷", "体质",
            "力量", "智力", "感知", "魅力", "先攻", "豁免", "暴击",
            "攻击", "防御", "护甲", "HP", "mp", "mp", "法术位",
            "九宫格", "战棋", "战报", "副本", "冒险",
            "史拉亡蟾", "眼魔", "夺心魔", "龙裔", "提夫林", "半精灵",
            "吟游诗人", "野蛮人", "牧师", "德鲁伊", "战士", "武僧",
            "游侠", "游荡者", "术士", "邪术师", "法师", "奇械师"
    );

    // 情感/角色扮演关键词
    private static final Set<String> EMOTIONAL_KEYWORDS = Set.of(
            "扮演", "角色扮演", "RP", "roleplay", "情感", "恋爱",
            "撒娇", "哄我", "抱抱", "亲亲", "想你", "喜欢", "爱我",
            "宝贝", "老婆", "老公", "女友", "男友", "男票", "女票",
            "约会", "调情", "暧昧", "甜言", "蜜语",
            "抱紧", "搂住", "牵手", "依偎", "撒娇",
            "吃醋", "生气了", "委屈", "难过", "开心",
            "疼爱", "宠我", "宠着", "呵护", "安慰",
            "恋人", "情侣", "对象", "另一半", "对象", "老公", "老公",
            "忠犬", "傲娇", "病娇", "暖男", "小奶狗", "小狼狗",
            "百合", "GL", "耽美", "BL", "腐女", "基情"
    );

    // 编译敏感词正则（用于匹配变体，扩充版 - 覆盖 Ehentai 分类词）
    private static final Pattern ADULT_PATTERN = Pattern.compile(
            ".*(色情|黄色|AV|成人|情色|性爱|性交|裸体|裸照|seGA|galgame|erogame|18\\+|18禁|r18|R18|sex|porn|erotic|nsfw|explicit|xxx|nude|naked|fuck|boobs|tits|pussy|dick|cock|blowjob|handjob|milf|incest|fetish|bondage|hardcore|pornhub|xvideos|xhamster|redtube|youporn|里番|肉番|黄油|拔作|成人片|av女优|无码|一部道|加勒比|中出|子宫|妊娠|孕|触手|催眠|洗脑|轮奸|强奸|巨乳|巨根|贫乳|美脚|美尻|精液|射精|自慰|高潮|潮吹|口交|肛交|丝袜|足交|足控|SM|BDSM|捆绑|调教|母乳|孕婦|陵辱|凌辱|人妻|熟女|萝莉|正太|伪娘|扶她| futa|futanari|latex|lactation|tentacles|gangbang|rape|百合|GL|耽美|BL|腐|同人|doujin|manga|eroge|visual novel|novel|JK|巨尻|肥满|筋肉|人妖|TS|性转|女仆|OL|nurse|空姐|教师|老师|警官|制服|婚纱|护士).*",
            Pattern.CASE_INSENSITIVE
    );

    public enum SceneType {
        ADULT("成人场景"),           // 18+ 内容
        EMOTIONAL("情感场景"),        // 情感/角色扮演
        DND("D&D场景"),             // D&D/跑团
        NORMAL("普通对话");          // 普通对话

        private final String description;

        SceneType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 检测消息场景类型
     */
    public SceneType detectScene(String message) {
        if (message == null || message.isBlank()) {
            return SceneType.NORMAL;
        }

        String lower = message.toLowerCase();

        // 1. 优先检测 18+ 内容（最高优先级）
        if (containsAdultContent(lower)) {
            log.debug("检测到成人场景");
            return SceneType.ADULT;
        }

        // 2. 检测情感/角色扮演场景
        if (containsEmotionalContent(lower)) {
            log.debug("检测到情感场景");
            return SceneType.EMOTIONAL;
        }

        // 3. 检测 D&D 场景
        if (containsDndContent(lower)) {
            log.debug("检测到D&D场景");
            return SceneType.DND;
        }

        return SceneType.NORMAL;
    }

    /**
     * 检测是否包含成人内容
     */
    private boolean containsAdultContent(String lower) {
        // 检查成人关键词
        for (String keyword : ADULT_KEYWORDS) {
            if (lower.contains(keyword.toLowerCase())) {
                return true;
            }
        }
        // 检查正则模式
        return ADULT_PATTERN.matcher(lower).matches();
    }

    /**
     * 检测是否包含情感/角色扮演内容
     */
    private boolean containsEmotionalContent(String lower) {
        for (String keyword : EMOTIONAL_KEYWORDS) {
            if (lower.contains(keyword.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 检测是否包含 D&D 内容
     */
    private boolean containsDndContent(String lower) {
        for (String keyword : DND_KEYWORDS) {
            if (lower.contains(keyword.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 根据场景获取推荐模型
     * 返回格式：{provider, model, reason}
     */
    public String getRecommendedProvider(SceneType scene) {
        return switch (scene) {
            case ADULT -> "ollama-adult";      // dolphin-mistral (本地)
            case EMOTIONAL -> "ollama-adult";  // dolphin-mistral (本地)
            case DND -> "ollama-dnd";          // hermes3 (本地)
            case NORMAL -> "qwen";             // 通义千问 (云端)
        };
    }

    /**
     * 获取场景描述
     */
    public String getSceneDescription(SceneType scene) {
        return switch (scene) {
            case ADULT -> "🌊 成人场景 - 使用 Dolphin-Mistral (本地无审查模型)";
            case EMOTIONAL -> "💕 情感场景 - 使用 Dolphin-Mistral (本地情感模型)";
            case DND -> "🎲 D&D场景 - 使用 Hermes-3 (本地D&D模型)";
            case NORMAL -> "💬 普通对话 - 使用通义千问 (云端)";
        };
    }
}

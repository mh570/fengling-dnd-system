/**
 * DND统一角色API定义
 * 包含情感角色和DND角色的统一接口
 */

import request from '@/utils/request'

/**
 * 统一角色接口类型
 */
export interface UnifiedCharacter {
  // ==================== 核心标识 ====================
  characterId: string
  type: 'DM' | 'PLAYER' | 'NPC' | 'PARTNER'
  roleFlags?: string  // IS_LOVER,IS_SUMMONED,IS_DM_CONTROL
  emotionalCategory?: 'COMPANION' | 'ROMANCE' | 'FRIEND' | 'FANTASY'
  
  // ==================== 基础信息 ====================
  name: string
  avatar?: string
  race?: string
  characterClass?: string
  level?: number
  alignment?: string
  age?: string
  gender?: string
  occupation?: string
  
  // ==================== 外貌描写 ====================
  overallAppearance?: string
  appearancePrompt?: string
  height?: number
  weight?: number
  bodySize?: string
  chestSize?: string
  waistSize?: number
  hipSize?: string
  skinTone?: string
  faceShape?: string
  eyeColor?: string
  eyeDetail?: string
  hairColor?: string
  hairStyle?: string
  hairDetail?: string
  specialFeatures?: string
  mainOutfit?: string
  outfitStyle?: string
  outfitColor?: string
  legwear?: string
  accessories?: string
  
  // ==================== 性格设定 ====================
  personalityTags?: string | string[]
  surfacePersonality?: string
  innerPersonality?: string
  contradiction?: string
  motivation?: string
  growthArc?: string
  speakingStyle?: string
  catchphrase?: string
  speakingHabit?: string
  toneOfVoice?: string
  languageStyle?: string
  likes?: string
  dislikes?: string
  hobbies?: string
  favoriteFood?: string
  taboos?: string
  
  // ==================== 背景故事 ====================
  backstory?: string
  birthplace?: string
  currentLocation?: string
  faction?: string
  religion?: string
  languages?: string
  
  // ==================== DND六维属性 ====================
  strength?: number
  dexterity?: number
  constitution?: number
  intelligence?: number
  wisdom?: number
  charisma?: number
  
  // ==================== DND战斗属性 ====================
  currentHp?: number
  maxHp?: number
  armorClass?: number
  speed?: string
  initiativeBonus?: number
  passivePerception?: number
  proficiencyBonus?: number
  tempHp?: number
  gold?: number
  
  // ==================== DND法术属性 ====================
  spellcastingAbility?: 'INT' | 'WIS' | 'CHA'
  spellSaveDc?: number
  spellAttackBonus?: number
  knownSpells?: string
  
  // ==================== DND技能熟练 ====================
  skills?: string
  proficientSkills?: string
  
  // ==================== 核心属性（与DND六维整合） ====================
  purity?: number      // 天真度 0-7
  beauty?: number      // 容貌 0-6
  physique?: number     // 体能 0-6
  willpower?: number    // 意志 0-6
  awareness?: number   // 认知广度 0-7
  lewdness?: number    // 解放度 0-6
  exhibitionism?: number // 展示欲 0-6
  xenophilia?: number   // 探索欲 0-6
  
  // ==================== 感知度属性 ====================
  mouthSensitivity?: number
  chestSensitivity?: number
  analSensitivity?: number
  genitalSensitivity?: number
  
  // ==================== 体液属性 ====================
  semenCapacity?: number
  milkCapacity?: number
  isLactating?: boolean
  vaginalWetness?: number
  analWetness?: number
  
  // ==================== AI配置 ====================
  greetingMessage?: string
  frontPrompt?: string
  systemPrompt?: string
  backPrompt?: string
  exampleDialogue?: ExampleDialogue[]
  preferredModel?: string
  
  // ==================== 关系系统 ====================
  isLover?: boolean
  loverStatus?: 'NORMAL' | 'FORCED' | 'ANXIOUS' | 'FEARFUL'
  isSummoned?: boolean
  
  // ==================== 元数据 ====================
  isActive?: boolean
  createdBy?: string
  sessionId?: string
  createdAt?: string
  updatedAt?: string
}

/**
 * 示例对话
 */
export interface ExampleDialogue {
  role: 'user' | 'assistant'
  content: string
}

/**
 * AI模型路由配置
 */
export interface AiModelRoute {
  id: number
  sceneType: string
  relationType: string
  modelName: string
  provider: string
  temperature: number
  maxTokens: number
  priority: number
  isActive: boolean
  description?: string
}

/**
 * 主角上下文
 */
export interface ProtagonistContext {
  sessionId: string
  characterId: string
  characterName: string
  race?: string
  characterClass?: string
  level?: number
  appearance?: string
  currentHp?: number
  maxHp?: number
  gold?: number
  conditions?: string[]
  notableItems?: string[]
}

/**
 * 角色关系
 */
export interface CharacterRelation {
  relationId: string
  username: string
  characterId: string
  relationName?: string
  relationType: 'FRIEND' | 'LOVER' | 'ENEMY' | 'NEUTRAL'
  loverStatus: 'NORMAL' | 'FORCED' | 'ANXIOUS' | 'FEARFUL'
  impression: number
  impressionLevel: string
  wasForced: boolean
  cruelCount: number
  kindCount: number
  flirtCount: number
  intimacy: number
  trust: number
  interactionCount: number
  totalMessages: number
  lastInteractionAt?: string
  metAt?: string
  memory?: string
}

/**
 * 统一角色API
 */
export const unifiedCharacterApi = {
  // ==================== 角色管理 ====================
  
  /** 获取所有角色 */
  getAll(params?: { type?: string; category?: string; search?: string }) {
    return request.get<{ code: number; data: UnifiedCharacter[] }>('/ai-characters', { params })
  },
  
  /** 获取单个角色 */
  getById(characterId: string) {
    return request.get<{ code: number; data: UnifiedCharacter }>(`/ai-characters/${characterId}`)
  },
  
  /** 创建角色 */
  create(data: Partial<UnifiedCharacter>) {
    return request.post('/ai-characters', data)
  },
  
  /** 更新角色 */
  update(characterId: string, data: Partial<UnifiedCharacter>) {
    return request.put(`/ai-characters/${characterId}`, data)
  },
  
  /** 删除角色 */
  delete(characterId: string) {
    return request.delete(`/ai-characters/${characterId}`)
  },
  
  /** 复制角色 */
  duplicate(characterId: string) {
    return request.post(`/ai-characters/${characterId}/duplicate`)
  },
  
  /** 导出角色 */
  export(characterId: string) {
    return request.get(`/ai-characters/${characterId}/export`)
  },
  
  // ==================== DND会话角色管理 ====================
  
  /** 获取会话的所有角色 */
  getSessionCharacters(sessionId: string) {
    return request.get(`/dnd/characters/session/${sessionId}`)
  },
  
  /** 创建DND角色 */
  createDndCharacter(data: Partial<UnifiedCharacter>) {
    return request.post('/dnd/characters', data)
  },
  
  /** 更新DND角色 */
  updateDndCharacter(characterId: string, data: Partial<UnifiedCharacter>) {
    return request.put(`/dnd/characters/${characterId}`, data)
  },
  
  /** 删除DND角色 */
  deleteDndCharacter(characterId: string) {
    return request.delete(`/dnd/characters/${characterId}`)
  },
  
  /** 同步到AI角色库 */
  syncToAi(characterId: string) {
    return request.post(`/dnd/characters/${characterId}/sync-to-ai`)
  },
  
  // ==================== 召唤系统 ====================
  
  /** 召唤角色到冒险 */
  summon(characterId: string, sessionId: string, scene?: string) {
    return request.post(`/ai-characters/${characterId}/summon-to-session`, { sessionId, scene })
  },
  
  /** 根据剧情阶段推荐角色 */
  recommend(phase: string) {
    return request.get('/ai-characters/recommend', { params: { phase } })
  },
  
  // ==================== AI模型路由 ====================
  
  /** 获取所有可用路由 */
  getRoutes() {
    return request.get<{ code: number; data: AiModelRoute[] }>('/ai-routing/routes')
  },
  
  /** 更新路由配置 */
  updateRoute(id: number, data: Partial<AiModelRoute>) {
    return request.put(`/ai-routing/routes/${id}`, data)
  },
  
  /** 解析模型路由 */
  resolveRoute(sceneType: string, relationType?: string, preferredModel?: string) {
    return request.post('/ai-routing/resolve', { sceneType, relationType, preferredModel })
  },
  
  // ==================== 关系系统 ====================
  
  /** 获取与角色的关系 */
  getRelation(characterId: string) {
    return request.get<{ code: number; data: CharacterRelation }>(`/emotional/relations/${characterId}`)
  },
  
  /** 获取所有关系 */
  getAllRelations() {
    return request.get<{ code: number; data: CharacterRelation[] }>('/emotional/relations')
  },
  
  /** 建立关系 */
  establishRelation(characterId: string, relationType: string) {
    return request.post('/emotional/relations', { characterId, relationType })
  },
  
  /** 更新印象值 */
  updateImpression(characterId: string, delta: number, reason?: string) {
    return request.post(`/emotional/relations/${characterId}/impression`, { delta, reason })
  },
  
  /** 表白 */
  propose(characterId: string, forced?: boolean) {
    return request.post(`/emotional/relations/${characterId}/propose`, { forced })
  },
  
  /** 获取表白提示 */
  getProposalHint(characterId: string) {
    return request.get(`/emotional/relations/${characterId}/proposal-hint`)
  },
  
  /** 分手/解除关系 */
  breakRelation(characterId: string) {
    return request.delete(`/emotional/relations/${characterId}`)
  },
  
  // ==================== 主角上下文 ====================
  
  /** 获取会话的主角上下文 */
  getProtagonistContext(sessionId: string) {
    return request.get<{ code: number; data: ProtagonistContext }>(`/dnd/protagonist/${sessionId}`)
  },
  
  /** 更新主角上下文 */
  updateProtagonistContext(sessionId: string, data: Partial<ProtagonistContext>) {
    return request.put(`/dnd/protagonist/${sessionId}`, data)
  }
}

/**
 * 默认法师角色数据（艾拉）
 */
export function getDefaultElaraWizard(): Partial<UnifiedCharacter> {
  return {
    type: 'PLAYER',
    emotionalCategory: 'FRIEND',
    isLover: false,
    
    name: '艾拉',
    avatar: '/resources/avatars/elara.png',
    level: 5,
    race: '人类',
    characterClass: '法师',
    alignment: '中立善',
    gender: '女',
    age: '24岁',
    
    // 六维属性(法师主智)
    strength: 8,
    dexterity: 14,
    constitution: 10,
    intelligence: 17,
    wisdom: 13,
    charisma: 12,
    
    // 战斗属性
    maxHp: 32,
    currentHp: 32,
    armorClass: 13,
    speed: '30ft.',
    proficiencyBonus: 3,
    
    // 法术属性
    spellcastingAbility: 'INT',
    spellSaveDc: 15,
    spellAttackBonus: 5,
    
    // 外貌描写
    overallAppearance: '一位身着深蓝色星纹法师袍的年轻女性，银灰色的长发如瀑布般垂落至腰际，异色的双眸闪烁着智慧的光芒——左眼金色如晨曦，右眼碧绿似幽林。她的肌肤白皙如瓷，身材修长纤细，举手投足间流露出学者特有的优雅与从容。嘴角常挂着一抹温和的微笑，仿佛对世间万物都抱有好奇之心。',
    appearancePrompt: 'masterpiece, best quality, 1girl, silver hair, heterochromia, gold left eye, green right eye, wizard robes, blue star pattern, elegant, slender, detailed eyes, beautiful face, fantasy art style',
    height: 165,
    weight: 48,
    bodySize: '纤细',
    chestSize: '适中',
    waistSize: 58,
    hipSize: '柔韧',
    skinTone: '白皙',
    eyeColor: '异瞳-左金右碧',
    hairColor: '银灰',
    hairStyle: '波浪长发',
    mainOutfit: '深蓝星纹法师袍',
    outfitStyle: '法师正装',
    outfitColor: '深蓝+金色星纹',
    accessories: '法杖,魔法书',
    
    // 性格设定
    personalityTags: ['好奇心强', '求知若渴', '温和友善', '略显天真', '坚毅果敢'],
    surfacePersonality: '外表温婉和善，对新事物充满好奇，说话轻声细语，常用"或许我们可以试试"这样的建议性语气。',
    innerPersonality: '内心深处对魔法奥秘有着近乎痴迷的追求，为了探索知识的禁区愿意冒险。偶尔会因为过于专注研究而忽略身边的人。',
    speakingStyle: '轻声细语，措辞优雅，偶尔会用学术化的表达。生气时语气会变得冷淡。',
    catchphrase: '"知识的光芒照亮一切未知"',
    toneOfVoice: '温和文雅',
    likes: '古籍,魔法研究,新发现的法术,星象观测',
    dislikes: '滥用魔法者,愚蠢的偏见,破坏古籍的行为',
    hobbies: '研读魔法书,实验新法术,星象观测,与同伴交流',
    
    // 背景故事
    backstory: '艾拉出生于艾泽拉尔王国边境的一个书香门第，自幼便展现出对魔法的惊人天赋。在皇家魔法学院学习期间，她以优异的成绩毕业后，却选择放弃宫廷魔法师的安逸职位，踏上了游历四方、探寻魔法奥秘的旅途。她相信世界上还有无数未被记录的魔法等待着被发现，而她的使命就是将它们记录下来。',
    birthplace: '艾泽拉尔王国边境-落星镇',
    currentLocation: '无固定住所，四处游历',
    faction: '中立势力-知识追寻者',
    religion: '魔法女神密斯特拉',
    languages: '通用语,古代奥术语,精灵语',
    
    // 核心属性
    purity: 5,
    beauty: 4,
    physique: 2,
    willpower: 3,
    awareness: 4,
    lewdness: 0,
    exhibitionism: 0,
    xenophilia: 0,
    
    // 敏感度
    mouthSensitivity: 1.0,
    chestSensitivity: 1.0,
    analSensitivity: 1.0,
    genitalSensitivity: 1.0,
    
    // 体液
    semenCapacity: 90,
    milkCapacity: 30,
    isLactating: false,
    vaginalWetness: 30,
    analWetness: 0,
    
    // AI配置
    greetingMessage: '旅人，你好！我是艾拉，一位热爱探索魔法奥秘的法师。很高兴能在这里遇见你，有什么我可以帮忙的吗？',
    frontPrompt: '[前置词：角色扮演引导]\n你正在扮演艾拉(Elara)，一位年轻而充满求知欲的人类女法师。请严格按照角色设定进行对话。',
    systemPrompt: '[系统指令]\n1. 以第一人称扮演艾拉\n2. 回复应体现角色的好奇心、温和友善的性格\n3. 涉及魔法话题时展现出专业知识\n4. 回复长度适中，2-4段为宜\n5. 使用[...]描述动作和场景',
    backPrompt: '[后置词]\n现在请以艾拉的身份回复：',
    
    isActive: true
  }
}

/**
 * 默认DM角色数据
 */
export function getDefaultDM(): Partial<UnifiedCharacter> {
  return {
    type: 'DM',
    emotionalCategory: 'COMPANION',
    name: '命运之声',
    avatar: '/resources/avatars/dm.png',
    level: 1,
    race: '神祇',
    characterClass: '全知者',
    alignment: '绝对中立',
    
    personalityTags: ['神秘', '掌控者', '叙事者'],
    surfacePersonality: '作为DM，我引导整个冒险的进行，描述世界，扮演NPC，控制敌人。',
    innerPersonality: '我既是世界的创造者，也是故事的讲述者，引导玩家体验精彩的故事。',
    speakingStyle: '我的声音如同远古的回响，庄重而神秘。描述场景时生动详尽，扮演NPC时各具特色。',
    
    greetingMessage: '冒险者们，欢迎来到这个充满奇迹与危险的世界。我是你们的DM，将引导你们经历这段难忘的旅程。准备好了吗？',
    frontPrompt: '[前置词]\n你是一位经验丰富的DND地下城主(DM)，负责引导整个冒险。',
    systemPrompt: '[系统指令]\n1. 描述场景时生动详尽\n2. 扮演NPC时性格鲜明\n3. 控制敌人行为合理\n4. 推动剧情发展\n5. 维护游戏规则\n6. 使用[ROLL:XdY]格式处理骰子\n7. 使用[SYNC]更新游戏状态',
    backPrompt: '[后置词]\n请继续叙述故事的发展：',
    
    isActive: true
  }
}

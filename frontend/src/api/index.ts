import request from '@/utils/request'

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResponse {
  token: string
  username: string
  expiresAt: number
}

export const authApi = {
  login(data: LoginRequest) {
    return request.post<{ code: number; message: string; data: LoginResponse }>('/auth/login', data)
  },
  verify() {
    return request.get<{ code: number; message: string; data: string }>('/auth/verify')
  }
}

export const systemApi = {
  getSystemInfo() {
    return request.get('/system/info')
  },
  getCpuHistory(limit?: number) {
    return request.get('/system/cpu-history', { params: { limit } })
  },
  getProcesses(params?: { sortBy?: string; keyword?: string }) {
    return request.get('/system/processes', { params })
  },
  killProcess(pid: number) {
    return request.delete(`/system/processes/${pid}`)
  }
}

export const terminalApi = {
  verifyKey(key: string) {
    return request.post('/terminal/verify-key', { key })
  },
  executeCommand(command: string, key: string) {
    return request.post('/terminal/execute', { command, key })
  },
  createSession() {
    return request.post('/terminal/session')
  },
  executeInSession(sessionId: string, command: string) {
    return request.post(`/terminal/session/${sessionId}/execute`, { command })
  },
  closeSession(sessionId: string) {
    return request.delete(`/terminal/session/${sessionId}`)
  }
}

export const mysqlApi = {
  testConnection(config: { host: string; port: number; username: string; password: string; database?: string }) {
    return request.post('/mysql/test-connection', config)
  },
  getDatabases(config: { host: string; port: number; username: string; password: string }) {
    return request.post('/mysql/databases', config)
  },
  getTables(config: { host: string; port: number; username: string; password: string; database: string }) {
    return request.post('/mysql/tables', { ...config, database })
  },
  getTableData(config: { host: string; port: number; username: string; password: string; database: string; table: string; page?: number; pageSize?: number }) {
    return request.post('/mysql/table-data', config)
  },
  executeSql(config: { host: string; port: number; username: string; password: string; database: string; sql: string }) {
    return request.post('/mysql/execute-sql', config)
  }
}

export interface MusicSearchResult {
  hash: string
  albumId: string
  name: string
  artist: string
  album: string
  duration: number
  hash320: string
  hash128: string
  sqhash: string
}

// 音乐文件夹类型
export interface MusicFolder {
  id?: number
  folderId: string
  name: string
  type: 'DEFAULT' | 'LOCAL' | 'DND'
  parentId?: string
  sortOrder: number
  createdAt?: string
  updatedAt?: string
}

// 音乐曲目类型
export interface MusicTrack {
  id?: number
  trackId: string
  name: string
  artist?: string
  url: string
  duration: number
  folderId: string
  source: 'ONLINE' | 'LOCAL'
  onlineHash?: string
  sortOrder: number
  createdAt?: string
  updatedAt?: string
}

export const musicApi = {
  getVipInfo() {
    return request.get<{ code: number; data: { isVip: boolean; vipType: number; vipExpireTime: string } }>('/music/vip/info')
  },

  // 在线搜索
  search(keyword: string, page?: number, pageSize?: number) {
    return request.get<{ code: number; message: string; data: MusicSearchResult[] }>('/music/search', {
      params: { keyword, page: page || 1, pageSize: pageSize || 20 }
    })
  },
  getPlayUrl(hash: string, albumId?: string) {
    return request.get<{ code: number; message: string; data: { url: string; name: string } }>(`/music/url/${hash}`, {
      params: albumId ? { albumId } : {}
    })
  },
  getFolders() {
    return request.get<{ code: number; data: MusicFolder[] }>('/music/folders')
  },
  getFolder(folderId: string) {
    return request.get<{ code: number; data: MusicFolder }>(`/music/folders/${folderId}`)
  },
  createFolder(data: { name: string; type?: string; parentId?: string }) {
    return request.post<{ code: number; data: MusicFolder }>('/music/folders', data)
  },
  updateFolder(folderId: string, name: string) {
    return request.put<{ code: number; data: MusicFolder }>(`/music/folders/${folderId}`, { name })
  },
  deleteFolder(folderId: string) {
    return request.delete<{ code: number }>(`/music/folders/${folderId}`)
  },

  // 曲目管理
  getTracks() {
    return request.get<{ code: number; data: MusicTrack[] }>('/music/tracks')
  },
  getTracksByFolder(folderId: string) {
    return request.get<{ code: number; data: MusicTrack[] }>(`/music/tracks/folder/${folderId}`)
  },
  getTrack(trackId: string) {
    return request.get<{ code: number; data: MusicTrack }>(`/music/tracks/${trackId}`)
  },
  addTrack(data: { name: string; artist?: string; url: string; folderId?: string; source?: string; onlineHash?: string; duration?: number }) {
    return request.post<{ code: number; data: MusicTrack }>('/music/tracks', data)
  },
  updateTrack(trackId: string, data: { name?: string; artist?: string; folderId?: string }) {
    return request.put<{ code: number; data: MusicTrack }>(`/music/tracks/${trackId}`, data)
  },
  moveTrack(trackId: string, folderId: string) {
    return request.put<{ code: number; data: MusicTrack }>(`/music/tracks/${trackId}/move`, { folderId })
  },
  deleteTrack(trackId: string) {
    return request.delete<{ code: number }>(`/music/tracks/${trackId}`)
  },
  addOnlineTrack(data: { name: string; artist: string; url: string; folderId: string; hash: string; duration: number }) {
    return request.post<{ code: number; data: MusicTrack }>('/music/tracks/from-online', data)
  },

  // 酷狗登录（手机号+验证码）
  sendVerifyCode(mobile: string) {
    return request.get<{ code: number; data: any }>('/music/login/sendcode', { params: { mobile } })
  },
  loginWithCode(mobile: string, code: string) {
    return request.get<{ code: number; data: any }>('/music/login/verifycode', { params: { mobile, code } })
  },
  getLoginStatus() {
    return request.get<{ code: number; data: any }>('/music/login/status')
  },
  uploadMusicFile(file: File, folderId: string) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('folderId', folderId)
    return request.post<{ code: number; data: { url: string; name: string } }>('/music/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  getPlayUrlMulti(hash320?: string, hash128?: string, sqhash?: string, albumId?: string) {
    return request.get<{ code: number; data: { url: string; name: string } }>('/music/url-multi', {
      params: { hash320, hash128, sqhash, albumId }
    })
  }
}

// ========== 文件上传 API ==========
export const fileApi = {
  uploadImage(file: File) {
    const formData = new FormData()
    formData.append('file', file)
    return request.post<{ code: number; data: { url: string; name: string }; message: string }>('/file/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}

export interface SysLogEntry {
  id?: number
  level: string
  module: string
  message: string
  detail?: string
  timestamp: string
}

export const logApi = {
  /** 前端提交日志到后端 */
  addLog(level: string, module: string, message: string, detail?: string) {
    return request.post('/logs', { level, module, message, detail })
  },
  /** 获取最近日志 */
  getRecent() {
    return request.get<{ code: number; data: SysLogEntry[] }>('/logs/recent')
  },
  /** 分页查询日志 */
  getLogs(page: number, size: number, level?: string, module?: string) {
    return request.get('/logs', { params: { page, size, level, module } })
  },
  /** 清空日志 */
  clearLogs() {
    return request.delete('/logs')
  }
}

export const dndApi = {
  // ==================== 会话管理 ====================
  /** 获取冒险列表 */
  getSessions() {
    return request.get('/dnd/sessions')
  },
  /** 创建冒险 */
  createSession(data: { title: string; dmCharacterId: string; playerCharacterId?: string; worldSetting?: string }) {
    return request.post('/dnd/sessions', data)
  },
  /** 删除冒险 */
  deleteSession(sessionId: string) {
    return request.delete(`/dnd/sessions/${sessionId}`)
  },
  /** 获取会话消息 */
  getSessionMessages(sessionId: string) {
    return request.get(`/dnd/sessions/${sessionId}/messages`)
  },

  // ==================== 角色管理 ====================
  /** 获取角色列表 */
  getCharacters() {
    return request.get('/dnd/characters')
  },
  /** 创建角色 */
  createCharacter(data: any) {
    return request.post('/dnd/characters', data)
  },
  /** 更新角色 */
  updateCharacter(characterId: string, data: any) {
    return request.put(`/dnd/characters/${characterId}`, data)
  },
  /** 删除角色 */
  deleteCharacter(characterId: string) {
    return request.delete(`/dnd/characters/${characterId}`)
  },

  // ==================== 地图管理 ====================
  /** 获取会话的所有地图 */
  getMaps(sessionId: string) {
    return request.get(`/dnd/maps/session/${sessionId}`)
  },
  /** 创建地图 */
  createMap(data: { sessionId: string; name: string; imageUrl: string; width: number; height: number; gridSize: number }) {
    return request.post('/dnd/maps', data)
  },
  /** 删除地图 */
  deleteMap(mapId: string) {
    return request.delete(`/dnd/maps/${mapId}`)
  },
  /** 设置激活地图 */
  activateMap(mapId: string) {
    return request.put(`/dnd/maps/${mapId}/activate`)
  },
  /** AI生成地图 */
  generateMap(sessionId: string, prompt: string) {
    return request.post('/dnd/maps/generate', { sessionId, prompt })
  },

  // ==================== Token管理 ====================
  /** 获取地图的所有Token */
  getTokens(mapId: string) {
    return request.get(`/dnd/tokens/map/${mapId}`)
  },
  /** 创建Token */
  createToken(data: any) {
    return request.post('/dnd/tokens', data)
  },
  /** 更新Token */
  updateToken(tokenId: string, data: any) {
    return request.put(`/dnd/tokens/${tokenId}`, data)
  },
  /** 删除Token */
  deleteToken(tokenId: string) {
    return request.delete(`/dnd/tokens/${tokenId}`)
  },

  // ==================== 骰子系统 ====================
  /** 投掷骰子 */
  roll(data: { sessionId: string; characterId?: string; characterName?: string; expression: string; rollType?: string; dndAction?: string }) {
    return request.post('/dnd/roll', data)
  },
  /** 获取投掷历史 */
  getRollHistory(sessionId: string) {
    return request.get(`/dnd/rolls/${sessionId}`)
  },
  /** 批量投掷 */
  batchRoll(data: { sessionId: string; characterId?: string; characterName?: string; expressions: string[]; rollType?: string; dndAction?: string }) {
    return request.post('/dnd/roll/batch', data)
  },

  // ==================== 条件状态系统 ====================
  /** 添加状态效果 */
  addCondition(data: {
    sessionId: string
    characterId: string
    characterName: string
    conditionType: string
    sourceName?: string
    sourceCharacterId?: string
    durationRounds?: number
    level?: number
    description?: string
  }) {
    return request.post('/dnd/conditions', data)
  },
  /** 移除状态效果 */
  removeCondition(data: { sessionId: string; characterId: string; conditionType: string }) {
    return request.delete('/dnd/conditions', { data })
  },
  /** 获取角色状态列表 */
  getCharacterConditions(sessionId: string, characterId: string) {
    return request.get(`/dnd/conditions/${sessionId}/${characterId}`)
  },
  /** 获取会话所有状态 */
  getSessionConditions(sessionId: string) {
    return request.get(`/dnd/conditions/${sessionId}`)
  },
  /** 获取状态效果影响 */
  getConditionEffects(sessionId: string, characterId: string) {
    return request.get(`/dnd/conditions/${sessionId}/${characterId}/effects`)
  },
  /** 清除角色所有状态 */
  clearAllConditions(sessionId: string, characterId: string) {
    return request.delete(`/dnd/conditions/${sessionId}/${characterId}/all`)
  },

  // ==================== 战斗流程系统 ====================
  /** 开始战斗 */
  startCombat(data: { sessionId: string; combatName?: string; participantIds?: string[]; combatType?: string; description?: string }) {
    return request.post('/dnd/combat/start', data)
  },
  /** 获取当前战斗 */
  getActiveCombat(sessionId: string) {
    return request.get(`/dnd/combat/${sessionId}`)
  },
  /** 下一回合 */
  nextTurn(sessionId: string) {
    return request.post(`/dnd/combat/${sessionId}/next-turn`)
  },
  /** 跳过当前回合 */
  skipTurn(sessionId: string) {
    return request.post(`/dnd/combat/${sessionId}/skip-turn`)
  },
  /** 更新HP（伤害） */
  updateHp(sessionId: string, data: { characterId: string; hpChange: number }) {
    return request.post(`/dnd/combat/${sessionId}/hp`, data)
  },
  /** 治疗角色 */
  healCharacter(sessionId: string, data: { characterId: string; healing: number }) {
    return request.post(`/dnd/combat/${sessionId}/heal`, data)
  },
  /** 标记角色被击败 */
  defeatCharacter(sessionId: string, data: { characterId: string }) {
    return request.post(`/dnd/combat/${sessionId}/defeat`, data)
  },
  /** 暂停战斗 */
  pauseCombat(sessionId: string) {
    return request.post(`/dnd/combat/${sessionId}/pause`)
  },
  /** 继续战斗 */
  resumeCombat(sessionId: string) {
    return request.post(`/dnd/combat/${sessionId}/resume`)
  },
  /** 结束战斗 */
  endCombat(sessionId: string) {
    return request.post(`/dnd/combat/${sessionId}/end`)
  },
  /** 添加战斗参与者 */
  addCombatParticipant(sessionId: string, data: { characterId: string }) {
    return request.post(`/dnd/combat/${sessionId}/add-participant`, data)
  },
  /** 获取战斗统计 */
  getCombatStats(sessionId: string) {
    return request.get(`/dnd/combat/${sessionId}/stats`)
  },

  // ==================== AI 感知游戏状态 ====================
  /** 获取 AI 感知的游戏状态快照 */
  getGameState(sessionId: string) {
    return request.get(`/dnd/game-state/${sessionId}`)
  },

  // ==================== 物品系统 ====================
  /** 获取所有物品 */
  getAllItems() {
    return request.get('/dnd/items')
  },
  /** 按类型获取物品 */
  getItemsByType(type: string) {
    return request.get(`/dnd/items/type/${type}`)
  },
  /** 搜索物品 */
  searchItems(keyword: string) {
    return request.get('/dnd/items/search', { params: { keyword } })
  },
  /** 获取物品详情 */
  getItem(itemId: string) {
    return request.get(`/dnd/items/${itemId}`)
  },
  /** 获取角色背包 */
  getBackpack(characterId: string) {
    return request.get(`/dnd/backpack/${characterId}`)
  },
  /** 获取角色装备 */
  getEquippedItems(characterId: string) {
    return request.get(`/dnd/backpack/${characterId}/equipped`)
  },
  /** 添加物品到背包 */
  addToBackpack(characterId: string, itemId: string, quantity: number) {
    return request.post(`/dnd/backpack/${characterId}/items`, { itemId, quantity })
  },
  /** 从背包移除物品 */
  removeFromBackpack(characterId: string, itemId: string, quantity?: number) {
    return request.delete(`/dnd/backpack/${characterId}/items/${itemId}`, { params: { quantity } })
  },
  /** 装备物品 */
  equipItem(characterId: string, itemId: string, slot?: string) {
    return request.post(`/dnd/backpack/${characterId}/equip/${itemId}`, { slot })
  },
  /** 卸下装备 */
  unequipItem(characterId: string, itemId: string) {
    return request.post(`/dnd/backpack/${characterId}/unequip/${itemId}`)
  },
  /** 同调物品 */
  attuneItem(characterId: string, itemId: string) {
    return request.post(`/dnd/backpack/${characterId}/attune/${itemId}`)
  },
  /** 计算负重 */
  getEncumbrance(characterId: string) {
    return request.get(`/dnd/backpack/${characterId}/encumbrance`)
  },

  // ==================== 游戏时间系统 ====================
  /** 获取游戏时间 */
  getGameTime(sessionId: string) {
    return request.get<{
      code: number
      data: {
        year: number
        month: number
        day: number
        hour: number
        minute: number
        second: number
        timePeriod: string
        timePeriodChinese: string
        formattedTime: string
        isNightTime: boolean
      }
    }>(`/dnd/game-time/${sessionId}`)
  },
  /** 推进游戏时间 */
  advanceGameTime(sessionId: string, minutes: number) {
    return request.post(`/dnd/game-time/${sessionId}/advance`, { minutes })
  }
}

// ==================== AI角色管理 ====================
export interface ExampleDialogue {
  role: 'user' | 'assistant'
  content: string
}

export interface AiCharacter {
  // 基础信息
  characterId: string
  name: string
  avatar?: string
  source?: 'PRESET' | 'USER'
  roleType?: 'PARTNER' | 'DM' | 'PLAYER' | 'ENEMY' | 'NEUTRAL'
  characterType?: 'PARTNER' | 'ENEMY' | 'NEUTRAL' // 兼容旧字段
  emotionalCategory?: 'COMPANION' | 'ROMANCE' | 'FRIEND' | 'FANTASY'
  isLover?: boolean
  isActive?: boolean
  createdBy?: string

  // 个人信息
  age?: string
  gender?: string
  occupation?: string

  // 外貌描写
  overallAppearance?: string
  appearancePrompt?: string
  appearance?: string // 兼容旧字段
  bodySize?: string
  height?: number
  weight?: number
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
  specialFeatures?: string[]
  mainOutfit?: string
  outfitStyle?: string
  outfitColor?: string
  legwear?: string
  accessories?: string

  // 性格设定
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

  // 背景设定
  background?: string
  backstory?: string
  birthplace?: string
  currentLocation?: string
  faction?: string
  religion?: string
  languages?: string

  // DND设定
  race?: string
  characterClass?: string
  level?: number
  alignment?: string
  experience?: number
  // 六维属性
  strength?: number
  dexterity?: number
  constitution?: number
  intelligence?: number
  wisdom?: number
  charisma?: number
  // 战斗属性
  maxHp?: number
  currentHp?: number
  armorClass?: number
  speed?: string
  initiativeBonus?: number
  proficiencyBonus?: number
  passivePerception?: number
  // 法术属性
  spellcastingAbility?: 'INT' | 'WIS' | 'CHA'
  spellSaveDc?: number
  spellAttackBonus?: number
  knownSpells?: string
  // 其他
  skills?: string
  abilities?: string
  equipment?: string

  // AI Prompt设定
  frontPrompt?: string
  systemPrompt?: string
  backPrompt?: string
  greetingMessage?: string
  exampleDialogue?: ExampleDialogue[]

  // 核心属性（与DND六维整合）
  appearance?: number       // 外貌 0-10 → 影响魅力
  purity?: number           // 天真度 0-7 → 影响意志检定
  awareness?: number       // 认知广度 0-7 → 影响洞察/感知
  lewdness?: number        // 解放度 0-6 → 影响社交主动性
  exhibitionism?: number   // 展示欲 0-6 → 影响表演检定
  xenophilia?: number      // 探索欲 0-6 → 影响知识检定

  // 敏感度属性
  mouthSensitivity?: number
  chestSensitivity?: number
  analSensitivity?: number
  genitalSensitivity?: number

  // 体液属性
  semenCapacity?: number
  milkCapacity?: number
  isLactating?: boolean
  vaginalWetness?: number
  analWetness?: number
}

export const aiCharacterApi = {
  /** 获取所有角色 */
  getAll(params?: { type?: string; category?: string; search?: string }) {
    return request.get<{ code: number; data: AiCharacter[] }>('/ai-characters', { params })
  },
  /** 获取单个角色 */
  getById(id: string) {
    return request.get<{ code: number; data: AiCharacter }>(`/ai-characters/${id}`)
  },
  /** 获取角色技能 */
  getAbilities(id: string) {
    return request.get(`/ai-characters/${id}/abilities`)
  },
  /** 创建角色 */
  create(data: Partial<AiCharacter>) {
    return request.post('/ai-characters', data)
  },
  /** 更新角色 */
  update(id: string, data: Partial<AiCharacter>) {
    return request.put(`/ai-characters/${id}`, data)
  },
  /** 删除角色 */
  delete(id: string) {
    return request.delete(`/ai-characters/${id}`)
  },
  /** 召唤角色 - 生成召唤提示词 */
  summon(id: string, scene?: string) {
    return request.post(`/ai-characters/${id}/summon`, { scene })
  },
  /** 召唤角色到DND冒险会话（方案B） */
  summonToSession(id: string, sessionId: string, scene?: string) {
    return request.post(`/ai-characters/${id}/summon-to-session`, { sessionId, scene })
  },
  /** 根据剧情阶段推荐角色 */
  recommend(phase: string) {
    return request.get('/ai-characters/recommend', { params: { phase } })
  },
  /** 将AI角色同步到所有召唤的DND角色 */
  syncToDnd(id: string) {
    return request.post(`/ai-characters/${id}/sync-to-dnd`)
  }
}

// ==================== D&D 规则 API ====================

export interface DndSkill { id: string; name: string; chineseName: string; ability: string; abilityChinese: string }
export interface DndRace { id: string; name: string; chineseName: string; abilityIncrease: { ability: string; increase: number }[] }
export interface DndClass { id: string; name: string; chineseName: string; hitDie: string; primaryAbility: string; savingThrows: string[]; skillChoices: number; availableSkills: string[] }
export interface DndSpell { id: string; name: string; chineseName: string; level: number; levelText: string; school: string; schoolChinese: string; castingTime: string; range: string; components: string; duration: string; description: string; concentration: boolean; classes: string[]; higherLevel?: string }
export interface DndAbility { id: string; name: string; chineseName: string; abbreviation: string }
export interface DndSpellSchool { id: string; englishName: string; chineseName: string }

export const dndRulesApi = {
  getSkills() { return request.get<DndSkill[]>('/dnd-rules/skills') },
  getRaces() { return request.get<DndRace[]>('/dnd-rules/races') },
  getClasses() { return request.get<DndClass[]>('/dnd-rules/classes') },
  getAllSpells() { return request.get<DndSpell[]>('/dnd-rules/spells') },
  getSpellsForClass(className: string) { return request.get<DndSpell[]>(`/dnd-rules/spells/${className}`) },
  getAbilities() { return request.get<DndAbility[]>('/dnd-rules/abilities') },
  getModifier(score: number) { return request.get(`/dnd-rules/modifier/${score}`) },
  getProficiencyBonus(level: number) { return request.get(`/dnd-rules/proficiency/${level}`) },
  getSpellSchools() { return request.get<DndSpellSchool[]>('/dnd-rules/spell-schools') },
  getCalcStats(characterId: string) { return request.get(`/dnd-rules/calc-stats/${characterId}`) },
  getSpellSlots(className: string, level: number) { return request.get('/dnd-rules/spell-slots', { params: { className, level } }) },
  getSpellcastingClasses() { return request.get<string[]>('/dnd-rules/spellcasting-classes') },
  parseEquipEffect(desc: string) { return request.get('/dnd-rules/parse-equip', { params: { desc } }) }
}

// ==================== 情感角色 API ====================

export interface EmotionalCharacter {
  characterId: string
  name: string
  avatar?: string
  source?: 'PRESET' | 'USER'
  category?: 'COMPANION' | 'ROMANCE' | 'FRIEND' | 'FANTASY'
  appearance?: string
  personality?: string
  speakingStyle?: string
  hobbies?: string
  likes?: string
  dislikes?: string
  background?: string
  scenario?: string
  systemPrompt?: string
  greetingMessage?: string
  age?: string
  occupation?: string
  tags?: string
  isActive?: boolean
  isPublic?: boolean
  usageCount?: number
  createdBy?: string
}

export interface CharacterRelation {
  relationId: string
  username: string
  characterId: string
  relationName: string
  intimacy: number
  trust: number
  interactionCount: number
  lastInteractionAt?: string
  metAt?: string
  notes?: string
  memory?: string
  totalMessages: number
  totalChatMinutes: number
}

export const emotionalApi = {
  /** 获取情感角色列表 */
  getCharacters(params?: { category?: string; keyword?: string }) {
    return request.get<{ code: number; data: EmotionalCharacter[] }>('/emotional/characters', { params })
  },
  /** 获取单个情感角色 */
  getCharacter(id: string) {
    return request.get<{ code: number; data: EmotionalCharacter }>(`/emotional/characters/${id}`)
  },
  /** 创建情感角色 */
  createCharacter(data: Partial<EmotionalCharacter>) {
    return request.post('/emotional/characters', data)
  },
  /** 更新情感角色 */
  updateCharacter(id: string, data: Partial<EmotionalCharacter>) {
    return request.put(`/emotional/characters/${id}`, data)
  },
  /** 删除情感角色 */
  deleteCharacter(id: string) {
    return request.delete(`/emotional/characters/${id}`)
  },
  /** 生成角色头像 */
  generateAvatar(id: string) {
    return request.post<{ code: number; data: { avatar: string } }>(`/emotional/characters/${id}/generate-avatar`)
  },

  /** 获取用户关系列表 */
  getRelations() {
    return request.get<{ code: number; data: CharacterRelation[] }>('/emotional/relations')
  },
  /** 获取与特定角色的关系 */
  getRelation(characterId: string) {
    return request.get<{ code: number; data: CharacterRelation }>(`/emotional/relations/${characterId}`)
  },
  /** 更新关系 */
  updateRelation(id: string, data: { intimacy?: number; trust?: number; memory?: string }) {
    return request.put(`/emotional/relations/${id}`, data)
  },
  /** 记录互动 */
  recordInteraction(characterId: string) {
    return request.post(`/emotional/relations/${characterId}/interact`)
  },

  /** 获取角色系统提示词 */
  getSystemPrompt(characterId: string) {
    return request.get<{ code: number; data: { systemPrompt: string; greeting: string } }>(`/emotional/characters/${characterId}/system-prompt`)
  }
}

// 场景模型配置类型
export interface SceneModelConfig {
  id?: number
  sceneType: string
  sceneName: string
  sceneDescription: string
  providerKey: string
  modelName: string
  isActive: boolean
  sortOrder: number
  createdAt?: string
  updatedAt?: string
  createdBy?: string
  updatedBy?: string
  availableProviders?: ProviderOption[]
}

export interface ProviderOption {
  key: string
  name: string
  icon: string
  description: string
}

export interface UpdateSceneModelRequest {
  sceneType: string
  providerKey: string
  modelName?: string
  isActive?: boolean
}

export const sceneModelConfigApi = {
  /** 获取所有场景模型配置 */
  getAllConfigs() {
    return request.get<{ code: number; data: SceneModelConfig[] }>('/scene-model-config/list')
  },
  /** 获取单个场景配置 */
  getConfig(sceneType: string) {
    return request.get<{ code: number; data: SceneModelConfig }>(`/scene-model-config/${sceneType}`)
  },
  /** 更新场景模型配置 */
  updateConfig(data: UpdateSceneModelRequest) {
    return request.put<{ code: number; data: SceneModelConfig }>('/scene-model-config/update', data)
  },
  /** 批量更新场景配置 */
  batchUpdateConfigs(data: UpdateSceneModelRequest[]) {
    return request.put<{ code: number; data: SceneModelConfig[] }>('/scene-model-config/batch-update', data)
  },
  /** 重置为默认配置 */
  resetToDefaults() {
    return request.post<{ code: number }>('/scene-model-config/reset')
  },
  /** 获取当前生效的场景路由映射 */
  getEffectiveRouting() {
    return request.get<{ code: number; data: Record<string, string> }>('/scene-model-config/effective-routing')
  },
  /** 获取可用的模型列表 */
  getAvailableProviders() {
    return request.get<{ code: number; data: ProviderOption[] }>('/scene-model-config/available-providers')
  }
}


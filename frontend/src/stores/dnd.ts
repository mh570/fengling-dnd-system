import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import request from '@/utils/request'

// ==================== 类型定义 ====================

export interface DndSession {
  sessionId: string
  title: string
  dmCharacterId: string
  worldSetting?: string
  status: 'ACTIVE' | 'PAUSED' | 'ENDED'
  createdAt?: string
  updatedAt?: string
}

export interface DndCharacter {
  characterId: string
  type: 'DM' | 'NPC' | 'PLAYER' | 'PARTNER'
  name: string
  avatar?: string
  systemPrompt?: string
  race?: string
  characterClass?: string
  level?: number
  description?: string
  backstory?: string
  strength?: number
  dexterity?: number
  constitution?: number
  intelligence?: number
  wisdom?: number
  charisma?: number
  currentHp?: number
  maxHp?: number
  armorClass?: number
  speed?: number
  initiativeBonus?: number
  passivePerception?: number
  gold?: number
  backpack?: string
  equipment?: string
  [key: string]: any
}

export interface DndMessage {
  characterId: string
  characterName: string
  characterType: 'DM' | 'NPC' | 'PLAYER' | 'SYSTEM'
  content: string
  loading?: boolean
  timestamp?: number
}

// ==================== 地图相关类型 ====================

export interface DndMap {
  mapId: string
  sessionId: string
  name: string
  imageUrl: string
  width: number
  height: number
  gridSize: number // 网格大小（像素）
  gridColumns: number // 网格列数
  gridRows: number // 网格行数
  isActive: boolean // 是否是当前激活的地图
  createdAt?: string
  updatedAt?: string
}

export interface DndToken {
  tokenId: string
  mapId: string
  characterId?: string // 关联的角色ID
  name: string
  imageUrl?: string
  x: number // 网格列位置
  y: number // 网格行位置
  size: number // Token大小（1=小型，2=中型，3=大型等）
  color: string // 标记颜色
  visible: boolean // 是否可见
  hp?: number
  maxHp?: number
  isNpc: boolean
}

// ==================== Store ====================

export const useDndStore = defineStore('dnd', () => {
  // ==================== 状态 ====================
  const sessions = ref<DndSession[]>([])
  const characters = ref<DndCharacter[]>([])
  const currentSessionId = ref<string | null>(null)
  const currentMapId = ref<string | null>(null)

  // 地图相关状态
  const maps = ref<DndMap[]>([])
  const tokens = ref<DndToken[]>([])
  const selectedTokenId = ref<string | null>(null)
  const isMapPanelOpen = ref(true)
  const isGeneratingMap = ref(false)

  // ==================== 计算属性 ====================
  const currentSession = computed(() =>
    sessions.value.find(s => s.sessionId === currentSessionId.value)
  )

  const currentMap = computed(() =>
    maps.value.find(m => m.mapId === currentMapId.value)
  )

  const currentMapTokens = computed(() =>
    tokens.value.filter(t => t.mapId === currentMapId.value)
  )

  const selectedToken = computed(() =>
    tokens.value.find(t => t.tokenId === selectedTokenId.value)
  )

  const dmCharacters = computed(() =>
    characters.value.filter(c => c.type === 'DM')
  )

  const npcCharacters = computed(() =>
    characters.value.filter(c => c.type === 'NPC' || c.type === 'PARTNER')
  )

  const playerCharacters = computed(() =>
    characters.value.filter(c => c.type === 'PLAYER')
  )

  // ==================== 会话管理 ====================
  async function loadSessions() {
    try {
      const res = await request.get('/dnd/sessions')
      if (res.data.code === 200) {
        sessions.value = res.data.data || []
      }
    } catch (e) {
      console.error('[DND Store] 加载会话列表失败', e)
    }
  }

  async function createSession(data: { title: string; dmCharacterId: string; playerCharacterId?: string; worldSetting?: string }) {
    const res = await request.post('/dnd/sessions', data)
    if (res.data.code === 200) {
      await loadSessions()
      return res.data.data
    }
    throw new Error(res.data.message || '创建失败')
  }

  async function deleteSession(sessionId: string) {
    await request.delete(`/dnd/sessions/${sessionId}`)
    await loadSessions()
  }

  // ==================== 角色管理 ====================
  async function loadCharacters() {
    try {
      const res = await request.get('/dnd/characters')
      if (res.data.code === 200) {
        characters.value = res.data.data || []
      }
    } catch (e) {
      console.error('[DND Store] 加载角色列表失败', e)
    }
  }

  async function createCharacter(data: Partial<DndCharacter>) {
    const res = await request.post('/dnd/characters', data)
    if (res.data.code === 200) {
      await loadCharacters()
      return res.data.data
    }
    throw new Error(res.data.message || '创建失败')
  }

  async function updateCharacter(characterId: string, data: Partial<DndCharacter>) {
    await request.put(`/dnd/characters/${characterId}`, data)
    await loadCharacters()
  }

  async function deleteCharacter(characterId: string) {
    await request.delete(`/dnd/characters/${characterId}`)
    await loadCharacters()
  }

  // ==================== 地图管理 ====================
  async function loadMaps(sessionId: string) {
    try {
      const res = await request.get(`/dnd/maps/session/${sessionId}`)
      if (res.data.code === 200) {
        maps.value = res.data.data || []
        // 设置当前激活的地图
        const activeMap = maps.value.find(m => m.isActive)
        if (activeMap) {
          currentMapId.value = activeMap.mapId
        }
      }
    } catch (e) {
      console.error('[DND Store] 加载地图列表失败', e)
    }
  }

  async function createMap(data: { sessionId: string; name: string; imageUrl: string; width: number; height: number; gridSize: number }) {
    const res = await request.post('/dnd/maps', data)
    if (res.data.code === 200) {
      await loadMaps(data.sessionId)
      return res.data.data
    }
    throw new Error(res.data.message || '创建失败')
  }

  async function deleteMap(mapId: string) {
    await request.delete(`/dnd/maps/${mapId}`)
    const sessionId = currentSessionId.value
    if (sessionId) {
      await loadMaps(sessionId)
    }
  }

  async function setActiveMap(mapId: string) {
    await request.put(`/dnd/maps/${mapId}/activate`)
    const sessionId = currentSessionId.value
    if (sessionId) {
      await loadMaps(sessionId)
    }
  }

  // AI生成地图
  async function generateMap(sessionId: string, prompt: string) {
    isGeneratingMap.value = true
    try {
      const res = await request.post('/dnd/maps/generate', { sessionId, prompt })
      if (res.data.code === 200) {
        await loadMaps(sessionId)
        return res.data.data
      }
      throw new Error(res.data.message || '生成失败')
    } finally {
      isGeneratingMap.value = false
    }
  }

  // ==================== Token管理 ====================
  async function loadTokens(mapId: string) {
    try {
      const res = await request.get(`/dnd/tokens/map/${mapId}`)
      if (res.data.code === 200) {
        tokens.value = res.data.data || []
      }
    } catch (e) {
      console.error('[DND Store] 加载Token列表失败', e)
    }
  }

  async function createToken(data: Omit<DndToken, 'tokenId'>) {
    const res = await request.post('/dnd/tokens', data)
    if (res.data.code === 200) {
      await loadTokens(data.mapId)
      return res.data.data
    }
    throw new Error(res.data.message || '创建失败')
  }

  async function updateToken(tokenId: string, data: Partial<DndToken>) {
    await request.put(`/dnd/tokens/${tokenId}`, data)
    const mapId = currentMapId.value
    if (mapId) {
      await loadTokens(mapId)
    }
  }

  async function deleteToken(tokenId: string) {
    await request.delete(`/dnd/tokens/${tokenId}`)
    const mapId = currentMapId.value
    if (mapId) {
      await loadTokens(mapId)
    }
  }

  async function moveToken(tokenId: string, x: number, y: number) {
    await updateToken(tokenId, { x, y })
  }

  // ==================== 初始化 ====================
  async function initialize(sessionId: string) {
    currentSessionId.value = sessionId
    await Promise.all([
      loadCharacters(),
      loadMaps(sessionId)
    ])
    // 如果有激活的地图，加载其Token
    if (currentMapId.value) {
      await loadTokens(currentMapId.value)
    }
  }

  function setCurrentSession(sessionId: string) {
    currentSessionId.value = sessionId
  }

  function toggleMapPanel() {
    isMapPanelOpen.value = !isMapPanelOpen.value
  }

  function selectToken(tokenId: string | null) {
    selectedTokenId.value = tokenId
  }

  return {
    // 状态
    sessions,
    characters,
    currentSessionId,
    currentSession,
    maps,
    currentMapId,
    currentMap,
    tokens,
    currentMapTokens,
    selectedTokenId,
    selectedToken,
    isMapPanelOpen,
    isGeneratingMap,

    // 计算属性
    dmCharacters,
    npcCharacters,
    playerCharacters,

    // 会话管理
    loadSessions,
    createSession,
    deleteSession,
    setCurrentSession,

    // 角色管理
    loadCharacters,
    createCharacter,
    updateCharacter,
    deleteCharacter,

    // 地图管理
    loadMaps,
    createMap,
    deleteMap,
    setActiveMap,
    generateMap,

    // Token管理
    loadTokens,
    createToken,
    updateToken,
    deleteToken,
    moveToken,

    // 初始化
    initialize,
    toggleMapPanel,
    selectToken
  }
})

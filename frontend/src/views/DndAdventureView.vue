<template>
  <div class="dnd-adventure">
    <!-- 左侧面板：会话+角色管理 -->
    <div class="dnd-panel-overlay" :class="{ visible: panelOpen && !panelCollapsed }" @click="panelOpen = false"></div>
    <aside class="dnd-panel" :class="{ open: panelOpen && !panelCollapsed, collapsed: panelCollapsed }">
      <!-- 折叠状态下的展开按钮 -->
      <div v-if="panelCollapsed" class="collapsed-panel-bar" @click="togglePanelCollapsed">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <polyline points="15 18 9 12 15 6"/>
        </svg>
        <span>管理</span>
      </div>
      <template v-else>
        <div class="panel-header">
          <span class="panel-title">DND 跑团</span>
          <button class="close-panel-btn" @click="panelOpen = false">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
          </button>
        </div>

        <!-- Tab 切换：冒险 / 角色 / 地图 -->
        <div class="panel-tabs">
          <button :class="{ active: panelTab === 'sessions' }" @click="panelTab = 'sessions'">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>
            冒险
          </button>
          <button :class="{ active: panelTab === 'characters' }" @click="panelTab = 'characters'">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/></svg>
            角色
          </button>
          <button :class="{ active: panelTab === 'maps' }" @click="panelTab = 'maps'">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="1 6 1 22 8 18 16 22 23 18 23 2 16 6 8 2 1 6"/></svg>
            地图
          </button>
          <button :class="{ active: panelTab === 'detail' }" @click="panelTab = 'detail'; loadCharDetail()">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/></svg>
            详情
          </button>
        </div>

      <!-- 冒险列表 Tab -->
      <div v-if="panelTab === 'sessions'" class="panel-content">
        <button class="create-btn create-adventure-btn" @click="openCreateSession">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>
          <span>创建新冒险</span>
        </button>
        <div class="list-items">
          <div
            v-for="s in sessions"
            :key="s.sessionId"
            class="list-item session-item"
            :class="{ active: s.sessionId === sessionId }"
            @click="switchSession(s.sessionId)"
          >
            <div class="session-icon" :class="s.status.toLowerCase()">
              <svg v-if="s.status === 'ACTIVE'" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>
              <svg v-else-if="s.status === 'PAUSED'" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
              <svg v-else width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>
            </div>
            <div class="session-info">
              <span class="session-title">{{ s.title }}</span>
              <span class="session-dm" v-if="getDmName(s.dmCharacterId)">DM: {{ getDmName(s.dmCharacterId) }}</span>
            </div>
            <span class="session-status" :class="s.status.toLowerCase()">{{ statusLabel(s.status) }}</span>
            <button class="session-delete-btn" @click.stop="confirmDeleteSession(s)" title="删除冒险">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
            </button>
          </div>
          <div v-if="sessions.length === 0" class="list-empty">
            <p>还没有冒险记录</p>
            <span>点击上方按钮创建第一个冒险</span>
          </div>
        </div>
      </div>

      <!-- 角色管理 Tab -->
      <div v-if="panelTab === 'characters'" class="panel-content">
        <div class="char-tabs">
          <button :class="{ active: charTab === 'all' }" @click="charTab = 'all'">全部</button>
          <button :class="{ active: charTab === 'dm' }" @click="charTab = 'dm'">DM</button>
          <button :class="{ active: charTab === 'partner' }" @click="charTab = 'partner'">伙伴</button>
          <button :class="{ active: charTab === 'player' }" @click="charTab = 'player'">主角</button>
        </div>

        <div class="char-actions">
          <button class="create-btn dm" @click="openCreateCharDialog('DM')">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2L2 7l10 5 10-5-10-5z"/></svg>
            DM
          </button>
          <button class="create-btn npc" @click="openCreateCharDialog('PARTNER')">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/></svg>
            伙伴
          </button>
          <button class="create-btn player" @click="openCreateCharDialog('PLAYER')">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
            主角
          </button>
          <button class="create-btn ai-summon" @click="openSummonAiDialog">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/></svg>
            召唤AI
          </button>
        </div>

        <div class="list-items">
          <div
            v-for="c in filteredCharacters"
            :key="c.characterId"
            class="list-item char-item"
            :class="{ selected: selectedCharId === c.characterId }"
            @click="selectChar(c)"
          >
            <div class="char-mini-avatar" :class="c.characterType.toLowerCase()">
              <img v-if="c.avatar" :src="getAvatarUrl(c.avatar)" alt="" />
              <span v-else>{{ c.name.charAt(0) }}</span>
            </div>
            <div class="char-mini-info">
              <span class="char-mini-name">{{ c.name }}</span>
              <span class="char-mini-type">{{ getTypeLabel(c.characterType) }}</span>
            </div>
            <span v-if="c.level" class="char-level">Lv.{{ c.level }}</span>
            <div class="char-actions-btns">
              <button class="char-edit-btn" @click.stop="openEditCharDialog(c)" title="编辑">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 3a2.828 2.828 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5L17 3z"/></svg>
              </button>
              <button class="char-delete-btn" @click.stop="confirmDeleteChar(c)" title="删除">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
              </button>
            </div>
          </div>
          <div v-if="filteredCharacters.length === 0" class="list-empty">
            <p>还没有角色</p>
            <span>点击上方按钮创建角色</span>
          </div>
        </div>
      </div>

      <!-- 地图管理 Tab -->
      <div v-if="panelTab === 'maps'" class="panel-content">
        <div class="map-panel-actions">
          <button class="create-btn" @click="openMapGenerateDialog">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>
            <span>AI生成</span>
          </button>
          <button class="create-btn" @click="triggerMapUpload">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" y1="3" x2="12" y2="15"/></svg>
            <span>上传</span>
          </button>
        </div>
        <div class="list-items">
          <div
            v-for="map in maps"
            :key="map.mapId"
            class="list-item map-item"
            :class="{ active: map.isActive }"
            @click="switchToMap(map.mapId)"
          >
            <img :src="map.imageUrl" class="map-thumb" />
            <div class="map-info">
              <span class="map-name">{{ map.name }}</span>
              <span class="map-size">{{ map.width }}x{{ map.height }}</span>
            </div>
            <span v-if="map.isActive" class="active-badge">当前</span>
          </div>
          <div v-if="maps.length === 0" class="list-empty">
            <p>还没有地图</p>
            <span>生成或上传地图</span>
          </div>
        </div>
      </div>

      <!-- 角色详情 Tab -->
      <div v-if="panelTab === 'detail'" class="panel-content char-detail-panel">
        <template v-if="detailChar">
          <!-- 角色头像 -->
          <div class="detail-avatar-section">
            <div class="detail-avatar" :class="detailChar.type.toLowerCase()">
              <img v-if="detailChar.avatar" :src="getAvatarUrl(detailChar.avatar)" alt="" />
              <span v-else>{{ detailChar.name.charAt(0) }}</span>
            </div>
            <div class="detail-basic-info">
              <h3 class="detail-name">{{ detailChar.name }}</h3>
              <div class="detail-tags">
                <span class="detail-tag type">{{ getTypeLabel(detailChar.type) }}</span>
                <span v-if="detailChar.race" class="detail-tag race">{{ detailChar.race }}</span>
                <span v-if="detailChar.class" class="detail-tag class">{{ detailChar.class }}</span>
                <span v-if="detailChar.level" class="detail-tag level">Lv.{{ detailChar.level }}</span>
              </div>
              <span v-if="detailChar.alignment" class="detail-alignment">{{ detailChar.alignment }}</span>
            </div>
          </div>

          <!-- 属性值 -->
          <div class="detail-section">
            <h4 class="detail-section-title">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>
              属性值
            </h4>
            <div class="attr-grid">
              <div class="attr-item" v-for="attr in ['strength', 'dexterity', 'constitution', 'intelligence', 'wisdom', 'charisma']" :key="attr">
                <span class="attr-name">{{ attrLabels[attr] }}</span>
                <span class="attr-value">{{ detailChar[attr] || 10 }}</span>
                <span class="attr-modifier">{{ formatModifier(detailChar[attr]) }}</span>
              </div>
            </div>
          </div>

          <!-- 战斗属性 -->
          <div class="detail-section">
            <h4 class="detail-section-title">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14.5 17.5L3 6V3h3l11.5 11.5"/><path d="M13 19l6-6"/><path d="M16 16l4 4"/><path d="M19 21l2-2"/></svg>
              战斗属性
            </h4>
            <div class="combat-stats">
              <div class="combat-stat">
                <span class="stat-label">HP</span>
                <span class="stat-value hp">{{ detailChar.currentHp || detailChar.maxHp || 0 }} / {{ detailChar.maxHp || 0 }}</span>
              </div>
              <div class="combat-stat">
                <span class="stat-label">AC</span>
                <span class="stat-value ac">{{ detailChar.armorClass || 10 }}</span>
              </div>
              <div class="combat-stat">
                <span class="stat-label">速度</span>
                <span class="stat-value speed">{{ detailChar.speed || 30 }}ft</span>
              </div>
              <div class="combat-stat">
                <span class="stat-label">先攻</span>
                <span class="stat-value">{{ formatModifier(detailChar.dexterity) }}</span>
              </div>
            </div>
          </div>

          <!-- 外貌描述 -->
          <div v-if="detailChar.appearance" class="detail-section">
            <h4 class="detail-section-title">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
              外貌描述
            </h4>
            <p class="detail-text">{{ detailChar.appearance }}</p>
          </div>

          <!-- 角色设定 / AI 提示词 -->
          <div v-if="detailChar.aiPrompt" class="detail-section">
            <h4 class="detail-section-title">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2a10 10 0 0 1 10 10c0 5.52-4.48 10-10 10S2 17.52 2 12 6.48 2 12 2"/><path d="M12 8v4"/><path d="M12 16h.01"/></svg>
              AI 提示词
            </h4>
            <p class="detail-text ai-prompt">{{ detailChar.aiPrompt }}</p>
          </div>

          <!-- 背景故事 -->
          <div v-if="detailChar.background" class="detail-section">
            <h4 class="detail-section-title">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/></svg>
              背景故事
            </h4>
            <p class="detail-text">{{ detailChar.background }}</p>
          </div>

          <!-- 背包 -->
          <div v-if="detailChar.inventory" class="detail-section">
            <h4 class="detail-section-title">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"/></svg>
              背包
            </h4>
            <div class="inventory-list">
              <span v-for="(item, idx) in parseInventory(detailChar.inventory)" :key="idx" class="inventory-item">
                {{ item }}
              </span>
              <span v-if="!detailChar.inventory" class="detail-empty">暂无物品</span>
            </div>
          </div>

          <!-- 装备栏 -->
          <div v-if="detailChar.equipment" class="detail-section">
            <h4 class="detail-section-title">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14.5 17.5L3 6V3h3l11.5 11.5"/><path d="M13 19l6-6"/><path d="M16 16l4 4"/><path d="M19 21l2-2"/></svg>
              装备栏
            </h4>
            <div class="equipment-list">
              <span v-for="(eq, idx) in parseInventory(detailChar.equipment)" :key="idx" class="equipment-item">
                {{ eq }}
              </span>
              <span v-if="!detailChar.equipment" class="detail-empty">暂无装备</span>
            </div>
          </div>
        </template>
        <div v-else class="detail-empty-state">
          <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/></svg>
          <p>选择一个角色查看详情</p>
          <span>点击左侧角色列表中的角色</span>
        </div>
      </div>
      </template>
    </aside>

    <!-- 主内容区域 -->
    <div class="dnd-main" :class="{ 'panel-collapsed': panelCollapsed }">
      <!-- 顶部工具栏 -->
      <div class="dnd-toolbar">
        <button class="toggle-panel-btn" @click="panelOpen = !panelOpen">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="18" height="18" rx="2"/><line x1="9" y1="3" x2="9" y2="21"/></svg>
        </button>

        <!-- 折叠面板按钮 -->
        <button class="collapse-panel-btn" @click="togglePanelCollapsed" :title="panelCollapsed ? '展开管理面板' : '折叠管理面板'">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline v-if="panelCollapsed" points="9 18 15 12 9 6"/>
            <polyline v-else points="15 18 9 12 15 6"/>
          </svg>
        </button>

        <!-- 返回大厅按钮 -->
        <button class="back-btn" @click="goToHall" title="返回冒险大厅">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="19" y1="12" x2="5" y2="12"/><polyline points="12 19 5 12 12 5"/></svg>
          <span>大厅</span>
        </button>

        <span class="toolbar-title">{{ currentSessionTitle }}</span>
        <span class="model-badge">DND</span>
        <div class="toolbar-spacer"></div>

        <!-- 角色选择器 -->
        <div class="active-char-selector">
          <span class="selector-label">当前角色:</span>
          <select v-model="activeCharId" class="char-select">
            <option value="">无</option>
            <option v-for="c in playerChars" :key="c.characterId" :value="c.characterId">
              {{ c.name }} ({{ getTypeLabel(c.characterType) }})
            </option>
          </select>
        </div>

        <!-- 地图切换按钮 -->
        <button class="map-toggle-btn" @click="mapPanelOpen = !mapPanelOpen" :class="{ active: mapPanelOpen }">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polygon points="1 6 1 22 8 18 16 22 23 18 23 2 16 6 8 2 1 6"/>
            <line x1="8" y1="2" x2="8" y2="18"/>
            <line x1="16" y1="6" x2="16" y2="22"/>
          </svg>
          <span>{{ mapPanelOpen ? '隐藏' : '地图' }}</span>
        </button>

        <!-- AI感知状态按钮 -->
        <button class="ai-state-btn" @click="showAiState = !showAiState" :class="{ active: showAiState }" title="查看AI感知状态">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="12" r="10"/>
            <path d="M12 16v-4"/>
            <path d="M12 8h.01"/>
          </svg>
          <span>AI状态</span>
        </button>

        <!-- NPC 快捷回复按钮 -->
        <div v-if="npcs.length > 0" class="npc-quick-bar">
          <button
            v-for="npc in npcs"
            :key="npc.characterId"
            class="npc-quick-btn"
            @click="targetNpc = targetNpc === npc.characterId ? '' : npc.characterId"
            :class="{ active: targetNpc === npc.characterId }"
          >
            <img v-if="npc.avatar" :src="getAvatarUrl(npc.avatar)" class="npc-quick-avatar" alt="" />
            <span v-else class="npc-quick-letter">{{ npc.name.charAt(0) }}</span>
            <span class="npc-quick-name">{{ npc.name }}</span>
          </button>
        </div>

        <!-- 生成进度 -->
        <div v-if="isLoading" class="stream-progress">
          <span class="progress-dot"></span>
          <span class="progress-text">生成中...</span>
          <span class="progress-chars">{{ streamCharCount }} 字</span>
          <button class="stop-btn" @click="stopGeneration" title="中止">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="currentColor"><rect x="4" y="4" width="16" height="16" rx="2"/></svg>
          </button>
        </div>
      </div>

      <!-- AI 感知状态面板 -->
      <div v-if="showAiState" class="ai-state-panel">
        <div class="ai-state-header">
          <h4>
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="12" r="10"/>
              <path d="M12 16v-4"/>
              <path d="M12 8h.01"/>
            </svg>
            AI 感知状态
          </h4>
          <button class="ai-state-close" @click="showAiState = false">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="18" y1="6" x2="6" y2="18"/>
              <line x1="6" y1="6" x2="18" y2="18"/>
            </svg>
          </button>
        </div>
        <div class="ai-state-content" v-if="aiGameState">
          <pre>{{ aiGameState }}</pre>
        </div>
        <div class="ai-state-loading" v-else-if="aiStateLoading">
          <span>加载中...</span>
        </div>
        <div class="ai-state-empty" v-else>
          <span>点击刷新按钮获取最新状态</span>
        </div>
        <button class="ai-state-refresh" @click="refreshAiState">
          <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M21 2v6h-6"/>
            <path d="M3 12a9 9 0 0 1 15-6.7L21 8"/>
            <path d="M3 22v-6h6"/>
            <path d="M21 12a9 9 0 0 1-15 6.7L3 16"/>
          </svg>
          刷新
        </button>
      </div>

      <!-- 骰子工具栏 -->
      <DndDiceBar
        :sessionId="sessionId"
        :characterId="activeCharId"
        :characterName="activeCharId ? characters.find(c => c.characterId === activeCharId)?.name : ''"
        :showHistory="diceHistoryOpen"
        :historyCount="diceHistoryCount"
        @toggle-history="toggleDiceHistory"
        @roll-added="onDiceRollAdded"
      />

      <!-- 内容区域：地图(上/右) + 对话(下/左) -->
      <div class="dnd-content">
        <!-- 地图区域 -->
        <div class="map-area" :class="{ collapsed: !mapPanelOpen }">
          <DndMapView :isOpen="mapPanelOpen" />
        </div>
        
        <!-- 对话区域 -->
        <div class="chat-area">
          <!-- 消息区域 -->
          <div class="messages-area" ref="messagesArea">
            <!-- 欢迎/空状态 -->
            <div v-if="messages.length === 0" class="welcome-screen">
              <div class="welcome-logo">
                <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="#a78bfa" stroke-width="1.5"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>
              </div>
              <h2>{{ currentSessionTitle }}</h2>
              <p>冒险即将开始，描述你的行动吧</p>
              <div class="quick-actions">
                <div class="quick-card" @click="quickStart('开始一场新的冒险')">
                  <div class="quick-icon"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg></div>
                  <div class="quick-text"><strong>快速开始</strong><span>开始一场新的冒险</span></div>
                </div>
                <div class="quick-card" @click="quickStart('探索地牢')">
                  <div class="quick-icon"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg></div>
                  <div class="quick-text"><strong>地牢探索</strong><span>深入危险的地牢之中</span></div>
                </div>
                <div class="quick-card" @click="quickStart('城镇冒险')">
                  <div class="quick-icon"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/></svg></div>
                  <div class="quick-text"><strong>城镇冒险</strong><span>在神秘的城镇中寻找线索</span></div>
                </div>
                <div class="quick-card" @click="quickStart('与NPC交谈')">
                  <div class="quick-icon"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg></div>
                  <div class="quick-text"><strong>与NPC交谈</strong><span>和城镇中的居民对话</span></div>
                </div>
              </div>
            </div>

            <!-- 消息列表 -->
            <div v-for="(msg, idx) in messages" :key="idx" class="message-row" :class="msg.characterType?.toLowerCase()">
              <!-- 玩家消息 -->
              <div v-if="msg.characterType === 'PLAYER'" class="message user-message">
                <div class="message-avatar user-avatar">{{ username.charAt(0).toUpperCase() }}</div>
                <div class="message-content">
                  <div class="message-name user-name">{{ username }}</div>
                  <div class="message-bubble user-bubble"><p>{{ msg.content }}</p></div>
                </div>
              </div>
              <!-- 系统消息 -->
              <div v-else-if="msg.characterType === 'SYSTEM'" class="message system-message">
                <div class="system-icon">
                  <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#f59e0b" stroke-width="2">
                    <circle cx="12" cy="12" r="10"/>
                    <line x1="12" y1="8" x2="12" y2="12"/>
                    <line x1="12" y1="16" x2="12.01" y2="16"/>
                  </svg>
                </div>
                <div class="message-content">
                  <div class="message-name system-name">系统通知</div>
                  <div class="message-bubble system-bubble">{{ msg.content }}</div>
                </div>
              </div>
              <!-- DM / NPC 消息 -->
              <div v-else class="message ai-message">
                <div class="message-avatar char-avatar" :class="msg.characterType?.toLowerCase()">
                  <img v-if="getCharacterAvatar(msg.characterId)" :src="getCharacterAvatar(msg.characterId)" alt="" />
                  <svg v-else-if="msg.characterType === 'DM'" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#a78bfa" stroke-width="2"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>
                  <svg v-else width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#34d399" stroke-width="2"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/></svg>
                </div>
                <div class="message-content">
                  <div class="message-name" :class="msg.characterType?.toLowerCase()">
                    {{ msg.characterName || 'DM' }}
                    <span class="name-tag" :class="msg.characterType?.toLowerCase()">{{ msg.characterType }}</span>
                  </div>
                  <div class="message-bubble ai-bubble">
                    <div v-if="msg.loading && !msg.content" class="typing-indicator"><span></span><span></span><span></span></div>
                    <div v-else v-html="renderMarkdown(msg.content || '')"></div>
                  </div>
                  <div class="message-actions" v-if="!msg.loading && msg.content && msg.characterType === 'DM'">
                    <button class="action-btn" title="复制" @click="copyMessage(msg.content)">
                      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- 输入区域 -->
          <div class="input-area">
            <div class="input-target" v-if="targetNpc && getNpcName(targetNpc)">
              <span>正在对 <strong>{{ getNpcName(targetNpc) }}</strong> 说话</span>
              <button @click="targetNpc = ''">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
              </button>
            </div>
            <div class="input-wrapper">
              <textarea
                ref="inputRef"
                v-model="inputText"
                :placeholder="targetNpc ? `对 ${getNpcName(targetNpc)} 说...` : '描述你的行动...'"
                rows="1"
                @keydown.enter.exact="handleSend"
                @input="autoResize"
                :disabled="isLoading"
              ></textarea>
              <button v-if="isLoading" class="stop-send-btn" @click="stopGeneration">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><rect x="4" y="4" width="16" height="16" rx="3"/></svg>
              </button>
              <button v-else class="send-btn" :class="{ active: inputText.trim() }" @click="handleSend" :disabled="!inputText.trim()">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/></svg>
              </button>
            </div>
            <div class="input-hint">
              <template v-if="targetNpc">按 Enter 对 NPC 说话，点击上方按钮切换回 DM</template>
              <template v-else>按 Enter 发送，Shift+Enter 换行 | 点击上方 NPC 按钮直接对话</template>
            </div>
          </div>
        </div>

        <!-- 骰子历史面板 -->
        <DndDiceHistory
          ref="diceHistoryRef"
          :isOpen="diceHistoryOpen"
          :sessionId="sessionId"
          @close="diceHistoryOpen = false"
        />
      </div>

      <!-- 底部面板：战斗追踪 + 状态 -->
      <div class="bottom-panels">
        <!-- 战斗追踪器 -->
        <DndCombatTracker
          :sessionId="sessionId"
          :characters="characters"
        />

        <!-- 条件状态面板 -->
        <DndConditionPanel
          :sessionId="sessionId"
          :characters="characters"
        />
      </div>
    </div>


    <!-- 创建冒险弹窗 -->
    <el-dialog v-model="sessionDialogVisible" title="创建新冒险" width="520px" :close-on-click-modal="false">
      <el-form :model="newSession" label-width="80px">
        <el-form-item label="冒险标题">
          <el-input v-model="newSession.title" placeholder="例如：迷雾森林的低语" />
        </el-form-item>
        <el-form-item label="DM 角色">
          <el-select v-model="newSession.dmCharacterId" placeholder="选择 DM" style="width:100%">
            <el-option v-for="c in dmCharacters" :key="c.characterId" :label="c.name" :value="c.characterId" />
          </el-select>
          <div v-if="dmCharacters.length === 0" style="color:#f59e0b;font-size:12px;margin-top:4px">
            请先创建至少一个 DM 角色
          </div>
        </el-form-item>
        <el-form-item label="主角角色">
          <el-select v-model="newSession.playerCharacterId" placeholder="选择你的角色（可选）" style="width:100%" clearable>
            <el-option v-for="c in playerChars" :key="c.characterId" :label="c.name + ' (' + c.characterClass + ' Lv.' + c.level + ')'" :value="c.characterId" />
          </el-select>
          <div v-if="playerChars.length === 0" style="color:#f59e0b;font-size:12px;margin-top:4px">
            暂无主角角色，可在左侧创建
          </div>
          <div style="color:#9ca3af;font-size:12px;margin-top:4px">
            提示：也可以先创建冒险，之后再添加主角
          </div>
        </el-form-item>
        <el-form-item label="世界观设定">
          <el-input v-model="newSession.worldSetting" type="textarea" :rows="3" placeholder="描述你的世界背景、时代设定等..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="sessionDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="createSession" :disabled="!newSession.title || !newSession.dmCharacterId">创建冒险</el-button>
      </template>
    </el-dialog>

    <!-- 创建角色弹窗 -->
    <el-dialog v-model="charDialogVisible" :title="isEditingChar ? '编辑角色' : `创建${getTypeName(newChar.type)}`" width="600px" :close-on-click-modal="false">
      <el-form :model="newChar" label-width="90px" class="char-create-form">
        <el-form-item label="角色名称">
          <el-input v-model="newChar.name" placeholder="给角色起个名字" />
        </el-form-item>
        <template v-if="newChar.type !== 'DM'">
          <div class="form-row-group">
            <el-form-item label="种族">
              <el-select v-model="newChar.race" placeholder="选择种族" style="width:100%" filterable allow-create>
                <el-option v-for="r in races" :key="r" :label="r" :value="r" />
              </el-select>
            </el-form-item>
            <el-form-item label="职业">
              <el-select v-model="newChar.characterClass" placeholder="选择职业" style="width:100%" filterable allow-create>
                <el-option v-for="c in classes" :key="c" :label="c" :value="c" />
              </el-select>
            </el-form-item>
            <el-form-item label="等级">
              <el-input-number v-model="newChar.level" :min="1" :max="30" />
            </el-form-item>
          </div>

          <!-- 六维属性 -->
          <div class="form-section-title">属性值</div>
          <div class="ability-grid">
            <div class="ability-item">
              <label>力量 STR</label>
              <el-input-number v-model="newChar.strength" :min="1" :max="30" size="small" />
              <span class="ability-mod">{{ getModStr(newChar.strength) }}</span>
            </div>
            <div class="ability-item">
              <label>敏捷 DEX</label>
              <el-input-number v-model="newChar.dexterity" :min="1" :max="30" size="small" />
              <span class="ability-mod">{{ getModStr(newChar.dexterity) }}</span>
            </div>
            <div class="ability-item">
              <label>体质 CON</label>
              <el-input-number v-model="newChar.constitution" :min="1" :max="30" size="small" />
              <span class="ability-mod">{{ getModStr(newChar.constitution) }}</span>
            </div>
            <div class="ability-item">
              <label>智力 INT</label>
              <el-input-number v-model="newChar.intelligence" :min="1" :max="30" size="small" />
              <span class="ability-mod">{{ getModStr(newChar.intelligence) }}</span>
            </div>
            <div class="ability-item">
              <label>感知 WIS</label>
              <el-input-number v-model="newChar.wisdom" :min="1" :max="30" size="small" />
              <span class="ability-mod">{{ getModStr(newChar.wisdom) }}</span>
            </div>
            <div class="ability-item">
              <label>魅力 CHA</label>
              <el-input-number v-model="newChar.charisma" :min="1" :max="30" size="small" />
              <span class="ability-mod">{{ getModStr(newChar.charisma) }}</span>
            </div>
          </div>

          <!-- 战斗属性 -->
          <div class="form-section-title">战斗属性</div>
          <div class="combat-grid">
            <el-form-item label="最大 HP">
              <el-input-number v-model="newChar.maxHp" :min="1" :max="999" />
            </el-form-item>
            <el-form-item label="当前 HP">
              <el-input-number v-model="newChar.currentHp" :min="0" :max="newChar.maxHp || 999" />
            </el-form-item>
            <el-form-item label="护甲 AC">
              <el-input-number v-model="newChar.armorClass" :min="0" :max="30" />
            </el-form-item>
            <el-form-item label="速度 ft">
              <el-input-number v-model="newChar.speed" :min="0" :max="120" :step="5" />
            </el-form-item>
            <el-form-item label="金币">
              <el-input-number v-model="newChar.gold" :min="0" :max="999999" />
            </el-form-item>
          </div>
        </template>

        <!-- DM 性格设定 -->
        <el-form-item label="性格设定" v-if="newChar.type === 'DM'">
          <el-input v-model="newChar.systemPrompt" type="textarea" :rows="3" placeholder="描述DM的主持风格、性格特点..." />
        </el-form-item>

        <!-- 角色设定 -->
        <el-form-item label="角色设定" v-if="newChar.type !== 'DM'">
          <el-input v-model="newChar.systemPrompt" type="textarea" :rows="2" placeholder="描述角色的性格、说话风格、AI提示词..." />
        </el-form-item>

        <!-- 背景故事 -->
        <el-form-item label="背景故事">
          <el-input v-model="newChar.backstory" type="textarea" :rows="3" placeholder="角色的出身经历、动机、目标..." />
        </el-form-item>

        <!-- 外貌描述 -->
        <el-form-item label="外貌描述">
          <el-input v-model="newChar.description" type="textarea" :rows="2" placeholder="角色的外貌特征、服饰、标志性物品..." />
        </el-form-item>

        <!-- 装备栏 -->
        <el-form-item label="装备" v-if="newChar.type !== 'DM'">
          <el-input v-model="newChar.equipment" placeholder="武器、护甲、其他装备（用逗号分隔）" />
        </el-form-item>

        <!-- 背包 -->
        <el-form-item label="背包物品" v-if="newChar.type !== 'DM'">
          <el-input v-model="newChar.backpack" placeholder="物品列表（用逗号分隔）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="charDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveCharacter" :disabled="!newChar.name">{{ isEditingChar ? '保存' : '创建' }}</el-button>
      </template>
    </el-dialog>

    <!-- AI生成地图弹窗 -->
    <el-dialog v-model="mapGenerateDialogVisible" title="AI生成地图" width="500px">
      <div class="generate-form">
        <div class="form-hint">
          <p>描述你想要的地牢或场景，AI将为你生成一张地图。</p>
          <p class="examples">例如：</p>
          <ul class="example-list">
            <li>有4个房间的地牢，每个房间有宝箱</li>
            <li>城镇广场，周围有旅店和商店</li>
            <li>森林深处的小屋，有河流经过</li>
          </ul>
        </div>
        <el-input
          v-model="mapGeneratePrompt"
          type="textarea"
          :rows="4"
          placeholder="描述你想要的地图场景..."
        />
        <div class="generate-actions">
          <el-button @click="mapGenerateDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="generateMap" :loading="isGeneratingMap" :disabled="!mapGeneratePrompt.trim()">
            开始生成
          </el-button>
        </div>
      </div>
    </el-dialog>

    <!-- 召唤AI角色对话框 -->
    <el-dialog v-model="summonAiDialogVisible" title="召唤AI角色" width="700px" :close-on-click-modal="false">
      <div class="summon-ai-content">
        <p class="summon-tip">选择一个AI角色，将其召唤到当前冒险中作为NPC伙伴。</p>
        <div class="ai-characters-list">
          <div
            v-for="char in aiCharacters"
            :key="char.characterId"
            class="ai-char-item"
            @click="selectAiChar(char)"
          >
            <div class="ai-char-avatar">
              <img v-if="char.avatar" :src="char.avatar" alt="" />
              <span v-else>{{ char.name.charAt(0) }}</span>
            </div>
            <div class="ai-char-info">
              <span class="ai-char-name">{{ char.name }}</span>
              <span class="ai-char-type">
                <el-tag size="small" :type="char.characterType === 'PARTNER' ? 'success' : char.characterType === 'ENEMY' ? 'danger' : 'warning'">
                  {{ char.characterType === 'PARTNER' ? '伙伴' : char.characterType === 'ENEMY' ? '敌人' : '中立' }}
                </el-tag>
              </span>
              <span class="ai-char-detail">{{ char.race }} {{ char.characterClass }} LVL {{ char.level }}</span>
            </div>
            <div class="ai-char-stats">
              <span>HP: {{ char.maxHp }}</span>
              <span>AC: {{ char.armorClass }}</span>
            </div>
          </div>
        </div>
        <el-input
          v-model="summonScene"
          type="textarea"
          :rows="3"
          placeholder="描述角色出场的场景（可选）..."
        />
      </div>
      <template #footer>
        <el-button @click="summonAiDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSummonAi" :loading="summonAiLoading" :disabled="!selectedAiChar">
          召唤
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, nextTick, onMounted, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { useDndStore, type DndMap } from '@/stores/dnd'
import request from '@/utils/request'
import { aiCharacterApi, dndApi, type AiCharacter } from '@/api'
import DndMapView from '@/components/DndMapView.vue'
import DndDiceBar from '@/components/DndDiceBar.vue'
import DndDiceHistory from '@/components/DndDiceHistory.vue'
import DndConditionPanel from '@/components/DndConditionPanel.vue'
import DndCombatTracker from '@/components/DndCombatTracker.vue'

// ==================== 类型定义 ====================

interface DndCharacter {
  id?: number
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
  gold?: number
  backpack?: string
  equipment?: string
  createdBy?: string
}

interface DndSession {
  sessionId: string
  title: string
  dmCharacterId: string
  playerCharacterId?: string
  worldSetting?: string
  status: string
}

interface DndMessage {
  characterId: string
  characterName: string
  characterType: 'DM' | 'NPC' | 'PLAYER' | 'SYSTEM'
  content: string
  loading?: boolean
}

// ==================== 路由 ====================

const route = useRoute()
const router = useRouter()
const sessionId = computed(() => route.params.sessionId as string)

// ==================== Store ====================

const dndStore = useDndStore()

// ==================== 状态 ====================

const authStore = useAuthStore()
const username = computed(() => authStore.username || '冒险者')

const panelOpen = ref(false)
const panelCollapsed = ref(false)  // 面板折叠状态
const panelTab = ref<'sessions' | 'characters' | 'maps' | 'detail'>('sessions')
const charTab = ref<'all' | 'dm' | 'partner' | 'player'>('all')

// 角色详情
const detailChar = ref<any>(null)
const attrLabels: Record<string, string> = {
  strength: '力量',
  dexterity: '敏捷',
  constitution: '体质',
  intelligence: '智力',
  wisdom: '感知',
  charisma: '魅力'
}

// 计算属性调整值
function formatModifier(value: number): string {
  if (!value) return '+0'
  const mod = Math.floor((value - 10) / 2)
  return mod >= 0 ? `+${mod}` : `${mod}`
}

// 解析背包/装备（支持逗号分隔）
function parseInventory(str: string): string[] {
  if (!str) return []
  return str.split(/[,，;；\n]+/).map(s => s.trim()).filter(Boolean)
}

// 加载角色详情
function loadCharDetail() {
  if (selectedCharId.value) {
    detailChar.value = characters.value.find(c => c.characterId === selectedCharId.value) || null
  } else {
    detailChar.value = null
  }
}

// 切换面板折叠状态
function togglePanelCollapsed() {
  panelCollapsed.value = !panelCollapsed.value
}

const sessions = computed(() => dndStore.sessions)
const characters = computed(() => dndStore.characters)
const maps = computed(() => dndStore.maps)

const messages = ref<DndMessage[]>([])

const inputText = ref('')
const isLoading = ref(false)
const inputRef = ref<HTMLTextAreaElement>()
const messagesArea = ref<HTMLDivElement>()
const streamCharCount = ref(0)

// 地图面板（默认关闭）
const mapPanelOpen = ref(false)
const mapGenerateDialogVisible = ref(false)
const mapGeneratePrompt = ref('')
const isGeneratingMap = ref(false)

let abortController: AbortController | null = null

// NPC 目标选择：空字符串 = 对 DM 说话
const targetNpc = ref('')

// 角色选择
const activeCharId = ref('')
const selectedCharId = ref<string | null>(null)

// NPC 快捷栏
const npcs = computed(() => characters.value.filter(c => c.characterType === 'NPC' || c.characterType === 'PARTNER'))
const playerChars = computed(() => characters.value.filter(c => c.characterType === 'PLAYER' || c.characterType === 'PARTNER'))
const dmCharacters = computed(() => characters.value.filter(c => c.characterType === 'DM'))

// 自动选择默认主角（必须在 playerChars 定义之后）
watch(playerChars, (chars) => {
  if (!activeCharId.value && chars.length > 0) {
    // 优先选择 PLAYER 类型，否则选第一个
    const player = chars.find(c => c.characterType === 'PLAYER')
    activeCharId.value = player?.characterId || chars[0].characterId
  }
}, { immediate: true })

const filteredCharacters = computed(() => {
  switch (charTab.value) {
    case 'dm': return characters.value.filter(c => c.characterType === 'DM')
    case 'partner': return characters.value.filter(c => c.characterType === 'PARTNER')
    case 'player': return characters.value.filter(c => c.characterType === 'PLAYER')
    default: return characters.value
  }
})

const currentSessionTitle = computed(() => {
  const s = sessions.value.find(s => s.sessionId === sessionId.value)
  return s ? s.title : 'DND 龙与地下城'
})

// ==================== 对话框 ====================

const sessionDialogVisible = ref(false)
const newSession = ref({ title: '', dmCharacterId: '', playerCharacterId: '', worldSetting: '' })

const charDialogVisible = ref(false)
const isEditingChar = ref(false)
const newChar = ref<Partial<DndCharacter>>({
  type: 'PARTNER',
  name: '',
  avatar: '',
  race: '',
  characterClass: '',
  level: 1,
  strength: 10,
  dexterity: 10,
  constitution: 10,
  intelligence: 10,
  wisdom: 10,
  charisma: 10,
  maxHp: 10,
  currentHp: 10,
  armorClass: 10,
  speed: 30,
  gold: 0,
  systemPrompt: '',
  description: '',
  backstory: '',
  equipment: '',
  backpack: ''
})

// 召唤AI角色对话框
const summonAiDialogVisible = ref(false)
const aiCharacters = ref<AiCharacter[]>([])
const summonAiLoading = ref(false)
const summonScene = ref('')

// 骰子系统
const diceHistoryOpen = ref(false)
const diceHistoryRef = ref<InstanceType<typeof DndDiceHistory> | null>(null)
const diceHistoryCount = ref(0)

// AI 感知状态
const showAiState = ref(false)
const aiGameState = ref('')
const aiStateLoading = ref(false)

async function refreshAiState() {
  if (!sessionId.value) return
  aiStateLoading.value = true
  try {
    const res = await dndApi.getGameState(sessionId.value)
    if (res.data?.gameState) {
      aiGameState.value = res.data.gameState
    }
  } catch (e) {
    console.error('获取AI状态失败:', e)
  } finally {
    aiStateLoading.value = false
  }
}

// 当打开 AI 状态面板时自动刷新
watch(showAiState, (val) => {
  if (val && !aiGameState.value) {
    refreshAiState()
  }
})

function toggleDiceHistory() {
  diceHistoryOpen.value = !diceHistoryOpen.value
}

function onDiceRollAdded() {
  diceHistoryCount.value++
  // 刷新历史记录
  if (diceHistoryRef.value) {
    diceHistoryRef.value.loadHistory()
  }
}

// ==================== 种族/职业列表 ====================

const races = ['人类', '精灵', '矮人', '半精灵', '半身人', '侏儒', '半兽人', '提夫林', '龙裔']
const classes = ['战士', '法师', '牧师', '游侠', '盗贼', '圣骑士', '吟游诗人', '德鲁伊', '武僧', '野蛮人', '术士', '邪术师']

// ==================== 辅助函数 ====================

// 计算属性调整值
function getMod(val: number | undefined): number {
  if (!val) return 0
  return Math.floor((val - 10) / 2)
}
function getModStr(val: number | undefined): string {
  const mod = getMod(val)
  return mod >= 0 ? `+${mod}` : `${mod}`
}

// ==================== 导航 ====================

function goToHall() {
  router.push('/dnd')
}

function switchSession(newSessionId: string) {
  router.push(`/dnd/adventure/${newSessionId}`)
}

// ==================== 生命周期 ====================

let systemEventSource: EventSource | null = null

function connectSystemSSE(sessionId: string) {
  // 关闭旧连接
  if (systemEventSource) {
    systemEventSource.close()
    systemEventSource = null
  }
  
  const baseUrl = import.meta.env.VITE_API_URL || ''
  const url = `${baseUrl}/api/dnd/sessions/${sessionId}/subscribe`
  
  systemEventSource = new EventSource(url)
  
  systemEventSource.onmessage = (event) => {
    try {
      const data = JSON.parse(event.data)
      // 忽略AI回复消息（由handleSend处理），只处理系统通知
      if (data.characterType === 'SYSTEM' && data.content) {
        messages.value.push({
          characterId: 'SYSTEM',
          characterName: '系统',
          characterType: 'SYSTEM',
          content: data.content,
          loading: false
        })
        nextTick(() => scrollToBottom())
      }
    } catch (e) {
      // ignore parse errors
    }
  }
  
  systemEventSource.onerror = () => {
    console.log('[系统通知SSE] 连接断开，将在3秒后重连...')
    systemEventSource?.close()
    systemEventSource = null
    // 3秒后重连，使用传入的sessionId参数
    setTimeout(() => {
      if (sessionId) {
        connectSystemSSE(sessionId)
      }
    }, 3000)
  }
  
  console.log('[系统通知SSE] 已连接')
}

function disconnectSystemSSE() {
  if (systemEventSource) {
    systemEventSource.close()
    systemEventSource = null
    console.log('[系统通知SSE] 已断开')
  }
}

onMounted(async () => {
  await Promise.all([
    dndStore.loadSessions(),
    dndStore.loadCharacters()
  ])
  await dndStore.initialize(sessionId.value)
  await loadMessages(sessionId.value)
  // 连接系统通知SSE
  connectSystemSSE(sessionId.value)
})

// 监听路由变化，切换会话
watch(sessionId, async (newId, oldId) => {
  if (newId && newId !== oldId) {
    messages.value = []
    isLoading.value = false
    if (abortController) { abortController.abort(); abortController = null }
    await dndStore.initialize(newId)
    await loadMessages(newId)
    // 切换SSE连接
    connectSystemSSE(newId)
  }
})

onUnmounted(() => {
  if (abortController) abortController.abort()
  disconnectSystemSSE()
})

// ==================== 冒险管理 ====================

function openCreateSession() {
  newSession.value = { title: '', dmCharacterId: '', playerCharacterId: '', worldSetting: '' }
  sessionDialogVisible.value = true
}

async function createSession() {
  try {
    const res = await request.post('/dnd/sessions', newSession.value)
    if (res.data.code === 200) {
      ElMessage.success('冒险创建成功')
      sessionDialogVisible.value = false
      await dndStore.loadSessions()
      const s = res.data.data
      if (s?.sessionId) {
        router.push(`/dnd/adventure/${s.sessionId}`)
      }
    }
  } catch (e: any) { ElMessage.error('创建失败: ' + (e.message || '未知错误')) }
}

async function confirmDeleteSession(session: DndSession) {
  await ElMessageBox.confirm(`确定要删除冒险「${session.title}」吗？此操作不可恢复。`, '删除确认', {
    confirmButtonText: '删除',
    cancelButtonText: '取消',
    type: 'warning'
  })
  try {
    await request.delete(`/dnd/sessions/${session.sessionId}`)
    ElMessage.success('删除成功')
    await dndStore.loadSessions()
    if (sessionId.value === session.sessionId) {
      router.push('/dnd')
    }
  } catch (e: any) { ElMessage.error('删除失败') }
}

function statusLabel(status: string): string {
  const map: Record<string, string> = { ACTIVE: '进行中', PAUSED: '已暂停', ENDED: '已结束' }
  return map[status] || status
}

function getDmName(dmCharacterId: string): string {
  const c = characters.value.find(ch => ch.characterId === dmCharacterId)
  return c?.name || ''
}

// ==================== 角色管理 ====================

function getTypeLabel(type: string): string {
  const map: Record<string, string> = { 'DM': 'DM', 'PARTNER': '伙伴', 'PLAYER': '主角', 'NPC': 'NPC' }
  return map[type] || type
}

function getTypeName(type: string): string {
  const map: Record<string, string> = { 'DM': 'DM（地下城主持人）', 'PARTNER': '伙伴NPC', 'PLAYER': '玩家角色' }
  return map[type] || type
}

function selectChar(c: DndCharacter) {
  selectedCharId.value = selectedCharId.value === c.characterId ? null : c.characterId
  // 选中角色后自动切换到详情 Tab
  if (selectedCharId.value) {
    detailChar.value = c
    panelTab.value = 'detail'
  } else {
    detailChar.value = null
  }
}

function openCreateCharDialog(type: 'DM' | 'PARTNER' | 'PLAYER') {
  isEditingChar.value = false

  // 预设主角模板：银灰猫耳少女
  const playerTemplate = type === 'PLAYER' ? {
    name: '银月',
    avatar: '',
    race: '提夫林（Tiefling）',
    characterClass: '术士',
    level: 3,
    strength: 8,
    dexterity: 14,
    constitution: 12,
    intelligence: 10,
    wisdom: 11,
    charisma: 16,
    maxHp: 22,
    currentHp: 22,
    armorClass: 13,
    speed: 30,
    gold: 25,
    systemPrompt: '神秘而优雅的提夫林术士，冷静理性但内心善良。说话简洁有力，对魔法有深刻的理解。',
    description: '黑色猫耳，银灰色波浪长发及腰，琥珀色眼眸。身穿黑色露肩连衣裙配红色丝绸腰带，脚踩黑色长靴。颈间佩戴一枚散发微光的红宝石吊坠。',
    backstory: '出生于阴影位面边缘的银月，自幼便能感知到异界的气息。在导师的指引下，她学会了驾驭与生俱来的术士力量，立志揭开多元宇宙的秘密。',
    equipment: '短剑、镶红宝石的魔杖、旅行斗篷',
    backpack: '治疗药水 x2, 法术书, 火折子, 绳索'
  } : {}

  newChar.value = {
    type,
    sessionId: sessionId.value,  // 关联到当前冒险会话
    name: '',
    avatar: '',
    race: '',
    characterClass: '',
    level: 1,
    strength: 10,
    dexterity: 10,
    constitution: 10,
    intelligence: 10,
    wisdom: 10,
    charisma: 10,
    maxHp: 10,
    currentHp: 10,
    armorClass: 10,
    speed: 30,
    gold: 0,
    systemPrompt: '',
    description: '',
    backstory: '',
    equipment: '',
    backpack: '',
    ...playerTemplate
  }
  charDialogVisible.value = true
}

function openEditCharDialog(c: DndCharacter) {
  isEditingChar.value = true
  newChar.value = { ...c }
  charDialogVisible.value = true
}

// ==================== 召唤AI角色 ====================

const selectedAiChar = ref<AiCharacter | null>(null)

async function openSummonAiDialog() {
  summonAiDialogVisible.value = true
  selectedAiChar.value = null
  summonScene.value = ''
  try {
    const res = await aiCharacterApi.getAll({ type: 'PARTNER' })
    aiCharacters.value = res.data.data || []
  } catch (e) {
    ElMessage.error('加载AI角色失败')
  }
}

function selectAiChar(char: AiCharacter) {
  selectedAiChar.value = selectedAiChar.value?.characterId === char.characterId ? null : char
}

async function handleSummonAi() {
  if (!selectedAiChar.value) {
    ElMessage.warning('请选择一个AI角色')
    return
  }
  summonAiLoading.value = true
  try {
    // 调用召唤API获取角色信息
    const res = await aiCharacterApi.summon(selectedAiChar.value.characterId, summonScene.value)
    const summonData = res.data.data

    // 创建为DND角色（PARTNER类型）
    const charData: Partial<DndCharacter> = {
      type: 'PARTNER',
      sessionId: sessionId.value,  // 关联到当前冒险会话
      name: summonData.characterName,
      avatar: selectedAiChar.value.avatar,
      systemPrompt: summonData.systemPrompt,
      race: selectedAiChar.value.race,
      characterClass: selectedAiChar.value.characterClass,
      level: selectedAiChar.value.level,
      strength: selectedAiChar.value.strength,
      dexterity: selectedAiChar.value.dexterity,
      constitution: selectedAiChar.value.constitution,
      intelligence: selectedAiChar.value.intelligence,
      wisdom: selectedAiChar.value.wisdom,
      charisma: selectedAiChar.value.charisma,
      maxHp: selectedAiChar.value.maxHp,
      armorClass: selectedAiChar.value.armorClass,
      equipment: selectedAiChar.value.equipment
    }

    await request.post('/dnd/characters', charData)
    ElMessage.success(`${selectedAiChar.value.name} 已被召唤到冒险中！`)

    // 刷新角色列表
    await dndStore.loadCharacters()

    summonAiDialogVisible.value = false
  } catch (e: any) {
    ElMessage.error('召唤失败: ' + (e.message || '未知错误'))
  } finally {
    summonAiLoading.value = false
  }
}

async function saveCharacter() {
  try {
    if (isEditingChar.value && newChar.value.characterId) {
      await request.put(`/dnd/characters/${newChar.value.characterId}`, newChar.value)
      ElMessage.success('角色已保存')
    } else {
      await request.post('/dnd/characters', newChar.value)
      ElMessage.success('角色创建成功')
    }
    charDialogVisible.value = false
    await dndStore.loadCharacters()
  } catch (e: any) { ElMessage.error('操作失败: ' + (e.message || '未知错误')) }
}

async function confirmDeleteChar(c: DndCharacter) {
  await ElMessageBox.confirm(`确定要删除角色「${c.name}」吗？此操作不可恢复。`, '删除确认', {
    confirmButtonText: '删除',
    cancelButtonText: '取消',
    type: 'warning'
  })
  try {
    await request.delete(`/dnd/characters/${c.characterId}`)
    ElMessage.success('角色已删除')
    if (selectedCharId.value === c.characterId) {
      selectedCharId.value = null
    }
    await dndStore.loadCharacters()
  } catch (e: any) { ElMessage.error('删除失败') }
}

// ==================== 地图管理 ====================

function openMapGenerateDialog() {
  mapGeneratePrompt.value = ''
  mapGenerateDialogVisible.value = true
}

async function generateMap() {
  if (!mapGeneratePrompt.value.trim() || !sessionId.value) return
  isGeneratingMap.value = true
  try {
    await dndStore.generateMap(sessionId.value, mapGeneratePrompt.value)
    mapGenerateDialogVisible.value = false
    ElMessage.success('地图生成成功')
  } catch (e: any) {
    ElMessage.error('生成失败: ' + (e.message || '未知错误'))
  } finally {
    isGeneratingMap.value = false
  }
}

function triggerMapUpload() {
  // TODO: 实现地图上传
  ElMessage.info('地图上传功能开发中')
}

async function switchToMap(mapId: string) {
  await dndStore.setActiveMap(mapId)
  ElMessage.success('场景切换成功')
}

// ==================== 核心对话 ====================

async function handleSend(e?: Event) {
  if (e instanceof KeyboardEvent && e.shiftKey) return
  e?.preventDefault()
  const text = inputText.value.trim()
  if (!text || isLoading.value || !sessionId.value) return

  inputText.value = ''
  autoResize()
  isLoading.value = true
  streamCharCount.value = 0

  // 添加玩家消息
  const charName = activeCharId.value
    ? characters.value.find(c => c.characterId === activeCharId.value)?.name || username.value
    : username.value
  messages.value.push({ characterId: 'player', characterName: charName, characterType: 'PLAYER', content: text })
  await scrollToBottom()

  // 添加 AI loading 占位
  const aiMsg: DndMessage = { characterId: '', characterName: '', characterType: 'DM', content: '', loading: true }
  messages.value.push(aiMsg)
  await scrollToBottom()

  try {
    abortController = new AbortController()
    const token = localStorage.getItem('token')

    const url = targetNpc.value ? '/api/dnd/chat/npc' : '/api/dnd/chat'
    const body = targetNpc.value
      ? { sessionId: sessionId.value, npcCharacterId: targetNpc.value, message: text }
      : { sessionId: sessionId.value, message: text }

    const response = await fetch(url, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {})
      },
      body: JSON.stringify(body),
      signal: abortController.signal
    })

    if (!response.ok) throw new Error(`HTTP ${response.status}`)

    const reader = response.body?.getReader()
    if (!reader) throw new Error('无法获取响应流')

    const decoder = new TextDecoder()
    let buffer = ''
    let currentCharId = ''
    let currentCharName = ''
    let currentCharType = 'DM'
    let currentContent = ''
    let hasFlushed = false // 防止重复 flush

    function flushCurrentMsg() {
      if (!currentContent || hasFlushed) return
      hasFlushed = true
      aiMsg.characterId = currentCharId || ''
      aiMsg.characterName = currentCharName || ''
      aiMsg.characterType = (currentCharType || 'DM') as any
      aiMsg.content = currentContent
      aiMsg.loading = false
      scrollToBottom()
    }

    while (true) {
      const { done, value } = await reader.read()
      if (done) break

      const chunk = decoder.decode(value, { stream: true })
      buffer += chunk

      const lines = buffer.split('\n')
      buffer = lines.pop() || ''

      for (const line of lines) {
        const trimmed = line.trim()
        if (!trimmed || trimmed.startsWith(':')) continue
        if (!trimmed.startsWith('data:')) continue

        const data = trimmed.slice(5).trim()
        if (data === '[DONE]') continue

        try {
          const parsed = JSON.parse(data)
          if (parsed && parsed.content) {
            if (parsed.characterId && parsed.characterId !== currentCharId) {
              flushCurrentMsg()
              currentCharId = parsed.characterId
              currentCharName = parsed.characterName || 'DM'
              currentCharType = parsed.characterType || 'DM'
            }
            currentContent += parsed.content
            streamCharCount.value += parsed.content.length

            // 直接更新 aiMsg（它就是 messages.value 中的 loading 占位符引用）
            aiMsg.characterId = currentCharId || ''
            aiMsg.characterName = currentCharName || ''
            aiMsg.characterType = (currentCharType || 'DM') as any
            aiMsg.content = currentContent
            aiMsg.loading = false
            await scrollToBottom()
          }
        } catch {
          if (data && data.length > 0 && data !== 'unknown') {
            currentContent += data
            streamCharCount.value += data.length
            aiMsg.content = currentContent
            aiMsg.loading = false
            await scrollToBottom()
          }
        }
      }
    }

    // 处理 buffer 残留
    if (buffer.trim().startsWith('data:')) {
      const data = buffer.trim().slice(5).trim()
      if (data && data !== '[DONE]') {
        try {
          const parsed = JSON.parse(data)
          if (parsed?.content) {
            if (parsed.characterId && parsed.characterId !== currentCharId) flushCurrentMsg()
            currentContent += parsed.content
          }
        } catch {
          if (data && data !== 'unknown') currentContent += data
        }
      }
    }

    flushCurrentMsg()

    if (!aiMsg.content && !aiMsg.loading) {
      aiMsg.content = '（未收到回复，请检查 AI API Key 配置）'
      aiMsg.loading = false
    }

  } catch (err: any) {
    if (err.name === 'AbortError') {
      aiMsg.loading = false
      if (!aiMsg.content) aiMsg.content = '（已中止）'
      return
    }
    console.error('[DND] SSE 请求失败:', err)
    aiMsg.loading = false
    aiMsg.content = '请求失败: ' + (err.message || '未知错误')
  } finally {
    isLoading.value = false
    abortController = null
    await scrollToBottom()
  }
}

function stopGeneration() {
  if (abortController) { abortController.abort(); abortController = null }
  isLoading.value = false
}

function quickStart(text: string) {
  inputText.value = text
  handleSend()
}

// ==================== 工具函数 ====================

function getAvatarUrl(avatar: string) {
  if (!avatar) return ''
  if (avatar.startsWith('http')) return avatar
  return '/resources/avatars/' + avatar
}

function getCharacterAvatar(characterId: string): string {
  const c = characters.value.find(ch => ch.characterId === characterId)
  return c?.avatar ? getAvatarUrl(c.avatar) : ''
}

function getNpcName(npcId: string): string {
  const npc = characters.value.find(c => c.characterId === npcId)
  return npc?.name || ''
}

function renderMarkdown(text: string): string {
  if (!text) return ''
  return text
    .replace(/```(\w*)\n([\s\S]*?)```/g, '<pre><code class="lang-$1">$2</code></pre>')
    .replace(/`([^`]+)`/g, '<code>$1</code>')
    .replace(/^### (.+)$/gm, '<h3>$1</h3>')
    .replace(/^## (.+)$/gm, '<h2>$1</h2>')
    .replace(/^# (.+)$/gm, '<h1>$1</h1>')
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/\*(.+?)\*/g, '<em>$1</em>')
    .replace(/^- (.+)$/gm, '<li>$1</li>')
    .replace(/&lt;NPC:([^&]+)&gt;/g, '<span class="npc-tag">[$1]</span>')
    .replace(/\[NPC:([^\]]+)\]/g, '<span class="npc-tag">[$1]</span>')
    .replace(/\[\/NPC\]/g, '')
    .replace(/\n/g, '<br>')
}

function copyMessage(text: string) { navigator.clipboard.writeText(text).then(() => {}) }

function autoResize() {
  nextTick(() => {
    if (inputRef.value) {
      inputRef.value.style.height = 'auto'
      inputRef.value.style.height = Math.min(inputRef.value.scrollHeight, 200) + 'px'
    }
  })
}

async function scrollToBottom() {
  await nextTick()
  if (messagesArea.value) messagesArea.value.scrollTop = messagesArea.value.scrollHeight
}

async function loadMessages(sid: string) {
  try {
    const res = await request.get(`/dnd/sessions/${sid}/messages`)
    if (res.data.code === 200) {
      const data = res.data.data || []
      messages.value = data.map((m: any) => ({
        characterId: m.characterId,
        characterName: m.characterName,
        characterType: m.characterType,
        content: m.content
      }))
      await scrollToBottom()
    }
  } catch (e) { console.warn('加载消息失败', e) }
}
</script>

<style scoped>
.dnd-adventure {
  display: flex;
  height: 100%;
  background: var(--chat-bg);
  color: var(--text-primary);
  position: relative;
  overflow: hidden;
}

/* ==================== 主内容区域 ==================== */
.dnd-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
  height: 100%;
  overflow: hidden;
  transition: padding-left 0.3s ease;
}

.dnd-main.panel-collapsed {
  padding-left: 0;
}

/* 折叠面板按钮 */
.collapse-panel-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  background: var(--hover-bg);
  border: 1px solid var(--border-color);
  border-radius: 6px;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.15s;
  margin-left: 8px;
}

.collapse-panel-btn:hover {
  background: var(--hover-bg);
  color: var(--text-primary);
  border-color: var(--border-hover);
}

.dnd-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
}

/* 地图区域 - 右侧 */
.map-area {
  flex: 1;
  min-height: 300px;
  border-bottom: 1px solid var(--border-color);
  transition: all 0.3s ease;
  overflow: hidden;
}

.map-area.collapsed {
  min-height: 0;
  flex: 0;
  border-bottom: none;
}

/* 对话区域 - 底部 */
.chat-area {
  flex: 1;
  min-height: 300px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* 底部面板：战斗追踪 + 状态 */
.bottom-panels {
  flex-shrink: 0;
  display: flex;
  gap: 12px;
  padding: 12px;
  background: var(--panel-bg);
  border-top: 1px solid var(--border-color);
  max-height: 250px;
  overflow-y: auto;
}

/* ==================== 侧边面板 ==================== */
.dnd-panel-overlay {
  position: absolute; inset: 0;
  background: rgba(0,0,0,0.5); z-index: 20;
  opacity: 0; pointer-events: none;
  transition: opacity 0.25s ease;
  backdrop-filter: blur(2px);
}
.dnd-panel-overlay.visible { opacity: 1; pointer-events: auto; }

.dnd-panel {
  position: absolute; left: 0; top: 0; bottom: 0;
  width: 300px;
  background: var(--panel-bg);
  border-right: 1px solid var(--border-color);
  z-index: 30;
  transform: translateX(-100%);
  transition: transform 0.25s ease;
  display: flex; flex-direction: column;
}
.dnd-panel.open { transform: translateX(0); }

/* 折叠状态：面板缩小为窄条 */
.dnd-panel.collapsed {
  width: 48px;
  transform: translateX(0);
}
.dnd-panel.collapsed .panel-header,
.dnd-panel.collapsed .panel-tabs,
.dnd-panel.collapsed .panel-content {
  display: none;
}

/* 折叠状态下的窄条按钮 */
.collapsed-panel-bar {
  width: 48px;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  cursor: pointer;
  background: var(--panel-bg);
  color: var(--text-secondary);
  transition: all 0.15s;
  writing-mode: vertical-rl;
  text-orientation: mixed;
  font-size: 13px;
  font-weight: 500;
}

.collapsed-panel-bar:hover {
  background: var(--hover-bg);
  color: var(--text-primary);
}

.panel-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 16px;
  border-bottom: 1px solid var(--border-color);
}
.panel-title { font-size: 14px; font-weight: 600; color: #a78bfa; }

.close-panel-btn {
  display: flex; align-items: center; justify-content: center;
  background: none; border: none;
  color: var(--text-tertiary); cursor: pointer;
  padding: 4px; border-radius: 6px; transition: all 0.15s;
}
.close-panel-btn:hover { color: var(--text-primary); background: var(--hover-bg); }

.panel-tabs {
  display: flex; border-bottom: 1px solid var(--border-color);
}
.panel-tabs button {
  flex: 1; padding: 10px; background: none; border: none;
  color: var(--text-tertiary); font-size: 13px; font-weight: 500;
  cursor: pointer; border-bottom: 2px solid transparent; transition: all 0.15s;
}
.panel-tabs button.active { color: #a78bfa; border-bottom-color: #a78bfa; }
.panel-tabs button:hover { color: var(--text-primary); }

.panel-content { flex: 1; overflow-y: auto; padding: 0; }

.create-btn {
  display: flex; align-items: center; gap: 8px;
  margin: 12px 12px 6px; padding: 9px 12px;
  border-radius: 8px;
  background: rgba(167, 139, 250, 0.1);
  border: 1px solid rgba(167, 139, 250, 0.2);
  color: #a78bfa; cursor: pointer;
  font-size: 13px; font-weight: 500; transition: all 0.2s;
}
.create-btn:hover { background: rgba(167, 139, 250, 0.2); border-color: rgba(167, 139, 250, 0.4); }
.create-npc-btn { background: rgba(52, 211, 153, 0.1); border-color: rgba(52, 211, 153, 0.2); color: #34d399; }
.create-npc-btn:hover { background: rgba(52, 211, 153, 0.2); border-color: rgba(52, 211, 153, 0.4); }

.list-items { padding: 4px 8px; }

.list-item {
  display: flex; align-items: center; gap: 8px;
  padding: 9px 10px; border-radius: 8px;
  cursor: pointer; font-size: 13px;
  color: var(--text-tertiary); transition: all 0.15s;
}
.list-item:hover { background: var(--hover-bg); color: var(--text-primary); }
.list-item.active { background: var(--active-bg); color: var(--text-primary); }
.list-item-title { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.list-item-status {
  font-size: 10px; padding: 1px 6px; border-radius: 6px; font-weight: 500;
  background: var(--hover-bg); color: var(--text-tertiary);
}
.list-item-status.active { background: rgba(52, 211, 153, 0.15); color: #34d399; }
.list-item-status.paused { background: rgba(245, 158, 11, 0.15); color: #f59e0b; }
.list-item-status.ended { background: rgba(100, 116, 139, 0.15); color: #64748b; }

.char-item { cursor: default; }
.char-mini-avatar {
  width: 28px; height: 28px; border-radius: 8px;
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0; font-size: 12px; font-weight: 600; overflow: hidden;
}
.char-mini-avatar img { width: 100%; height: 100%; object-fit: cover; }
.char-mini-avatar.dm { background: rgba(167, 139, 250, 0.2); color: #a78bfa; }
.char-mini-avatar.npc { background: rgba(52, 211, 153, 0.2); color: #34d399; }
.char-mini-info { display: flex; flex-direction: column; min-width: 0; }
.char-mini-name { font-size: 13px; color: var(--text-primary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.char-mini-type { font-size: 11px; color: var(--text-tertiary); }

.list-empty { text-align: center; padding: 32px 16px; color: var(--text-muted); font-size: 13px; }

/* ==================== 主体 ==================== */
.dnd-body { flex: 1; display: flex; flex-direction: column; min-width: 0; height: 100%; }

/* 地图切换按钮 */
.map-toggle-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 5px 10px;
  border-radius: 6px;
  border: 1px solid var(--border-color);
  background: var(--hover-bg);
  color: var(--text-secondary);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.15s;
}

.map-toggle-btn:hover {
  border-color: rgba(167, 139, 250, 0.4);
  color: var(--text-primary);
}

.map-toggle-btn.active {
  background: rgba(167, 139, 250, 0.1);
  border-color: rgba(167, 139, 250, 0.3);
  color: #a78bfa;
}

/* 地图管理面板 */
.map-panel-actions {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 8px;
}

.map-item {
  padding: 8px !important;
}

.map-thumb {
  width: 48px;
  height: 32px;
  object-fit: cover;
  border-radius: 4px;
}

.map-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.map-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.map-size {
  font-size: 11px;
  color: var(--text-tertiary);
}

.active-badge {
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 4px;
  background: rgba(167, 139, 250, 0.15);
  color: #a78bfa;
  font-weight: 500;
}

/* 地图生成弹窗 */
.generate-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.form-hint {
  padding: 12px;
  background: var(--hover-bg);
  border-radius: 8px;
  font-size: 13px;
  color: var(--text-secondary);
}

.form-hint p {
  margin: 0 0 8px;
}

.form-hint .examples {
  font-weight: 500;
  margin-bottom: 4px;
}

.example-list {
  margin: 0;
  padding-left: 20px;
  font-size: 12px;
  color: var(--text-tertiary);
}

.example-list li {
  margin-bottom: 2px;
}

.generate-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

/* ==================== 工具栏 ==================== */
.dnd-toolbar {
  display: flex; align-items: center; gap: 8px;
  padding: 8px 16px;
  border-bottom: 1px solid var(--border-color);
  background: var(--panel-bg); flex-shrink: 0;
  flex-wrap: wrap;
}

.toggle-panel-btn {
  display: flex; align-items: center; justify-content: center;
  background: none; border: none;
  color: var(--text-tertiary); cursor: pointer;
  padding: 5px; border-radius: 6px; transition: all 0.15s;
}
.toggle-panel-btn:hover { color: #a78bfa; background: var(--hover-bg); }

.back-btn {
  display: flex; align-items: center; justify-content: center;
  background: none; border: none;
  color: var(--text-tertiary); cursor: pointer;
  padding: 5px; border-radius: 6px; transition: all 0.15s;
}
.back-btn:hover { color: #a78bfa; background: var(--hover-bg); }

.toolbar-title { font-size: 14px; font-weight: 600; color: var(--text-primary); white-space: nowrap; }

.model-badge {
  font-size: 10px; padding: 2px 7px; border-radius: 8px;
  background: rgba(167, 139, 250, 0.15); color: #a78bfa;
  font-weight: 500; white-space: nowrap;
}

.toolbar-spacer { flex: 1; }

/* NPC 快捷栏 */
.npc-quick-bar {
  display: flex; align-items: center; gap: 4px; flex-wrap: wrap;
}

.npc-quick-btn {
  display: flex; align-items: center; gap: 4px;
  padding: 3px 8px 3px 3px; border-radius: 16px;
  background: var(--hover-bg); border: 1px solid var(--border-color);
  cursor: pointer; transition: all 0.2s; color: var(--text-tertiary);
  font-size: 12px; white-space: nowrap;
}
.npc-quick-btn:hover { border-color: rgba(52, 211, 153, 0.4); color: var(--text-primary); }
.npc-quick-btn.active { background: rgba(52, 211, 153, 0.15); border-color: rgba(52, 211, 153, 0.5); color: #34d399; }

.npc-quick-avatar {
  width: 20px; height: 20px; border-radius: 50%;
  object-fit: cover;
}
.npc-quick-letter {
  width: 20px; height: 20px; border-radius: 50%;
  background: rgba(52, 211, 153, 0.2); color: #34d399;
  display: flex; align-items: center; justify-content: center;
  font-size: 10px; font-weight: 600;
}
.npc-quick-name { font-size: 12px; max-width: 60px; overflow: hidden; text-overflow: ellipsis; }

/* 流式进度 */
.stream-progress {
  display: flex; align-items: center; gap: 6px;
  font-size: 12px; color: #a78bfa;
  background: rgba(167, 139, 250, 0.1);
  padding: 3px 10px; border-radius: 12px;
  border: 1px solid rgba(167, 139, 250, 0.2);
}
.progress-dot {
  width: 6px; height: 6px; border-radius: 50%;
  background: #a78bfa; animation: pulse 1.2s infinite;
}
@keyframes pulse { 0%, 100% { opacity: 0.4; } 50% { opacity: 1; } }
.progress-text { font-weight: 500; }
.progress-chars { color: var(--text-tertiary); }

.stop-btn {
  display: flex; align-items: center; justify-content: center;
  background: var(--danger); border: none;
  color: white; cursor: pointer;
  width: 20px; height: 20px; border-radius: 50%; margin-left: 4px;
}

/* ==================== 消息区域 ==================== */
.messages-area {
  flex: 1;
  overflow-y: auto;
  padding: 0;
  min-height: 0;
}

.welcome-screen {
  display: flex; flex-direction: column; align-items: center;
  justify-content: center; height: 100%; padding: 32px 20px;
}
.welcome-logo { margin-bottom: 20px; }
.welcome-screen h2 { font-size: 18px; font-weight: 600; color: #a78bfa; margin-bottom: 6px; text-align: center; }
.welcome-screen p { font-size: 13px; color: var(--text-tertiary); margin-bottom: 28px; }

.quick-actions { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; max-width: 520px; width: 100%; }
.quick-card {
  display: flex; align-items: center; gap: 10px; padding: 12px;
  border-radius: 10px; background: var(--panel-bg);
  border: 1px solid var(--border-color); cursor: pointer; transition: all 0.2s;
}
.quick-card:hover { border-color: rgba(167, 139, 250, 0.4); background: var(--hover-bg); transform: translateY(-1px); }
.quick-icon {
  width: 34px; height: 34px; border-radius: 8px;
  background: rgba(167, 139, 250, 0.1);
  display: flex; align-items: center; justify-content: center;
  color: #a78bfa; flex-shrink: 0;
}
.quick-text { min-width: 0; }
.quick-text strong { display: block; font-size: 12px; color: var(--text-primary); margin-bottom: 2px; }
.quick-text span { font-size: 11px; color: var(--text-tertiary); display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

/* ==================== 消息样式 ==================== */
.message-row { padding: 16px 16px 6px; }
.message { display: flex; gap: 10px; max-width: 780px; margin: 0 auto; }

.message-avatar {
  width: 28px; height: 28px; border-radius: 8px;
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0; font-size: 11px; font-weight: 600; margin-top: 2px;
  overflow: hidden;
}
.message-avatar img { width: 100%; height: 100%; object-fit: cover; }

.user-avatar { background: linear-gradient(135deg, #6366f1, #a78bfa); color: white; }

.char-avatar {
  border: 1px solid var(--border-light);
}
.char-avatar.dm { background: rgba(167, 139, 250, 0.15); }
.char-avatar.npc { background: rgba(52, 211, 153, 0.15); }

.message-content { flex: 1; min-width: 0; }

.message-name {
  font-size: 11px; font-weight: 600; color: var(--text-tertiary);
  margin-bottom: 4px; display: flex; align-items: center; gap: 6px;
}
.message-name.dm { color: #a78bfa; }
.message-name.npc { color: #34d399; }
.user-name { color: var(--text-tertiary); }

.name-tag {
  font-size: 9px; padding: 1px 5px; border-radius: 4px; font-weight: 500;
}
.name-tag.dm { background: rgba(167, 139, 250, 0.15); color: #a78bfa; }
.name-tag.npc { background: rgba(52, 211, 153, 0.15); color: #34d399; }

.message-bubble {
  padding: 10px 14px; border-radius: 12px;
  font-size: 14px; line-height: 1.7; word-break: break-word;
}
.user-bubble { background: var(--active-bg); color: var(--text-primary); border-top-left-radius: 4px; }
.ai-bubble { color: var(--text-primary); background: transparent; padding: 4px 0; }

/* 系统消息样式 */
.system-message {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 8px 0;
  opacity: 0.9;
}
.system-icon {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: rgba(245, 158, 11, 0.15);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.system-name {
  color: #f59e0b !important;
  font-size: 12px !important;
  font-weight: 600 !important;
}
.system-bubble {
  background: rgba(245, 158, 11, 0.1) !important;
  border: 1px solid rgba(245, 158, 11, 0.2) !important;
  color: #fbbf24 !important;
  font-size: 13px !important;
  padding: 8px 12px !important;
  border-radius: 12px !important;
  border-top-left-radius: 4px !important;
}

.ai-bubble :deep(h1), .ai-bubble :deep(h2), .ai-bubble :deep(h3) {
  color: var(--text-primary); font-weight: 600; margin: 12px 0 6px;
}
.ai-bubble :deep(h3) { font-size: 15px; }
.ai-bubble :deep(strong) { color: var(--text-primary); font-weight: 600; }
.ai-bubble :deep(code) {
  background: var(--active-bg); padding: 2px 6px; border-radius: 4px;
  font-family: 'JetBrains Mono', 'Consolas', monospace; font-size: 13px; color: #a78bfa;
}
.ai-bubble :deep(pre) {
  background: var(--code-bg); border: 1px solid var(--border-color);
  border-radius: 10px; padding: 14px; overflow-x: auto; margin: 10px 0;
}
.ai-bubble :deep(pre code) { background: none; padding: 0; color: var(--text-primary); font-size: 13px; line-height: 1.6; }
.ai-bubble :deep(li) { margin-left: 20px; list-style: disc; margin-bottom: 4px; }
.ai-bubble :deep(.npc-tag) {
  color: #34d399; font-weight: 600;
  background: rgba(52, 211, 153, 0.1); padding: 1px 6px; border-radius: 4px;
}

.message-actions { display: flex; gap: 4px; margin-top: 6px; opacity: 0; transition: opacity 0.15s; }
.message-row:hover .message-actions { opacity: 1; }

.action-btn {
  background: none; border: 1px solid var(--border-color);
  border-radius: 6px; padding: 5px; color: var(--text-tertiary);
  cursor: pointer; display: flex; align-items: center; transition: all 0.15s;
}
.action-btn:hover { color: #a78bfa; border-color: rgba(167, 139, 250, 0.4); background: var(--hover-bg); }

.typing-indicator { display: flex; gap: 4px; padding: 8px 0; }
.typing-indicator span {
  width: 6px; height: 6px; border-radius: 50%;
  background: var(--text-tertiary); animation: typing 1.4s infinite;
}
.typing-indicator span:nth-child(2) { animation-delay: 0.2s; }
.typing-indicator span:nth-child(3) { animation-delay: 0.4s; }
@keyframes typing { 0%, 60%, 100% { opacity: 0.3; transform: translateY(0); } 30% { opacity: 1; transform: translateY(-4px); } }

/* ==================== 输入区域 ==================== */
.input-area {
  padding: 10px 16px 14px;
  flex-shrink: 0;
  padding-bottom: max(14px, env(safe-area-inset-bottom));
  background: var(--chat-bg);
}

.input-target {
  max-width: 780px; margin: 0 auto 6px;
  display: flex; align-items: center; justify-content: center; gap: 6px;
  font-size: 12px; color: #34d399;
  background: rgba(52, 211, 153, 0.1);
  padding: 4px 12px; border-radius: 12px;
  border: 1px solid rgba(52, 211, 153, 0.2);
}
.input-target button {
  display: flex; align-items: center; justify-content: center;
  background: none; border: none; color: #34d399; cursor: pointer;
  padding: 2px; border-radius: 4px;
}
.input-target button:hover { background: rgba(52, 211, 153, 0.2); }

.input-wrapper {
  max-width: 780px; margin: 0 auto;
  display: flex; align-items: flex-end; gap: 8px;
  background: var(--panel-bg);
  border: 1px solid var(--border-color);
  border-radius: 12px; padding: 8px 12px;
  transition: border-color 0.2s;
}
.input-wrapper:focus-within { border-color: rgba(167, 139, 250, 0.4); }

.input-wrapper textarea {
  flex: 1; background: none; border: none; outline: none;
  color: var(--text-primary); font-size: 14px; line-height: 1.5;
  resize: none; max-height: 200px; font-family: inherit;
}
.input-wrapper textarea::placeholder { color: var(--text-tertiary); }

.send-btn, .stop-send-btn {
  width: 34px; height: 34px; border-radius: 8px;
  border: none; cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0; transition: all 0.2s;
}
.send-btn { background: var(--active-bg); color: var(--text-tertiary); }
.send-btn.active { background: #a78bfa; color: white; }
.send-btn:disabled { cursor: not-allowed; }
.send-btn.active:hover { opacity: 0.85; }
.stop-send-btn { background: var(--danger); color: white; }
.stop-send-btn:hover { opacity: 0.85; }

.input-hint { text-align: center; font-size: 11px; color: var(--text-muted); margin-top: 5px; }

/* ==================== 角色详情面板 ==================== */
.char-detail-panel {
  padding: 0;
}

.detail-avatar-section {
  display: flex;
  gap: 14px;
  padding: 16px;
  border-bottom: 1px solid var(--border-color);
  align-items: flex-start;
}

.detail-avatar {
  width: 72px;
  height: 72px;
  border-radius: 12px;
  overflow: hidden;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  font-weight: 700;
  background: linear-gradient(135deg, #4f46e5, #7c3aed);
  color: white;
}

.detail-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.detail-avatar.dm { background: linear-gradient(135deg, #ef4444, #dc2626); }
.detail-avatar.player { background: linear-gradient(135deg, #22c55e, #16a34a); }
.detail-avatar.partner { background: linear-gradient(135deg, #3b82f6, #2563eb); }
.detail-avatar.npc { background: linear-gradient(135deg, #f59e0b, #d97706); }

.detail-basic-info {
  flex: 1;
  min-width: 0;
}

.detail-name {
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
  margin: 0 0 8px 0;
  word-break: break-word;
}

.detail-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 6px;
}

.detail-tag {
  font-size: 11px;
  padding: 3px 8px;
  border-radius: 6px;
  font-weight: 500;
}

.detail-tag.type { background: rgba(167, 139, 250, 0.2); color: #a78bfa; }
.detail-tag.race { background: rgba(59, 130, 246, 0.2); color: #60a5fa; }
.detail-tag.class { background: rgba(34, 197, 94, 0.2); color: #4ade80; }
.detail-tag.level { background: rgba(251, 146, 60, 0.2); color: #fb923c; }

.detail-alignment {
  font-size: 12px;
  color: var(--text-tertiary);
}

.detail-section {
  padding: 14px 16px;
  border-bottom: 1px solid var(--border-color);
}

.detail-section:last-child {
  border-bottom: none;
}

.detail-section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary);
  margin: 0 0 10px 0;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.detail-section-title svg {
  color: var(--accent);
}

/* 属性网格 */
.attr-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}

.attr-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 8px 6px;
  border-radius: 8px;
  background: var(--hover-bg);
}

.attr-name {
  font-size: 10px;
  color: var(--text-muted);
  margin-bottom: 2px;
}

.attr-value {
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
  line-height: 1;
}

.attr-modifier {
  font-size: 11px;
  color: #a78bfa;
  font-weight: 500;
  margin-top: 2px;
}

/* 战斗属性 */
.combat-stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
}

.combat-stat {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 10px 6px;
  border-radius: 8px;
  background: var(--hover-bg);
}

.stat-label {
  font-size: 10px;
  color: var(--text-muted);
  margin-bottom: 4px;
  text-transform: uppercase;
}

.stat-value {
  font-size: 14px;
  font-weight: 700;
  color: var(--text-primary);
}

.stat-value.hp { color: #ef4444; }
.stat-value.ac { color: #3b82f6; }
.stat-value.speed { color: #22c55e; }

/* 详情文本 */
.detail-text {
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.6;
  margin: 0;
  white-space: pre-wrap;
  word-break: break-word;
}

.detail-text.ai-prompt {
  background: var(--hover-bg);
  padding: 10px;
  border-radius: 8px;
  font-family: monospace;
  font-size: 12px;
  max-height: 120px;
  overflow-y: auto;
}

/* 背包和装备 */
.inventory-list,
.equipment-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.inventory-item,
.equipment-item {
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 12px;
  background: var(--hover-bg);
  color: var(--text-secondary);
  border: 1px solid var(--border-color);
}

.equipment-item {
  background: rgba(167, 139, 250, 0.1);
  border-color: rgba(167, 139, 250, 0.3);
  color: #a78bfa;
}

.detail-empty {
  font-size: 12px;
  color: var(--text-muted);
  font-style: italic;
}

/* 空状态 */
.detail-empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 24px;
  color: var(--text-muted);
  text-align: center;
}

.detail-empty-state svg {
  opacity: 0.4;
  margin-bottom: 12px;
}

.detail-empty-state p {
  font-size: 14px;
  margin: 0 0 4px 0;
}

.detail-empty-state span {
  font-size: 12px;
  opacity: 0.7;
}

/* ==================== 滚动条 ==================== */
.messages-area::-webkit-scrollbar, .panel-content::-webkit-scrollbar { width: 4px; }
.messages-area::-webkit-scrollbar-track, .panel-content::-webkit-scrollbar-track { background: transparent; }
.messages-area::-webkit-scrollbar-thumb, .panel-content::-webkit-scrollbar-thumb {
  background: var(--border-light); border-radius: 2px;
}

/* ==================== AI 感知状态面板 ==================== */
.ai-state-panel {
  background: var(--panel-bg);
  border-bottom: 1px solid var(--border-color);
  padding: 12px 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  max-height: 300px;
  overflow: hidden;
}

.ai-state-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.ai-state-header h4 {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary);
}

.ai-state-header h4 svg {
  color: var(--accent);
}

.ai-state-close {
  background: none;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.ai-state-close:hover {
  background: var(--hover-bg);
  color: var(--text-primary);
}

.ai-state-content {
  flex: 1;
  overflow-y: auto;
  background: var(--bg-primary);
  border-radius: 8px;
  padding: 12px;
}

.ai-state-content pre {
  margin: 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-secondary);
  white-space: pre-wrap;
  word-break: break-word;
  font-family: inherit;
}

.ai-state-loading,
.ai-state-empty {
  text-align: center;
  padding: 20px;
  color: var(--text-muted);
  font-size: 13px;
}

.ai-state-refresh {
  align-self: flex-end;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 6px;
  background: var(--hover-bg);
  border: 1px solid var(--border-color);
  color: var(--text-secondary);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.ai-state-refresh:hover {
  background: var(--accent-bg);
  border-color: rgba(167, 139, 250, 0.4);
  color: var(--accent);
}

/* AI 状态按钮 */
.ai-state-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 10px;
  border-radius: 6px;
  background: var(--hover-bg);
  border: 1px solid var(--border-color);
  color: var(--text-secondary);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.ai-state-btn:hover,
.ai-state-btn.active {
  background: var(--accent-bg);
  border-color: rgba(167, 139, 250, 0.4);
  color: var(--accent);
}

/* ==================== 响应式 ==================== */
@media (max-width: 768px) {
  .quick-actions { grid-template-columns: 1fr; gap: 8px; }
  .message-row { padding: 12px 10px 4px; }
  .message { gap: 8px; }
  .message-avatar { width: 26px; height: 26px; font-size: 10px; }
  .message-bubble { padding: 8px 10px; font-size: 14px; border-radius: 10px; }
  .message-actions { opacity: 1; }
  .npc-quick-bar { gap: 2px; }
  .npc-quick-btn { padding: 2px 6px 2px 2px; }
  
  /* 工具栏移动端适配 */
  .dnd-toolbar { padding: 8px 10px; gap: 6px; flex-wrap: wrap; }
  .toolbar-title { font-size: 14px; max-width: 100px; overflow: hidden; text-overflow: ellipsis; }
  .active-char-selector { width: 100%; justify-content: flex-start; }
  .char-select { font-size: 13px; padding: 6px 10px; }
  .npc-quick-bar { gap: 4px; }
  .npc-quick-btn { padding: 4px 8px; font-size: 11px; }
  
  /* 侧边管理面板移动端 */
  .side-panel { width: 100%; max-height: 40vh; }
  
  /* 冒险工具栏移动端 */
  .adventure-toolbar { padding: 8px 10px; gap: 6px; }
  .back-btn { padding: 8px; }
  .back-btn span { display: none; }
  
  /* 召唤角色列表移动端 */
  .ai-characters-list { max-height: 250px; }
  .ai-char-item { padding: 10px; }
  .ai-char-avatar { width: 36px; height: 36px; }
  .ai-char-name { font-size: 13px; }
  
  /* 输入区域移动端 */
  .input-area { padding: 8px; }
  .input-wrapper textarea { font-size: 16px; min-height: 50px; }
  
  /* 骰子工具栏移动端 */
  .dice-toolbar { padding: 6px 10px; gap: 8px; }
  .dice-btn { width: 40px; height: 40px; font-size: 14px; }
  .dice-btn.d4 { font-size: 12px; }
  
  /* 战斗追踪器移动端 */
  .combat-tracker { padding: 10px; }
  .combat-header { font-size: 13px; }
  .combatant-item { padding: 8px 10px; }
  
  /* 开始战斗按钮移动端 */
  .combat-start-btn {
    width: 100%;
    padding: 12px 16px;
    font-size: 14px;
    margin-top: 10px;
  }
}

/* ==================== 整合后的新样式 ==================== */

/* 冒险列表项 */
.session-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 8px;
}

.session-icon {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.session-icon.active { background: rgba(52, 211, 153, 0.15); color: #34d399; }
.session-icon.paused { background: rgba(245, 158, 11, 0.15); color: #f59e0b; }
.session-icon.ended { background: rgba(100, 116, 139, 0.15); color: #64748b; }

.session-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.session-title {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-dm {
  font-size: 11px;
  color: var(--text-tertiary);
}

.session-status {
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 6px;
  font-weight: 500;
  flex-shrink: 0;
}

.session-status.active { background: rgba(52, 211, 153, 0.15); color: #34d399; }
.session-status.paused { background: rgba(245, 158, 11, 0.15); color: #f59e0b; }
.session-status.ended { background: rgba(100, 116, 139, 0.15); color: #64748b; }

.session-delete-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  border-radius: 6px;
  background: none;
  border: none;
  color: var(--text-tertiary);
  cursor: pointer;
  transition: all 0.15s;
  opacity: 0;
}

.session-item:hover .session-delete-btn { opacity: 1; }
.session-delete-btn:hover { color: #ef4444; background: rgba(239, 68, 68, 0.1); }

/* 创建冒险按钮 */
.create-adventure-btn {
  background: linear-gradient(135deg, rgba(167, 139, 250, 0.15), rgba(99, 102, 241, 0.1));
  border-color: rgba(167, 139, 250, 0.3);
  color: #a78bfa;
}

.create-adventure-btn:hover {
  background: linear-gradient(135deg, rgba(167, 139, 250, 0.25), rgba(99, 102, 241, 0.15));
  border-color: rgba(167, 139, 250, 0.5);
}

/* 角色 Tab 过滤 */
.char-tabs {
  display: flex;
  gap: 4px;
  padding: 8px 12px;
  border-bottom: 1px solid var(--border-color);
}

.char-tabs button {
  flex: 1;
  padding: 6px 8px;
  border-radius: 6px;
  background: none;
  border: none;
  color: var(--text-tertiary);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.15s;
}

.char-tabs button:hover { color: var(--text-primary); background: var(--hover-bg); }
.char-tabs button.active { color: #a78bfa; background: rgba(167, 139, 250, 0.1); }

/* 角色操作按钮组 */
.char-actions {
  display: flex;
  gap: 6px;
  padding: 8px 12px;
  border-bottom: 1px solid var(--border-color);
}

.char-actions .create-btn {
  flex: 1;
  justify-content: center;
  font-size: 12px;
  padding: 6px 8px;
}

.create-btn.dm {
  background: rgba(167, 139, 250, 0.1);
  border-color: rgba(167, 139, 250, 0.25);
  color: #a78bfa;
}
.create-btn.dm:hover { background: rgba(167, 139, 250, 0.2); border-color: rgba(167, 139, 250, 0.4); }

.create-btn.npc {
  background: rgba(52, 211, 153, 0.1);
  border-color: rgba(52, 211, 153, 0.25);
  color: #34d399;
}
.create-btn.npc:hover { background: rgba(52, 211, 153, 0.2); border-color: rgba(52, 211, 153, 0.4); }

.create-btn.player {
  background: rgba(59, 130, 246, 0.1);
  border-color: rgba(59, 130, 246, 0.25);
  color: #3b82f6;
}
.create-btn.player:hover { background: rgba(59, 130, 246, 0.2); border-color: rgba(59, 130, 246, 0.4); }

/* 角色列表项 */
.char-item {
  position: relative;
  cursor: pointer;
}

.char-item.selected {
  background: rgba(167, 139, 250, 0.1);
  border: 1px solid rgba(167, 139, 250, 0.3);
  border-radius: 8px;
}

.char-level {
  font-size: 10px;
  padding: 2px 5px;
  border-radius: 4px;
  background: var(--hover-bg);
  color: var(--text-tertiary);
  font-weight: 500;
  flex-shrink: 0;
}

.char-actions-btns {
  display: none;
  gap: 4px;
  flex-shrink: 0;
}

.char-item:hover .char-actions-btns { display: flex; }

.char-edit-btn, .char-delete-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: 4px;
  background: none;
  border: none;
  cursor: pointer;
  transition: all 0.15s;
}

.char-edit-btn { color: var(--text-tertiary); }
.char-edit-btn:hover { color: #a78bfa; background: rgba(167, 139, 250, 0.1); }
.char-delete-btn { color: var(--text-tertiary); }
.char-delete-btn:hover { color: #ef4444; background: rgba(239, 68, 68, 0.1); }

/* 当前角色选择器 */
.active-char-selector {
  display: flex;
  align-items: center;
  gap: 6px;
}

.selector-label {
  font-size: 12px;
  color: var(--text-tertiary);
}

.char-select {
  padding: 4px 8px;
  border-radius: 6px;
  border: 1px solid var(--border-color);
  background: var(--hover-bg);
  color: var(--text-primary);
  font-size: 12px;
  cursor: pointer;
}

.char-select:focus {
  outline: none;
  border-color: rgba(167, 139, 250, 0.4);
}

/* 工具栏返回按钮文字 */
.back-btn span {
  font-size: 12px;
  margin-left: 4px;
}

/* 地图面板操作 */
.map-panel-actions {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 8px 12px;
  border-bottom: 1px solid var(--border-color);
}

/* 空状态样式增强 */
.list-empty {
  text-align: center;
  padding: 24px 16px;
}

.list-empty p {
  font-size: 13px;
  color: var(--text-primary);
  margin: 0 0 4px;
}

.list-empty span {
  font-size: 12px;
  color: var(--text-tertiary);
}

/* 角色头像类型样式 */
.char-mini-avatar.dm { background: rgba(167, 139, 250, 0.2); color: #a78bfa; }
.char-mini-avatar.npc { background: rgba(52, 211, 153, 0.2); color: #34d399; }
.char-mini-avatar.partner { background: rgba(52, 211, 153, 0.2); color: #34d399; }
.char-mini-avatar.player { background: rgba(59, 130, 246, 0.2); color: #3b82f6; }

/* Panel tabs 样式增强 */
.panel-tabs button {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  font-size: 11px;
}

.panel-tabs button svg { width: 14px; height: 14px; }

/* 召唤AI角色按钮 */
.create-btn.ai-summon {
  background: rgba(168, 85, 247, 0.1);
  border-color: rgba(168, 85, 247, 0.25);
  color: #a855f7;
}
.create-btn.ai-summon:hover {
  background: rgba(168, 85, 247, 0.2);
  border-color: rgba(168, 85, 247, 0.4);
}

/* 召唤对话框样式 */
.summon-ai-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.summon-tip {
  color: var(--text-secondary);
  font-size: 13px;
  margin: 0;
}

.ai-characters-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 350px;
  overflow-y: auto;
}

.ai-char-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 8px;
  border: 1px solid var(--border-color);
  background: var(--panel-bg);
  cursor: pointer;
  transition: all 0.15s;
}

.ai-char-item:hover {
  border-color: rgba(168, 85, 247, 0.4);
  background: var(--hover-bg);
}

.ai-char-item.selected {
  border-color: #a855f7;
  background: rgba(168, 85, 247, 0.1);
}

.ai-char-avatar {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  background: rgba(168, 85, 247, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: 600;
  color: #a855f7;
  overflow: hidden;
  flex-shrink: 0;
}

.ai-char-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.ai-char-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.ai-char-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary);
}

.ai-char-detail {
  font-size: 12px;
  color: var(--text-tertiary);
}

.ai-char-stats {
  display: flex;
  gap: 8px;
  font-size: 12px;
  color: var(--text-secondary);
}

/* ==================== 骰子系统样式 ==================== */

/* 骰子按钮悬浮效果 */
.dice-bar .dice-btn {
  position: relative;
}

.dice-bar .dice-btn:hover::after {
  content: attr(title);
  position: absolute;
  bottom: 100%;
  left: 50%;
  transform: translateX(-50%);
  padding: 4px 8px;
  background: var(--panel-bg);
  border: 1px solid var(--border-color);
  border-radius: 4px;
  font-size: 11px;
  white-space: nowrap;
  z-index: 10;
  margin-bottom: 4px;
}

/* ==================== 角色创建表单样式 ==================== */

.char-create-form {
  max-height: 70vh;
  overflow-y: auto;
  padding-right: 8px;
}

.char-create-form::-webkit-scrollbar {
  width: 4px;
}

.char-create-form::-webkit-scrollbar-track {
  background: transparent;
}

.char-create-form::-webkit-scrollbar-thumb {
  background: var(--border-light);
  border-radius: 2px;
}

.form-row-group {
  display: grid;
  grid-template-columns: 1fr 1fr 80px;
  gap: 12px;
}

.form-section-title {
  font-size: 13px;
  font-weight: 600;
  color: #a78bfa;
  margin: 16px 0 10px;
  padding-bottom: 6px;
  border-bottom: 1px solid var(--border-color);
  display: flex;
  align-items: center;
  gap: 6px;
}

.form-section-title::before {
  content: '';
  width: 3px;
  height: 14px;
  background: #a78bfa;
  border-radius: 2px;
}

/* 属性网格 */
.ability-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  margin-bottom: 8px;
}

.ability-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 8px;
  border-radius: 8px;
  background: var(--hover-bg);
}

.ability-item label {
  font-size: 11px;
  color: var(--text-tertiary);
  font-weight: 500;
}

.ability-mod {
  font-size: 12px;
  font-weight: 600;
  color: #a78bfa;
  background: rgba(167, 139, 250, 0.15);
  padding: 2px 8px;
  border-radius: 10px;
}

/* 战斗属性网格 */
.combat-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.combat-grid .el-form-item {
  margin-bottom: 0;
}

.combat-grid .el-form-item__label {
  font-size: 12px;
  color: var(--text-tertiary);
  padding: 0 0 4px;
}

.char-create-form .el-form-item {
  margin-bottom: 14px;
}

.char-create-form .el-form-item__label {
  font-size: 13px;
  color: var(--text-secondary);
}

.char-create-form .el-input-number {
  width: 100%;
}

/* 移动端适配 */
@media (max-width: 600px) {
  .char-create-form {
    max-height: 60vh;
  }

  .form-row-group {
    grid-template-columns: 1fr 1fr;
  }

  .ability-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .combat-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>

<template>
  <div class="dnd-adventure">
    <!-- 左侧角色信息栏（固定） -->
    <aside class="left-sidebar" :class="{ collapsed: leftSidebarCollapsed }">
      <button class="sidebar-toggle" @click="toggleLeftSidebar">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <polyline points="15 18 9 12 15 6" v-if="!leftSidebarCollapsed"/>
          <polyline points="9 18 15 12 9 6" v-else/>
        </svg>
      </button>
      
      <div class="sidebar-content" v-if="!leftSidebarCollapsed">
        <!-- 角色基本信息 -->
        <div class="character-basic" v-if="displayCharacter">
          <div class="character-avatar-large" :class="getCharacterTypeClass(displayCharacter.characterType)">
            <img v-if="displayCharacter.avatar" :src="getAvatarUrl(displayCharacter.avatar)" alt="" />
            <span v-else>{{ displayCharacter.name?.charAt(0) }}</span>
          </div>
          <h3 class="character-name">{{ displayCharacter.name }}</h3>
          <div class="character-tags">
            <span class="tag" :class="'type-' + (displayCharacter.characterType?.toLowerCase() || 'unknown')">
              {{ getTypeLabel(displayCharacter.characterType) }}
            </span>
            <span class="tag race" v-if="displayCharacter.race">{{ displayCharacter.race }}</span>
            <span class="tag class" v-if="displayCharacter.characterClass">{{ displayCharacter.characterClass }}</span>
            <span class="tag level" v-if="displayCharacter.level">Lv.{{ displayCharacter.level }}</span>
          </div>
        </div>
        
        <!-- 主角经验条 -->
        <div class="exp-section" v-if="displayCharacter?.characterType === 'PLAYER'">
          <div class="exp-header">
            <span class="exp-label">经验值</span>
            <span class="exp-value">{{ displayCharacter.experience || 0 }} / {{ getNextLevelExp(displayCharacter.level) }}</span>
          </div>
          <div class="exp-bar">
            <div class="exp-fill" :style="{ width: getExpPercentage(displayCharacter) + '%' }"></div>
          </div>
        </div>
        
        <!-- NPC 关系状态 -->
        <div class="relation-section" v-if="displayCharacter && displayCharacter.characterType !== 'PLAYER' && displayCharacter.characterType !== 'DM'">
          <div class="relation-header">
            <span class="relation-label">关系</span>
            <span class="relation-value" :class="getRelationClass()">{{ getRelationText() }}</span>
          </div>
          
          <!-- 恋人状态 -->
          <div class="lover-status" v-if="charRelation?.relationType === 'LOVER'">
            <div class="lover-level">
              <span class="lover-level-name">{{ getLoverLevelName() }}</span>
              <span class="lover-status-tag">{{ charRelation.loverStatus || 'NORMAL' }}</span>
            </div>
            <div class="lover-stats">
              <span>印象值: {{ charRelation.impression || 0 }}</span>
            </div>
          </div>
          
          <!-- 亲密度/信任度 -->
          <div class="mini-progress" v-if="charRelation">
            <div class="mini-progress-header">
              <span>亲密度</span>
              <span>{{ charRelation.intimacy || 0 }}%</span>
            </div>
            <div class="mini-progress-bar">
              <div class="mini-progress-fill intimacy" :style="{ width: (charRelation.intimacy || 0) + '%' }"></div>
            </div>
          </div>
          
          <div class="mini-progress" v-if="charRelation">
            <div class="mini-progress-header">
              <span>信任度</span>
              <span>{{ charRelation.trust || 0 }}%</span>
            </div>
            <div class="mini-progress-bar">
              <div class="mini-progress-fill trust" :style="{ width: (charRelation.trust || 0) + '%' }"></div>
            </div>
          </div>
        </div>
        
        <!-- Tab 内容区域 -->
        <div class="tab-content-area">
          <!-- 基础 Tab -->
          <div v-if="sidebarTab === 'basic'" class="tab-panel">
            <div class="info-section">
              <div class="info-item">
                <span class="info-label">阵营</span>
                <span class="info-value">{{ displayCharacter?.alignment || '未设定' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">背景</span>
                <span class="info-value">{{ displayCharacter?.background || '未设定' }}</span>
              </div>
              <div class="info-item" v-if="displayCharacter?.age">
                <span class="info-label">年龄</span>
                <span class="info-value">{{ displayCharacter.age }}岁</span>
              </div>
            </div>
            
            <div class="description-section" v-if="displayCharacter?.description">
              <h4>外貌描述</h4>
              <p>{{ displayCharacter.description }}</p>
            </div>
            
            <div class="personality-section" v-if="displayCharacter?.personality">
              <h4>性格特质</h4>
              <div class="personality-tags">
                <span v-for="(tag, idx) in parseTags(displayCharacter.personality)" :key="idx" class="personality-tag">{{ tag }}</span>
              </div>
            </div>
          </div>
          
          <!-- 属性 Tab -->
          <div v-if="sidebarTab === 'attributes'" class="tab-panel">
            <div class="attr-grid">
              <div class="attr-box">
                <div class="attr-name">力量 STR</div>
                <div class="attr-value">{{ displayCharacter?.strength || 10 }}</div>
                <div class="attr-mod">{{ formatModifier(displayCharacter?.strength) }}</div>
              </div>
              <div class="attr-box">
                <div class="attr-name">敏捷 DEX</div>
                <div class="attr-value">{{ displayCharacter?.dexterity || 10 }}</div>
                <div class="attr-mod">{{ formatModifier(displayCharacter?.dexterity) }}</div>
              </div>
              <div class="attr-box">
                <div class="attr-name">体质 CON</div>
                <div class="attr-value">{{ displayCharacter?.constitution || 10 }}</div>
                <div class="attr-mod">{{ formatModifier(displayCharacter?.constitution) }}</div>
              </div>
              <div class="attr-box">
                <div class="attr-name">智力 INT</div>
                <div class="attr-value">{{ displayCharacter?.intelligence || 10 }}</div>
                <div class="attr-mod">{{ formatModifier(displayCharacter?.intelligence) }}</div>
              </div>
              <div class="attr-box">
                <div class="attr-name">感知 WIS</div>
                <div class="attr-value">{{ displayCharacter?.wisdom || 10 }}</div>
                <div class="attr-mod">{{ formatModifier(displayCharacter?.wisdom) }}</div>
              </div>
              <div class="attr-box">
                <div class="attr-name">魅力 CHA</div>
                <div class="attr-value">{{ displayCharacter?.charisma || 10 }}</div>
                <div class="attr-mod">{{ formatModifier(displayCharacter?.charisma) }}</div>
              </div>
            </div>
            
            <div class="combat-stats">
              <div class="combat-item">
                <span class="combat-label">HP</span>
                <span class="combat-value hp">{{ displayCharacter?.currentHp || 0 }}/{{ displayCharacter?.maxHp || 0 }}</span>
              </div>
              <div class="combat-item">
                <span class="combat-label">AC</span>
                <span class="combat-value ac">{{ displayCharacter?.armorClass || 10 }}</span>
              </div>
              <div class="combat-item">
                <span class="combat-label">先攻</span>
                <span class="combat-value">{{ formatModifier(displayCharacter?.dexterity) }}</span>
              </div>
              <div class="combat-item">
                <span class="combat-label">速度</span>
                <span class="combat-value">{{ displayCharacter?.speed || 30 }}ft</span>
              </div>
            </div>
          </div>
          
          <!-- 装备 Tab -->
          <div v-if="sidebarTab === 'equipment'" class="tab-panel">
            <div class="equipment-list">
              <div v-for="(item, idx) in parseInventory(displayCharacter?.equipment)" :key="idx" class="equip-slot">
                <div class="equip-icon">⚔️</div>
                <div class="equip-info">
                  <div class="equip-name">{{ item }}</div>
                </div>
              </div>
              <div v-if="!displayCharacter?.equipment" class="empty-text">暂无装备</div>
            </div>
          </div>
          
          <!-- 背包 Tab -->
          <div v-if="sidebarTab === 'inventory'" class="tab-panel">
            <div class="inventory-header">
              <span>负重: {{ calculateWeight() }}/{{ getMaxWeight() }} lb</span>
              <span class="gold">💰 {{ displayCharacter?.gold || 0 }}gp</span>
            </div>
            <div class="inventory-grid">
              <div v-for="(item, idx) in parseInventory(displayCharacter?.backpack)" :key="idx" class="inv-item">
                <span class="inv-icon">📦</span>
                <span class="inv-name">{{ item }}</span>
              </div>
              <div v-if="!displayCharacter?.backpack" class="empty-text">背包为空</div>
            </div>
          </div>
          
          <!-- 背景 Tab -->
          <div v-if="sidebarTab === 'story'" class="tab-panel">
            <div class="backstory-section" v-if="displayCharacter?.backstory">
              <h4>背景故事</h4>
              <p>{{ displayCharacter.backstory }}</p>
            </div>
            <div class="backstory-section" v-else>
              <p class="empty-text">暂无背景故事</p>
            </div>
          </div>
          
          <!-- 爱技巧 Tab (高级属性) -->
          <div v-if="sidebarTab === 'advanced'" class="tab-panel">
            <div class="advanced-section">
              <!-- 核心属性 -->
              <div class="advanced-group">
                <div class="advanced-group-title">核心属性</div>
                <div class="advanced-item">
                  <span class="advanced-label">纯洁度</span>
                  <span class="advanced-value">{{ displayCharacter?.purity || 50 }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">淫荡度</span>
                  <span class="advanced-value">{{ displayCharacter?.lewdness || 0 }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">意志力</span>
                  <span class="advanced-value">{{ displayCharacter?.willpower || 50 }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">露出癖</span>
                  <span class="advanced-value">{{ displayCharacter?.exhibitionism || 0 }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">异种癖</span>
                  <span class="advanced-value">{{ displayCharacter?.xenophilia || 0 }}</span>
                </div>
              </div>
              
              <!-- 感知属性 -->
              <div class="advanced-group">
                <div class="advanced-group-title">感知属性</div>
                <div class="advanced-item">
                  <span class="advanced-label">性意识</span>
                  <span class="advanced-value">{{ displayCharacter?.sexualAwareness || 0.0 }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">口腔敏感度</span>
                  <span class="advanced-value">{{ displayCharacter?.mouthSensitivity || 0.0 }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">胸部敏感度</span>
                  <span class="advanced-value">{{ displayCharacter?.chestSensitivity || 0.0 }}</span>
                </div>
              </div>
              
              <!-- 湿润度 -->
              <div class="advanced-group">
                <div class="advanced-group-title">湿润度</div>
                <div class="advanced-item">
                  <span class="advanced-label">阴道湿润</span>
                  <span class="advanced-value">{{ displayCharacter?.vaginalWetness || 0 }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">肛门湿润</span>
                  <span class="advanced-value">{{ displayCharacter?.analWetness || 0 }}</span>
                </div>
              </div>
              
              <!-- 状态属性 -->
              <div class="advanced-group">
                <div class="advanced-group-title">当前状况</div>
                <div class="advanced-item">
                  <span class="advanced-label">疼痛</span>
                  <span class="advanced-value">{{ displayCharacter?.pain || 0 }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">疲劳</span>
                  <span class="advanced-value">{{ displayCharacter?.fatigue || 0 }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">压力</span>
                  <span class="advanced-value">{{ displayCharacter?.stress || 0 }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">清醒度</span>
                  <span class="advanced-value">{{ displayCharacter?.sobriety || 100 }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">饥饿</span>
                  <span class="advanced-value">{{ displayCharacter?.hunger || 0 }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">口渴</span>
                  <span class="advanced-value">{{ displayCharacter?.thirst || 0 }}</span>
                </div>
              </div>
              
              <!-- 技能属性 -->
              <div class="advanced-group">
                <div class="advanced-group-title">亲密技能</div>
                <div class="advanced-item">
                  <span class="advanced-label">阴道技巧</span>
                  <span class="advanced-value">{{ displayCharacter?.vaginalSkill || 'E' }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">肛门技巧</span>
                  <span class="advanced-value">{{ displayCharacter?.analSkill || 'E' }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">胸部技巧</span>
                  <span class="advanced-value">{{ displayCharacter?.chestSkill || 'E' }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">口腔技巧</span>
                  <span class="advanced-value">{{ displayCharacter?.oralSkill || 'E' }}</span>
                </div>
                <div class="advanced-item">
                  <span class="advanced-label">阴茎技巧</span>
                  <span class="advanced-value">{{ displayCharacter?.penisSkill || 'E' }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
        
        <!-- Tab 导航 -->
        <div class="tab-nav">
          <button :class="{ active: sidebarTab === 'basic' }" @click="sidebarTab = 'basic'">基础</button>
          <button :class="{ active: sidebarTab === 'attributes' }" @click="sidebarTab = 'attributes'">属性</button>
          <button :class="{ active: sidebarTab === 'equipment' }" @click="sidebarTab = 'equipment'">装备</button>
          <button :class="{ active: sidebarTab === 'inventory' }" @click="sidebarTab = 'inventory'">背包</button>
          <button :class="{ active: sidebarTab === 'story' }" @click="sidebarTab = 'story'">背景</button>
          <button :class="{ active: sidebarTab === 'advanced' }" @click="sidebarTab = 'advanced'">爱技巧</button>
        </div>
      </div>
      
      <!-- 折叠状态显示 -->
      <div v-else class="sidebar-collapsed-content">
        <div class="collapsed-avatar" v-if="displayCharacter" @click="toggleLeftSidebar">
          <img v-if="displayCharacter.avatar" :src="getAvatarUrl(displayCharacter.avatar)" alt="" />
          <span v-else>{{ displayCharacter.name?.charAt(0) }}</span>
        </div>
      </div>
    </aside>

    <!-- 主内容区域 -->
    <div class="dnd-main" :class="{ 'sidebar-collapsed': leftSidebarCollapsed }">
      <!-- 顶部工具栏 -->
      <div class="dnd-toolbar">
        <button class="toggle-panel-btn" @click="panelOpen = !panelOpen">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="18" height="18" rx="2"/><line x1="9" y1="3" x2="9" y2="21"/></svg>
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
        
        <!-- 模型选择器 -->
        <select v-model="selectedModel" class="model-selector">
          <option value="qwen">🧠 通义千问</option>
          <option value="deepseek">🌟 DeepSeek</option>
          <option value="glm">🎯 智谱GLM</option>
          <option value="local">🏠 本地模型</option>
        </select>
      </div>

      <!-- NPC 快捷回复按钮 -->
      <div v-if="npcs.length > 0" class="npc-quick-bar">
        <button
          v-for="npc in npcs"
          :key="npc.characterId"
          class="npc-quick-btn"
          :class="getNpcColorClass(npc)"
          @click="selectNpc(npc)"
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

      <!-- AI 感知状态面板 -->
      <div v-if="showAiState" class="ai-state-panel">
        <div class="ai-state-header">
          <h4>AI 感知状态</h4>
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
        <button class="ai-state-refresh" @click="refreshAiState">刷新</button>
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

      <!-- 内容区域 -->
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
                  <div class="quick-text"><strong>开始冒险</strong><span>描述你的角色和行动</span></div>
                </div>
                <div class="quick-card" @click="quickStart('查看周围环境')">
                  <div class="quick-icon"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><path d="M12 16v-4"/><path d="M12 8h.01"/></svg></div>
                  <div class="quick-text"><strong>侦查环境</strong><span>查看周围的地形和物品</span></div>
                </div>
                <div class="quick-card" @click="quickStart('与NPC对话')">
                  <div class="quick-icon"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg></div>
                  <div class="quick-text"><strong>与NPC交谈</strong><span>与场景中的角色互动</span></div>
                </div>
                <div class="quick-card" @click="quickStart('准备战斗')">
                  <div class="quick-icon"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14.5 17.5L3 6V3h3l11.5 11.5"/><path d="M13 19l6-6"/><path d="M16 16l4 4"/><path d="M19 21l2-2"/></svg></div>
                  <div class="quick-text"><strong>战斗准备</strong><span>拔出武器，准备战斗</span></div>
                </div>
              </div>
            </div>

            <!-- 消息列表 -->
            <template v-else>
              <div v-for="(msg, idx) in messages" :key="idx" class="message-row" :class="{ 'user-message': msg.characterType === 'PLAYER' }">
                <!-- 系统消息 -->
                <div v-if="msg.characterType === 'SYSTEM'" class="system-message">
                  <div class="system-icon">⚡</div>
                  <div class="message-content">
                    <div class="message-name system-name">系统</div>
                    <div class="message-bubble system-bubble" v-html="renderMarkdown(msg.content)"></div>
                  </div>
                </div>
                
                <!-- 普通消息 -->
                <div v-else class="message" :class="getMessageTypeClass(msg)">
                  <!-- 头像 -->
                  <div 
                    class="message-avatar char-avatar" 
                    :class="getAvatarClass(msg)"
                    @click="selectMessageCharacter(msg)"
                    style="cursor: pointer;"
                  >
                    <img v-if="getCharacterAvatar(msg.characterId)" :src="getCharacterAvatar(msg.characterId)" alt="" />
                    <span v-else>{{ msg.characterName?.charAt(0) || '?' }}</span>
                  </div>
                  
                  <!-- 内容 -->
                  <div class="message-content">
                    <!-- 角色名 -->
                    <div class="message-name" :class="getMessageNameClass(msg)">
                      <span @click="selectMessageCharacter(msg)" style="cursor: pointer;">{{ msg.characterName }}</span>
                      <span class="name-tag" :class="getNameTagClass(msg)">{{ getTypeLabel(msg.characterType) }}</span>
                    </div>
                    
                    <!-- 气泡 -->
                    <div class="message-bubble" :class="msg.characterType === 'PLAYER' ? 'user-bubble' : 'ai-bubble'">
                      <div v-if="msg.loading" class="typing-indicator">
                        <span></span><span></span><span></span>
                      </div>
                      <div v-else v-html="renderMarkdown(msg.content)"></div>
                    </div>
                    
                    <!-- 操作按钮 -->
                    <div class="message-actions" v-if="!msg.loading">
                      <button class="action-btn" @click="copyMessage(msg.content)" title="复制">
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="9" y="9" width="13" height="13" rx="2" ry="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            </template>
          </div>

          <!-- 输入区域 -->
          <div class="input-area">
            <div class="input-wrapper">
              <textarea
                ref="inputRef"
                v-model="inputText"
                placeholder="描述你的行动..."
                @keydown="handleKeydown"
                @input="autoResize"
                rows="1"
              ></textarea>
              <button class="send-btn" @click="handleSend" :disabled="!inputText.trim() || isLoading">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/></svg>
              </button>
            </div>
            <div class="input-hint">
              <span>按 Enter 发送，Shift+Enter 换行</span>
              <span v-if="targetNpc" class="target-hint">
                对 <strong>{{ getNpcName(targetNpc) }}</strong> 说话
                <button @click="targetNpc = ''">取消</button>
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 右侧状态面板 -->
    <aside class="right-panel" :class="{ collapsed: rightPanelCollapsed }">
      <button class="right-panel-toggle" @click="toggleRightPanel">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <polyline points="9 18 15 12 9 6" v-if="!rightPanelCollapsed"/>
          <polyline points="15 18 9 12 15 6" v-else/>
        </svg>
      </button>
      
      <div class="right-panel-content" v-if="!rightPanelCollapsed">
        <!-- 状态效果 -->
        <div class="collapsible-section" :class="{ collapsed: collapsedSections.conditions }">
          <div class="section-header" @click="toggleSection('conditions')">
            <span>⚡ 状态效果</span>
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="6 9 12 15 18 9" />
            </svg>
          </div>
          <div class="section-body">
            <div class="condition-list">
              <div v-for="(condition, idx) in activeConditions" :key="idx" class="condition-item" :class="condition.type">
                <div class="condition-icon">{{ condition.icon }}</div>
                <div class="condition-info">
                  <div class="condition-name">{{ condition.name }}</div>
                  <div class="condition-duration">{{ condition.duration }}</div>
                </div>
              </div>
              <div v-if="activeConditions.length === 0" class="empty-text">无状态效果</div>
            </div>
          </div>
        </div>
        
        <!-- 战斗信息 -->
        <div class="collapsible-section" :class="{ collapsed: collapsedSections.combat }">
          <div class="section-header" @click="toggleSection('combat')">
            <span>⚔️ 战斗信息</span>
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="6 9 12 15 18 9" />
            </svg>
          </div>
          <div class="section-body">
            <div class="combat-round">
              <div class="round-label">当前回合</div>
              <div class="round-number">第 {{ currentRound }} 轮</div>
            </div>
            <div class="initiative-list">
              <div v-for="(item, idx) in initiativeList" :key="idx" class="initiative-item" :class="{ current: idx === currentInitiativeIndex }">
                <span class="initiative-score">{{ item.score }}</span>
                <span class="initiative-name">{{ item.name }}</span>
                <span class="initiative-hp">{{ item.hp }}</span>
              </div>
            </div>
          </div>
        </div>
        
        <!-- 当前地图 -->
        <div class="collapsible-section" :class="{ collapsed: collapsedSections.map }">
          <div class="section-header" @click="toggleSection('map')">
            <span>🗺️ 当前地图</span>
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="6 9 12 15 18 9" />
            </svg>
          </div>
          <div class="section-body">
            <div class="map-thumbnail" v-if="activeMap">
              <img :src="activeMap.imageUrl" alt="地图" />
            </div>
            <div v-else class="empty-text">暂无地图</div>
            <div class="map-location" v-if="currentLocation">
              📍 {{ currentLocation }}
            </div>
          </div>
        </div>
        
        <!-- AI 提示词 -->
        <div class="collapsible-section" :class="{ collapsed: collapsedSections.ai }">
          <div class="section-header" @click="toggleSection('ai')">
            <span>🤖 AI 提示词</span>
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="6 9 12 15 18 9" />
            </svg>
          </div>
          <div class="section-body">
            <div class="ai-prompt-info">
              <div><strong>场景:</strong> {{ aiScene || '未知' }}</div>
              <div><strong>氛围:</strong> {{ aiAtmosphere || '未知' }}</div>
              <div><strong>NPC态度:</strong> {{ aiNpcAttitude || '未知' }}</div>
            </div>
          </div>
        </div>
      </div>
    </aside>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, nextTick, watch, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useDndStore } from '@/stores/dnd'
import { useAuthStore } from '@/stores/auth'
import { request } from '@/utils/request'
import DndMapView from '@/components/DndMapView.vue'
import DndDiceBar from '@/components/DndDiceBar.vue'

// ... 后续继续添加 script 代码
</script>

<style scoped>
/* ... 样式代码 */
</style>

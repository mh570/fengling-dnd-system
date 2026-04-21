<template>
  <div class="dnd-adventure-view">
    <!-- 顶部导航栏 -->
    <header class="top-header">
      <div class="header-left">
        <span class="session-title">🎲 {{ sessionTitle }}</span>
      </div>
      
      <div class="header-center">
        <div class="current-character" v-if="protagonist" @click="selectCharacter(protagonist)">
          <div class="char-avatar-mini">{{ protagonist.name?.charAt(0) }}</div>
          <span>当前角色: {{ protagonist.name }} (主角)</span>
        </div>
        <button class="map-btn" @click="showMapSelector = true">🗺️ {{ currentMap || '地图' }}</button>
        <button class="ai-status-btn">
          <span class="ai-indicator"></span>
          AI状态
        </button>
      </div>
      
      <div class="header-right">
        <button class="model-settings-btn" @click="showModelSettings = true">
          ⚙️ 模型设置
        </button>
        <div class="party-members">
          <div class="party-avatar dm" :title="dmCharacter?.name || 'DM'" @click="selectCharacter(dmCharacter)">{{ dmCharacter?.name?.charAt(0) || 'DM' }}</div>
          <div class="party-avatar player" :title="protagonist?.name" v-if="protagonist" @click="selectCharacter(protagonist)">{{ protagonist.name?.charAt(0) }}</div>
        </div>
      </div>
    </header>

    <!-- 主布局 -->
    <div class="main-container">
      
      <!-- 左侧角色信息栏（固定） -->
      <aside class="left-sidebar" :class="{ collapsed: leftPanelCollapsed }">
        <button class="sidebar-toggle" @click="leftPanelCollapsed = !leftPanelCollapsed">
          {{ leftPanelCollapsed ? '▶' : '◀' }}
        </button>
        

        
        <!-- 左侧栏可滚动内容区 -->
        <div class="sidebar-content" v-show="!leftPanelCollapsed" style="display: flex; flex-direction: column;">
          
          <!-- ========== 主角面板 ========== -->
          <template v-if="selectedCharacter?.roleType === 'PROTAGONIST'">
            <div class="character-header">
              <div class="character-avatar-large">{{ selectedCharacter.name?.charAt(0) || '🐱' }}</div>
              <h3 class="character-name">{{ selectedCharacter.name }}</h3>
              <div class="character-tags">
                <span class="tag type-player">主角</span>
                <span class="tag race">{{ selectedCharacter.race || '人类' }}</span>
                <span class="tag class">{{ selectedCharacter.class || '战士' }}</span>
                <span class="tag level">Lv.{{ selectedCharacter.level || 1 }}</span>
              </div>
            </div>
            
            <div class="divider"></div>
            
            <!-- 经验条 -->
            <div class="xp-section">
              <div class="xp-header">
                <span>经验值</span>
                <span>{{ protagonist.currentXp || 0 }} / {{ protagonist.nextLevelXp || 1000 }}</span>
              </div>
              <div class="xp-bar-large">
                <div class="xp-fill-large" :style="{ width: calculateXpPercent() + '%' }"></div>
              </div>
            </div>
            
            <!-- HP条 -->
            <div class="hp-section">
              <div class="hp-header">
                <span>生命值</span>
                <span :class="{ 'hp-low': (protagonist.currentHp || 0) < (protagonist.maxHp || 1) * 0.3, 'hp-medium': (protagonist.currentHp || 0) < (protagonist.maxHp || 1) * 0.6 }">
                  {{ protagonist.currentHp || 0 }} / {{ protagonist.maxHp || 1 }}
                </span>
              </div>
              <div class="hp-bar-large">
                <div class="hp-fill-large" :class="getHpBarClass()" :style="{ width: calculateHpPercent() + '%' }"></div>
              </div>
            </div>
            
            <div class="divider"></div>
          </template>
          
          <!-- ========== DM面板 ========== -->
          <template v-if="selectedCharacter?.roleType === 'DM'">
            <div class="character-header">
              <div class="character-avatar-large dm-avatar">DM</div>
              <h3 class="character-name">{{ selectedCharacter.name || 'DM' }}</h3>
            </div>
            
            <div class="divider"></div>
          </template>
          
          <!-- ========== NPC面板 ========== -->
          <template v-if="selectedCharacter?.roleType === 'NPC'">
            <div class="character-header">
              <div class="character-avatar-large">{{ selectedCharacter.name?.charAt(0) || '🐱' }}</div>
              <h3 class="character-name">{{ selectedCharacter.name }}</h3>
              <div class="character-tags">
                <span class="tag type-lover">恋人</span>
                <span class="tag race">{{ selectedCharacter.race || '人类' }}</span>
                <span class="tag class">{{ selectedCharacter.class || '战士' }}</span>
                <span class="tag level">Lv.{{ selectedCharacter.level || 1 }}</span>
              </div>
            </div>
            
            <div class="divider"></div>
            
            <!-- 关系区域 -->
            <div class="relation-section">
              <div class="relation-header">
                <span class="relation-label">关系</span>
                <span class="relation-value lover">💕 恋人</span>
              </div>
              
              <div class="lover-status">
                <div class="lover-level">
                  <span class="lover-level-name">热恋</span>
                  <span class="lover-status-tag normal">NORMAL</span>
                </div>
                <div class="impression-detail">印象值: 85 · 已交往: 15天</div>
              </div>
              
              <div class="mini-progress">
                <div class="mini-progress-header">
                  <span>亲密度</span>
                  <span>78%</span>
                </div>
                <div class="mini-progress-bar">
                  <div class="mini-progress-fill intimacy" style="width: 78%"></div>
                </div>
              </div>
              
              <div class="mini-progress">
                <div class="mini-progress-header">
                  <span>信任度</span>
                  <span>92%</span>
                </div>
                <div class="mini-progress-bar">
                  <div class="mini-progress-fill trust" style="width: 92%"></div>
                </div>
              </div>
            </div>
            
            <div class="divider"></div>
          </template>
          
          <!-- Tab 导航 - 在内容上方 -->
          <div class="tab-nav">
            <button v-for="tab in characterTabs" :key="tab.key" 
                    class="tab-btn" :class="{ active: activeTab === tab.key }"
                    @click="activeTab = tab.key">
              {{ tab.label }}
            </button>
          </div>
          
          <!-- Tab 内容 -->
          <div class="tab-content">
            
            <!-- 基础信息 Tab -->
            <div v-show="activeTab === 'basic'" class="tab-panel active">
              <!-- 社会身份 -->
              <div class="basic-category" :class="{ collapsed: collapsedSections.basicIdentity }">
                <div class="basic-category-header" @click="toggleBasicSection('basicIdentity')">
                  <span class="basic-category-title">🎭 社会身份</span>
                  <span class="basic-category-toggle">{{ collapsedSections.basicIdentity ? '▶' : '▼' }}</span>
                </div>
                <div class="basic-category-content">
                  <div class="appearance-section">
                    <div class="appearance-item">
                      <span class="appearance-label">阵营</span>
                      <span class="appearance-value">{{ selectedCharacter?.alignment || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">社会身份</span>
                      <span class="appearance-value">{{ selectedCharacter?.background || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">年龄</span>
                      <span class="appearance-value">{{ selectedCharacter?.age || '?' }}岁</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">出生地</span>
                      <span class="appearance-value">{{ selectedCharacter?.birthplace || '未知' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">所属势力</span>
                      <span class="appearance-value">{{ selectedCharacter?.faction || '无' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">宗教信仰</span>
                      <span class="appearance-value">{{ selectedCharacter?.religion || '无' }}</span>
                    </div>
                  </div>
                </div>
              </div>
              
              <!-- 身体部位 -->
              <div class="basic-category" :class="{ collapsed: collapsedSections.basicBody }">
                <div class="basic-category-header" @click="toggleBasicSection('basicBody')">
                  <span class="basic-category-title">👤 身体部位</span>
                  <span class="basic-category-toggle">{{ collapsedSections.basicBody ? '▶' : '▼' }}</span>
                </div>
                <div class="basic-category-content">
                  <div class="appearance-section">
                    <div class="appearance-item">
                      <span class="appearance-label">身高</span>
                      <span class="appearance-value">{{ selectedCharacter?.height || '?' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">体重</span>
                      <span class="appearance-value">{{ selectedCharacter?.weight || '?' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">胸部</span>
                      <span class="appearance-value">{{ selectedCharacter?.chestSize || '?' }}{{ selectedCharacter?.chestCup || '' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">腰围</span>
                      <span class="appearance-value">{{ selectedCharacter?.waistSize || '?' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">臀部</span>
                      <span class="appearance-value">{{ selectedCharacter?.hipSize || '?' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">体型</span>
                      <span class="appearance-value">{{ selectedCharacter?.bodySize || '中等' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">罩杯</span>
                      <span class="appearance-value">{{ selectedCharacter?.chestCup || '?' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">肤色</span>
                      <span class="appearance-value">{{ selectedCharacter?.skinTone || '?' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">身体特征</span>
                      <span class="appearance-value">{{ selectedCharacter?.bodyFeature || '?' }}</span>
                    </div>
                  </div>
                </div>
              </div>
              
              <!-- 外貌描述 -->
              <div class="basic-category">
                <div class="basic-category-header" style="cursor: default;">
                  <span class="basic-category-title">✨ 外貌描述</span>
                </div>
                <div class="basic-category-content" style="display: block;">
                  <p class="backstory-text">{{ selectedCharacter?.description || '暂无外貌描述' }}</p>
                </div>
              </div>
              
              <!-- 面部特征 -->
              <div class="basic-category" :class="{ collapsed: collapsedSections.basicFace }">
                <div class="basic-category-header" @click="toggleBasicSection('basicFace')">
                  <span class="basic-category-title">😊 面部特征</span>
                  <span class="basic-category-toggle">{{ collapsedSections.basicFace ? '▶' : '▼' }}</span>
                </div>
                <div class="basic-category-content">
                  <div class="appearance-section">
                    <div class="appearance-item">
                      <span class="appearance-label">脸型</span>
                      <span class="appearance-value">{{ selectedCharacter?.faceShape || '?' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">瞳色</span>
                      <span class="appearance-value">{{ selectedCharacter?.eyeColor || '?' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">眼睛细节</span>
                      <span class="appearance-value">{{ selectedCharacter?.eyeDetail || '?' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">发色</span>
                      <span class="appearance-value">{{ selectedCharacter?.hairColor || '?' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">发型</span>
                      <span class="appearance-value">{{ selectedCharacter?.hairStyle || '?' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">发质细节</span>
                      <span class="appearance-value">{{ selectedCharacter?.hairDetail || '?' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">特殊特征</span>
                      <span class="appearance-value">{{ selectedCharacter?.specialFeatures || '?' }}</span>
                    </div>
                  </div>
                </div>
              </div>
              
              <!-- 语言 -->
              <div class="basic-category">
                <div class="basic-category-header" style="cursor: default;">
                  <span class="basic-category-title">🗣️ 语言</span>
                </div>
                <div class="basic-category-content" style="display: block;">
                  <p class="backstory-text">{{ selectedCharacter?.exoticLanguages || '通用语' }}</p>
                </div>
              </div>
              
              <!-- 性格特质 -->
              <div class="basic-category">
                <div class="basic-category-header" style="cursor: default;">
                  <span class="basic-category-title">🎨 性格特质</span>
                </div>
                <div class="basic-category-content" style="display: block;">
                  <div class="personality-tags">
                    <span v-if="selectedCharacter?.personalityTags" v-for="tag in selectedCharacter.personalityTags.split(',')" :key="tag" class="personality-tag">{{ tag.trim() }}</span>
                    <span v-else class="personality-tag">暂无</span>
                  </div>
                </div>
              </div>
              
              <!-- 说话风格 -->
              <div class="basic-category">
                <div class="basic-category-header" style="cursor: default;">
                  <span class="basic-category-title">💬 说话风格</span>
                </div>
                <div class="basic-category-content" style="display: block;">
                  <p class="backstory-text">{{ selectedCharacter?.speakingStyle || '暂无说话风格描述' }}</p>
                </div>
              </div>
            </div>
            
            <!-- 属性 Tab -->
            <div v-show="activeTab === 'attributes'" class="tab-panel active">
              <!-- 六维属性 -->
              <div class="attr-section">
                <div class="attr-section-title">📊 六维属性</div>
                <div class="attr-grid">
                  <div class="attr-box">
                    <div class="attr-name">力量 STR</div>
                    <div class="attr-value">{{ selectedCharacter?.strength || 10 }}</div>
                    <div class="attr-mod">{{ getModifier(selectedCharacter?.strength || 10) }}</div>
                  </div>
                  <div class="attr-box">
                    <div class="attr-name">敏捷 DEX</div>
                    <div class="attr-value">{{ selectedCharacter?.dexterity || 10 }}</div>
                    <div class="attr-mod">{{ getModifier(selectedCharacter?.dexterity || 10) }}</div>
                  </div>
                  <div class="attr-box">
                    <div class="attr-name">体质 CON</div>
                    <div class="attr-value">{{ selectedCharacter?.constitution || 10 }}</div>
                    <div class="attr-mod">{{ getModifier(selectedCharacter?.constitution || 10) }}</div>
                  </div>
                  <div class="attr-box">
                    <div class="attr-name">智力 INT</div>
                    <div class="attr-value">{{ selectedCharacter?.intelligence || 10 }}</div>
                    <div class="attr-mod">{{ getModifier(selectedCharacter?.intelligence || 10) }}</div>
                  </div>
                  <div class="attr-box">
                    <div class="attr-name">感知 WIS</div>
                    <div class="attr-value">{{ selectedCharacter?.wisdom || 10 }}</div>
                    <div class="attr-mod">{{ getModifier(selectedCharacter?.wisdom || 10) }}</div>
                  </div>
                  <div class="attr-box">
                    <div class="attr-name">魅力 CHA</div>
                    <div class="attr-value">{{ selectedCharacter?.charisma || 10 }}</div>
                    <div class="attr-mod">{{ getModifier(selectedCharacter?.charisma || 10) }}</div>
                  </div>
                </div>
              </div>
              
              <!-- 战斗属性 -->
              <div class="attr-section">
                <div class="attr-section-title">⚔️ 战斗属性</div>
                <div class="combat-stats">
                  <div class="combat-item">
                    <span class="combat-label">最大 HP</span>
                    <span class="combat-value">{{ selectedCharacter?.currentHp || 0 }}/{{ selectedCharacter?.maxHp || 0 }}</span>
                  </div>
                  <div class="combat-item">
                    <span class="combat-label">护甲 AC</span>
                    <span class="combat-value">{{ selectedCharacter?.armorClass || 10 }}</span>
                  </div>
                  <div class="combat-item">
                    <span class="combat-label">先攻</span>
                    <span class="combat-value">{{ getModifier(selectedCharacter?.dexterity || 10) }}</span>
                  </div>
                  <div class="combat-item">
                    <span class="combat-label">速度</span>
                    <span class="combat-value">{{ selectedCharacter?.speed || 30 }}ft</span>
                  </div>
                  <div class="combat-item">
                    <span class="combat-label">被动感知</span>
                    <span class="combat-value">{{ 10 + parseInt(getModifier(selectedCharacter?.wisdom || 10)) }}</span>
                  </div>
                  <div class="combat-item">
                    <span class="combat-label">法术 DC</span>
                    <span class="combat-value">{{ 8 + parseInt(getModifier(selectedCharacter?.charisma || 10)) + (selectedCharacter?.proficiencyBonus || 2) }}</span>
                  </div>
                </div>
              </div>
              
              <!-- 豁免熟练 -->
              <div class="spell-category" :class="{ collapsed: collapsedSections.attrSaves }">
                <div class="spell-category-header" @click="toggleAttrSection('attrSaves')">
                  <span class="spell-category-title">🛡️ 豁免熟练</span>
                  <span class="spell-category-toggle">{{ collapsedSections.attrSaves ? '▶' : '▼' }}</span>
                </div>
                <div class="spell-category-content">
                  <div class="proficiency-list">
                    <div class="proficiency-item" v-for="save in parsedSavingThrows" :key="save.attr">
                      <span class="proficiency-name">{{ save.name }}</span>
                      <span class="proficiency-mod">{{ save.mod }}</span>
                      <span class="proficiency-badge" v-if="save.proficient">熟练</span>
                    </div>
                  </div>
                </div>
              </div>
              
              <!-- 技能熟练与修正值 -->
              <div class="spell-category" :class="{ collapsed: collapsedSections.attrSkills }">
                <div class="spell-category-header" @click="toggleAttrSection('attrSkills')">
                  <span class="spell-category-title">🎯 技能熟练与修正值</span>
                  <span class="spell-category-toggle">{{ collapsedSections.attrSkills ? '▶' : '▼' }}</span>
                </div>
                <div class="spell-category-content">
                  <div class="proficiency-list">
                    <div class="proficiency-item" v-for="skill in parsedSkills" :key="skill.key">
                      <span class="proficiency-name">{{ skill.name }}</span>
                      <span class="proficiency-attr">({{ skill.attr }})</span>
                      <span class="proficiency-mod">{{ skill.mod }}</span>
                      <span class="proficiency-badge" v-if="skill.proficient">熟练</span>
                    </div>
                  </div>
                </div>
              </div>
              
              <!-- 工具熟练 -->
              <div class="attr-section">
                <div class="attr-section-title">🔧 工具熟练</div>
                <div class="proficiency-tags">
                  <span v-if="parsedToolProficiencies.length" v-for="tool in parsedToolProficiencies" :key="tool" class="proficiency-tag">{{ tool }}</span>
                  <span v-else class="empty-state-small">无工具熟练</span>
                </div>
              </div>
              
              <!-- 武器熟练 -->
              <div class="attr-section">
                <div class="attr-section-title">⚔️ 武器熟练</div>
                <div class="proficiency-tags">
                  <span v-if="parsedWeaponProficiencies.length" v-for="weapon in parsedWeaponProficiencies" :key="weapon" class="proficiency-tag">{{ weapon }}</span>
                  <span v-else class="empty-state-small">无武器熟练</span>
                </div>
              </div>
              
              <!-- 护甲熟练 -->
              <div class="attr-section">
                <div class="attr-section-title">🛡️ 护甲熟练</div>
                <div class="proficiency-tags">
                  <span v-if="parsedArmorProficiencies.length" v-for="armor in parsedArmorProficiencies" :key="armor" class="proficiency-tag">{{ armor }}</span>
                  <span v-else class="empty-state-small">无护甲熟练</span>
                </div>
              </div>
            </div>
            
            <!-- 装备 Tab -->
            <div v-show="activeTab === 'equipment'" class="tab-panel active">
              <div class="equipment-sections">
                <!-- DND功能装备 -->
                <div class="equip-category" :class="{ collapsed: collapsedSections.equipFunctional }">
                  <div class="equip-category-header" @click="toggleEquipSection('equipFunctional')">
                    <span class="equip-category-title">⚔️ DND功能装备</span>
                    <span class="equip-category-toggle">{{ collapsedSections.equipFunctional ? '▶' : '▼' }}</span>
                  </div>
                  <div class="equip-category-content">
                    <div class="equipment-list">
                      <div v-for="slot in functionalEquipmentSlots" :key="slot.key" class="equip-slot" @click="showItemDetail(selectedCharacter?.equipment?.[slot.key])">
                        <div class="equip-icon">{{ selectedCharacter?.equipment?.[slot.key]?.icon || slot.icon }}</div>
                        <div class="equip-info">
                          <div class="equip-name" :class="{ 'empty-slot': !selectedCharacter?.equipment?.[slot.key] || selectedCharacter?.equipment?.[slot.key]?.name?.includes('(空)') }">
                            {{ selectedCharacter?.equipment?.[slot.key]?.name || slot.label + ' (空)' }}
                          </div>
                          <div class="equip-type" v-if="selectedCharacter?.equipment?.[slot.key]?.type">{{ selectedCharacter.equipment[slot.key].type }}</div>
                          <div class="equip-desc" v-if="selectedCharacter?.equipment?.[slot.key]?.description && !selectedCharacter?.equipment?.[slot.key]?.name?.includes('(空)')">{{ selectedCharacter.equipment[slot.key].description }}</div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
                
                <div class="equip-divider"></div>
                
                <!-- 穿着/装饰 -->
                <div class="equip-category" :class="{ collapsed: collapsedSections.equipCosmetic }">
                  <div class="equip-category-header" @click="toggleEquipSection('equipCosmetic')">
                    <span class="equip-category-title">👗 穿着 / 装饰</span>
                    <span class="equip-category-toggle">{{ collapsedSections.equipCosmetic ? '▶' : '▼' }}</span>
                  </div>
                  <div class="equip-category-content">
                    <div class="equipment-list">
                      <div v-for="slot in cosmeticEquipmentSlots" :key="slot.key" class="equip-slot" @click="showItemDetail(selectedCharacter?.equipment?.[slot.key])">
                        <div class="equip-icon">{{ selectedCharacter?.equipment?.[slot.key]?.icon || slot.icon }}</div>
                        <div class="equip-info">
                          <div class="equip-name" :class="{ 'empty-slot': !selectedCharacter?.equipment?.[slot.key] || selectedCharacter?.equipment?.[slot.key]?.name?.includes('(空)') }">
                            {{ selectedCharacter?.equipment?.[slot.key]?.name || slot.label + ' (空)' }}
                          </div>
                          <div class="equip-type" v-if="selectedCharacter?.equipment?.[slot.key]?.type">{{ selectedCharacter.equipment[slot.key].type }}</div>
                          <div class="equip-desc" v-if="selectedCharacter?.equipment?.[slot.key]?.description && !selectedCharacter?.equipment?.[slot.key]?.name?.includes('(空)')">{{ selectedCharacter.equipment[slot.key].description }}</div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
            
            <!-- 背包 Tab -->
            <div v-show="activeTab === 'inventory'" class="tab-panel active">
              <div style="display: flex; justify-content: space-between; margin-bottom: 12px; font-size: 12px;">
                <span style="color: var(--text-muted);">负重: {{ calculateEncumbrance() }}/{{ selectedCharacter?.maxCarryWeight || 45 }} lb</span>
                <span style="color: var(--accent-cyan);">💰 {{ selectedCharacter?.gold || 0 }}gp {{ selectedCharacter?.silver || 0 }}sp {{ selectedCharacter?.copper || 0 }}cp</span>
              </div>
              <div class="inventory-grid" v-if="selectedCharacter?.inventory?.length">
                <div v-for="item in selectedCharacter.inventory" :key="item.id" class="inv-item" @click="showItemDetail(item)">
                  <span class="inv-item-icon">{{ item.icon || '📦' }}</span>
                  <span class="inv-item-name">{{ item.name }}</span>
                  <span class="inv-item-count">x{{ item.quantity }}</span>
                </div>
              </div>
              <div v-else class="empty-state">背包空空如也</div>
            </div>
            
            <!-- 背景 Tab -->
            <div v-show="activeTab === 'story'" class="tab-panel active">
              <!-- 背景故事 -->
              <div class="story-category">
                <div class="story-category-header" style="cursor: default;">
                  <span class="story-category-title">📖 背景故事</span>
                </div>
                <div class="story-category-content" style="display: block;">
                  <p class="backstory-text">{{ selectedCharacter?.backstory || '暂无背景故事' }}</p>
                </div>
              </div>
              
              <!-- 兴趣爱好 -->
              <div class="story-category" :class="{ collapsed: collapsedSections.storyHobbies }">
                <div class="story-category-header" @click="toggleStorySection('storyHobbies')">
                  <span class="story-category-title">🎨 兴趣爱好</span>
                  <span class="story-category-toggle">{{ collapsedSections.storyHobbies ? '▶' : '▼' }}</span>
                </div>
                <div class="story-category-content">
                  <div class="appearance-section">
                    <div class="appearance-item">
                      <span class="appearance-label">兴趣爱好</span>
                      <span class="appearance-value">{{ selectedCharacter?.hobbies || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">喜欢的事物</span>
                      <span class="appearance-value">{{ selectedCharacter?.likes || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">讨厌的事物</span>
                      <span class="appearance-value">{{ selectedCharacter?.dislikes || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">最喜欢的食物</span>
                      <span class="appearance-value">{{ selectedCharacter?.favoriteFood || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">禁忌话题</span>
                      <span class="appearance-value">{{ selectedCharacter?.taboos || '未设定' }}</span>
                    </div>
                  </div>
                </div>
              </div>
              
              <!-- 核心性格 -->
              <div class="story-category" :class="{ collapsed: collapsedSections.storyPersonality }">
                <div class="story-category-header" @click="toggleStorySection('storyPersonality')">
                  <span class="story-category-title">🎭 核心性格</span>
                  <span class="story-category-toggle">{{ collapsedSections.storyPersonality ? '▶' : '▼' }}</span>
                </div>
                <div class="story-category-content">
                  <div class="appearance-section">
                    <div class="appearance-item">
                      <span class="appearance-label">性格标签</span>
                      <span class="appearance-value">{{ selectedCharacter?.personalityTags || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">性格描述</span>
                      <span class="appearance-value">{{ selectedCharacter?.personality || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">表面性格</span>
                      <span class="appearance-value">{{ selectedCharacter?.surfacePersonality || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">内在性格</span>
                      <span class="appearance-value">{{ selectedCharacter?.innerPersonality || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">矛盾点</span>
                      <span class="appearance-value">{{ selectedCharacter?.contradiction || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">动机目标</span>
                      <span class="appearance-value">{{ selectedCharacter?.motivation || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">成长轨迹</span>
                      <span class="appearance-value">{{ selectedCharacter?.growthArc || '未设定' }}</span>
                    </div>
                  </div>
                </div>
              </div>
              
              <!-- 说话风格 -->
              <div class="story-category" :class="{ collapsed: collapsedSections.storySpeech }">
                <div class="story-category-header" @click="toggleStorySection('storySpeech')">
                  <span class="story-category-title">💬 说话风格</span>
                  <span class="story-category-toggle">{{ collapsedSections.storySpeech ? '▶' : '▼' }}</span>
                </div>
                <div class="story-category-content">
                  <div class="appearance-section">
                    <div class="appearance-item">
                      <span class="appearance-label">说话风格</span>
                      <span class="appearance-value">{{ selectedCharacter?.speakingStyle || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">口头禅</span>
                      <span class="appearance-value">{{ selectedCharacter?.catchphrase || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">说话习惯</span>
                      <span class="appearance-value">{{ selectedCharacter?.speakingHabit || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">语气</span>
                      <span class="appearance-value">{{ selectedCharacter?.toneOfVoice || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">语言风格</span>
                      <span class="appearance-value">{{ selectedCharacter?.languageStyle || '未设定' }}</span>
                    </div>
                  </div>
                </div>
              </div>
              
              <!-- 理想、牵绊、缺点 -->
              <div class="story-category">
                <div class="story-category-header" style="cursor: default;">
                  <span class="story-category-title">💭 理想、牵绊与缺点</span>
                </div>
                <div class="story-category-content" style="display: block;">
                  <div class="appearance-section">
                    <div class="appearance-item">
                      <span class="appearance-label">理想</span>
                      <span class="appearance-value">{{ selectedCharacter?.ideals || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">牵绊</span>
                      <span class="appearance-value">{{ selectedCharacter?.bonds || '未设定' }}</span>
                    </div>
                    <div class="appearance-item">
                      <span class="appearance-label">缺点</span>
                      <span class="appearance-value">{{ selectedCharacter?.flaws || '未设定' }}</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
            
            <!-- 法术 Tab -->
            <div v-show="activeTab === 'spells'" class="tab-panel active">
              <div class="spell-sections">
                <!-- 施法信息 -->
                <div class="spell-category" :class="{ collapsed: collapsedSections.spellInfo }">
                  <div class="spell-category-header" @click="toggleSpellSection('spellInfo')">
                    <span class="spell-category-title">🔮 施法信息</span>
                    <span class="spell-category-toggle">{{ collapsedSections.spellInfo ? '▶' : '▼' }}</span>
                  </div>
                  <div class="spell-category-content">
                    <div class="appearance-section">
                      <div class="appearance-item">
                        <span class="appearance-label">施法能力</span>
                        <span class="appearance-value">{{ selectedCharacter?.spellcastingAbility || '魅力' }}</span>
                      </div>
                      <div class="appearance-item">
                        <span class="appearance-label">法术豁免DC</span>
                        <span class="appearance-value">{{ selectedCharacter?.spellSaveDc || 13 }}</span>
                      </div>
                      <div class="appearance-item">
                        <span class="appearance-label">法术攻击加值</span>
                        <span class="appearance-value">+{{ selectedCharacter?.spellAttackBonus || 5 }}</span>
                      </div>
                    </div>
                  </div>
                </div>
                
                <!-- 法术位 -->
                <div class="spell-category" :class="{ collapsed: collapsedSections.spellSlots }">
                  <div class="spell-category-header" @click="toggleSpellSection('spellSlots')">
                    <span class="spell-category-title">💠 法术位</span>
                    <span class="spell-category-toggle">{{ collapsedSections.spellSlots ? '▶' : '▼' }}</span>
                  </div>
                  <div class="spell-category-content">
                    <div class="spell-slots-by-level">
                      <div v-for="level in availableSpellSlotLevels" :key="level" class="spell-slot-level-group">
                        <div class="spell-slot-level-header">{{ level }}环法术位</div>
                        <div class="spell-slot-circles">
                          <div v-for="n in getSpellSlotTotal(level)" :key="n" 
                               class="spell-slot-circle"
                               :class="{ 'used': n > getSpellSlotRemaining(level) }">
                          </div>
                        </div>
                        <div class="spell-slot-count">{{ getSpellSlotRemaining(level) }}/{{ getSpellSlotTotal(level) }}</div>
                      </div>
                    </div>
                  </div>
                </div>
                
                <!-- 已知法术 -->
                <div class="spell-category" :class="{ collapsed: collapsedSections.knownSpells }">
                  <div class="spell-category-header" @click="toggleSpellSection('knownSpells')">
                    <span class="spell-category-title">📜 已知法术</span>
                    <span class="spell-category-toggle">{{ collapsedSections.knownSpells ? '▶' : '▼' }}</span>
                  </div>
                  <div class="spell-category-content">
                    <div class="spell-list" v-if="parsedKnownSpells.length">
                      <div class="spell-level-group" v-for="(spells, level) in groupedKnownSpells" :key="level">
                        <div class="spell-level-header">{{ level }}</div>
                        <div class="spell-item" v-for="spell in spells" :key="spell.id" @click="showFeatureDetail('spell', spell)">
                          <span class="spell-name">{{ spell.name }}</span>
                        </div>
                      </div>
                    </div>
                    <div v-else class="empty-state">暂无已知法术</div>
                  </div>
                </div>
                
                <!-- 职业特性 -->
                <div class="spell-category" :class="{ collapsed: collapsedSections.classFeatures }">
                  <div class="spell-category-header" @click="toggleSpellSection('classFeatures')">
                    <span class="spell-category-title">⚔️ 职业特性</span>
                    <span class="spell-category-toggle">{{ collapsedSections.classFeatures ? '▶' : '▼' }}</span>
                  </div>
                  <div class="spell-category-content">
                    <div class="feature-list" v-if="parsedClassFeatures.length">
                      <div class="feature-item" v-for="(feature, idx) in parsedClassFeatures" :key="idx" @click="showFeatureDetail('class', feature)">
                        <span class="feature-name">{{ feature }}</span>
                      </div>
                    </div>
                    <div v-else class="empty-state">暂无职业特性</div>
                  </div>
                </div>
                
                <!-- 种族特性 -->
                <div class="spell-category" :class="{ collapsed: collapsedSections.raceFeatures }">
                  <div class="spell-category-header" @click="toggleSpellSection('raceFeatures')">
                    <span class="spell-category-title">🧬 种族特性</span>
                    <span class="spell-category-toggle">{{ collapsedSections.raceFeatures ? '▶' : '▼' }}</span>
                  </div>
                  <div class="spell-category-content">
                    <div class="feature-list" v-if="parsedRaceFeatures.length">
                      <div class="feature-item" v-for="(feature, idx) in parsedRaceFeatures" :key="idx" @click="showFeatureDetail('race', feature)">
                        <span class="feature-name">{{ feature }}</span>
                      </div>
                    </div>
                    <div v-else class="empty-state">暂无种族特性</div>
                  </div>
                </div>
                
                <!-- 装备特殊能力 -->
                <div class="spell-category" :class="{ collapsed: collapsedSections.equipAbilities }">
                  <div class="spell-category-header" @click="toggleSpellSection('equipAbilities')">
                    <span class="spell-category-title">⚡ 装备特殊能力</span>
                    <span class="spell-category-toggle">{{ collapsedSections.equipAbilities ? '▶' : '▼' }}</span>
                  </div>
                  <div class="spell-category-content">
                    <div class="feature-list" v-if="parsedEquipAbilities.length">
                      <div class="feature-item" v-for="(ability, idx) in parsedEquipAbilities" :key="idx" @click="showFeatureDetail('equipment', ability)">
                        <span class="feature-name">{{ ability.name }}</span>
                        <span class="feature-source" v-if="ability.source">{{ ability.source }}</span>
                      </div>
                    </div>
                    <div v-else class="empty-state">暂无装备特殊能力</div>
                  </div>
                </div>
              </div>
            </div>
            
            <!-- 爱技巧 Tab -->
            <div v-show="activeTab === 'love'" class="tab-panel active">
              <div class="love-section">
                
                <!-- 核心属性 -->
                <div class="love-group">
                  <div class="love-group-title">💖 核心属性</div>
                  <div class="love-grid">
                    <div class="love-item">
                      <span class="love-label">天真度</span>
                      <div class="love-bar">
                        <div class="love-fill purity" :style="{ width: (selectedCharacter?.purity || 0) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.purity || 0 }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">认知广度</span>
                      <div class="love-bar">
                        <div class="love-fill awareness" :style="{ width: (selectedCharacter?.sexualAwareness || 0) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.sexualAwareness || 0 }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">意志力</span>
                      <div class="love-bar">
                        <div class="love-fill willpower" :style="{ width: (selectedCharacter?.willpower || 0) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.willpower || 0 }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">解放度</span>
                      <div class="love-bar">
                        <div class="love-fill lewdness" :style="{ width: (selectedCharacter?.lewdness || 0) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.lewdness || 0 }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">展示欲</span>
                      <div class="love-bar">
                        <div class="love-fill exhibitionism" :style="{ width: (selectedCharacter?.exhibitionism || 0) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.exhibitionism || 0 }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">探索欲</span>
                      <div class="love-bar">
                        <div class="love-fill xenophilia" :style="{ width: (selectedCharacter?.xenophilia || 0) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.xenophilia || 0 }}</span>
                    </div>
                  </div>
                </div>
                
                <!-- 感知度 -->
                <div class="love-group">
                  <div class="love-group-title">💫 感知度</div>
                  <div class="love-grid sensitivity">
                    <div class="love-item">
                      <span class="love-label">口部</span>
                      <div class="love-bar">
                        <div class="love-fill sensitivity" :style="{ width: ((selectedCharacter?.mouthSensitivity || 0) / 10) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.mouthSensitivity || 0 }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">胸部</span>
                      <div class="love-bar">
                        <div class="love-fill sensitivity" :style="{ width: ((selectedCharacter?.chestSensitivity || 0) / 10) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.chestSensitivity || 0 }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">后部</span>
                      <div class="love-bar">
                        <div class="love-fill sensitivity" :style="{ width: ((selectedCharacter?.analSensitivity || 0) / 10) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.analSensitivity || 0 }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">核心</span>
                      <div class="love-bar">
                        <div class="love-fill sensitivity" :style="{ width: ((selectedCharacter?.genitalSensitivity || 0) / 10) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.genitalSensitivity || 0 }}</span>
                    </div>
                  </div>
                </div>
                
                <!-- 体液属性 -->
                <div class="love-group">
                  <div class="love-group-title">💧 体液属性</div>
                  <div class="love-grid fluid">
                    <div class="love-item">
                      <span class="love-label">储量A</span>
                      <span class="love-value">{{ selectedCharacter?.semenCapacity || 0 }}ml</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">储量B</span>
                      <span class="love-value">{{ selectedCharacter?.milkCapacity || 0 }}ml</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">分泌状态</span>
                      <span class="love-value">{{ selectedCharacter?.isLactating ? '是' : '否' }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">前部湿润</span>
                      <span class="love-value">{{ selectedCharacter?.vaginalWetness || 0 }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">后部湿润</span>
                      <span class="love-value">{{ selectedCharacter?.analWetness || 0 }}</span>
                    </div>
                  </div>
                </div>
                
                <!-- 状态属性 -->
                <div class="love-group">
                  <div class="love-group-title">📊 状态属性</div>
                  <div class="love-grid status">
                    <div class="love-item">
                      <span class="love-label">疼痛</span>
                      <div class="love-bar">
                        <div class="love-fill pain" :style="{ width: (selectedCharacter?.pain || 0) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.pain || 0 }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">疲劳</span>
                      <div class="love-bar">
                        <div class="love-fill fatigue" :style="{ width: (selectedCharacter?.fatigue || 0) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.fatigue || 0 }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">压力</span>
                      <div class="love-bar">
                        <div class="love-fill stress" :style="{ width: (selectedCharacter?.stress || 0) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.stress || 0 }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">清醒度</span>
                      <div class="love-bar">
                        <div class="love-fill sobriety" :style="{ width: (selectedCharacter?.sobriety || 0) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.sobriety || 0 }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">饥饿</span>
                      <div class="love-bar">
                        <div class="love-fill hunger" :style="{ width: (selectedCharacter?.hunger || 0) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.hunger || 0 }}</span>
                    </div>
                    <div class="love-item">
                      <span class="love-label">口渴</span>
                      <div class="love-bar">
                        <div class="love-fill thirst" :style="{ width: (selectedCharacter?.thirst || 0) + '%' }"></div>
                      </div>
                      <span class="love-value">{{ selectedCharacter?.thirst || 0 }}</span>
                    </div>
                  </div>
                </div>
                
                <!-- 技能属性 -->
                <div class="love-group">
                  <div class="love-group-title">🎯 技能等级</div>
                  <div class="skill-list">
                    <div class="skill-item">
                      <span class="skill-label">前部</span>
                      <span class="skill-rank" :class="'rank-' + (selectedCharacter?.vaginalSkill || 'F').toLowerCase()">{{ selectedCharacter?.vaginalSkill || 'F' }}</span>
                    </div>
                    <div class="skill-item">
                      <span class="skill-label">后部</span>
                      <span class="skill-rank" :class="'rank-' + (selectedCharacter?.analSkill || 'F').toLowerCase()">{{ selectedCharacter?.analSkill || 'F' }}</span>
                    </div>
                    <div class="skill-item">
                      <span class="skill-label">胸部</span>
                      <span class="skill-rank" :class="'rank-' + (selectedCharacter?.chestSkill || 'F').toLowerCase()">{{ selectedCharacter?.chestSkill || 'F' }}</span>
                    </div>
                    <div class="skill-item">
                      <span class="skill-label">口部</span>
                      <span class="skill-rank" :class="'rank-' + (selectedCharacter?.oralSkill || 'F').toLowerCase()">{{ selectedCharacter?.oralSkill || 'F' }}</span>
                    </div>
                    <div class="skill-item">
                      <span class="skill-label">下位</span>
                      <span class="skill-rank" :class="'rank-' + (selectedCharacter?.penisSkill || 'F').toLowerCase()">{{ selectedCharacter?.penisSkill || 'F' }}</span>
                    </div>
                  </div>
                </div>
                
              </div>
            </div>
            
          </div>
          
        </div>
      </aside>
      
      <!-- 中间主内容区 -->
      <main class="main-content">
        
        <!-- 游戏时间显示 -->
        <div class="game-time-bar" :class="gameTime.timeOfDay">
          <div class="time-display">
            <span>📅</span>
            <span>第 <span class="time-value">{{ gameTime.day }}</span> 天</span>
          </div>
          <div class="time-display">
            <span>🕐</span>
            <span class="time-value">{{ String(gameTime.hour).padStart(2, '0') }}:{{ String(gameTime.minute).padStart(2, '0') }}</span>
          </div>
          <span class="time-period">{{ getTimeEmoji(gameTime.timeOfDay) }} {{ getTimeDescription(gameTime.timeOfDay) }}</span>
          <div class="weather-display">
            <span>🌤️</span>
            <span>晴朗，微风</span>
          </div>
          <!-- 时间流逝提示 -->
          <div v-if="timePassedMinutes > 0" class="time-passed-badge">
            ⏳ +{{ timePassedMinutes }}分钟
          </div>
        </div>
        
        <!-- 对话区域 -->
        <div class="chat-area" ref="messagesContainer">
          
          <div v-for="msg in messages" :key="msg.id" class="message" :class="[getMessageType(msg)?.toLowerCase() || 'player', { 'npc-message': isNpcMessage(msg) }]">
            <!-- DM/NPC/恋人：头像和内容都在左 -->
            <template v-if="isNpcMessage(msg)">
              <div class="message-avatar" :class="getRoleColorClass(getMessageType(msg))" @click="onMessageAvatarClick(msg)">
                <img v-if="msg.avatar" :src="msg.avatar" class="avatar-img" />
                <span v-else>{{ (msg.characterName || msg.senderName)?.charAt(0) }}</span>
              </div>
              <div class="message-content">
                <div class="message-header">
                  <span class="message-sender" :class="getRoleColorClass(getMessageType(msg))" @click="onMessageAvatarClick(msg)">{{ msg.characterName || msg.senderName || (getMessageType(msg) === 'DM' ? 'DM' : '') }}</span>
                  <span class="message-time">{{ formatGameTime(msg.gameTime) }}</span>
                </div>
                <div class="message-bubble" v-html="formatMessage(msg.content)"></div>
                <div v-if="msg.isStreaming" class="typing-indicator">
                  <span class="typing-dot"></span>
                  <span class="typing-dot"></span>
                  <span class="typing-dot"></span>
                </div>
              </div>
            </template>
            <!-- 主角/玩家：头像在右，内容在左 -->
            <template v-else>
              <div class="message-content-right">
                <div class="message-header">
                  <span class="message-sender" :class="getRoleColorClass(getMessageType(msg))" @click="onMessageAvatarClick(msg)">{{ msg.characterName || msg.senderName || '玩家' }}</span>
                  <span class="message-time">{{ formatGameTime(msg.gameTime) }}</span>
                </div>
                <div class="message-bubble" v-html="formatMessage(msg.content)"></div>
              </div>
              <div class="message-avatar" :class="getRoleColorClass(getMessageType(msg))" @click="onMessageAvatarClick(msg)">
                <img v-if="msg.avatar" :src="msg.avatar" class="avatar-img" />
                <span v-else>{{ (msg.characterName || msg.senderName)?.charAt(0) || '玩' }}</span>
              </div>
            </template>
          </div>
          
          <!-- 骰子结果 -->
          <div v-if="lastRollResult" class="dice-roll">
            <span class="dice-icon">🎲</span>
            <span>{{ lastRollResult.type }}检定</span>
            <span class="dice-result">{{ lastRollResult.total }}</span>
            <span class="dice-detail">(d20: {{ lastRollResult.roll }}<span v-if="lastRollResult.modifier > 0"> +{{ lastRollResult.modifier }}</span>)</span>
            <span :style="{ color: lastRollResult.success ? 'var(--accent-green)' : 'var(--accent-red)' }">{{ lastRollResult.success ? '成功!' : '失败' }}</span>
          </div>
          
        </div>
        
        <!-- 战斗回合信息条 -->
        <div v-if="combatInfo" class="combat-turn-wrapper" :class="{ collapsed: combatBarCollapsed }">
          <!-- 折叠时的简洁显示 -->
          <div v-if="combatBarCollapsed" class="combat-turn-collapsed" @click="combatBarCollapsed = false">
            <span class="collapsed-text">⚔️ 第 {{ combatInfo.round }} 轮 - {{ getCurrentUnit()?.name }} 进攻中</span>
            <span class="collapsed-hint">点击展开</span>
          </div>
          <!-- 展开时的完整显示 -->
          <div v-else class="combat-turn-expanded">
            <div class="turn-order-scroll">
              <div class="turn-order" ref="turnOrderRef">
                <!-- 回合信息 -->
                <div class="turn-round-simple">
                  <span class="turn-round-text">第 {{ combatInfo.round }} 轮</span>
                </div>
                <!-- 角色列表 -->
                <div v-for="(unit, idx) in combatInfo.initiative" :key="unit.id" 
                     class="turn-unit" 
                     :class="[unit.roleType?.toLowerCase() || 'npc', { current: unit.isCurrent, acted: idx < currentTurnIndex }]">
                  <div class="turn-avatar">{{ unit.name?.charAt(0) }}</div>
                  <span class="turn-name">{{ unit.name }}</span>
                  <span v-if="unit.isCurrent" class="turn-status">进攻中</span>
                  <span v-else-if="idx < currentTurnIndex" class="turn-status acted">已行动</span>
                </div>
              </div>
            </div>
            <button class="turn-toggle-btn" @click="combatBarCollapsed = true" title="折叠">▼</button>
          </div>
        </div>
        
        <!-- 输入区域 -->
        <div class="input-area">
          <div class="input-toolbar">
            <button class="toolbar-btn" @click="handleQuickAction('dice')">🎲 骰子</button>
            <button class="toolbar-btn" @click="handleQuickAction('attack')">⚔️ 攻击</button>
            <button class="toolbar-btn" @click="handleQuickAction('spell')">✨ 法术</button>
            <button class="toolbar-btn" @click="handleQuickAction('item')">🎒 物品</button>
            <button class="toolbar-btn" @click="handleQuickAction('move')">🏃 移动</button>
            <button class="toolbar-btn" @click="handleQuickAction('perception')">👁️ 侦查</button>
            <button class="toolbar-btn" @click="handleQuickAction('confession')">💕 告白</button>
            <button class="toolbar-btn" @click="handleQuickAction('accept')">✅ 接受</button>
            <button class="toolbar-btn" @click="handleQuickAction('reject')">❌ 反对</button>
          </div>
          <div class="input-box">
            <!-- 流式状态显示 -->
            <div v-if="isStreaming" class="stream-status">
              <span class="stream-dot"></span>
              <span class="stream-label">{{ streamingCharacterName || 'DM' }} 正在输入...</span>
              <span class="stream-chars">{{ streamCharCount }} 字</span>
              <span class="stream-time">{{ ((Date.now() - streamStartTime) / 1000).toFixed(1) }}s</span>
              <button class="stop-stream-btn" @click="stopStream" title="停止生成">■</button>
            </div>
            <div class="input-row">
              <textarea 
                class="input-field" 
                v-model="inputMessage" 
                :disabled="isStreaming"
                placeholder="描述你的行动...（按 Enter 发送，Shift+Enter 换行）" 
                @keydown.enter.prevent="sendMessage"
              ></textarea>
              <button class="send-btn" @click="sendMessage" :disabled="isStreaming || !inputMessage.trim()">➤</button>
            </div>
          </div>
          <div class="quick-actions">
            <span class="action-chip" @click="inputMessage = '我需要更多信息'">"我需要更多信息"</span>
            <span class="action-chip" @click="inputMessage = '准备战斗'">"准备战斗"</span>
            <span class="action-chip" @click="inputMessage = '尝试交涉'">"尝试交涉"</span>
            <span class="action-chip" @click="inputMessage = '使用侦测魔法'">"使用侦测魔法"</span>
            <span class="action-chip" @click="inputMessage = '询问伙伴意见'">"询问伙伴意见"</span>
          </div>
        </div>
        
      </main>
      
      <!-- 右侧面板（状态效果）-->
      <aside class="right-panel" :class="{ collapsed: rightPanelCollapsed }">
        <button class="right-panel-toggle" @click="rightPanelCollapsed = !rightPanelCollapsed">
          {{ rightPanelCollapsed ? '◀' : '▶' }}
        </button>
        
        <div class="right-panel-content" v-show="!rightPanelCollapsed">
          
          <!-- 状态效果 - 可折叠 -->
          <div class="collapsible-section" :class="{ collapsed: !expandedSections.conditions }">
            <div class="panel-header" @click="toggleSection('conditions')">
              <span class="panel-title">⚡ {{ selectedCharacter?.name || '角色' }}的状态</span>
              <span class="panel-toggle-icon">▼</span>
            </div>
            <div class="panel-body">
              <!-- DND状态效果 -->
              <div class="condition-section-title" v-if="activeConditions.length">DND状态</div>
              <div class="condition-list" v-if="activeConditions.length">
                <div v-for="condition in activeConditions" :key="condition.id" class="condition-item" :class="condition.type" @click="showConditionDetail(condition)">
                  <div class="condition-icon">{{ condition.icon || '⚡' }}</div>
                  <div class="condition-info">
                    <div class="condition-name">{{ condition.name }}</div>
                    <div class="condition-duration">{{ condition.duration }}</div>
                  </div>
                </div>
              </div>
              
              <!-- 状态属性（从爱技能移动过来） -->
              <div class="condition-section-title">身体状态</div>
              <div class="status-attr-list">
                <div class="status-attr-item">
                  <span class="status-attr-label">疼痛</span>
                  <div class="status-attr-bar">
                    <div class="status-attr-fill pain" :style="{ width: (selectedCharacter?.pain || 0) + '%' }"></div>
                  </div>
                  <span class="status-attr-value">{{ selectedCharacter?.pain || 0 }}</span>
                </div>
                <div class="status-attr-item">
                  <span class="status-attr-label">疲劳</span>
                  <div class="status-attr-bar">
                    <div class="status-attr-fill fatigue" :style="{ width: (selectedCharacter?.fatigue || 0) + '%' }"></div>
                  </div>
                  <span class="status-attr-value">{{ selectedCharacter?.fatigue || 0 }}</span>
                </div>
                <div class="status-attr-item">
                  <span class="status-attr-label">压力</span>
                  <div class="status-attr-bar">
                    <div class="status-attr-fill stress" :style="{ width: (selectedCharacter?.stress || 0) + '%' }"></div>
                  </div>
                  <span class="status-attr-value">{{ selectedCharacter?.stress || 0 }}</span>
                </div>
                <div class="status-attr-item">
                  <span class="status-attr-label">清醒度</span>
                  <div class="status-attr-bar">
                    <div class="status-attr-fill sobriety" :style="{ width: (selectedCharacter?.sobriety || 0) + '%' }"></div>
                  </div>
                  <span class="status-attr-value">{{ selectedCharacter?.sobriety || 0 }}</span>
                </div>
                <div class="status-attr-item">
                  <span class="status-attr-label">饥饿</span>
                  <div class="status-attr-bar">
                    <div class="status-attr-fill hunger" :style="{ width: (selectedCharacter?.hunger || 0) + '%' }"></div>
                  </div>
                  <span class="status-attr-value">{{ selectedCharacter?.hunger || 0 }}</span>
                </div>
                <div class="status-attr-item">
                  <span class="status-attr-label">口渴</span>
                  <div class="status-attr-bar">
                    <div class="status-attr-fill thirst" :style="{ width: (selectedCharacter?.thirst || 0) + '%' }"></div>
                  </div>
                  <span class="status-attr-value">{{ selectedCharacter?.thirst || 0 }}</span>
                </div>
              </div>
              
              <div v-if="!activeConditions.length && !hasStatusAttrs" style="text-align: center; color: var(--text-muted); padding: 16px;">无状态效果</div>
            </div>
          </div>
          
          <!-- 战斗信息 - 可折叠 -->
          <div class="collapsible-section" :class="{ collapsed: !expandedSections.combat }">
            <div class="panel-header" @click="toggleSection('combat')">
              <span class="panel-title">⚔️ 战斗信息</span>
              <span class="panel-toggle-icon">▼</span>
            </div>
            <div class="panel-body">
              <!-- DND战斗流程规则 -->
              <div class="combat-rules">
                <div class="combat-rules-title">📋 战斗流程</div>
                <div class="combat-rules-list">
                  <div class="combat-rule-item"><span class="rule-num">1</span>先攻检定：d20 + 敏捷修正</div>
                  <div class="combat-rule-item"><span class="rule-num">2</span>按先攻值从高到低行动</div>
                  <div class="combat-rule-item"><span class="rule-num">3</span>回合内：移动 + 动作 + 附赠动作</div>
                  <div class="combat-rule-item"><span class="rule-num">4</span>攻击检定：d20 + 熟练加值 + 属性修正</div>
                  <div class="combat-rule-item"><span class="rule-num">5</span>伤害掷骰：武器/法术伤害 + 修正</div>
                </div>
              </div>
              <div class="combat-info" v-if="combatInfo">
                <div class="combat-round">
                  <div style="color: var(--text-muted); font-size: 11px;">当前回合</div>
                  <div class="combat-round-number">第 {{ combatInfo.round }} 轮</div>
                </div>
                <div class="initiative-list">
                  <div v-for="unit in combatInfo.initiative" :key="unit.id" class="initiative-item" :class="{ current: unit.isCurrent }">
                    <span class="initiative-score">{{ unit.initiative }}</span>
                    <span class="initiative-name">{{ unit.name }}</span>
                    <span class="initiative-hp">{{ unit.currentHp }}/{{ unit.maxHp }}</span>
                  </div>
                </div>
              </div>
              <div v-else style="text-align: center; color: var(--text-muted); padding: 16px;">未进入战斗</div>
            </div>
          </div>
          
          <!-- 地图 - 可折叠 -->
          <div class="collapsible-section" :class="{ collapsed: !expandedSections.map }">
            <div class="panel-header" @click="toggleSection('map')">
              <span class="panel-title">🗺️ 当前地图</span>
              <span class="panel-toggle-icon">▼</span>
            </div>
            <div class="panel-body">
              <div v-if="currentMapData" class="map-info">
                <!-- 地图图片 -->
                <div class="map-image-container">
                  <img v-if="currentMapData.imageUrl" :src="currentMapData.imageUrl" class="map-image" alt="地图" />
                  <div v-else class="map-image-placeholder">
                    <span class="placeholder-icon">🗺️</span>
                    <span class="placeholder-text">暂无地图图片</span>
                  </div>
                </div>
                <!-- 地图名称 -->
                <div class="map-name">{{ currentMapData.name }}</div>
                <!-- 地图描述 -->
                <div v-if="currentMapData.description" class="map-description">
                  📍 {{ currentMapData.description }}
                </div>
              </div>
              <div v-else class="map-info">
                <!-- 空地图占位 -->
                <div class="map-image-container">
                  <div class="map-image-placeholder empty">
                    <span class="placeholder-icon">🗺️</span>
                    <span class="placeholder-text">未选择地图</span>
                  </div>
                </div>
                <div class="map-name" style="color: var(--text-muted);">暂无地图</div>
              </div>
            </div>
          </div>
          
          <!-- AI 提示词 - 可折叠 -->
          <div class="collapsible-section" :class="{ collapsed: !expandedSections.ai }">
            <div class="panel-header" @click="toggleSection('ai')">
              <span class="panel-title">🤖 AI 提示词</span>
              <span class="panel-toggle-icon">▼</span>
            </div>
            <div class="panel-body">
              <div style="font-size: 12px; color: var(--text-secondary); line-height: 1.6;">
                <div style="margin-bottom: 8px;"><span style="color: var(--accent-blue);">场景:</span> {{ aiPromptPreview.scene || '酒馆地窖' }}</div>
                <div style="margin-bottom: 8px;"><span style="color: var(--accent-blue);">氛围:</span> {{ aiPromptPreview.atmosphere || '神秘、紧张' }}</div>
                <div style="margin-bottom: 8px;"><span style="color: var(--accent-blue);">NPC态度:</span> {{ aiPromptPreview.npcAttitude || '好奇、试探' }}</div>
                <div><span style="color: var(--accent-blue);">建议:</span> {{ aiPromptPreview.suggestion || '推进剧情，揭示线索' }}</div>
              </div>
            </div>
          </div>
          
          <!-- 物品详情 - 可折叠 -->
          <div class="collapsible-section" :class="{ collapsed: !expandedSections.itemDetail }">
            <div class="panel-header" @click="toggleSection('itemDetail')">
              <span class="panel-title">📦 物品详情</span>
              <span class="panel-toggle-icon">▼</span>
            </div>
            <div class="panel-body">
              <div v-if="selectedItem" class="item-detail">
                <div class="item-detail-header">
                  <span class="item-detail-icon">{{ selectedItem.icon || '📦' }}</span>
                  <span class="item-detail-name">{{ selectedItem.name }}</span>
                </div>
                <div class="item-detail-type" v-if="selectedItem.type">{{ selectedItem.type }}</div>
                <div class="item-detail-desc">{{ selectedItem.description || '暂无描述' }}</div>
                <div class="item-detail-stats" v-if="selectedItem.stats">
                  <div v-for="(value, key) in selectedItem.stats" :key="key" class="item-stat">
                    <span class="stat-label">{{ key }}</span>
                    <span class="stat-value">{{ value }}</span>
                  </div>
                </div>
                <div class="item-detail-abilities" v-if="selectedItem.specialAbility">
                  <div class="ability-title">⚡ 特殊能力</div>
                  <div class="ability-name">{{ selectedItem.specialAbility }}</div>
                  <div class="ability-desc" v-if="selectedItem.abilityDescription">{{ selectedItem.abilityDescription }}</div>
                </div>
              </div>
              <div v-else style="text-align: center; color: var(--text-muted); padding: 16px;">点击物品查看详情</div>
            </div>
          </div>
          
          <!-- 技能详情 - 可折叠 -->
          <div class="collapsible-section" :class="{ collapsed: !expandedSections.featureDetail }">
            <div class="panel-header" @click="toggleSection('featureDetail')">
              <span class="panel-title">🔮 技能详情</span>
              <span class="panel-toggle-icon">▼</span>
            </div>
            <div class="panel-body">
              <div v-if="selectedFeature" class="feature-detail">
                <div class="feature-detail-header">
                  <span class="feature-detail-type">{{ 
                    selectedFeature.type === 'class' ? '职业特性' : 
                    selectedFeature.type === 'race' ? '种族特性' : 
                    selectedFeature.type === 'spell' ? '法术' : 
                    selectedFeature.type === 'condition' ? '状态效果' :
                    '装备能力' 
                  }}</span>
                  <span class="feature-detail-name">{{ selectedFeature.name }}</span>
                </div>
                <div class="feature-detail-source" v-if="selectedFeature.source">来源: {{ selectedFeature.source }}</div>
                <div class="feature-detail-desc">{{ selectedFeature.description || '暂无详细描述' }}</div>
              </div>
              <div v-else style="text-align: center; color: var(--text-muted); padding: 16px;">点击法术/特性查看详情</div>
            </div>
          </div>
          
          <!-- AI建议系统 - 可折叠 -->
          <div class="collapsible-section" :class="{ collapsed: !expandedSections.aiSuggestions }">
            <div class="panel-header" @click="toggleSection('aiSuggestions')">
              <span class="panel-title">💡 AI建议</span>
              <span class="panel-toggle-icon">▼</span>
            </div>
            <div class="panel-body">
              <!-- 加载状态 -->
              <div v-if="aiSuggestionsLoading" class="ai-suggestion-loading">
                <div class="loading-spinner"></div>
                <span>AI正在分析场景...</span>
              </div>
              <!-- 建议列表 -->
              <div v-else-if="aiSuggestions.length" class="ai-suggestion-list">
                <div v-for="(suggestion, idx) in aiSuggestions" :key="idx" class="ai-suggestion-item" @click="applyAiSuggestion(suggestion)">
                  <span class="ai-suggestion-icon">{{ suggestion.icon }}</span>
                  <div class="ai-suggestion-info">
                    <div class="ai-suggestion-text">{{ suggestion.text }}</div>
                    <div class="ai-suggestion-desc">{{ suggestion.desc }}</div>
                  </div>
                </div>
              </div>
              <!-- 空状态 -->
              <div v-else style="text-align: center; color: var(--text-muted); padding: 16px;">
                点击上方快捷操作获取AI建议
              </div>
            </div>
          </div>
          
        </div>
      </aside>
    </div>
    
    <!-- ========== 恋人告白弹窗 ========== -->
    <div v-if="showLoverModal" class="modal-overlay" @click.self="showLoverModal = false">
      <div class="modal-content lover-proposal-modal">
        <div class="modal-header">
          <h3>💕 {{ loverProposal?.method === 'FORCED' ? '被迫的告白' : '恋人告白' }}</h3>
          <button class="modal-close" @click="showLoverModal = false">×</button>
        </div>
        <div class="modal-body">
          <div class="lover-proposal-content">
            <div class="proposal-npc">
              <span class="proposal-avatar">{{ loverProposal?.npcName?.charAt(0) || '?' }}</span>
              <span class="proposal-name">{{ loverProposal?.npcName || '神秘人' }}</span>
            </div>
            <div class="proposal-impression">
              <span class="impression-label">当前印象值：</span>
              <span class="impression-value" :class="getImpressionColorClass(loverProposal?.impression || 0)">
                {{ loverProposal?.impression || 0 }}
              </span>
            </div>
            <div class="proposal-description">{{ loverProposal?.description || '...向你表达了心意...' }}</div>
            <div class="proposal-method" v-if="loverProposal?.method === 'FORCED'">
              <span class="method-tag forced">⚠️ 强制方式</span>
              <span class="method-hint">对方综合实力较强，你需要慎重考虑...</span>
            </div>
          </div>
        </div>
        <div class="modal-footer">
          <button class="btn btn-accept" @click="handleLoverResponse(true)">
            <span class="btn-icon">💕</span>
            接受告白
          </button>
          <button class="btn btn-reject" @click="handleLoverResponse(false)">
            <span class="btn-icon">💔</span>
            婉拒
          </button>
        </div>
      </div>
    </div>
    
    <!-- ========== 告白面板弹窗 ========== -->
    <div v-if="showConfessionPanel" class="modal-overlay" @click.self="showConfessionPanel = false">
      <div class="modal-content confession-panel-modal">
        <div class="modal-header">
          <h3>💕 告白选项 - {{ currentNpcConfessionInfo?.npcName }}</h3>
          <button class="modal-close" @click="showConfessionPanel = false">×</button>
        </div>
        <div class="modal-body">
          <!-- 冷却状态 -->
          <div class="confession-cooldown-bar" v-if="confessionCooldown.cooldownEnd && getConfessionCooldownRemaining()">
            <div class="cooldown-info">
              <span class="cooldown-icon">⏰</span>
              <span class="cooldown-text">冷却中：{{ formatCooldownTime(getConfessionCooldownRemaining() || 0) }}</span>
            </div>
            <div class="cooldown-progress">
              <div class="cooldown-progress-fill" :style="{ width: Math.max(0, 100 - ((getConfessionCooldownRemaining() || 0) / (72 * 60 * 60 * 1000)) * 100) + '%' }"></div>
            </div>
          </div>
          
          <!-- 拒绝次数警告 -->
          <div class="rejection-warning" v-if="confessionCooldown.rejectionCount >= 1">
            <span class="warning-icon">⚠️</span>
            <span class="warning-text">已被拒绝 {{ confessionCooldown.rejectionCount }} 次，连续拒绝3次后NPC可能离开</span>
          </div>
          
          <!-- NPC信息 -->
          <div class="confession-npc-info" v-if="currentNpcConfessionInfo">
            <div class="npc-stat-row">
              <span class="stat-label">印象值</span>
              <div class="stat-bar">
                <div class="stat-bar-fill" :style="{ width: (currentNpcConfessionInfo.impression + 100) / 2 + '%' }"></div>
              </div>
              <span class="stat-value">{{ currentNpcConfessionInfo.impression }}</span>
            </div>
            <div class="npc-stat-row">
              <span class="stat-label">意志力</span>
              <div class="stat-bar">
                <div class="stat-bar-fill willpower" :style="{ width: currentNpcConfessionInfo.willpower + '%' }"></div>
              </div>
              <span class="stat-value">{{ currentNpcConfessionInfo.willpower }}</span>
            </div>
            <div class="npc-stat-row">
              <span class="stat-label">纯真度</span>
              <div class="stat-bar">
                <div class="stat-bar-fill purity" :style="{ width: currentNpcConfessionInfo.purity + '%' }"></div>
              </div>
              <span class="stat-value">{{ currentNpcConfessionInfo.purity }}</span>
            </div>
          </div>
          
          <!-- 告白选项列表 -->
          <div class="confession-options">
            <div v-for="option in confessionOptions" :key="option.type" 
                 class="confession-option-card"
                 :class="{ 'risk-high': option.risk === 'high', 'disabled': option.cooldown.includes('冷却') || option.cooldown.includes('礼物') }"
                 @click="executeConfession(option)">
              <div class="option-header">
                <span class="option-icon">{{ option.icon }}</span>
                <span class="option-title">{{ option.text }}</span>
                <span class="option-risk" :class="option.risk">{{ option.risk === 'low' ? '低风险' : option.risk === 'medium' ? '中风险' : '高风险' }}</span>
              </div>
              <div class="option-desc">{{ option.desc }}</div>
              <div class="option-footer">
                <div class="success-rate">
                  <span class="rate-label">成功率</span>
                  <div class="rate-bar">
                    <div class="rate-bar-fill" :class="{ 'high': option.successRate >= 70, 'medium': option.successRate >= 40 && option.successRate < 70, 'low': option.successRate < 40 }" :style="{ width: option.successRate + '%' }"></div>
                  </div>
                  <span class="rate-value">{{ option.successRate }}%</span>
                </div>
                <span class="option-cooldown" :class="{ 'on-cooldown': option.cooldown.includes('冷却') }">
                  {{ option.cooldown }}
                </span>
              </div>
            </div>
          </div>
          
          <!-- 玩家属性提示 -->
          <div class="player-ability-tip" v-if="currentNpcConfessionInfo">
            <div class="tip-title">💡 你的能力影响</div>
            <div class="tip-grid">
              <div class="tip-item">
                <span class="tip-icon">✨</span>
                <span class="tip-value">魅力 {{ protagonist?.charisma || 10 }}</span>
                <span class="tip-effect">→ 告白基础成功率</span>
              </div>
              <div class="tip-item">
                <span class="tip-icon">🗡️</span>
                <span class="tip-value">力量 {{ currentNpcConfessionInfo.physicalPower }}</span>
                <span class="tip-effect">→ 强迫物理权重</span>
              </div>
              <div class="tip-item">
                <span class="tip-icon">📚</span>
                <span class="tip-value">智力 {{ currentNpcConfessionInfo.mentalPower }}</span>
                <span class="tip-effect">→ 强迫精神权重</span>
              </div>
            </div>
          </div>
        </div>
        <div class="modal-footer">
          <button class="btn btn-secondary" @click="showConfessionPanel = false">
            取消
          </button>
        </div>
      </div>
    </div>
    
    <!-- ========== 待处理操作弹窗 ========== -->
    <div v-if="showPendingActionModal" class="modal-overlay" @click.self="showPendingActionModal = false">
      <div class="modal-content pending-action-modal">
        <div class="modal-header">
          <h3>📋 待处理事项</h3>
          <button class="modal-close" @click="showPendingActionModal = false">×</button>
        </div>
        <div class="modal-body">
          <div class="pending-action-content">
            <div class="pending-npc" v-if="pendingAction?.npcName">
              <span class="pending-npc-name">{{ pendingAction?.npcName }}</span>
              <span class="pending-npc-hint">向你提出了请求</span>
            </div>
            <div class="pending-description">{{ pendingAction?.description || '...' }}</div>
            <div class="pending-type">
              <span class="type-tag" :class="pendingAction?.type?.toLowerCase()">
                {{ getPendingActionLabel(pendingAction?.type) }}
              </span>
            </div>
          </div>
        </div>
        <div class="modal-footer">
          <button class="btn btn-accept" @click="handleAccept">
            <span class="btn-icon">✅</span>
            接受
          </button>
          <button class="btn btn-reject" @click="handleReject">
            <span class="btn-icon">❌</span>
            拒绝
          </button>
        </div>
      </div>
    </div>
    
    <!-- ========== 印象值变化动画 ========== -->
    <transition-group name="impression-fade" tag="div" class="impression-animation-container">
      <div v-for="anim in impressionAnimations" 
           :key="anim.timestamp" 
           class="impression-animation"
           :class="{ positive: anim.change > 0, negative: anim.change < 0 }">
        <span class="impression-change">
          {{ anim.change > 0 ? '+' : '' }}{{ anim.change }}
        </span>
        <span class="impression-value">
          {{ anim.newValue }}
        </span>
      </div>
    </transition-group>
    
    <!-- ========== BGM控制 ========== -->
    <div class="bgm-control" @click="toggleBgm">
      <span class="bgm-icon">{{ bgmEnabled ? '🎵' : '🔇' }}</span>
    </div>
    
    <!-- AI模型设置弹窗 -->
    <div v-if="showModelSettings" class="modal-overlay" @click.self="showModelSettings = false">
      <div class="modal-content model-settings-modal">
        <div class="modal-header">
          <h3>🤖 AI 模型设置</h3>
          <button class="modal-close" @click="showModelSettings = false">×</button>
        </div>
        <div class="modal-body">
          <div class="model-settings-list">
            <div class="model-setting-item">
              <div class="model-setting-info">
                <span class="model-setting-name">💕 情感场景</span>
                <span class="model-setting-desc">角色情感交流、日常对话</span>
              </div>
              <select v-model="aiModels.EMOTIONAL" class="model-select">
                <option value="qwen">🧠 通义千问</option>
                <option value="deepseek">🌟 DeepSeek</option>
                <option value="glm">🎯 智谱GLM</option>
                <option value="ollama-adult">🏠 本地成人模型</option>
              </select>
            </div>
            
            <div class="model-setting-item">
              <div class="model-setting-info">
                <span class="model-setting-name">💋 浪漫场景</span>
                <span class="model-setting-desc">暧昧、浪漫互动</span>
              </div>
              <select v-model="aiModels.ROMANCE" class="model-select">
                <option value="qwen">🧠 通义千问</option>
                <option value="deepseek">🌟 DeepSeek</option>
                <option value="glm">🎯 智谱GLM</option>
                <option value="ollama-adult">🏠 本地成人模型</option>
              </select>
            </div>
            
            <div class="model-setting-item">
              <div class="model-setting-info">
                <span class="model-setting-name">🔞 成人场景</span>
                <span class="model-setting-desc">亲密互动、成人内容</span>
              </div>
              <select v-model="aiModels.ADULT" class="model-select">
                <option value="qwen">🧠 通义千问</option>
                <option value="deepseek">🌟 DeepSeek</option>
                <option value="glm">🎯 智谱GLM</option>
                <option value="ollama-adult">🏠 本地成人模型</option>
              </select>
            </div>
            
            <div class="model-setting-item">
              <div class="model-setting-info">
                <span class="model-setting-name">🎲 DND冒险</span>
                <span class="model-setting-desc">玩家行动、剧情推进</span>
              </div>
              <select v-model="aiModels.DND" class="model-select">
                <option value="qwen">🧠 通义千问</option>
                <option value="deepseek">🌟 DeepSeek</option>
                <option value="glm">🎯 智谱GLM</option>
                <option value="ollama-adult">🏠 本地成人模型</option>
              </select>
            </div>
            
            <div class="model-setting-item">
              <div class="model-setting-info">
                <span class="model-setting-name">👑 DM叙事</span>
                <span class="model-setting-desc">DM描述、场景构建</span>
              </div>
              <select v-model="aiModels.DM" class="model-select">
                <option value="qwen">🧠 通义千问</option>
                <option value="deepseek">🌟 DeepSeek</option>
                <option value="glm">🎯 智谱GLM</option>
                <option value="ollama-adult">🏠 本地成人模型</option>
              </select>
            </div>
            
            <div class="model-setting-item">
              <div class="model-setting-info">
                <span class="model-setting-name">💬 普通对话</span>
                <span class="model-setting-desc">一般性对话、系统消息</span>
              </div>
              <select v-model="aiModels.NORMAL" class="model-select">
                <option value="qwen">🧠 通义千问</option>
                <option value="deepseek">🌟 DeepSeek</option>
                <option value="glm">🎯 智谱GLM</option>
                <option value="ollama-adult">🏠 本地成人模型</option>
              </select>
            </div>
            
            <div class="model-setting-item">
              <div class="model-setting-info">
                <span class="model-setting-name">⚙️ 默认模型</span>
                <span class="model-setting-desc">未分类场景使用</span>
              </div>
              <select v-model="aiModels.DEFAULT" class="model-select">
                <option value="qwen">🧠 通义千问</option>
                <option value="deepseek">🌟 DeepSeek</option>
                <option value="glm">🎯 智谱GLM</option>
                <option value="ollama-adult">🏠 本地成人模型</option>
              </select>
            </div>
            
            <div class="model-setting-item">
              <div class="model-setting-info">
                <span class="model-setting-name">💡 AI建议生成</span>
                <span class="model-setting-desc">快捷操作建议生成（基于上下文）</span>
              </div>
              <select v-model="aiModels.SUGGESTIONS" class="model-select">
                <option value="qwen">🧠 通义千问</option>
                <option value="deepseek">🌟 DeepSeek</option>
                <option value="glm">🎯 智谱GLM</option>
                <option value="ollama-adult">🏠 本地成人模型</option>
              </select>
            </div>
          </div>
        </div>
        <div class="modal-footer">
          <button class="btn-secondary" @click="showModelSettings = false">取消</button>
          <button class="btn-warning" @click="resetAllModelsToQwen">🔄 全部默认成千问</button>
          <button class="btn-primary" @click="saveModelSettings">保存设置</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useDndStore } from '@/stores/dnd'
import request from '@/utils/request'
import { sceneModelConfigApi } from '@/api'

// 路由和状态
const route = useRoute()
const router = useRouter()
const dndStore = useDndStore()
const sessionId = computed(() => route.params.sessionId as string)

// 冒险信息（从创建时传递或从数据库加载）
const adventureTitle = ref('')
const adventureWorldSetting = ref('')

const sessionTitle = computed(() => adventureTitle.value || '冒险会话 - ' + sessionId.value?.slice(-8))

// 面板状态
const leftPanelCollapsed = ref(false)
const rightPanelCollapsed = ref(false)
const activeTab = ref('basic')
const showModelSettings = ref(false)

// 角色数据
const protagonist = ref<any>(null)
const selectedCharacter = ref<any>(null)
const dmCharacter = ref<any>({ name: 'DM', roleType: 'DM' })

// 选中的物品
const selectedItem = ref<any>(null)

// 选中的特性/技能
const selectedFeature = ref<any>(null)

// 游戏时间
const gameTime = ref({
  year: 3030,
  month: 3,
  day: 1,
  hour: 8,
  minute: 0,
  second: 0,
  timeOfDay: 'morning'
})

// 消息和输入
const messages = ref<any[]>([])
const inputMessage = ref('')
const messagesContainer = ref<HTMLElement>()

// ==================== SSE流式对话状态 ====================
let streamEventSource: EventSource | null = null
const isStreaming = ref(false)
const streamingContent = ref('')
const currentStreamingMessageId = ref<number | null>(null)
const streamingCharacterId = ref<string | null>(null)
const streamingCharacterName = ref<string>('')
const streamingCharacterType = ref<string>('')
const streamCharCount = ref(0)
const streamStartTime = ref(0)

// 时间追踪
const timePassedMinutes = ref(0)
const lastTrackedGameTime = ref({ day: 1, hour: 8, minute: 0 })

// 展开的面板
const expandedSections = ref({
  conditions: true,
  combat: false,
  map: false,
  ai: false,
  itemDetail: false,
  featureDetail: false,
  aiSuggestions: false
})

// 当前地图
const currentMap = ref('')
const currentMapData = ref<any>(null)
const showMapSelector = ref(false)

// AI模型设置
const aiModels = ref({
  EMOTIONAL: 'qwen',
  ROMANCE: 'ollama-adult',
  ADULT: 'ollama-adult',
  DND: 'qwen',
  DM: 'qwen',
  NORMAL: 'qwen',
  DEFAULT: 'qwen',
  SUGGESTIONS: 'qwen'  // AI建议生成专用模型
})

// 战斗信息 - 默认显示演示数据
const combatInfo = ref<any>({
  round: 1,
  initiative: [
    { id: '1', name: '风凌', initiative: 18, isCurrent: true, currentHp: 25, maxHp: 30, roleType: 'PROTAGONIST' },
    { id: '2', name: '夜凛', initiative: 15, isCurrent: false, currentHp: 22, maxHp: 25, roleType: 'LOVER' },
    { id: '3', name: '艾尔德', initiative: 12, isCurrent: false, currentHp: 30, maxHp: 30, roleType: 'PARTNER' },
    { id: '4', name: '哥布林A', initiative: 10, isCurrent: false, currentHp: 7, maxHp: 15, roleType: 'ENEMY' },
    { id: '5', name: '哥布林B', initiative: 8, isCurrent: false, currentHp: 12, maxHp: 15, roleType: 'ENEMY' }
  ]
})

// 战斗回合条折叠状态
const combatBarCollapsed = ref(false)
const turnOrderRef = ref<HTMLElement | null>(null)

// 获取当前行动单位
function getCurrentUnit() {
  if (!combatInfo.value?.initiative) return null
  return combatInfo.value.initiative.find((u: any) => u.isCurrent)
}

// 获取当前单位角色样式类
function getCurrentUnitRoleClass() {
  const unit = getCurrentUnit()
  if (!unit) return ''
  return unit.roleType?.toLowerCase() || 'npc'
}

// 滑动回合顺序列表
function scrollTurnOrder(direction: number) {
  if (!turnOrderRef.value) return
  const scrollAmount = 100
  turnOrderRef.value.scrollBy({ left: direction * scrollAmount, behavior: 'smooth' })
}

// 当前回合索引（用于判断谁已行动）
const currentTurnIndex = computed(() => {
  if (!combatInfo.value?.initiative) return 0
  return combatInfo.value.initiative.findIndex((u: any) => u.isCurrent)
})

// 状态效果
const activeConditions = ref<any[]>([])

// 最后骰子结果
const lastRollResult = ref<any>(null)

// AI提示词预览
const aiPromptPreview = ref<any>({})

// 解析已知法术
const parsedKnownSpells = computed(() => {
  const spells: any[] = []
  const spellMap: Record<string, { name: string; level: string }> = {
    'fire-bolt': { name: '火焰箭', level: '戏法' },
    'ray-of-frost': { name: '冷冻射线', level: '戏法' },
    'shocking-grasp': { name: '电爪', level: '戏法' },
    'light': { name: '光亮术', level: '戏法' },
    'magic-missile': { name: '魔法飞弹', level: '1环' },
    'shield': { name: '护盾术', level: '1环' },
    'sleep': { name: '睡眠术', level: '1环' },
    'charm-person': { name: '魅惑人类', level: '1环' },
    'thunderwave': { name: '雷鸣波', level: '1环' },
    'scorching-ray': { name: '灼热射线', level: '2环' },
    'mirror-image': { name: '镜像术', level: '2环' },
    'misty-step': { name: '迷雾步', level: '2环' },
    'invisibility': { name: '隐形术', level: '2环' }
  }
  
  try {
    const knownSpellsStr = selectedCharacter.value?.knownSpells
    if (knownSpellsStr) {
      const spellIds = JSON.parse(knownSpellsStr)
      spellIds.forEach((id: string) => {
        if (spellMap[id]) {
          spells.push({ id, ...spellMap[id] })
        }
      })
    }
  } catch (e) {
    console.error('解析已知法术失败:', e)
  }
  return spells
})

// 解析职业特性
const parsedClassFeatures = computed(() => {
  try {
    const featuresStr = selectedCharacter.value?.classFeatures
    if (featuresStr) {
      return JSON.parse(featuresStr)
    }
  } catch (e) {
    console.error('解析职业特性失败:', e)
  }
  return []
})

// 解析种族特性
const parsedRaceFeatures = computed(() => {
  try {
    const featuresStr = selectedCharacter.value?.raceFeatures
    if (featuresStr) {
      return JSON.parse(featuresStr)
    }
  } catch (e) {
    console.error('解析种族特性失败:', e)
  }
  return []
})

// 检查是否有状态属性
const hasStatusAttrs = computed(() => {
  return (selectedCharacter.value?.pain || 0) > 0 ||
         (selectedCharacter.value?.fatigue || 0) > 0 ||
         (selectedCharacter.value?.stress || 0) > 0 ||
         (selectedCharacter.value?.hunger || 0) > 0 ||
         (selectedCharacter.value?.thirst || 0) > 0
})

// 解析装备特殊能力
const parsedEquipAbilities = computed(() => {
  const abilities: any[] = []
  const equipment = selectedCharacter.value?.equipment || {}
  
  // 遍历所有装备槽位，收集有特殊能力的装备
  Object.entries(equipment).forEach(([slotKey, item]: [string, any]) => {
    if (item && item.specialAbility && !item.name?.includes('(空)')) {
      abilities.push({
        name: item.specialAbility,
        source: item.name,
        slot: slotKey,
        description: item.abilityDescription || ''
      })
    }
  })
  
  return abilities
})

// 按等级分组的已知法术
const groupedKnownSpells = computed(() => {
  const groups: Record<string, any[]> = {}
  parsedKnownSpells.value.forEach(spell => {
    if (!groups[spell.level]) {
      groups[spell.level] = []
    }
    groups[spell.level].push(spell)
  })
  return groups
})

// 可用的法术位等级（根据角色等级和DND规则）
const availableSpellSlotLevels = computed(() => {
  const level = selectedCharacter.value?.level || 1
  const slots: number[] = []
  // 根据DND规则，施法者等级决定可用法术位等级
  // 简化规则：等级1-2: 1环, 等级3-4: 2环, 等级5-6: 3环, 以此类推
  const maxSlotLevel = Math.min(9, Math.ceil(level / 2))
  for (let i = 1; i <= maxSlotLevel; i++) {
    if (selectedCharacter.value?.['spellSlot' + i] > 0) {
      slots.push(i)
    }
  }
  return slots
})

// 获取法术位总数
function getSpellSlotTotal(level: number): number {
  return selectedCharacter.value?.['spellSlot' + level] || 0
}

// 获取法术位剩余数（这里简化处理，实际应该从后端获取已使用情况）
function getSpellSlotRemaining(level: number): number {
  // 默认返回总数，表示全部可用
  return selectedCharacter.value?.['spellSlot' + level] || 0
}

// 装备槽位分类
const functionalEquipmentSlots = [
  { key: 'torsoArmor', label: '护甲', icon: '🛡️' },
  { key: 'handRight', label: '右手', icon: '⚔️' },
  { key: 'handLeft', label: '左手', icon: '🛡️' },
  { key: 'ringLeft', label: '左戒指', icon: '💍' },
  { key: 'ringRight', label: '右戒指', icon: '💍' },
  { key: 'amulet', label: '护符', icon: '🔥' },
  { key: 'back', label: '背部', icon: '🧥' },
  { key: 'wrist', label: '护腕', icon: '✨' }
]

const cosmeticEquipmentSlots = [
  { key: 'head', label: '头部', icon: '🎀' },
  { key: 'face', label: '面部', icon: '👤' },
  { key: 'neck', label: '颈部', icon: '📿' },
  { key: 'shoulders', label: '肩部', icon: '🧣' },
  { key: 'outerTorso', label: '外衣', icon: '👗' },
  { key: 'innerTorso', label: '内衣', icon: '👙' },
  { key: 'waist', label: '腰部', icon: '🎀' },
  { key: 'legs', label: '腿部', icon: '👖' },
  { key: 'undergarments', label: '内衣裤', icon: '🔒' },
  { key: 'socks', label: '袜子', icon: '🧦' },
  { key: 'legAccessory', label: '腿饰', icon: '🕸️' },
  { key: 'feet', label: '鞋子', icon: '👢' }
]

// 折叠状态
const collapsedSections = ref({
  // 装备
  equipFunctional: false,
  equipCosmetic: false,
  // 法术
  spellInfo: false,
  spellSlots: false,
  knownSpells: false,
  classFeatures: false,
  raceFeatures: false,
  // 基础
  basicIdentity: false,
  basicBody: false,
  basicFace: false,
  // 背景
  storyHobbies: false,
  storyPersonality: false,
  storySpeech: false,
  // 属性
  attrSaves: false,
  attrSkills: false,
  // 法术
  equipAbilities: false
})

// 切换装备分类折叠
function toggleEquipSection(section: keyof typeof collapsedSections.value) {
  collapsedSections.value[section] = !collapsedSections.value[section]
}

// 切换法术分类折叠
function toggleSpellSection(section: keyof typeof collapsedSections.value) {
  collapsedSections.value[section] = !collapsedSections.value[section]
}

// 切换基础分类折叠
function toggleBasicSection(section: keyof typeof collapsedSections.value) {
  collapsedSections.value[section] = !collapsedSections.value[section]
}

// 切换背景分类折叠
function toggleStorySection(section: keyof typeof collapsedSections.value) {
  collapsedSections.value[section] = !collapsedSections.value[section]
}

// 切换属性分类折叠
function toggleAttrSection(section: keyof typeof collapsedSections.value) {
  collapsedSections.value[section] = !collapsedSections.value[section]
}

// 解析豁免熟练
const parsedSavingThrows = computed(() => {
  const saves = [
    { key: 'strength', name: '力量', attr: 'STR' },
    { key: 'dexterity', name: '敏捷', attr: 'DEX' },
    { key: 'constitution', name: '体质', attr: 'CON' },
    { key: 'intelligence', name: '智力', attr: 'INT' },
    { key: 'wisdom', name: '感知', attr: 'WIS' },
    { key: 'charisma', name: '魅力', attr: 'CHA' }
  ]
  
  const proficientSaves = selectedCharacter.value?.savingThrows || '[]'
  let proficientList: string[] = []
  try {
    proficientList = JSON.parse(proficientSaves)
  } catch (e) {
    proficientList = []
  }
  
  return saves.map(save => {
    const score = selectedCharacter.value?.[save.key] || 10
    const mod = Math.floor((score - 10) / 2)
    const proficient = proficientList.includes(save.key.toUpperCase()) || proficientList.includes(save.attr)
    const totalMod = mod + (proficient ? (selectedCharacter.value?.proficiencyBonus || 2) : 0)
    return {
      ...save,
      mod: totalMod >= 0 ? `+${totalMod}` : `${totalMod}`,
      proficient
    }
  })
})

// 技能列表
const skillList = [
  { key: 'ACROBATICS', name: '杂技', attr: 'DEX' },
  { key: 'ANIMAL_HANDLING', name: '驯兽', attr: 'WIS' },
  { key: 'ARCANA', name: '奥秘', attr: 'INT' },
  { key: 'ATHLETICS', name: '运动', attr: 'STR' },
  { key: 'DECEPTION', name: '欺瞒', attr: 'CHA' },
  { key: 'HISTORY', name: '历史', attr: 'INT' },
  { key: 'INSIGHT', name: '洞悉', attr: 'WIS' },
  { key: 'INTIMIDATION', name: '威吓', attr: 'CHA' },
  { key: 'INVESTIGATION', name: '调查', attr: 'INT' },
  { key: 'MEDICINE', name: '医药', attr: 'WIS' },
  { key: 'NATURE', name: '自然', attr: 'INT' },
  { key: 'PERCEPTION', name: '察觉', attr: 'WIS' },
  { key: 'PERFORMANCE', name: '表演', attr: 'CHA' },
  { key: 'PERSUASION', name: '游说', attr: 'CHA' },
  { key: 'RELIGION', name: '宗教', attr: 'INT' },
  { key: 'SLEIGHT_OF_HAND', name: '巧手', attr: 'DEX' },
  { key: 'STEALTH', name: '隐匿', attr: 'DEX' },
  { key: 'SURVIVAL', name: '生存', attr: 'WIS' }
]

// 解析技能熟练
const parsedSkills = computed(() => {
  const skillsStr = selectedCharacter.value?.skills || '[]'
  let proficientList: string[] = []
  try {
    proficientList = JSON.parse(skillsStr)
  } catch (e) {
    proficientList = []
  }
  
  return skillList.map(skill => {
    const attrMap: Record<string, string> = {
      'STR': 'strength',
      'DEX': 'dexterity',
      'CON': 'constitution',
      'INT': 'intelligence',
      'WIS': 'wisdom',
      'CHA': 'charisma'
    }
    const attrKey = attrMap[skill.attr] || 'strength'
    const score = selectedCharacter.value?.[attrKey] || 10
    const mod = Math.floor((score - 10) / 2)
    const proficient = proficientList.includes(skill.key)
    const totalMod = mod + (proficient ? (selectedCharacter.value?.proficiencyBonus || 2) : 0)
    return {
      ...skill,
      mod: totalMod >= 0 ? `+${totalMod}` : `${totalMod}`,
      proficient
    }
  })
})

// 解析工具熟练
const parsedToolProficiencies = computed(() => {
  const tools = selectedCharacter.value?.toolProficiencies || '[]'
  try {
    return JSON.parse(tools)
  } catch (e) {
    return []
  }
})

// 解析武器熟练
const parsedWeaponProficiencies = computed(() => {
  const weapons = selectedCharacter.value?.weaponProficiencies || '[]'
  try {
    return JSON.parse(weapons)
  } catch (e) {
    return ['匕首', '飞镖', '轻弩', '长棍'] // 术士默认
  }
})

// 解析护甲熟练
const parsedArmorProficiencies = computed(() => {
  const armor = selectedCharacter.value?.armorProficiencies || '[]'
  try {
    return JSON.parse(armor)
  } catch (e) {
    return [] // 术士无护甲熟练
  }
})

// Tab配置
// 根据角色类型返回对应的Tab列表
const characterTabs = computed(() => {
  if (selectedCharacter.value?.roleType === 'DM') {
    return [
      { key: 'basic', label: '基础' },
      { key: 'story', label: '背景' },
      { key: 'rules', label: '规则设定' },
      { key: 'guidelines', label: '准则' }
    ]
  }
  return [
    { key: 'basic', label: '基础' },
    { key: 'attributes', label: '属性' },
    { key: 'equipment', label: '装备' },
    { key: 'inventory', label: '背包' },
    { key: 'story', label: '背景' },
    { key: 'spells', label: '法术' },
    { key: 'love', label: '爱技巧' }
  ]
})

// 完整装备槽位列表（用于数据映射）
const equipmentSlots = [
  ...functionalEquipmentSlots,
  ...cosmeticEquipmentSlots
]

// 方法
function goBack() {
  router.push('/dnd')
}

function getTimeDescription(timeOfDay: string) {
  const map: Record<string, string> = {
    dawn: '黎明',
    morning: '上午',
    noon: '中午',
    afternoon: '下午',
    evening: '傍晚',
    night: '夜晚',
    midnight: '午夜'
  }
  return map[timeOfDay] || ''
}

function getTimeEmoji(timeOfDay: string) {
  const map: Record<string, string> = {
    dawn: '🌅',
    morning: '☀️',
    noon: '🌞',
    afternoon: '🌤️',
    evening: '🌆',
    night: '🌙',
    midnight: '🌑'
  }
  return map[timeOfDay] || '☀️'
}

function formatGameTime(time: any) {
  if (!time) return ''
  return `${String(time.hour).padStart(2, '0')}:${String(time.minute).padStart(2, '0')}`
}

function getRoleColorClass(roleType: string) {
  const map: Record<string, string> = {
    PLAYER: 'player',
    PROTAGONIST: 'player',
    DM: 'dm',
    PARTNER: 'partner',
    LOVER: 'lover',
    ENEMY: 'enemy',
    NPC: 'partner'
  }
  return map[roleType] || 'partner'
}

function getRoleTagClass(roleType: string) {
  const map: Record<string, string> = {
    PROTAGONIST: 'type-player',
    DM: 'type-dm',
    PARTNER: 'type-partner',
    LOVER: 'type-lover',
    ENEMY: 'type-enemy',
    NPC: 'type-partner'
  }
  return map[roleType] || 'type-partner'
}

function getRoleDisplay(character: any) {
  const typeMap: Record<string, string> = {
    PROTAGONIST: '主角',
    DM: 'DM',
    PARTNER: '伙伴',
    LOVER: '恋人',
    ENEMY: '敌人',
    NPC: 'NPC'
  }
  return typeMap[character?.roleType] || character?.roleType || 'NPC'
}

function getLoverLevelName(impression: number) {
  if (impression >= 95) return '深爱'
  if (impression >= 80) return '热恋'
  if (impression >= 60) return '喜爱'
  if (impression >= 30) return '挚友'
  if (impression >= 1) return '好友'
  if (impression === 0) return '中立'
  if (impression >= -20) return '轻度恐惧'
  if (impression >= -50) return '深度恐惧'
  if (impression >= -80) return '斯德哥尔摩初期'
  return '斯德哥尔摩固化'
}

function normalizeRelationValue(value: number) {
  return Math.max(0, Math.min(100, (value + 100) / 2))
}

// 印象值归一化到0-100
function normalizeImpression(value: number) {
  return Math.max(0, Math.min(100, (value + 100) / 2))
}

// 获取印象值颜色
function getImpressionColor(value: number) {
  if (value >= 60) return 'impression-high'
  if (value >= 30) return 'impression-medium'
  if (value >= 0) return 'impression-low'
  return 'impression-negative'
}

// 获取印象值颜色类
function getImpressionColorClass(value: number) {
  if (value >= 60) return 'high'
  if (value >= 30) return 'medium'
  if (value >= 0) return 'low'
  return 'negative'
}

// 获取恋人状态文本
function getLoverStatusText(status: string) {
  const map: Record<string, string> = {
    'NORMAL': '正常',
    'FORCED': '被迫',
    'ANXIOUS': '焦虑',
    'FEARFUL': '恐惧'
  }
  return map[status] || status
}

// 计算经验值百分比
function calculateXpPercent() {
  if (!protagonist.value) return 0
  const current = protagonist.value.currentXp || 0
  const next = protagonist.value.nextLevelXp || 1000
  if (next <= 0) return 0
  return Math.min(100, Math.max(0, (current / next) * 100))
}

// 计算HP百分比
function calculateHpPercent() {
  if (!protagonist.value) return 0
  const current = protagonist.value.currentHp || 0
  const max = protagonist.value.maxHp || 1
  if (max <= 0) return 0
  return Math.min(100, Math.max(0, (current / max) * 100))
}

// 获取HP条样式类
function getHpBarClass() {
  if (!protagonist.value) return 'hp-high'
  const current = protagonist.value.currentHp || 0
  const max = protagonist.value.maxHp || 1
  const percent = current / max
  if (percent <= 0.3) return 'hp-critical'
  if (percent <= 0.6) return 'hp-medium'
  return 'hp-high'
}

// 选择角色
function selectCharacter(character: any) {
  if (!character) return
  selectedCharacter.value = character
  // 如果是NPC，加载关系数据
  if (character.roleType === 'NPC' && character.characterId) {
    loadCharacterRelation(character.characterId)
  }
}

// 点击消息头像
async function onMessageAvatarClick(msg: any) {
  if (!msg.roleType || msg.roleType === 'DM') {
    // DM 点击显示DM角色
    selectCharacter(dmCharacter.value)
    return
  }
  if (msg.roleType === 'PROTAGONIST') {
    selectCharacter(protagonist.value)
  } else if (msg.roleType === 'NPC' || msg.roleType === 'LOVER') {
    // 尝试从消息中获取NPC完整信息，或使用mock数据
    const npcName = msg.characterName || msg.senderName || '未知NPC'
    const mockNpc = {
      name: npcName,
      roleType: 'NPC',
      race: msg.race || '精灵',
      class: msg.class || '法师',
      level: msg.level || 1,
      // 恋人相关数据
      relationType: msg.roleType === 'LOVER' ? 'LOVER' : 'FRIEND',
      loverStatus: 'NORMAL',
      impression: 85,
      daysInRelation: 15,
      intimacy: 78,
      trust: 92,
      // 外观数据
      description: msg.description || '',
      avatar: msg.avatar || ''
    }
    selectCharacter(mockNpc)
  }
}

// 显示物品详情
function showItemDetail(item: any) {
  if (!item) return
  selectedItem.value = item
  expandedSections.value.itemDetail = true
}

// 显示特性详情
function showFeatureDetail(type: 'class' | 'race' | 'equipment' | 'spell', feature: any) {
  selectedFeature.value = {
    type,
    name: typeof feature === 'string' ? feature : feature.name,
    source: typeof feature === 'string' ? '' : feature.source,
    description: typeof feature === 'string' ? '' : (feature.description || feature.desc || '')
  }
  expandedSections.value.featureDetail = true
}

// 显示状态详情
function showConditionDetail(condition: any) {
  selectedFeature.value = {
    type: 'condition',
    name: condition.name,
    source: condition.sourceName || '未知来源',
    description: condition.description || '暂无描述'
  }
  expandedSections.value.featureDetail = true
}

// AI建议系统
const aiSuggestions = ref<any[]>([])
const showAiSuggestions = ref(false)
const aiSuggestionsLoading = ref(false)

// 静态备用建议（当API调用失败时使用）
const fallbackSuggestions: Record<string, any[]> = {
  dice: [
    { icon: '🎲', text: '进行力量检定', desc: '尝试推开沉重的石门', action: 'ROLL_CHECK', ability: 'STRENGTH', skill: 'ATHLETICS' },
    { icon: '🎲', text: '进行敏捷检定', desc: '躲避滚落的巨石', action: 'ROLL_CHECK', ability: 'DEXTERITY', skill: 'ACROBATICS' },
    { icon: '🎲', text: '进行感知检定', desc: '察觉隐藏的陷阱', action: 'ROLL_CHECK', ability: 'WISDOM', skill: 'PERCEPTION' },
    { icon: '🎲', text: '进行魅力检定', desc: '说服守卫放行', action: 'ROLL_CHECK', ability: 'CHARISMA', skill: 'PERSUASION' }
  ],
  attack: [
    { icon: '⚔️', text: '近战攻击', desc: '使用武器进行近战打击', action: 'ATTACK', attackType: 'MELEE', weaponType: 'SIMPLE' },
    { icon: '🏹', text: '远程攻击', desc: '使用弓箭或法术远程攻击', action: 'ATTACK', attackType: 'RANGED', weaponType: 'MARTIAL' },
    { icon: '✨', text: '法术攻击', desc: '施放攻击性法术', action: 'CAST_SPELL', spellType: 'ATTACK' },
    { icon: '🎯', text: '精准射击', desc: '瞄准弱点造成额外伤害', action: 'ATTACK', attackType: 'PRECISE', advantage: true }
  ],
  spell: [
    { icon: '🔥', text: '施放火焰箭', desc: '对敌人造成火焰伤害', action: 'CAST_SPELL', spellName: 'fire-bolt', spellLevel: 0 },
    { icon: '❄️', text: '施放冷冻射线', desc: '冻结敌人并造成伤害', action: 'CAST_SPELL', spellName: 'ray-of-frost', spellLevel: 0 },
    { icon: '⚡', text: '施放闪电术', desc: '对单一目标造成电击伤害', action: 'CAST_SPELL', spellName: 'lightning-bolt', spellLevel: 3 },
    { icon: '🛡️', text: '施放护盾术', desc: '提升自身护甲等级', action: 'CAST_SPELL', spellName: 'shield', spellLevel: 1 },
    { icon: '✨', text: '施放魔法飞弹', desc: '必中的魔法攻击', action: 'CAST_SPELL', spellName: 'magic-missile', spellLevel: 1 },
    { icon: '💨', text: '施放加速术', desc: '提升自身速度', action: 'CAST_SPELL', spellName: 'expeditious-retreat', spellLevel: 1 }
  ],
  item: [
    { icon: '🧪', text: '使用治疗药水', desc: '恢复生命值', action: 'USE_ITEM', itemName: 'healing-potion' },
    { icon: '📜', text: '使用卷轴', desc: '施放卷轴上的法术', action: 'USE_ITEM', itemName: 'scroll' },
    { icon: '💣', text: '投掷炼金炸弹', desc: '对敌人造成范围伤害', action: 'USE_ITEM', itemName: 'alchemical-fire' },
    { icon: '🔑', text: '使用钥匙', desc: '打开锁住的门或宝箱', action: 'USE_ITEM', itemName: 'key' }
  ],
  move: [
    { icon: '🏃', text: '向前移动', desc: '接近敌人或目标', action: 'MOVE', direction: 'forward' },
    { icon: '🔄', text: '侧翼移动', desc: '绕到敌人侧面或后方', action: 'MOVE', direction: 'flank' },
    { icon: '🛡️', text: '寻找掩体', desc: '移动到掩护位置', action: 'MOVE', direction: 'cover' },
    { icon: '⬆️', text: '攀爬高处', desc: '获得视野优势', action: 'MOVE', direction: 'climb' }
  ],
  perception: [
    { icon: '👁️', text: '侦查环境', desc: '检查周围环境中的线索', action: 'ROLL_CHECK', ability: 'WISDOM', skill: 'PERCEPTION' },
    { icon: '🔍', text: '搜索物品', desc: '寻找隐藏的物品或宝藏', action: 'ROLL_CHECK', ability: 'INTELLIGENCE', skill: 'INVESTIGATION' },
    { icon: '👂', text: '聆听动静', desc: '察觉隐藏的敌人或声音', action: 'ROLL_CHECK', ability: 'WISDOM', skill: 'PERCEPTION' },
    { icon: '🔮', text: '侦测魔法', desc: '感知周围的魔法波动', action: 'CAST_SPELL', spellName: 'detect-magic', spellLevel: 0 }
  ],
  confession: [
    { icon: '💕', text: '选择告白方式', desc: '查看所有告白选项和成功率', action: 'OPEN_CONFESSION_PANEL' }
  ],
  accept: [
    { icon: '✅', text: '接受告白', desc: '接受对方的爱意', action: 'ACCEPT', context: 'PROPOSAL' },
    { icon: '🤝', text: '同意请求', desc: '答应对方的提议', action: 'ACCEPT', context: 'DEAL' },
    { icon: '👍', text: '表示赞同', desc: '认可对方的观点', action: 'ACCEPT', context: 'OPINION' },
    { icon: '💝', text: '欣然接受', desc: '开心地接受', action: 'ACCEPT', context: 'INVITATION' }
  ],
  reject: [
    { icon: '❌', text: '拒绝告白', desc: '委婉地拒绝对方', action: 'REJECT', context: 'PROPOSAL' },
    { icon: '🙅', text: '表示反对', desc: '不同意对方的提议', action: 'REJECT', context: 'DEAL' },
    { icon: '🤔', text: '需要思考', desc: '暂时无法做出决定', action: 'DELAY' },
    { icon: '💔', text: '婉言谢绝', desc: '温柔地拒绝', action: 'REJECT', context: 'INVITATION' }
  ]
}

// 从后端API获取AI建议
async function fetchAiSuggestionsFromBackend(action: string): Promise<any[]> {
  try {
    const token = localStorage.getItem('token') || ''
    const response = await fetch(`/api/dnd/sessions/${sessionId.value}/suggestions`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify({
        type: action,
        context: '',  // 可以传入额外上下文
        characterId: protagonist.value?.id || ''
      })
    })

    if (response.ok) {
      const data = await response.json()
      if (data.code === 200 && data.data?.suggestions) {
        return data.data.suggestions
      }
    }
  } catch (error) {
    console.error('获取AI建议失败:', error)
  }
  return []
}

// 生成AI建议
async function generateAiSuggestions(action: string) {
  // 告白特殊处理
  if (action === 'confession') {
    aiSuggestions.value = fallbackSuggestions.confession
    showAiSuggestions.value = true
    expandedSections.value.aiSuggestions = true
    return
  }

  // 接受/拒绝按钮使用静态建议
  if (action === 'accept' || action === 'reject') {
    aiSuggestions.value = fallbackSuggestions[action] || []
    showAiSuggestions.value = true
    expandedSections.value.aiSuggestions = true
    return
  }

  // 显示加载状态
  aiSuggestionsLoading.value = true
  showAiSuggestions.value = true
  expandedSections.value.aiSuggestions = true

  try {
    // 尝试从后端获取AI建议
    const backendSuggestions = await fetchAiSuggestionsFromBackend(action)

    if (backendSuggestions && backendSuggestions.length > 0) {
      // 后端返回了有效建议
      aiSuggestions.value = backendSuggestions
    } else {
      // 后端没有返回，使用备用建议
      console.log('使用静态备用建议')
      aiSuggestions.value = fallbackSuggestions[action] || fallbackSuggestions.dice
    }
  } catch (error) {
    console.error('生成AI建议失败:', error)
    aiSuggestions.value = fallbackSuggestions[action] || fallbackSuggestions.dice
  } finally {
    aiSuggestionsLoading.value = false
  }
}

// 应用AI建议 - 发送结构化指令
async function applyAiSuggestion(suggestion: any) {
  // 告白面板：打开告白选项面板
  if (suggestion.action === 'OPEN_CONFESSION_PANEL') {
    openConfessionPanel()
    return
  }
  
  // 将建议填入输入框，让玩家可以编辑后再发送
  inputMessage.value = suggestion.text
  
  // 可选：关闭建议面板，或者保持打开让用户参考
  // showAiSuggestions.value = false
  
  // 聚焦输入框
  await nextTick()
  const textarea = document.querySelector('.input-field') as HTMLTextAreaElement
  if (textarea) {
    textarea.focus()
    // 将光标移到末尾
    textarea.selectionStart = textarea.selectionEnd = textarea.value.length
  }
}

// 加载模型设置（从后端API）
async function loadModelSettings() {
  try {
    const res = await sceneModelConfigApi.getAllConfigs()
    // axios 返回的是 response 对象，实际数据在 res.data 中
    const responseData = res.data
    if (responseData.code === 200 && responseData.data) {
      // 将后端配置映射到前端格式
      const configMap: Record<string, string> = {}
      for (const config of responseData.data) {
        configMap[config.sceneType] = config.providerKey
      }
      // 合并到 aiModels - 使用后端配置，如果没有则使用 qwen 作为默认值
      aiModels.value = {
        EMOTIONAL: configMap['EMOTIONAL'] || 'qwen',
        ROMANCE: configMap['ROMANCE'] || 'qwen',
        ADULT: configMap['ADULT'] || 'qwen',
        DND: configMap['DND'] || 'qwen',
        DM: configMap['DM'] || 'qwen',
        NORMAL: configMap['NORMAL'] || 'qwen',
        DEFAULT: configMap['DEFAULT'] || 'qwen',
        SUGGESTIONS: configMap['SUGGESTIONS'] || 'qwen'
      }
      // 保存到本地缓存作为备用
      localStorage.setItem('dnd-ai-models', JSON.stringify(aiModels.value))
      console.log('模型配置已从后端加载', aiModels.value)
    } else {
      console.warn('后端返回异常:', responseData)
    }
  } catch (error) {
    console.error('加载模型配置失败，使用本地缓存:', error)
    // 失败时使用本地缓存
    const savedModels = localStorage.getItem('dnd-ai-models')
    if (savedModels) {
      aiModels.value = { ...aiModels.value, ...JSON.parse(savedModels) }
    }
  }
}

// 保存模型设置（到后端API）
async function saveModelSettings() {
  try {
    // 构建批量更新请求
    const updates = Object.entries(aiModels.value).map(([sceneType, providerKey]) => ({
      sceneType,
      providerKey
    }))
    
    await sceneModelConfigApi.batchUpdateConfigs(updates)
    
    // 同时保存到本地缓存
    localStorage.setItem('dnd-ai-models', JSON.stringify(aiModels.value))
    
    showModelSettings.value = false
    ElMessage.success('模型设置已保存到服务器')
  } catch (error) {
    console.error('保存模型配置失败:', error)
    ElMessage.error('保存失败，请重试')
  }
}

// 重置所有模型为千问
function resetAllModelsToQwen() {
  aiModels.value = {
    EMOTIONAL: 'qwen',
    ROMANCE: 'qwen',
    ADULT: 'qwen',
    DND: 'qwen',
    DM: 'qwen',
    NORMAL: 'qwen',
    DEFAULT: 'qwen',
    SUGGESTIONS: 'qwen'
  }
  ElMessage.success('已重置所有模型为通义千问')
}

function getModifier(score: number) {
  const mod = Math.floor((score - 10) / 2)
  return mod >= 0 ? `+${mod}` : `${mod}`
}

function calculateEncumbrance() {
  if (!selectedCharacter.value?.inventory) return 0
  return selectedCharacter.value.inventory.reduce((sum: number, item: any) => sum + (item.weight || 0) * (item.quantity || 1), 0)
}

function toggleSection(section: keyof typeof expandedSections.value) {
  expandedSections.value[section] = !expandedSections.value[section]
}

// 获取待处理操作的中文标签
function getPendingActionLabel(type: string | undefined) {
  if (!type) return '未知操作'
  const labelMap: Record<string, string> = {
    'PROPOSAL': '告白请求',
    'DEAL': '交易提议',
    'SURRENDER': '投降请求',
    'FLEE': '逃跑请求',
    'INVITATION': '邀请',
    'PLOT_CHOICE': '剧情选择'
  }
  return labelMap[type] || type
}

function handleQuickAction(action: string) {
  // 告白按钮特殊处理：打开告白面板显示成功率
  if (action === 'confession') {
    openConfessionPanel()
    return
  }
  
  // 1. 展开左侧面板并切换到对应Tab
  leftPanelCollapsed.value = false
  
  // 2. 确保选中主角
  if (protagonist.value) {
    selectCharacter(protagonist.value)
  }
  
  // 3. 根据按钮类型展开对应Tab
  switch (action) {
    case 'dice':
      // 骰子：展开属性Tab，显示六维属性方便查看加值
      activeTab.value = 'attributes'
      break
    case 'attack':
      // 攻击：展开装备Tab，显示武器和攻击加值
      activeTab.value = 'equipment'
      break
    case 'spell':
      // 法术：展开法术Tab
      activeTab.value = 'spells'
      break
    case 'item':
      // 物品：展开背包Tab
      activeTab.value = 'inventory'
      break
    case 'move':
      // 移动：展开基础Tab（包含移动速度等信息）
      activeTab.value = 'basic'
      break
    case 'perception':
      // 侦查：展开属性Tab（感知属性）
      activeTab.value = 'attributes'
      break
    case 'accept':
    case 'reject':
      // 接受/反对：不需要展开特定Tab，只生成建议
      break
  }
  
  // 4. 生成AI建议并显示在右侧面板（基于当前剧情上下文）
  generateAiSuggestions(action)
}

async function sendMessage() {
  if (!inputMessage.value.trim()) return
  if (isStreaming.value) return  // 防止重复发送
  
  const message = {
    id: Date.now(),
    senderName: protagonist.value?.name || '玩家',
    senderType: 'player',
    roleType: 'PROTAGONIST',
    content: inputMessage.value,
    gameTime: { ...gameTime.value },
    avatar: protagonist.value?.avatar
  }
  
  messages.value.push(message)
  inputMessage.value = ''
  
  await nextTick()
  scrollToBottom()
  
  // 初始化流式状态
  isStreaming.value = true
  streamingContent.value = ''
  streamCharCount.value = 0
  streamStartTime.value = Date.now()
  streamingCharacterName.value = ''
  streamingCharacterType.value = ''
  
  // 创建AI响应占位消息
  const aiMessageId = Date.now() + 1
  currentStreamingMessageId.value = aiMessageId
  messages.value.push({
    id: aiMessageId,
    characterName: dmCharacter.value?.name || 'DM',  // 使用DM角色的真实名字
    characterType: 'DM',
    senderName: dmCharacter.value?.name || 'DM',
    senderType: 'dm',
    roleType: 'DM',
    content: '',
    gameTime: { ...gameTime.value },
    avatar: dmCharacter.value?.avatar,  // 使用DM角色的头像
    isStreaming: true
  })
  
  await nextTick()
  scrollToBottom()
  
  // 使用SSE流式发送
  // 设置超时定时器（120秒）
  const streamTimeout = setTimeout(() => {
    console.error('[SSE] 流式响应超时（120秒），强制关闭')
    if (reader) {
      reader.cancel('超时')
    }
    isStreaming.value = false
    const msgIdx = messages.value.findIndex(m => m.id === aiMessageId)
    if (msgIdx !== -1) {
      const updatedMsg = { ...messages.value[msgIdx], isStreaming: false }
      messages.value.splice(msgIdx, 1, updatedMsg)
    }
    ElMessage.warning('AI响应超时，请重试')
  }, 120000)
  
  let reader: ReadableStreamDefaultReader<Uint8Array> | null = null
  
  try {
    // 关闭之前的连接
    if (streamEventSource) {
      streamEventSource.close()
    }
    
    const token = localStorage.getItem('token') || ''
    const response = await fetch(`/api/dnd/chat`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify({
        sessionId: sessionId.value,
        message: message.content
      })
    })
    
    if (!response.ok) {
      throw new Error(`HTTP error: ${response.status}`)
    }
    
    reader = response.body?.getReader() || null
    const decoder = new TextDecoder()
    
    if (!reader) {
      throw new Error('无法获取响应流')
    }
    
    let buffer = ''
    let jsonBuffer = ''  // 用于累积不完整的 JSON
    
    while (true) {
      const { done, value } = await reader.read()
      if (done) {
        console.log('[SSE] 流读取完成')
        break
      }
      
      const decoded = decoder.decode(value, { stream: true })
      console.log('[SSE] 收到原始数据:', decoded.substring(0, 200))
      
      buffer += decoded
      const lines = buffer.split('\n')
      buffer = lines.pop() || ''  // 保留不完整的行
      
      console.log('[SSE] 处理行数:', lines.length, '剩余缓冲区:', buffer.length)
      
      for (const line of lines) {
        const trimmedLine = line.trim()
        if (!trimmedLine) continue
        
        console.log('[SSE] 处理行:', trimmedLine.substring(0, 100))
        
        if (trimmedLine.startsWith('data:')) {
          const data = trimmedLine.slice(5).trim()
          console.log('[SSE] 提取数据:', data.substring(0, 100))
          
          if (data === '[DONE]' || data === '') {
            console.log('[SSE] 收到 [DONE] 或空数据，跳过')
            continue
          }
          
          // 每个 data: 行应该包含完整的 JSON，直接解析
          try {
            const event = JSON.parse(data)
            console.log('[SSE] JSON 解析成功:', event)
            handleStreamEvent(event)
          } catch (e) {
            console.warn('[SSE] JSON 直接解析失败，尝试累积:', e, '数据:', data.substring(0, 100))
            // 解析失败，可能是 JSON 被分割到多行，尝试累积解析
            jsonBuffer += data
            try {
              const event = JSON.parse(jsonBuffer)
              console.log('[SSE] 累积解析成功:', event)
              handleStreamEvent(event)
              jsonBuffer = ''  // 解析成功，清空缓冲区
            } catch (e2) {
              // JSON 仍然不完整，继续累积
              console.log('[SSE] JSON 仍然不完整，继续累积:', jsonBuffer.substring(0, 50))
            }
          }
        } else {
          console.log('[SSE] 行不以 data: 开头，跳过:', trimmedLine.substring(0, 50))
        }
      }
    }
    
    // 处理剩余缓冲
    if (buffer.trim()) {
      jsonBuffer += buffer.trim()
    }
    if (jsonBuffer.trim()) {
      try {
        const event = JSON.parse(jsonBuffer.trim())
        handleStreamEvent(event)
      } catch (e) {
        console.error('[SSE] 最终缓冲区解析失败:', jsonBuffer.substring(0, 100))
      }
    }
    
  } catch (error) {
    console.error('发送消息失败:', error)
    // 更新消息为错误状态
    const msgIdx = messages.value.findIndex(m => m.id === aiMessageId)
    if (msgIdx !== -1) {
      // 使用 splice 确保响应式更新
      const updatedMsg = { 
        ...messages.value[msgIdx], 
        content: '⚠️ AI响应失败，请重试',
        isStreaming: false 
      }
      messages.value.splice(msgIdx, 1, updatedMsg)
    }
  } finally {
    clearTimeout(streamTimeout)  // 清除超时定时器
    isStreaming.value = false
    // 更新消息的 isStreaming 状态，停止显示打字动画
    const msgIdx = messages.value.findIndex(m => m.id === aiMessageId)
    if (msgIdx !== -1) {
      // 使用 splice 确保响应式更新
      const updatedMsg = { ...messages.value[msgIdx], isStreaming: false }
      messages.value.splice(msgIdx, 1, updatedMsg)
    }
    currentStreamingMessageId.value = null
    streamEventSource = null
    await nextTick()
    scrollToBottom()
  }
}

// 处理流式事件
function handleStreamEvent(event: any) {
  console.log('[handleStreamEvent] 处理事件:', event)
  
  // 系统消息（SUGGESTIONS/SYSTEM）不更新角色信息，只处理内容
  const isSystemEvent = event.characterType === 'SYSTEM' || event.characterType === 'SUGGESTIONS'
  
  // 更新角色信息（后端发送 characterName 和 characterType）
  // 只更新 DM/NPC 的角色信息，不更新系统消息的角色信息
  if (event.characterName && !isSystemEvent) {
    streamingCharacterName.value = event.characterName
    const msgIdx = messages.value.findIndex(m => m.id === currentStreamingMessageId.value)
    console.log('[handleStreamEvent] 更新角色名:', event.characterName, '消息索引:', msgIdx)
    if (msgIdx !== -1) {
      // 使用 splice 确保响应式更新
      const updatedMsg = { 
        ...messages.value[msgIdx], 
        characterName: event.characterName,
        characterType: event.characterType || 'DM'
      }
      if (event.avatar) {
        updatedMsg.avatar = event.avatar
      }
      messages.value.splice(msgIdx, 1, updatedMsg)
    }
  }
  
  // 更新内容（打字机效果）
  // 系统消息的内容不追加到当前消息中
  if (event.content && !isSystemEvent) {
    streamingContent.value += event.content
    streamCharCount.value++
    
    const msgIdx = messages.value.findIndex(m => m.id === currentStreamingMessageId.value)
    console.log('[handleStreamEvent] 更新内容:', event.content, '消息索引:', msgIdx, '当前消息ID:', currentStreamingMessageId.value)
    if (msgIdx !== -1) {
      // 使用 splice 确保响应式更新
      const updatedMsg = { ...messages.value[msgIdx], content: streamingContent.value }
      // 收到实际内容后，隐藏打字动画
      if (event.content.trim()) {
        updatedMsg.isStreaming = false
      }
      messages.value.splice(msgIdx, 1, updatedMsg)
    }
    
    nextTick(() => scrollToBottom())
  }
}

function formatMessage(content: string | undefined | null) {
  if (!content) return ''
  return content.replace(/\n/g, '<br>')
}

function scrollToBottom() {
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}

// 停止流式生成
function stopStream() {
  if (streamEventSource) {
    streamEventSource.close()
    streamEventSource = null
  }
  isStreaming.value = false
  
  // 标记消息为已停止
  if (currentStreamingMessageId.value) {
    const msgIdx = messages.value.findIndex(m => m.id === currentStreamingMessageId.value)
    if (msgIdx !== -1) {
      messages.value[msgIdx].isStreaming = false
    }
  }
  currentStreamingMessageId.value = null
}

// 追踪时间流逝
function trackTimePassed(newTime: any) {
  const lastTime = lastTrackedGameTime.value
  const currentMinutes = (newTime.day - 1) * 24 * 60 + newTime.hour * 60 + newTime.minute
  const lastMinutes = (lastTime.day - 1) * 24 * 60 + lastTime.hour * 60 + lastTime.minute
  const passed = currentMinutes - lastMinutes
  
  if (passed > 0) {
    timePassedMinutes.value = passed
    lastTrackedGameTime.value = { ...newTime }
    
    // 5秒后清除提示
    setTimeout(() => {
      timePassedMinutes.value = 0
    }, 5000)
  }
}

// ==================== SSE连接管理 ====================
let sseEmitter: EventSource | null = null

// 待处理操作（用于动态接受/反对按钮）
interface PendingAction {
  type: 'PROPOSAL' | 'DEAL' | 'SURRENDER' | 'FLEE' | 'INVITATION' | 'PLOT_CHOICE'
  npcId?: string
  npcName?: string
  description: string
  timestamp: number
}

const pendingAction = ref<PendingAction | null>(null)
const showPendingActionModal = ref(false)

// 恋人告白相关状态
interface LoverProposal {
  npcId: string
  npcName: string
  impression: number
  method: 'CONFESSION' | 'FORCED' | 'HIGH_IMPRESSION'
  description: string
  charmBonus?: number
  impressionModifier?: number
  resistance?: number
}

const loverProposal = ref<LoverProposal | null>(null)
const showLoverModal = ref(false)

// ==================== 告白系统状态 ====================

// 告白冷却状态
interface ConfessionCooldown {
  lastAttempt: number | null  // 上次告白时间戳
  cooldownEnd: number | null   // 冷却结束时间戳
  rejectionCount: number       // 被拒绝次数
}

const confessionCooldown = ref<ConfessionCooldown>({
  lastAttempt: null,
  cooldownEnd: null,
  rejectionCount: 0
})

// 当前选中NPC的告白信息
interface NpcConfessionInfo {
  npcId: string
  npcName: string
  impression: number
  willpower: number
  purity: number
  proposalSuccessRate: number      // 正常告白成功率
  coercionSuccessRate: number      // 强迫成功率
  physicalPower: number            // 物理能力
  mentalPower: number              // 精神能力
  charmPower: number               // 魅力能力
  lastProposalTime: number | null  // 上次告白时间
  cooldownRemaining: number | null // 剩余冷却时间(ms)
}

const currentNpcConfessionInfo = ref<NpcConfessionInfo | null>(null)

// 告白方式选项
interface ConfessionOption {
  type: 'SINCERE' | 'ROMANTIC' | 'GIFT' | 'FORCED'
  icon: string
  text: string
  desc: string
  successRate: number
  cooldown: string
  risk: 'low' | 'medium' | 'high'
}

const confessionOptions = ref<ConfessionOption[]>([])
const showConfessionPanel = ref(false)

// 获取告白冷却剩余时间
function getConfessionCooldownRemaining(): number | null {
  if (!confessionCooldown.value.cooldownEnd) return null
  const remaining = confessionCooldown.value.cooldownEnd - Date.now()
  return remaining > 0 ? remaining : null
}

// 格式化冷却时间为可读字符串
function formatCooldownTime(ms: number): string {
  if (ms <= 0) return '可告白'
  const hours = Math.floor(ms / (1000 * 60 * 60))
  const minutes = Math.floor((ms % (1000 * 60 * 60)) / (1000 * 60))
  if (hours > 24) {
    const days = Math.floor(hours / 24)
    return `${days}天${hours % 24}小时`
  }
  if (hours > 0) return `${hours}小时${minutes}分钟`
  return `${minutes}分钟`
}

// 计算告白成功率
function calculateProposalSuccessRate(charisma: number, impression: number, npcWillpower: number): number {
  const charmBonus = (charisma - 10) / 2 * 1.5
  const impressionModifier = (impression + 100) / 4.0
  const resistance = (100 - npcWillpower) / 5.0
  const rate = 50 + charmBonus + impressionModifier - resistance
  return Math.max(5, Math.min(95, Math.round(rate)))
}

// 计算强迫成功率（职业差异化）
function calculateCoercionSuccessRate(
  physicalPower: number,
  mentalPower: number,
  charmPower: number,
  level: number,
  characterClass: string,
  npcResistance: number
): number {
  // 职业物理/精神权重映射
  const physicalWeightMap: Record<string, number> = {
    'BARBARIAN': 0.6, 'FIGHTER': 0.6, 'PALADIN': 0.5,
    'MONK': 0.5, 'RANGER': 0.4, 'ROGUE': 0.4,
    'CLERIC': 0.3, 'DRUID': 0.3, 'WARLOCK': 0.3,
    'WIZARD': 0.2, 'SORCERER': 0.2, 'BARD': 0.2
  }
  const physicalWeight = physicalWeightMap[characterClass?.toUpperCase()] || 0.4
  const mentalWeight = 1 - physicalWeight
  
  const levelBonus = level * 2
  const totalPower = physicalPower * physicalWeight + mentalPower * mentalWeight + charmPower * 0.3
  const rate = 50 + totalPower + levelBonus - npcResistance
  return Math.max(5, Math.min(95, Math.round(rate)))
}

// 获取职业物理/精神倾向
function getClassTendency(className: string): { physical: number; mental: number; name: string } {
  const physicalWeightMap: Record<string, { weight: number; name: string }> = {
    'BARBARIAN': { weight: 0.6, name: '物理型' },
    'FIGHTER': { weight: 0.6, name: '物理型' },
    'PALADIN': { weight: 0.5, name: '均衡型' },
    'MONK': { weight: 0.5, name: '均衡型' },
    'RANGER': { weight: 0.4, name: '均衡型' },
    'ROGUE': { weight: 0.4, name: '均衡型' },
    'CLERIC': { weight: 0.3, name: '精神型' },
    'DRUID': { weight: 0.3, name: '精神型' },
    'WARLOCK': { weight: 0.3, name: '精神型' },
    'WIZARD': { weight: 0.2, name: '精神型' },
    'SORCERER': { weight: 0.2, name: '精神型' },
    'BARD': { weight: 0.2, name: '精神型' }
  }
  const config = physicalWeightMap[className?.toUpperCase()] || { weight: 0.4, name: '均衡型' }
  return { physical: config.weight, mental: 1 - config.weight, name: config.name }
}

// 打开告白面板
async function openConfessionPanel() {
  // 检查冷却
  const remaining = getConfessionCooldownRemaining()
  if (remaining && remaining > 0) {
    ElMessage.warning(`告白冷却中，请等待 ${formatCooldownTime(remaining)}`)
    return
  }
  
  // 3次拒绝后NPC可能离开
  if (confessionCooldown.value.rejectionCount >= 3) {
    ElMessage.warning('该NPC已经对你失去信心，可能会离开...')
  }
  
  // 从当前选中的NPC获取告白信息
  if (selectedCharacter.value?.roleType === 'NPC' || selectedCharacter.value?.roleType === 'LOVER') {
    const npc = selectedCharacter.value
    const charisma = protagonist.value?.charisma || 10
    const level = protagonist.value?.level || 1
    const charClass = protagonist.value?.class || 'WIZARD'
    
    // 获取NPC属性
    const npcWillpower = npc.willpower || 50
    const npcPurity = npc.purity || 50
    const npcImpression = npc.impression || 0
    
    // 计算成功率
    const proposalRate = calculateProposalSuccessRate(charisma, npcImpression, npcWillpower)
    const coercionRate = calculateCoercionSuccessRate(
      protagonist.value?.strength || 10,
      protagonist.value?.intelligence || 10,
      charisma,
      level,
      charClass,
      npcWillpower
    )
    
    // 获取职业倾向
    const tendency = getClassTendency(charClass)
    
    currentNpcConfessionInfo.value = {
      npcId: npc.characterId || npc.id,
      npcName: npc.name,
      impression: npcImpression,
      willpower: npcWillpower,
      purity: npcPurity,
      proposalSuccessRate: proposalRate,
      coercionSuccessRate: coercionRate,
      physicalPower: protagonist.value?.strength || 10,
      mentalPower: protagonist.value?.intelligence || 10,
      charmPower: charisma,
      lastProposalTime: confessionCooldown.value.lastAttempt,
      cooldownRemaining: remaining
    }
    
    // 生成告白选项
    confessionOptions.value = [
      {
        type: 'SINCERE',
        icon: '💕',
        text: '真诚告白',
        desc: '表达真挚的感情，依靠魅力打动对方',
        successRate: proposalRate,
        cooldown: remaining ? formatCooldownTime(remaining) : '可使用',
        risk: 'low'
      },
      {
        type: 'ROMANTIC',
        icon: '🌹',
        text: '浪漫告白',
        desc: '营造浪漫氛围，在特殊时刻表白',
        successRate: Math.min(95, proposalRate + 15),
        cooldown: remaining ? formatCooldownTime(remaining) : '可使用',
        risk: 'low'
      },
      {
        type: 'GIFT',
        icon: '🎁',
        text: '赠送礼物',
        desc: '赠送珍贵礼物，增进好感后再告白',
        successRate: Math.min(90, proposalRate + 20),
        cooldown: '需先获得礼物',
        risk: 'low'
      },
      {
        type: 'FORCED',
        icon: '⚔️',
        text: '强迫攻势',
        desc: `利用${tendency.name}优势施压，成功率取决于你的${tendency.physical > tendency.mental ? '力量' : '智力'}与对方意志力`,
        successRate: coercionRate,
        cooldown: remaining ? formatCooldownTime(remaining) : '可使用',
        risk: 'high'
      }
    ]
    
    showConfessionPanel.value = true
    expandedSections.value.aiSuggestions = true
  } else {
    ElMessage.info('请先选择一个NPC角色')
  }
}

// 印象值动画
interface ImpressionChange {
  characterId: string
  change: number
  newValue: number
  timestamp: number
  visible: boolean
}

const impressionAnimations = ref<ImpressionChange[]>([])

// BGM控制
const bgmEnabled = ref(true)
const currentBgmTrack = ref('')
const bgmVolume = ref(0.3)
let bgmAudio: HTMLAudioElement | null = null

// 初始化BGM
function initBgm() {
  if (!bgmAudio) {
    bgmAudio = new Audio()
    bgmAudio.volume = bgmVolume.value
    bgmAudio.loop = true
  }
}

// 场景音乐映射
const sceneMusicMap: Record<string, string> = {
  '酒馆': '/music/tavern.mp3',
  '旅店': '/music/tavern.mp3',
  '战斗': '/music/battle.mp3',
  '敌人': '/music/battle.mp3',
  '夜晚': '/music/romantic.mp3',
  '星空': '/music/romantic.mp3',
  '探索': '/music/adventure.mp3',
  '城镇': '/music/adventure.mp3',
  '地下城': '/music/dungeon.mp3',
  '森林': '/music/forest.mp3',
  '重要剧情': '/music/plot.mp3',
  'BOSS': '/music/boss.mp3'
}

// 根据场景描述自动切换BGM
function autoSwitchBgm(narrative: string) {
  if (!bgmEnabled.value) return
  
  initBgm()
  
  for (const [keyword, track] of Object.entries(sceneMusicMap)) {
    if (narrative.includes(keyword) && currentBgmTrack.value !== track) {
      currentBgmTrack.value = track
      bgmAudio!.src = track
      bgmAudio!.play().catch(() => {
        // 静默处理播放失败
      })
      break
    }
  }
}

// 切换BGM
function toggleBgm() {
  bgmEnabled.value = !bgmEnabled.value
  if (bgmAudio) {
    if (bgmEnabled.value) {
      bgmAudio.play().catch(() => {})
    } else {
      bgmAudio.pause()
    }
  }
}

// 印象值变化动画
function playImpressionAnimation(change: ImpressionChange) {
  change.visible = true
  impressionAnimations.value.push(change)
  
  // 2秒后移除动画
  setTimeout(() => {
    const idx = impressionAnimations.value.findIndex(a => a.timestamp === change.timestamp)
    if (idx !== -1) {
      impressionAnimations.value.splice(idx, 1)
    }
  }, 2000)
}

// 连接SSE
function connectSSE() {
  if (sseEmitter) {
    sseEmitter.close()
  }
  
  const sessionIdVal = sessionId.value
  if (!sessionIdVal) return
  
  // SSE连接需要通过query参数传递token
  const token = localStorage.getItem('token') || ''
  sseEmitter = new EventSource(`/api/dnd/sessions/${sessionIdVal}/subscribe?token=${encodeURIComponent(token)}`)
  
  sseEmitter.onopen = () => {
    console.log('SSE连接已建立')
  }
  
  sseEmitter.onmessage = (event) => {
    try {
      const data = JSON.parse(event.data)
      handleSseEvent(data)
    } catch (e) {
      console.error('SSE消息解析失败:', e)
    }
  }
  
  sseEmitter.onerror = (error) => {
    console.error('SSE连接错误:', error)
    // 5秒后重连
    setTimeout(() => {
      connectSSE()
    }, 5000)
  }
}

// SSE事件处理
function handleSseEvent(event: any) {
  switch (event.type) {
    case 'ATTRIBUTE_UPDATE':
      // 属性更新
      if (event.characterId === protagonist.value?.characterId) {
        Object.assign(protagonist.value, event.attributes)
      }
      // 检查是否有印象值变化
      if (event.attributes.impression !== undefined) {
        playImpressionAnimation({
          characterId: event.characterId,
          change: event.attributes.impression - (protagonist.value?.impression || 0),
          newValue: event.attributes.impression,
          timestamp: Date.now(),
          visible: true
        })
      }
      break
      
    case 'COMBAT_UPDATE':
      // 战斗更新
      combatInfo.value = event.data
      break
      
    case 'CONDITION_UPDATE':
      // 状态效果更新
      activeConditions.value = event.data
      break
      
    case 'GAME_TIME_UPDATE':
      // 游戏时间更新
      gameTime.value = event.data
      // 追踪时间流逝
      trackTimePassed(event.data)
      break
      
    case 'LOVER_PROPOSAL':
      // NPC告白请求
      loverProposal.value = {
        npcId: event.npcId,
        npcName: event.npcName,
        impression: event.impression,
        method: event.method,
        description: event.description
      }
      showLoverModal.value = true
      break
      
    case 'PENDING_ACTION':
      // 待处理的操作（接受/拒绝）
      pendingAction.value = {
        type: event.actionType,
        npcId: event.npcId,
        npcName: event.npcName,
        description: event.description,
        timestamp: Date.now()
      }
      showPendingActionModal.value = true
      break
      
    case 'MESSAGE_UPDATE':
      // 新消息
      if (event.roleType !== 'PROTAGONIST') {
        messages.value.push({
          id: Date.now(),
          senderName: event.senderName,
          senderType: event.senderType,
          roleType: event.roleType,
          content: event.content,
          gameTime: event.gameTime || gameTime.value
        })
        nextTick(() => scrollToBottom())
      }
      // 自动切换BGM
      if (event.content) {
        autoSwitchBgm(event.content)
      }
      break
      
    case 'DICE_RESULT':
      // 骰子结果
      lastRollResult.value = event.data
      break
      
    case 'CONFESSION_COOLDOWN':
      // 告白冷却更新
      if (event.lastAttempt) {
        confessionCooldown.value.lastAttempt = event.lastAttempt
      }
      if (event.cooldownEnd) {
        confessionCooldown.value.cooldownEnd = event.cooldownEnd
      }
      if (event.rejectionCount !== undefined) {
        confessionCooldown.value.rejectionCount = event.rejectionCount
      }
      break
      
    case 'CONFESSION_RESULT':
      // 告白结果反馈
      if (event.success) {
        ElMessage.success('💕 ' + (event.message || '告白成功！'))
      } else {
        ElMessage.warning('💔 ' + (event.message || '告白失败...'))
      }
      // 更新冷却
      if (event.cooldownEnd) {
        confessionCooldown.value.cooldownEnd = event.cooldownEnd
        confessionCooldown.value.lastAttempt = Date.now()
      }
      if (event.rejectionCount !== undefined) {
        confessionCooldown.value.rejectionCount = event.rejectionCount
      }
      break
  }
}

// 断开SSE
function disconnectSSE() {
  if (sseEmitter) {
    sseEmitter.close()
    sseEmitter = null
  }
}

// ==================== 待处理操作 ====================

// 处理接受
async function handleAccept() {
  if (!pendingAction.value) return
  
  showPendingActionModal.value = false
  
  // 发送接受指令到后端
  try {
    const token = localStorage.getItem('token') || ''
    const response = await fetch(`/api/dnd/sessions/${sessionId.value}/action`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify({
        action: 'ACCEPT',
        type: pendingAction.value.type,
        targetNpcId: pendingAction.value.npcId
      })
    })
    
    if (response.ok) {
      const data = await response.json()
      if (data.code === 200) {
        ElMessage.success('已接受')
      }
    }
  } catch (error) {
    console.error('接受操作失败:', error)
  }
  
  pendingAction.value = null
}

// 处理拒绝
async function handleReject() {
  if (!pendingAction.value) return
  
  showPendingActionModal.value = false
  
  // 发送拒绝指令到后端
  try {
    const token = localStorage.getItem('token') || ''
    const response = await fetch(`/api/dnd/sessions/${sessionId.value}/action`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify({
        action: 'REJECT',
        type: pendingAction.value.type,
        targetNpcId: pendingAction.value.npcId
      })
    })
    
    if (response.ok) {
      const data = await response.json()
      if (data.code === 200) {
        ElMessage.info('已拒绝')
      }
    }
  } catch (error) {
    console.error('拒绝操作失败:', error)
  }
  
  pendingAction.value = null
}

// 处理恋人告白
async function handleLoverResponse(accept: boolean) {
  if (!loverProposal.value) return
  
  showLoverModal.value = false
  
  try {
    const token = localStorage.getItem('token') || ''
    const response = await fetch(`/api/dnd/sessions/${sessionId.value}/lover-response`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify({
        accept,
        npcId: loverProposal.value.npcId,
        method: loverProposal.value.method
      })
    })
    
    if (response.ok) {
      const data = await response.json()
      if (data.code === 200) {
        ElMessage.success(accept ? '恭喜成为恋人！' : '已婉拒')
      }
    }
  } catch (error) {
    console.error('恋人响应失败:', error)
  }
  
  loverProposal.value = null
}

// ==================== 告白系统 ====================

// 执行告白
async function executeConfession(option: ConfessionOption) {
  if (!currentNpcConfessionInfo.value) return
  
  // 检查冷却
  const remaining = getConfessionCooldownRemaining()
  if (remaining && remaining > 0 && option.type !== 'GIFT') {
    ElMessage.warning(`告白冷却中，请等待 ${formatCooldownTime(remaining)}`)
    return
  }
  
  showConfessionPanel.value = false
  
  // 根据告白方式构建消息
  let confessionContent = ''
  let confessionAction = ''
  
  switch (option.type) {
    case 'SINCERE':
      confessionContent = '真诚地向对方表达了自己的爱意...'
      confessionAction = 'LOVER_PROPOSE_SINCERE'
      break
    case 'ROMANTIC':
      confessionContent = '在浪漫的氛围中向对方告白...'
      confessionAction = 'LOVER_PROPOSE_ROMANTIC'
      break
    case 'GIFT':
      confessionContent = '赠送了珍贵的礼物，然后表达了自己的心意...'
      confessionAction = 'LOVER_PROPOSE_GIFT'
      break
    case 'FORCED':
      confessionContent = '利用自己的优势向对方施压，要求对方成为自己的恋人...'
      confessionAction = 'LOVER_PROPOSE_FORCED'
      break
  }
  
  // 更新冷却状态
  confessionCooldown.value.lastAttempt = Date.now()
  if (option.risk === 'high') {
    // 强迫失败会增加更长的冷却
    confessionCooldown.value.cooldownEnd = Date.now() + 7 * 24 * 60 * 60 * 1000 // 7天
  } else {
    confessionCooldown.value.cooldownEnd = Date.now() + 72 * 60 * 60 * 1000 // 72小时
  }
  
  // 添加玩家消息
  const message = {
    id: Date.now(),
    senderName: protagonist.value?.name || '玩家',
    senderType: 'player',
    roleType: 'PROTAGONIST',
    content: confessionContent,
    gameTime: { ...gameTime.value },
    avatar: protagonist.value?.avatar,
    structuredAction: {
      content: confessionContent,
      action: confessionAction,
      method: option.type,
      targetNpcId: currentNpcConfessionInfo.value.npcId,
      successRate: option.successRate,
      risk: option.risk
    }
  }
  
  messages.value.push(message)
  await nextTick()
  scrollToBottom()
  
  // 发送到后端
  try {
    const token = localStorage.getItem('token') || ''
    const response = await fetch(`/api/dnd/sessions/${sessionId.value}/structured-message`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify({
        content: confessionContent,
        action: confessionAction,
        method: option.type,
        targetNpcId: currentNpcConfessionInfo.value.npcId,
        targetNpcName: currentNpcConfessionInfo.value.npcName,
        successRate: option.successRate,
        risk: option.risk
      })
    })
    
    if (response.ok) {
      const data = await response.json()
      if (data.code === 200 && data.data) {
        // 添加DM回复
        if (data.data.aiReply) {
          messages.value.push({
            id: Date.now() + 1,
            senderName: 'DM',
            senderType: 'dm',
            roleType: 'DM',
            content: data.data.aiReply,
            gameTime: { ...gameTime.value }
          })
          await nextTick()
          scrollToBottom()
          autoSwitchBgm(data.data.aiReply)
        }
        
        // 处理结果
        if (data.data.success !== undefined) {
          if (data.data.success) {
            ElMessage.success('💕 告白成功！')
          } else {
            confessionCooldown.value.rejectionCount++
            ElMessage.warning('💔 告白失败...')
            
            // 如果被拒绝3次，警告玩家
            if (confessionCooldown.value.rejectionCount >= 3) {
              ElMessage.error('⚠️ 该NPC已经对你失去信心，可能会永远离开...')
            }
          }
        }
        
        // 处理印象值变化
        if (data.data.impressionChange) {
          playImpressionAnimation({
            characterId: currentNpcConfessionInfo.value.npcId,
            change: data.data.impressionChange,
            newValue: data.data.newImpression || currentNpcConfessionInfo.value.impression + data.data.impressionChange,
            timestamp: Date.now(),
            visible: true
          })
        }
        
        // 处理恋人关系建立
        if (data.data.loverStatus) {
          // 更新角色数据中的恋人状态
          if (selectedCharacter.value?.characterId === currentNpcConfessionInfo.value.npcId) {
            selectedCharacter.value.loverStatus = data.data.loverStatus
            selectedCharacter.value.roleType = 'LOVER'
          }
        }
      }
    }
  } catch (error) {
    console.error('告白请求失败:', error)
    ElMessage.error('告白请求失败，请重试')
  }
}

// 定时刷新游戏时间
let timeInterval: number

onMounted(async () => {
  console.log('===== DndAdventureView mounted =====')
  
  // 首先从 sessionStorage 读取冒险信息（创建时传递的数据）
  let pendingData = sessionStorage.getItem('pendingAdventure')
  console.log('sessionStorage.pendingAdventure:', pendingData)
  
  // 如果没有 sessionStorage 数据，尝试从 localStorage 读取（刷新后恢复）
  if (!pendingData) {
    pendingData = localStorage.getItem('currentAdventure')
    console.log('localStorage.currentAdventure:', pendingData)
  }
  
  if (pendingData) {
    try {
      const data = JSON.parse(pendingData)
      console.log('解析后数据:', data)
      if (data.title) {
        adventureTitle.value = data.title
        console.log('设置标题:', data.title)
      }
      if (data.worldSetting) adventureWorldSetting.value = data.worldSetting
      if (data.dmCharacter) {
        dmCharacter.value = data.dmCharacter
        console.log('设置DM:', data.dmCharacter.name)
      }
      if (data.protagonist) {
        protagonist.value = transformCharacterData(data.protagonist)
        selectedCharacter.value = protagonist.value
        console.log('设置主角:', data.protagonist.name)
      }
      // 保留数据到 localStorage，刷新后可恢复
      localStorage.setItem('currentAdventure', pendingData)
      // 清除 sessionStorage，避免重复处理
      sessionStorage.removeItem('pendingAdventure')
    } catch (e) {
      console.error('解析存储数据失败:', e)
    }
  } else {
    console.log('没有从存储读取到数据，尝试从API加载')
    // 刷新后从API加载会话信息
    const sessionInfo = await loadSessionInfo()
    if (sessionInfo) {
      // 使用从会话获取的角色ID加载角色信息
      await loadProtagonist()
      await loadDmCharacter(sessionInfo.dmCharacterId)
    } else {
      // 如果会话加载失败，仍然尝试加载
      await loadProtagonist()
      await loadDmCharacter()
    }
  }

  console.log('当前 adventureTitle:', adventureTitle.value)
  console.log('当前 dmCharacter:', dmCharacter.value)

  await loadMessages()
  await loadConditions()
  await loadMapData()
  await loadConfessionCooldown()
  
  // 从后端加载模型配置
  await loadModelSettings()
  
  // 加载本地存储的告白冷却状态
  const savedCooldown = localStorage.getItem('dnd-confession-cooldown')
  if (savedCooldown) {
    try {
      const parsed = JSON.parse(savedCooldown)
      confessionCooldown.value = { ...confessionCooldown.value, ...parsed }
    } catch (e) {
      console.error('加载告白冷却状态失败:', e)
    }
  }
  
  timeInterval = window.setInterval(async () => {
    await refreshGameTime()
  }, 30000)
  
  // 连接SSE
  connectSSE()
  
  // 初始化BGM
  initBgm()
})

onUnmounted(() => {
  if (timeInterval) {
    clearInterval(timeInterval)
  }
  // 保存告白冷却状态
  localStorage.setItem('dnd-confession-cooldown', JSON.stringify(confessionCooldown.value))
  // 断开SSE
  disconnectSSE()
  // 停止BGM
  if (bgmAudio) {
    bgmAudio.pause()
    bgmAudio = null
  }
})

// 从API加载会话信息（刷新后调用）
async function loadSessionInfo() {
  // 验证 sessionId 存在
  if (!sessionId.value) {
    console.warn('sessionId 为空，无法加载会话信息')
    return null
  }

  try {
    const res = await request.get(`/dnd/sessions/${sessionId.value}`)
    if (res.data.code === 200 && res.data.data) {
      const session = res.data.data
      console.log('从API加载会话信息:', session)
      
      // 设置冒险标题和世界观
      if (session.title) {
        adventureTitle.value = session.title
        console.log('设置标题:', session.title)
      }
      if (session.worldSetting) {
        adventureWorldSetting.value = session.worldSetting
      }
      
      // 保存角色ID供后续加载使用
      return {
        dmCharacterId: session.dmCharacterId,
        playerCharacterId: session.playerCharacterId
      }
    } else {
      console.warn('会话信息返回异常:', res.data)
    }
  } catch (error: any) {
    console.error('加载会话信息失败:', error)
    if (error.response?.status === 500) {
      ElMessage.error('加载会话信息失败，请检查冒险会话是否存在')
    }
  }
  return null
}

// 加载DM角色信息
async function loadDmCharacter(dmCharacterId) {
  // 如果 dmCharacter 已经有数据（从sessionStorage加载），跳过
  if (dmCharacter.value && dmCharacter.value.name && dmCharacter.value.name !== 'DM') {
    console.log('DM角色已有数据:', dmCharacter.value.name)
    return
  }

  // 验证 sessionId 存在
  if (!sessionId.value) {
    console.warn('sessionId 为空，无法加载DM角色信息')
    return
  }

  // 如果传入了角色ID，直接加载
  if (dmCharacterId) {
    try {
      const res = await request.get(`/ai-characters/${dmCharacterId}`)
      if (res.data.code === 200 && res.data.data) {
        dmCharacter.value = res.data.data
        console.log('DM角色从API加载成功:', dmCharacter.value.name)
        return
      }
    } catch (error: any) {
      console.error('加载DM角色失败:', error)
      if (error.response?.status === 404) {
        ElMessage.warning(`DM角色不存在 (ID: ${dmCharacterId})`)
      }
    }
  }

  // 如果没有，从后端API加载会话获取DM角色ID
  try {
    const sessionRes = await request.get(`/dnd/sessions/${sessionId.value}`)
    if (sessionRes.data.code === 200 && sessionRes.data.data?.dmCharacterId) {
      const charRes = await request.get(`/ai-characters/${sessionRes.data.data.dmCharacterId}`)
      if (charRes.data.code === 200 && charRes.data.data) {
        dmCharacter.value = charRes.data.data
        console.log('DM角色从API加载成功:', dmCharacter.value.name)
        return
      }
    } else if (sessionRes.data.code === 200 && !sessionRes.data.data?.dmCharacterId) {
      console.warn('会话未设置DM角色')
    }
  } catch (error) {
    console.error('加载DM角色失败:', error)
  }
  // 默认使用DM占位符
  dmCharacter.value = { name: 'DM', roleType: 'DM' }
}

async function loadProtagonist() {
  // 如果 protagonist 已经有数据（从sessionStorage加载），跳过
  if (protagonist.value && protagonist.value.name) {
    console.log('主角已有数据:', protagonist.value.name)
    return
  }

  // 验证 sessionId 存在
  if (!sessionId.value) {
    console.warn('sessionId 为空，无法加载主角信息')
    return
  }

  // 从后端API加载
  try {
    // 调用后端API获取主角数据
    const res = await request.get(`/dnd/sessions/${sessionId.value}/protagonist`)
    if (res.data.code === 200 && res.data.data) {
      // 转换后端数据格式
      const rawData = res.data.data
      protagonist.value = transformCharacterData(rawData)
      selectedCharacter.value = protagonist.value
      console.log('主角从API加载成功:', protagonist.value.name)
      return
    } else if (res.data.code === 200 && !res.data.data) {
      // 会话存在但未设置主角，这是正常情况
      console.log('会话未设置主角')
      return
    }
  } catch (error: any) {
    // 处理 500 错误或其他异常
    if (error.response?.status === 500) {
      console.error('加载主角信息时服务器错误 (500)，可能是会话不存在:', error.response?.data?.message || error.message)
      ElMessage.warning('会话信息加载异常，请检查冒险是否正确创建')
    } else {
      console.error('加载主角信息失败:', error)
    }
  }
  
  // API调用失败时使用备用静态数据（保留以便开发调试）
  console.warn('使用备用静态数据')
  protagonist.value = {
    name: '风凌',
    level: 3,
    roleType: 'PROTAGONIST',
    race: '提夫林',
    class: '术士',
    subclass: '炼狱遗产',
    experience: 900,
    alignment: '混乱中立',
    background: '流浪者',
    age: '17',
    height: '160cm',
    weight: '45kg',
    description: '一位银发异色瞳的兽耳少女，身穿黑白哥特风连衣裙，拥有猫耳与猫尾。她的气质神秘而优雅，眼神中带着浅浅的笑意，仿佛能看穿人心。',
    exoticLanguages: '深渊语、通用语',
    personalityTags: '温柔,神秘,傲娇,猫系,哥特',
    speakingStyle: '温柔细腻，善于倾听，偶尔带点傲娇的吐槽',
    // 六维属性
    strength: 8,
    dexterity: 14,
    constitution: 12,
    intelligence: 12,
    wisdom: 10,
    charisma: 16,
    // 战斗属性
    maxHp: 26,
    currentHp: 26,
    armorClass: 13,
    initiativeBonus: 2,
    speed: '30ft.',
    proficiencyBonus: 2,
    // 法术位
    spellSlot1: 4,
    spellSlot2: 3,
    spellSlot3: 2,
    spellSlot4: 0,
    spellSlot5: 0,
    spellSlot6: 0,
    spellSlot7: 0,
    spellSlot8: 0,
    spellSlot9: 0,
    spellSaveDc: 13,
    spellAttackBonus: 5,
    spellcastingAbility: '魅力',
    // 已知法术
    knownSpells: '["fire-bolt", "ray-of-frost", "shocking-grasp", "light", "magic-missile", "shield", "sleep", "charm-person", "thunderwave", "scorching-ray", "mirror-image", "misty-step", "invisibility"]',
    // 职业特性
    classFeatures: '[{"name": "术士起源：炼狱遗产", "description": "你的血脉中流淌着炼狱的力量，赋予你操控火焰和黑暗的能力。你获得额外的火焰法术，并且可以召唤炼狱之力增强法术效果。"}, {"name": "法术施展", "description": "你可以使用法术位施展已知法术。术士使用魅力作为施法关键属性，法术豁免DC = 8 + 熟练加值 + 魅力调整值。"}, {"name": "魔法源泉", "description": "你拥有2点术法点，可用于创造各种魔法效果，如额外法术位或超魔法效果。短休或长休后恢复所有术法点。"}, {"name": "超魔法", "description": "你可以使用术法点来增强法术效果，如 Careful Spell（谨慎法术）、Distant Spell（远程法术）、Empowered Spell（强效法术）等。"}]',
    // 种族特性
    raceFeatures: '[{"name": "黑暗视野", "description": "在微光环境下，你可以看清60尺内的物体，如同明亮光线；在黑暗中，你能看清30尺内的物体，如同微光。无法分辨颜色，只能看到黑白灰。"}, {"name": "炼狱抗性", "description": "你拥有火焰伤害抗性，受到火焰伤害时伤害减半。这是提夫林炼狱血脉赋予你的天生保护。"}, {"name": "炼狱遗产", "description": "你知晓「地狱之光」戏法。3级时学会「炼狱烙印」法术（每日1次），5级时学会「黑暗束缚」法术（每日1次）。这些法术使用魅力施法。"}]',
    // 技能熟练
    skills: '["ARCANA", "DECEPTION", "PERSUASION", "INTIMIDATION", "INSIGHT", "RELIGION"]',
    savingThrows: '["CONSTITUTION", "CHARISMA"]',
    // ===== 装备（完整16槽位） =====
    equipment: {
      head: { name: '黑色蝴蝶结发带', icon: '🎀', description: '精致的黑色缎带蝴蝶结，与银发相得益彰', type: '装饰品' },
      face: { name: '(空)', icon: '👤', description: '无', type: '面部装备' },
      neck: { name: '黑色项圈+红色宝石', icon: '📿', description: '镶嵌着炼狱红宝石的黑色皮质项圈，散发着微弱的魔力波动', type: '颈部装备' },
      shoulders: { name: '(空)', icon: '👤', description: '无', type: '肩部装备' },
      outerTorso: { name: '黑白哥特连衣裙', icon: '👗', description: '及膝的哥特风连衣裙，黑白配色，蕾丝装饰', type: '外衣' },
      innerTorso: { name: '黑色蕾丝哥特内衣套装', icon: '👙', description: '精致的黑色蕾丝内衣，哥特风格设计', type: '内衣' },
      torsoArmor: { name: '(空)', icon: '🛡️', description: '无', type: '护甲' },
      waist: { name: '黑色缎带腰带', icon: '🎀', description: '装饰性的黑色缎带腰带', type: '腰部装备' },
      legs: { name: '黑白哥特裙摆内衬', icon: '👖', description: '与连衣裙配套的裙撑内衬', type: '腿部装备' },
      undergarments: { name: '(隐私)', icon: '🔒', description: '...', type: '内衣裤' },
      socks: { name: '左腿黑色过膝袜', icon: '🧦', description: '黑色天鹅绒过膝长袜', type: '袜子' },
      legAccessory: { name: '右腿白色渔网袜', icon: '🕸️', description: '不对称设计的白色渔网袜', type: '腿部配饰' },
      feet: { name: '黑色厚底靴', icon: '👢', description: '哥特风格的黑色厚底靴，带有银色搭扣', type: '鞋子' },
      ringLeft: { name: '炼狱红宝石戒指', icon: '💍', description: '左手食指佩戴的炼狱红宝石戒指，微微发热', type: '戒指', specialAbility: '魅惑抗性', abilityDescription: '对抗魅惑法术时获得优势，每天可施展一次「交友术」' },
      ringRight: { name: '(空)', icon: '💍', description: '无', type: '戒指' },
      handLeft: { name: '黑色皮质露指手套', icon: '🧤', description: '黑色皮质露指手套，方便施法', type: '手部装备' },
      handRight: { name: '魔导法杖', icon: '🔮', description: '简易武器/军用锤，+1魔法攻击，魅力为攻击调整值', type: '法器/武器', specialAbility: '炼狱之火', abilityDescription: '施展火焰法术时伤害+1d6，每天可施展一次「燃烧之手」' },
      wrist: { name: '(空)', icon: '✨', description: '无', type: '护腕' },
      back: { name: '暗影织纺斗篷', icon: '🧥', description: '由暗影丝线编织的斗篷，在暗处几乎隐形', type: '背部装备', specialAbility: '暗影隐匿', abilityDescription: '在微光或黑暗环境中获得隐匿检定优势，每天可施展一次「黑暗」法术' },
      amulet: { name: '炼狱血脉护符', icon: '🔥', description: '蕴含着提夫林炼狱血脉力量的神秘护符', type: '护符', specialAbility: '地狱抗性', abilityDescription: '获得火焰伤害抗性，生命值降至0时可改为降至1（长休恢复）' },
    },
    // ===== 背包（完整物品列表） =====
    inventory: [
      { id: 'arcane_focus', name: '奥术法器', icon: '🔮', quantity: 1, weight: 1, description: '术士施法用的水晶法器' },
      { id: 'ration', name: '口粮', icon: '🍞', quantity: 7, weight: 0.5, description: '7天的干粮' },
      { id: 'torch', name: '火把', icon: '🔥', quantity: 6, weight: 1, description: '照明用火把' },
      { id: 'waterskin', name: '水袋', icon: '💧', quantity: 1, weight: 5, description: '装满清水的水袋' },
      { id: 'rope_silk', name: '丝绳(50尺)', icon: '🪢', quantity: 1, weight: 5, description: '50尺长的丝质绳索' },
      { id: 'tinderbox', name: '火绒盒', icon: '🔥', quantity: 1, weight: 1, description: '生火工具' },
      { id: 'healing_potion', name: '治疗药水', icon: '🧪', quantity: 3, weight: 0.5, description: '恢复2d4+2生命值' },
      { id: 'component_pouch', name: '材料包', icon: '🎒', quantity: 1, weight: 2, description: '施法材料收纳包' },
      { id: 'dagger', name: '匕首', icon: '🗡️', quantity: 1, weight: 1, description: '简易武器，1d4穿刺伤害' },
      { id: 'bedroll', name: '睡袋', icon: '🛏️', quantity: 1, weight: 7, description: '野外露营用睡袋' },
      { id: 'mess_kit', name: '餐具', icon: '🍽️', quantity: 1, weight: 1, description: '旅行用餐具套装' },
      { id: 'chalk', name: '粉笔', icon: '✏️', quantity: 5, weight: 0, description: '用于标记和书写' }
    ],
    maxCarryWeight: 45,
    // ===== 金币 =====
    gold: 50,
    silver: 200,
    copper: 100,
    // ===== 社会身份 =====
    birthplace: '深水城下层区',
    faction: '无',
    religion: '无',
    // ===== 身体部位 =====
    chestSize: '82',
    chestCup: 'B',
    waistSize: '58cm',
    hipSize: '84',
    bodySize: '纤细',
    skinTone: '苍白',
    bodyFeature: '猫耳、猫尾、异色瞳',
    // ===== 面部特征 =====
    faceShape: '瓜子脸',
    eyeColor: '右绿左粉（异色瞳）',
    eyeDetail: '猫眼竖瞳，微微发光',
    hairColor: '银白色',
    hairStyle: '及腰长发',
    hairDetail: '柔顺丝滑，发梢微卷',
    specialFeatures: '猫耳、猫尾、小虎牙',
    // ===== 背景故事（完整） =====
    backstory: '风凌出生于一个被放逐的提夫林家族，她的血脉中流淌着炼狱的力量。童年时期，她在城市的阴影中长大，学会了如何在黑暗中生存。一次偶然的机会，她发现自己能够操控内在的魔法力量——那是来自炼狱祖先的馈赠。\n\n为了寻找自己的身世之谜，风凌踏上了流浪之路。她游历于各个城镇之间，用她的魅力和魔法解决问题，同时也在寻找关于提夫林起源的古老传说。\n\n她的猫耳和尾巴并非提夫林的标准特征，而是某种未知血脉觉醒的迹象。这让她在提夫林中也显得与众不同，也让她更加渴望了解自己的真正来历。',
    // ===== 兴趣爱好 =====
    hobbies: '阅读古籍、观察人类、收集漂亮石头',
    likes: '温暖的地方、甜食、书籍、安静的环境',
    dislikes: '歧视、吵闹、寒冷、被当作异类',
    favoriteFood: '蜂蜜蛋糕、热牛奶',
    taboos: '提及她的身世、强迫她做不愿意的事',
    // ===== 核心性格 =====
    personality: '风凌表面上看起来温柔神秘，总是带着浅浅的微笑，但实际上她内心敏感而谨慎。由于童年的经历，她很难完全信任他人，但一旦认定了朋友，她会毫无保留地付出。\n\n她有着猫系生物的典型特质——好奇、独立、偶尔傲娇。她喜欢观察周围的人和事，在关键时刻才会展现真正的实力。',
    surfacePersonality: '温柔、神秘、优雅、有礼貌',
    innerPersonality: '敏感、谨慎、渴望被接纳、重情义',
    contradiction: '外表优雅从容，内心却常常不安；喜欢独处却又害怕孤独',
    motivation: '寻找自己的身世之谜，证明提夫林也能被世界接纳',
    growthArc: '从孤独流浪者逐渐学会信任他人，建立羁绊',
    // ===== 说话风格 =====
    speakingStyle: '温柔细腻，善于倾听，偶尔带点傲娇的吐槽',
    catchphrase: '「嗯...让我想想」',
    speakingHabit: '说话前会停顿思考，尾音微微上扬',
    toneOfVoice: '柔和、略带慵懒',
    languageStyle: '用词优雅，偶尔使用古词',
    // 理想、牵绊、缺点
    ideals: '每个人都应该有机会重新定义自己的命运，不受血统或出身的束缚。',
    bonds: '她珍藏着母亲留下的一枚红宝石戒指，那是她与过去唯一的联系。',
    flaws: '过于敏感，容易因为他人的偏见而受伤；有时会为了证明自己而冒险。',
    // ===== 武器/护甲熟练 =====
    weaponProficiencies: '["匕首", "飞镖", "轻弩", "长棍"]',
    armorProficiencies: '[]',
    toolProficiencies: '[]',
    // ===== 爱技能（高级属性完整数据） =====
    // 核心属性
    purity: 75,
    sexualAwareness: 45,
    willpower: 60,
    lewdness: 30,
    exhibitionism: 40,
    xenophilia: 55,
    // 感知度
    mouthSensitivity: 6.5,
    chestSensitivity: 7.0,
    analSensitivity: 5.5,
    genitalSensitivity: 6.0,
    // 体液属性
    semenCapacity: 0,
    milkCapacity: 0,
    isLactating: false,
    vaginalWetness: 4,
    analWetness: 3,
    // 状态属性
    pain: 0,
    fatigue: 15,
    stress: 20,
    sobriety: 100,
    hunger: 30,
    thirst: 25,
    // 技能等级
    vaginalSkill: 'D',
    analSkill: 'F',
    chestSkill: 'C',
    oralSkill: 'D',
    penisSkill: 'F',
    preferredModel: 'qwen2.5-1.5b-sex'
  }
  selectedCharacter.value = protagonist.value
  console.log('主角信息(备用静态数据):', protagonist.value)
}

// 从 equipXxx 字段构建装备对象（供前端槽位使用）
function buildEquipmentFromSlots(rawData: any): Record<string, any> {
  // 解析 equipSpecialAbilities，建立 name→能力 的映射
  const specialAbilitiesMap: Record<string, any> = {}
  const specialAbilities = parseJsonField(rawData.equipSpecialAbilities)
  if (Array.isArray(specialAbilities)) {
    specialAbilities.forEach((sa: any) => {
      if (sa && sa.name) {
        // 同时用原始名和去括号名建立索引，方便模糊匹配
        specialAbilitiesMap[sa.name] = sa
        // "魔导法杖（魔杖）" → 也索引 "魔导法杖"
        const shortName = sa.name.replace(/（[^）]*）/g, '').replace(/\([^)]*\)/g, '').trim()
        if (shortName !== sa.name) specialAbilitiesMap[shortName] = sa
      }
    })
  }

  // 从文本中提取装备名：优先取【名称】，否则取第一行，截断到合理长度
  function extractName(rawText: string): string {
    // 优先：【装备名】格式
    const bracketMatch = rawText.match(/【([^】]+)】/)
    if (bracketMatch) return bracketMatch[1]
    // 其次：第一个"，"或"，"前的内容，最多20字
    const firstLine = rawText.split(/[,，\n]/)[0].trim()
    return firstLine.length <= 20 ? firstLine : firstLine.substring(0, 20)
  }

  // 将文本字段解析为装备对象的辅助函数
  function makeItem(rawText: string | null | undefined, fallbackLabel: string, icon: string): any | null {
    if (!rawText) return null
    const cleanName = extractName(rawText) || fallbackLabel
    // 查找特殊能力：先精确匹配，再模糊匹配
    const sa = specialAbilitiesMap[cleanName]
      || Object.values(specialAbilitiesMap).find((v: any) => cleanName.includes(v.name) || v.name.includes(cleanName))
    return {
      name: cleanName,
      icon,
      description: rawText.length > 60 ? rawText.substring(0, 120) + '…' : rawText,
      type: sa?.type || '',
      rarity: sa?.rarity || '',
      specialAbility: sa?.effect || '',
      abilityDescription: sa?.desc || ''
    }
  }

  // 主武器解析（含特殊能力查找）
  function makeWeaponItem(rawText: string | null | undefined): any | null {
    if (!rawText) return null
    const cleanName = extractName(rawText)
    const sa = specialAbilitiesMap[cleanName]
      || Object.values(specialAbilitiesMap).find((v: any) => cleanName.includes(v.name) || v.name.includes(cleanName))
    return {
      name: cleanName,
      icon: '⚔️',
      description: rawText,
      type: sa?.type || '武器',
      rarity: sa?.rarity || '',
      specialAbility: sa?.effect || '',
      abilityDescription: sa?.desc || ''
    }
  }

  return {
    // DND 功能装备槽
    torsoArmor: makeItem(rawData.equipTorsoArmor, '护甲', '🛡️'),
    handRight:  makeWeaponItem(rawData.weaponMain),
    handLeft:   makeItem(rawData.equipHandLeft,  '左手', '🛡️'),
    ringLeft:   makeItem(rawData.equipRingLeft,  '左戒', '💍'),
    ringRight:  makeItem(rawData.equipRingRight, '右戒', '💍'),
    amulet:     makeItem(rawData.equipAmulet,    '护符', '🔥'),
    back:       makeItem(rawData.equipCloak,     '背部', '🧥'),
    wrist:      makeItem(rawData.equipWrist,     '护腕', '✨'),
    gloves:     makeItem(rawData.equipGloves,    '手套', '🧤'),
    boots:      makeItem(rawData.equipBoots,     '靴子', '👢'),
    // 外观装备槽
    head:          makeItem(rawData.equipHead,          '头部', '🎀'),
    face:          makeItem(rawData.equipFace,          '面部', '👤'),
    neck:          makeItem(rawData.equipNeck,          '颈部', '📿'),
    shoulders:     makeItem(rawData.equipShoulders,     '肩部', '🧣'),
    outerTorso:    makeItem(rawData.equipOuterTorso,    '外衣', '👗'),
    innerTorso:    makeItem(rawData.equipInnerTorso,    '内衣', '👙'),
    waist:         makeItem(rawData.equipWaist,         '腰部', '🎀'),
    legs:          makeItem(rawData.equipLegs,          '腿部', '👖'),
    undergarments: makeItem(rawData.equipUndergarments, '内衣裤', '🔒'),
    socks:         makeItem(rawData.equipSocks,         '袜子', '🧦'),
    legAccessory:  makeItem(rawData.equipLegAccessory,  '腿饰', '🕸️'),
    feet:          makeItem(rawData.equipFeet,          '鞋子', '👢'),
  }
}

// 将背包字符串数组解析为前端物品对象数组
// 原格式：["arcane_focusx1", "rationx7", "炼狱血脉护符x1"]
// 容错：带重量单位 "waterskin(5lb)" 或多物品拼接 "rope_silkx1x火绒盒x1"
function buildInventoryItems(rawData: any): any[] {
  const rawItems = parseJsonField(rawData.inventoryItems)
  if (!rawItems) return []

  // 英文 ID → 中文名映射
  const itemNames: Record<string, { name: string; icon: string }> = {
    arcane_focus:   { name: '奥术焦点', icon: '🔮' },
    ration:         { name: '口粮', icon: '🍞' },
    torch:          { name: '火把', icon: '🔥' },
    waterskin:      { name: '水囊', icon: '💧' },
    rope_silk:      { name: '丝绳(15m)', icon: '🪢' },
    rope:           { name: '绳索(15m)', icon: '🪢' },
    tinderbox:      { name: '火绒盒', icon: '🔦' },
    healing_potion: { name: '治疗药水', icon: '🧪' },
    potion_healing: { name: '治疗药水', icon: '🧪' },
    coin_gold:      { name: '金币', icon: '🪙' },
    coin_silver:    { name: '银币', icon: '🪙' },
    dagger:         { name: '匕首', icon: '🗡️' },
    backpack:       { name: '背包', icon: '🎒' },
    bedroll:        { name: '床卷', icon: '🛏️' },
    mess_kit:       { name: '餐具', icon: '🍴' },
    ink_pen:        { name: '墨水+笔', icon: '✒️' },
    paper:          { name: '纸张', icon: '📄' },
    component_pouch:{ name: '法术材料袋', icon: '👝' },
  }

  // 解析单条物品字符串，返回 {name, icon, quantity} 或 null（解析失败）
  function parseSingleEntry(entry: string, idx: number): any {
    if (typeof entry !== 'string') return { id: String(idx), name: String(entry), icon: '📦', quantity: 1 }

    // 去掉重量标注 "(Nlb)" "(N lb)" 等
    const cleanEntry = entry.replace(/\(\d+(\.\d+)?\s*lb\)/gi, '').trim()

    // 匹配末尾数量 "...xN" (x 可大小写)
    const match = cleanEntry.match(/^(.+?)x(\d+)$/i)
    const rawId   = match ? match[1].trim() : cleanEntry.trim()
    const quantity = match ? parseInt(match[2]) : 1

    // 英文 ID 查表（去掉括号后再查一次）
    const lookupKey = rawId.replace(/\([^)）]*[)）]/g, '').replace(/（[^）]*）/g, '').trim().toLowerCase()
    const lookup = itemNames[lookupKey] || itemNames[rawId.toLowerCase()] || itemNames[rawId]

    return {
      id: rawId.replace(/\s/g, '_') + '_' + idx,
      name: lookup?.name || rawId,
      icon: lookup?.icon || (rawId.match(/[^\x00-\x7F]/) ? '📦' : '📦'), // 中文/英文都给默认图标
      quantity,
    }
  }

  if (Array.isArray(rawItems)) {
    const result: any[] = []
    rawItems.forEach((entry: string, idx: number) => {
      // 容错：有时多个物品用 "x" 拼接，如 "rope_silkx1x火绒盒(1lb)x1"
      // 判断条件：含 2 个或以上的 "x数字" 模式
      const multiMatch = typeof entry === 'string' && entry.match(/x\d+/g)
      if (multiMatch && multiMatch.length > 1) {
        // 尝试按中文物品名分割
        const parts = entry.split(/(?=[\u4e00-\u9fa5])/)
        parts.forEach((part, subIdx) => {
          if (part.trim()) result.push(parseSingleEntry(part.trim(), idx * 100 + subIdx))
        })
      } else {
        result.push(parseSingleEntry(entry, idx))
      }
    })
    return result
  }
  return []
}

// 转换角色数据 - 处理字段名映射和JSON解析
function transformCharacterData(rawData: any) {
  if (!rawData) return null
  
  return {
    ...rawData,
    // 字段名映射
    class: rawData.characterClass || rawData.class,
    
    // 装备：从 equipXxx 独立字段构建（rawData.equipment 存的是描述文本，不是结构化数据）
    equipment: buildEquipmentFromSlots(rawData),
    // 背包：解析 "itemxN" 字符串数组
    inventory: buildInventoryItems(rawData),
    spells: parseJsonField(rawData.knownSpells),
    skills: parseJsonField(rawData.skills),
    abilities: parseJsonField(rawData.abilities),
    
    // 确保数值字段为数字
    level: parseInt(rawData.level) || 1,
    strength: parseInt(rawData.strength) || 10,
    dexterity: parseInt(rawData.dexterity) || 10,
    constitution: parseInt(rawData.constitution) || 10,
    intelligence: parseInt(rawData.intelligence) || 10,
    wisdom: parseInt(rawData.wisdom) || 10,
    charisma: parseInt(rawData.charisma) || 10,
    currentHp: parseInt(rawData.currentHp) || 0,
    maxHp: parseInt(rawData.maxHp) || 0,
    armorClass: parseInt(rawData.armorClass) || 10,
    proficiencyBonus: parseInt(rawData.proficiencyBonus) || 2,
    
    // 金钱
    gold: parseInt(rawData.gold) || 0,
    silver: parseInt(rawData.silver) || 0,
    copper: parseInt(rawData.copper) || 0,

    // 经验值：后端返回累计 experience，前端需转换为当前等级XP + 升级所需XP
    ...computeXpFields(parseInt(rawData.experience) || 0, parseInt(rawData.level) || 1),

    // 角色类型映射：后端返回 AI_CHARACTER/PLAYER，前端需要 PROTAGONIST/NPC
    roleType: mapRoleType(rawData.roleType, rawData.characterType),
  }
}

// ==================== 经验值计算 ====================

// D&D 5e 升级所需累计经验值（升到N+1级需要的总XP）
const XP_THRESHOLDS = [0, 300, 900, 2700, 6500, 14000, 23000, 34000, 48000, 64000, 85000, 100000, 120000, 140000, 165000, 195000, 225000, 265000, 305000, 355000]

function computeXpFields(experience: number, level: number) {
  const currentLevel = Math.min(Math.max(1, level || 1), 20)
  const xpForCurrent = XP_THRESHOLDS[currentLevel] || 0        // 升到当前等级需要的XP
  const xpForNext    = XP_THRESHOLDS[currentLevel + 1] || xpForCurrent + 1000  // 升到下一级需要的XP
  const currentXp    = Math.max(0, experience - xpForCurrent)  // 当前等级已获得的XP
  const nextLevelXp  = xpForNext - xpForCurrent               // 距升级还需要的XP
  return { currentXp, nextLevelXp }
}

// 获取消息角色类型（统一字段）
function getMessageType(msg: any): string {
  return msg.characterType || msg.roleType || msg.senderType || 'PLAYER'
}

// 判断是否为NPC消息（DM/NPC/恋人都显示在左侧）
function isNpcMessage(msg: any): boolean {
  const type = getMessageType(msg)
  return type === 'DM' || 
         type === 'NPC' || 
         type === 'LOVER' ||
         type === 'dm' ||
         type === 'npc'
}

// 角色类型映射函数
function mapRoleType(roleType: string | null | undefined, characterType: string | null | undefined): string {
  // DM 角色
  if (roleType === 'DM' || characterType === 'DM') return 'DM'
  // 玩家角色映射为 PROTAGONIST
  if (roleType === 'PLAYER' || roleType === 'AI_CHARACTER' || characterType === 'PLAYER' || characterType === 'PARTNER') return 'PROTAGONIST'
  // NPC 角色
  if (roleType === 'NPC') return 'NPC'
  // 默认返回原始值
  return roleType || 'NPC'
}

// 消息发送者类型映射函数
function mapSenderType(characterType: string | null | undefined): string {
  if (characterType === 'DM') return 'dm'
  if (characterType === 'PLAYER') return 'player'
  if (characterType === 'NPC') return 'npc'
  if (characterType === 'SYSTEM') return 'system'
  return 'npc'
}

// 解析JSON字符串字段
function parseJsonField(field: any): any {
  if (!field) return null
  if (typeof field === 'object') return field
  try {
    return JSON.parse(field)
  } catch (e) {
    return field
  }
}

// 加载角色关系数据
async function loadCharacterRelation(characterId: string) {
  try {
    const response = await fetch(`/api/emotional/relations/${characterId}`)
    if (response.ok) {
      const data = await response.json()
      if (data.code === 200 && data.data && selectedCharacter.value) {
        selectedCharacter.value.relation = data.data
      }
    }
  } catch (error) {
    console.error('加载角色关系失败:', error)
  }
}

async function loadMessages() {
  try {
    // 调用后端API获取消息历史
    const token = localStorage.getItem('token') || ''
    const res = await fetch(`/api/dnd/sessions/${sessionId.value}/messages`, {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    if (res.ok) {
      const result = await res.json()
      if (result.code === 200 && result.data) {
        // 转换消息格式以适配前端
        messages.value = result.data.map((msg: any) => ({
          id: msg.id,
          characterName: msg.characterName || msg.senderName,
          characterType: msg.characterType,
          senderName: msg.senderName || msg.characterName,
          senderType: mapSenderType(msg.characterType),
          roleType: msg.characterType,
          characterId: msg.characterId,
          content: msg.content,
          avatar: msg.avatar,
          gameTime: {
            day: msg.gameDay || 1,
            hour: msg.gameHour || 8,
            minute: msg.gameMinute || 0
          }
        }))
        await nextTick()
        scrollToBottom()
        console.log('消息历史加载成功:', messages.value.length, '条')
        return
      }
    }
  } catch (error) {
    console.error('加载消息历史失败:', error)
  }
  
  // API调用失败时使用备用静态数据（保留以便开发调试）
  console.warn('使用备用静态消息数据')
  messages.value = [
    {
      id: 1,
      senderName: '艾尔德里昂',
      senderType: 'dm',
      roleType: 'DM',
      content: '酒馆的门铃轻响，一位银发精灵缓步而入...',
      gameTime: { day: 1, hour: 8, minute: 0 }
    },
    {
      id: 2,
      senderName: '银月·夜爪',
      senderType: 'player',
      roleType: 'PROTAGONIST',
      content: '我起身迎接这位精灵客人。',
      gameTime: { day: 1, hour: 8, minute: 5 }
    },
    {
      id: 3,
      senderName: '莉莉安',
      senderType: 'npc',
      roleType: 'LOVER',
      characterId: 'npc-001',
      content: '（她向你伸出手，掌心浮现出淡银色光晕）"银月·夜爪？你的低语不是诅咒...是钥匙。"',
      gameTime: { day: 1, hour: 8, minute: 10 }
    }
  ]
  await nextTick()
  scrollToBottom()
}

async function loadConditions() {
  try {
    const token = localStorage.getItem('token') || ''
    const response = await fetch(`/api/dnd/sessions/${sessionId.value}/conditions`, {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    if (response.ok) {
      const data = await response.json()
      if (data.code === 200 && data.data) {
        activeConditions.value = data.data
      }
    }
  } catch (error) {
    console.error('加载状态效果失败:', error)
  }
}

async function refreshGameTime() {
  try {
    const token = localStorage.getItem('token') || ''
    const response = await fetch(`/api/dnd/game-time/${sessionId.value}`, {
      headers: { 'Authorization': `Bearer ${token}` }
    })
    if (response.ok) {
      const data = await response.json()
      if (data.code === 200 && data.data) {
        gameTime.value = data.data
      }
    }
  } catch (error) {
    console.error('刷新游戏时间失败:', error)
  }
}

// 加载告白冷却状态
async function loadConfessionCooldown() {
  if (!sessionId.value) return
  try {
    const res = await request.get(`/dnd/sessions/${sessionId.value}/confession-status`)
    if (res.data.code === 200 && res.data.data) {
      const data = res.data.data
      if (data.lastAttempt) {
        confessionCooldown.value.lastAttempt = data.lastAttempt
      }
      if (data.cooldownEnd) {
        confessionCooldown.value.cooldownEnd = data.cooldownEnd
      }
      if (data.rejectionCount !== undefined) {
        confessionCooldown.value.rejectionCount = data.rejectionCount
      }
    }
  } catch (error) {
    console.error('加载告白冷却状态失败:', error)
  }
}

// 加载地图数据
async function loadMapData() {
  if (!sessionId.value) return
  try {
    const res = await request.get(`/dnd/maps/session/${sessionId.value}`)
    if (res.data.code === 200) {
      const maps = res.data.data || []
      // 找到激活的地图
      const activeMap = maps.find((m: any) => m.isActive)
      if (activeMap) {
        currentMapData.value = activeMap
        currentMap.value = activeMap.name
      } else if (maps.length > 0) {
        // 如果没有激活地图，使用第一个
        currentMapData.value = maps[0]
        currentMap.value = maps[0].name
      }
    }
  } catch (error) {
    console.error('加载地图数据失败:', error)
  }
}
</script>

<style scoped>
.dnd-adventure-view {
  --bg-primary: #0d1117;
  --bg-secondary: #161b22;
  --bg-tertiary: #21262d;
  --bg-hover: #1c2128;
  --border-color: #30363d;
  --border-light: #3d444d;
  --text-primary: #e6edf3;
  --text-secondary: #8b949e;
  --text-muted: #6e7681;
  --accent-blue: #58a6ff;
  --accent-purple: #a371f7;
  --accent-pink: #db61a2;
  --accent-green: #3fb950;
  --accent-orange: #d29922;
  --accent-red: #f85149;
  --accent-cyan: #76e3ea;
  --accent-yellow: #e3b341;
  --dm-color: #d29922;
  --player-color: #58a6ff;
  --partner-color: #3fb950;
  --lover-color: #db61a2;
  --enemy-color: #f85149;
  
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: var(--bg-primary);
  color: var(--text-primary);
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'Noto Sans SC', sans-serif;
}

/* ========== 顶部导航栏 ========== */
.top-header {
  height: 48px;
  background: var(--bg-secondary);
  border-bottom: 1px solid var(--border-color);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  flex-shrink: 0;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.back-btn {
  width: 32px;
  height: 32px;
  border: none;
  background: transparent;
  color: var(--text-secondary);
  cursor: pointer;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
  font-size: 16px;
}

.back-btn:hover {
  background: var(--bg-tertiary);
  color: var(--text-primary);
}

/* ========== AI建议样式 ========== */
.ai-suggestion-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 24px;
  gap: 12px;
  color: var(--text-muted);
}

.loading-spinner {
  width: 24px;
  height: 24px;
  border: 3px solid var(--border-color);
  border-top-color: var(--accent-blue);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.ai-suggestion-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ai-suggestion-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px;
  background: var(--bg-tertiary);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.ai-suggestion-item:hover {
  background: var(--bg-hover);
  transform: translateX(4px);
}

.ai-suggestion-icon {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-secondary);
  border-radius: 6px;
  font-size: 16px;
  flex-shrink: 0;
}

.ai-suggestion-info {
  flex: 1;
  min-width: 0;
}

.ai-suggestion-text {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
  margin-bottom: 2px;
}

.ai-suggestion-desc {
  font-size: 11px;
  color: var(--text-muted);
  line-height: 1.4;
}

.session-title {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary);
  margin-left: 12px;
}

.header-center {
  display: flex;
  align-items: center;
  gap: 16px;
}

.current-character {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  background: var(--bg-tertiary);
  border-radius: 6px;
  font-size: 13px;
  cursor: pointer;
  transition: background 0.2s;
}

.current-character:hover {
  background: var(--bg-secondary);
}

.char-avatar-mini {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--accent-purple), var(--accent-pink));
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  font-weight: 600;
}

.map-btn, .ai-status-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 6px;
  color: var(--text-secondary);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.map-btn:hover, .ai-status-btn:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
}

.ai-indicator {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--accent-green);
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.model-selector {
  padding: 6px 12px;
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 6px;
  color: var(--text-primary);
  font-size: 13px;
  cursor: pointer;
}

.party-members {
  display: flex;
  align-items: center;
  gap: 4px;
}

.party-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: 2px solid var(--border-color);
  background: var(--bg-tertiary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  margin-left: -8px;
  transition: transform 0.2s;
}

.party-avatar:first-child {
  margin-left: 0;
}

.party-avatar:hover {
  transform: translateY(-2px);
  z-index: 10;
}

.party-avatar.dm { border-color: var(--dm-color); }
.party-avatar.player { border-color: var(--player-color); }
.party-avatar.partner { border-color: var(--partner-color); }
.party-avatar.lover { border-color: var(--lover-color); }

.model-settings-btn {
  padding: 6px 12px;
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 6px;
  color: var(--text-secondary);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.model-settings-btn:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
}

/* ========== 主布局 ========== */
.main-container {
  display: flex;
  height: calc(100vh - 48px);
  overflow: hidden;
}

/* ========== 左侧角色信息栏（固定） ========== */
.left-sidebar {
  width: 320px;
  background: var(--bg-secondary);
  border-right: 1px solid var(--border-color);
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  transition: width 0.3s ease;
  position: relative;
}

.left-sidebar.collapsed {
  width: 48px;
}

.sidebar-toggle {
  position: absolute;
  right: -12px;
  top: 50%;
  transform: translateY(-50%);
  width: 24px;
  height: 48px;
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 0 6px 6px 0;
  color: var(--text-secondary);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 100;
  transition: all 0.2s;
  font-size: 12px;
}

.sidebar-toggle:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
}

.left-sidebar.collapsed .sidebar-toggle {
  transform: translateY(-50%) rotate(180deg);
}

.sidebar-content {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
}

.sidebar-header {
  padding: 16px;
  border-bottom: 1px solid var(--border-color);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.sidebar-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.left-sidebar.collapsed .sidebar-header {
  padding: 16px 12px;
}

.left-sidebar.collapsed .sidebar-title {
  display: none;
}

.left-sidebar.collapsed .sidebar-content {
  display: none;
}

/* 角色基本信息 */
.character-basic {
  padding: 16px;
  text-align: center;
  border-bottom: 1px solid var(--border-color);
}

/* NPC头部样式 */
.character-header {
  padding: 20px 16px;
  text-align: center;
  border-bottom: 1px solid var(--border-color);
  background: linear-gradient(180deg, rgba(163, 113, 247, 0.08), transparent);
}

.character-header .character-avatar-large {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  margin: 0 auto 12px;
  background: linear-gradient(135deg, var(--accent-purple), var(--accent-pink));
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32px;
  border: 3px solid var(--border-color);
  box-shadow: 0 4px 20px rgba(163, 113, 247, 0.3);
}

.character-header .character-name {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 10px;
}

.character-header .character-tags {
  display: flex;
  justify-content: center;
  gap: 6px;
  flex-wrap: wrap;
}

/* 分隔线 */
.divider {
  height: 1px;
  background: var(--border-color);
  margin: 0 16px;
}

/* DM头像 */
.dm-avatar {
  background: linear-gradient(135deg, #d29922, #e3b341) !important;
  font-size: 24px !important;
}

/* 经验条区域 */
.xp-section {
  padding: 16px;
}

.xp-header {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--text-secondary);
  margin-bottom: 8px;
}

.xp-bar-large {
  height: 8px;
  background: var(--bg-tertiary);
  border-radius: 4px;
  overflow: hidden;
}

.xp-fill-large {
  height: 100%;
  background: linear-gradient(90deg, var(--accent-blue), var(--accent-purple));
  border-radius: 4px;
  transition: width 0.3s ease;
  flex-wrap: wrap;
}

/* HP条区域 */
.hp-section {
  padding: 0 16px 16px;
}

.hp-header {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--text-secondary);
  margin-bottom: 8px;
}

.hp-header .hp-low {
  color: #ef4444;
  font-weight: bold;
}

.hp-header .hp-medium {
  color: #f59e0b;
  font-weight: bold;
}

.hp-bar-large {
  height: 8px;
  background: var(--bg-tertiary);
  border-radius: 4px;
  overflow: hidden;
}

.hp-fill-large {
  height: 100%;
  border-radius: 4px;
  transition: width 0.3s ease;
}

.hp-fill-large.hp-high {
  background: linear-gradient(90deg, #22c55e, #4ade80);
}

.hp-fill-large.hp-medium {
  background: linear-gradient(90deg, #f59e0b, #fbbf24);
}

.hp-fill-large.hp-critical {
  background: linear-gradient(90deg, #ef4444, #f87171);
  animation: hp-pulse 1.5s ease-in-out infinite;
}

@keyframes hp-pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.7; }
}

.npc-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  border-bottom: 1px solid var(--border-color);
  background: linear-gradient(135deg, rgba(163, 113, 247, 0.05), rgba(247, 113, 177, 0.05));
}

.npc-avatar-large {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  flex-shrink: 0;
  background: linear-gradient(135deg, var(--accent-purple), var(--accent-pink));
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  border: 2px solid var(--border-color);
  box-shadow: 0 4px 15px rgba(163, 113, 247, 0.3);
}

.npc-title {
  flex: 1;
  min-width: 0;
}

.npc-name {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 6px;
}

.npc-tags {
  display: flex;
  gap: 4px;
  flex-wrap: wrap;
}

.character-avatar-large {
  width: 100px;
  height: 100px;
  border-radius: 50%;
  margin: 0 auto 12px;
  background: linear-gradient(135deg, var(--accent-purple), var(--accent-pink));
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 36px;
  border: 3px solid var(--border-color);
  box-shadow: 0 4px 20px rgba(163, 113, 247, 0.3);
}

.character-name {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 8px;
}

.character-tags {
  display: flex;
  justify-content: center;
  gap: 6px;
  flex-wrap: wrap;
}

.tag {
  padding: 4px 10px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.tag.type-dm { background: rgba(210, 153, 34, 0.2); color: var(--dm-color); }
.tag.type-player { background: rgba(88, 166, 255, 0.2); color: var(--player-color); }
.tag.type-partner { background: rgba(63, 185, 80, 0.2); color: var(--partner-color); }
.tag.type-lover { background: rgba(219, 97, 162, 0.2); color: var(--lover-color); }
.tag.type-enemy { background: rgba(248, 81, 73, 0.2); color: var(--enemy-color); }
.tag.race { background: var(--bg-tertiary); color: var(--text-secondary); }
.tag.class { background: var(--bg-tertiary); color: var(--text-secondary); }
.tag.level { background: rgba(118, 227, 234, 0.2); color: var(--accent-cyan); }

/* 主角信息栏 */
.protagonist-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: linear-gradient(135deg, rgba(88, 166, 255, 0.1), rgba(163, 113, 247, 0.1));
  border-bottom: 1px solid var(--border-color);
  cursor: pointer;
  transition: background 0.2s;
}

.protagonist-bar:hover {
  background: linear-gradient(135deg, rgba(88, 166, 255, 0.2), rgba(163, 113, 247, 0.2));
}

.protagonist-avatar {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--accent-blue), var(--accent-purple));
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  font-weight: 600;
  flex-shrink: 0;
}

.protagonist-info {
  flex: 1;
  min-width: 0;
}

.protagonist-name {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 2px;
}

.protagonist-meta {
  font-size: 11px;
  color: var(--text-muted);
  margin-bottom: 6px;
}

.protagonist-xp {
  display: flex;
  align-items: center;
  gap: 8px;
}

.xp-bar {
  flex: 1;
  height: 4px;
  background: var(--bg-tertiary);
  border-radius: 2px;
  overflow: hidden;
}

.xp-fill {
  height: 100%;
  background: linear-gradient(90deg, var(--accent-blue), var(--accent-purple));
  border-radius: 2px;
  transition: width 0.3s ease;
}

.xp-text {
  font-size: 10px;
  color: var(--text-muted);
  white-space: nowrap;
}

/* 关系状态 */
.relation-section {
  padding: 16px;
  border-bottom: 1px solid var(--border-color);
}

.relation-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.relation-label {
  font-size: 13px;
  color: var(--text-secondary);
}

.relation-value {
  font-size: 14px;
  font-weight: 600;
}

.relation-value.friend { color: var(--partner-color); }
.relation-value.lover { color: var(--lover-color); }
.relation-value.enemy { color: var(--enemy-color); }

/* 恋人状态 */
.lover-status {
  background: rgba(219, 97, 162, 0.1);
  border: 1px solid rgba(219, 97, 162, 0.3);
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 12px;
}

.lover-level {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.lover-level-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--lover-color);
}

.lover-status-tag {
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  background: rgba(219, 97, 162, 0.2);
  color: var(--lover-color);
}

.lover-stats {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: var(--text-secondary);
}

.impression-detail {
  font-size: 11px;
  color: var(--text-secondary);
  margin-top: 4px;
}

/* 亲密度/信任度 */
.mini-progress {
  margin-bottom: 10px;
}

.mini-progress-header {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  margin-bottom: 4px;
}

.mini-progress-bar {
  height: 4px;
  background: var(--bg-tertiary);
  border-radius: 2px;
  overflow: hidden;
}

.mini-progress-fill {
  height: 100%;
  border-radius: 2px;
  transition: width 0.3s ease;
}

.mini-progress-fill.intimacy { background: var(--accent-pink); }
.mini-progress-fill.trust { background: var(--accent-green); }

/* 印象值条 */
.impression-bar {
  margin-bottom: 12px;
}

.impression-header {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  margin-bottom: 4px;
}

.impression-progress {
  height: 6px;
  background: var(--bg-tertiary);
  border-radius: 3px;
  overflow: hidden;
}

.impression-fill {
  height: 100%;
  border-radius: 3px;
  transition: width 0.3s ease;
}

.impression-fill.high { background: linear-gradient(90deg, var(--accent-pink), var(--accent-purple)); }
.impression-fill.medium { background: linear-gradient(90deg, var(--accent-green), var(--accent-cyan)); }
.impression-fill.low { background: linear-gradient(90deg, var(--accent-blue), var(--accent-cyan)); }
.impression-fill.negative { background: linear-gradient(90deg, var(--accent-red), var(--accent-orange)); }

.impression-high { color: var(--accent-pink); }
.impression-medium { color: var(--accent-green); }
.impression-low { color: var(--accent-blue); }
.impression-negative { color: var(--accent-red); }

.lover-status-tag.forced { background: rgba(248, 81, 73, 0.2); color: var(--accent-red); }
.lover-status-tag.anxious { background: rgba(211, 153, 34, 0.2); color: var(--accent-orange); }
.lover-status-tag.fearful { background: rgba(139, 148, 158, 0.2); color: var(--text-muted); }

/* Tab 导航 - 固定在内容上方 */
.tab-nav {
  display: flex;
  border-bottom: 1px solid var(--border-color);
  overflow-x: auto;
  background: var(--bg-secondary);
  flex-shrink: 0;
}

.tab-btn {
  flex: 1;
  padding: 12px 8px;
  background: transparent;
  border: none;
  color: var(--text-secondary);
  font-size: 12px;
  cursor: pointer;
  white-space: nowrap;
  transition: all 0.2s;
  border-bottom: 2px solid transparent;
  margin-bottom: -1px;
}

.tab-btn:hover {
  color: var(--text-primary);
  background: var(--bg-hover);
}

.tab-btn.active {
  color: var(--accent-blue);
  border-bottom-color: var(--accent-blue);
}

/* Tab 内容区域 - 可滚动 */
.tab-content {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
}

/* Tab 内容 */
.tab-content {
  padding: 16px;
}

.tab-panel {
  display: none;
}

.tab-panel.active {
  display: block;
}

/* 属性网格 */
/* 基础信息分类 */
.basic-category {
  border: 1px solid var(--border-color);
  border-radius: 8px;
  overflow: hidden;
  margin-bottom: 12px;
}

.basic-category-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  background: var(--bg-tertiary);
  cursor: pointer;
  user-select: none;
}

.basic-category-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.basic-category-toggle {
  font-size: 12px;
  color: var(--text-muted);
}

.basic-category-content {
  padding: 12px;
}

.basic-category.collapsed .basic-category-content {
  display: none;
}

/* 属性Tab分类 */
.attr-section {
  border: 1px solid var(--border-color);
  border-radius: 8px;
  overflow: hidden;
  margin-bottom: 12px;
}

.attr-section-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 10px 12px;
  background: var(--bg-tertiary);
}

.attr-section-content {
  padding: 12px;
}

.attr-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin-bottom: 16px;
}

.attr-box {
  background: var(--bg-tertiary);
  border-radius: 6px;
  padding: 10px;
  text-align: center;
}

.attr-name {
  font-size: 11px;
  color: var(--text-muted);
  text-transform: uppercase;
  margin-bottom: 4px;
}

.attr-value {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
}

.attr-mod {
  font-size: 12px;
  color: var(--accent-cyan);
}

/* 战斗属性 */
.combat-stats {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
  margin-bottom: 16px;
}

.combat-item {
  background: var(--bg-tertiary);
  border-radius: 6px;
  padding: 10px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.combat-label {
  font-size: 12px;
  color: var(--text-secondary);
}

.combat-value {
  font-size: 14px;
  font-weight: 600;
  color: var(--accent-blue);
}

/* 熟练项样式 */
.proficiency-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.proficiency-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  background: var(--bg-tertiary);
  border-radius: 6px;
}

.proficiency-name {
  font-size: 13px;
  color: var(--text-primary);
  flex: 1;
}

.proficiency-attr {
  font-size: 11px;
  color: var(--text-muted);
}

.proficiency-mod {
  font-size: 14px;
  font-weight: 600;
  color: var(--accent-cyan);
  min-width: 30px;
  text-align: center;
}

.proficiency-badge {
  font-size: 10px;
  padding: 2px 6px;
  background: var(--accent-green);
  color: white;
  border-radius: 4px;
}

.proficiency-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.proficiency-tag {
  font-size: 12px;
  padding: 6px 12px;
  background: var(--bg-tertiary);
  border-radius: 6px;
  color: var(--text-secondary);
}

.empty-state-small {
  font-size: 12px;
  color: var(--text-muted);
  font-style: italic;
}

/* 装备列表 */
/* 装备分类 */
.equipment-sections {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.equip-category {
  border: 1px solid var(--border-color);
  border-radius: 8px;
  overflow: hidden;
}

.equip-category-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  background: var(--bg-tertiary);
  cursor: pointer;
  user-select: none;
}

.equip-category-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.equip-category-toggle {
  font-size: 12px;
  color: var(--text-muted);
}

.equip-category-content {
  padding: 12px;
}

.equip-category.collapsed .equip-category-content {
  display: none;
}

.equip-divider {
  height: 1px;
  background: var(--border-color);
  margin: 4px 0;
}

.equipment-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.equip-slot {
  background: var(--bg-tertiary);
  border-radius: 6px;
  padding: 10px;
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  transition: background 0.2s;
}

.equip-slot:hover {
  background: var(--bg-hover);
}

.equip-icon {
  width: 32px;
  height: 32px;
  background: var(--bg-primary);
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
}

.equip-info {
  flex: 1;
}

.equip-name {
  font-size: 13px;
  font-weight: 500;
}

.equip-name.empty-slot {
  color: var(--text-muted);
  font-style: italic;
}

.equip-type {
  font-size: 10px;
  color: var(--accent-cyan);
  margin-top: 2px;
}

.equip-desc {
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 4px;
  line-height: 1.4;
}

/* 背包 */
.inventory-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
}

.inv-item {
  aspect-ratio: 1;
  background: var(--bg-tertiary);
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  font-size: 11px;
  cursor: pointer;
  transition: all 0.2s;
}

.inv-item:hover {
  background: var(--bg-hover);
  transform: translateY(-2px);
}

.inv-item-icon {
  font-size: 20px;
}

.inv-item-count {
  color: var(--accent-cyan);
  font-weight: 600;
}

.inv-item-name {
  text-align: center;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 背景故事 */
.story-section {
  margin-bottom: 16px;
}

.story-section-title {
  font-size: 12px;
  color: var(--text-muted);
  margin-bottom: 8px;
  font-weight: 500;
}

.backstory-text {
  font-size: 13px;
  line-height: 1.8;
  color: var(--text-secondary);
  white-space: pre-line;
  text-align: justify;
}

/* 背景Tab分类 */
.story-category {
  border: 1px solid var(--border-color);
  border-radius: 8px;
  overflow: hidden;
  margin-bottom: 12px;
}

.story-category-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  background: var(--bg-tertiary);
  cursor: pointer;
  user-select: none;
}

.story-category-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.story-category-toggle {
  font-size: 12px;
  color: var(--text-muted);
}

.story-category-content {
  padding: 12px;
}

.story-category.collapsed .story-category-content {
  display: none;
}

/* 基础信息 - 新格式 */
.basic-info-section {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.basic-info-row {
  display: flex;
  align-items: center;
  gap: 16px;
}

.basic-info-label {
  width: 48px;
  font-size: 14px;
  color: var(--text-muted);
  flex-shrink: 0;
}

.basic-info-value {
  flex: 1;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.basic-info-block {
  margin-top: 20px;
}

.basic-info-title {
  font-size: 14px;
  color: var(--text-muted);
  margin-bottom: 10px;
  font-weight: normal;
}

.basic-info-text {
  font-size: 14px;
  line-height: 1.7;
  color: var(--text-secondary);
}

/* 外貌描述 - 旧样式保留兼容 */
.appearance-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.appearance-item {
  display: flex;
  gap: 12px;
}

.appearance-label {
  width: 60px;
  font-size: 12px;
  color: var(--text-muted);
  flex-shrink: 0;
}

.appearance-value {
  flex: 1;
  font-size: 13px;
  color: var(--text-primary);
}

/* 性格设定 */
.personality-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 12px;
}

.personality-tag {
  padding: 4px 10px;
  background: var(--bg-tertiary);
  border-radius: 4px;
  font-size: 12px;
  color: var(--text-secondary);
}

/* 高级属性 */
.advanced-section {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.advanced-group {
  background: var(--bg-tertiary);
  border-radius: 8px;
  padding: 12px;
}

.advanced-group-title {
  font-size: 12px;
  color: var(--text-muted);
  margin-bottom: 8px;
  text-transform: uppercase;
}

.advanced-item {
  display: flex;
  justify-content: space-between;
  padding: 6px 0;
  border-bottom: 1px solid var(--border-color);
}

.advanced-item:last-child {
  border-bottom: none;
}

.advanced-label {
  font-size: 12px;
  color: var(--text-secondary);
}

.advanced-value {
  font-size: 12px;
  color: var(--text-primary);
}

/* 法术 */
/* 法术分类 */
.spell-sections {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.spell-category {
  border: 1px solid var(--border-color);
  border-radius: 8px;
  overflow: hidden;
}

.spell-category-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  background: var(--bg-tertiary);
  cursor: pointer;
  user-select: none;
}

.spell-category-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.spell-category-toggle {
  font-size: 12px;
  color: var(--text-muted);
}

.spell-category-content {
  padding: 12px;
}

.spell-category.collapsed .spell-category-content {
  display: none;
}

/* 法术位按等级显示 */
.spell-slots-by-level {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.spell-slot-level-group {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px;
  background: var(--bg-primary);
  border-radius: 6px;
}

.spell-slot-level-header {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary);
  width: 70px;
  flex-shrink: 0;
}

.spell-slot-circles {
  display: flex;
  gap: 6px;
  flex: 1;
}

.spell-slot-circle {
  width: 16px;
  height: 16px;
  border-radius: 50%;
  background: var(--accent-cyan);
  border: 2px solid var(--accent-cyan);
}

.spell-slot-circle.used {
  background: transparent;
  border-color: var(--text-muted);
}

.spell-slot-count {
  font-size: 12px;
  font-weight: 600;
  color: var(--accent-cyan);
  width: 40px;
  text-align: right;
}

/* 已知法术按等级分组 */
.spell-level-group {
  margin-bottom: 12px;
}

.spell-level-header {
  font-size: 11px;
  font-weight: 600;
  color: var(--text-muted);
  padding: 4px 8px;
  background: var(--bg-tertiary);
  border-radius: 4px;
  margin-bottom: 6px;
}

.spell-slots-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}

.spell-slot-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 8px;
  background: var(--bg-primary);
  border-radius: 6px;
}

.spell-slot-level {
  font-size: 10px;
  color: var(--text-muted);
  margin-bottom: 2px;
}

.spell-slot-value {
  font-size: 16px;
  font-weight: 600;
  color: var(--accent-cyan);
}

.spell-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.spell-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px;
  background: var(--bg-primary);
  border-radius: 6px;
  cursor: pointer;
  transition: background 0.2s;
}

.spell-item:hover {
  background: var(--bg-hover);
}

.spell-level {
  font-size: 10px;
  color: var(--text-muted);
  background: var(--bg-tertiary);
  padding: 2px 6px;
  border-radius: 4px;
}

.spell-name {
  font-size: 13px;
  color: var(--text-primary);
}

/* 职业/种族特性列表 */
.feature-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.feature-item {
  padding: 8px 12px;
  background: var(--bg-primary);
  border-radius: 6px;
  border-left: 3px solid var(--accent-purple);
}

.feature-name {
  font-size: 12px;
  color: var(--text-primary);
  line-height: 1.5;
}

.empty-state {
  text-align: center;
  color: var(--text-muted);
  padding: 24px;
  font-size: 13px;
}

/* 爱技巧 */
.love-section {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.love-group {
  background: var(--bg-tertiary);
  border-radius: 8px;
  padding: 12px;
}

.love-group-title {
  font-size: 12px;
  color: var(--accent-pink);
  margin-bottom: 10px;
  font-weight: 600;
}

.love-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

.love-grid.sensitivity {
  grid-template-columns: repeat(2, 1fr);
}

.love-grid.fluid {
  grid-template-columns: repeat(2, 1fr);
}

.love-grid.status {
  grid-template-columns: repeat(2, 1fr);
}

.love-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.love-label {
  font-size: 11px;
  color: var(--text-secondary);
  width: 50px;
  flex-shrink: 0;
}

.love-bar {
  flex: 1;
  height: 6px;
  background: var(--bg-primary);
  border-radius: 3px;
  overflow: hidden;
}

.love-fill {
  height: 100%;
  border-radius: 3px;
  transition: width 0.3s ease;
}

.love-fill.purity { background: linear-gradient(90deg, #ff9ecd, var(--accent-pink)); }
.love-fill.awareness { background: linear-gradient(90deg, var(--accent-purple), var(--accent-pink)); }
.love-fill.willpower { background: linear-gradient(90deg, var(--accent-blue), var(--accent-cyan)); }
.love-fill.lewdness { background: linear-gradient(90deg, var(--accent-red), var(--accent-pink)); }
.love-fill.exhibitionism { background: linear-gradient(90deg, var(--accent-orange), var(--accent-yellow)); }
.love-fill.xenophilia { background: linear-gradient(90deg, var(--accent-green), var(--accent-cyan)); }
.love-fill.sensitivity { background: linear-gradient(90deg, var(--accent-pink), var(--accent-purple)); }
.love-fill.pain { background: linear-gradient(90deg, var(--accent-red), #ff6b6b); }
.love-fill.fatigue { background: linear-gradient(90deg, var(--accent-orange), var(--accent-yellow)); }
.love-fill.stress { background: linear-gradient(90deg, #9b59b6, var(--accent-purple)); }
.love-fill.sobriety { background: linear-gradient(90deg, var(--accent-blue), var(--accent-cyan)); }
.love-fill.hunger { background: linear-gradient(90deg, #e67e22, var(--accent-orange)); }
.love-fill.thirst { background: linear-gradient(90deg, #3498db, var(--accent-blue)); }

.love-value {
  font-size: 11px;
  color: var(--text-primary);
  width: 32px;
  text-align: right;
}

/* 技能等级 */
.skill-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.skill-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background: var(--bg-primary);
  border-radius: 6px;
}

.skill-label {
  font-size: 12px;
  color: var(--text-secondary);
}

.skill-rank {
  font-size: 14px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 4px;
}

.skill-rank.rank-s { background: linear-gradient(135deg, #ffd700, #ffaa00); color: #000; }
.skill-rank.rank-a { background: linear-gradient(135deg, #ff6b9d, #c44569); color: #fff; }
.skill-rank.rank-b { background: linear-gradient(135deg, #4ecdc4, #44a3aa); color: #fff; }
.skill-rank.rank-c { background: linear-gradient(135deg, #95e1d3, #6ab04c); color: #000; }
.skill-rank.rank-d { background: linear-gradient(135deg, #dfe6e9, #b2bec3); color: #000; }
.skill-rank.rank-f { background: var(--bg-tertiary); color: var(--text-muted); }

/* ========== 中间主内容区 ========== */
.main-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: var(--bg-primary);
  min-width: 0;
}

/* 游戏时间显示 */
.game-time-bar {
  padding: 8px 16px;
  background: var(--bg-secondary);
  border-bottom: 1px solid var(--border-color);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  font-size: 13px;
  transition: background 0.5s ease;
}

/* 时间段氛围光效 */
.game-time-bar.dawn {
  background: linear-gradient(90deg, #1a1a2e 0%, #2d1f3d 50%, #1a1a2e 100%);
  border-bottom-color: #8b5a9e;
}
.game-time-bar.morning {
  background: linear-gradient(90deg, #1a2a3a 0%, #2a4a5a 50%, #1a2a3a 100%);
  border-bottom-color: #4a8fb4;
}
.game-time-bar.noon {
  background: linear-gradient(90deg, #2a3a4a 0%, #3a5a7a 50%, #2a3a4a 100%);
  border-bottom-color: #7ab4e0;
}
.game-time-bar.afternoon {
  background: linear-gradient(90deg, #2a2a3a 0%, #4a3a4a 50%, #2a2a3a 100%);
  border-bottom-color: #b47a8a;
}
.game-time-bar.evening {
  background: linear-gradient(90deg, #2a1a2a 0%, #4a2a3a 50%, #2a1a2a 100%);
  border-bottom-color: #c46a5a;
}
.game-time-bar.night {
  background: linear-gradient(90deg, #0a0a1a 0%, #1a1a2a 50%, #0a0a1a 100%);
  border-bottom-color: #4a4a6a;
}
.game-time-bar.midnight {
  background: linear-gradient(90deg, #050510 0%, #0a0a15 50%, #050510 100%);
  border-bottom-color: #2a2a4a;
}

.time-display {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--text-secondary);
}

.time-value {
  color: var(--accent-cyan);
  font-weight: 600;
  font-family: monospace;
}

.time-period {
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  transition: all 0.3s ease;
}
.game-time-bar.dawn .time-period { background: rgba(139, 90, 158, 0.2); color: #c9a0dc; }
.game-time-bar.morning .time-period { background: rgba(74, 143, 180, 0.2); color: #7ac4e8; }
.game-time-bar.noon .time-period { background: rgba(122, 180, 224, 0.2); color: #a4d4f0; }
.game-time-bar.afternoon .time-period { background: rgba(180, 122, 138, 0.2); color: #e8a0b0; }
.game-time-bar.evening .time-period { background: rgba(196, 106, 90, 0.2); color: #f0a890; }
.game-time-bar.night .time-period { background: rgba(74, 74, 106, 0.2); color: #9090c4; }
.game-time-bar.midnight .time-period { background: rgba(42, 42, 74, 0.2); color: #6a6a9a; }

.weather-display {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--text-muted);
  font-size: 12px;
}

.time-passed-badge {
  padding: 2px 8px;
  background: rgba(255, 180, 0, 0.2);
  border: 1px solid rgba(255, 180, 0, 0.4);
  border-radius: 4px;
  font-size: 11px;
  color: #ffb400;
  animation: time-badge-pulse 0.5s ease-out;
}

@keyframes time-badge-pulse {
  0% { transform: scale(0.8); opacity: 0; }
  50% { transform: scale(1.1); }
  100% { transform: scale(1); opacity: 1; }
}

/* 对话区域 */
.chat-area {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* 消息气泡 */
.message {
  display: flex;
  gap: 12px;
  max-width: 85%;
}

.message.player,
.message.protagonist {
  align-self: flex-end !important;
  flex-direction: row !important;
}

/* 主角内容区（名字时间在上，气泡在下） */
.message.player .message-content-right,
.message.protagonist .message-content-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
}

.message.player .message-content-right .message-header,
.message.protagonist .message-content-right .message-header {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 6px;
}

/* NPC/恋人消息：都在左边 */
.message.npc-message:not(.player):not(.protagonist) {
  align-self: flex-start;
  flex-direction: row;
}

/* 主角消息气泡样式 */
.message.user .message-bubble,
.message.player .message-bubble,
.message.protagonist .message-bubble {
  background: rgba(59, 130, 246, 0.1);
  border: 1px solid rgba(59, 130, 246, 0.3);
  color: #fff;
  border-top-right-radius: 4px;
}

.message-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 600;
  overflow: hidden;
}

.message-avatar .avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.message-avatar.dm {
  background: rgba(210, 153, 34, 0.2);
  color: var(--dm-color);
  border: 2px solid var(--dm-color);
}

.message-avatar.player {
  background: rgba(88, 166, 255, 0.2);
  color: var(--player-color);
  border: 2px solid var(--player-color);
}

.message-avatar.partner {
  background: rgba(63, 185, 80, 0.2);
  color: var(--partner-color);
  border: 2px solid var(--partner-color);
}

.message-avatar.lover {
  background: rgba(219, 97, 162, 0.2);
  color: var(--lover-color);
  border: 2px solid var(--lover-color);
}

.message-content {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.message-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}

.message-sender {
  font-weight: 600;
}

.message-sender.dm { color: var(--dm-color); }
.message-sender.player { color: var(--player-color); }
.message-sender.partner { color: var(--partner-color); }
.message-sender.lover { color: var(--lover-color); }

.message-avatar,
.message-sender {
  cursor: pointer;
  transition: opacity 0.2s;
}

.message-avatar:hover,
.message-sender:hover {
  opacity: 0.8;
}

.message-time {
  color: var(--text-muted);
  font-size: 11px;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.6;
}

.message.dm .message-bubble {
  background: rgba(210, 153, 34, 0.1);
  border: 1px solid rgba(210, 153, 34, 0.3);
  border-top-left-radius: 4px;
}

/* 主角消息使用透明气泡样式（已在上面定义） */

.message.partner .message-bubble {
  background: rgba(63, 185, 80, 0.1);
  border: 1px solid rgba(63, 185, 80, 0.3);
  border-top-left-radius: 4px;
}

.message.lover .message-bubble {
  background: rgba(219, 97, 162, 0.1);
  border: 1px solid rgba(219, 97, 162, 0.3);
  border-top-left-radius: 4px;
}

/* 骰子结果 */
.dice-roll {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 8px 16px;
  background: var(--bg-tertiary);
  border-radius: 20px;
  font-size: 13px;
  color: var(--text-secondary);
  align-self: center;
}

.dice-icon {
  font-size: 16px;
}

.dice-result {
  font-weight: 600;
  color: var(--accent-cyan);
}

.dice-detail {
  color: var(--text-muted);
  font-size: 12px;
}

/* 战斗回合信息条容器 */
.combat-turn-wrapper {
  background: linear-gradient(90deg, var(--bg-tertiary) 0%, var(--bg-secondary) 100%);
  border-top: 1px solid var(--border-color);
  border-bottom: 1px solid var(--border-color);
  transition: all 0.3s ease;
}

.combat-turn-wrapper.collapsed {
  min-height: 28px;
}

/* 折叠状态 - 简洁显示 */
.combat-turn-collapsed {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 4px 16px;
  cursor: pointer;
  transition: all 0.2s;
}

.combat-turn-collapsed:hover {
  background: var(--bg-tertiary);
}

.collapsed-text {
  font-size: 12px;
  color: var(--text-primary);
  font-weight: 500;
}

.collapsed-hint {
  font-size: 10px;
  color: var(--text-muted);
}

/* 展开状态 */
.combat-turn-expanded {
  padding: 2px 8px;
  height: 32px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.turn-header {
  display: flex;
  align-items: center;
  justify-content: flex-end;
}

/* 回合信息 - 简化版 */
.turn-round-simple {
  display: flex;
  align-items: center;
  padding: 2px 8px;
  background: linear-gradient(135deg, #ff6b6b 0%, #ee5a5a 100%);
  border-radius: 12px;
  height: 22px;
  flex-shrink: 0;
}

.turn-round-text {
  font-size: 11px;
  color: white;
  font-weight: 600;
  white-space: nowrap;
}

.turn-info {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.turn-label {
  font-size: 11px;
  color: var(--text-muted);
}

.turn-round {
  font-size: 14px;
  font-weight: 700;
  color: var(--accent-orange);
}

.turn-toggle-btn {
  width: 24px;
  height: 24px;
  border-radius: 4px;
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  color: var(--text-muted);
  font-size: 10px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.turn-toggle-btn:hover {
  background: var(--accent-orange);
  color: white;
}

/* 滑动区域 */
.turn-order-scroll {
  overflow-x: auto;
  padding-bottom: 0;
  flex: 1;
  min-width: 0;
}

/* 自定义滑动条样式 */
.turn-order-scroll::-webkit-scrollbar {
  height: 6px;
}

.turn-order-scroll::-webkit-scrollbar-track {
  background: var(--bg-tertiary);
  border-radius: 3px;
}

.turn-order-scroll::-webkit-scrollbar-thumb {
  background: var(--border-color);
  border-radius: 3px;
}

.turn-order-scroll::-webkit-scrollbar-thumb:hover {
  background: var(--text-muted);
}

.turn-order {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0;
}

/* 横版长方形角色卡片 */
.turn-unit {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px 4px 6px;
  border-radius: 20px;
  background: var(--bg-secondary);
  border: 2px solid transparent;
  transition: all 0.2s;
  min-width: fit-content;
  height: 28px;
  cursor: pointer;
}

.turn-unit:hover {
  transform: translateY(-1px);
}

/* 角色颜色标识 */
.turn-unit.protagonist { border-color: var(--accent-blue); }
.turn-unit.protagonist .turn-avatar { background: var(--accent-blue); color: white; }

.turn-unit.dm { border-color: var(--accent-purple); }
.turn-unit.dm .turn-avatar { background: var(--accent-purple); color: white; }

.turn-unit.partner { border-color: var(--accent-green); }
.turn-unit.partner .turn-avatar { background: var(--accent-green); color: white; }

.turn-unit.lover { border-color: #ff6b9d; }
.turn-unit.lover .turn-avatar { background: #ff6b9d; color: white; }

.turn-unit.enemy { border-color: var(--accent-red); }
.turn-unit.enemy .turn-avatar { background: var(--accent-red); color: white; }

.turn-unit.npc { border-color: var(--text-muted); }
.turn-unit.npc .turn-avatar { background: var(--text-muted); color: white; }

.turn-unit.current {
  box-shadow: 0 0 10px rgba(255, 255, 255, 0.2);
  transform: scale(1.02);
}

.turn-unit.acted {
  opacity: 0.4;
}

.turn-avatar {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  font-weight: 600;
  flex-shrink: 0;
}

.turn-name {
  font-size: 11px;
  color: var(--text-primary);
  white-space: nowrap;
}

.turn-unit.current .turn-name {
  font-weight: 600;
}

.turn-status {
  font-size: 8px;
  padding: 1px 5px;
  background: var(--accent-green);
  color: white;
  border-radius: 8px;
  font-weight: 600;
  white-space: nowrap;
}

.turn-status.acted {
  background: var(--text-muted);
}

/* 输入区域 */
.input-area {
  padding: 16px;
  border-top: 1px solid var(--border-color);
  background: var(--bg-secondary);
}

.input-toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
}

.toolbar-btn {
  padding: 6px 10px;
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 6px;
  color: var(--text-secondary);
  font-size: 12px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
  transition: all 0.2s;
}

.toolbar-btn:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
}

.input-box {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.input-row {
  display: flex;
  flex-direction: row;
  gap: 8px;
  align-items: flex-end;
}

.input-field {
  flex: 1;
  padding: 12px 16px;
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 8px;
  color: var(--text-primary);
  font-size: 14px;
  resize: none;
  min-height: 48px;
  max-height: 120px;
  font-family: inherit;
  transition: opacity 0.2s;
}

.input-field:focus {
  outline: none;
  border-color: var(--accent-blue);
}

.input-field::placeholder {
  color: var(--text-muted);
}

.input-field:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 流式状态显示 */
.stream-status {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
  background: rgba(118, 227, 234, 0.1);
  border: 1px solid rgba(118, 227, 234, 0.3);
  border-radius: 6px;
  font-size: 12px;
}

.stream-dot {
  width: 8px;
  height: 8px;
  background: var(--accent-cyan);
  border-radius: 50%;
  animation: stream-pulse 1s infinite;
}

@keyframes stream-pulse {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.5; transform: scale(0.8); }
}

.stream-label {
  color: var(--accent-cyan);
  font-weight: 500;
}

.stream-chars {
  color: var(--text-muted);
  margin-left: auto;
}

.stream-time {
  color: var(--text-muted);
}

.stop-stream-btn {
  background: rgba(255, 100, 100, 0.2);
  border: 1px solid rgba(255, 100, 100, 0.4);
  color: #ff8080;
  padding: 2px 8px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 10px;
  transition: all 0.2s;
}

.stop-stream-btn:hover {
  background: rgba(255, 100, 100, 0.3);
}

/* 打字指示器 */
.typing-indicator {
  display: flex;
  gap: 4px;
  padding: 8px 12px;
  margin-top: 4px;
}

.typing-dot {
  width: 6px;
  height: 6px;
  background: var(--text-muted);
  border-radius: 50%;
  animation: typing-bounce 1.4s infinite;
}

.typing-dot:nth-child(2) { animation-delay: 0.2s; }
.typing-dot:nth-child(3) { animation-delay: 0.4s; }

@keyframes typing-bounce {
  0%, 60%, 100% { transform: translateY(0); opacity: 0.4; }
  30% { transform: translateY(-4px); opacity: 1; }
}

.send-btn {
  width: 48px;
  height: 48px;
  background: var(--accent-blue);
  border: none;
  border-radius: 8px;
  color: #fff;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
  font-size: 16px;
}

.send-btn:hover {
  background: var(--accent-purple);
}

.send-btn:disabled {
  background: var(--bg-tertiary);
  color: var(--text-muted);
  cursor: not-allowed;
}

/* 快捷动作 */
.quick-actions {
  display: flex;
  gap: 8px;
  margin-top: 8px;
  flex-wrap: wrap;
}

.action-chip {
  padding: 4px 10px;
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  font-size: 12px;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.2s;
}

.action-chip:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
  border-color: var(--accent-blue);
}

/* ========== 右侧面板（状态效果）========== */
.right-panel {
  width: 280px;
  background: var(--bg-secondary);
  border-left: 1px solid var(--border-color);
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  transition: width 0.3s ease;
  position: relative;
}

.right-panel.collapsed {
  width: 48px;
}

.right-panel-toggle {
  position: absolute;
  left: -12px;
  top: 50%;
  transform: translateY(-50%);
  width: 24px;
  height: 48px;
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 6px 0 0 6px;
  color: var(--text-secondary);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 100;
  transition: all 0.2s;
  font-size: 12px;
}

.right-panel-toggle:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
}

.right-panel.collapsed .right-panel-toggle {
  transform: translateY(-50%) rotate(180deg);
}

.right-panel-content {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
}

.right-panel.collapsed .right-panel-content {
  display: none;
}

/* 可折叠面板 */
.collapsible-section {
  border-bottom: 1px solid var(--border-color);
}

.panel-header {
  padding: 12px 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  cursor: pointer;
  transition: background 0.2s;
}

.panel-header:hover {
  background: var(--bg-hover);
}

.panel-title {
  font-size: 13px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
}

.panel-toggle-icon {
  font-size: 12px;
  color: var(--text-muted);
  transition: transform 0.2s;
}

.collapsible-section.collapsed .panel-toggle-icon {
  transform: rotate(-90deg);
}

.panel-body {
  padding: 0 16px 16px;
  overflow: hidden;
  transition: max-height 0.3s ease, padding 0.3s ease;
}

.collapsible-section.collapsed .panel-body {
  max-height: 0;
  padding: 0 16px;
}

/* 状态效果 */
.condition-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.condition-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  background: var(--bg-tertiary);
  border-radius: 6px;
  border-left: 3px solid;
}

.condition-item.positive { border-left-color: var(--accent-green); }
.condition-item.negative { border-left-color: var(--accent-red); }
.condition-item.neutral { border-left-color: var(--accent-blue); }

.condition-icon {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
}

.condition-item.positive .condition-icon { background: rgba(63, 185, 80, 0.2); }
.condition-item.negative .condition-icon { background: rgba(248, 81, 73, 0.2); }
.condition-item.neutral .condition-icon { background: rgba(88, 166, 255, 0.2); }

.condition-info {
  flex: 1;
}

.condition-name {
  font-size: 12px;
  font-weight: 500;
}

.condition-duration {
  font-size: 11px;
  color: var(--text-muted);
}

/* 状态属性列表（从爱技能移动过来） */
.condition-section-title {
  font-size: 11px;
  color: var(--text-muted);
  margin: 12px 0 8px;
  padding-bottom: 4px;
  border-bottom: 1px solid var(--border-color);
}

.condition-section-title:first-child {
  margin-top: 0;
}

.status-attr-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.status-attr-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.status-attr-label {
  font-size: 11px;
  color: var(--text-secondary);
  width: 48px;
  flex-shrink: 0;
}

.status-attr-bar {
  flex: 1;
  height: 6px;
  background: var(--bg-tertiary);
  border-radius: 3px;
  overflow: hidden;
}

.status-attr-fill {
  height: 100%;
  border-radius: 3px;
  transition: width 0.3s ease;
}

.status-attr-fill.pain { background: linear-gradient(90deg, var(--accent-red), #ff6b6b); }
.status-attr-fill.fatigue { background: linear-gradient(90deg, var(--accent-orange), var(--accent-yellow)); }
.status-attr-fill.stress { background: linear-gradient(90deg, #9b59b6, var(--accent-purple)); }
.status-attr-fill.sobriety { background: linear-gradient(90deg, var(--accent-blue), var(--accent-cyan)); }
.status-attr-fill.hunger { background: linear-gradient(90deg, #e67e22, var(--accent-orange)); }
.status-attr-fill.thirst { background: linear-gradient(90deg, #3498db, var(--accent-blue)); }

.status-attr-value {
  font-size: 11px;
  color: var(--text-primary);
  width: 28px;
  text-align: right;
}

/* 战斗流程规则 */
.combat-rules {
  background: var(--bg-tertiary);
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 12px;
  border: 1px solid var(--border-color);
}

.combat-rules-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--accent-orange);
  margin-bottom: 8px;
  padding-bottom: 6px;
  border-bottom: 1px solid var(--border-color);
}

.combat-rules-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.combat-rule-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11px;
  color: var(--text-secondary);
  line-height: 1.4;
}

.rule-num {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  background: linear-gradient(135deg, var(--accent-orange), #e67e22);
  color: white;
  border-radius: 50%;
  font-size: 10px;
  font-weight: 700;
  flex-shrink: 0;
}

/* 战斗信息 */
.combat-info {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.combat-round {
  text-align: center;
  padding: 8px;
  background: var(--bg-tertiary);
  border-radius: 6px;
  font-size: 13px;
}

.combat-round-number {
  font-size: 18px;
  font-weight: 600;
  color: var(--accent-orange);
}

.initiative-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.initiative-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px;
  background: var(--bg-tertiary);
  border-radius: 6px;
  font-size: 12px;
}

.initiative-item.current {
  background: rgba(88, 166, 255, 0.1);
  border: 1px solid var(--accent-blue);
}

.initiative-score {
  width: 24px;
  text-align: center;
  font-weight: 600;
  color: var(--accent-cyan);
}

.initiative-name {
  flex: 1;
}

.initiative-hp {
  font-size: 11px;
  color: var(--text-muted);
}

/* 地图区域 */
.map-info {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.map-image-container {
  width: 100%;
  aspect-ratio: 16/9;
  background: var(--bg-tertiary);
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid var(--border-color);
}

.map-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.map-image-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  background: linear-gradient(135deg, var(--bg-tertiary) 0%, var(--bg-secondary) 100%);
}

.map-image-placeholder.empty {
  opacity: 0.6;
}

.map-image-placeholder .placeholder-icon {
  font-size: 32px;
  opacity: 0.5;
}

.map-image-placeholder .placeholder-text {
  font-size: 12px;
  color: var(--text-muted);
}

.map-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  text-align: center;
}

.map-description {
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.5;
  padding: 8px;
  background: var(--bg-tertiary);
  border-radius: 6px;
  border-left: 3px solid var(--accent-blue);
}

/* 旧地图缩略图样式（兼容） */
.map-thumbnail {
  aspect-ratio: 16/9;
  background: var(--bg-tertiary);
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--text-muted);
  font-size: 13px;
}

/* 物品详情 */
.item-detail {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.item-detail-header {
  display: flex;
  align-items: center;
  gap: 10px;
}

.item-detail-icon {
  font-size: 24px;
}

.item-detail-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.item-detail-type {
  font-size: 11px;
  color: var(--accent-cyan);
  background: rgba(118, 227, 234, 0.1);
  padding: 2px 8px;
  border-radius: 4px;
  display: inline-block;
}

.item-detail-desc {
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.6;
}

.item-detail-stats {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-top: 8px;
}

.item-stat {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  padding: 4px 8px;
  background: var(--bg-primary);
  border-radius: 4px;
}

.stat-label {
  color: var(--text-muted);
}

.stat-value {
  color: var(--accent-green);
  font-weight: 600;
}

/* 物品特殊能力 */
.item-detail-abilities {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--border-color);
}

.ability-title {
  font-size: 12px;
  color: var(--accent-yellow);
  margin-bottom: 6px;
}

.ability-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 4px;
}

.ability-desc {
  font-size: 11px;
  color: var(--text-secondary);
  line-height: 1.5;
}

/* 技能详情 */
.feature-detail {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.feature-detail-header {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.feature-detail-type {
  font-size: 11px;
  color: var(--accent-purple);
  background: rgba(139, 92, 246, 0.1);
  padding: 2px 8px;
  border-radius: 4px;
  display: inline-block;
  width: fit-content;
}

.feature-detail-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.feature-detail-source {
  font-size: 11px;
  color: var(--text-muted);
}

.feature-detail-desc {
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.6;
}

/* AI建议系统 */
.ai-suggestion-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ai-suggestion-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  background: var(--bg-primary);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid transparent;
}

.ai-suggestion-item:hover {
  background: var(--bg-hover);
  border-color: var(--accent-blue);
}

.ai-suggestion-icon {
  font-size: 20px;
}

.ai-suggestion-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.ai-suggestion-text {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
}

.ai-suggestion-desc {
  font-size: 11px;
  color: var(--text-muted);
}

/* 装备能力来源标签 */
.feature-source {
  font-size: 10px;
  color: var(--accent-cyan);
  background: rgba(118, 227, 234, 0.1);
  padding: 1px 6px;
  border-radius: 4px;
  margin-left: 8px;
}

/* 弹窗 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.7);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal-content {
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  width: 90%;
  max-width: 500px;
  max-height: 80vh;
  display: flex;
  flex-direction: column;
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid var(--border-color);
}

.modal-header h3 {
  font-size: 16px;
  font-weight: 600;
  margin: 0;
}

.modal-close {
  width: 32px;
  height: 32px;
  background: transparent;
  border: none;
  color: var(--text-muted);
  font-size: 20px;
  cursor: pointer;
  border-radius: 6px;
  transition: all 0.2s;
}

.modal-close:hover {
  background: var(--bg-tertiary);
  color: var(--text-primary);
}

.modal-body {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 20px;
  border-top: 1px solid var(--border-color);
}

.btn-secondary {
  padding: 8px 16px;
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  border-radius: 6px;
  color: var(--text-secondary);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-secondary:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
}

.btn-primary {
  padding: 8px 16px;
  background: var(--accent-blue);
  border: none;
  border-radius: 6px;
  color: #fff;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-primary:hover {
  background: var(--accent-purple);
}

.btn-warning {
  padding: 8px 16px;
  border: 1px solid var(--warning-color, #e6a23c);
  border-radius: 6px;
  background: rgba(230, 162, 60, 0.1);
  color: var(--warning-color, #e6a23c);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-warning:hover {
  background: rgba(230, 162, 60, 0.2);
}

/* 模型设置 */
.model-settings-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.model-setting-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px;
  background: var(--bg-tertiary);
  border-radius: 8px;
}

.model-setting-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.model-setting-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary);
}

.model-setting-desc {
  font-size: 11px;
  color: var(--text-muted);
}

.model-select {
  padding: 8px 12px;
  background: var(--bg-primary);
  border: 1px solid var(--border-color);
  border-radius: 6px;
  color: var(--text-primary);
  font-size: 13px;
  cursor: pointer;
  min-width: 140px;
}

.model-select:focus {
  outline: none;
  border-color: var(--accent-blue);
}

/* 滚动条 */
::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

::-webkit-scrollbar-track {
  background: transparent;
}

::-webkit-scrollbar-thumb {
  background: var(--border-color);
  border-radius: 3px;
}

::-webkit-scrollbar-thumb:hover {
  background: var(--border-light);
}

/* ========== 弹窗样式 ========== */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.7);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  backdrop-filter: blur(4px);
}

.modal-content {
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  min-width: 400px;
  max-width: 90vw;
  max-height: 90vh;
  overflow: hidden;
  animation: modalSlideIn 0.3s ease;
}

@keyframes modalSlideIn {
  from {
    opacity: 0;
    transform: translateY(-20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid var(--border-color);
  background: var(--bg-tertiary);
}

.modal-header h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.modal-close {
  width: 28px;
  height: 28px;
  border: none;
  background: transparent;
  color: var(--text-secondary);
  font-size: 20px;
  cursor: pointer;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.modal-close:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
}

.modal-body {
  padding: 20px;
  max-height: 60vh;
  overflow-y: auto;
}

.modal-footer {
  display: flex;
  gap: 12px;
  padding: 16px 20px;
  border-top: 1px solid var(--border-color);
  background: var(--bg-tertiary);
}

/* ========== 恋人告白弹窗 ========== */
.lover-proposal-modal .modal-body {
  text-align: center;
}

.lover-proposal-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.proposal-npc {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.proposal-avatar {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--accent-pink), var(--accent-purple));
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  color: white;
}

.proposal-name {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
}

.proposal-impression {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.impression-label {
  color: var(--text-secondary);
}

.impression-value {
  font-size: 20px;
  font-weight: 700;
  padding: 4px 12px;
  border-radius: 20px;
}

.impression-value.high {
  background: rgba(219, 97, 162, 0.2);
  color: var(--lover-color);
}

.impression-value.medium {
  background: rgba(63, 185, 80, 0.2);
  color: var(--partner-color);
}

.impression-value.low {
  background: rgba(210, 153, 34, 0.2);
  color: var(--accent-orange);
}

.impression-value.negative {
  background: rgba(248, 81, 73, 0.2);
  color: var(--enemy-color);
}

.proposal-description {
  color: var(--text-secondary);
  font-size: 14px;
  line-height: 1.6;
  padding: 12px;
  background: var(--bg-tertiary);
  border-radius: 8px;
}

.proposal-method {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.method-tag {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 600;
}

.method-tag.forced {
  background: rgba(248, 81, 73, 0.2);
  color: var(--accent-red);
}

.method-hint {
  font-size: 12px;
  color: var(--text-muted);
}

/* ========== 待处理操作弹窗 ========== */
.pending-action-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.pending-npc {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.pending-npc-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.pending-npc-hint {
  font-size: 12px;
  color: var(--text-muted);
}

.pending-description {
  color: var(--text-secondary);
  font-size: 14px;
  line-height: 1.6;
  padding: 12px;
  background: var(--bg-tertiary);
  border-radius: 8px;
  text-align: center;
}

.pending-type {
  display: flex;
  justify-content: center;
}

.type-tag {
  padding: 4px 12px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 600;
  background: rgba(88, 166, 255, 0.2);
  color: var(--accent-blue);
}

.type-tag.proposal {
  background: rgba(219, 97, 162, 0.2);
  color: var(--lover-color);
}

.type-tag.deal {
  background: rgba(163, 113, 247, 0.2);
  color: var(--accent-purple);
}

.type-tag.surrender {
  background: rgba(248, 81, 73, 0.2);
  color: var(--accent-red);
}

/* ========== 按钮样式 ========== */
.btn {
  flex: 1;
  padding: 10px 16px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: all 0.2s;
}

.btn-icon {
  font-size: 16px;
}

.btn-accept {
  background: linear-gradient(135deg, var(--accent-green), #2ea043);
  color: white;
}

.btn-accept:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(63, 185, 80, 0.4);
}

.btn-reject {
  background: var(--bg-tertiary);
  color: var(--text-secondary);
  border: 1px solid var(--border-color);
}

.btn-reject:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
}

/* ========== 印象值动画 ========== */
.impression-animation-container {
  position: fixed;
  top: 100px;
  right: 20px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  z-index: 900;
  pointer-events: none;
}

.impression-animation {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 20px;
  font-size: 14px;
  font-weight: 600;
  animation: impressionFloat 2s ease-out forwards;
}

.impression-animation.positive {
  border-color: var(--accent-green);
  background: rgba(63, 185, 80, 0.1);
}

.impression-animation.negative {
  border-color: var(--accent-red);
  background: rgba(248, 81, 73, 0.1);
}

.impression-change {
  font-size: 18px;
}

.impression-animation.positive .impression-change {
  color: var(--accent-green);
}

.impression-animation.negative .impression-change {
  color: var(--accent-red);
}

.impression-value {
  color: var(--text-primary);
}

@keyframes impressionFloat {
  0% {
    opacity: 0;
    transform: translateX(20px);
  }
  20% {
    opacity: 1;
    transform: translateX(0);
  }
  80% {
    opacity: 1;
  }
  100% {
    opacity: 0;
    transform: translateY(-20px);
  }
}

.impression-fade-enter-active,
.impression-fade-leave-active {
  transition: all 0.3s ease;
}

.impression-fade-enter-from {
  opacity: 0;
  transform: translateX(20px);
}

.impression-fade-leave-to {
  opacity: 0;
}

/* ========== BGM控制 ========== */
.bgm-control {
  position: fixed;
  bottom: 20px;
  right: 20px;
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  z-index: 800;
  transition: all 0.2s;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.3);
}

.bgm-control:hover {
  transform: scale(1.1);
  background: var(--bg-tertiary);
}

.bgm-icon {
  font-size: 20px;
}

/* ========== 告白面板样式 ========== */
.confession-panel-modal {
  max-width: 520px;
  width: 95%;
}

.confession-cooldown-bar {
  background: var(--bg-tertiary);
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 16px;
}

.cooldown-info {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.cooldown-icon {
  font-size: 16px;
}

.cooldown-text {
  color: var(--text-primary);
  font-size: 14px;
}

.cooldown-progress {
  height: 4px;
  background: var(--bg-dark);
  border-radius: 2px;
  overflow: hidden;
}

.cooldown-progress-fill {
  height: 100%;
  background: linear-gradient(90deg, var(--accent-cyan), var(--accent-purple));
  transition: width 0.3s ease;
}

.rejection-warning {
  background: rgba(255, 100, 100, 0.1);
  border: 1px solid rgba(255, 100, 100, 0.3);
  border-radius: 8px;
  padding: 10px 16px;
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.warning-icon {
  color: var(--accent-red);
}

.warning-text {
  color: var(--accent-red);
  font-size: 13px;
}

.confession-npc-info {
  background: var(--bg-secondary);
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 16px;
}

.npc-stat-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}

.npc-stat-row:last-child {
  margin-bottom: 0;
}

.stat-label {
  width: 60px;
  font-size: 13px;
  color: var(--text-secondary);
}

.stat-bar {
  flex: 1;
  height: 8px;
  background: var(--bg-dark);
  border-radius: 4px;
  overflow: hidden;
}

.stat-bar-fill {
  height: 100%;
  background: var(--accent-cyan);
  transition: width 0.3s ease;
}

.stat-bar-fill.willpower {
  background: var(--accent-purple);
}

.stat-bar-fill.purity {
  background: var(--accent-pink);
}

.stat-value {
  width: 40px;
  text-align: right;
  font-size: 13px;
  color: var(--text-primary);
  font-weight: 500;
}

.confession-options {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 16px;
}

.confession-option-card {
  background: var(--bg-secondary);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  padding: 14px 16px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.confession-option-card:hover {
  background: var(--bg-tertiary);
  border-color: var(--accent-cyan);
  transform: translateY(-2px);
}

.confession-option-card.risk-high {
  border-color: rgba(255, 150, 100, 0.3);
}

.confession-option-card.risk-high:hover {
  border-color: var(--accent-orange);
}

.confession-option-card.disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.confession-option-card.disabled:hover {
  background: var(--bg-secondary);
  border-color: var(--border-color);
  transform: none;
}

.option-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.option-icon {
  font-size: 20px;
}

.option-title {
  flex: 1;
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
}

.option-risk {
  font-size: 11px;
  padding: 3px 8px;
  border-radius: 10px;
  font-weight: 500;
}

.option-risk.low {
  background: rgba(100, 200, 150, 0.2);
  color: var(--accent-green);
}

.option-risk.medium {
  background: rgba(255, 200, 100, 0.2);
  color: var(--accent-yellow);
}

.option-risk.high {
  background: rgba(255, 100, 100, 0.2);
  color: var(--accent-red);
}

.option-desc {
  font-size: 13px;
  color: var(--text-secondary);
  margin-bottom: 12px;
  line-height: 1.4;
}

.option-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.success-rate {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rate-label {
  font-size: 12px;
  color: var(--text-muted);
}

.rate-bar {
  width: 80px;
  height: 6px;
  background: var(--bg-dark);
  border-radius: 3px;
  overflow: hidden;
}

.rate-bar-fill {
  height: 100%;
  background: var(--accent-green);
  transition: width 0.3s ease;
}

.rate-bar-fill.medium {
  background: var(--accent-yellow);
}

.rate-bar-fill.low {
  background: var(--accent-red);
}

.rate-value {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
  min-width: 40px;
}

.option-cooldown {
  font-size: 12px;
  color: var(--accent-cyan);
}

.option-cooldown.on-cooldown {
  color: var(--text-muted);
}

.player-ability-tip {
  background: var(--bg-tertiary);
  border-radius: 8px;
  padding: 12px 16px;
}

.tip-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 10px;
}

.tip-grid {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.tip-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}

.tip-icon {
  font-size: 14px;
}

.tip-value {
  color: var(--text-primary);
  font-weight: 500;
  min-width: 100px;
}

.tip-effect {
  color: var(--text-muted);
}

.btn-secondary {
  background: var(--bg-tertiary);
  border: 1px solid var(--border-color);
  color: var(--text-primary);
  padding: 10px 20px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s ease;
}

.btn-secondary:hover {
  background: var(--bg-dark);
  border-color: var(--accent-cyan);
}
</style>

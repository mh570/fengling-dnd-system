<template>
  <div class="dnd-chars-view">
    <!-- 页头 -->
    <div class="page-header">
      <div class="page-title">
        <button class="back-btn" @click="$router.push('/dnd')">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="15 18 9 12 15 6"/></svg>
        </button>
        <h2>AI角色库</h2>
      </div>
      <div class="page-actions">
        <el-button type="primary" @click="showAiCreateDialog = true">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
          创建角色
        </el-button>
      </div>
    </div>

    <!-- AI角色库 Tab -->
    <div v-if="activeTab === 'ai'" class="ai-chars-section">
      <!-- 搜索和筛选 -->
      <div class="ai-header-actions">
        <el-input
          v-model="aiSearchKeyword"
          placeholder="搜索角色..."
          prefix-icon="Search"
          clearable
          style="width: 200px"
          @input="filterAiChars"
        />
        <el-select v-model="aiFilterType" placeholder="角色类型" clearable style="width: 130px" @change="filterAiChars">
          <el-option label="全部" value="" />
          <el-option label="DM" value="DM" />
          <el-option label="主角" value="PLAYER" />
          <el-option label="伙伴" value="PARTNER" />
          <el-option label="敌人" value="ENEMY" />
          <el-option label="中立" value="NEUTRAL" />
        </el-select>
        <el-select v-model="aiFilterPhase" placeholder="剧情推荐" clearable style="width: 140px" @change="handlePhaseChange">
          <el-option label="全部" value="" />
          <el-option label="DM推荐" value="DM" />
          <el-option label="主角推荐" value="PLAYER" />
          <el-option label="伙伴推荐" value="PARTNER" />
          <el-option label="序章推荐" value="PROLOGUE" />
          <el-option label="战斗推荐" value="COMBAT" />
          <el-option label="社交推荐" value="SOCIAL" />
          <el-option label="悬疑推荐" value="MYSTERY" />
        </el-select>
        <el-button type="primary" @click="showAiCreateDialog = true">创建角色</el-button>
      </div>

      <!-- AI角色卡片列表 -->
      <div class="ai-chars-grid" v-if="filteredAiChars.length > 0">
        <div v-for="char in filteredAiChars" :key="char.characterId" class="ai-char-card" :class="char.characterType?.toLowerCase()">
          <div class="ai-char-header">
            <div class="ai-avatar">
              <img v-if="char.avatar" :src="char.avatar" alt="" />
              <span v-else>{{ char.name?.charAt(0) || '?' }}</span>
            </div>
            <div class="ai-info">
              <span class="ai-name">{{ char.name }}</span>
              <div class="ai-tags">
                <span class="ai-tag" :class="char.characterType?.toLowerCase()">{{ getAiTypeLabel(char.characterType) }}</span>
                <span v-if="char.source === 'PRESET'" class="ai-tag preset">预设</span>
              </div>
            </div>
          </div>
          <div class="ai-char-body" @click="selectedAiChar = selectedAiChar?.characterId === char.characterId ? null : char">
            <div class="ai-basic">
              <span>{{ char.race || '未知' }}</span>
              <span>{{ char.characterClass || '未知' }}</span>
              <span>Lv.{{ char.level || 1 }}</span>
            </div>
            <div class="ai-expand-hint">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="6 9 12 15 18 9"/></svg>
            </div>
          </div>
          <!-- 详情展开 -->
          <div v-if="selectedAiChar?.characterId === char.characterId" class="ai-char-detail">
            <div class="detail-row" v-if="char.alignment"><span>阵营：</span>{{ char.alignment }}</div>
            <div class="detail-row" v-if="char.personality"><span>性格：</span>{{ char.personality }}</div>
            <div class="detail-row" v-if="char.backstory"><span>背景：</span>{{ char.backstory }}</div>
            <div class="detail-row" v-if="char.systemPrompt"><span>AI设定：</span>{{ char.systemPrompt }}</div>
            <div class="detail-actions">
              <el-button size="small" type="primary" @click="summonAiChar(char)" :disabled="!canSummon(char)">召唤</el-button>
              <el-button size="small" type="success" @click="syncAiCharToDnd(char)" :disabled="!canSyncToDnd(char)">同步到DND</el-button>
              <el-button size="small" @click="editAiChar(char)" :disabled="!canEditAiChar(char)">编辑</el-button>
              <el-button size="small" type="danger" @click="deleteAiChar(char)" :disabled="!canDeleteAiChar(char)">删除</el-button>
            </div>
          </div>
        </div>
      </div>
      <div v-else class="empty-state">
        <p>暂无AI角色</p>
        <span>点击上方按钮创建</span>
      </div>
    </div>

    <!-- AI角色创建/编辑对话框 -->
    <el-dialog v-model="showAiCreateDialog" :title="editingAiChar?.characterId ? '编辑AI角色' : '创建AI角色'" width="720px" :close-on-click-modal="false">
      <el-form label-width="85px" size="default">
        <el-form-item label="角色名称" required>
          <el-input v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).name" placeholder="给角色起个名字" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="角色类型">
              <el-select v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).characterType" style="width:100%">
                <el-option label="DM（主持人）" value="DM" />
                <el-option label="主角" value="PLAYER" />
                <el-option label="伙伴" value="PARTNER" />
                <el-option label="敌人" value="ENEMY" />
                <el-option label="中立" value="NEUTRAL" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="阵营">
              <el-select v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).alignment" style="width:100%">
                <el-option label="守序善良" value="守序善良" />
                <el-option label="中立善良" value="中立善良" />
                <el-option label="混乱善良" value="混乱善良" />
                <el-option label="守序中立" value="守序中立" />
                <el-option label="绝对中立" value="绝对中立" />
                <el-option label="混乱中立" value="混乱中立" />
                <el-option label="守序邪恶" value="守序邪恶" />
                <el-option label="中立邪恶" value="中立邪恶" />
                <el-option label="混乱邪恶" value="混乱邪恶" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="等级">
              <el-input-number v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).level" :min="1" :max="20" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <!-- ========== DM 特有字段 ========== -->
        <template v-if="isDmForm">
          <div class="dm-section">
            <div class="section-title dm-title">DM 角色设定</div>

            <el-form-item label="外貌描述">
              <el-input v-model="dmForm.description" type="textarea" :rows="2" placeholder="描述 DM 的外貌：穿着、道具、气质..." />
            </el-form-item>
            <el-form-item label="性格特点">
              <el-input v-model="dmForm.personality" type="textarea" :rows="2" placeholder="描述 DM 的主持风格：严肃/幽默/即兴/细腻等..." />
            </el-form-item>
            <el-form-item label="背景故事">
              <el-input v-model="dmForm.backstory" type="textarea" :rows="2" placeholder="DM 的背景来历..." />
            </el-form-item>
            <el-form-item label="世界观设定">
              <el-input v-model="dmForm.worldSetting" type="textarea" :rows="3" placeholder="描述游戏的整体世界观、风格设定..." />
            </el-form-item>
            <el-form-item label="叙事风格">
              <el-input v-model="dmForm.narrativeStyle" type="textarea" :rows="3" placeholder="描述你喜欢的叙事风格，如：史诗叙事/轻松幽默/黑暗哥特..." />
            </el-form-item>
          </div>

          <div class="dm-section">
            <div class="section-title dm-title">D&D 规则设定</div>

            <el-form-item label="骰子规则">
              <el-input v-model="dmForm.diceRules" type="textarea" :rows="3" placeholder="描述 DM 的骰子使用规则，如：大成功/大失败的处理方式..." />
            </el-form-item>
            <el-form-item label="战斗流程">
              <el-input v-model="dmForm.combatFlow" type="textarea" :rows="3" placeholder="描述战斗的流程规则，如：先攻/回合顺序/伤害计算方式..." />
            </el-form-item>
            <el-form-item label="状态效果">
              <el-input v-model="dmForm.conditions" type="textarea" :rows="3" placeholder="列出常用的状态效果及其对角色检定的影响..." />
            </el-form-item>
            <el-form-item label="怪物难度">
              <el-input v-model="dmForm.monsterDifficulty" type="textarea" :rows="3" placeholder="列出各 CR 等级的典型怪物参考..." />
            </el-form-item>
          </div>

          <div class="dm-section">
            <div class="section-title dm-title">AI 动态指令模板</div>
            <div class="dm-tip">以下模板用于 AI 动态生成内容，请保持 JSON 格式正确</div>

            <el-form-item label="创建角色">
              <el-input v-model="dmForm.createCharTemplate" type="textarea" :rows="3" placeholder="AI 创建新角色时使用的 JSON 模板格式..." />
            </el-form-item>
            <el-form-item label="创建怪物">
              <el-input v-model="dmForm.createMonsterTemplate" type="textarea" :rows="3" placeholder="AI 创建新怪物时使用的 JSON 模板格式..." />
            </el-form-item>
            <el-form-item label="给予物品">
              <el-input v-model="dmForm.giveItemTemplate" type="textarea" :rows="3" placeholder="AI 给予玩家物品时使用的 JSON 模板格式..." />
            </el-form-item>
            <el-form-item label="状态指令">
              <el-input v-model="dmForm.conditionTemplate" type="textarea" :rows="3" placeholder="AI 应用角色状态效果时使用的 JSON 模板格式..." />
            </el-form-item>
            <el-form-item label="战斗统计">
              <el-input v-model="dmForm.combatStatsTemplate" type="textarea" :rows="3" placeholder="AI 记录战斗统计时使用的 JSON 模板格式..." />
            </el-form-item>
          </div>

          <div class="dm-section">
            <div class="section-title dm-title">DM 准则</div>
            <el-form-item label="DM 准则">
              <el-input v-model="dmForm.dmPrinciples" type="textarea" :rows="4" placeholder="列出 DM 的主持原则和准则..." />
            </el-form-item>
          </div>

          <el-form-item label="完整提示词">
            <el-input v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).systemPrompt" type="textarea" :rows="6" placeholder="系统提示词（自动生成，可手动调整）..." class="dm-prompt-input" />
            <div class="dm-tip">提示词由上方各字段自动组装生成，保存时将使用此内容</div>
          </el-form-item>
        </template>

        <!-- ========== 普通角色字段 ========== -->
        <template v-else>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="种族">
                <el-select v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).race" placeholder="选择种族" style="width:100%" filterable allow-create>
                  <el-option label="人类" value="人类" />
                  <el-option label="精灵" value="精灵" />
                  <el-option label="矮人" value="矮人" />
                  <el-option label="半身人" value="半身人" />
                  <el-option label="侏儒" value="侏儒" />
                  <el-option label="兽人" value="兽人" />
                  <el-option label="龙裔" value="龙裔" />
                  <el-option label="提夫林" value="提夫林" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="职业">
                <el-select v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).characterClass" placeholder="选择职业" style="width:100%" filterable allow-create>
                  <el-option label="战士" value="战士" />
                  <el-option label="法师" value="法师" />
                  <el-option label="牧师" value="牧师" />
                  <el-option label="游侠" value="游侠" />
                  <el-option label="盗贼" value="盗贼" />
                  <el-option label="吟游诗人" value="吟游诗人" />
                  <el-option label="野蛮人" value="野蛮人" />
                  <el-option label="圣武士" value="圣武士" />
                  <el-option label="术士" value="术士" />
                  <el-option label="德鲁伊" value="德鲁伊" />
                  <el-option label="武僧" value="武僧" />
                  <el-option label="契术师" value="契术师" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 六维属性 -->
          <div class="ability-grid-section">
            <div class="section-title">六维属性</div>
            <div class="ability-grid">
              <div class="ability-item">
                <span class="ability-label">力量STR</span>
                <el-input-number v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).strength" :min="1" :max="30" size="small" />
                <span class="ability-mod">{{ getModifier((editingAiChar?.characterId ? editingAiChar : newAiChar).strength) }}</span>
              </div>
              <div class="ability-item">
                <span class="ability-label">敏捷DEX</span>
                <el-input-number v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).dexterity" :min="1" :max="30" size="small" />
                <span class="ability-mod">{{ getModifier((editingAiChar?.characterId ? editingAiChar : newAiChar).dexterity) }}</span>
              </div>
              <div class="ability-item">
                <span class="ability-label">体质CON</span>
                <el-input-number v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).constitution" :min="1" :max="30" size="small" />
                <span class="ability-mod">{{ getModifier((editingAiChar?.characterId ? editingAiChar : newAiChar).constitution) }}</span>
              </div>
              <div class="ability-item">
                <span class="ability-label">智力INT</span>
                <el-input-number v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).intelligence" :min="1" :max="30" size="small" />
                <span class="ability-mod">{{ getModifier((editingAiChar?.characterId ? editingAiChar : newAiChar).intelligence) }}</span>
              </div>
              <div class="ability-item">
                <span class="ability-label">感知WIS</span>
                <el-input-number v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).wisdom" :min="1" :max="30" size="small" />
                <span class="ability-mod">{{ getModifier((editingAiChar?.characterId ? editingAiChar : newAiChar).wisdom) }}</span>
              </div>
              <div class="ability-item">
                <span class="ability-label">魅力CHA</span>
                <el-input-number v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).charisma" :min="1" :max="30" size="small" />
                <span class="ability-mod">{{ getModifier((editingAiChar?.characterId ? editingAiChar : newAiChar).charisma) }}</span>
              </div>
            </div>
          </div>

          <!-- 战斗属性 -->
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="最大HP">
                <el-input-number v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).maxHp" :min="1" :max="999" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="护甲AC">
                <el-input-number v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).armorClass" :min="1" :max="30" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="速度">
                <el-input v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).speed" placeholder="30ft." style="width:100%" />
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 背景选择 -->
          <el-form-item label="背景">
            <el-select v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).background" placeholder="选择角色背景" clearable style="width: 100%">
              <el-option
                v-for="bg in dndBackgrounds"
                :key="bg.id"
                :label="bg.name"
                :value="bg.id"
              >
                <span>{{ bg.name }}</span>
                <span style="color: var(--text-secondary); font-size: 12px; margin-left: 8px;">{{ bg.desc }}</span>
              </el-option>
            </el-select>
          </el-form-item>

          <!-- 豁免熟练选择 -->
          <div class="skill-section" v-if="(editingAiChar?.characterId ? editingAiChar : newAiChar).characterClass">
            <div class="section-title">
              豁免熟练
              <span class="skill-hint">（自动获取职业豁免）</span>
            </div>
            <div class="skill-grid">
              <el-checkbox
                v-for="ability in ['STR', 'DEX', 'CON', 'INT', 'WIS', 'CHA']"
                :key="ability"
                :label="ability"
                v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).savingThrows"
                class="skill-checkbox"
              >
                <span class="skill-name">{{ getAbilityName(ability) }}</span>
                <span class="skill-ability">[{{ ability }}]</span>
              </el-checkbox>
            </div>
          </div>

          <!-- 语言选择 -->
          <el-form-item label="语言">
            <el-select
              v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).languages"
              multiple
              placeholder="选择角色语言"
              style="width: 100%"
              size="small"
            >
              <el-option
                v-for="lang in dndLanguages"
                :key="lang.id"
                :label="lang.name"
                :value="lang.id"
              />
            </el-select>
          </el-form-item>

          <!-- 技能熟练选择 -->
          <div class="skill-section" v-if="(editingAiChar?.characterId ? editingAiChar : newAiChar).characterClass">
            <div class="section-title">
              技能熟练
              <span class="skill-hint">（选择 {{ getSkillChoicesCount((editingAiChar?.characterId ? editingAiChar : newAiChar).characterClass) }} 项）</span>
            </div>
            <div class="skill-grid">
              <el-checkbox
                v-for="skill in getAvailableSkills((editingAiChar?.characterId ? editingAiChar : newAiChar).characterClass)"
                :key="skill.id"
                :label="skill.id"
                v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).selectedSkills"
                :disabled="!isSkillSelected(skill.id) && !canSelectMoreSkills((editingAiChar?.characterId ? editingAiChar : newAiChar))"
                class="skill-checkbox"
              >
                <span class="skill-name">{{ skill.name }}</span>
                <span class="skill-ability">[{{ skill.abilityName }}]</span>
              </el-checkbox>
            </div>
          </div>

          <!-- 法术选择（仅施法职业） -->
          <div class="spell-section" v-if="canCastSpells((editingAiChar?.characterId ? editingAiChar : newAiChar).characterClass)">
            <div class="section-title">已知法术</div>
            <div class="spell-grid">
              <el-select
                v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).knownSpells"
                multiple
                placeholder="选择已知法术"
                style="width: 100%"
                size="small"
              >
                <el-option-group
                  v-for="group in spellGroups"
                  :key="group.label"
                  :label="group.label"
                >
                  <el-option
                    v-for="spell in group.options"
                    :key="spell.id"
                    :label="spell.name"
                    :value="spell.id"
                  >
                    <span>{{ spell.name }}</span>
                    <span class="spell-school">{{ spell.school }}</span>
                  </el-option>
                </el-option-group>
              </el-select>
            </div>
          </div>

          <!-- 施法属性（仅施法职业） -->
          <div v-if="canCastSpells((editingAiChar?.characterId ? editingAiChar : newAiChar).characterClass)">
            <el-row :gutter="16">
              <el-col :span="8">
                <el-form-item label="施法属性">
                  <el-select v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).spellcastingAbility" placeholder="选择施法属性" clearable style="width: 100%">
                    <el-option label="智力 INT" value="INT" />
                    <el-option label="感知 WIS" value="WIS" />
                    <el-option label="魅力 CHA" value="CHA" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="法术豁免DC">
                  <el-input-number v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).spellSaveDc" :min="1" :max="30" style="width:100%" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="法术攻击">
                  <el-input-number v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).spellAttackBonus" :min="-10" :max="20" style="width:100%" />
                </el-form-item>
              </el-col>
            </el-row>
          </div>

          <!-- 工具熟练选择 -->
          <el-form-item label="工具熟练">
            <el-select
              v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).toolProficiencies"
              multiple
              placeholder="选择工具熟练（可多选）"
              style="width: 100%"
              size="small"
            >
              <el-option-group
                v-for="tool in dndToolProficiencies"
                :key="tool.id"
                :label="tool.name"
              >
                <el-option
                  v-for="type in tool.types"
                  :key="`${tool.id}_${type}`"
                  :label="type"
                  :value="`${tool.id}_${type}`"
                />
              </el-option-group>
            </el-select>
          </el-form-item>

          <!-- 生命骰和先攻 -->
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="生命骰">
                <el-select v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).hitDice" placeholder="d6~d12" clearable style="width: 100%">
                  <el-option label="d4" value="d4" />
                  <el-option label="d6" value="d6" />
                  <el-option label="d8" value="d8" />
                  <el-option label="d10" value="d10" />
                  <el-option label="d12" value="d12" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="先攻">
                <el-input-number v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).initiativeBonus" :min="-5" :max="10" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="被动感知">
                <el-input-number v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).passivePerception" :min="1" :max="30" style="width:100%" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="外貌描述">
            <el-input v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).description" type="textarea" :rows="2" placeholder="描述角色的外貌特征：身高、体型、发色、眼睛、服装等..." />
          </el-form-item>
          <el-form-item label="性格设定">
            <el-input v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).personality" type="textarea" :rows="2" placeholder="描述角色性格：喜好、习惯、口头禅、价值观等..." />
          </el-form-item>
          <el-form-item label="背景故事">
            <el-input v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).backstory" type="textarea" :rows="3" placeholder="描述角色背景：出身、经历、重要事件、与其他角色的关系等..." />
          </el-form-item>
          <el-form-item label="初始装备">
            <el-input v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).equipment" type="textarea" :rows="2" placeholder="初始装备，多个用换行分隔，如：长剑、皮甲、火把..." />
          </el-form-item>
          <el-form-item label="AI设定">
            <el-input v-model="(editingAiChar?.characterId ? editingAiChar : newAiChar).systemPrompt" type="textarea" :rows="4" placeholder="AI角色扮演的额外设定，如：说话风格、特殊能力、战斗风格等..." />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="showAiCreateDialog = false; editingAiChar = null">取消</el-button>
        <el-button type="primary" @click="saveAiChar" :disabled="!newAiChar.name && !editingAiChar?.name">保存</el-button>
      </template>
    </el-dialog>

    <!-- 召唤确认对话框 -->
    <el-dialog v-model="showSummonDialog" title="确认召唤" width="400px">
      <p v-if="summonChar">确定要将「<strong>{{ summonChar.name }}</strong>」召唤到 DND 角色列表吗？</p>
      <p style="color: var(--text-secondary); font-size: 13px;">
        该角色将作为 <strong>{{ getAiTypeLabel(summonChar?.characterType) }}</strong> 类型添加到 DND 角色中。
      </p>
      <template #footer>
        <el-button @click="showSummonDialog = false">取消</el-button>
        <el-button type="primary" @click="confirmSummon">确认召唤</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { aiCharacterApi, dndRulesApi } from '@/api'
import { useDndStore } from '@/stores/dnd'

const dndStore = useDndStore()

// AI角色接口
interface AiCharacter {
  characterId?: string
  name?: string
  avatar?: string
  race?: string
  characterClass?: string
  level?: number
  alignment?: string
  characterType?: 'DM' | 'PARTNER' | 'ENEMY' | 'NEUTRAL' | 'PLAYER'
  source?: 'PRESET' | 'USER'
  description?: string
  personality?: string
  backstory?: string
  equipment?: string
  systemPrompt?: string
  strength?: number
  dexterity?: number
  constitution?: number
  intelligence?: number
  wisdom?: number
  charisma?: number
  maxHp?: number
  armorClass?: number
  speed?: string
  abilities?: string
  skills?: string | string[]
  selectedSkills?: string[]
  knownSpells?: string | string[]
  // D&D 5e 扩展字段
  background?: string          // 背景
  languages?: string | string[]   // 语言
  toolProficiencies?: string | string[]   // 工具熟练
  weaponProficiencies?: string | string[]  // 武器熟练
  armorProficiencies?: string | string[]   // 护甲熟练
  savingThrows?: string | string[]  // 豁免熟练
  hitDice?: string           // 生命骰
  spellcastingAbility?: string  // 施法关键属性
  spellSaveDc?: number       // 法术豁免DC
  spellAttackBonus?: number  // 法术攻击加值
  initiativeBonus?: number   // 先攻加值
  passivePerception?: number // 被动感知
  [key: string]: any
}

// DM 角色表单数据接口
interface DmFormData {
  description: string
  personality: string
  backstory: string
  worldSetting: string
  narrativeStyle: string
  diceRules: string
  combatFlow: string
  conditions: string
  monsterDifficulty: string
  createCharTemplate: string
  createMonsterTemplate: string
  giveItemTemplate: string
  conditionTemplate: string
  combatStatsTemplate: string
  dmPrinciples: string
}

// 默认 DM 表单数据
function getDefaultDmForm(): DmFormData {
  return {
    description: '',
    personality: '',
    backstory: '',
    worldSetting: '',
    narrativeStyle: '',
    diceRules: '',
    combatFlow: '',
    conditions: '',
    monsterDifficulty: '',
    createCharTemplate: '',
    createMonsterTemplate: '',
    giveItemTemplate: '',
    conditionTemplate: '',
    combatStatsTemplate: '',
    dmPrinciples: ''
  }
}

// 解析 systemPrompt 中的 DM 词条字段
function parseDmFields(systemPrompt: string): DmFormData {
  const df = getDefaultDmForm()
  if (!systemPrompt) return df

  const extract = (tag: string): string => {
    const match = systemPrompt.match(new RegExp(`【${tag}】([\\s\\S]*?)(?=【|$)`))
    return match ? match[1].trim() : ''
  }

  df.description = extract('外貌描述')
  df.personality = extract('性格特点')
  df.backstory = extract('背景故事')
  df.worldSetting = extract('世界观设定')
  df.narrativeStyle = extract('叙事风格')
  df.diceRules = extract('骰子规则')
  df.combatFlow = extract('战斗流程')
  df.conditions = extract('状态与效果')
  df.monsterDifficulty = extract('怪物挑战等级参考')
  df.createCharTemplate = extract('创建角色')
  df.createMonsterTemplate = extract('创建怪物')
  df.giveItemTemplate = extract('给予物品')
  df.conditionTemplate = extract('角色状态指令')
  df.combatStatsTemplate = extract('战斗追踪指令')
  df.dmPrinciples = extract('DM准则')

  return df
}

// 从 DM 词条字段构建 systemPrompt
function buildDmSystemPrompt(dm: DmFormData, charName: string, aiChar: AiCharacter): string {
  const parts: string[] = []

  parts.push(`你是一位经验丰富、睿智公正的龙与地下城（第五版）城主（DM）。\n`)

  if (dm.description) parts.push(`【外貌描述】\n${dm.description.trim()}\n`)
  if (dm.personality) parts.push(`【性格特点】\n${dm.personality.trim()}\n`)
  if (dm.backstory) parts.push(`【背景故事】\n${dm.backstory.trim()}\n`)
  if (dm.worldSetting) parts.push(`【世界观设定】\n${dm.worldSetting.trim()}\n`)
  if (dm.narrativeStyle) parts.push(`【叙事风格】\n${dm.narrativeStyle.trim()}\n`)
  if (dm.diceRules) parts.push(`【骰子规则】\n${dm.diceRules.trim()}\n`)
  if (dm.combatFlow) parts.push(`【战斗流程】\n${dm.combatFlow.trim()}\n`)
  if (dm.conditions) parts.push(`【状态与效果】\n${dm.conditions.trim()}\n`)
  if (dm.monsterDifficulty) parts.push(`【怪物挑战等级参考】\n${dm.monsterDifficulty.trim()}\n`)

  // 动态指令模板
  if (dm.createCharTemplate) parts.push(`【创建角色】\n${dm.createCharTemplate.trim()}\n`)
  if (dm.createMonsterTemplate) parts.push(`【创建怪物】\n${dm.createMonsterTemplate.trim()}\n`)
  if (dm.giveItemTemplate) parts.push(`【给予物品】\n${dm.giveItemTemplate.trim()}\n`)
  if (dm.conditionTemplate) parts.push(`【角色状态指令】\n${dm.conditionTemplate.trim()}\n`)
  if (dm.combatStatsTemplate) parts.push(`【战斗追踪指令】\n${dm.combatStatsTemplate.trim()}\n`)

  if (dm.dmPrinciples) parts.push(`【DM准则】\n${dm.dmPrinciples.trim()}\n`)

  return parts.join('\n')
}

const router = useRouter()

// ==================== AI 角色库 ====================
const activeTab = ref('ai') // 默认显示 AI 角色库
const aiChars = ref<AiCharacter[]>([])
const selectedAiChar = ref<AiCharacter | null>(null)
const aiSearchKeyword = ref('')
const aiFilterType = ref('')
const aiFilterPhase = ref('')
const showAiCreateDialog = ref(false)
const editingAiChar = ref<AiCharacter | null>(null)
const newAiChar = ref<Partial<AiCharacter>>({
  name: '',
  race: '',
  characterClass: '',
  level: 1,
  alignment: '',
  characterType: 'PARTNER',
  description: '',
  personality: '',
  backstory: '',
  equipment: '',
  systemPrompt: '',
  strength: 10,
  dexterity: 10,
  constitution: 10,
  intelligence: 10,
  wisdom: 10,
  charisma: 10,
  maxHp: 10,
  armorClass: 10,
  speed: '30ft.',
  knownSpells: '',
  // D&D 5e 扩展字段
  background: '',
  languages: [],
  toolProficiencies: [],
  weaponProficiencies: [],
  armorProficiencies: [],
  savingThrows: [],
  hitDice: 'd8',
  spellcastingAbility: '',
  spellSaveDc: 10,
  spellAttackBonus: 0,
  initiativeBonus: 0,
  passivePerception: 10,
  selectedSkills: []
})

// DM 角色表单数据
const dmForm = ref<DmFormData>(getDefaultDmForm())

// 是否为 DM 角色表单
const isDmForm = computed(() => {
  const char = editingAiChar.value?.characterId ? editingAiChar.value : newAiChar.value
  return char?.characterType === 'DM'
})

// 监听对话框打开，初始化 DM 表单
watch(showAiCreateDialog, (val) => {
  if (val) {
    if (editingAiChar.value?.characterId) {
      // 编辑模式：解析现有 systemPrompt
      if (editingAiChar.value.characterType === 'DM') {
        dmForm.value = parseDmFields(editingAiChar.value.systemPrompt || '')
      } else {
        dmForm.value = getDefaultDmForm()
      }
    } else {
      // 新建模式：重置
      dmForm.value = getDefaultDmForm()
    }
  }
})

// AI角色筛选
const filteredAiChars = computed(() => {
  let result = aiChars.value
  if (aiFilterType.value) {
    result = result.filter(c => c.characterType === aiFilterType.value)
  }
  if (aiSearchKeyword.value) {
    const kw = aiSearchKeyword.value.toLowerCase()
    result = result.filter(c =>
      c.name?.toLowerCase().includes(kw) ||
      c.race?.toLowerCase().includes(kw) ||
      c.characterClass?.toLowerCase().includes(kw)
    )
  }
  return result
})

// ==================== D&D 规则数据 ====================

// 计算属性修正值 (D&D 5e 公式: floor((score - 10) / 2))
function getModifier(score: number | undefined): string {
  if (!score) return '+0'
  const mod = Math.floor((score - 10) / 2)
  return mod >= 0 ? `+${mod}` : `${mod}`
}

// D&D 技能定义（按属性分组）
const dndSkills = [
  { id: 'ATHLETICS', name: '运动', ability: 'STR', abilityName: '力量' },
  { id: 'ACROBATICS', name: '杂技', ability: 'DEX', abilityName: '敏捷' },
  { id: 'SLEIGHT_OF_HAND', name: '巧手', ability: 'DEX', abilityName: '敏捷' },
  { id: 'STEALTH', name: '隐匿', ability: 'DEX', abilityName: '敏捷' },
  { id: 'ARCANA', name: '奥秘', ability: 'INT', abilityName: '智力' },
  { id: 'HISTORY', name: '历史', ability: 'INT', abilityName: '智力' },
  { id: 'INVESTIGATION', name: '调查', ability: 'INT', abilityName: '智力' },
  { id: 'NATURE', name: '自然', ability: 'INT', abilityName: '智力' },
  { id: 'RELIGION', name: '宗教', ability: 'INT', abilityName: '智力' },
  { id: 'ANIMAL_HANDLING', name: '驯兽', ability: 'WIS', abilityName: '感知' },
  { id: 'INSIGHT', name: '洞察', ability: 'WIS', abilityName: '感知' },
  { id: 'MEDICINE', name: '医疗', ability: 'WIS', abilityName: '感知' },
  { id: 'PERCEPTION', name: '察觉', ability: 'WIS', abilityName: '感知' },
  { id: 'SURVIVAL', name: '求生', ability: 'WIS', abilityName: '感知' },
  { id: 'DECEPTION', name: '欺瞒', ability: 'CHA', abilityName: '魅力' },
  { id: 'INTIMIDATION', name: '威吓', ability: 'CHA', abilityName: '魅力' },
  { id: 'PERFORMANCE', name: '表演', ability: 'CHA', abilityName: '魅力' },
  { id: 'PERSUASION', name: '说服', ability: 'CHA', abilityName: '魅力' }
]

// 职业可选技能（与后端 DndRulesConfig 同步）
const classSkills: Record<string, string[]> = {
  BARBARIAN: ['ATHLETICS', 'ANIMAL_HANDLING', 'INSIGHT', 'INTIMIDATION', 'NATURE', 'PERCEPTION', 'SURVIVAL'],
  BARD: ['ACROBATICS', 'ANIMAL_HANDLING', 'ARCANA', 'ATHLETICS', 'DECEPTION', 'HISTORY', 'INSIGHT', 'INTIMIDATION', 'INVESTIGATION', 'MEDICINE', 'NATURE', 'PERCEPTION', 'PERFORMANCE', 'PERSUASION', 'RELIGION', 'SLEIGHT_OF_HAND', 'STEALTH', 'SURVIVAL'],
  CLERIC: ['HISTORY', 'INSIGHT', 'MEDICINE', 'PERSUASION', 'RELIGION'],
  DRUID: ['ARCANA', 'ANIMAL_HANDLING', 'INSIGHT', 'MEDICINE', 'NATURE', 'PERCEPTION', 'RELIGION', 'SURVIVAL'],
  FIGHTER: ['ACROBATICS', 'ANIMAL_HANDLING', 'ATHLETICS', 'HISTORY', 'INSIGHT', 'INTIMIDATION', 'PERCEPTION', 'SURVIVAL'],
  MONK: ['ACROBATICS', 'ATHLETICS', 'HISTORY', 'INSIGHT', 'RELIGION', 'SLEIGHT_OF_HAND', 'STEALTH'],
  PALADIN: ['ATHLETICS', 'INSIGHT', 'INTIMIDATION', 'MEDICINE', 'PERSUASION', 'RELIGION'],
  RANGER: ['ANIMAL_HANDLING', 'ATHLETICS', 'ACROBATICS', 'ARCANA', 'HISTORY', 'INSIGHT', 'INVESTIGATION', 'NATURE', 'PERCEPTION', 'SLEIGHT_OF_HAND', 'STEALTH', 'SURVIVAL'],
  ROGUE: ['ACROBATICS', 'ATHLETICS', 'DECEPTION', 'INSIGHT', 'INTIMIDATION', 'INVESTIGATION', 'PERCEPTION', 'PERFORMANCE', 'PERSUASION', 'SLEIGHT_OF_HAND', 'STEALTH'],
  SORCERER: ['ARCANA', 'DECEPTION', 'INSIGHT', 'INTIMIDATION', 'PERSUASION', 'RELIGION'],
  WARLOCK: ['ARCANA', 'DECEPTION', 'HISTORY', 'INSIGHT', 'INVESTIGATION', 'INTIMIDATION', 'NATURE', 'RELIGION'],
  WIZARD: ['ARCANA', 'HISTORY', 'INSIGHT', 'INVESTIGATION', 'MEDICINE', 'RELIGION']
}

// 中文职业名到英文键名的映射
const classNameMap: Record<string, string> = {
  '野蛮人': 'BARBARIAN',
  '吟游诗人': 'BARD',
  '牧师': 'CLERIC',
  '德鲁伊': 'DRUID',
  '战士': 'FIGHTER',
  '武僧': 'MONK',
  '圣武士': 'PALADIN',
  '游侠': 'RANGER',
  '盗贼': 'ROGUE',
  '术士': 'SORCERER',
  '契术师': 'WARLOCK',
  '法师': 'WIZARD'
}

// 职业豁免熟练（与后端 DndRulesConfig 同步）
const classSavingThrows: Record<string, string[]> = {
  BARBARIAN: ['STR', 'CON'],
  BARD: ['DEX', 'CHA'],
  CLERIC: ['WIS', 'CHA'],
  DRUID: ['INT', 'WIS'],
  FIGHTER: ['STR', 'CON'],
  MONK: ['STR', 'DEX'],
  PALADIN: ['WIS', 'CHA'],
  RANGER: ['STR', 'DEX'],
  ROGUE: ['DEX', 'INT'],
  SORCERER: ['CON', 'CHA'],
  WARLOCK: ['WIS', 'CHA'],
  WIZARD: ['INT', 'WIS']
}

// D&D 背景定义
const dndBackgrounds = [
  { id: 'ACOLYTE', name: '信徒', desc: '寺庙、教堂或信仰组织的成员' },
  { id: 'CHARLATIN', name: '骗子', desc: '在街头和宫廷中靠欺骗为生' },
  { id: 'CRIMINAL', name: '罪犯', desc: '犯罪组织的成员或独立犯罪者' },
  { id: 'ENTERTAINER', name: '艺人', desc: '表演者、杂耍艺人或音乐家' },
  { id: 'FOLK_HERO', name: '民间英雄', desc: '受普通民众爱戴的平民英雄' },
  { id: 'GUILD_ARTISAN', name: '行会工匠', desc: '行业协会的手艺人和商人' },
  { id: 'HERMIT', name: '隐士', desc: '隐居修行者、学者或朝圣者' },
  { id: 'NOBLE', name: '贵族', desc: '拥有土地和影响力的贵族家庭成员' },
  { id: 'OUTLANDER', name: '外来者', desc: '来自文明社会之外的偏远地区' },
  { id: 'SAILOR', name: '水手', desc: '商船、海盗船或海军舰艇上的成员' },
  { id: 'SCHOLAR', name: '学者', desc: '学院、图书馆或大学中的研究者' },
  { id: 'SOLDIER', name: '士兵', desc: '军队、佣兵团或地方民兵的成员' },
  { id: 'URCHIN', name: '流浪儿', desc: '街头孤儿和贫民窟的幸存者' }
]

// D&D 语言定义
const dndLanguages = [
  { id: 'COMMON', name: '通用语' },
  { id: 'ELVISH', name: '精灵语' },
  { id: 'DWARVISH', name: '矮人语' },
  { id: 'GNOMISH', name: '侏儒语' },
  { id: 'HALFLING', name: '半身人语' },
  { id: 'ORC', name: '兽人语' },
  { id: 'DRACONIC', name: '龙语' },
  { id: 'CELESTIAL', name: '天界语' },
  { id: 'ABYSSAL', name: '深渊语' },
  { id: 'DRUIDIC', name: '德鲁伊语' },
  { id: 'INFERNAL', name: '炼狱语' },
  { id: 'PRIMORDIAL', name: '原始语' },
  { id: 'SYNTHETIC', name: '合成语' },
  { id: 'UNDERCOMMON', name: '幽暗语' }
]

// 工具熟练定义
const dndToolProficiencies = [
  { id: 'ARTISAN_TOOLS', name: '工匠工具', types: ['铁匠工具', '木匠工具', '炼金工具', '陶艺工具', '画具', '制革工具', '石匠工具'] },
  { id: 'GAMING_SET', name: '棋具', types: ['骰子套装', '纸牌', '棋类'] },
  { id: 'MUSICAL_INSTRUMENT', name: '乐器', types: ['六弦琴', '小提琴', '长笛', '鲁特琴', '笛子', '鼓'] },
  { id: 'NAVIGATORS_TOOLS', name: '导航工具', types: ['六分仪', '星盘', '航海图'] },
  { id: 'POISONERS_KIT', name: '毒药工具', types: ['毒药制作工具'] },
  { id: 'THIEVES_TOOLS', name: '盗贼工具', types: ['撬锁工具'] },
  { id: 'HERBALISM_KIT', name: '草药工具', types: ['草药辨识工具'] },
  { id: 'DISGUISE_KIT', name: '化装工具', types: ['易容工具'] },
  { id: 'FORGERY_KIT', name: '伪造工具', types: ['伪造文书工具'] }
]

// D&D 规则数据（从后端 API 加载）
const races = ref<{id: string, name: string, chineseName: string}[]>([])
const classes = ref<{id: string, name: string, chineseName: string}[]>([])
const spells = ref<{id: string, name: string, chineseName: string, level: number, levelText: string, school: string, schoolChinese: string, classes: string[]}[]>([])

// 加载 D&D 规则数据
async function loadDndRules() {
  try {
    // 并行加载所有数据
    const [racesRes, classesRes, spellsRes] = await Promise.all([
      dndRulesApi.getRaces(),
      dndRulesApi.getClasses(),
      dndRulesApi.getAllSpells()
    ])
    races.value = racesRes.data.data || []
    classes.value = classesRes.data.data || []
    spells.value = spellsRes.data.data || []
    console.log('D&D rules loaded:', races.value.length, 'races,', classes.value.length, 'classes,', spells.value.length, 'spells')
  } catch (e) {
    console.error('Failed to load D&D rules:', e)
  }
}

// 获取职业可选技能
function getAvailableSkills(charClass: string): typeof dndSkills {
  if (!charClass) return []
  // 先尝试直接匹配英文键名
  const className = charClass.toUpperCase()
  let key = classSkills[className] ? className : ''
  // 再尝试通过中文名映射
  if (!key) {
    key = classNameMap[charClass] || ''
  }
  const available = classSkills[key] || []
  return dndSkills.filter(s => available.includes(s.id))
}

// 计算熟练加值
function getProficiencyBonus(level: number): number {
  if (level >= 17) return 6
  if (level >= 13) return 5
  if (level >= 9) return 4
  if (level >= 5) return 3
  return 2
}

// 获取技能调整值
function getSkillBonus(skillId: string, char: any): number {
  const skill = dndSkills.find(s => s.id === skillId)
  if (!skill) return 0

  let abilityMod = 0
  switch (skill.ability) {
    case 'STR': abilityMod = getModifier(char?.strength) || 0; break
    case 'DEX': abilityMod = getModifier(char?.dexterity) || 0; break
    case 'INT': abilityMod = getModifier(char?.intelligence) || 0; break
    case 'WIS': abilityMod = getModifier(char?.wisdom) || 0; break
    case 'CHA': abilityMod = getModifier(char?.charisma) || 0; break
  }

  // 检查是否熟练
  const proficiency = char?.proficiencyJson ? JSON.parse(char.proficiencyJson) : []
  const proficient = proficiency.includes(skillId)
  if (proficient) {
    abilityMod += getProficiencyBonus(char?.level || 1)
  }

  return abilityMod
}

// 获取职业豁免熟练属性
function getClassSavingThrows(charClass: string): string[] {
  if (!charClass) return []
  const key = classNameMap[charClass] || charClass.toUpperCase()
  return classSavingThrows[key] || []
}

// 获取属性修正值（数值）
function getAbilityModifier(score: number | undefined): number {
  if (!score) return 0
  return Math.floor((score - 10) / 2)
}

// 获取豁免加值
function getSavingThrowBonus(char: any, ability: string): number {
  let mod = 0
  switch (ability) {
    case 'STR': mod = getAbilityModifier(char?.strength); break
    case 'DEX': mod = getAbilityModifier(char?.dexterity); break
    case 'CON': mod = getAbilityModifier(char?.constitution); break
    case 'INT': mod = getAbilityModifier(char?.intelligence); break
    case 'WIS': mod = getAbilityModifier(char?.wisdom); break
    case 'CHA': mod = getAbilityModifier(char?.charisma); break
  }
  // 检查是否熟练
  const saves = char?.savingThrows || []
  if (saves.includes(ability)) {
    mod += getProficiencyBonus(char?.level || 1)
  }
  return mod
}

// 计算被动感知
function calcPassivePerception(char: any): number {
  const wisMod = getAbilityModifier(char?.wisdom)
  const profBonus = char?.selectedSkills?.includes('PERCEPTION')
    ? getProficiencyBonus(char?.level || 1) : 0
  return 10 + wisMod + profBonus
}

// 计算先攻
function calcInitiative(char: any): number {
  return getAbilityModifier(char?.dexterity)
}

// 获取属性中文名称
function getAbilityName(ability: string): string {
  const names: Record<string, string> = {
    'STR': '力量', 'DEX': '敏捷', 'CON': '体质',
    'INT': '智力', 'WIS': '感知', 'CHA': '魅力'
  }
  return names[ability] || ability
}

// 判断技能是否可选
function isSkillSelected(skillId: string): boolean {
  const char = editingAiChar?.characterId ? editingAiChar : newAiChar
  return char?.selectedSkills?.includes(skillId) || false
}

// 法术列表（从后端 API 加载）
const spellOptions = computed(() => spells.value)

// 法术分组（基于 API 数据）
const spellGroups = computed(() => {
  const groups: Record<number, typeof spellOptions.value> = {}
  spells.value.forEach(spell => {
    if (!groups[spell.level]) groups[spell.level] = []
    groups[spell.level].push(spell)
  })
  return Object.entries(groups)
    .sort(([a], [b]) => Number(a) - Number(b))
    .map(([level, options]) => ({
      label: level === '0' ? '戏法' : `等级 ${level}`,
      options
    }))
})

// 判断职业是否能施法
function canCastSpells(charClass: string): boolean {
  if (!charClass) return false
  const spellcasters = ['CLERIC', 'DRUID', 'WIZARD', 'SORCERER', 'WARLOCK', 'BARD', 'PALADIN', 'RANGER']
  const key = classNameMap[charClass] || charClass.toUpperCase()
  return spellcasters.includes(key)
}

// 获取职业可选技能数量
function getSkillChoicesCount(charClass: string): number {
  if (!charClass) return 2
  const choices: Record<string, number> = {
    BARBARIAN: 2, BARD: 4, CLERIC: 2, DRUID: 2, FIGHTER: 2,
    MONK: 2, PALADIN: 2, RANGER: 3, ROGUE: 4, SORCERER: 2,
    WARLOCK: 2, WIZARD: 2
  }
  const key = classNameMap[charClass] || charClass.toUpperCase()
  return choices[key] || 2
}

// 检查是否可以再选技能
function canSelectMoreSkills(char: any): boolean {
  if (!char?.characterClass) return false
  const max = getSkillChoicesCount(char.characterClass)
  const current = char?.selectedSkills?.length || 0
  return current < max
}

function getAiTypeLabel(type?: string) {
  switch (type) {
    case 'DM': return 'DM'
    case 'PARTNER': return '伙伴'
    case 'ENEMY': return '敌人'
    case 'NEUTRAL': return '中立'
    case 'PLAYER': return '主角'
    default: return type || ''
  }
}

function canEditAiChar(char: AiCharacter) {
  if (char.source === 'PRESET' && (char.characterType === 'ENEMY' || char.characterType === 'NEUTRAL')) {
    return false
  }
  return true
}

function canDeleteAiChar(char: AiCharacter) {
  return char.source === 'USER' || !char.source
}

function canSummon(char: AiCharacter) {
  // DM、主角、伙伴都可以召唤，敌人和中立不能召唤
  return ['DM', 'PLAYER', 'PARTNER'].includes(char.characterType || '')
}

async function loadAiChars() {
  try {
    const res = await aiCharacterApi.getAll()
    aiChars.value = res.data.data || []
  } catch (e) {
    ElMessage.error('加载AI角色失败')
  }
}

function filterAiChars() {
  // 使用 computed 自动过滤
}

async function handlePhaseChange(phase: string) {
  if (!phase) {
    aiFilterType.value = ''
    await loadAiChars()
    return
  }
  // 类型筛选（DM/主角/伙伴/敌人/中立）
  if (['DM', 'PLAYER', 'PARTNER', 'ENEMY', 'NEUTRAL'].includes(phase)) {
    aiFilterType.value = phase
    await loadAiChars()
    return
  }
  // 剧情阶段推荐
  try {
    const res = await aiCharacterApi.recommend(phase)
    aiChars.value = res.data.data || []
  } catch (e) {
    ElMessage.error('加载推荐角色失败')
  }
}

// 召唤 AI 角色到当前冒险
const showSummonDialog = ref(false)
const summonChar = ref<AiCharacter | null>(null)

function summonAiChar(char: AiCharacter) {
  summonChar.value = char
  showSummonDialog.value = true
}

async function confirmSummon() {
  if (!summonChar.value) return
  try {
    // 根据 AI 角色类型映射到 DND 角色类型
    const charTypeMap: Record<string, string> = {
      'DM': 'DM',
      'PLAYER': 'PLAYER',
      'PARTNER': 'PARTNER'
    }
    const dndType = charTypeMap[summonChar.value.characterType || 'PARTNER'] || 'PARTNER'
    
    const charData = {
      type: dndType,
      name: summonChar.value.name,
      race: summonChar.value.race,
      characterClass: summonChar.value.characterClass,
      level: summonChar.value.level || 1,
      systemPrompt: summonChar.value.systemPrompt,
      description: summonChar.value.personality,
      backstory: summonChar.value.backstory,
      strength: summonChar.value.strength || 10,
      dexterity: summonChar.value.dexterity || 10,
      constitution: summonChar.value.constitution || 10,
      intelligence: summonChar.value.intelligence || 10,
      wisdom: summonChar.value.wisdom || 10,
      charisma: summonChar.value.charisma || 10,
      maxHp: summonChar.value.maxHp || 10,
      armorClass: summonChar.value.armorClass || 10,
      currentHp: summonChar.value.maxHp || 10,
      gold: 0
    }
    
    await request.post('/dnd/characters', charData)
    ElMessage.success(`「${summonChar.value.name}」已召唤到 DND 角色列表`)
    showSummonDialog.value = false
    await dndStore.loadCharacters()
  } catch (e: any) {
    ElMessage.error(e.message || '召唤失败')
  }
}

function editAiChar(char: AiCharacter) {
  editingAiChar.value = { ...char }
  // 解析 skills JSON 字符串为 selectedSkills 数组
  if (char.skills && typeof char.skills === 'string') {
    try {
      editingAiChar.value.selectedSkills = JSON.parse(char.skills)
    } catch {
      editingAiChar.value.selectedSkills = []
    }
  } else {
    editingAiChar.value.selectedSkills = char.skills || []
  }
  // 解析 knownSpells JSON 字符串
  if (char.knownSpells && typeof char.knownSpells === 'string') {
    try {
      editingAiChar.value.knownSpells = JSON.parse(char.knownSpells)
    } catch {
      editingAiChar.value.knownSpells = []
    }
  } else {
    editingAiChar.value.knownSpells = char.knownSpells || []
  }
  if (char.characterType === 'DM') {
    dmForm.value = parseDmFields(char.systemPrompt || '')
  } else {
    dmForm.value = getDefaultDmForm()
  }
  showAiCreateDialog.value = true
}

async function deleteAiChar(char: AiCharacter) {
  try {
    await ElMessageBox.confirm(`确定删除角色「${char.name}」吗？`, '删除确认')
    await aiCharacterApi.delete(char.characterId!)
    ElMessage.success('删除成功')
    await loadAiChars()
  } catch (e: any) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

// 同步AI角色到DND角色
function canSyncToDnd(char: AiCharacter) {
  // 用户角色和预设伙伴可以同步，敌人和中立不行
  return char.source !== 'PRESET' || ['DM', 'PLAYER', 'PARTNER'].includes(char.characterType || '')
}

async function syncAiCharToDnd(char: AiCharacter) {
  try {
    const res = await aiCharacterApi.syncToDnd(char.characterId!)
    const data = res.data.data || res.data
    ElMessage.success(data.message || '同步成功')
    await dndStore.loadCharacters() // 刷新DND角色列表
  } catch (e: any) {
    ElMessage.error(e.message || '同步失败')
  }
}

// 同步DND角色到AI角色库
async function syncCharToAi(characterId: string) {
  try {
    const res = await request.post(`/dnd/characters/${characterId}/sync-to-ai`)
    ElMessage.success(res.data.message || '同步成功')
    await loadAiChars() // 刷新AI角色库
  } catch (e: any) {
    ElMessage.error(e.message || '同步失败')
  }
}

async function saveAiChar() {
  try {
    const target = editingAiChar.value?.characterId ? editingAiChar.value : newAiChar.value
    // 将数组字段转换回 JSON 字符串
    if (target?.selectedSkills && Array.isArray(target.selectedSkills)) {
      target.skills = JSON.stringify(target.selectedSkills)
    }
    if (target?.knownSpells && Array.isArray(target.knownSpells)) {
      target.knownSpells = JSON.stringify(target.knownSpells)
    }
    // 新增字段：数组转 JSON 字符串
    if (target?.savingThrows && Array.isArray(target.savingThrows)) {
      target.savingThrows = JSON.stringify(target.savingThrows)
    }
    if (target?.languages && Array.isArray(target.languages)) {
      target.languages = JSON.stringify(target.languages)
    }
    if (target?.toolProficiencies && Array.isArray(target.toolProficiencies)) {
      target.toolProficiencies = JSON.stringify(target.toolProficiencies)
    }
    if (target?.weaponProficiencies && Array.isArray(target.weaponProficiencies)) {
      target.weaponProficiencies = JSON.stringify(target.weaponProficiencies)
    }
    if (target?.armorProficiencies && Array.isArray(target.armorProficiencies)) {
      target.armorProficiencies = JSON.stringify(target.armorProficiencies)
    }
    // DM 类型：从词条字段构建 systemPrompt
    if (target?.characterType === 'DM') {
      target.systemPrompt = buildDmSystemPrompt(dmForm.value, target.name || 'DM', target)
    }
    if (editingAiChar.value?.characterId) {
      await aiCharacterApi.update(editingAiChar.value.characterId, editingAiChar.value)
      ElMessage.success('保存成功')
    } else {
      await aiCharacterApi.create(newAiChar.value)
      ElMessage.success('创建成功')
    }
    showAiCreateDialog.value = false
    editingAiChar.value = null
    newAiChar.value = {
      name: '', race: '', characterClass: '', level: 1, alignment: '',
      characterType: 'PARTNER', description: '', personality: '', backstory: '', equipment: '', systemPrompt: '',
      strength: 10, dexterity: 10, constitution: 10, intelligence: 10, wisdom: 10, charisma: 10,
      maxHp: 10, armorClass: 10, speed: '30ft.', knownSpells: '', selectedSkills: [],
      background: '', languages: [], toolProficiencies: [], weaponProficiencies: [],
      armorProficiencies: [], savingThrows: [], hitDice: 'd8',
      spellcastingAbility: '', spellSaveDc: 10, spellAttackBonus: 0,
      initiativeBonus: 0, passivePerception: 10
    }
    dmForm.value = getDefaultDmForm()
    await loadAiChars()
  } catch (e: any) {
    ElMessage.error(e.message || '保存失败')
  }
}

// 初始化加载 AI 角色和 D&D 规则数据
onMounted(() => {
  loadAiChars()
  loadDndRules()
  dndStore.loadCharacters() // 加载 DND 角色列表
})
</script>

<style scoped>
.dnd-chars-view {
  padding: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--bg-primary);
  overflow-y: auto;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 24px 16px;
  border-bottom: 1px solid var(--border-color);
  flex-shrink: 0;
}

.page-title {
  display: flex;
  align-items: center;
  gap: 12px;
}

.page-title h2 {
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
  margin: 0;
}

.back-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 8px;
  background: var(--hover-bg);
  border: 1px solid var(--border-color);
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.15s;
}

.back-btn:hover { color: var(--primary); border-color: var(--primary); }

.page-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

/* Tab 切换 */
.tab-switch {
  display: flex;
  gap: 4px;
  background: var(--bg-secondary);
  padding: 4px;
  border-radius: 10px;
}

.tab-switch button {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border: none;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  background: transparent;
  color: var(--text-secondary);
  transition: all 0.2s;
}

.tab-switch button:hover {
  color: var(--text-primary);
}

.tab-switch button.active {
  background: var(--bg-primary);
  color: var(--primary);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

/* AI 角色库 */
.ai-chars-section {
  padding: 16px 24px;
}

/* AI角色创建表单 - 六维属性 */
.ability-grid-section {
  margin: 12px 0;
  padding: 12px;
  background: var(--bg-secondary);
  border-radius: 8px;
}

.section-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  gap: 8px;
}

/* DM 特有样式 */
.dm-section {
  margin-bottom: 20px;
  padding: 16px;
  background: var(--bg-secondary);
  border-radius: 10px;
  border: 1px solid var(--border-color);
}
.dm-section .section-title {
  margin-bottom: 12px;
}
.dm-title {
  color: #a78bfa;
  font-size: 14px;
  border-bottom: 1px solid #a78bfa33;
  padding-bottom: 8px;
}
.dm-tip {
  font-size: 11px;
  color: var(--text-secondary);
  margin-top: 4px;
  line-height: 1.4;
}
.dm-prompt-input :deep(.el-textarea__inner) {
  font-size: 12px;
  font-family: 'Consolas', 'Monaco', monospace;
  color: var(--text-secondary);
  background: var(--bg-secondary);
}

/* 技能熟练选择 */
.skill-section {
  margin: 16px 0;
  padding: 12px;
  background: var(--bg-secondary);
  border-radius: 8px;
}

.skill-hint {
  font-size: 12px;
  color: var(--text-secondary);
  font-weight: normal;
}

.skill-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.skill-checkbox {
  margin-right: 0;
}

.skill-checkbox .el-checkbox__label {
  padding-left: 6px;
  font-size: 13px;
}

.skill-name {
  color: var(--text-primary);
}

.skill-ability {
  color: var(--text-tertiary);
  font-size: 11px;
  margin-left: 4px;
}

/* 法术选择 */
.spell-section {
  margin: 16px 0;
  padding: 12px;
  background: var(--bg-secondary);
  border-radius: 8px;
}

.spell-grid {
  margin-top: 8px;
}

.spell-school {
  float: right;
  color: var(--text-tertiary);
  font-size: 11px;
}

.section-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary);
  margin-bottom: 12px;
  padding-left: 4px;
}

.ability-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.ability-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 8px;
  background: var(--bg-primary);
  border-radius: 6px;
  border: 1px solid var(--border-color);
}

.ability-label {
  font-size: 11px;
  font-weight: 600;
  color: var(--text-secondary);
}

.ability-mod {
  font-size: 12px;
  font-weight: 600;
  color: var(--primary);
  min-width: 30px;
  text-align: center;
}

.ai-header-actions {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.ai-chars-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 12px;
}

.ai-char-card {
  background: var(--panel-bg);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  overflow: hidden;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.ai-char-card:hover {
  border-color: var(--primary);
}

.ai-char-card.dm { border-left: 3px solid #a78bfa; }
.ai-char-card.player { border-left: 3px solid #3b82f6; }
.ai-char-card.partner { border-left: 3px solid #34d399; }
.ai-char-card.enemy { border-left: 3px solid #f87171; }
.ai-char-card.neutral { border-left: 3px solid #fbbf24; }

.ai-char-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: var(--bg-secondary);
}

.ai-avatar {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: var(--primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  font-weight: 700;
  color: white;
  overflow: hidden;
}

.ai-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.ai-info {
  flex: 1;
}

.ai-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  display: block;
}

.ai-tags {
  display: flex;
  gap: 6px;
  margin-top: 4px;
}

.ai-tag {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 4px;
  font-weight: 500;
}

.ai-tag.dm { background: rgba(167, 139, 250, 0.2); color: #a78bfa; }
.ai-tag.player { background: rgba(59, 130, 246, 0.2); color: #3b82f6; }
.ai-tag.partner { background: rgba(52, 211, 153, 0.2); color: #34d399; }
.ai-tag.enemy { background: rgba(248, 113, 113, 0.2); color: #f87171; }
.ai-tag.neutral { background: rgba(251, 191, 36, 0.2); color: #fbbf24; }
.ai-tag.preset { background: var(--bg-secondary); color: var(--text-secondary); }

.ai-char-body {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  cursor: pointer;
}

.ai-basic {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: var(--text-secondary);
}

.ai-expand-hint {
  color: var(--text-secondary);
}

.ai-char-detail {
  padding: 12px;
  border-top: 1px solid var(--border-color);
  background: var(--bg-secondary);
}

.detail-row {
  font-size: 12px;
  color: var(--text-secondary);
  margin-bottom: 6px;
  line-height: 1.4;
}

.detail-row span {
  color: var(--text-primary);
  font-weight: 500;
}

.detail-actions {
  display: flex;
  gap: 8px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--border-color);
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: var(--text-secondary);
}

.empty-state p {
  font-size: 16px;
  margin-bottom: 8px;
}

.empty-state span {
  font-size: 13px;
}

.create-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid;
}

.create-btn.dm {
  background: rgba(167, 139, 250, 0.1);
  border-color: rgba(167, 139, 250, 0.3);
  color: #a78bfa;
}
.create-btn.dm:hover { background: rgba(167, 139, 250, 0.2); }

.create-btn.npc {
  background: rgba(52, 211, 153, 0.1);
  border-color: rgba(52, 211, 153, 0.3);
  color: #34d399;
}
.create-btn.npc:hover { background: rgba(52, 211, 153, 0.2); }

.create-btn.player {
  background: rgba(59, 130, 246, 0.1);
  border-color: rgba(59, 130, 246, 0.3);
}
</style>

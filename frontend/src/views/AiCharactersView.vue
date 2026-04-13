<template>
  <div class="ai-characters-view">
    <div class="header">
      <h2>AI角色库</h2>
      <div class="header-actions">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索角色..."
          prefix-icon="Search"
          clearable
          style="width: 200px"
          @input="handleSearch"
        />
        <el-select v-model="filterType" placeholder="角色类型" clearable style="width: 120px" @change="loadCharacters">
          <el-option label="全部" value="" />
          <el-option label="伙伴" value="PARTNER" />
          <el-option label="敌人" value="ENEMY" />
          <el-option label="中立" value="NEUTRAL" />
        </el-select>
        <el-select v-model="filterPhase" placeholder="剧情推荐" clearable style="width: 140px" @change="handlePhaseChange">
          <el-option label="推荐伙伴" value="PARTNER" />
          <el-option label="序章推荐" value="PROLOGUE" />
          <el-option label="战斗推荐" value="COMBAT" />
          <el-option label="社交推荐" value="SOCIAL" />
          <el-option label="悬疑推荐" value="MYSTERY" />
        </el-select>
        <el-button type="primary" @click="showCreateDialog = true">创建角色</el-button>
      </div>
    </div>

    <!-- 角色卡片列表 -->
    <div class="character-grid">
      <el-card
        v-for="char in filteredCharacters"
        :key="char.characterId"
        class="character-card"
        :class="{ 'is-enemy': char.characterType === 'ENEMY', 'is-neutral': char.characterType === 'NEUTRAL' }"
        shadow="hover"
      >
        <template #header>
          <div class="card-header">
            <div class="avatar-name">
              <el-avatar :size="40" :src="char.avatar" icon="User" />
              <div class="name-info">
                <span class="name">{{ char.name }}</span>
                <div class="tags">
                  <el-tag size="small" :type="getTypeColor(char.characterType)">
                    {{ getTypeLabel(char.characterType) }}
                  </el-tag>
                  <el-tag v-if="char.source === 'PRESET'" size="small" type="info">预设</el-tag>
                </div>
              </div>
            </div>
          </div>
        </template>

        <div class="card-body">
          <!-- 基础信息 -->
          <div class="basic-info">
            <div class="info-row">
              <span class="label">种族：</span>
              <span>{{ char.race || '未知' }}</span>
            </div>
            <div class="info-row">
              <span class="label">职业：</span>
              <span>{{ char.characterClass || '未知' }}</span>
            </div>
            <div class="info-row">
              <span class="label">等级：</span>
              <span>LVL {{ char.level || 1 }}</span>
            </div>
            <div class="info-row">
              <span class="label">阵营：</span>
              <span>{{ char.alignment || '中立' }}</span>
            </div>
          </div>

          <!-- 六维属性 -->
          <div class="abilities-grid" v-if="char.strength">
            <div class="ability">
              <span class="ability-name">STR</span>
              <span class="ability-value">{{ char.strength }}</span>
            </div>
            <div class="ability">
              <span class="ability-name">DEX</span>
              <span class="ability-value">{{ char.dexterity }}</span>
            </div>
            <div class="ability">
              <span class="ability-name">CON</span>
              <span class="ability-value">{{ char.constitution }}</span>
            </div>
            <div class="ability">
              <span class="ability-name">INT</span>
              <span class="ability-value">{{ char.intelligence }}</span>
            </div>
            <div class="ability">
              <span class="ability-name">WIS</span>
              <span class="ability-value">{{ char.wisdom }}</span>
            </div>
            <div class="ability">
              <span class="ability-name">CHA</span>
              <span class="ability-value">{{ char.charisma }}</span>
            </div>
          </div>

          <!-- 战斗属性 -->
          <div class="combat-info">
            <el-tag type="danger">HP: {{ char.maxHp || 10 }}</el-tag>
            <el-tag>AC: {{ char.armorClass || 10 }}</el-tag>
            <el-tag type="info">速度: {{ char.speed || '30ft.' }}</el-tag>
          </div>

          <!-- 性格描述 -->
          <div class="personality" v-if="char.personality">
            <p>{{ char.personality }}</p>
          </div>
        </div>

        <template #footer>
          <div class="card-footer">
            <el-button size="small" @click="viewDetail(char)">详情</el-button>
            <!-- 权限控制：敌人/中立预设角色禁用编辑 -->
            <el-button
              size="small"
              type="warning"
              :disabled="!canEdit(char)"
              @click="handleEdit(char)"
            >
              编辑
            </el-button>
            <!-- 删除按钮：仅用户创建的角色可删除 -->
            <el-button
              size="small"
              type="danger"
              :disabled="!canDelete(char)"
              @click="handleDelete(char)"
            >
              删除
            </el-button>
            <el-button size="small" type="primary" @click="summonCharacter(char)">召唤</el-button>
          </div>
        </template>
      </el-card>
    </div>

    <!-- 空状态 -->
    <el-empty v-if="filteredCharacters.length === 0" description="暂无角色" />

    <!-- 角色详情对话框 -->
    <el-dialog v-model="detailDialogVisible" :title="selectedChar?.name" width="700px">
      <div v-if="selectedChar" class="detail-content">
        <!-- 详细信息 -->
        <el-descriptions :column="2" border>
          <el-descriptions-item label="种族">{{ selectedChar.race }}</el-descriptions-item>
          <el-descriptions-item label="职业">{{ selectedChar.characterClass }}</el-descriptions-item>
          <el-descriptions-item label="等级">{{ selectedChar.level }}</el-descriptions-item>
          <el-descriptions-item label="阵营">{{ selectedChar.alignment }}</el-descriptions-item>
          <el-descriptions-item label="HP">{{ selectedChar.maxHp }}</el-descriptions-item>
          <el-descriptions-item label="AC">{{ selectedChar.armorClass }}</el-descriptions-item>
        </el-descriptions>

        <!-- 六维属性 -->
        <h4>属性</h4>
        <div class="detail-abilities">
          <el-tag>力量 {{ selectedChar.strength }}</el-tag>
          <el-tag>敏捷 {{ selectedChar.dexterity }}</el-tag>
          <el-tag>体质 {{ selectedChar.constitution }}</el-tag>
          <el-tag>智力 {{ selectedChar.intelligence }}</el-tag>
          <el-tag>感知 {{ selectedChar.wisdom }}</el-tag>
          <el-tag>魅力 {{ selectedChar.charisma }}</el-tag>
        </div>

        <!-- 性格 -->
        <h4>性格</h4>
        <p>{{ selectedChar.personality || '暂无描述' }}</p>

        <!-- 背景 -->
        <h4>背景故事</h4>
        <p>{{ selectedChar.backstory || '暂无背景' }}</p>

        <!-- 技能 -->
        <h4>技能</h4>
        <div class="skill-list">
          <el-tag v-for="(skill, idx) in parsedAbilities" :key="idx" style="margin: 4px">
            {{ skill.name }}: {{ skill.desc }}
          </el-tag>
          <span v-if="parsedAbilities.length === 0">暂无技能</span>
        </div>

        <!-- 装备 -->
        <h4>装备</h4>
        <p>{{ selectedChar.equipment || '暂无装备' }}</p>
      </div>
      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
        <el-button type="primary" @click="summonCharacter(selectedChar!)">召唤此角色</el-button>
      </template>
    </el-dialog>

    <!-- 创建/编辑角色对话框 -->
    <el-dialog v-model="showCreateDialog" :title="isEditing ? '编辑AI角色' : '创建AI角色'" width="700px">
      <el-form :model="newChar" label-width="90px" class="character-form">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="角色名" required>
              <el-input v-model="newChar.name" placeholder="输入角色名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="角色类型" required>
              <el-select v-model="newChar.characterType" style="width: 100%">
                <el-option label="伙伴" value="PARTNER" />
                <el-option label="敌人" value="ENEMY" />
                <el-option label="中立" value="NEUTRAL" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="种族">
              <el-select v-model="newChar.race" placeholder="选择种族" style="width: 100%" filterable allow-create>
                <el-option label="人类" value="人类" />
                <el-option label="精灵" value="精灵" />
                <el-option label="矮人" value="矮人" />
                <el-option label="半身人" value="半身人" />
                <el-option label="侏儒" value="侏儒" />
                <el-option label="兽人" value="兽人" />
                <el-option label="龙裔" value="龙裔" />
                <el-option label="半身orc" value="半身orc" />
                <el-option label="提夫林" value="提夫林" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="职业">
              <el-select v-model="newChar.characterClass" placeholder="选择职业" style="width: 100%" filterable allow-create>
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

        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="等级">
              <el-input-number v-model="newChar.level" :min="1" :max="20" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="阵营">
              <el-select v-model="newChar.alignment" style="width: 100%">
                <el-option label="守善" value="守善" />
                <el-option label="中立善" value="中立善" />
                <el-option label="混乱善" value="混乱善" />
                <el-option label="守序中立" value="守序中立" />
                <el-option label="绝对中立" value="绝对中立" />
                <el-option label="混乱中立" value="混乱中立" />
                <el-option label="守序恶" value="守序恶" />
                <el-option label="中立恶" value="中立恶" />
                <el-option label="混乱恶" value="混乱恶" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="HP">
              <el-input-number v-model="newChar.maxHp" :min="1" :max="999" />
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 六维属性编辑 -->
        <el-divider content-position="left">六维属性</el-divider>
        <el-row :gutter="16">
          <el-col :span="4">
            <el-form-item label="力量" label-width="60px">
              <el-input-number v-model="newChar.strength" :min="1" :max="30" size="small" />
            </el-form-item>
          </el-col>
          <el-col :span="4">
            <el-form-item label="敏捷" label-width="60px">
              <el-input-number v-model="newChar.dexterity" :min="1" :max="30" size="small" />
            </el-form-item>
          </el-col>
          <el-col :span="4">
            <el-form-item label="体质" label-width="60px">
              <el-input-number v-model="newChar.constitution" :min="1" :max="30" size="small" />
            </el-form-item>
          </el-col>
          <el-col :span="4">
            <el-form-item label="智力" label-width="60px">
              <el-input-number v-model="newChar.intelligence" :min="1" :max="30" size="small" />
            </el-form-item>
          </el-col>
          <el-col :span="4">
            <el-form-item label="感知" label-width="60px">
              <el-input-number v-model="newChar.wisdom" :min="1" :max="30" size="small" />
            </el-form-item>
          </el-col>
          <el-col :span="4">
            <el-form-item label="魅力" label-width="60px">
              <el-input-number v-model="newChar.charisma" :min="1" :max="30" size="small" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="护甲值AC">
              <el-input-number v-model="newChar.armorClass" :min="1" :max="30" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="速度">
              <el-input v-model="newChar.speed" placeholder="30ft." />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="性格设定">
          <el-input v-model="newChar.personality" type="textarea" :rows="2" placeholder="描述角色性格..." />
        </el-form-item>

        <el-form-item label="背景故事">
          <el-input v-model="newChar.backstory" type="textarea" :rows="3" placeholder="描述角色背景..." />
        </el-form-item>

        <el-form-item label="AI设定">
          <el-input v-model="newChar.systemPrompt" type="textarea" :rows="2" placeholder="AI角色扮演设定..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" @click="handleCreate">{{ isEditing ? '保存' : '创建' }}</el-button>
      </template>
    </el-dialog>

    <!-- 召唤对话框 -->
    <el-dialog v-model="showSummonDialog" title="召唤角色" width="500px">
      <div v-if="summonPreview" class="summon-preview">
        <p>即将召唤：<strong>{{ summonPreview.name }}</strong></p>
        <p class="summon-info">
          {{ summonPreview.race }} {{ summonPreview.characterClass }}
          <el-tag size="small" :type="getTypeColor(summonPreview.characterType)">
            {{ getTypeLabel(summonPreview.characterType) }}
          </el-tag>
        </p>
      </div>
      <el-form :model="summonForm" label-width="80px">
        <el-form-item label="目标冒险" required>
          <el-select v-model="summonForm.sessionId" placeholder="选择冒险" style="width: 100%">
            <el-option v-for="s in sessions" :key="s.sessionId" :label="s.title" :value="s.sessionId" />
          </el-select>
        </el-form-item>
        <el-form-item label="出场场景">
          <el-input v-model="summonForm.scene" type="textarea" :rows="3" placeholder="描述角色出场的场景..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showSummonDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSummon">召唤</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { aiCharacterApi, type AiCharacter } from '@/api'
import { dndApi } from '@/api'

const characters = ref<AiCharacter[]>([])
const searchKeyword = ref('')
const filterType = ref('')
const filterPhase = ref('')
const selectedChar = ref<AiCharacter | null>(null)
const detailDialogVisible = ref(false)
const showCreateDialog = ref(false)
const showSummonDialog = ref(false)
const sessions = ref<any[]>([])
const isEditing = ref(false)
const summonPreview = ref<AiCharacter | null>(null)

const newChar = ref<Partial<AiCharacter>>({
  characterType: 'PARTNER',
  level: 1,
  strength: 10,
  dexterity: 10,
  constitution: 10,
  intelligence: 10,
  wisdom: 10,
  charisma: 10,
  maxHp: 10,
  armorClass: 10,
  speed: '30ft.'
})

const summonForm = ref({
  characterId: '',
  sessionId: '',
  scene: ''
})

// 计算属性：判断是否可以编辑
function canEdit(char: AiCharacter) {
  // 预设角色中的敌人和中立角色不能编辑
  if (char.source === 'PRESET' && (char.characterType === 'ENEMY' || char.characterType === 'NEUTRAL')) {
    return false
  }
  return true
}

// 判断是否可以删除：仅用户创建的角色可删除
function canDelete(char: AiCharacter) {
  // 用户创建的角色可以删除
  return char.source === 'USER' || char.source === null || char.source === undefined
}

const filteredCharacters = computed(() => {
  let result = characters.value

  // 剧情阶段筛选
  if (filterPhase.value && filterPhase.value !== 'PARTNER') {
    // 如果选择了剧情推荐，保持原列表但高亮
    return result
  }
  if (filterType.value) {
    result = result.filter(c => c.characterType === filterType.value)
  }
  if (searchKeyword.value) {
    const kw = searchKeyword.value.toLowerCase()
    result = result.filter(c =>
      c.name.toLowerCase().includes(kw) ||
      c.race?.toLowerCase().includes(kw) ||
      c.characterClass?.toLowerCase().includes(kw)
    )
  }
  return result
})

const parsedAbilities = computed(() => {
  if (!selectedChar.value?.abilities) return []
  try {
    return JSON.parse(selectedChar.value.abilities)
  } catch {
    return []
  }
})

function getTypeColor(type: string) {
  switch (type) {
    case 'PARTNER': return 'success'
    case 'ENEMY': return 'danger'
    case 'NEUTRAL': return 'warning'
    default: return 'info'
  }
}

function getTypeLabel(type: string) {
  switch (type) {
    case 'PARTNER': return '伙伴'
    case 'ENEMY': return '敌人'
    case 'NEUTRAL': return '中立'
    default: return type
  }
}

async function loadCharacters() {
  try {
    const res = await aiCharacterApi.getAll()
    characters.value = res.data.data || []
  } catch (e) {
    ElMessage.error('加载角色失败')
  }
}

async function loadSessions() {
  try {
    const res = await dndApi.getSessions()
    sessions.value = res.data.data || []
  } catch (e) {
    console.error('加载冒险失败', e)
  }
}

function handleSearch() {
  // 实时搜索，不需要额外处理
}

// 剧情阶段筛选变化
async function handlePhaseChange(phase: string) {
  if (!phase || phase === 'PARTNER') {
    filterType.value = ''
    await loadCharacters()
    return
  }

  try {
    const res = await aiCharacterApi.recommend(phase)
    characters.value = res.data.data || []
  } catch (e) {
    ElMessage.error('加载推荐角色失败')
  }
}

function viewDetail(char: AiCharacter) {
  selectedChar.value = char
  detailDialogVisible.value = true
}

function summonCharacter(char: AiCharacter) {
  summonPreview.value = char
  summonForm.value.characterId = char.characterId
  summonForm.value.scene = `一阵光芒闪烁，${char.name}出现在冒险中。`
  showSummonDialog.value = true
}

function handleEdit(char: AiCharacter) {
  isEditing.value = true
  newChar.value = { ...char }
  showCreateDialog.value = true
}

// 删除角色
async function handleDelete(char: AiCharacter) {
  try {
    await ElMessageBox.confirm(
      `确定要删除角色「${char.name}」吗？此操作不可恢复。`,
      '删除确认',
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await aiCharacterApi.delete(char.characterId!)
    ElMessage.success('删除成功')
    loadCharacters()
  } catch (e: any) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || '删除失败')
    }
  }
}

function resetNewChar() {
  newChar.value = {
    characterType: 'PARTNER',
    level: 1,
    strength: 10,
    dexterity: 10,
    constitution: 10,
    intelligence: 10,
    wisdom: 10,
    charisma: 10,
    maxHp: 10,
    armorClass: 10,
    speed: '30ft.'
  }
  isEditing.value = false
}

async function handleCreate() {
  if (!newChar.value.name) {
    ElMessage.warning('请输入角色名')
    return
  }

  try {
    if (isEditing.value) {
      await aiCharacterApi.update(newChar.value.characterId!, newChar.value)
      ElMessage.success('保存成功')
    } else {
      await aiCharacterApi.create(newChar.value)
      ElMessage.success('创建成功')
    }
    showCreateDialog.value = false
    resetNewChar()
    loadCharacters()
  } catch (e: any) {
    ElMessage.error(e.message || (isEditing.value ? '保存失败' : '创建失败'))
  }
}

// 召唤角色到DND冒险（方案B）
async function handleSummon() {
  if (!summonForm.value.sessionId) {
    ElMessage.warning('请选择冒险')
    return
  }

  try {
    // 使用新的召唤接口（方案B）
    const res = await aiCharacterApi.summonToSession(
      summonForm.value.characterId,
      summonForm.value.sessionId,
      summonForm.value.scene
    )

    const data = res.data.data
    ElMessage.success(`${summonPreview.value?.name} 已成功召唤到冒险中！`)
    showSummonDialog.value = false

    // 显示入场剧情
    if (data.entranceStory) {
      ElMessage.info({
        message: data.entranceStory.substring(0, 50) + '...',
        duration: 5000
      })
    }
  } catch (e: any) {
    ElMessage.error(e.message || '召唤失败')
  }
}

onMounted(() => {
  loadCharacters()
  loadSessions()
})
</script>

<style scoped>
.ai-characters-view {
  padding: 20px;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.header h2 {
  margin: 0;
}

.header-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.character-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 20px;
}

.character-card {
  transition: transform 0.2s;
}

.character-card:hover {
  transform: translateY(-4px);
}

.character-card.is-enemy {
  border-color: #f56c6c;
}

.character-card.is-neutral {
  border-color: #e6a23c;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.avatar-name {
  display: flex;
  align-items: center;
  gap: 12px;
}

.name-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.tags {
  display: flex;
  gap: 4px;
}

.name {
  font-weight: bold;
  font-size: 16px;
}

.card-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.basic-info {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px;
  font-size: 13px;
}

.label {
  color: #909399;
}

.abilities-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 4px;
}

.ability {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 4px;
  background: #f5f7fa;
  border-radius: 4px;
}

.ability-name {
  font-size: 11px;
  color: #909399;
}

.ability-value {
  font-weight: bold;
  font-size: 14px;
}

.combat-info {
  display: flex;
  gap: 8px;
}

.personality {
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.detail-content h4 {
  margin: 16px 0 8px;
  color: #303133;
}

.detail-abilities {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.skill-list {
  display: flex;
  flex-wrap: wrap;
}

.character-form :deep(.el-form-item) {
  margin-bottom: 14px;
}

.summon-preview {
  background: #f5f7fa;
  padding: 12px 16px;
  border-radius: 8px;
  margin-bottom: 16px;
}

.summon-preview p {
  margin: 4px 0;
}

.summon-info {
  color: #606266;
  font-size: 13px;
  display: flex;
  align-items: center;
  gap: 8px;
}
</style>

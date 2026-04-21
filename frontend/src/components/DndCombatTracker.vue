<template>
  <div class="combat-tracker" :class="{ 'is-open': isOpen, 'is-active': combat?.status === 'ACTIVE', 'compact-mode': compact }">
    <!-- 非紧凑模式显示战斗头部 -->
    <div v-if="!compact" class="combat-header" @click="togglePanel">
      <div class="header-left">
        <div class="combat-icon" :class="{ 'active': combat?.status === 'ACTIVE' }">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z"/>
            <polyline points="14,2 14,8 20,8"/>
            <line x1="9" y1="15" x2="15" y2="15"/>
          </svg>
        </div>
        <div class="header-info">
          <span class="combat-title">{{ combat?.combatName || '战斗追踪' }}</span>
          <span class="combat-round" v-if="combat?.status === 'ACTIVE'">
            第 {{ combat?.currentRound }} 轮
          </span>
        </div>
      </div>
      <div class="header-right">
        <span v-if="combat?.status === 'ACTIVE'" class="status-badge active">进行中</span>
        <span v-else-if="combat?.status === 'PAUSED'" class="status-badge paused">暂停</span>
        <svg class="chevron" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <polyline points="6,9 12,15 18,9"/>
        </svg>
      </div>
    </div>

    <!-- 战斗内容 -->
    <div class="combat-content" v-show="compact || isOpen">
      <!-- 无战斗时显示开始按钮 -->
      <div v-if="!combat" class="no-combat">
        <button class="start-btn" @click="showStartDialog = true">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polygon points="5,3 19,12 5,21 5,3"/>
          </svg>
          开始战斗
        </button>
      </div>

      <!-- 有战斗时 -->
      <div v-else class="combat-active">
        <!-- 战斗控制按钮 -->
        <div class="combat-controls">
          <button
            v-if="combat.status === 'ACTIVE'"
            class="control-btn next-turn"
            @click="nextTurn"
            :disabled="isLoading"
          >
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="9,18 15,12 9,6"/>
            </svg>
            下一回合
          </button>
          <button
            v-if="combat.status === 'ACTIVE'"
            class="control-btn pause"
            @click="pauseCombat"
            :disabled="isLoading"
          >
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <rect x="6" y="4" width="4" height="16"/>
              <rect x="14" y="4" width="4" height="16"/>
            </svg>
          </button>
          <button
            v-if="combat.status === 'PAUSED'"
            class="control-btn resume"
            @click="resumeCombat"
            :disabled="isLoading"
          >
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polygon points="5,3 19,12 5,21 5,3"/>
            </svg>
            继续
          </button>
          <button
            class="control-btn end"
            @click="endCombat"
            :disabled="isLoading"
          >
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <rect x="3" y="3" width="18" height="18" rx="2" ry="2"/>
            </svg>
            结束
          </button>
        </div>

        <!-- 先攻顺序 -->
        <div class="initiative-section">
          <div class="section-header">
            <span>先攻顺序</span>
            <button class="add-btn" @click="showAddParticipant = true" title="添加参与者">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <line x1="12" y1="5" x2="12" y2="19"/>
                <line x1="5" y1="12" x2="19" y2="12"/>
              </svg>
            </button>
          </div>
          <div class="initiative-list">
            <div
              v-for="(entry, index) in initiativeOrder"
              :key="entry.characterId"
              class="initiative-item"
              :class="{
                'is-active': entry.isActive,
                'has-acted': entry.hasActed && !entry.isActive,
                'is-defeated': entry.isDefeated,
                'is-current': combat.currentTurnIndex === index
              }"
            >
              <div class="turn-indicator">
                <span v-if="entry.isActive" class="turn-dot active"></span>
                <span v-else-if="entry.hasActed" class="turn-dot done"></span>
                <span v-else class="turn-dot pending"></span>
              </div>
              <div class="entry-order">{{ index + 1 }}</div>
              <div class="entry-info">
                <div class="entry-name">{{ entry.characterName }}</div>
                <div class="entry-initiative">{{ entry.totalInitiative }}</div>
              </div>
              <div class="entry-hp">
                <div class="hp-bar">
                  <div
                    class="hp-fill"
                    :style="{ width: getHpPercent(entry) + '%' }"
                    :class="{ 'low': getHpPercent(entry) < 30 }"
                  ></div>
                </div>
                <span class="hp-text">{{ entry.currentHp || 0 }} / {{ entry.maxHp || 0 }}</span>
              </div>
              <div class="entry-actions">
                <button class="hp-btn damage" @click="showDamageDialog(entry)" title="造成伤害">
                  <svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3">
                    <line x1="12" y1="5" x2="12" y2="19"/>
                  </svg>
                </button>
                <button class="hp-btn heal" @click="showHealDialog(entry)" title="治疗">
                  <svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3">
                    <line x1="12" y1="5" x2="12" y2="19"/>
                    <line x1="5" y1="12" x2="19" y2="12"/>
                  </svg>
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- 战斗统计 -->
        <div class="combat-stats" v-if="combatStats.totalRolls > 0">
          <div class="stat-item">
            <span class="stat-label">投掷</span>
            <span class="stat-value">{{ combatStats.totalRolls }}</span>
          </div>
          <div class="stat-item">
            <span class="stat-label">伤害</span>
            <span class="stat-value damage">{{ combatStats.totalDamage }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 开始战斗对话框 -->
    <el-dialog v-model="showStartDialog" title="开始战斗" width="400px">
      <div class="dialog-form">
        <div class="form-item">
          <label>战斗名称</label>
          <input type="text" v-model="startForm.combatName" placeholder="例如: 遭遇战 - 哥布林营地" />
        </div>
        <div class="form-item">
          <label>参与者</label>
          <div class="participant-select">
            <div
              v-for="ch in availableCharacters"
              :key="ch.characterId"
              class="participant-option"
              :class="{ 'selected': startForm.participantIds.includes(ch.characterId) }"
              @click="toggleParticipant(ch.characterId)"
            >
              <span class="option-name">{{ ch.name }}</span>
              <span class="option-type">{{ ch.type }}</span>
            </div>
          </div>
        </div>
        <div class="form-item">
          <label>战斗类型</label>
          <select v-model="startForm.combatType">
            <option value="NORMAL">普通战斗</option>
            <option value="AMBUSH">遭遇战</option>
            <option value="BOSS">Boss战</option>
          </select>
        </div>
      </div>
      <template #footer>
        <button class="dialog-btn cancel" @click="showStartDialog = false">取消</button>
        <button class="dialog-btn confirm" @click="startCombat" :disabled="!canStartCombat">开始战斗</button>
      </template>
    </el-dialog>

    <!-- 添加参与者对话框 -->
    <el-dialog v-model="showAddParticipant" title="添加参与者" width="350px">
      <div class="participant-select">
        <div
          v-for="ch in unaddedCharacters"
          :key="ch.characterId"
          class="participant-option"
          @click="addParticipant(ch.characterId)"
        >
          <span class="option-name">{{ ch.name }}</span>
        </div>
        <div v-if="unaddedCharacters.length === 0" class="no-participants">
          所有角色已在战斗中
        </div>
      </div>
    </el-dialog>

    <!-- HP修改对话框 -->
    <el-dialog v-model="showHpDialog" :title="hpDialogType === 'damage' ? '造成伤害' : '治疗'" width="300px">
      <div class="dialog-form">
        <div class="form-item">
          <label>{{ hpDialogType === 'damage' ? '伤害值' : '治疗值' }}</label>
          <input type="number" v-model.number="hpValue" min="0" />
        </div>
      </div>
      <template #footer>
        <button class="dialog-btn cancel" @click="showHpDialog = false">取消</button>
        <button class="dialog-btn confirm" @click="applyHpChange">{{ hpDialogType === 'damage' ? '造成伤害' : '治疗' }}</button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

interface InitiativeEntry {
  characterId: string
  characterName: string
  characterType: string
  initiative: number
  initiativeRoll: number
  totalInitiative: number
  isActive: boolean
  hasActed: boolean
  isDefeated: boolean
  currentHp: number
  maxHp: number
}

interface Combat {
  id: number
  sessionId: string
  combatName: string
  status: string
  currentRound: number
  currentTurnIndex: number
  initiativeOrder: string
  combatType: string
  totalRolls: number
  totalDamage: number
}

interface DndCharacter {
  characterId: string
  name: string
  type: string
}

const props = defineProps<{
  sessionId: string
  characters: DndCharacter[]
  compact?: boolean
}>()

const emit = defineEmits(['combat-change', 'turn-change'])

const isOpen = ref(props.compact ? true : true)
const combat = ref<Combat | null>(null)
const initiativeOrder = ref<InitiativeEntry[]>([])
const combatStats = ref<any>({})
const isLoading = ref(false)

// 对话框
const showStartDialog = ref(false)
const showAddParticipant = ref(false)
const showHpDialog = ref(false)
const hpDialogType = ref<'damage' | 'heal'>('damage')
const hpValue = ref(0)
const selectedEntry = ref<InitiativeEntry | null>(null)

// 开始战斗表单
const startForm = ref({
  combatName: '',
  participantIds: [] as string[],
  combatType: 'NORMAL'
})

// 可用角色（未在战斗中的）
const availableCharacters = computed(() => props.characters)
const unaddedCharacters = computed(() => {
  const addedIds = initiativeOrder.value.map(e => e.characterId)
  return props.characters.filter(c => !addedIds.includes(c.characterId))
})

const canStartCombat = computed(() => {
  return startForm.value.combatName.trim() && startForm.value.participantIds.length > 0
})

function toggleParticipant(id: string) {
  const idx = startForm.value.participantIds.indexOf(id)
  if (idx === -1) {
    startForm.value.participantIds.push(id)
  } else {
    startForm.value.participantIds.splice(idx, 1)
  }
}

function getHpPercent(entry: InitiativeEntry): number {
  if (!entry.maxHp) return 100
  return Math.max(0, (entry.currentHp / entry.maxHp) * 100)
}

function togglePanel() {
  isOpen.value = !isOpen.value
}

// 加载战斗数据
async function loadCombat() {
  if (!props.sessionId) return

  try {
    const res = await request.get(`/dnd/combat/${props.sessionId}`)
    if (res.data.code === 0 && res.data.data) {
      combat.value = res.data.data
      initiativeOrder.value = JSON.parse(combat.value.initiativeOrder || '[]')
      await loadStats()
    } else {
      combat.value = null
      initiativeOrder.value = []
    }
  } catch (error) {
    console.error('加载战斗失败:', error)
  }
}

async function loadStats() {
  if (!props.sessionId) return

  try {
    const res = await request.get(`/dnd/combat/${props.sessionId}/stats`)
    if (res.data.code === 0) {
      combatStats.value = res.data.data || {}
    }
  } catch (error) {
    console.error('加载统计失败:', error)
  }
}

// 战斗操作
async function startCombat() {
  if (!canStartCombat.value) return
  isLoading.value = true

  try {
    const res = await request.post('/dnd/combat/start', {
      sessionId: props.sessionId,
      combatName: startForm.value.combatName,
      participantIds: startForm.value.participantIds,
      combatType: startForm.value.combatType
    })

    if (res.data.code === 0) {
      ElMessage.success('战斗开始')
      showStartDialog.value = false
      startForm.value = { combatName: '', participantIds: [], combatType: 'NORMAL' }
      await loadCombat()
      emit('combat-change', combat.value)
    } else {
      ElMessage.error(res.data.message || '开始战斗失败')
    }
  } catch (error) {
    ElMessage.error('开始战斗失败')
  } finally {
    isLoading.value = false
  }
}

async function nextTurn() {
  isLoading.value = true
  try {
    const res = await request.post(`/dnd/combat/${props.sessionId}/next-turn`)
    if (res.data.code === 0) {
      combat.value = res.data.data
      initiativeOrder.value = JSON.parse(combat.value.initiativeOrder || '[]')
      emit('turn-change', initiativeOrder.value[combat.value.currentTurnIndex])
    }
  } catch (error) {
    ElMessage.error('切换回合失败')
  } finally {
    isLoading.value = false
  }
}

async function skipTurn() {
  isLoading.value = true
  try {
    const res = await request.post(`/dnd/combat/${props.sessionId}/skip-turn`)
    if (res.data.code === 0) {
      combat.value = res.data.data
      initiativeOrder.value = JSON.parse(combat.value.initiativeOrder || '[]')
    }
  } catch (error) {
    ElMessage.error('跳过回合失败')
  } finally {
    isLoading.value = false
  }
}

async function pauseCombat() {
  try {
    const res = await request.post(`/dnd/combat/${props.sessionId}/pause`)
    if (res.data.code === 0) {
      combat.value = res.data.data
      ElMessage.success('战斗已暂停')
    }
  } catch (error) {
    ElMessage.error('暂停失败')
  }
}

async function resumeCombat() {
  try {
    const res = await request.post(`/dnd/combat/${props.sessionId}/resume`)
    if (res.data.code === 0) {
      combat.value = res.data.data
      ElMessage.success('战斗继续')
    }
  } catch (error) {
    ElMessage.error('继续失败')
  }
}

async function endCombat() {
  try {
    const res = await request.post(`/dnd/combat/${props.sessionId}/end`)
    if (res.data.code === 0) {
      ElMessage.success('战斗结束')
      combat.value = null
      initiativeOrder.value = []
      emit('combat-change', null)
    }
  } catch (error) {
    ElMessage.error('结束战斗失败')
  }
}

async function addParticipant(characterId: string) {
  try {
    const res = await request.post(`/dnd/combat/${props.sessionId}/add-participant`, { characterId })
    if (res.data.code === 0) {
      combat.value = res.data.data
      initiativeOrder.value = JSON.parse(combat.value.initiativeOrder || '[]')
      showAddParticipant.value = false
      ElMessage.success('角色已加入战斗')
    }
  } catch (error) {
    ElMessage.error('添加参与者失败')
  }
}

function showDamageDialog(entry: InitiativeEntry) {
  selectedEntry.value = entry
  hpDialogType.value = 'damage'
  hpValue.value = 0
  showHpDialog.value = true
}

function showHealDialog(entry: InitiativeEntry) {
  selectedEntry.value = entry
  hpDialogType.value = 'heal'
  hpValue.value = 0
  showHpDialog.value = true
}

async function applyHpChange() {
  if (!selectedEntry.value || hpValue.value <= 0) return

  try {
    const url = hpDialogType.value === 'damage'
      ? `/dnd/combat/${props.sessionId}/hp`
      : `/dnd/combat/${props.sessionId}/heal`

    const res = await request.post(url, {
      characterId: selectedEntry.value.characterId,
      hpChange: hpDialogType.value === 'damage' ? -hpValue.value : hpValue.value,
      healing: hpDialogType.value === 'heal' ? hpValue.value : undefined
    })

    if (res.data.code === 0) {
      combat.value = res.data.data
      initiativeOrder.value = JSON.parse(combat.value.initiativeOrder || '[]')
      showHpDialog.value = false
      ElMessage.success(hpDialogType.value === 'damage' ? '伤害已应用' : '治疗已应用')
    }
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

// 监听sessionId变化
watch(() => props.sessionId, () => {
  loadCombat()
}, { immediate: true })
</script>

<style scoped>
.combat-tracker {
  background: var(--panel-bg, #1e1e2e);
  border: 1px solid var(--border-color, #3a3a4a);
  border-radius: 8px;
  overflow: hidden;
}

.combat-tracker.is-active {
  border-color: #e74c3c;
  box-shadow: 0 0 10px rgba(231, 76, 60, 0.2);
}

.combat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  cursor: pointer;
  user-select: none;
}

.combat-header:hover {
  background: rgba(255, 255, 255, 0.05);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.combat-icon {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 6px;
  color: var(--text-secondary, #888);
}

.combat-icon.active {
  background: rgba(231, 76, 60, 0.2);
  color: #e74c3c;
}

.header-info {
  display: flex;
  flex-direction: column;
}

.combat-title {
  font-weight: 600;
  color: var(--text-primary, #e0e0e0);
  font-size: 14px;
}

.combat-round {
  font-size: 11px;
  color: #e74c3c;
  font-weight: 500;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.status-badge {
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 10px;
  font-weight: 600;
  text-transform: uppercase;
}

.status-badge.active {
  background: rgba(231, 76, 60, 0.2);
  color: #e74c3c;
}

.status-badge.paused {
  background: rgba(253, 203, 110, 0.2);
  color: #fdcb6e;
}

.chevron {
  transition: transform 0.2s;
  color: var(--text-secondary, #888);
}

.combat-tracker.is-open .chevron {
  transform: rotate(180deg);
}

.combat-content {
  border-top: 1px solid var(--border-color, #3a3a4a);
  padding: 12px;
}

.no-combat {
  text-align: center;
  padding: 20px;
}

.start-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 20px;
  background: linear-gradient(135deg, #e74c3c, #c0392b);
  border: none;
  border-radius: 8px;
  color: white;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}

.start-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(231, 76, 60, 0.4);
}

.combat-controls {
  display: flex;
  gap: 6px;
  margin-bottom: 12px;
}

.control-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 12px;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid var(--border-color, #3a3a4a);
  border-radius: 6px;
  color: var(--text-primary, #e0e0e0);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.control-btn:hover:not(:disabled) {
  background: rgba(255, 255, 255, 0.15);
}

.control-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.control-btn.next-turn {
  background: rgba(231, 76, 60, 0.2);
  border-color: #e74c3c;
  color: #e74c3c;
}

.control-btn.end {
  margin-left: auto;
  background: rgba(45, 52, 54, 0.5);
}

.initiative-section {
  margin-bottom: 12px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11px;
  text-transform: uppercase;
  color: var(--text-secondary, #888);
  margin-bottom: 8px;
}

.add-btn {
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.1);
  border: none;
  border-radius: 4px;
  color: var(--text-secondary, #888);
  cursor: pointer;
}

.add-btn:hover {
  background: rgba(255, 255, 255, 0.2);
  color: var(--text-primary);
}

.initiative-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.initiative-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px;
  background: rgba(255, 255, 255, 0.03);
  border-radius: 6px;
  border: 1px solid transparent;
  transition: all 0.2s;
}

.initiative-item.is-current,
.initiative-item.is-active {
  background: rgba(231, 76, 60, 0.1);
  border-color: rgba(231, 76, 60, 0.3);
}

.initiative-item.has-acted {
  opacity: 0.6;
}

.initiative-item.is-defeated {
  opacity: 0.4;
  text-decoration: line-through;
}

.turn-indicator {
  width: 8px;
}

.turn-dot {
  display: block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.turn-dot.active {
  background: #e74c3c;
  box-shadow: 0 0 6px #e74c3c;
}

.turn-dot.done {
  background: #27ae60;
}

.turn-dot.pending {
  background: var(--border-color, #3a3a4a);
}

.entry-order {
  width: 20px;
  font-size: 11px;
  color: var(--text-secondary, #888);
  text-align: center;
}

.entry-info {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
}

.entry-name {
  font-weight: 500;
  color: var(--text-primary, #e0e0e0);
  font-size: 13px;
}

.entry-initiative {
  font-size: 11px;
  color: var(--text-secondary, #888);
  padding: 2px 6px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 4px;
}

.entry-hp {
  display: flex;
  align-items: center;
  gap: 6px;
  width: 100px;
}

.hp-bar {
  flex: 1;
  height: 6px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 3px;
  overflow: hidden;
}

.hp-fill {
  height: 100%;
  background: #27ae60;
  transition: width 0.3s;
}

.hp-fill.low {
  background: #e74c3c;
}

.hp-text {
  font-size: 10px;
  color: var(--text-secondary, #888);
  min-width: 50px;
}

.entry-actions {
  display: flex;
  gap: 4px;
}

.hp-btn {
  width: 22px;
  height: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.2s;
}

.hp-btn.damage {
  background: rgba(231, 76, 60, 0.2);
  color: #e74c3c;
}

.hp-btn.heal {
  background: rgba(39, 174, 96, 0.2);
  color: #27ae60;
}

.hp-btn:hover {
  transform: scale(1.1);
}

.combat-stats {
  display: flex;
  gap: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--border-color, #3a3a4a);
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.stat-label {
  font-size: 11px;
  color: var(--text-secondary, #888);
}

.stat-value {
  font-weight: 600;
  color: var(--text-primary, #e0e0e0);
}

.stat-value.damage {
  color: #e74c3c;
}

/* 对话框样式 */
.dialog-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.form-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form-item label {
  font-size: 12px;
  color: var(--text-secondary, #888);
}

.form-item input,
.form-item select {
  padding: 8px 10px;
  background: var(--input-bg, #2a2a3a);
  border: 1px solid var(--border-color, #3a3a4a);
  border-radius: 6px;
  color: var(--text-primary, #e0e0e0);
  font-size: 13px;
}

.participant-select {
  display: flex;
  flex-direction: column;
  gap: 4px;
  max-height: 200px;
  overflow-y: auto;
}

.participant-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 10px;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid var(--border-color, #3a3a4a);
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
}

.participant-option:hover {
  background: rgba(255, 255, 255, 0.08);
}

.participant-option.selected {
  background: rgba(108, 92, 231, 0.2);
  border-color: #6c5ce7;
}

.option-name {
  font-weight: 500;
  color: var(--text-primary, #e0e0e0);
}

.option-type {
  font-size: 10px;
  color: var(--text-secondary, #888);
  text-transform: uppercase;
}

.no-participants {
  text-align: center;
  color: var(--text-secondary, #888);
  padding: 20px;
  font-size: 13px;
}

.dialog-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 6px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.dialog-btn.cancel {
  background: rgba(255, 255, 255, 0.1);
  color: var(--text-primary, #e0e0e0);
}

.dialog-btn.confirm {
  background: #6c5ce7;
  color: white;
}

.dialog-btn.confirm:hover:not(:disabled) {
  background: #5b4cdb;
}

.dialog-btn.confirm:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* 紧凑模式样式 */
.combat-tracker.compact-mode {
  border: none;
  background: transparent;
}

.combat-tracker.compact-mode .combat-content {
  border-top: none;
  padding: 0;
}
</style>

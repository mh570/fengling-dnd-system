<template>
  <div class="dice-bar" :class="{ expanded: showCustomRoll }">
    <!-- 快捷骰子按钮 -->
    <div class="dice-buttons">
      <button
        v-for="dice in quickDice"
        :key="dice.sides"
        class="dice-btn"
        :class="dice.sides === 20 ? 'd20' : `d${dice.sides}`"
        @click="rollQuickDice(dice.sides)"
        :title="`投掷 d${dice.sides}`"
      >
        <span class="dice-icon">D{{ dice.sides }}</span>
      </button>

      <div class="dice-divider"></div>

      <!-- 展开自定义投掷 -->
      <button class="dice-btn custom-toggle" @click="showCustomRoll = !showCustomRoll" :class="{ active: showCustomRoll }">
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <polyline points="4 17 10 11 4 5"/>
          <line x1="12" y1="19" x2="20" y2="19"/>
        </svg>
      </button>
    </div>

    <!-- 自定义表达式输入 -->
    <div v-if="showCustomRoll" class="custom-roll-panel">
      <div class="roll-type-selector">
        <button
          v-for="type in rollTypes"
          :key="type.value"
          class="type-btn"
          :class="{ active: currentRollType === type.value }"
          @click="currentRollType = type.value"
        >
          {{ type.label }}
        </button>
      </div>

      <div class="roll-input-row">
        <input
          v-model="customExpression"
          type="text"
          class="roll-input"
          :placeholder="currentRollType === 'ATTACK' ? '1d20+5' : '2d6+3'"
          @keydown.enter="executeCustomRoll"
          @keydown.189="insertModifier"
        />
        <button class="roll-execute-btn" @click="executeCustomRoll" :disabled="!customExpression.trim()">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
          </svg>
        </button>
      </div>

      <!-- 动作名称输入 -->
      <div class="action-input-row" v-if="currentRollType !== 'OTHER'">
        <input
          v-model="dndAction"
          type="text"
          class="action-input"
          :placeholder="getActionPlaceholder()"
        />
      </div>

      <div class="dice-presets">
        <button v-for="preset in presetExpressions" :key="preset" class="preset-btn" @click="applyPreset(preset)">
          {{ preset }}
        </button>
      </div>
    </div>

    <!-- 投掷结果动画 -->
    <Transition name="roll-result">
      <div v-if="lastRoll" class="roll-result-display" :class="getResultClass()">
        <div class="result-main">
          <span class="result-total">{{ lastRoll.total }}</span>
          <span v-if="lastRoll.isCritical" class="result-badge critical">大成功!</span>
          <span v-if="lastRoll.isFumble" class="result-badge fumble">大失败</span>
        </div>
        <div class="result-details">{{ lastRoll.details }}</div>
        <div class="result-expression">{{ lastRoll.expression }}</div>
      </div>
    </Transition>

    <!-- 历史记录按钮 -->
    <button class="history-btn" @click="$emit('toggle-history')" :class="{ active: showHistory }">
      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <circle cx="12" cy="12" r="10"/>
        <polyline points="12 6 12 12 16 14"/>
      </svg>
      <span>历史</span>
      <span v-if="historyCount > 0" class="history-badge">{{ historyCount > 99 ? '99+' : historyCount }}</span>
    </button>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

interface RollResult {
  expression: string
  total: number
  details: string
  isCritical: boolean
  isFumble: boolean
}

interface DndRoll {
  id: number
  sessionId: string
  characterId: string
  characterName: string
  username: string
  expression: string
  totalResult: number
  rollDetails: string
  rollType: string
  dndAction: string
  modifier: number
  createdAt: string
}

const props = defineProps<{
  sessionId: string
  characterId?: string
  characterName?: string
  showHistory: boolean
  historyCount: number
}>()

const emit = defineEmits<{
  (e: 'toggle-history'): void
  (e: 'roll', result: RollResult): void
  (e: 'roll-added'): void
}>()

// 快捷骰子
const quickDice = [
  { sides: 4, label: 'D4', color: '#ef4444' },
  { sides: 6, label: 'D6', color: '#f59e0b' },
  { sides: 8, label: 'D8', color: '#22c55e' },
  { sides: 10, label: 'D10', color: '#06b6d4' },
  { sides: 12, label: 'D12', color: '#8b5cf6' },
  { sides: 20, label: 'D20', color: '#6366f1' },
  { sides: 100, label: 'D100', color: '#ec4899' },
]

// 投掷类型
const rollTypes = [
  { value: 'OTHER', label: '普通' },
  { value: 'ATTACK', label: '攻击' },
  { value: 'DAMAGE', label: '伤害' },
  { value: 'SAVE', label: '豁免' },
  { value: 'CHECK', label: '检定' },
  { value: 'INITIATIVE', label: '先攻' },
  { value: 'SKILL', label: '技能' },
]

// 预设表达式
const presetExpressions = [
  '1d20', '1d20+5', '2d6', '2d6+4', '1d8+3', '1d4+2',
  '4d6k3', '8d6', '2d10', '1d12+6', '1d20-2',
]

// 状态
const showCustomRoll = ref(false)
const customExpression = ref('')
const currentRollType = ref('OTHER')
const dndAction = ref('')
const lastRoll = ref<RollResult | null>(null)

// 投掷快捷骰子
async function rollQuickDice(sides: number) {
  try {
    const res = await request.post('/dnd/roll', {
      sessionId: props.sessionId,
      characterId: props.characterId || '',
      characterName: props.characterName || '',
      expression: `1d${sides}`,
      rollType: 'OTHER',
      dndAction: `投掷 d${sides}`
    })

    if (res.data.code === 200) {
      lastRoll.value = res.data.data
      emit('roll', res.data.data)
      emit('roll-added')
      animateResult()
    } else {
      ElMessage.error(res.data.message || '投掷失败')
    }
  } catch (e: any) {
    ElMessage.error('投掷失败: ' + (e.message || '未知错误'))
  }
}

// 执行自定义投掷
async function executeCustomRoll() {
  const expr = customExpression.value.trim()
  if (!expr) return

  try {
    const res = await request.post('/dnd/roll', {
      sessionId: props.sessionId,
      characterId: props.characterId || '',
      characterName: props.characterName || '',
      expression: expr,
      rollType: currentRollType.value,
      dndAction: dndAction.value || getDefaultAction()
    })

    if (res.data.code === 200) {
      lastRoll.value = res.data.data
      emit('roll', res.data.data)
      emit('roll-added')
      animateResult()
      customExpression.value = ''
      dndAction.value = ''
    } else {
      ElMessage.error(res.data.message || '投掷失败')
    }
  } catch (e: any) {
    ElMessage.error('投掷失败: ' + (e.message || '未知错误'))
  }
}

// 应用预设
function applyPreset(preset: string) {
  customExpression.value = preset
}

// 插入调整值
function insertModifier() {
  customExpression.value += '+'
}

// 获取动作描述
function getDefaultAction(): string {
  const typeMap: Record<string, string> = {
    ATTACK: '攻击投掷',
    DAMAGE: '伤害投掷',
    SAVE: '豁免投掷',
    CHECK: '属性检定',
    INITIATIVE: '先攻检定',
    SKILL: '技能检定',
    OTHER: '骰子投掷'
  }
  return typeMap[currentRollType.value] || '骰子投掷'
}

function getActionPlaceholder(): string {
  const placeholderMap: Record<string, string> = {
    ATTACK: '攻击动作名称（如：长剑攻击）',
    DAMAGE: '伤害类型（如：火焰伤害）',
    SAVE: '豁免类型（如：敏捷豁免）',
    CHECK: '检定类型（如：力量检定）',
    INITIATIVE: '先攻',
    SKILL: '技能名称（如：察觉）',
    OTHER: ''
  }
  return placeholderMap[currentRollType.value] || ''
}

// 结果样式
function getResultClass(): string {
  if (!lastRoll.value) return ''
  if (lastRoll.value.isCritical) return 'critical-result'
  if (lastRoll.value.isFumble) return 'fumble-result'
  return ''
}

// 结果动画
function animateResult() {
  setTimeout(() => {
    lastRoll.value = null
  }, 3000)
}
</script>

<style scoped>
.dice-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  background: var(--panel-bg);
  border-bottom: 1px solid var(--border-color);
  flex-wrap: wrap;
  position: relative;
}

.dice-bar.expanded {
  padding-bottom: 12px;
}

/* 快捷骰子按钮 */
.dice-buttons {
  display: flex;
  align-items: center;
  gap: 4px;
}

.dice-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 36px;
  height: 32px;
  padding: 0 8px;
  border-radius: 6px;
  border: 1px solid var(--border-color);
  background: var(--hover-bg);
  color: var(--text-secondary);
  font-size: 11px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.15s;
}

.dice-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
}

.dice-btn.d4:hover { background: rgba(239, 68, 68, 0.2); border-color: #ef4444; color: #ef4444; }
.dice-btn.d6:hover { background: rgba(245, 158, 11, 0.2); border-color: #f59e0b; color: #f59e0b; }
.dice-btn.d8:hover { background: rgba(34, 197, 94, 0.2); border-color: #22c55e; color: #22c55e; }
.dice-btn.d10:hover { background: rgba(6, 182, 212, 0.2); border-color: #06b6d4; color: #06b6d4; }
.dice-btn.d12:hover { background: rgba(139, 92, 246, 0.2); border-color: #8b5cf6; color: #8b5cf6; }
.dice-btn.d20:hover { background: rgba(99, 102, 241, 0.2); border-color: #6366f1; color: #6366f1; }
.dice-btn.d20 { color: #6366f1; font-weight: 700; }

.dice-btn.custom-toggle {
  padding: 0;
  width: 32px;
}

.dice-btn.custom-toggle.active {
  background: rgba(167, 139, 250, 0.2);
  border-color: #a78bfa;
  color: #a78bfa;
}

.dice-divider {
  width: 1px;
  height: 24px;
  background: var(--border-color);
  margin: 0 4px;
}

/* 自定义投掷面板 */
.custom-roll-panel {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-top: 8px;
  border-top: 1px solid var(--border-color);
  margin-top: 4px;
}

.roll-type-selector {
  display: flex;
  gap: 4px;
  flex-wrap: wrap;
}

.type-btn {
  padding: 4px 10px;
  border-radius: 12px;
  border: 1px solid var(--border-color);
  background: var(--hover-bg);
  color: var(--text-secondary);
  font-size: 11px;
  cursor: pointer;
  transition: all 0.15s;
}

.type-btn:hover {
  background: var(--active-bg);
  color: var(--text-primary);
}

.type-btn.active {
  background: rgba(167, 139, 250, 0.2);
  border-color: #a78bfa;
  color: #a78bfa;
}

.roll-input-row {
  display: flex;
  gap: 8px;
}

.roll-input {
  flex: 1;
  padding: 8px 12px;
  border-radius: 8px;
  border: 1px solid var(--border-color);
  background: var(--hover-bg);
  color: var(--text-primary);
  font-size: 14px;
  font-family: 'JetBrains Mono', monospace;
}

.roll-input:focus {
  outline: none;
  border-color: rgba(167, 139, 250, 0.4);
}

.roll-execute-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 8px;
  border: none;
  background: #a78bfa;
  color: white;
  cursor: pointer;
  transition: all 0.15s;
}

.roll-execute-btn:hover:not(:disabled) {
  background: #8b5cf6;
  transform: scale(1.05);
}

.roll-execute-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.action-input-row {
  display: flex;
}

.action-input {
  flex: 1;
  padding: 6px 10px;
  border-radius: 6px;
  border: 1px solid var(--border-color);
  background: var(--hover-bg);
  color: var(--text-primary);
  font-size: 12px;
}

.action-input:focus {
  outline: none;
  border-color: rgba(167, 139, 250, 0.4);
}

.dice-presets {
  display: flex;
  gap: 4px;
  flex-wrap: wrap;
}

.preset-btn {
  padding: 4px 8px;
  border-radius: 4px;
  border: 1px dashed var(--border-color);
  background: transparent;
  color: var(--text-tertiary);
  font-size: 11px;
  font-family: 'JetBrains Mono', monospace;
  cursor: pointer;
  transition: all 0.15s;
}

.preset-btn:hover {
  border-color: #a78bfa;
  color: #a78bfa;
  background: rgba(167, 139, 250, 0.1);
}

/* 投掷结果 */
.roll-result-display {
  position: absolute;
  top: 100%;
  left: 50%;
  transform: translateX(-50%);
  z-index: 100;
  padding: 12px 20px;
  border-radius: 12px;
  background: var(--panel-bg);
  border: 2px solid var(--border-color);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
  text-align: center;
  min-width: 150px;
}

.roll-result-display.critical-result {
  border-color: #22c55e;
  box-shadow: 0 0 20px rgba(34, 197, 94, 0.4);
}

.roll-result-display.fumble-result {
  border-color: #ef4444;
  box-shadow: 0 0 20px rgba(239, 68, 68, 0.4);
}

.result-main {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-bottom: 4px;
}

.result-total {
  font-size: 32px;
  font-weight: 700;
  color: var(--text-primary);
  font-family: 'JetBrains Mono', monospace;
}

.result-badge {
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 4px;
  font-weight: 600;
}

.result-badge.critical {
  background: rgba(34, 197, 94, 0.2);
  color: #22c55e;
}

.result-badge.fumble {
  background: rgba(239, 68, 68, 0.2);
  color: #ef4444;
}

.result-details {
  font-size: 12px;
  color: var(--text-secondary);
  font-family: 'JetBrains Mono', monospace;
}

.result-expression {
  font-size: 10px;
  color: var(--text-muted);
  margin-top: 2px;
}

/* 历史按钮 */
.history-btn {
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
  margin-left: auto;
}

.history-btn:hover {
  background: var(--active-bg);
  color: var(--text-primary);
}

.history-btn.active {
  background: rgba(167, 139, 250, 0.1);
  border-color: rgba(167, 139, 250, 0.3);
  color: #a78bfa;
}

.history-badge {
  font-size: 10px;
  padding: 1px 5px;
  border-radius: 10px;
  background: #a78bfa;
  color: white;
  font-weight: 600;
}

/* 过渡动画 */
.roll-result-enter-active,
.roll-result-leave-active {
  transition: all 0.3s ease;
}

.roll-result-enter-from,
.roll-result-leave-to {
  opacity: 0;
  transform: translateX(-50%) translateY(-10px);
}
</style>

<template>
  <Transition name="slide">
    <div v-if="isOpen" class="dice-history-panel">
      <div class="history-header">
        <h3>骰子历史</h3>
        <button class="close-btn" @click="$emit('close')">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <line x1="18" y1="6" x2="6" y2="18"/>
            <line x1="6" y1="6" x2="18" y2="18"/>
          </svg>
        </button>
      </div>

      <div class="history-content">
        <div v-if="loading" class="loading-state">
          <div class="spinner"></div>
          <span>加载中...</span>
        </div>

        <div v-else-if="rolls.length === 0" class="empty-state">
          <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
          </svg>
          <p>还没有投掷记录</p>
          <span>开始投掷骰子吧!</span>
        </div>

        <div v-else class="roll-list">
          <div
            v-for="(roll, index) in rolls"
            :key="roll.id"
            class="roll-item"
            :class="getRollClass(roll)"
            :style="{ animationDelay: `${index * 50}ms` }"
          >
            <div class="roll-info">
              <span class="roll-type" :class="roll.rollType.toLowerCase()">
                {{ getRollTypeName(roll.rollType) }}
              </span>
              <span class="roll-time">{{ formatTime(roll.createdAt) }}</span>
            </div>

            <div class="roll-main">
              <span class="roll-total" :class="getTotalClass(roll)">{{ roll.totalResult }}</span>
              <div class="roll-details">
                <span class="roll-expression">{{ roll.expression }}</span>
                <span class="roll-detail-text">{{ roll.rollDetails }}</span>
              </div>
            </div>

            <div class="roll-meta">
              <span v-if="roll.characterName" class="roll-character">{{ roll.characterName }}</span>
              <span v-if="roll.dndAction && roll.dndAction !== getRollTypeName(roll.rollType)" class="roll-action">
                {{ roll.dndAction }}
              </span>
            </div>

            <!-- 特殊结果标记 -->
            <div v-if="isCritical(roll)" class="special-badge critical">大成功</div>
            <div v-if="isFumble(roll)" class="special-badge fumble">大失败</div>
          </div>
        </div>
      </div>

      <div class="history-footer">
        <button class="clear-btn" @click="confirmClear" :disabled="rolls.length === 0">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="3 6 5 6 21 6"/>
            <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
          </svg>
          清空历史
        </button>
        <button class="refresh-btn" @click="loadHistory">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="23 4 23 10 17 10"/>
            <path d="M20.49 15a9 9 0 1 1-2.12-9.36L23 10"/>
          </svg>
          刷新
        </button>
      </div>
    </div>
  </Transition>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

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
  isOpen: boolean
  sessionId: string
}>()

defineEmits<{
  (e: 'close'): void
}>()

const rolls = ref<DndRoll[]>([])
const loading = ref(false)

async function loadHistory() {
  if (!props.sessionId) return

  loading.value = true
  try {
    const res = await request.get(`/dnd/rolls/${props.sessionId}`, {
      params: { limit: 50 }
    })

    if (res.data.code === 200) {
      rolls.value = res.data.data || []
    }
  } catch (e) {
    console.error('加载骰子历史失败:', e)
  } finally {
    loading.value = false
  }
}

async function confirmClear() {
  try {
    await ElMessageBox.confirm('确定要清空所有骰子投掷历史吗?', '清空确认', {
      confirmButtonText: '清空',
      cancelButtonText: '取消',
      type: 'warning'
    })
    rolls.value = []
    ElMessage.success('历史已清空')
  } catch {
    // 用户取消
  }
}

function getRollTypeName(type: string): string {
  const map: Record<string, string> = {
    ATTACK: '攻击',
    DAMAGE: '伤害',
    SAVE: '豁免',
    CHECK: '检定',
    INITIATIVE: '先攻',
    SKILL: '技能',
    OTHER: '投掷'
  }
  return map[type?.toUpperCase()] || '投掷'
}

function formatTime(dateStr: string): string {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`

  return date.toLocaleDateString('zh-CN', {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

function isCritical(roll: DndRoll): boolean {
  // d20投出20
  const expr = roll.expression?.toLowerCase() || ''
  if (expr.includes('1d20') && roll.totalResult === 20) {
    return true
  }
  return false
}

function isFumble(roll: DndRoll): boolean {
  // d20投出1
  const expr = roll.expression?.toLowerCase() || ''
  if (expr.includes('1d20') && roll.totalResult === 1) {
    return true
  }
  return false
}

function getTotalClass(roll: DndRoll): string {
  if (isCritical(roll)) return 'critical'
  if (isFumble(roll)) return 'fumble'
  if (roll.rollType === 'ATTACK' && roll.totalResult >= 15) return 'high'
  if (roll.rollType === 'DAMAGE' && roll.totalResult >= 10) return 'high'
  return ''
}

function getRollClass(roll: DndRoll): string {
  const classes: string[] = []
  if (isCritical(roll)) classes.push('critical-roll')
  if (isFumble(roll)) classes.push('fumble-roll')
  return classes.join(' ')
}

watch(() => props.isOpen, (newVal) => {
  if (newVal) {
    loadHistory()
  }
})

onMounted(() => {
  if (props.isOpen) {
    loadHistory()
  }
})

// 暴露刷新方法供父组件调用
defineExpose({ loadHistory })
</script>

<style scoped>
.dice-history-panel {
  position: absolute;
  right: 0;
  top: 0;
  bottom: 0;
  width: 320px;
  background: var(--panel-bg);
  border-left: 1px solid var(--border-color);
  display: flex;
  flex-direction: column;
  z-index: 50;
}

.history-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  border-bottom: 1px solid var(--border-color);
}

.history-header h3 {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  margin: 0;
}

.close-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 6px;
  border: none;
  background: none;
  color: var(--text-tertiary);
  cursor: pointer;
  transition: all 0.15s;
}

.close-btn:hover {
  background: var(--hover-bg);
  color: var(--text-primary);
}

.history-content {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}

.loading-state,
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 200px;
  color: var(--text-tertiary);
  gap: 8px;
}

.empty-state svg {
  opacity: 0.3;
}

.empty-state p {
  margin: 0;
  font-size: 14px;
  color: var(--text-secondary);
}

.empty-state span {
  font-size: 12px;
}

.spinner {
  width: 24px;
  height: 24px;
  border: 2px solid var(--border-color);
  border-top-color: #a78bfa;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.roll-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.roll-item {
  position: relative;
  padding: 12px;
  border-radius: 10px;
  background: var(--hover-bg);
  border: 1px solid var(--border-color);
  animation: slideIn 0.3s ease forwards;
  opacity: 0;
  transform: translateX(20px);
}

@keyframes slideIn {
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

.roll-item.critical-roll {
  border-color: rgba(34, 197, 94, 0.3);
  background: rgba(34, 197, 94, 0.1);
}

.roll-item.fumble-roll {
  border-color: rgba(239, 68, 68, 0.3);
  background: rgba(239, 68, 68, 0.1);
}

.roll-info {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.roll-type {
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 4px;
  font-weight: 500;
  background: var(--active-bg);
  color: var(--text-secondary);
}

.roll-type.attack { background: rgba(239, 68, 68, 0.1); color: #ef4444; }
.roll-type.damage { background: rgba(245, 158, 11, 0.1); color: #f59e0b; }
.roll-type.save { background: rgba(59, 130, 246, 0.1); color: #3b82f6; }
.roll-type.check { background: rgba(139, 92, 246, 0.1); color: #8b5cf6; }
.roll-type.initiative { background: rgba(6, 182, 212, 0.1); color: #06b6d4; }
.roll-type.skill { background: rgba(34, 197, 94, 0.1); color: #22c55e; }

.roll-time {
  font-size: 10px;
  color: var(--text-muted);
}

.roll-main {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 6px;
}

.roll-total {
  font-size: 28px;
  font-weight: 700;
  color: var(--text-primary);
  font-family: 'JetBrains Mono', monospace;
  min-width: 50px;
  text-align: center;
}

.roll-total.critical { color: #22c55e; }
.roll-total.fumble { color: #ef4444; }
.roll-total.high { color: #f59e0b; }

.roll-details {
  flex: 1;
  min-width: 0;
}

.roll-expression {
  display: block;
  font-size: 12px;
  font-family: 'JetBrains Mono', monospace;
  color: var(--text-secondary);
  margin-bottom: 2px;
}

.roll-detail-text {
  display: block;
  font-size: 11px;
  color: var(--text-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.roll-meta {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.roll-character {
  font-size: 11px;
  color: var(--text-tertiary);
  background: var(--panel-bg);
  padding: 2px 6px;
  border-radius: 4px;
}

.roll-action {
  font-size: 11px;
  color: var(--text-tertiary);
}

.special-badge {
  position: absolute;
  top: -6px;
  right: 8px;
  font-size: 9px;
  padding: 2px 6px;
  border-radius: 4px;
  font-weight: 600;
}

.special-badge.critical {
  background: #22c55e;
  color: white;
}

.special-badge.fumble {
  background: #ef4444;
  color: white;
}

.history-footer {
  display: flex;
  gap: 8px;
  padding: 12px;
  border-top: 1px solid var(--border-color);
}

.clear-btn,
.refresh-btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 8px;
  border-radius: 6px;
  border: 1px solid var(--border-color);
  background: var(--hover-bg);
  color: var(--text-secondary);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.15s;
}

.clear-btn:hover:not(:disabled) {
  background: rgba(239, 68, 68, 0.1);
  border-color: rgba(239, 68, 68, 0.3);
  color: #ef4444;
}

.clear-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.refresh-btn:hover {
  background: var(--active-bg);
  color: var(--text-primary);
}

/* 过渡动画 */
.slide-enter-active,
.slide-leave-active {
  transition: transform 0.25s ease, opacity 0.25s ease;
}

.slide-enter-from,
.slide-leave-to {
  transform: translateX(100%);
  opacity: 0;
}
</style>

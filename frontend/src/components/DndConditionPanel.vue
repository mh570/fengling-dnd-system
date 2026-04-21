<template>
  <div class="condition-panel" :class="{ 'is-open': isOpen, 'compact-mode': compact }">
    <!-- 非紧凑模式显示标题栏 -->
    <div v-if="!compact" class="condition-header" @click="togglePanel">
      <div class="header-left">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M12 2L2 7l10 5 10-5-10-5z"/>
          <path d="M2 17l10 5 10-5"/>
          <path d="M2 12l10 5 10-5"/>
        </svg>
        <span class="header-title">状态效果</span>
        <span v-if="conditions.length > 0" class="condition-count">{{ conditions.length }}</span>
      </div>
      <svg class="chevron" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <polyline points="6,9 12,15 18,9"/>
      </svg>
    </div>

    <div class="condition-content" v-show="compact || isOpen">
      <!-- 角色选择 -->
      <div class="character-select">
        <select v-model="selectedCharacterId" @change="loadConditions">
          <option value="">选择角色...</option>
          <option v-for="ch in characters" :key="ch.characterId" :value="ch.characterId">
            {{ ch.name }}
          </option>
        </select>
      </div>

      <!-- 当前状态列表 -->
      <div class="current-conditions" v-if="selectedCharacterId">
        <div class="section-title">当前状态</div>
        <div v-if="conditions.length === 0" class="no-conditions">
          该角色暂无状态效果
        </div>
        <div v-else class="condition-list">
          <div v-for="cond in conditions" :key="cond.id" class="condition-item" :class="getConditionClass(cond.conditionType)">
            <div class="condition-info">
              <span class="condition-name">{{ cond.conditionName }}</span>
              <span class="condition-duration" v-if="cond.remainingRounds > 0">
                剩余 {{ cond.remainingRounds }} 轮
              </span>
              <span class="condition-duration permanent" v-else-if="cond.durationRounds === -1">
                永久
              </span>
              <span class="condition-source" v-if="cond.sourceName">
                来自: {{ cond.sourceName }}
              </span>
            </div>
            <button class="remove-btn" @click="removeCondition(cond)" title="移除">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <line x1="18" y1="6" x2="6" y2="18"/>
                <line x1="6" y1="6" x2="18" y2="18"/>
              </svg>
            </button>
          </div>
        </div>

        <!-- 效果影响 -->
        <div class="effect-summary" v-if="Object.keys(effects).length > 0">
          <div class="section-title">效果影响</div>
          <div class="effect-list">
            <span v-if="effects.hasAdvantage" class="effect-tag advantage">优势</span>
            <span v-if="effects.hasDisadvantage" class="effect-tag disadvantage">劣势</span>
            <span v-if="effects.acModifier" class="effect-tag" :class="effects.acModifier > 0 ? 'positive' : 'negative'">
              AC {{ effects.acModifier > 0 ? '+' : '' }}{{ effects.acModifier }}
            </span>
            <span v-if="effects.damageModifier" class="effect-tag positive">
              伤害 +{{ effects.damageModifier }}
            </span>
            <span v-if="!effects.canAct" class="effect-tag negative">无法行动</span>
            <span v-if="!effects.canMove" class="effect-tag negative">无法移动</span>
            <span v-if="!effects.canAttack" class="effect-tag negative">无法攻击</span>
          </div>
        </div>
      </div>

      <!-- 添加状态 -->
      <div class="add-condition" v-if="selectedCharacterId">
        <div class="section-title">添加状态</div>
        <div class="condition-grid">
          <button
            v-for="type in conditionTypes"
            :key="type.value"
            class="condition-btn"
            :class="getConditionClass(type.value)"
            :title="type.desc"
            @click="showConditionDetail(type)"
          >
            <span class="btn-icon">{{ type.icon }}</span>
            <span class="btn-name">{{ type.label }}</span>
          </button>
        </div>
      </div>
    </div>

    <!-- 状态详情弹窗 -->
    <el-dialog
      v-model="showDetailModal"
      :title="`施加状态：${selectedType?.label || ''}`"
      width="400px"
      :append-to-body="true"
    >
      <div v-if="selectedType" class="condition-modal">
        <div class="modal-icon">{{ selectedType.icon }}</div>
        <div class="modal-desc">{{ selectedType.desc }}</div>
        <div class="modal-rules">
          <strong>D&D 5e 规则效果：</strong>
          <p>{{ getConditionRuleDesc(selectedType.value) }}</p>
        </div>
        <div class="modal-inputs">
          <div class="input-row">
            <label>持续轮数（-1=永久）：</label>
            <el-input-number v-model="inputDuration" :min="-1" :max="100" size="small" />
          </div>
          <div class="input-row" v-if="selectedType.value.startsWith('EXHAUSTION')">
            <label>力竭等级：</label>
            <el-input-number v-model="inputLevel" :min="1" :max="6" size="small" />
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="showDetailModal = false">取消</el-button>
        <el-button type="primary" @click="applyConditionFromModal">确认施加</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

interface DndCharacter {
  characterId: string
  name: string
  type: string
}

interface Condition {
  id: number
  sessionId: string
  characterId: string
  characterName: string
  conditionType: string
  conditionName: string
  sourceName: string
  durationRounds: number
  remainingRounds: number
  level: number
  description: string
}

interface Effects {
  hasAdvantage?: boolean
  hasDisadvantage?: boolean
  acModifier?: number
  attackModifier?: number
  damageModifier?: number
  speedModifier?: number
  canAct?: boolean
  canMove?: boolean
  canAttack?: boolean
}

const props = defineProps<{
  sessionId: string
  characters: DndCharacter[]
  compact?: boolean
}>()

const isOpen = ref(props.compact || false)
const selectedCharacterId = ref('')
const conditions = ref<Condition[]>([])
const effects = ref<Effects>({})
const showDetailModal = ref(false)
const selectedType = ref<any>(null)
const inputDuration = ref(3)
const inputLevel = ref(1)

const conditionTypes = [
  // 控制类
  { value: 'PARALYZED', label: '麻痹', icon: '⚡', category: 'debuff', desc: '无法移动/攻击，攻击对你是暴击' },
  { value: 'STUNNED', label: '眩晕', icon: '💫', category: 'debuff', desc: '无法移动/攻击，攻击对你是暴击' },
  { value: 'INCAPACITATED', label: '无力化', icon: '💤', category: 'debuff', desc: '无法动作/反应/移动' },
  { value: 'UNCONSCIOUS', label: '昏迷', icon: '😵', category: 'debuff', desc: '倒地，攻击对你有优势' },
  // 感知类
  { value: 'BLINDED', label: '目盲', icon: '👁', category: 'debuff', desc: '无法看见，攻击有劣势' },
  { value: 'DEAFENED', label: '耳聋', icon: '🔇', category: 'neutral', desc: '无法听见，需听觉检定失败' },
  // 情绪类
  { value: 'CHARMED', label: '魅惑', icon: '💕', category: 'debuff', desc: '无法攻击魅惑来源' },
  { value: 'FRIGHTENED', label: '恐惧', icon: '😱', category: 'debuff', desc: '无法主动靠近恐惧源' },
  { value: 'POISONED', label: '中毒', icon: '☠', category: 'debuff', desc: '攻击/敏捷相关检定有劣势' },
  { value: 'DISEASED', label: '染病', icon: '🦠', category: 'debuff', desc: '无法恢复HP，可能传染' },
  // 位置类
  { value: 'PRONE', label: '倒地', icon: '⬇', category: 'debuff', desc: '近战优势，远程劣势' },
  { value: 'RESTRAINED', label: '束缚', icon: '⛓', category: 'debuff', desc: '速度0，AC-2，攻击有劣势' },
  { value: 'GRAPPLED', label: '擒抱', icon: '🤜', category: 'debuff', desc: '速度0' },
  { value: 'PETRIFIED', label: '石化', icon: '🗿', category: 'debuff', desc: '失能，速度0，AC固定' },
  { value: 'INVISIBLE', label: '隐形', icon: '👻', category: 'buff', desc: '攻击有优势，被攻击有劣势' },
  // 魔法类
  { value: 'CONCENTRATING', label: '专注', icon: '🎯', category: 'special', desc: '保持法术专注，受创需DC10豁免' },
  { value: 'BLESSED', label: '祝福', icon: '✨', category: 'buff', desc: '攻击/豁免有优势' },
  { value: 'CURSED', label: '诅咒', icon: '💀', category: 'debuff', desc: '攻击/豁免有劣势' },
  { value: 'HASTED', label: '加速', icon: '⚡', category: 'buff', desc: '速度×2，AC+2，可额外攻击' },
  { value: 'SLOWED', label: '减速', icon: '🐢', category: 'debuff', desc: '速度÷2，只能一个动作' },
  { value: 'RAGING', label: '狂暴', icon: '🔥', category: 'buff', desc: '力量优势，伤害+2' },
  // 特殊
  { value: 'BURNING', label: '燃烧', icon: '🔥', category: 'debuff', desc: '每回合1d6伤害' },
  { value: 'FLYING', label: '飞行', icon: '🦅', category: 'buff', desc: '拥有飞行速度' },
  { value: 'INSPIRATION', label: '灵感', icon: '⭐', category: 'buff', desc: '下次检定投两粒d20取高' },
]

function togglePanel() {
  isOpen.value = !isOpen.value
}

async function loadConditions() {
  if (!selectedCharacterId.value || !props.sessionId) return

  try {
    const [condRes, effRes] = await Promise.all([
      request.get(`/dnd/conditions/${props.sessionId}/${selectedCharacterId.value}`),
      request.get(`/dnd/conditions/${props.sessionId}/${selectedCharacterId.value}/effects`)
    ])

    if (condRes.data.code === 0) {
      conditions.value = condRes.data.data || []
    }
    if (effRes.data.code === 0) {
      effects.value = effRes.data.data || {}
    }
  } catch (error) {
    console.error('加载状态失败:', error)
  }
}

function showConditionDetail(type: any) {
  if (!selectedCharacterId.value || !props.sessionId) {
    ElMessage.warning('请先选择角色')
    return
  }
  selectedType.value = type
  inputDuration.value = 3
  inputLevel.value = 1
  showDetailModal.value = true
}

async function applyConditionFromModal() {
  if (!selectedCharacterId.value || !props.sessionId || !selectedType.value) return

  const char = props.characters.find(c => c.characterId === selectedCharacterId.value)
  if (!char) return

  try {
    const res = await request.post('/dnd/conditions', {
      sessionId: props.sessionId,
      characterId: selectedCharacterId.value,
      characterName: char.name,
      conditionType: selectedType.value.value,
      sourceName: 'DM',
      durationRounds: inputDuration.value,
      level: inputLevel.value,
      description: selectedType.value.desc
    })

    if (res.data.code === 0) {
      ElMessage.success(`${selectedType.value.label}已添加`)
      showDetailModal.value = false
      loadConditions()
    } else {
      ElMessage.error(res.data.message || '添加失败')
    }
  } catch (error) {
    console.error('添加状态失败:', error)
    ElMessage.error('添加状态失败')
  }
}

async function removeCondition(condition: Condition) {
  try {
    const res = await request.delete('/dnd/conditions', {
      data: {
        sessionId: condition.sessionId,
        characterId: condition.characterId,
        characterName: condition.characterName,
        conditionType: condition.conditionType
      }
    })

    if (res.data.code === 0) {
      ElMessage.success('状态已移除')
      loadConditions()
    }
  } catch (error) {
    console.error('移除状态失败:', error)
  }
}

function getConditionClass(type: string): string {
  const typeInfo = conditionTypes.find(t => t.value === type)
  if (typeInfo) return typeInfo.category || ''
  return ''
}

function getConditionRuleDesc(type: string): string {
  const descMap: Record<string, string> = {
    PARALYZED: '无法移动或行动。所有攻击对你的攻击骰有优势，且5尺内敌人攻击暴击。',
    STUNNED: '无法移动或行动，陷入眩晕。攻击对你是暴击。',
    INCAPACITATED: '无法移动或行动，无法使用动作、反应或移动。',
    UNCONSCIOUS: '昏迷、失能、倒地。5尺内攻击优势，其他攻击劣势。',
    BLINDED: '完全看不见。对看不到你的敌人攻击优势，看得到的敌人攻击劣势。',
    DEAFENED: '完全听不见。任何需要听觉的检定自动失败。',
    CHARMED: '无法攻击或以有害方式针对魅惑来源。',
    FRIGHTENED: '无法主动朝恐惧源方向移动。30尺内有劣势。',
    POISONED: '攻击检定和敏捷/智力/魅力豁免有劣势。',
    DISEASED: '无法恢复HP，可能传染他人。',
    PRONE: '趴在地上。近战攻击优势，远程攻击劣势。',
    RESTRAINED: '速度0，攻击劣势，AC-2。',
    GRAPPLED: '速度降为0。飞行状态会坠落。',
    PETRIFIED: '转化为石像。失能、速度0、AC固定(10+DEX+PROF)。',
    INVISIBLE: '无法被看见。攻击优势，被攻击劣势。',
    CONCENTRATING: '保持专注。中断会导致法术结束。受创DC10体质豁免。',
    BLESSED: '攻击检定和豁免检定获得一次优势。',
    CURSED: '攻击检定和豁免检定受到劣势。',
    HASTED: '速度×2，AC+2，可额外一个动作和一次攻击。',
    SLOWED: '速度÷2，AC和敏捷豁免有劣势，只能一个动作。',
    RAGING: '力量检定和力量豁免优势，伤害+2。',
    BURNING: '每回合受到1d6火焰伤害。DC10敏捷豁免可扑灭。',
    FLYING: '拥有飞行速度。失去时立即坠落。',
    INSPIRATION: '下次攻击检定可投2颗d20取高。',
  }
  return descMap[type] || 'D&D 5e官方状态效果'
}

// 自动加载第一个角色的状态
watch(() => props.characters, (chars) => {
  if (chars.length > 0 && !selectedCharacterId.value) {
    selectedCharacterId.value = chars[0].characterId
    loadConditions()
  }
}, { immediate: true })
</script>

<style scoped>
.condition-panel {
  background: var(--panel-bg, #1e1e2e);
  border: 1px solid var(--border-color, #3a3a4a);
  border-radius: 8px;
  overflow: hidden;
}

.condition-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  cursor: pointer;
  user-select: none;
}

.condition-header:hover {
  background: rgba(255, 255, 255, 0.05);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.header-title {
  font-weight: 500;
  color: var(--text-primary, #e0e0e0);
}

.condition-count {
  background: var(--accent-color, #6c5ce7);
  color: white;
  padding: 2px 6px;
  border-radius: 10px;
  font-size: 11px;
  font-weight: 600;
}

.chevron {
  transition: transform 0.2s;
  color: var(--text-secondary, #888);
}

.condition-panel.is-open .chevron {
  transform: rotate(180deg);
}

.condition-content {
  padding: 12px;
  border-top: 1px solid var(--border-color, #3a3a4a);
}

.character-select {
  margin-bottom: 12px;
}

.character-select select {
  width: 100%;
  padding: 8px 10px;
  background: var(--input-bg, #2a2a3a);
  border: 1px solid var(--border-color, #3a3a4a);
  border-radius: 6px;
  color: var(--text-primary, #e0e0e0);
  font-size: 13px;
}

.section-title {
  font-size: 11px;
  text-transform: uppercase;
  color: var(--text-secondary, #888);
  margin-bottom: 8px;
  letter-spacing: 0.5px;
}

.no-conditions {
  color: var(--text-secondary, #888);
  font-size: 12px;
  text-align: center;
  padding: 12px;
}

.condition-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 12px;
}

.condition-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 10px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 6px;
  border-left: 3px solid;
}

.condition-item.positive {
  border-left-color: #00b894;
}

.condition-item.negative {
  border-left-color: #e74c3c;
}

.condition-item.special {
  border-left-color: #fdcb6e;
}

.condition-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.condition-name {
  font-weight: 500;
  color: var(--text-primary, #e0e0e0);
}

.condition-duration {
  font-size: 11px;
  color: var(--text-secondary, #888);
}

.condition-duration.permanent {
  color: #fdcb6e;
}

.condition-source {
  font-size: 10px;
  color: var(--text-secondary, #888);
}

.remove-btn {
  background: none;
  border: none;
  color: var(--text-secondary, #888);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
}

.remove-btn:hover {
  background: rgba(255, 255, 255, 0.1);
  color: #e74c3c;
}

.effect-summary {
  margin-bottom: 12px;
}

.effect-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.effect-tag {
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 500;
  background: rgba(255, 255, 255, 0.1);
  color: var(--text-primary, #e0e0e0);
}

.effect-tag.advantage {
  background: rgba(0, 184, 148, 0.2);
  color: #00b894;
}

.effect-tag.disadvantage {
  background: rgba(231, 76, 60, 0.2);
  color: #e74c3c;
}

.effect-tag.positive {
  background: rgba(0, 184, 148, 0.2);
  color: #00b894;
}

.effect-tag.negative {
  background: rgba(231, 76, 60, 0.2);
  color: #e74c3c;
}

.condition-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 6px;
}

.condition-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 8px 4px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid var(--border-color, #3a3a4a);
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
}

.condition-btn:hover {
  background: rgba(255, 255, 255, 0.1);
  transform: translateY(-1px);
}

.btn-icon {
  font-size: 16px;
}

.btn-name {
  font-size: 10px;
  color: var(--text-secondary, #888);
}

/* 状态详情弹窗 */
.condition-modal {
  text-align: center;
}

.modal-icon {
  font-size: 48px;
  margin-bottom: 12px;
}

.modal-desc {
  font-size: 14px;
  color: var(--text-secondary, #888);
  margin-bottom: 12px;
}

.modal-rules {
  background: rgba(255, 255, 255, 0.05);
  border-radius: 8px;
  padding: 12px;
  text-align: left;
  margin-bottom: 16px;
  font-size: 13px;
  color: var(--text-primary, #e0e0e0);
}

.modal-rules strong {
  color: #fdcb6e;
  font-size: 12px;
}

.modal-rules p {
  margin: 6px 0 0 0;
  color: var(--text-secondary, #aaa);
  line-height: 1.5;
}

.modal-inputs {
  display: flex;
  flex-direction: column;
  gap: 12px;
  align-items: center;
}

.input-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.input-row label {
  font-size: 13px;
  color: var(--text-secondary, #888);
  white-space: nowrap;
}

/* 负面/正面/中立状态按钮颜色 */
.condition-btn.debuff {
  border-color: rgba(231, 76, 60, 0.4);
}

.condition-btn.debuff:hover {
  border-color: #e74c3c;
  background: rgba(231, 76, 60, 0.15);
}

.condition-btn.buff {
  border-color: rgba(0, 184, 148, 0.4);
}

.condition-btn.buff:hover {
  border-color: #00b894;
  background: rgba(0, 184, 148, 0.15);
}

.condition-btn.neutral,
.condition-btn.special {
  border-color: rgba(253, 203, 110, 0.4);
}

.condition-btn.neutral:hover,
.condition-btn.special:hover {
  border-color: #fdcb6e;
  background: rgba(253, 203, 110, 0.15);
}

/* 紧凑模式样式 */
.condition-panel.compact-mode {
  border: none;
  background: transparent;
}

.condition-panel.compact-mode .condition-content {
  border-top: none;
  padding: 0;
}
</style>

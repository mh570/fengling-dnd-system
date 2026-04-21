<template>
  <div class="design-sample">

    <!-- ===== 顶部标题 ===== -->
    <div class="sample-hero">
      <div class="hero-badge">🎨 UI Design Sample</div>
      <h1 class="hero-title">凤铃 DND 界面设计样本</h1>
      <p class="hero-desc">基于现有项目设计语言的 DND 冒险界面优化方向预览</p>
      <div class="hero-tags">
        <span class="tag purple">紫色主调</span>
        <span class="tag dark">深色背景</span>
        <span class="tag gold">DND 奇幻</span>
        <span class="tag red">战斗感</span>
      </div>
    </div>

    <!-- ===== 导航标签页 ===== -->
    <div class="section">
      <div class="section-title">📐 布局 · Tab导航样本</div>
      <div class="tab-bar">
        <button
          v-for="tab in tabs"
          :key="tab.id"
          class="tab-btn"
          :class="{ active: activeTab === tab.id }"
          @click="activeTab = tab.id"
        >
          <span class="tab-icon">{{ tab.icon }}</span>
          <span>{{ tab.label }}</span>
          <span v-if="tab.badge" class="tab-badge">{{ tab.badge }}</span>
        </button>
      </div>
    </div>

    <!-- ===== Tab 内容 ===== -->
    <div class="tab-content">

      <!-- 色彩系统 -->
      <div v-if="activeTab === 'colors'" class="panel">
        <div class="panel-title">🎨 色彩系统</div>
        <div class="color-row">
          <div v-for="c in colorPalette" :key="c.name" class="color-swatch">
            <div class="swatch-block" :style="{ background: c.hex }"></div>
            <span class="swatch-name">{{ c.name }}</span>
            <span class="swatch-hex">{{ c.hex }}</span>
          </div>
        </div>

        <div class="panel-title" style="margin-top:32px">📊 渐变示例</div>
        <div class="gradient-row">
          <div v-for="g in gradients" :key="g.name" class="gradient-block" :style="{ background: g.css }">
            <span class="gradient-label">{{ g.name }}</span>
          </div>
        </div>
      </div>

      <!-- 角色卡片 -->
      <div v-if="activeTab === 'character'" class="panel">
        <div class="panel-title">👤 角色卡片 · 优化方案</div>
        <div class="char-grid">
          <!-- 主要角色卡 -->
          <div class="char-card featured">
            <div class="char-card-bg"></div>
            <div class="char-avatar-wrapper">
              <div class="char-avatar">🧝‍♀️</div>
              <div class="char-status-dot online"></div>
            </div>
            <div class="char-info">
              <div class="char-name">夜凛</div>
              <div class="char-subtitle">精灵 · 盗贼 Lv.8</div>
              <div class="char-tags-row">
                <span class="ctag lover">恋人</span>
                <span class="ctag npc">NPC</span>
              </div>
            </div>
            <div class="char-stats">
              <div class="stat-orb hp">
                <div class="orb-value">42</div>
                <div class="orb-label">HP</div>
              </div>
              <div class="stat-orb ac">
                <div class="orb-value">16</div>
                <div class="orb-label">AC</div>
              </div>
              <div class="stat-orb init">
                <div class="orb-value">+5</div>
                <div class="orb-label">先攻</div>
              </div>
            </div>
            <!-- 印象值 -->
            <div class="impression-bar-wrapper">
              <div class="impression-label">
                <span>💖 印象值</span>
                <span class="impression-val">78 / 100</span>
              </div>
              <div class="impression-track">
                <div class="impression-fill" style="width:78%"></div>
              </div>
              <div class="impression-status">热恋中 🌸</div>
            </div>
          </div>

          <!-- 普通角色卡 -->
          <div class="char-card" v-for="c in sideChars" :key="c.name">
            <div class="char-avatar-sm">{{ c.emoji }}</div>
            <div class="char-info-sm">
              <div class="char-name-sm">{{ c.name }}</div>
              <div class="char-subtitle-sm">{{ c.sub }}</div>
            </div>
            <div class="char-hp-sm">
              <div class="hp-bar-sm">
                <div class="hp-fill-sm" :style="{ width: c.hp + '%', background: c.hpColor }"></div>
              </div>
              <span class="hp-num">{{ c.hp }}%</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 战斗面板 -->
      <div v-if="activeTab === 'combat'" class="panel">
        <div class="panel-title">⚔️ 战斗面板 · 优化方案</div>

        <!-- 主动作按钮组 -->
        <div class="action-group">
          <div class="action-group-label">主动作</div>
          <div class="action-btns">
            <button class="action-btn attack" @click="triggerRoll('攻击')">
              <span class="btn-icon">⚔️</span>
              <span class="btn-label">攻击</span>
              <span class="btn-dice">1d20+5</span>
            </button>
            <button class="action-btn spell" @click="triggerRoll('法术')">
              <span class="btn-icon">✨</span>
              <span class="btn-label">法术</span>
              <span class="btn-dice">施法DC13</span>
            </button>
            <button class="action-btn dash" @click="triggerRoll('冲刺')">
              <span class="btn-icon">💨</span>
              <span class="btn-label">冲刺</span>
              <span class="btn-dice">双倍移动</span>
            </button>
            <button class="action-btn help" @click="triggerRoll('援助')">
              <span class="btn-icon">🤝</span>
              <span class="btn-label">援助</span>
              <span class="btn-dice">优势检定</span>
            </button>
          </div>
        </div>

        <!-- 奖励动作 -->
        <div class="action-group">
          <div class="action-group-label">奖励动作</div>
          <div class="action-btns">
            <button class="action-btn bonus" @click="triggerRoll('迅猛攻击')">
              <span class="btn-icon">🗡️</span>
              <span class="btn-label">迅猛攻击</span>
            </button>
            <button class="action-btn bonus" @click="triggerRoll('闪避步伐')">
              <span class="btn-icon">🌀</span>
              <span class="btn-label">闪避步伐</span>
            </button>
          </div>
        </div>

        <!-- 骰子结果动画 -->
        <div class="dice-result-area">
          <div class="dice-result" :class="{ show: diceResult !== null }">
            <div class="dice-glow"></div>
            <div class="dice-emoji">🎲</div>
            <div class="dice-number">{{ diceResult }}</div>
            <div class="dice-action-label">{{ diceAction }}</div>
          </div>
          <div v-if="diceResult === null" class="dice-idle">
            <span>点击上方按钮掷骰子</span>
          </div>
        </div>

        <!-- 六维属性展示 -->
        <div class="panel-title" style="margin-top:24px">🧠 六维属性面板</div>
        <div class="ability-grid">
          <div v-for="ab in abilities" :key="ab.name" class="ability-card">
            <div class="ability-name">{{ ab.name }}</div>
            <div class="ability-score">{{ ab.score }}</div>
            <div class="ability-mod" :class="ab.mod >= 0 ? 'pos' : 'neg'">
              {{ ab.mod >= 0 ? '+' : '' }}{{ ab.mod }}
            </div>
            <div class="ability-bar">
              <div class="ability-fill" :style="{ width: (ab.score / 20 * 100) + '%', background: ab.color }"></div>
            </div>
          </div>
        </div>
      </div>

      <!-- 消息气泡 -->
      <div v-if="activeTab === 'messages'" class="panel">
        <div class="panel-title">💬 对话气泡 · 优化方案</div>
        <div class="message-list">
          <div v-for="msg in sampleMessages" :key="msg.id" class="msg-row" :class="msg.role">
            <div v-if="msg.role === 'npc'" class="msg-avatar">{{ msg.avatar }}</div>
            <div class="msg-bubble" :class="msg.role">
              <div v-if="msg.role === 'dm'" class="dm-badge">📖 DM</div>
              <div v-if="msg.role === 'npc'" class="npc-name">{{ msg.name }}</div>
              <div class="msg-text">{{ msg.text }}</div>
              <div class="msg-meta">
                <span class="msg-time">{{ msg.time }}</span>
                <span v-if="msg.roll" class="msg-roll">🎲 {{ msg.roll }}</span>
              </div>
            </div>
            <div v-if="msg.role === 'player'" class="msg-avatar player">⚔️</div>
          </div>
        </div>

        <!-- 输入框样本 -->
        <div class="input-sample">
          <div class="input-toolbar">
            <button class="input-tool">🎲 掷骰</button>
            <button class="input-tool">⚔️ 攻击</button>
            <button class="input-tool">✨ 法术</button>
            <button class="input-tool">🎒 背包</button>
          </div>
          <div class="input-row">
            <div class="input-box" contenteditable="true" @input="inputText = $event.target.textContent" placeholder="描述你的行动..."></div>
            <button class="send-btn" @click="addPlayerMsg">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/></svg>
            </button>
          </div>
        </div>
      </div>

      <!-- 高级属性 -->
      <div v-if="activeTab === 'advanced'" class="panel">
        <div class="panel-title">💖 高级属性面板 · 优化方案</div>

        <div v-for="group in advancedGroups" :key="group.name" class="adv-group">
          <div class="adv-group-title">{{ group.icon }} {{ group.name }}</div>
          <div class="adv-grid">
            <div v-for="attr in group.attrs" :key="attr.name" class="adv-item">
              <div class="adv-header">
                <span class="adv-name">{{ attr.name }}</span>
                <span class="adv-val">{{ attr.value }}</span>
              </div>
              <div class="adv-track">
                <div class="adv-fill" :style="{ width: attr.pct + '%', background: attr.color }"></div>
              </div>
            </div>
          </div>
        </div>

        <!-- 技能等级展示 -->
        <div class="panel-title" style="margin-top:24px">🏆 技能等级</div>
        <div class="skill-grade-row">
          <div v-for="sk in skillGrades" :key="sk.name" class="skill-grade-card">
            <div class="sk-icon">{{ sk.icon }}</div>
            <div class="sk-name">{{ sk.name }}</div>
            <div class="sk-grade" :class="sk.grade.toLowerCase()">{{ sk.grade }}</div>
          </div>
        </div>
      </div>

    </div>

    <!-- ===== 组件展示：按钮 ===== -->
    <div class="section">
      <div class="section-title">🔘 按钮变体</div>
      <div class="btn-showcase">
        <button class="dnd-btn primary">主要按钮</button>
        <button class="dnd-btn secondary">次要按钮</button>
        <button class="dnd-btn danger">危险操作</button>
        <button class="dnd-btn success">确认行动</button>
        <button class="dnd-btn ghost">幽灵按钮</button>
        <button class="dnd-btn icon-btn">🎲 掷骰</button>
        <button class="dnd-btn glow">✨ 光效按钮</button>
        <button class="dnd-btn loading" disabled>
          <span class="spin-icon">⟳</span> 加载中
        </button>
      </div>
    </div>

    <!-- ===== 组件展示：状态徽章 ===== -->
    <div class="section">
      <div class="section-title">🏷️ 状态 & 条件徽章</div>
      <div class="badge-row">
        <span v-for="b in badges" :key="b.name" class="status-badge" :style="{ background: b.bg, color: b.fg, borderColor: b.border }">
          {{ b.icon }} {{ b.name }}
        </span>
      </div>
    </div>

    <!-- ===== 底部说明 ===== -->
    <div class="sample-footer">
      <div class="footer-info">
        <span>凤铃 UI Design System v1.0</span>
        <span>·</span>
        <span>设计语言：深色奇幻 + 紫金主调</span>
        <span>·</span>
        <span>可访问性：WCAG AA</span>
      </div>
    </div>

  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'

const activeTab = ref('colors')

const tabs = [
  { id: 'colors', icon: '🎨', label: '色彩系统' },
  { id: 'character', icon: '👤', label: '角色卡片' },
  { id: 'combat', icon: '⚔️', label: '战斗面板' },
  { id: 'messages', icon: '💬', label: '对话气泡' },
  { id: 'advanced', icon: '💖', label: '高级属性', badge: 'NEW' },
]

const colorPalette = [
  { name: '主紫', hex: '#6366f1' },
  { name: '深紫', hex: '#4f46e5' },
  { name: '亮紫', hex: '#818cf8' },
  { name: '金黄', hex: '#f59e0b' },
  { name: '深金', hex: '#d97706' },
  { name: '玫红', hex: '#ec4899' },
  { name: '战红', hex: '#ef4444' },
  { name: '森绿', hex: '#10b981' },
  { name: '天蓝', hex: '#3b82f6' },
  { name: '背景深', hex: '#0f0f1a' },
  { name: '背景次', hex: '#1a1a2e' },
  { name: '卡片色', hex: '#1e1e3a' },
]

const gradients = [
  { name: '紫金主调', css: 'linear-gradient(135deg,#4f46e5,#f59e0b)' },
  { name: '暗夜紫', css: 'linear-gradient(135deg,#1a1a2e,#6366f1)' },
  { name: '战斗红', css: 'linear-gradient(135deg,#7f1d1d,#ef4444)' },
  { name: '魔法蓝', css: 'linear-gradient(135deg,#1e3a8a,#60a5fa)' },
  { name: '恋人粉', css: 'linear-gradient(135deg,#be185d,#f9a8d4)' },
  { name: '自然绿', css: 'linear-gradient(135deg,#065f46,#34d399)' },
]

const sideChars = [
  { name: '莱拉', sub: '人类 · 圣武士 Lv.6', emoji: '⚔️', hp: 65, hpColor: '#10b981' },
  { name: '格林姆', sub: '矮人 · 战士 Lv.7', emoji: '🪓', hp: 88, hpColor: '#6366f1' },
  { name: '暗影', sub: '亡灵 · BOSS', emoji: '💀', hp: 30, hpColor: '#ef4444' },
]

const diceResult = ref<number | null>(null)
const diceAction = ref('')

function triggerRoll(action: string) {
  diceAction.value = action
  diceResult.value = null
  setTimeout(() => {
    diceResult.value = Math.floor(Math.random() * 20) + 1
  }, 100)
}

const abilities = [
  { name: '力量', score: 14, mod: 2, color: '#ef4444' },
  { name: '敏捷', score: 18, mod: 4, color: '#10b981' },
  { name: '体质', score: 13, mod: 1, color: '#f59e0b' },
  { name: '智力', score: 10, mod: 0, color: '#3b82f6' },
  { name: '感知', score: 16, mod: 3, color: '#8b5cf6' },
  { name: '魅力', score: 20, mod: 5, color: '#ec4899' },
]

const sampleMessages = ref([
  { id: 1, role: 'dm', avatar: '📖', name: 'DM', text: '你踏入了幽暗的森林，月光被浓密的树冠遮蔽，远处隐约传来狼嚎声……请问你准备如何行动？', time: '20:15', roll: null },
  { id: 2, role: 'npc', avatar: '🧝‍♀️', name: '夜凛', text: '「小心……我感觉到了魔法气息，似乎有陷阱。」她低声说道，银色的眼眸在黑暗中微微发光。', time: '20:16', roll: null },
  { id: 3, role: 'player', avatar: '⚔️', name: '你', text: '我举起火把，仔细观察周围的地面，寻找陷阱的痕迹。（感知检定）', time: '20:17', roll: '感知 1d20+3 = 17' },
])

const inputText = ref('')
let msgId = 10

function addPlayerMsg() {
  const text = inputText.value.trim()
  if (!text) return
  sampleMessages.value.push({
    id: msgId++,
    role: 'player',
    avatar: '⚔️',
    name: '你',
    text,
    time: new Date().toLocaleTimeString('zh', { hour: '2-digit', minute: '2-digit' }),
    roll: null
  })
  inputText.value = ''
  const box = document.querySelector('.input-box') as HTMLElement
  if (box) box.textContent = ''
}

const advancedGroups = [
  {
    name: '核心属性',
    icon: '💎',
    attrs: [
      { name: '天真度', value: 72, pct: 72, color: '#ec4899' },
      { name: '意志力', value: 85, pct: 85, color: '#6366f1' },
      { name: '解放度', value: 38, pct: 38, color: '#f59e0b' },
      { name: '探索欲', value: 55, pct: 55, color: '#10b981' },
    ]
  },
  {
    name: '状态属性',
    icon: '💫',
    attrs: [
      { name: '疲劳', value: 25, pct: 25, color: '#94a3b8' },
      { name: '压力', value: 40, pct: 40, color: '#f87171' },
      { name: '清醒度', value: 90, pct: 90, color: '#34d399' },
      { name: '饱腹度', value: 70, pct: 70, color: '#fbbf24' },
    ]
  },
]

const skillGrades = [
  { name: '口技', icon: '👄', grade: 'B' },
  { name: '手技', icon: '🤲', grade: 'C' },
  { name: '腿技', icon: '🦵', grade: 'A' },
  { name: '胸技', icon: '💫', grade: 'S' },
]

const badges = [
  { name: '中毒', icon: '☠️', bg: 'rgba(74,222,128,0.15)', fg: '#4ade80', border: '#4ade80' },
  { name: '燃烧', icon: '🔥', bg: 'rgba(251,146,60,0.15)', fg: '#fb923c', border: '#fb923c' },
  { name: '眩晕', icon: '💫', bg: 'rgba(251,191,36,0.15)', fg: '#fbbf24', border: '#fbbf24' },
  { name: '魅惑', icon: '💗', bg: 'rgba(244,114,182,0.15)', fg: '#f472b6', border: '#f472b6' },
  { name: '恐惧', icon: '😱', bg: 'rgba(167,139,250,0.15)', fg: '#a78bfa', border: '#a78bfa' },
  { name: '减速', icon: '🐌', bg: 'rgba(148,163,184,0.15)', fg: '#94a3b8', border: '#94a3b8' },
  { name: '加速', icon: '⚡', bg: 'rgba(96,165,250,0.15)', fg: '#60a5fa', border: '#60a5fa' },
  { name: '隐形', icon: '👻', bg: 'rgba(226,232,240,0.08)', fg: '#e2e8f0', border: '#e2e8f0' },
  { name: '专注', icon: '🎯', bg: 'rgba(99,102,241,0.15)', fg: '#818cf8', border: '#818cf8' },
  { name: '祝福', icon: '✨', bg: 'rgba(245,158,11,0.15)', fg: '#fcd34d', border: '#fcd34d' },
]
</script>

<style scoped>
/* ========== 基础 ========== */
.design-sample {
  min-height: 100%;
  background: var(--bg-primary, #0f0f1a);
  color: var(--text-primary, #e2e8f0);
  padding: 0 0 48px;
}

/* ========== 英雄区 ========== */
.sample-hero {
  text-align: center;
  padding: 48px 24px 36px;
  background: linear-gradient(180deg, rgba(99,102,241,0.12) 0%, transparent 100%);
  border-bottom: 1px solid rgba(99,102,241,0.2);
  margin-bottom: 32px;
}
.hero-badge {
  display: inline-block;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 2px;
  text-transform: uppercase;
  color: #818cf8;
  background: rgba(99,102,241,0.12);
  border: 1px solid rgba(99,102,241,0.3);
  border-radius: 20px;
  padding: 4px 16px;
  margin-bottom: 16px;
}
.hero-title {
  font-size: 32px;
  font-weight: 800;
  background: linear-gradient(135deg, #818cf8, #f9a8d4, #fcd34d);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  margin-bottom: 12px;
  line-height: 1.2;
}
.hero-desc {
  font-size: 15px;
  color: #94a3b8;
  margin-bottom: 20px;
}
.hero-tags {
  display: flex;
  justify-content: center;
  gap: 8px;
  flex-wrap: wrap;
}
.tag {
  font-size: 12px;
  font-weight: 600;
  padding: 4px 12px;
  border-radius: 12px;
}
.tag.purple { background: rgba(99,102,241,0.2); color: #818cf8; border: 1px solid rgba(99,102,241,0.4); }
.tag.dark   { background: rgba(30,30,58,0.8);   color: #94a3b8; border: 1px solid rgba(148,163,184,0.2); }
.tag.gold   { background: rgba(245,158,11,0.15); color: #fcd34d; border: 1px solid rgba(245,158,11,0.3); }
.tag.red    { background: rgba(239,68,68,0.15);  color: #f87171; border: 1px solid rgba(239,68,68,0.3); }

/* ========== 通用 section ========== */
.section {
  padding: 0 24px;
  margin-bottom: 32px;
}
.section-title {
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 1px;
  text-transform: uppercase;
  color: #64748b;
  border-bottom: 1px solid rgba(255,255,255,0.06);
  padding-bottom: 10px;
  margin-bottom: 16px;
}

/* ========== Tab 导航 ========== */
.tab-bar {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.tab-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 9px 18px;
  border-radius: 10px;
  border: 1px solid rgba(255,255,255,0.08);
  background: rgba(255,255,255,0.04);
  color: #94a3b8;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  position: relative;
}
.tab-btn:hover {
  background: rgba(99,102,241,0.1);
  color: #c7d2fe;
  border-color: rgba(99,102,241,0.3);
}
.tab-btn.active {
  background: rgba(99,102,241,0.2);
  color: #818cf8;
  border-color: rgba(99,102,241,0.5);
  box-shadow: 0 0 12px rgba(99,102,241,0.2);
}
.tab-badge {
  font-size: 10px;
  font-weight: 700;
  background: #ec4899;
  color: white;
  border-radius: 6px;
  padding: 1px 5px;
  letter-spacing: 0.5px;
}

/* ========== 面板 ========== */
.tab-content {
  padding: 0 24px;
  margin-bottom: 32px;
}
.panel {
  background: rgba(255,255,255,0.03);
  border: 1px solid rgba(255,255,255,0.07);
  border-radius: 16px;
  padding: 24px;
  animation: fadeIn 0.2s ease;
}
@keyframes fadeIn { from { opacity: 0; transform: translateY(6px); } to { opacity: 1; transform: none; } }
.panel-title {
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 1px;
  text-transform: uppercase;
  color: #64748b;
  margin-bottom: 16px;
}

/* ========== 色彩 ========== */
.color-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.color-swatch {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}
.swatch-block {
  width: 56px;
  height: 56px;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.3);
}
.swatch-name {
  font-size: 11px;
  font-weight: 600;
  color: #94a3b8;
}
.swatch-hex {
  font-size: 10px;
  color: #475569;
  font-family: monospace;
}

.gradient-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.gradient-block {
  flex: 1;
  min-width: 140px;
  height: 64px;
  border-radius: 12px;
  display: flex;
  align-items: flex-end;
  padding: 8px 12px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.3);
}
.gradient-label {
  font-size: 12px;
  font-weight: 600;
  color: rgba(255,255,255,0.9);
  text-shadow: 0 1px 4px rgba(0,0,0,0.5);
}

/* ========== 角色卡片 ========== */
.char-grid {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  gap: 14px;
}
@media(max-width:900px) { .char-grid { grid-template-columns: 1fr 1fr; } }
@media(max-width:600px) { .char-grid { grid-template-columns: 1fr; } }

.char-card {
  background: rgba(30,30,58,0.8);
  border: 1px solid rgba(99,102,241,0.2);
  border-radius: 14px;
  padding: 16px;
  position: relative;
  overflow: hidden;
  transition: all 0.2s;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.char-card:hover {
  border-color: rgba(99,102,241,0.5);
  box-shadow: 0 8px 24px rgba(99,102,241,0.15);
  transform: translateY(-2px);
}
.char-card.featured {
  grid-row: span 2;
  border-color: rgba(245,158,11,0.4);
  background: linear-gradient(160deg,rgba(79,70,229,0.15),rgba(30,30,58,0.9));
}
.char-card.featured:hover {
  border-color: #f59e0b;
  box-shadow: 0 8px 32px rgba(245,158,11,0.2);
}
.char-card-bg {
  position: absolute;
  inset: 0;
  background: radial-gradient(ellipse at top right, rgba(99,102,241,0.08), transparent 60%);
  pointer-events: none;
}
.char-avatar-wrapper {
  position: relative;
  display: inline-block;
  width: 56px;
}
.char-avatar {
  width: 56px;
  height: 56px;
  border-radius: 14px;
  background: linear-gradient(135deg,rgba(99,102,241,0.3),rgba(139,92,246,0.3));
  border: 2px solid rgba(99,102,241,0.4);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
}
.char-status-dot {
  position: absolute;
  bottom: 2px;
  right: 2px;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  border: 2px solid #1e1e3a;
}
.char-status-dot.online { background: #10b981; }

.char-name {
  font-size: 17px;
  font-weight: 700;
  color: #e2e8f0;
}
.char-subtitle {
  font-size: 12px;
  color: #64748b;
  margin-top: 2px;
}
.char-tags-row {
  display: flex;
  gap: 6px;
  margin-top: 4px;
}
.ctag {
  font-size: 11px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 6px;
}
.ctag.lover { background: rgba(236,72,153,0.2); color: #f472b6; border: 1px solid rgba(236,72,153,0.3); }
.ctag.npc   { background: rgba(99,102,241,0.2); color: #818cf8; border: 1px solid rgba(99,102,241,0.3); }

.char-stats {
  display: flex;
  gap: 8px;
}
.stat-orb {
  flex: 1;
  border-radius: 10px;
  padding: 8px 4px;
  text-align: center;
  border: 1px solid rgba(255,255,255,0.08);
}
.stat-orb.hp   { background: rgba(16,185,129,0.1); border-color: rgba(16,185,129,0.3); }
.stat-orb.ac   { background: rgba(99,102,241,0.1); border-color: rgba(99,102,241,0.3); }
.stat-orb.init { background: rgba(245,158,11,0.1); border-color: rgba(245,158,11,0.3); }
.orb-value {
  font-size: 18px;
  font-weight: 800;
  color: #e2e8f0;
  line-height: 1;
}
.orb-label {
  font-size: 10px;
  font-weight: 600;
  color: #64748b;
  letter-spacing: 0.5px;
  margin-top: 2px;
}

.impression-bar-wrapper {
  background: rgba(236,72,153,0.06);
  border: 1px solid rgba(236,72,153,0.2);
  border-radius: 10px;
  padding: 10px 12px;
}
.impression-label {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #94a3b8;
  margin-bottom: 6px;
}
.impression-val {
  font-weight: 600;
  color: #f472b6;
}
.impression-track {
  height: 6px;
  background: rgba(255,255,255,0.06);
  border-radius: 3px;
  overflow: hidden;
  margin-bottom: 6px;
}
.impression-fill {
  height: 100%;
  background: linear-gradient(90deg,#be185d,#f472b6);
  border-radius: 3px;
  transition: width 0.4s ease;
}
.impression-status {
  font-size: 11px;
  color: #f472b6;
  font-weight: 600;
}

/* 小角色卡 */
.char-avatar-sm {
  font-size: 24px;
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: rgba(99,102,241,0.15);
  border: 1px solid rgba(99,102,241,0.2);
  display: flex;
  align-items: center;
  justify-content: center;
}
.char-info-sm { flex: 1; }
.char-name-sm { font-size: 14px; font-weight: 700; color: #e2e8f0; }
.char-subtitle-sm { font-size: 11px; color: #64748b; margin-top: 2px; }
.char-hp-sm { display: flex; flex-direction: column; align-items: flex-end; gap: 4px; }
.hp-bar-sm {
  width: 64px;
  height: 4px;
  background: rgba(255,255,255,0.08);
  border-radius: 2px;
  overflow: hidden;
}
.hp-fill-sm {
  height: 100%;
  border-radius: 2px;
  transition: width 0.3s;
}
.hp-num { font-size: 11px; color: #64748b; font-family: monospace; }

/* ========== 战斗 ========== */
.action-group { margin-bottom: 20px; }
.action-group-label {
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 1px;
  text-transform: uppercase;
  color: #475569;
  margin-bottom: 10px;
}
.action-btns {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
.action-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 12px 16px;
  border-radius: 12px;
  border: 1px solid rgba(255,255,255,0.08);
  cursor: pointer;
  font-size: 12px;
  font-weight: 600;
  min-width: 80px;
  transition: all 0.18s;
}
.action-btn.attack {
  background: rgba(239,68,68,0.12);
  border-color: rgba(239,68,68,0.3);
  color: #f87171;
}
.action-btn.attack:hover {
  background: rgba(239,68,68,0.22);
  box-shadow: 0 4px 16px rgba(239,68,68,0.25);
  transform: translateY(-2px);
}
.action-btn.spell {
  background: rgba(139,92,246,0.12);
  border-color: rgba(139,92,246,0.3);
  color: #a78bfa;
}
.action-btn.spell:hover {
  background: rgba(139,92,246,0.22);
  box-shadow: 0 4px 16px rgba(139,92,246,0.25);
  transform: translateY(-2px);
}
.action-btn.dash {
  background: rgba(16,185,129,0.12);
  border-color: rgba(16,185,129,0.3);
  color: #34d399;
}
.action-btn.dash:hover {
  background: rgba(16,185,129,0.22);
  box-shadow: 0 4px 16px rgba(16,185,129,0.25);
  transform: translateY(-2px);
}
.action-btn.help {
  background: rgba(59,130,246,0.12);
  border-color: rgba(59,130,246,0.3);
  color: #60a5fa;
}
.action-btn.help:hover {
  background: rgba(59,130,246,0.22);
  box-shadow: 0 4px 16px rgba(59,130,246,0.25);
  transform: translateY(-2px);
}
.action-btn.bonus {
  background: rgba(245,158,11,0.1);
  border-color: rgba(245,158,11,0.3);
  color: #fcd34d;
}
.action-btn.bonus:hover {
  background: rgba(245,158,11,0.2);
  box-shadow: 0 4px 16px rgba(245,158,11,0.2);
  transform: translateY(-2px);
}
.btn-icon { font-size: 20px; }
.btn-label { font-size: 13px; font-weight: 700; color: inherit; }
.btn-dice { font-size: 10px; opacity: 0.7; font-family: monospace; }

/* 骰子结果 */
.dice-result-area {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 96px;
  background: rgba(255,255,255,0.02);
  border: 1px dashed rgba(255,255,255,0.08);
  border-radius: 14px;
  padding: 16px;
  margin-bottom: 8px;
}
.dice-result {
  display: none;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  position: relative;
}
.dice-result.show {
  display: flex;
  animation: diceIn 0.3s cubic-bezier(0.34,1.56,0.64,1);
}
@keyframes diceIn {
  from { transform: scale(0.4) rotate(-20deg); opacity: 0; }
  to   { transform: scale(1) rotate(0deg); opacity: 1; }
}
.dice-emoji { font-size: 32px; }
.dice-number {
  font-size: 48px;
  font-weight: 900;
  color: #fcd34d;
  line-height: 1;
  text-shadow: 0 0 20px rgba(245,158,11,0.5);
}
.dice-action-label { font-size: 12px; color: #64748b; font-weight: 600; }
.dice-idle { color: #334155; font-size: 13px; }
.dice-glow {
  position: absolute;
  width: 80px;
  height: 80px;
  background: radial-gradient(circle, rgba(245,158,11,0.3), transparent);
  top: 50%;
  left: 50%;
  transform: translate(-50%,-50%);
  pointer-events: none;
}

/* 六维 */
.ability-grid {
  display: grid;
  grid-template-columns: repeat(6,1fr);
  gap: 8px;
}
@media(max-width:700px) { .ability-grid { grid-template-columns: repeat(3,1fr); } }
.ability-card {
  background: rgba(255,255,255,0.03);
  border: 1px solid rgba(255,255,255,0.07);
  border-radius: 12px;
  padding: 10px 6px;
  text-align: center;
  transition: all 0.18s;
}
.ability-card:hover {
  background: rgba(99,102,241,0.1);
  border-color: rgba(99,102,241,0.3);
  transform: translateY(-2px);
}
.ability-name { font-size: 11px; color: #64748b; font-weight: 600; margin-bottom: 6px; }
.ability-score { font-size: 22px; font-weight: 800; color: #e2e8f0; line-height: 1; }
.ability-mod { font-size: 13px; font-weight: 700; margin: 4px 0; }
.ability-mod.pos { color: #34d399; }
.ability-mod.neg { color: #f87171; }
.ability-bar {
  height: 3px;
  background: rgba(255,255,255,0.06);
  border-radius: 2px;
  overflow: hidden;
  margin-top: 6px;
}
.ability-fill {
  height: 100%;
  border-radius: 2px;
  transition: width 0.4s ease;
}

/* ========== 消息 ========== */
.message-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-height: 360px;
  overflow-y: auto;
  padding-right: 4px;
  margin-bottom: 16px;
}
.message-list::-webkit-scrollbar { width: 4px; }
.message-list::-webkit-scrollbar-thumb { background: rgba(99,102,241,0.3); border-radius: 2px; }

.msg-row {
  display: flex;
  gap: 10px;
  align-items: flex-end;
}
.msg-row.player {
  flex-direction: row-reverse;
}
.msg-avatar {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: rgba(99,102,241,0.2);
  border: 1px solid rgba(99,102,241,0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  flex-shrink: 0;
}
.msg-avatar.player {
  background: rgba(245,158,11,0.15);
  border-color: rgba(245,158,11,0.3);
}

.msg-bubble {
  max-width: 70%;
  padding: 10px 14px;
  border-radius: 14px;
  font-size: 14px;
  line-height: 1.6;
  color: #cbd5e1;
  position: relative;
}
.msg-bubble.dm {
  background: rgba(99,102,241,0.12);
  border: 1px solid rgba(99,102,241,0.25);
  border-radius: 14px 14px 14px 4px;
}
.msg-bubble.npc {
  background: rgba(236,72,153,0.1);
  border: 1px solid rgba(236,72,153,0.2);
  border-radius: 14px 14px 14px 4px;
}
.msg-bubble.player {
  background: rgba(245,158,11,0.12);
  border: 1px solid rgba(245,158,11,0.25);
  border-radius: 14px 14px 4px 14px;
  color: #e2e8f0;
}
.dm-badge {
  font-size: 11px;
  font-weight: 700;
  color: #818cf8;
  margin-bottom: 4px;
  letter-spacing: 0.5px;
}
.npc-name {
  font-size: 11px;
  font-weight: 700;
  color: #f472b6;
  margin-bottom: 4px;
}
.msg-meta {
  display: flex;
  gap: 8px;
  margin-top: 6px;
  align-items: center;
}
.msg-time {
  font-size: 11px;
  color: #475569;
}
.msg-roll {
  font-size: 11px;
  color: #fcd34d;
  background: rgba(245,158,11,0.1);
  border: 1px solid rgba(245,158,11,0.2);
  padding: 1px 7px;
  border-radius: 6px;
  font-family: monospace;
}

/* 输入框 */
.input-sample {
  border: 1px solid rgba(99,102,241,0.2);
  border-radius: 14px;
  overflow: hidden;
  background: rgba(255,255,255,0.02);
}
.input-toolbar {
  display: flex;
  gap: 4px;
  padding: 8px 12px;
  border-bottom: 1px solid rgba(255,255,255,0.05);
}
.input-tool {
  font-size: 12px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 6px;
  border: 1px solid rgba(255,255,255,0.08);
  background: rgba(255,255,255,0.04);
  color: #94a3b8;
  cursor: pointer;
  transition: all 0.15s;
}
.input-tool:hover {
  background: rgba(99,102,241,0.1);
  color: #818cf8;
  border-color: rgba(99,102,241,0.3);
}
.input-row {
  display: flex;
  align-items: flex-end;
  padding: 12px;
  gap: 8px;
}
.input-box {
  flex: 1;
  min-height: 40px;
  max-height: 120px;
  font-size: 14px;
  color: #e2e8f0;
  outline: none;
  overflow-y: auto;
  line-height: 1.6;
}
.input-box:empty::before {
  content: attr(placeholder);
  color: #334155;
}
.send-btn {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: linear-gradient(135deg, #4f46e5, #6366f1);
  border: none;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  flex-shrink: 0;
  transition: all 0.18s;
}
.send-btn:hover {
  box-shadow: 0 4px 16px rgba(99,102,241,0.4);
  transform: translateY(-1px);
}

/* ========== 高级属性 ========== */
.adv-group {
  margin-bottom: 20px;
}
.adv-group-title {
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 1px;
  text-transform: uppercase;
  color: #475569;
  margin-bottom: 12px;
}
.adv-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}
@media(max-width:500px) { .adv-grid { grid-template-columns: 1fr; } }
.adv-item {
  background: rgba(255,255,255,0.03);
  border: 1px solid rgba(255,255,255,0.06);
  border-radius: 10px;
  padding: 10px 12px;
}
.adv-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.adv-name { font-size: 13px; color: #94a3b8; font-weight: 500; }
.adv-val { font-size: 14px; font-weight: 700; color: #e2e8f0; font-family: monospace; }
.adv-track {
  height: 5px;
  background: rgba(255,255,255,0.06);
  border-radius: 3px;
  overflow: hidden;
}
.adv-fill {
  height: 100%;
  border-radius: 3px;
  transition: width 0.4s ease;
}

/* 技能等级 */
.skill-grade-row {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}
.skill-grade-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  background: rgba(255,255,255,0.03);
  border: 1px solid rgba(255,255,255,0.07);
  border-radius: 12px;
  padding: 12px 20px;
  min-width: 72px;
  transition: all 0.18s;
}
.skill-grade-card:hover {
  background: rgba(99,102,241,0.08);
  border-color: rgba(99,102,241,0.25);
  transform: translateY(-2px);
}
.sk-icon { font-size: 20px; }
.sk-name { font-size: 12px; color: #64748b; font-weight: 600; }
.sk-grade {
  font-size: 20px;
  font-weight: 900;
  padding: 2px 10px;
  border-radius: 6px;
}
.sk-grade.s { color: #fcd34d; background: rgba(245,158,11,0.15); border: 1px solid rgba(245,158,11,0.3); }
.sk-grade.a { color: #f472b6; background: rgba(236,72,153,0.12); border: 1px solid rgba(236,72,153,0.25); }
.sk-grade.b { color: #818cf8; background: rgba(99,102,241,0.12); border: 1px solid rgba(99,102,241,0.25); }
.sk-grade.c { color: #34d399; background: rgba(16,185,129,0.1); border: 1px solid rgba(16,185,129,0.2); }
.sk-grade.f { color: #f87171; background: rgba(239,68,68,0.1); border: 1px solid rgba(239,68,68,0.2); }
.sk-grade.d { color: #94a3b8; background: rgba(148,163,184,0.08); border: 1px solid rgba(148,163,184,0.15); }

/* ========== 按钮展示 ========== */
.btn-showcase {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.dnd-btn {
  padding: 9px 20px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  border: 1px solid transparent;
  transition: all 0.18s;
  line-height: 1;
}
.dnd-btn.primary {
  background: linear-gradient(135deg,#4f46e5,#6366f1);
  color: white;
  border-color: rgba(99,102,241,0.4);
  box-shadow: 0 2px 8px rgba(99,102,241,0.3);
}
.dnd-btn.primary:hover { box-shadow: 0 6px 20px rgba(99,102,241,0.45); transform: translateY(-2px); }
.dnd-btn.secondary {
  background: rgba(99,102,241,0.12);
  color: #818cf8;
  border-color: rgba(99,102,241,0.3);
}
.dnd-btn.secondary:hover { background: rgba(99,102,241,0.2); transform: translateY(-1px); }
.dnd-btn.danger {
  background: rgba(239,68,68,0.12);
  color: #f87171;
  border-color: rgba(239,68,68,0.3);
}
.dnd-btn.danger:hover { background: rgba(239,68,68,0.22); box-shadow: 0 4px 14px rgba(239,68,68,0.2); transform: translateY(-1px); }
.dnd-btn.success {
  background: rgba(16,185,129,0.12);
  color: #34d399;
  border-color: rgba(16,185,129,0.3);
}
.dnd-btn.success:hover { background: rgba(16,185,129,0.22); box-shadow: 0 4px 14px rgba(16,185,129,0.2); transform: translateY(-1px); }
.dnd-btn.ghost {
  background: transparent;
  color: #64748b;
  border-color: rgba(255,255,255,0.1);
}
.dnd-btn.ghost:hover { background: rgba(255,255,255,0.04); color: #94a3b8; }
.dnd-btn.icon-btn {
  background: rgba(245,158,11,0.12);
  color: #fcd34d;
  border-color: rgba(245,158,11,0.3);
}
.dnd-btn.icon-btn:hover { background: rgba(245,158,11,0.22); box-shadow: 0 4px 14px rgba(245,158,11,0.2); transform: translateY(-1px); }
.dnd-btn.glow {
  background: linear-gradient(135deg,rgba(99,102,241,0.3),rgba(139,92,246,0.3));
  color: #c4b5fd;
  border-color: rgba(139,92,246,0.5);
  box-shadow: 0 0 12px rgba(139,92,246,0.3), inset 0 0 12px rgba(139,92,246,0.1);
}
.dnd-btn.glow:hover { box-shadow: 0 0 24px rgba(139,92,246,0.5), inset 0 0 16px rgba(139,92,246,0.15); transform: translateY(-2px); }
.dnd-btn.loading {
  background: rgba(255,255,255,0.04);
  color: #475569;
  border-color: rgba(255,255,255,0.06);
  cursor: not-allowed;
}
.spin-icon {
  display: inline-block;
  animation: spin 1s linear infinite;
}
@keyframes spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }

/* ========== 状态徽章 ========== */
.badge-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.status-badge {
  font-size: 12px;
  font-weight: 600;
  padding: 4px 12px;
  border-radius: 20px;
  border: 1px solid;
  letter-spacing: 0.3px;
  transition: all 0.15s;
  cursor: default;
}
.status-badge:hover {
  transform: translateY(-1px);
  filter: brightness(1.15);
}

/* ========== 底部 ========== */
.sample-footer {
  text-align: center;
  padding: 24px;
  border-top: 1px solid rgba(255,255,255,0.06);
  margin-top: 16px;
}
.footer-info {
  display: flex;
  justify-content: center;
  gap: 12px;
  font-size: 12px;
  color: #334155;
  flex-wrap: wrap;
}
</style>

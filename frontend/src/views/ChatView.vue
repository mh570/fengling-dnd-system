<template>
  <div class="chat-view">
    <!-- 对话列表面板 -->
    <div class="conv-panel-overlay" :class="{ visible: convPanelOpen }" @click="convPanelOpen = false"></div>
    <aside class="conv-panel" :class="{ open: convPanelOpen }">
      <div class="conv-panel-header">
        <span class="conv-panel-title">对话历史</span>
        <button class="close-panel-btn" @click="convPanelOpen = false">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
        </button>
      </div>
      <button class="new-chat-btn" @click="newChat">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
        <span>新建对话</span>
      </button>
      <div class="conv-list">
        <div
          v-for="conv in conversations"
          :key="conv.id"
          class="conv-item"
          :class="{ active: currentConvId === conv.id }"
          @click="switchConversation(conv.id)"
        >
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>
          <span class="conv-item-title">{{ conv.title }}</span>
          <span class="conv-delete" @click.stop="deleteConversation(conv.id)">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 6h18M8 6V4h8v2M5 6v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V6"/></svg>
          </span>
        </div>
        <div v-if="conversations.length === 0" class="conv-empty">暂无对话记录</div>
      </div>
    </aside>

    <!-- 主聊天区域 -->
    <div class="chat-body">
      <!-- 顶部工具栏 -->
      <div class="chat-toolbar">
        <button class="toggle-panel-btn" @click="convPanelOpen = !convPanelOpen" :title="convPanelOpen ? '关闭对话列表' : '打开对话列表'">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="18" height="18" rx="2"/><line x1="9" y1="3" x2="9" y2="21"/></svg>
        </button>
        <span class="toolbar-title">凤铃 AI 助手</span>
        <div class="model-selector" @click.stop="showModelPicker = !showModelPicker">
          <span class="model-badge">{{ currentProviderName }}</span>
          <div v-if="showModelPicker" class="model-picker" @click.stop>
            <div class="model-picker-title">选择 AI 模型</div>
            <div
              v-for="p in aiProviders"
              :key="p.id"
              class="model-option"
              :class="{ active: selectedProvider === p.id, disabled: !p.configured }"
              @click="selectProvider(p)"
            >
              <span class="model-option-icon">{{ p.icon }}</span>
              <div class="model-option-info">
                <span class="model-option-name">{{ p.name }}</span>
                <span class="model-option-model">{{ p.model }}</span>
              </div>
              <span v-if="!p.configured" class="model-option-tag">未配置</span>
              <span v-else-if="p.isDefault" class="model-option-tag default-tag">默认</span>
              <svg v-if="selectedProvider === p.id && p.configured" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3"><polyline points="20 6 9 17 4 12"/></svg>
            </div>
          </div>
        </div>
        <div class="toolbar-spacer"></div>
        <!-- 生成进度 -->
        <div v-if="isLoading" class="stream-progress">
          <span class="progress-dot"></span>
          <span class="progress-text">生成中...</span>
          <span class="progress-chars">{{ streamCharCount }} 字</span>
          <span class="progress-elapsed">{{ streamElapsed }}s</span>
          <button class="stop-btn" @click="stopGeneration" title="中止生成">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="currentColor"><rect x="4" y="4" width="16" height="16" rx="2"/></svg>
          </button>
        </div>
        <div v-else-if="lastStreamTime > 0" class="stream-done">
          <span>已完成 · {{ lastStreamTime }}s · {{ lastStreamChars }} 字</span>
        </div>
        <!-- 工具按钮 -->
        <button class="toggle-panel-btn" @click="scrollToBottom" title="一键到底">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><polyline points="19 12 12 19 5 12"/></svg>
        </button>
        <button class="toggle-panel-btn" @click="confirmClear" title="清屏" style="color: var(--danger);">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 6h18M8 6V4h8v2M5 6v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V6"/></svg>
        </button>
      </div>

      <!-- 消息区域 -->
      <div class="messages-area" ref="messagesArea">
        <!-- 欢迎页 -->
        <div v-if="currentMessages.length === 0" class="welcome-screen">
          <div class="welcome-logo">
            <div class="logo-icon">
              <img :src="AI_AVATAR_URL" alt="AI" class="logo-avatar" />
            </div>
          </div>
          <h2>你好，我是凤铃 AI 助手</h2>
          <p>有什么可以帮你的？</p>
          <div class="quick-actions">
            <div class="quick-card" @click="quickSend('帮我写一段Python排序算法')">
              <div class="quick-icon"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="16 18 22 12 16 6"/><polyline points="8 6 2 12 8 18"/></svg></div>
              <div class="quick-text"><strong>编写代码</strong><span>帮我写一段Python排序算法</span></div>
            </div>
            <div class="quick-card" @click="quickSend('解释一下什么是微服务架构')">
              <div class="quick-icon"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/></svg></div>
              <div class="quick-text"><strong>知识问答</strong><span>解释一下什么是微服务架构</span></div>
            </div>
            <div class="quick-card" @click="quickSend('帮我分析一下系统当前的运行状况')">
              <div class="quick-icon"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 12h-4l-3 9L9 3l-3 9H2"/></svg></div>
              <div class="quick-text"><strong>系统分析</strong><span>帮我分析一下系统当前的运行状况</span></div>
            </div>
            <div class="quick-card" @click="quickSend('帮我优化一下这段代码的性能')">
              <div class="quick-icon"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"/></svg></div>
              <div class="quick-text"><strong>代码优化</strong><span>帮我优化一下这段代码的性能</span></div>
            </div>
          </div>
        </div>

        <!-- 消息列表 -->
        <div v-for="(msg, idx) in currentMessages" :key="idx" class="message-row" :class="msg.role">
          <div v-if="msg.role === 'user'" class="message user-message">
            <div class="message-avatar user-avatar">{{ username.charAt(0).toUpperCase() }}</div>
            <div class="message-content">
              <div class="message-bubble user-bubble"><p>{{ msg.content }}</p></div>
            </div>
          </div>
          <div v-else class="message ai-message">
            <div class="message-avatar ai-avatar">
              <img :src="AI_AVATAR_URL" alt="AI" class="ai-avatar-img" />
            </div>
            <div class="message-content">
              <div class="message-bubble ai-bubble">
                <div v-if="msg.loading && !msg.content" class="typing-indicator"><span></span><span></span><span></span></div>
                <div v-else v-html="renderMarkdown(msg.content || '')"></div>
              </div>
              <div class="message-actions" v-if="!msg.loading && msg.content">
                <button class="action-btn" title="复制" @click="copyMessage(msg.content)">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="9" y="9" width="13" height="13" rx="2" ry="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>
                </button>
                <!-- 继续对话按钮：仅在最后一条 AI 消息显示 -->
                <button v-if="idx === currentMessages.length - 1 && !isLoading" class="action-btn continue-btn" title="继续发送" @click="continueChat">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/></svg>
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 输入区域 -->
      <div class="input-area">
        <div class="input-wrapper">
          <textarea
            ref="inputRef"
            v-model="inputText"
            placeholder="输入你的问题..."
            rows="1"
            @keydown.enter.exact="handleSend"
            @input="autoResize"
            :disabled="isLoading"
          ></textarea>
          <!-- 中止按钮 -->
          <button v-if="isLoading" class="stop-send-btn" @click="stopGeneration" title="中止生成">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><rect x="4" y="4" width="16" height="16" rx="3"/></svg>
          </button>
          <!-- 发送按钮 -->
          <button v-else class="send-btn" :class="{ active: inputText.trim() }" @click="handleSend" :disabled="!inputText.trim()">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/></svg>
          </button>
        </div>
        <div class="input-hint">按 Enter 发送，Shift + Enter 换行</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, nextTick, onMounted, onUnmounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { ElMessageBox } from 'element-plus'

const AI_AVATAR_URL = '/resources/images/79b03d320932e57b.jpg'

interface Message {
  role: 'user' | 'assistant'
  content: string
  loading?: boolean
}

interface Conversation {
  id: string
  title: string
  messages: Message[]
  createdAt: number
}

const authStore = useAuthStore()
const username = computed(() => authStore.username || 'User')

const inputText = ref('')
const isLoading = ref(false)
const inputRef = ref<HTMLTextAreaElement>()
const messagesArea = ref<HTMLDivElement>()
const convPanelOpen = ref(false)
const aiModelName = ref('DeepSeek')
const selectedProvider = ref('qwen')
const currentProviderName = ref('通义千问')
const showModelPicker = ref(false)
const aiProviders = ref<any[]>([])

// 获取可用的 AI 模型列表
async function fetchProviders() {
  try {
    const token = localStorage.getItem('token')
    const headers: Record<string, string> = {}
    if (token) headers['Authorization'] = `Bearer ${token}`
    const res = await fetch('/api/chat/providers', { headers })
    if (res.ok) {
      const data = await res.json()
      if (data.code === 200 && data.data) {
        aiProviders.value = data.data
        // 优先读取本地保存的选择，否则使用默认配置
        const savedProvider = localStorage.getItem('fengling_selected_provider')
        if (savedProvider) {
          const saved = data.data.find((p: any) => p.id === savedProvider && p.configured)
          if (saved) {
            selectedProvider.value = saved.id
            currentProviderName.value = saved.name
          }
        }
        // 如果没有保存的选择，使用默认配置
        if (!localStorage.getItem('fengling_selected_provider')) {
          const defaultP = data.data.find((p: any) => p.isDefault && p.configured)
          const firstConfigured = data.data.find((p: any) => p.configured)
          const target = defaultP || firstConfigured
          if (target) {
            selectedProvider.value = target.id
            currentProviderName.value = target.name
          }
        }
      }
    }
  } catch (e) {
    console.warn('获取 AI 模型列表失败', e)
  }
}

function selectProvider(p: any) {
  if (!p.configured) return
  selectedProvider.value = p.id
  currentProviderName.value = p.name
  localStorage.setItem('fengling_selected_provider', p.id)
  showModelPicker.value = false
}

// 流式进度追踪
const streamCharCount = ref(0)
const streamElapsed = ref(0)
const lastStreamTime = ref(0)
const lastStreamChars = ref(0)
let streamTimer: ReturnType<typeof setInterval> | null = null
let streamStartTime = 0

// 中止生成
let abortController: AbortController | null = null

// 对话管理
const conversations = ref<Conversation[]>([])
const currentConvId = ref<string>('')

const currentMessages = computed(() => {
  const conv = conversations.value.find(c => c.id === currentConvId.value)
  return conv ? conv.messages : []
})

onMounted(() => {
  loadConversations()
  fetchProviders()
  // 点击空白处关闭模型选择器
  document.addEventListener('click', () => { showModelPicker.value = false })
})

// ============ 对话管理 ============

function loadConversations() {
  const saved = localStorage.getItem('fengling_conversations')
  if (saved) {
    try { conversations.value = JSON.parse(saved) } catch { conversations.value = [] }
  }
  if (conversations.value.length > 0) currentConvId.value = conversations.value[0].id
}

function saveConversations() {
  localStorage.setItem('fengling_conversations', JSON.stringify(conversations.value))
}

function newChat() {
  const conv: Conversation = { id: Date.now().toString(), title: '新对话', messages: [], createdAt: Date.now() }
  conversations.value.unshift(conv)
  currentConvId.value = conv.id
  saveConversations()
  convPanelOpen.value = false
}

function switchConversation(id: string) { currentConvId.value = id; convPanelOpen.value = false }

function deleteConversation(id: string) {
  // 删除对话时强制停止加载状态
  if (abortController) {
    abortController.abort()
    abortController = null
  }
  isLoading.value = false
  stopStreamTimer()

  const idx = conversations.value.findIndex(c => c.id === id)
  if (idx > -1) {
    conversations.value.splice(idx, 1)
    if (currentConvId.value === id) currentConvId.value = conversations.value[0]?.id || ''
    saveConversations()
  }
}

// ============ 中止生成 ============

function stopGeneration() {
  if (abortController) {
    abortController.abort()
    abortController = null
  }
  // 标记最后一条 AI 消息为已完成
  const conv = conversations.value.find(c => c.id === currentConvId.value)
  if (conv) {
    const lastMsg = conv.messages[conv.messages.length - 1]
    if (lastMsg && lastMsg.role === 'assistant') {
      lastMsg.loading = false
      if (!lastMsg.content) lastMsg.content = '（已中止生成）'
    }
  }
  isLoading.value = false
  stopStreamTimer()
  saveConversations()
}

// ============ 继续对话 ============

function continueChat() {
  if (inputRef.value) inputRef.value.focus()
}

function confirmClear() {
  ElMessageBox.confirm('确定要清空当前对话的所有消息吗？此操作不可撤销。', '确认清屏', {
    confirmButtonText: '确定清空',
    cancelButtonText: '取消',
    type: 'warning',
    confirmButtonClass: 'el-button--danger'
  }).then(() => {
    const conv = conversations.value.find(c => c.id === currentConvId.value)
    if (conv) {
      conv.messages = []
      saveConversations()
    }
  }).catch(() => {})
}

// ============ 流式进度计时器 ============

function startStreamTimer() {
  streamStartTime = Date.now()
  streamCharCount.value = 0
  streamElapsed.value = 0
  lastStreamTime.value = 0
  lastStreamChars.value = 0
  streamTimer = setInterval(() => { streamElapsed.value = Math.floor((Date.now() - streamStartTime) / 1000) }, 1000)
}

function stopStreamTimer() {
  if (streamTimer) { clearInterval(streamTimer); streamTimer = null }
  lastStreamTime.value = streamElapsed.value
  lastStreamChars.value = streamCharCount.value
}

// ============ 发送消息 ============

async function handleSend(e?: Event) {
  if (e instanceof KeyboardEvent && e.shiftKey) return
  e?.preventDefault()
  const text = inputText.value.trim()
  if (!text || isLoading.value) return

  if (!currentConvId.value) newChat()
  const conv = conversations.value.find(c => c.id === currentConvId.value)
  if (!conv) return

  conv.messages.push({ role: 'user', content: text })
  if (conv.messages.filter(m => m.role === 'user').length === 1) {
    conv.title = text.slice(0, 30) + (text.length > 30 ? '...' : '')
  }

  inputText.value = ''
  autoResize()
  isLoading.value = true

  const aiMsg: Message = { role: 'assistant', content: '', loading: true }
  conv.messages.push(aiMsg)
  saveConversations()
  await scrollToBottom()
  startStreamTimer()

  try {
    abortController = new AbortController()
    const token = localStorage.getItem('token')
    const response = await fetch('/api/chat/stream', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { 'Authorization': `Bearer ${token}` } : {})
      },
      body: JSON.stringify({ message: text, conversationId: conv.id, provider: selectedProvider.value }),
      signal: abortController.signal
    })

    if (!response.ok) throw new Error(`HTTP ${response.status}: ${response.statusText}`)

    const reader = response.body?.getReader()
    if (!reader) throw new Error('无法获取响应流')

    const decoder = new TextDecoder()
    let fullContent = ''
    let buffer = ''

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

        if (trimmed.startsWith('data:')) {
          const data = trimmed.slice(5).trim()
          if (data === '[DONE]') continue

          try {
            const parsed = JSON.parse(data)
            if (parsed && parsed.model) {
              // 收到模型名称，更新显示
              currentProviderName.value = parsed.model
            } else if (parsed && parsed.content) {
              fullContent += parsed.content
              streamCharCount.value = fullContent.length
              aiMsg.content = fullContent
              aiMsg.loading = false
              await scrollToBottom()
            }
          } catch {
            if (data && data.length > 0 && data !== 'unknown') {
              fullContent += data
              streamCharCount.value = fullContent.length
              aiMsg.content = fullContent
              aiMsg.loading = false
              await scrollToBottom()
            }
          }
        }
      }
    }

    // 处理 buffer 残留
    if (buffer.trim() && buffer.trim().startsWith('data:')) {
      const data = buffer.trim().slice(5).trim()
      if (data && data !== '[DONE]') {
        try {
          const parsed = JSON.parse(data)
          if (parsed?.content) { fullContent += parsed.content; aiMsg.content = fullContent; streamCharCount.value = fullContent.length }
        } catch {
          if (data && data !== 'unknown') { fullContent += data; aiMsg.content = fullContent }
        }
      }
    }

    if (!fullContent) { aiMsg.loading = false; aiMsg.content = generateLocalResponse(text) }

  } catch (err: any) {
    if (err.name === 'AbortError') {
      // 用户主动中止，已在 stopGeneration 中处理
      return
    }
    console.error('[Chat] SSE 请求失败:', err)
    aiMsg.loading = false
    if (err.message?.includes('401')) aiMsg.content = '登录已过期，请重新登录。'
    else aiMsg.content = generateLocalResponse(text)
  } finally {
    isLoading.value = false
    abortController = null
    stopStreamTimer()
    saveConversations()
    await scrollToBottom()
  }
}

function quickSend(text: string) { inputText.value = text; handleSend() }

// ============ 本地 AI 回复（API 未配置时的降级方案） ============

function generateLocalResponse(msg: string): string {
  const lower = msg.toLowerCase()
  if (lower.includes('你好') || lower.includes('hello') || lower.includes('hi'))
    return '你好！我是凤铃 AI 助手，很高兴为你服务。我可以帮你回答问题、编写代码、分析系统等。请问有什么需要帮助的？'
  if (lower.includes('排序') || lower.includes('sort'))
    return '### Python 排序算法\n\n**快速排序：**\n```python\ndef quick_sort(arr):\n    if len(arr) <= 1:\n        return arr\n    pivot = arr[len(arr) // 2]\n    left = [x for x in arr if x < pivot]\n    middle = [x for x in arr if x == pivot]\n    right = [x for x in arr if x > pivot]\n    return quick_sort(left) + middle + quick_sort(right)\n```\n\n时间复杂度：平均 O(n log n)。'
  if (lower.includes('微服务'))
    return '### 微服务架构\n\n微服务将应用拆分为独立小服务，各自运行部署。\n\n**核心要素：** 服务独立部署、API网关、消息队列通信、容器化(Docker/K8s)。'
  return `收到：「${msg}」\n\n当前为本地模式回复。AI 对话服务暂时不可用，请检查后端服务是否正常运行。`
}

// ============ 工具函数 ============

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

onUnmounted(() => { if (streamTimer) clearInterval(streamTimer) })
</script>

<style scoped>
.chat-view {
  display: flex;
  height: 100%;
  background: var(--chat-bg);
  color: var(--text-primary);
  position: relative;
  overflow: hidden;
}

/* ==================== 对话列表面板 ==================== */
.conv-panel-overlay {
  position: absolute; inset: 0;
  background: rgba(0,0,0,0.5); z-index: 20;
  opacity: 0; pointer-events: none;
  transition: opacity 0.25s ease;
  backdrop-filter: blur(2px);
}
.conv-panel-overlay.visible { opacity: 1; pointer-events: auto; }

.conv-panel {
  position: absolute; left: 0; top: 0; bottom: 0;
  width: 280px;
  background: var(--panel-bg);
  border-right: 1px solid var(--border-color);
  z-index: 30;
  transform: translateX(-100%);
  transition: transform 0.25s ease;
  display: flex; flex-direction: column;
}
.conv-panel.open { transform: translateX(0); }

.conv-panel-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 16px;
  border-bottom: 1px solid var(--border-color);
}
.conv-panel-title { font-size: 14px; font-weight: 600; color: var(--primary); }

.close-panel-btn {
  display: flex; align-items: center; justify-content: center;
  background: none; border: none;
  color: var(--text-tertiary); cursor: pointer;
  padding: 4px; border-radius: 6px; transition: all 0.15s;
}
.close-panel-btn:hover { color: var(--text-primary); background: var(--hover-bg); }

.new-chat-btn {
  display: flex; align-items: center; gap: 8px;
  margin: 12px 12px 8px; padding: 8px 12px;
  border-radius: 8px;
  background: var(--hover-bg);
  border: 1px solid var(--border-color);
  color: var(--primary); cursor: pointer;
  font-size: 13px; font-weight: 500; transition: all 0.2s;
}
.new-chat-btn:hover { border-color: var(--border-light); }

.conv-list { flex: 1; overflow-y: auto; padding: 4px 8px; }

.conv-item {
  display: flex; align-items: center; gap: 8px;
  padding: 9px 10px; border-radius: 8px;
  cursor: pointer; font-size: 13px;
  color: var(--text-tertiary); transition: all 0.15s;
}
.conv-item:hover { background: var(--hover-bg); color: var(--text-primary); }
.conv-item.active { background: var(--active-bg); color: var(--text-primary); }

.conv-item-title { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.conv-delete {
  opacity: 0; color: var(--danger); transition: opacity 0.15s;
  flex-shrink: 0; display: flex;
}
.conv-item:hover .conv-delete { opacity: 1; }

.conv-empty { text-align: center; padding: 32px 16px; color: var(--text-muted); font-size: 13px; }

/* ==================== 聊天主体 ==================== */
.chat-body { flex: 1; display: flex; flex-direction: column; min-width: 0; height: 100%; }

/* ==================== 工具栏 ==================== */
.chat-toolbar {
  display: flex; align-items: center; gap: 8px;
  padding: 8px 16px;
  border-bottom: 1px solid var(--border-color);
  background: var(--panel-bg); flex-shrink: 0;
}

.toggle-panel-btn {
  display: flex; align-items: center; justify-content: center;
  background: none; border: none;
  color: var(--text-tertiary); cursor: pointer;
  padding: 5px; border-radius: 6px; transition: all 0.15s;
}
.toggle-panel-btn:hover { color: var(--primary); background: var(--hover-bg); }

.toolbar-title { font-size: 14px; font-weight: 600; color: var(--text-primary); white-space: nowrap; }

.model-selector { position: relative; }

.model-badge {
  font-size: 10px; padding: 2px 7px; border-radius: 8px;
  background: var(--active-bg); color: var(--primary);
  font-weight: 500; white-space: nowrap; cursor: pointer;
  transition: background 0.2s;
}
.model-badge:hover { background: var(--hover-bg); }

.model-picker {
  position: absolute; top: 100%; left: 50%; transform: translateX(-50%);
  margin-top: 6px; min-width: 240px;
  background: var(--bg-secondary); border: 1px solid var(--border);
  border-radius: 10px; padding: 6px; z-index: 100;
  box-shadow: 0 8px 24px rgba(0,0,0,0.2);
}
.model-picker-title {
  font-size: 11px; color: var(--text-secondary); padding: 6px 10px 4px;
  font-weight: 600;
}
.model-option {
  display: flex; align-items: center; gap: 10px;
  padding: 8px 10px; border-radius: 8px; cursor: pointer;
  transition: background 0.15s;
}
.model-option:hover:not(.disabled) { background: var(--hover-bg); }
.model-option.active { background: var(--active-bg); }
.model-option.disabled { opacity: 0.4; cursor: not-allowed; }
.model-option-icon { font-size: 18px; flex-shrink: 0; }
.model-option-info { flex: 1; min-width: 0; }
.model-option-name { display: block; font-size: 13px; font-weight: 500; color: var(--text-primary); }
.model-option-model { display: block; font-size: 10px; color: var(--text-secondary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.model-option-tag {
  font-size: 9px; padding: 1px 6px; border-radius: 4px;
  background: var(--text-secondary); color: var(--bg-primary);
  flex-shrink: 0;
}
.model-option-tag.default-tag { background: var(--primary); color: #fff; }
.model-option svg { color: var(--primary); flex-shrink: 0; }

.toolbar-spacer { flex: 1; }

/* 流式进度 */
.stream-progress {
  display: flex; align-items: center; gap: 6px;
  font-size: 12px; color: var(--primary);
  background: var(--progress-bg);
  padding: 3px 10px; border-radius: 12px;
  border: 1px solid var(--progress-border);
}

.progress-dot {
  width: 6px; height: 6px; border-radius: 50%;
  background: var(--primary); animation: pulse 1.2s infinite;
}
@keyframes pulse { 0%, 100% { opacity: 0.4; } 50% { opacity: 1; } }

.progress-text { font-weight: 500; }
.progress-chars, .progress-elapsed { color: var(--text-tertiary); }

/* 中止按钮（工具栏内） */
.stop-btn {
  display: flex; align-items: center; justify-content: center;
  background: var(--danger); border: none;
  color: white; cursor: pointer;
  width: 20px; height: 20px; border-radius: 50%;
  margin-left: 4px; transition: all 0.15s;
}
.stop-btn:hover { opacity: 0.85; }

.stream-done { font-size: 11px; color: var(--text-muted); white-space: nowrap; }

/* ==================== 消息区域 ==================== */
.messages-area { flex: 1; overflow-y: auto; padding: 0; }

.welcome-screen {
  display: flex; flex-direction: column; align-items: center;
  justify-content: center; height: 100%; padding: 32px 20px;
}
.welcome-logo { margin-bottom: 20px; }
.logo-icon {
  width: 56px; height: 56px; border-radius: 16px;
  background: var(--logo-bg);
  display: flex; align-items: center; justify-content: center;
  border: 1px solid var(--border-light);
  overflow: hidden;
}
.logo-avatar { width: 100%; height: 100%; object-fit: cover; }
.welcome-screen h2 { font-size: 18px; font-weight: 600; color: var(--text-primary); margin-bottom: 6px; text-align: center; }
.welcome-screen p { font-size: 13px; color: var(--text-tertiary); margin-bottom: 28px; }

.quick-actions { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; max-width: 520px; width: 100%; }

.quick-card {
  display: flex; align-items: center; gap: 10px; padding: 12px;
  border-radius: 10px; background: var(--panel-bg);
  border: 1px solid var(--border-color); cursor: pointer; transition: all 0.2s;
}
.quick-card:hover { border-color: var(--border-light); background: var(--hover-bg); transform: translateY(-1px); }
@media (hover: none) { .quick-card:hover { transform: none; } }

.quick-icon {
  width: 34px; height: 34px; border-radius: 8px;
  background: var(--active-bg);
  display: flex; align-items: center; justify-content: center;
  color: var(--primary); flex-shrink: 0;
}
.quick-text { min-width: 0; }
.quick-text strong { display: block; font-size: 12px; color: var(--text-primary); margin-bottom: 2px; font-weight: 600; }
.quick-text span { font-size: 11px; color: var(--text-tertiary); display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

/* ==================== 消息样式 ==================== */
.message-row { padding: 16px 16px 6px; }
.message { display: flex; gap: 10px; max-width: 780px; margin: 0 auto; }

.message-avatar {
  width: 28px; height: 28px; border-radius: 8px;
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0; font-size: 11px; font-weight: 600; margin-top: 2px;
}
.user-avatar { background: linear-gradient(135deg, var(--primary), #bb9af7); color: white; }
.ai-avatar { background: var(--active-bg); border: 1px solid var(--border-light); overflow: hidden; }
.ai-avatar-img { width: 100%; height: 100%; object-fit: cover; }

.message-content { flex: 1; min-width: 0; }

.message-bubble {
  padding: 10px 14px; border-radius: 12px;
  font-size: 14px; line-height: 1.7; word-break: break-word;
}
.user-bubble { background: var(--active-bg); color: var(--text-primary); border-top-left-radius: 4px; }
.ai-bubble { color: var(--text-primary); background: transparent; padding: 4px 0; }

/* AI 气泡内容样式 */
.ai-bubble :deep(h1), .ai-bubble :deep(h2), .ai-bubble :deep(h3) {
  color: var(--text-primary); font-weight: 600; margin: 12px 0 6px;
}
.ai-bubble :deep(h3) { font-size: 15px; }
.ai-bubble :deep(strong) { color: var(--text-primary); font-weight: 600; }
.ai-bubble :deep(code) {
  background: var(--active-bg); padding: 2px 6px; border-radius: 4px;
  font-family: 'JetBrains Mono', 'Consolas', monospace; font-size: 13px; color: var(--code-color);
}
.ai-bubble :deep(pre) {
  background: var(--code-bg); border: 1px solid var(--border-color);
  border-radius: 10px; padding: 14px; overflow-x: auto; margin: 10px 0;
}
.ai-bubble :deep(pre code) { background: none; padding: 0; color: var(--text-primary); font-size: 13px; line-height: 1.6; }
.ai-bubble :deep(li) { margin-left: 20px; list-style: disc; margin-bottom: 4px; }
.ai-bubble :deep(p) { margin: 6px 0; }

.message-actions { display: flex; gap: 4px; margin-top: 6px; opacity: 0; transition: opacity 0.15s; }
.message-row:hover .message-actions { opacity: 1; }

.action-btn {
  background: none; border: 1px solid var(--border-color);
  border-radius: 6px; padding: 5px; color: var(--text-tertiary);
  cursor: pointer; display: flex; align-items: center; transition: all 0.15s;
}
.action-btn:hover { color: var(--primary); border-color: var(--border-light); background: var(--hover-bg); }

.continue-btn:hover { color: #3fb950; border-color: #238636; }

/* 打字指示器 */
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
  padding: 10px 16px 14px; flex-shrink: 0;
  padding-bottom: max(14px, env(safe-area-inset-bottom));
}

.input-wrapper {
  max-width: 780px; margin: 0 auto;
  display: flex; align-items: flex-end; gap: 8px;
  background: var(--panel-bg);
  border: 1px solid var(--border-color);
  border-radius: 12px; padding: 8px 12px;
  transition: border-color 0.2s;
}
.input-wrapper:focus-within { border-color: var(--border-light); }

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
.send-btn.active { background: var(--primary); color: white; }
.send-btn:disabled { cursor: not-allowed; }
.send-btn.active:hover { opacity: 0.85; }

.stop-send-btn { background: var(--danger); color: white; }
.stop-send-btn:hover { opacity: 0.85; }

@media (hover: none) { .send-btn, .stop-send-btn { width: 38px; height: 38px; } }

.input-hint { text-align: center; font-size: 11px; color: var(--text-muted); margin-top: 5px; }

/* ==================== 滚动条 ==================== */
.messages-area::-webkit-scrollbar, .conv-list::-webkit-scrollbar { width: 4px; }
.messages-area::-webkit-scrollbar-track, .conv-list::-webkit-scrollbar-track { background: transparent; }
.messages-area::-webkit-scrollbar-thumb, .conv-list::-webkit-scrollbar-thumb {
  background: var(--border-light); border-radius: 2px;
}

/* ==================== 响应式 ==================== */
@media (max-width: 768px) {
  .quick-actions { grid-template-columns: 1fr; gap: 8px; }
  .message-row { padding: 12px 10px 4px; }
  .message { gap: 8px; }
  .message-avatar { width: 26px; height: 26px; font-size: 10px; }
  .message-bubble { padding: 8px 10px; font-size: 14px; border-radius: 10px; }
  .message-actions { opacity: 1; }
  .welcome-screen { padding: 20px 16px; }
  .welcome-screen h2 { font-size: 16px; }
  .logo-icon { width: 48px; height: 48px; }
  .input-area { padding: 8px 10px max(10px, env(safe-area-inset-bottom)); }
  .input-wrapper { padding: 8px 10px; border-radius: 10px; }
}
</style>

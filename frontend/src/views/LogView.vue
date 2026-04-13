<template>
  <div class="log-view">
    <!-- 顶部工具栏 -->
    <div class="log-toolbar">
      <div class="toolbar-left">
        <div class="log-title">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/>
            <polyline points="14 2 14 8 20 8"/>
            <line x1="16" y1="13" x2="8" y2="13"/>
            <line x1="16" y1="17" x2="8" y2="17"/>
            <polyline points="10 9 9 9 8 9"/>
          </svg>
          系统日志
        </div>

        <div class="conn-badge" :class="{ connected: sseConnected }">
          <span class="dot"></span>
          {{ sseConnected ? '实时' : '离线' }}
        </div>

        <!-- 统计标签 -->
        <div class="stat-badges">
          <span class="badge error" v-if="counts.error > 0">{{ counts.error }} 错误</span>
          <span class="badge warn" v-if="counts.warn > 0">{{ counts.warn }} 警告</span>
          <span class="badge info">{{ counts.info }} 信息</span>
          <span class="badge success" v-if="counts.success > 0">{{ counts.success }} 成功</span>
        </div>
      </div>

      <div class="toolbar-right">
        <!-- 级别过滤 -->
        <select v-model="filterLevel" class="filter-select">
          <option value="all">全部级别</option>
          <option value="ERROR">错误</option>
          <option value="WARN">警告</option>
          <option value="INFO">信息</option>
          <option value="SUCCESS">成功</option>
          <option value="DEBUG">调试</option>
        </select>

        <!-- 模块过滤 -->
        <select v-model="filterModule" class="filter-select">
          <option value="all">全部模块</option>
          <option v-for="m in modules" :key="m" :value="m">{{ m }}</option>
        </select>

        <button class="tool-btn" @click="autoScroll = !autoScroll" :class="{ active: autoScroll }">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M12 5v14M19 12l-7 7-7-7"/>
          </svg>
          {{ autoScroll ? '自动滚动' : '手动' }}
        </button>

        <button class="tool-btn" @click="exportLogs">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/>
            <polyline points="7 10 12 15 17 10"/>
            <line x1="12" y1="15" x2="12" y2="3"/>
          </svg>
          导出
        </button>

        <button class="tool-btn danger" @click="clearLogs">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="3 6 5 6 21 6"/>
            <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
          </svg>
          清空
        </button>
      </div>
    </div>

    <!-- 日志列表 -->
    <div class="log-list" ref="logListRef" @scroll="onScroll">
      <div v-if="displayLogs.length === 0" class="log-empty">
        <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1">
          <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/>
          <polyline points="14 2 14 8 20 8"/>
        </svg>
        <p>等待日志...</p>
        <span>系统运行日志将实时显示在此</span>
      </div>
      <div
        v-for="(log, idx) in displayLogs"
        :key="log.id || idx"
        class="log-item"
        :class="log.level.toLowerCase()"
      >
        <span class="log-time">{{ formatTs(log.timestamp) }}</span>
        <span class="log-level" :class="log.level.toLowerCase()">
          <svg v-if="log.level === 'ERROR'" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/></svg>
          <svg v-else-if="log.level === 'WARN'" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>
          <svg v-else-if="log.level === 'SUCCESS'" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
          <svg v-else-if="log.level === 'INFO'" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/></svg>
          <svg v-else width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="2" y="3" width="20" height="14" rx="2"/><line x1="8" y1="21" x2="16" y2="21"/><line x1="12" y1="17" x2="12" y2="21"/></svg>
          {{ levelText(log.level) }}
        </span>
        <span class="log-module">{{ log.module }}</span>
        <span class="log-message">{{ log.message }}</span>
        <span class="log-detail" v-if="log.detail" :title="log.detail">{{ log.detail }}</span>
      </div>
    </div>

    <!-- 底部状态栏 -->
    <div class="log-footer">
      <span>共 {{ displayLogs.length }} 条显示 ({{ allLogs.length }} 总计)</span>
      <span v-if="filterLevel !== 'all' || filterModule !== 'all'">
        · 已过滤
        <button class="clear-filter" @click="filterLevel = 'all'; filterModule = 'all'">清除</button>
      </span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, nextTick, onMounted, onUnmounted } from 'vue'
import { useLogStore } from '@/stores/log'
import { logApi } from '@/api'

interface LogItem {
  id?: number
  level: string
  module: string
  message: string
  detail?: string
  timestamp: string
}

const logStore = useLogStore()
const logListRef = ref<HTMLElement>()
const autoScroll = ref(true)
const filterLevel = ref('all')
const filterModule = ref('all')
const sseConnected = ref(false)
const allLogs = ref<LogItem[]>([])
const MAX_LOGS = 2000

let sseSource: EventSource | null = null

// 模块列表
const modules = computed(() => {
  const set = new Set(allLogs.value.map(l => l.module))
  return Array.from(set).sort()
})

// 统计
const counts = computed(() => {
  const c = { error: 0, warn: 0, info: 0, success: 0, debug: 0 }
  for (const l of allLogs.value) {
    const lv = l.level.toUpperCase()
    if (lv === 'ERROR') c.error++
    else if (lv === 'WARN') c.warn++
    else if (lv === 'SUCCESS') c.success++
    else if (lv === 'DEBUG') c.debug++
    else c.info++
  }
  return c
})

// 过滤后的日志
const displayLogs = computed(() => {
  let list = allLogs.value
  if (filterLevel.value !== 'all') {
    list = list.filter(l => l.level.toUpperCase() === filterLevel.value)
  }
  if (filterModule.value !== 'all') {
    list = list.filter(l => l.module === filterModule.value)
  }
  return list
})

function addLogItem(item: LogItem) {
  allLogs.value.push(item)
  if (allLogs.value.length > MAX_LOGS) {
    allLogs.value = allLogs.value.slice(-MAX_LOGS)
  }
}

// SSE 连接
function connectSSE() {
  if (sseSource) sseSource.close()

  const token = localStorage.getItem('token')
  const url = token
    ? `/api/logs/stream?token=${encodeURIComponent(token)}`
    : '/api/logs/stream'

  sseSource = new EventSource(url)

  sseSource.addEventListener('init', (event) => {
    try {
      const data = JSON.parse(event.data)
      if (Array.isArray(data)) {
        allLogs.value = data.map(formatLogFromBackend)
        sseConnected.value = true
      }
    } catch (e) {
      console.error('SSE init 解析失败:', e)
    }
  })

  sseSource.addEventListener('log', (event) => {
    try {
      const data = JSON.parse(event.data)
      addLogItem(formatLogFromBackend(data))
      sseConnected.value = true
    } catch (e) {
      console.error('SSE log 解析失败:', e)
    }
  })

  sseSource.addEventListener('heartbeat', () => {
    sseConnected.value = true
  })

  sseSource.onerror = () => {
    sseConnected.value = false
    setTimeout(() => {
      if (sseSource?.readyState === EventSource.CLOSED) {
        connectSSE()
      }
    }, 5000)
  }

  sseSource.onopen = () => {
    sseConnected.value = true
  }
}

function formatLogFromBackend(raw: any): LogItem {
  return {
    id: raw.id,
    level: (raw.level || 'INFO').toUpperCase(),
    module: raw.module || '未知',
    message: raw.message || '',
    detail: raw.detail || '',
    timestamp: raw.timestamp || new Date().toISOString()
  }
}

function formatTs(ts: string): string {
  try {
    const d = new Date(ts)
    if (isNaN(d.getTime())) return ts
    return d.toLocaleString('zh-CN', {
      hour12: false,
      year: 'numeric', month: '2-digit', day: '2-digit',
      hour: '2-digit', minute: '2-digit', second: '2-digit'
    })
  } catch {
    return ts
  }
}

function levelText(level: string): string {
  const map: Record<string, string> = { ERROR: '错误', WARN: '警告', INFO: '信息', SUCCESS: '成功', DEBUG: '调试' }
  return map[(level || '').toUpperCase()] || level
}

function onScroll() {
  if (!logListRef.value) return
  const { scrollTop, scrollHeight, clientHeight } = logListRef.value
  autoScroll.value = scrollHeight - scrollTop - clientHeight < 50
}

async function clearLogs() {
  try {
    await logApi.clearLogs()
    allLogs.value = []
    logStore.info('日志系统', '日志已清空')
  } catch (e: any) {
    logStore.error('日志系统', '清空日志失败: ' + e.message)
  }
}

function exportLogs() {
  const text = displayLogs.value.map(l =>
    `[${formatTs(l.timestamp)}] [${l.level}] [${l.module}] ${l.message}${l.detail ? ' | ' + l.detail : ''}`
  ).join('\n')
  const blob = new Blob([text], { type: 'text/plain;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `system_log_${new Date().toISOString().slice(0, 19).replace(/:/g, '-')}.txt`
  a.click()
  URL.revokeObjectURL(url)
  logStore.info('日志系统', '日志已导出')
}

// 自动滚动
watch(() => allLogs.value.length, () => {
  if (autoScroll.value) {
    nextTick(() => {
      if (logListRef.value) {
        logListRef.value.scrollTop = logListRef.value.scrollHeight
      }
    })
  }
})

// 拦截 logStore 的日志，同时发送到后端
watch(() => logStore.logs.length, (newLen, oldLen) => {
  if (newLen > oldLen && newLen > 0) {
    const latest = logStore.logs[newLen - 1]
    // 发送到后端（fire-and-forget）
    logApi.addLog(latest.level, latest.module, latest.message, latest.detail).catch(() => {})
  }
})

onMounted(() => {
  logStore.info('日志系统', '日志页面已加载，连接 SSE...')
  connectSSE()
})

onUnmounted(() => {
  if (sseSource) {
    sseSource.close()
    sseSource = null
  }
})
</script>

<style scoped>
.log-view {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #0f0f1a;
  border-radius: 14px;
  border: 1px solid rgba(99, 102, 241, 0.1);
  overflow: hidden;
  color: #e2e8f0;
  font-family: -apple-system, 'Segoe UI', 'Microsoft YaHei', sans-serif;
}

/* 工具栏 */
.log-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  background: rgba(26, 26, 46, 0.9);
  border-bottom: 1px solid rgba(99, 102, 241, 0.1);
  flex-shrink: 0;
  gap: 12px;
  flex-wrap: wrap;
}

.toolbar-left, .toolbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.log-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 700;
  color: #a5b4fc;
}

.conn-badge {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
  background: rgba(239, 68, 68, 0.1);
  color: #f87171;
  font-weight: 600;
}

.conn-badge.connected {
  background: rgba(22, 163, 74, 0.12);
  color: #16a34a;
  border: 1px solid rgba(22, 163, 74, 0.25);
}

.conn-badge .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #ef4444;
}

.conn-badge.connected .dot {
  background: #16a34a;
  animation: pulse 2s infinite;
  box-shadow: 0 0 6px rgba(22, 163, 74, 0.6);
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}

.stat-badges {
  display: flex;
  gap: 6px;
}

.badge {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
  font-weight: 600;
}

.badge.error { background: rgba(239, 68, 68, 0.15); color: #dc2626; }
.badge.warn { background: rgba(234, 179, 8, 0.15); color: #ca8a04; }
.badge.info { background: rgba(59, 130, 246, 0.15); color: #2563eb; }
.badge.success { background: rgba(22, 163, 74, 0.15); color: #16a34a; }

.filter-select {
  padding: 5px 10px;
  border-radius: 6px;
  border: 1px solid rgba(99, 102, 241, 0.15);
  background: rgba(15, 15, 26, 0.8);
  color: #e2e8f0;
  font-size: 12px;
  outline: none;
  cursor: pointer;
}

.filter-select:focus { border-color: #6366f1; }

.tool-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 5px 10px;
  border-radius: 6px;
  border: 1px solid rgba(99, 102, 241, 0.15);
  background: rgba(15, 15, 26, 0.8);
  color: #94a3b8;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.15s;
}

.tool-btn:hover { border-color: #6366f1; color: #a5b4fc; }
.tool-btn.active { color: #6366f1; border-color: #6366f1; background: rgba(99, 102, 241, 0.1); }
.tool-btn.danger:hover { border-color: #ef4444; color: #f87171; }

/* 日志列表 */
.log-list {
  flex: 1;
  overflow-y: auto;
  padding: 4px 0;
  font-family: 'Cascadia Code', 'Consolas', 'Courier New', monospace;
  font-size: 12px;
}

.log-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 5px 20px;
  border-bottom: 1px solid rgba(99, 102, 241, 0.04);
  transition: background 0.1s;
  line-height: 1.6;
}

.log-item:hover { background: rgba(99, 102, 241, 0.06); }
.log-item.error { background: rgba(239, 68, 68, 0.04); }
.log-item.error:hover { background: rgba(239, 68, 68, 0.08); }
.log-item.warn { background: rgba(234, 179, 8, 0.02); }
.log-item.warn:hover { background: rgba(234, 179, 8, 0.06); }
.log-item.success { background: rgba(34, 197, 94, 0.02); }
.log-item.success:hover { background: rgba(34, 197, 94, 0.06); }

.log-time {
  color: #64748b;
  white-space: nowrap;
  min-width: 170px;
  font-size: 11px;
  padding-top: 1px;
}

.log-level {
  display: flex;
  align-items: center;
  gap: 3px;
  padding: 0 6px;
  border-radius: 4px;
  font-size: 10px;
  font-weight: 700;
  text-transform: uppercase;
  min-width: 52px;
  justify-content: center;
  white-space: nowrap;
}

.log-level.error { background: rgba(239, 68, 68, 0.15); color: #ef4444; }
.log-level.warn { background: rgba(234, 179, 8, 0.15); color: #eab308; }
.log-level.info { background: rgba(59, 130, 246, 0.12); color: #3b82f6; }
.log-level.success { background: rgba(34, 197, 94, 0.15); color: #22c55e; }
.log-level.debug { background: rgba(156, 163, 175, 0.12); color: #9ca3af; }

.log-module {
  color: #818cf8;
  font-weight: 600;
  min-width: 80px;
  white-space: nowrap;
}

.log-message {
  color: #e2e8f0;
  flex: 1;
  word-break: break-all;
}

.log-detail {
  color: #64748b;
  font-size: 11px;
  max-width: 300px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.log-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #475569;
  gap: 12px;
}

.log-empty p { font-size: 16px; font-weight: 600; font-family: system-ui, sans-serif; }
.log-empty span { font-size: 13px; font-family: system-ui, sans-serif; }

/* 底部状态栏 */
.log-footer {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 20px;
  border-top: 1px solid rgba(99, 102, 241, 0.1);
  background: rgba(26, 26, 46, 0.9);
  font-size: 11px;
  color: #64748b;
  flex-shrink: 0;
}

.clear-filter {
  background: none;
  border: none;
  color: #818cf8;
  cursor: pointer;
  font-size: 11px;
  text-decoration: underline;
}

.clear-filter:hover { opacity: 0.7; }

.log-list::-webkit-scrollbar { width: 7px; }
.log-list::-webkit-scrollbar-track { background: transparent; }
.log-list::-webkit-scrollbar-thumb { background: rgba(99, 102, 241, 0.3); border-radius: 4px; }
</style>

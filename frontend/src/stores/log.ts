import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export interface LogEntry {
  id: string
  timestamp: string
  level: 'info' | 'warn' | 'error' | 'debug' | 'success'
  module: string
  message: string
  detail?: string
}

export const useLogStore = defineStore('log', () => {
  const logs = ref<LogEntry[]>([])
  const maxLogs = 2000
  const filterLevel = ref<string>('all')
  const filterModule = ref<string>('all')

  const filteredLogs = computed(() => {
    let list = [...logs.value]
    if (filterLevel.value !== 'all') {
      list = list.filter(l => l.level === filterLevel.value)
    }
    if (filterModule.value !== 'all') {
      list = list.filter(l => l.module === filterModule.value)
    }
    return list
  })

  const modules = computed(() => {
    const set = new Set(logs.value.map(l => l.module))
    return Array.from(set).sort()
  })

  const stats = computed(() => ({
    total: logs.value.length,
    error: logs.value.filter(l => l.level === 'error').length,
    warn: logs.value.filter(l => l.level === 'warn').length,
    info: logs.value.filter(l => l.level === 'info').length,
    success: logs.value.filter(l => l.level === 'success').length,
    debug: logs.value.filter(l => l.level === 'debug').length
  }))

  function generateId(): string {
    return Date.now().toString(36) + Math.random().toString(36).slice(2, 6)
  }

  function addLog(level: LogEntry['level'], module: string, message: string, detail?: string) {
    const entry: LogEntry = {
      id: generateId(),
      timestamp: new Date().toLocaleString('zh-CN', { hour12: false }),
      level,
      module,
      message,
      detail
    }
    logs.value.push(entry)
    if (logs.value.length > maxLogs) {
      logs.value = logs.value.slice(-maxLogs)
    }
    // 同时输出到控制台
    const consoleFn = level === 'error' ? console.error : level === 'warn' ? console.warn : level === 'debug' ? console.debug : console.log
    consoleFn(`[${level.toUpperCase()}][${module}] ${message}`, detail || '')
  }

  function info(module: string, message: string, detail?: string) { addLog('info', module, message, detail) }
  function warn(module: string, message: string, detail?: string) { addLog('warn', module, message, detail) }
  function error(module: string, message: string, detail?: string) { addLog('error', module, message, detail) }
  function debug(module: string, message: string, detail?: string) { addLog('debug', module, message, detail) }
  function success(module: string, message: string, detail?: string) { addLog('success', module, message, detail) }

  function clearLogs() { logs.value = [] }
  function clearBefore(timestamp: string) {
    logs.value = logs.value.filter(l => l.timestamp > timestamp)
  }

  return {
    logs, filteredLogs, modules, stats, filterLevel, filterModule,
    addLog, info, warn, error, debug, success, clearLogs, clearBefore
  }
})

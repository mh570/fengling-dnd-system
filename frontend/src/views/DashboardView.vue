<template>
  <div class="dashboard">
    <!-- 资源统计卡片 -->
    <div class="stats-grid">
      <div class="stat-card" v-for="stat in statCards" :key="stat.key">
        <div class="stat-icon" :style="{ background: stat.gradient }">
          <el-icon :size="22" color="white"><component :is="stat.icon" /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">{{ stat.label }}</div>
          <div class="stat-value">{{ stat.value }}</div>
          <el-progress
            :percentage="stat.percent"
            :color="stat.color"
            :stroke-width="4"
            :show-text="false"
            class="stat-progress"
          />
        </div>
        <div class="stat-percent" :style="{ color: stat.color }">
          {{ stat.percent.toFixed(1) }}%
        </div>
      </div>
    </div>

    <!-- GPU 信息卡片 -->
    <div v-if="gpuInfo" class="gpu-card">
      <div class="card-header">
        <span>GPU 信息</span>
        <el-tag size="small" type="success">{{ gpuInfo.gpuName }}</el-tag>
      </div>
      <div class="gpu-stats">
        <div class="gpu-stat">
          <span class="gpu-stat-label">使用率</span>
          <el-progress :percentage="gpuInfo.gpuUsage || 0" :color="'#ef4444'" :stroke-width="6" style="width:120px" />
        </div>
        <div class="gpu-stat">
          <span class="gpu-stat-label">显存</span>
          <span class="gpu-stat-value">{{ formatBytes(gpuInfo.gpuMemoryUsed || 0) }} / {{ formatBytes(gpuInfo.gpuMemoryTotal || 0) }}</span>
        </div>
        <div v-if="gpuInfo.gpuTemperature" class="gpu-stat">
          <span class="gpu-stat-label">温度</span>
          <span class="gpu-stat-value" :style="{ color: gpuInfo.gpuTemperature > 80 ? '#ef4444' : '#10b981' }">{{ gpuInfo.gpuTemperature.toFixed(0) }}°C</span>
        </div>
      </div>
    </div>

    <!-- 图表区 -->
    <div class="charts-row">
      <!-- CPU 历史折线图 -->
      <div class="chart-card">
        <div class="card-header">
          <span>CPU 使用率历史</span>
          <div class="cpu-interval-controls">
            <el-radio-group v-model="cpuInterval" size="small" @change="onIntervalChange">
              <el-radio-button :value="10">10秒</el-radio-button>
              <el-radio-button :value="60">1分钟</el-radio-button>
              <el-radio-button :value="3600">1小时</el-radio-button>
            </el-radio-group>
            <el-tag size="small" type="info" class="cpu-points-tag">{{ historyData.length }} 条</el-tag>
          </div>
        </div>
        <div ref="cpuChartRef" class="chart-body"></div>
      </div>

      <!-- 内存使用折线图 -->
      <div class="chart-card">
        <div class="card-header"><span>内存使用率历史</span></div>
        <div ref="memChartRef" class="chart-body"></div>
      </div>
    </div>

    <!-- 第二行图表 -->
    <div class="charts-row">
      <!-- 网络速率折线图 -->
      <div class="chart-card">
        <div class="card-header"><span>网络速率历史</span></div>
        <div ref="netChartRef" class="chart-body"></div>
      </div>

      <!-- 磁盘/内存分布 -->
      <div class="chart-card">
        <div class="card-header"><span>磁盘 / 内存分布</span></div>
        <div ref="diskChartRef" class="chart-body"></div>
      </div>
    </div>

    <!-- 系统信息表格 -->
    <div class="info-card">
      <div class="card-header">
        <span>系统详情</span>
      </div>
      <div class="info-grid" v-if="sysInfo">
        <div class="info-item" v-for="item in sysDetails" :key="item.label">
          <span class="info-label">{{ item.label }}</span>
          <span class="info-value">{{ item.value }}</span>
        </div>
      </div>
      <div v-else class="loading-placeholder">
        <el-icon class="is-loading"><Loading /></el-icon> 加载中...
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { systemApi } from '@/api'
import * as echarts from 'echarts'
import dayjs from 'dayjs'

interface SysInfo {
  cpuUsage: number
  cpuCores: number
  cpuName: string
  totalMemory: number
  usedMemory: number
  freeMemory: number
  memoryUsage: number
  osName: string
  osVersion: string
  hostName: string
  uptime: number
  totalDisk: number
  usedDisk: number
  freeDisk: number
  diskUsage: number
  networkBytesSent: number
  networkBytesRecv: number
}

interface HistoryRecord {
  time: string
  cpu: number
  memory: number
  disk: number
  netSent: number
  netRecv: number
  gpuUsage?: number
  gpuName?: string
  gpuMemoryUsed?: number
  gpuMemoryTotal?: number
  gpuTemperature?: number
}

const sysInfo = ref<SysInfo | null>(null)
const cpuChartRef = ref<HTMLElement>()
const memChartRef = ref<HTMLElement>()
const netChartRef = ref<HTMLElement>()
const diskChartRef = ref<HTMLElement>()
let cpuChart: echarts.ECharts | null = null
let memChart: echarts.ECharts | null = null
let netChart: echarts.ECharts | null = null
let diskChart: echarts.ECharts | null = null

const historyData = ref<HistoryRecord[]>([])
let timer: ReturnType<typeof setInterval>

const cpuInterval = ref<number>(10)
const MAX_POINTS = 120

function formatBytes(bytes: number, decimals = 2) {
  if (!bytes) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB', 'TB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return `${parseFloat((bytes / Math.pow(k, i)).toFixed(decimals))} ${sizes[i]}`
}

function formatRate(bytesPerSec: number): string {
  if (bytesPerSec < 1024) return `${bytesPerSec.toFixed(0)} B/s`
  if (bytesPerSec < 1024 * 1024) return `${(bytesPerSec / 1024).toFixed(1)} KB/s`
  return `${(bytesPerSec / 1024 / 1024).toFixed(1)} MB/s`
}

function formatUptime(seconds: number) {
  const days = Math.floor(seconds / 86400)
  const hours = Math.floor((seconds % 86400) / 3600)
  const mins = Math.floor((seconds % 3600) / 60)
  return `${days}天 ${hours}小时 ${mins}分钟`
}

function getTimeFormat(): string {
  if (cpuInterval.value >= 3600) return 'MM-DD HH:mm'
  if (cpuInterval.value >= 60) return 'HH:mm:ss'
  return 'HH:mm:ss'
}

// GPU 信息（从最新历史记录获取）
const gpuInfo = computed(() => {
  if (historyData.value.length === 0) return null
  const latest = historyData.value[historyData.value.length - 1]
  if (!latest.gpuName) return null
  return latest
})

// 统计卡片
const statCards = computed(() => {
  if (!sysInfo.value) return []
  const s = sysInfo.value
  return [
    {
      key: 'cpu', label: 'CPU 使用率',
      value: `${s.cpuUsage.toFixed(1)}%`, percent: s.cpuUsage,
      icon: 'Cpu', color: '#6366f1',
      gradient: 'linear-gradient(135deg, #4f46e5, #7c3aed)'
    },
    {
      key: 'memory', label: '内存使用',
      value: `${formatBytes(s.usedMemory)} / ${formatBytes(s.totalMemory)}`, percent: s.memoryUsage,
      icon: 'DataBoard', color: '#10b981',
      gradient: 'linear-gradient(135deg, #059669, #10b981)'
    },
    {
      key: 'disk', label: '磁盘使用',
      value: `${formatBytes(s.usedDisk)} / ${formatBytes(s.totalDisk)}`, percent: s.diskUsage,
      icon: 'FolderOpened', color: '#f59e0b',
      gradient: 'linear-gradient(135deg, #d97706, #f59e0b)'
    },
    {
      key: 'net', label: '网络流量',
      value: `↑${formatBytes(s.networkBytesSent)} ↓${formatBytes(s.networkBytesRecv)}`,
      percent: 0, icon: 'Connection', color: '#3b82f6',
      gradient: 'linear-gradient(135deg, #2563eb, #3b82f6)'
    }
  ]
})

// 系统详情
const sysDetails = computed(() => {
  if (!sysInfo.value) return []
  const s = sysInfo.value
  return [
    { label: '主机名', value: s.hostName },
    { label: '操作系统', value: `${s.osName} ${s.osVersion}` },
    { label: 'CPU 型号', value: s.cpuName },
    { label: 'CPU 核心数', value: `${s.cpuCores} 核` },
    { label: '总内存', value: formatBytes(s.totalMemory) },
    { label: '可用内存', value: formatBytes(s.freeMemory) },
    { label: '总磁盘', value: formatBytes(s.totalDisk) },
    { label: '可用磁盘', value: formatBytes(s.freeDisk) },
    { label: '系统运行时间', value: formatUptime(s.uptime) },
    { label: '网络发送', value: formatBytes(s.networkBytesSent) },
    { label: '网络接收', value: formatBytes(s.networkBytesRecv) }
  ]
})

// ===== 图表初始化 =====

function initCpuChart() {
  if (!cpuChartRef.value) return
  cpuChart = echarts.init(cpuChartRef.value, 'dark')
  updateCpuChart()
}

function updateCpuChart() {
  if (!cpuChart) return
  const times = historyData.value.map(h => h.time)
  const values = historyData.value.map(h => h.cpu)
  cpuChart.setOption({
    backgroundColor: 'transparent',
    grid: { left: 45, right: 15, top: 15, bottom: 30 },
    xAxis: {
      type: 'category', data: times,
      axisLabel: { color: '#64748b', fontSize: 10, rotate: cpuInterval.value >= 3600 ? 30 : 0 },
      axisLine: { lineStyle: { color: '#334155' } }
    },
    yAxis: { type: 'value', min: 0, max: 100, axisLabel: { color: '#64748b', formatter: '{value}%' }, splitLine: { lineStyle: { color: '#1e293b' } } },
    series: [{
      type: 'line', data: values, smooth: true,
      lineStyle: { color: '#6366f1', width: 2 },
      areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: 'rgba(99,102,241,0.3)' }, { offset: 1, color: 'rgba(99,102,241,0)' }] } },
      itemStyle: { color: '#6366f1' }, symbol: 'none'
    }],
    tooltip: { trigger: 'axis', formatter: (params: any) => `${params[0].name}<br/>CPU: ${params[0].value.toFixed(1)}%` }
  }, true)
}

function initMemChart() {
  if (!memChartRef.value) return
  memChart = echarts.init(memChartRef.value, 'dark')
  updateMemChart()
}

function updateMemChart() {
  if (!memChart) return
  const times = historyData.value.map(h => h.time)
  const values = historyData.value.map(h => h.memory)
  memChart.setOption({
    backgroundColor: 'transparent',
    grid: { left: 45, right: 15, top: 15, bottom: 30 },
    xAxis: {
      type: 'category', data: times,
      axisLabel: { color: '#64748b', fontSize: 10, rotate: cpuInterval.value >= 3600 ? 30 : 0 },
      axisLine: { lineStyle: { color: '#334155' } }
    },
    yAxis: { type: 'value', min: 0, max: 100, axisLabel: { color: '#64748b', formatter: '{value}%' }, splitLine: { lineStyle: { color: '#1e293b' } } },
    series: [{
      type: 'line', data: values, smooth: true,
      lineStyle: { color: '#10b981', width: 2 },
      areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: 'rgba(16,185,129,0.3)' }, { offset: 1, color: 'rgba(16,185,129,0)' }] } },
      itemStyle: { color: '#10b981' }, symbol: 'none'
    }],
    tooltip: { trigger: 'axis', formatter: (params: any) => `${params[0].name}<br/>内存: ${params[0].value.toFixed(1)}%` }
  }, true)
}

function initNetChart() {
  if (!netChartRef.value) return
  netChart = echarts.init(netChartRef.value, 'dark')
  updateNetChart()
}

function updateNetChart() {
  if (!netChart) return
  const times = historyData.value.map(h => h.time)
  const sent = historyData.value.map(h => +(h.netSent / 1024).toFixed(1))
  const recv = historyData.value.map(h => +(h.netRecv / 1024).toFixed(1))
  netChart.setOption({
    backgroundColor: 'transparent',
    legend: { data: ['发送', '接收'], textStyle: { color: '#64748b', fontSize: 11 }, top: 0, right: 0 },
    grid: { left: 50, right: 15, top: 30, bottom: 30 },
    xAxis: {
      type: 'category', data: times,
      axisLabel: { color: '#64748b', fontSize: 10 },
      axisLine: { lineStyle: { color: '#334155' } }
    },
    yAxis: { type: 'value', axisLabel: { color: '#64748b', formatter: '{value} KB/s' }, splitLine: { lineStyle: { color: '#1e293b' } } },
    series: [
      {
        name: '发送', type: 'line', data: sent, smooth: true,
        lineStyle: { color: '#3b82f6', width: 2 },
        itemStyle: { color: '#3b82f6' }, symbol: 'none',
        areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: 'rgba(59,130,246,0.15)' }, { offset: 1, color: 'rgba(59,130,246,0)' }] } }
      },
      {
        name: '接收', type: 'line', data: recv, smooth: true,
        lineStyle: { color: '#f59e0b', width: 2 },
        itemStyle: { color: '#f59e0b' }, symbol: 'none',
        areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: 'rgba(245,158,11,0.15)' }, { offset: 1, color: 'rgba(245,158,11,0)' }] } }
      }
    ],
    tooltip: { trigger: 'axis', formatter: (params: any) => {
      let s = params[0].name + '<br/>'
      params.forEach((p: any) => { s += `${p.seriesName}: ${p.value} KB/s<br/>` })
      return s
    }}
  }, true)
}

function initDiskChart() {
  if (!diskChartRef.value) return
  diskChart = echarts.init(diskChartRef.value, 'dark')
  updateDiskChart()
}

function updateDiskChart() {
  if (!diskChart || !sysInfo.value) return
  const s = sysInfo.value
  diskChart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'item', formatter: (p: any) => `${p.name}: ${formatBytes(p.value)} (${p.percent}%)` },
    legend: { bottom: 0, textStyle: { color: '#94a3b8', fontSize: 11 } },
    series: [
      {
        name: '内存', type: 'pie', radius: ['35%', '55%'], center: ['30%', '45%'],
        data: [
          { value: s.usedMemory, name: '已用内存', itemStyle: { color: '#6366f1' } },
          { value: s.freeMemory, name: '空闲内存', itemStyle: { color: '#1e293b' } }
        ],
        label: { color: '#94a3b8', formatter: '{b}\n{d}%', fontSize: 10 },
        emphasis: { scale: true }
      },
      {
        name: '磁盘', type: 'pie', radius: ['35%', '55%'], center: ['75%', '45%'],
        data: [
          { value: s.usedDisk, name: '已用磁盘', itemStyle: { color: '#f59e0b' } },
          { value: s.freeDisk, name: '空闲磁盘', itemStyle: { color: '#1e293b' } }
        ],
        label: { color: '#94a3b8', formatter: '{b}\n{d}%', fontSize: 10 },
        emphasis: { scale: true }
      }
    ]
  })
}

async function fetchData() {
  try {
    const res = await systemApi.getSystemInfo()
    if (res.data.code === 200) {
      sysInfo.value = res.data.data
      // 更新历史数据
      const record: HistoryRecord = {
        time: dayjs().format(getTimeFormat()),
        cpu: Number(res.data.data.cpuUsage.toFixed(1)),
        memory: Number(res.data.data.memoryUsage.toFixed(1)),
        disk: Number(res.data.data.diskUsage.toFixed(1)),
        netSent: 0,
        netRecv: 0
      }
      // 从最新历史记录获取 GPU 信息
      if (historyData.value.length > 0) {
        const latest = historyData.value[historyData.value.length - 1]
        record.gpuUsage = latest.gpuUsage
        record.gpuName = latest.gpuName
        record.gpuMemoryUsed = latest.gpuMemoryUsed
        record.gpuMemoryTotal = latest.gpuMemoryTotal
        record.gpuTemperature = latest.gpuTemperature
      }

      // 尝试从后端获取最新速率（通过重新加载最新记录）
      historyData.value.push(record)
      if (historyData.value.length > MAX_POINTS) historyData.value.shift()

      // 重新加载后端最新数据以获取网络速率
      const histRes = await systemApi.getCpuHistory(2)
      if (histRes.data.code === 200 && histRes.data.data && histRes.data.data.length >= 1) {
        const latestBackend = histRes.data.data[histRes.data.data.length - 1]
        record.netSent = latestBackend.networkSentRate || 0
        record.netRecv = latestBackend.networkRecvRate || 0
        if (latestBackend.gpuName) {
          record.gpuUsage = latestBackend.gpuUsage
          record.gpuName = latestBackend.gpuName
          record.gpuMemoryUsed = latestBackend.gpuMemoryUsed
          record.gpuMemoryTotal = latestBackend.gpuMemoryTotal
          record.gpuTemperature = latestBackend.gpuTemperature
        }
      }

      updateCpuChart()
      updateMemChart()
      updateNetChart()
      updateDiskChart()
    }
  } catch (e) {
    // 静默失败
  }
}

function onIntervalChange(interval: number) {
  clearInterval(timer)
  timer = setInterval(fetchData, interval * 1000)
}

onMounted(async () => {
  // 从后端加载历史数据
  try {
    const res = await systemApi.getCpuHistory(120)
    if (res.data.code === 200 && res.data.data) {
      historyData.value = res.data.data.map((r: any) => ({
        time: dayjs(r.timestamp).format(getTimeFormat()),
        cpu: Number((r.cpuUsage || 0).toFixed(1)),
        memory: Number((r.memoryUsage || 0).toFixed(1)),
        disk: Number((r.diskUsage || 0).toFixed(1)),
        netSent: r.networkSentRate || 0,
        netRecv: r.networkRecvRate || 0,
        gpuUsage: r.gpuUsage,
        gpuName: r.gpuName,
        gpuMemoryUsed: r.gpuMemoryUsed,
        gpuMemoryTotal: r.gpuMemoryTotal,
        gpuTemperature: r.gpuTemperature
      }))
    }
  } catch (e) {}

  await fetchData()
  await nextTick()
  initCpuChart()
  memChart = echarts.init(memChartRef.value!, 'dark')
  updateMemChart()
  netChart = echarts.init(netChartRef.value!, 'dark')
  updateNetChart()
  diskChart = echarts.init(diskChartRef.value!, 'dark')
  updateDiskChart()
  timer = setInterval(fetchData, cpuInterval.value * 1000)

  window.addEventListener('resize', () => {
    cpuChart?.resize()
    memChart?.resize()
    netChart?.resize()
    diskChart?.resize()
  })
})

onUnmounted(() => {
  clearInterval(timer)
  cpuChart?.dispose()
  memChart?.dispose()
  netChart?.dispose()
  diskChart?.dispose()
})
</script>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.stat-card {
  background: rgba(26, 26, 46, 0.8);
  border: 1px solid rgba(99, 102, 241, 0.1);
  border-radius: 14px;
  padding: 20px;
  display: flex;
  align-items: flex-start;
  gap: 14px;
  transition: all 0.2s;
}

.stat-card:hover {
  border-color: rgba(99, 102, 241, 0.3);
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.3);
}

.stat-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.stat-info {
  flex: 1;
  min-width: 0;
}

.stat-label {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 4px;
}

.stat-value {
  font-size: 14px;
  font-weight: 600;
  color: #e2e8f0;
  margin-bottom: 8px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.stat-progress {
  margin-top: 4px;
}

.stat-percent {
  font-size: 18px;
  font-weight: 700;
  flex-shrink: 0;
}

/* GPU 卡片 */
.gpu-card {
  background: rgba(26, 26, 46, 0.8);
  border: 1px solid rgba(239, 68, 68, 0.15);
  border-radius: 14px;
  padding: 20px;
}

.gpu-stats {
  display: flex;
  gap: 32px;
  align-items: center;
  flex-wrap: wrap;
}

.gpu-stat {
  display: flex;
  align-items: center;
  gap: 10px;
}

.gpu-stat-label {
  font-size: 12px;
  color: #64748b;
  min-width: 50px;
}

.gpu-stat-value {
  font-size: 13px;
  color: #e2e8f0;
  font-weight: 500;
}

/* 图表区域 */
.charts-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.chart-card, .info-card {
  background: rgba(26, 26, 46, 0.8);
  border: 1px solid rgba(99, 102, 241, 0.1);
  border-radius: 14px;
  padding: 20px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
  font-size: 14px;
  font-weight: 600;
  color: #e2e8f0;
}

.cpu-interval-controls {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cpu-points-tag {
  font-size: 11px;
}

.chart-body {
  height: 220px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px;
  background: rgba(15, 15, 26, 0.5);
  border-radius: 8px;
  border: 1px solid rgba(99, 102, 241, 0.08);
}

.info-label {
  font-size: 11px;
  color: #64748b;
}

.info-value {
  font-size: 13px;
  color: #a5b4fc;
  font-weight: 500;
  word-break: break-all;
}

.loading-placeholder {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #64748b;
  padding: 20px;
  justify-content: center;
}

@media (max-width: 1024px) {
  .stats-grid { grid-template-columns: repeat(2, 1fr); }
  .charts-row { grid-template-columns: 1fr; }
  .info-grid { grid-template-columns: repeat(2, 1fr); }
}

@media (max-width: 768px) {
  .stats-grid { grid-template-columns: repeat(2, 1fr); gap: 10px; }
  .stat-card { padding: 14px; }
  .stat-card .stat-icon { width: 36px; height: 36px; font-size: 16px; }
  .stat-card .stat-label { font-size: 11px; }
  .stat-card .stat-value { font-size: 18px; }
  .charts-row { gap: 12px; }
  .chart-card { padding: 14px; }
  .chart-card h3 { font-size: 13px; }
  .info-grid { grid-template-columns: 1fr; gap: 8px; }
  .info-item { padding: 10px 12px; }
}
</style>

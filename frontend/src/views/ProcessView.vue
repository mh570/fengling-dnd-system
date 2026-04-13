<template>
  <div class="process-view">
    <!-- 顶部工具栏 -->
    <div class="toolbar">
      <div class="toolbar-left">
        <div class="search-box">
          <el-icon class="search-icon"><Search /></el-icon>
          <input
            v-model="keyword"
            placeholder="搜索进程名..."
            class="search-input"
            @input="handleSearch"
          />
          <el-icon v-if="keyword" class="clear-icon" @click="keyword = ''; handleSearch()"><CircleClose /></el-icon>
        </div>
        <el-tag :type="connected ? 'success' : 'danger'" effect="dark" size="small">
          <span class="dot" :class="{ active: connected }"></span>
          {{ connected ? '实时连接中' : '已断开' }}
        </el-tag>
        <el-tag type="info" size="small" effect="plain">
          {{ processes.length }} 个进程
        </el-tag>
      </div>
      <div class="toolbar-right">
        <span class="update-time" v-if="lastUpdate">
          最后更新: {{ formatTime(lastUpdate) }}
        </span>
        <el-button size="small" @click="refreshManual" :loading="refreshing">
          <el-icon><Refresh /></el-icon> 刷新
        </el-button>
      </div>
    </div>

    <!-- 进程表格 -->
    <div class="table-wrapper" ref="tableWrapperRef">
      <table class="process-table">
        <thead>
          <tr>
            <th class="col-name" @click="toggleSort('name')">
              <div class="th-content">
                <el-icon size="14"><Grid /></el-icon>
                <span>进程名</span>
                <SortIcon field="name" />
              </div>
            </th>
            <th class="col-pid" @click="toggleSort('pid')">
              <div class="th-content">
                <span>PID</span>
                <SortIcon field="pid" />
              </div>
            </th>
            <th class="col-status">
              <span>状态</span>
            </th>
            <th class="col-user" @click="toggleSort('user')">
              <div class="th-content">
                <span>用户</span>
                <SortIcon field="user" />
              </div>
            </th>
            <th class="col-memory" @click="toggleSort('memory')">
              <div class="th-content">
                <span>内存</span>
                <SortIcon field="memory" />
              </div>
            </th>
            <th class="col-cpu" @click="toggleSort('cpu')">
              <div class="th-content">
                <span>CPU</span>
                <SortIcon field="cpu" />
              </div>
            </th>
            <th class="col-threads" @click="toggleSort('threads')">
              <div class="th-content">
                <span>线程</span>
                <SortIcon field="threads" />
              </div>
            </th>
            <th class="col-uptime" @click="toggleSort('startTime')">
              <div class="th-content">
                <span>启动时间</span>
                <SortIcon field="startTime" />
              </div>
            </th>
            <th class="col-action">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="proc in paginatedProcesses" :key="proc.pid" class="process-row">
            <!-- 进程名 + 内存条 -->
            <td class="col-name">
              <div class="name-cell">
                <ProcessIcon :name="proc.name" />
                <div class="name-info">
                  <span class="proc-name" :title="proc.name">{{ proc.name }}</span>
                  <div class="mem-bar-wrap">
                    <div class="mem-bar" :style="{ width: Math.min(proc.memoryPercent, 100) + '%' }"></div>
                  </div>
                </div>
              </div>
            </td>
            <td class="col-pid mono">{{ proc.pid }}</td>
            <td class="col-status">
              <span class="status-badge" :class="getStatusClass(proc.state)">
                {{ formatState(proc.state) }}
              </span>
            </td>
            <td class="col-user mono">{{ proc.user || '-' }}</td>
            <td class="col-memory mono">
              {{ formatBytes(proc.memoryBytes) }}
              <span class="mem-pct">({{ proc.memoryPercent.toFixed(1) }}%)</span>
            </td>
            <td class="col-cpu mono">
              <span class="cpu-value" :class="{ high: proc.cpuPercent > 50 }">
                {{ proc.cpuPercent.toFixed(1) }}%
              </span>
            </td>
            <td class="col-threads mono">{{ proc.threadCount }}</td>
            <td class="col-uptime mono">{{ formatStartTime(proc.startTime) }}</td>
            <td class="col-action">
              <el-button type="danger" text size="small" @click="killProcess(proc)">
                <el-icon><Delete /></el-icon>
              </el-button>
            </td>
          </tr>
          <tr v-if="paginatedProcesses.length === 0">
            <td colspan="9" class="empty-row">
              <el-icon class="is-loading" v-if="processes.length === 0"><Loading /></el-icon>
              <span v-if="processes.length === 0">加载中...</span>
              <span v-else>无匹配进程</span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 分页 -->
    <div class="pagination">
      <span class="page-info">显示 {{ startIdx + 1 }}-{{ endIdx }} / 共 {{ filteredProcesses.length }} 条</span>
      <div class="page-controls">
        <el-button size="small" :disabled="page <= 1" @click="page--">
          <el-icon><ArrowLeft /></el-icon>
        </el-button>
        <span class="page-num">{{ page }} / {{ totalPages }}</span>
        <el-button size="small" :disabled="page >= totalPages" @click="page++">
          <el-icon><ArrowRight /></el-icon>
        </el-button>
        <select v-model.number="pageSize" class="page-size-select">
          <option :value="50">50</option>
          <option :value="100">100</option>
          <option :value="200">200</option>
          <option :value="500">500</option>
        </select>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, h, defineComponent } from 'vue'
import { systemApi } from '@/api'
import { ElMessageBox, ElMessage } from 'element-plus'
import request from '@/utils/request'

interface ProcessInfo {
  pid: number
  name: string
  cpuPercent: number
  memoryBytes: number
  memoryPercent: number
  state: string
  startTime: number
  path: string
  user: string
  threadCount: number
}

type SortField = 'name' | 'pid' | 'cpu' | 'memory' | 'threads' | 'startTime' | 'user'
type SortDir = 'asc' | 'desc'

// ===== 进程图标映射（参考 Windows 任务管理器） =====
const PROCESS_ICONS: Record<string, { icon: string; color: string }> = {
  // 浏览器
  'chrome.exe':      { icon: 'chrome', color: '#4285f4' },
  'firefox.exe':     { icon: 'firefox', color: '#ff7139' },
  'msedge.exe':      { icon: 'edge', color: '#0078d4' },
  'brave.exe':       { icon: 'brave', color: '#fb542b' },
  'opera.exe':       { icon: 'opera', color: '#ff1b2d' },
  'vivaldi.exe':     { icon: 'vivaldi', color: '#ef3939' },
  // 通讯
  'wechat.exe':      { icon: 'wechat', color: '#07c160' },
  'qq.exe':          { icon: 'qq', color: '#12b7f5' },
  'tim.exe':         { icon: 'tim', color: '#12b7f5' },
  'dingtalk.exe':    { icon: 'dingtalk', color: '#3296fa' },
  'feishu.exe':      { icon: 'feishu', color: '#3370ff' },
  'lark.exe':        { icon: 'feishu', color: '#3370ff' },
  'telegram.exe':    { icon: 'telegram', color: '#26a5e4' },
  'discord.exe':     { icon: 'discord', color: '#5865f2' },
  'slack.exe':       { icon: 'slack', color: '#4a154b' },
  'teams.exe':       { icon: 'teams', color: '#6264a7' },
  'skype.exe':       { icon: 'skype', color: '#00aff0' },
  // 开发工具
  'code.exe':        { icon: 'vscode', color: '#007acc' },
  'idea64.exe':      { icon: 'idea', color: '#fc801d' },
  'webstorm64.exe':  { icon: 'webstorm', color: '#00cdd7' },
  'pycharm64.exe':   { icon: 'pycharm', color: '#21d789' },
  'clion64.exe':     { icon: 'clion', color: '#21d789' },
  'goland64.exe':    { icon: 'goland', color: '#00add8' },
  'datagrip64.exe':  { icon: 'datagrip', color: '#21d789' },
  'navicat.exe':     { icon: 'database', color: '#f09836' },
  'node.exe':        { icon: 'nodejs', color: '#339933' },
  'java.exe':        { icon: 'java', color: '#ed8b00' },
  'javaw.exe':       { icon: 'java', color: '#ed8b00' },
  'python.exe':      { icon: 'python', color: '#3776ab' },
  'pythonw.exe':     { icon: 'python', color: '#3776ab' },
  'git.exe':         { icon: 'git', color: '#f05032' },
  'git-bash.exe':    { icon: 'git', color: '#f05032' },
  'cmd.exe':         { icon: 'terminal', color: '#4e4e4e' },
  'powershell.exe':  { icon: 'powershell', color: '#012456' },
  'pwsh.exe':        { icon: 'powershell', color: '#012456' },
  'WindowsTerminal.exe': { icon: 'terminal', color: '#4e4e4e' },
  // 系统进程
  'explorer.exe':    { icon: 'folder', color: '#ffd43b' },
  'taskmgr.exe':     { icon: 'taskmgr', color: '#0078d4' },
  'svchost.exe':     { icon: 'gear', color: '#64748b' },
  'csrss.exe':       { icon: 'gear', color: '#64748b' },
  'lsass.exe':       { icon: 'shield', color: '#64748b' },
  'services.exe':    { icon: 'gear', color: '#64748b' },
  'winlogon.exe':    { icon: 'windows', color: '#0078d4' },
  'dwm.exe':         { icon: 'display', color: '#64748b' },
  'system':          { icon: 'cpu', color: '#0078d4' },
  'system idle process': { icon: 'idle', color: '#64748b' },
  'registry':        { icon: 'database', color: '#64748b' },
  'smss.exe':        { icon: 'gear', color: '#64748b' },
  // 办公
  'WINWORD.EXE':     { icon: 'word', color: '#2b579a' },
  'excel.exe':       { icon: 'excel', color: '#217346' },
  'POWERPNT.EXE':    { icon: 'powerpoint', color: '#d24726' },
  'outlook.exe':     { icon: 'outlook', color: '#0078d4' },
  'onenote.exe':     { icon: 'onenote', color: '#7719aa' },
  'notepad.exe':     { icon: 'notepad', color: '#0078d4' },
  'notepad++.exe':   { icon: 'notepadpp', color: '#90e59a' },
  // 多媒体
  'spotify.exe':     { icon: 'spotify', color: '#1db954' },
  'cloudmusic.exe':  { icon: 'music', color: '#e60026' },
  'qqmusic.exe':     { icon: 'music', color: '#31c27c' },
  'potplayer.exe':   { icon: 'video', color: '#ee1177' },
  'vlc.exe':         { icon: 'video', color: '#ff8800' },
  // 下载/网盘
  'baidunetdisk.exe':{ icon: 'cloud', color: '#06a7ff' },
  'thunder.exe':     { icon: 'download', color: '#3c8cff' },
  'idm.exe':         { icon: 'download', color: '#1c8c3c' },
  // 虚拟机
  'vmware.exe':      { icon: 'vm', color: '#607078' },
  'vmware-tray.exe': { icon: 'vm', color: '#607078' },
  'virtualbox.exe':  { icon: 'vm', color: '#183a61' },
  // 数据库
  'mysqld.exe':      { icon: 'mysql', color: '#4479a1' },
  'redis-server.exe':{ icon: 'redis', color: '#dc382d' },
  'postgres.exe':    { icon: 'database', color: '#336791' },
  'mongod.exe':      { icon: 'database', color: '#47a248' },
  // 安全
  '360tray.exe':     { icon: 'shield', color: '#00a65a' },
  'wsctrl.exe':      { icon: 'shield', color: '#00a65a' },
  // 其他
  'everything.exe':  { icon: 'search', color: '#f0a030' },
  'Listary.exe':     { icon: 'search', color: '#f0a030' },
  'f.lux.exe':       { icon: 'display', color: '#ffc857' },
  'RimeWeasel.exe':  { icon: 'keyboard', color: '#4a9eda' },
}

// SVG 图标路径数据
function getProcessSvg(name: string): { svg: string; color: string } {
  const key = name.toLowerCase()
  const mapped = PROCESS_ICONS[key]
  const color = mapped?.color || '#64748b'
  const type = mapped?.icon || 'default'

  const svgs: Record<string, string> = {
    // 浏览器
    chrome: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><circle cx="12" cy="12" r="3.5" fill="currentColor" opacity="0.3"/><line x1="12" y1="2" x2="12" y2="8.5" stroke="currentColor" stroke-width="1.5"/><line x1="3.7" y1="17" x2="8.5" y2="14" stroke="currentColor" stroke-width="1.5"/><line x1="20.3" y1="17" x2="15.5" y2="14" stroke="currentColor" stroke-width="1.5"/>',
    firefox: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M8 8c2-3 6-3 8 0" fill="none" stroke="currentColor" stroke-width="1.5"/><circle cx="14" cy="14" r="3" fill="currentColor" opacity="0.3"/>',
    edge: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M7 14c0-4 3-8 8-6" fill="none" stroke="currentColor" stroke-width="1.5"/><circle cx="14" cy="13" r="2" fill="currentColor" opacity="0.3"/>',
    brave: '<polygon points="12,2 22,8.5 22,15.5 12,22 2,15.5 2,8.5" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M12 6v12M6 9h12M6 15h12" stroke="currentColor" stroke-width="1"/>',
    opera: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><ellipse cx="12" cy="12" rx="5" ry="10" fill="none" stroke="currentColor" stroke-width="1.5"/>',
    vivaldi: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M6 12 Q12 4 18 12 Q12 20 6 12Z" fill="currentColor" opacity="0.2"/>',
    // 通讯
    wechat: '<path d="M9 4C5.68 4 3 6.46 3 9.5c0 1.67.86 3.17 2.21 4.24L4.5 16l2.74-1.37C8.03 14.88 8.5 15 9 15c.17 0 .34-.01.5-.03C9.17 14.32 9 13.67 9 13c0-3.31 2.91-6 6.5-6 .17 0 .33.01.5.02C15.61 4.88 12.55 3 9 4z" fill="currentColor" opacity="0.3"/><circle cx="7" cy="9" r="1" fill="currentColor"/><circle cx="11" cy="9" r="1" fill="currentColor"/><path d="M21 13c0-2.76-2.69-5-6-5s-6 2.24-6 5 2.69 5 6 5c.75 0 1.46-.12 2.11-.33L19.5 19l-.6-2.06C19.57 15.95 21 14.64 21 13z" fill="none" stroke="currentColor" stroke-width="1.5"/>',
    qq: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><circle cx="9" cy="10" r="1.5" fill="currentColor"/><circle cx="15" cy="10" r="1.5" fill="currentColor"/><path d="M8 14c0 0 2 3 4 3s4-3 4-3" fill="none" stroke="currentColor" stroke-width="1.5"/>',
    dingtalk: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M7 9l5 3-5 3z" fill="currentColor" opacity="0.3"/><path d="M14 14h4v4h-4z" fill="currentColor" opacity="0.3"/>',
    feishu: '<rect x="2" y="2" width="20" height="20" rx="4" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M8 8h8M8 12h6M8 16h4" stroke="currentColor" stroke-width="1.5"/>',
    telegram: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M8 12l8-4-2 8-3-3-5 1z" fill="currentColor" opacity="0.3"/>',
    discord: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><circle cx="9" cy="11" r="1.5" fill="currentColor"/><circle cx="15" cy="11" r="1.5" fill="currentColor"/>',
    slack: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M8 8v8M12 8v8" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"/>',
    teams: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><circle cx="9" cy="11" r="1.5" fill="currentColor"/><circle cx="15" cy="11" r="1.5" fill="currentColor"/><path d="M8 15c1.5 1.5 4.5 1.5 8 0" fill="none" stroke="currentColor" stroke-width="1.5"/>',
    skype: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M9 8h6l-3 8z" fill="currentColor" opacity="0.3"/>',
    // 开发工具
    vscode: '<rect x="2" y="4" width="20" height="16" rx="2" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M8 8l-4 4 4 4M16 8l4 4-4 4" fill="none" stroke="currentColor" stroke-width="1.5"/>',
    idea: '<rect x="3" y="3" width="18" height="18" rx="3" fill="none" stroke="currentColor" stroke-width="1.5"/><text x="12" y="16" text-anchor="middle" font-size="8" fill="currentColor" font-weight="bold">IJ</text>',
    webstorm: '<rect x="3" y="3" width="18" height="18" rx="3" fill="none" stroke="currentColor" stroke-width="1.5"/><text x="12" y="16" text-anchor="middle" font-size="8" fill="currentColor" font-weight="bold">WS</text>',
    pycharm: '<rect x="3" y="3" width="18" height="18" rx="3" fill="none" stroke="currentColor" stroke-width="1.5"/><text x="12" y="16" text-anchor="middle" font-size="7" fill="currentColor" font-weight="bold">PC</text>',
    clion: '<rect x="3" y="3" width="18" height="18" rx="3" fill="none" stroke="currentColor" stroke-width="1.5"/><text x="12" y="16" text-anchor="middle" font-size="7" fill="currentColor" font-weight="bold">CL</text>',
    goland: '<rect x="3" y="3" width="18" height="18" rx="3" fill="none" stroke="currentColor" stroke-width="1.5"/><text x="12" y="16" text-anchor="middle" font-size="7" fill="currentColor" font-weight="bold">GO</text>',
    datagrip: '<rect x="3" y="3" width="18" height="18" rx="3" fill="none" stroke="currentColor" stroke-width="1.5"/><text x="12" y="16" text-anchor="middle" font-size="7" fill="currentColor" font-weight="bold">DG</text>',
    database: '<ellipse cx="12" cy="6" rx="8" ry="3" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M4 6v12c0 1.66 3.58 3 8 3s8-1.34 8-3V6" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M4 12c0 1.66 3.58 3 8 3s8-1.34 8-3" fill="none" stroke="currentColor" stroke-width="1.5"/>',
    nodejs: '<polygon points="12,2 21,7 21,17 12,22 3,17 3,7" fill="none" stroke="currentColor" stroke-width="1.5"/><text x="12" y="15" text-anchor="middle" font-size="8" fill="currentColor" font-weight="bold">N</text>',
    java: '<rect x="3" y="3" width="18" height="18" rx="3" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M8 7v10M12 5v14M16 8v8" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>',
    python: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M9 7h6c1 0 2 1 2 2v2c0 1-1 1-2 1H9V7z" fill="currentColor" opacity="0.3"/><path d="M15 17H9c-1 0-2-1-2-2v-2c0-1 1-1 2-1h6v4z" fill="currentColor" opacity="0.2"/>',
    git: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><circle cx="8" cy="8" r="2" fill="currentColor"/><circle cx="16" cy="8" r="2" fill="currentColor"/><circle cx="12" cy="16" r="2" fill="currentColor"/><line x1="9.5" y1="9.5" x2="10.5" y2="14.5" stroke="currentColor" stroke-width="1.5"/><line x1="14.5" y1="9.5" x2="13.5" y2="14.5" stroke="currentColor" stroke-width="1.5"/>',
    terminal: '<rect x="3" y="4" width="18" height="16" rx="2" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M7 10l3-3-3-3M13 14h4" fill="none" stroke="currentColor" stroke-width="1.5"/>',
    powershell: '<polygon points="12,2 22,8.5 22,15.5 12,22 2,15.5 2,8.5" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M7 10l3-3-3-3" fill="none" stroke="currentColor" stroke-width="1.5"/><line x1="12" y1="14" x2="17" y2="14" stroke="currentColor" stroke-width="1.5"/>',
    // 系统
    folder: '<path d="M3 6V18a2 2 0 002 2h14a2 2 0 002-2V9a2 2 0 00-2-2h-6l-2-2H5a2 2 0 00-2 2z" fill="currentColor" opacity="0.2" stroke="currentColor" stroke-width="1.5"/>',
    taskmgr: '<rect x="3" y="3" width="7" height="7" rx="1" fill="currentColor" opacity="0.3" stroke="currentColor" stroke-width="1"/><rect x="14" y="3" width="7" height="7" rx="1" fill="currentColor" opacity="0.3" stroke="currentColor" stroke-width="1"/><rect x="3" y="14" width="7" height="7" rx="1" fill="currentColor" opacity="0.3" stroke="currentColor" stroke-width="1"/><rect x="14" y="14" width="7" height="7" rx="1" fill="currentColor" opacity="0.3" stroke="currentColor" stroke-width="1"/>',
    gear: '<circle cx="12" cy="12" r="3" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M12 1v3M12 20v3M4.22 4.22l2.12 2.12M17.66 17.66l2.12 2.12M1 12h3M20 12h3M4.22 19.78l2.12-2.12M17.66 6.34l2.12-2.12" stroke="currentColor" stroke-width="1.5"/>',
    shield: '<path d="M12 2l8 4v6c0 5.25-3.5 9.74-8 11-4.5-1.26-8-5.75-8-11V6l8-4z" fill="currentColor" opacity="0.15" stroke="currentColor" stroke-width="1.5"/>',
    windows: '<rect x="3" y="3" width="8" height="8" rx="1" fill="currentColor" opacity="0.3" stroke="currentColor" stroke-width="1"/><rect x="13" y="3" width="8" height="8" rx="1" fill="currentColor" opacity="0.3" stroke="currentColor" stroke-width="1"/><rect x="3" y="13" width="8" height="8" rx="1" fill="currentColor" opacity="0.3" stroke="currentColor" stroke-width="1"/><rect x="13" y="13" width="8" height="8" rx="1" fill="currentColor" opacity="0.3" stroke="currentColor" stroke-width="1"/>',
    display: '<rect x="2" y="3" width="20" height="14" rx="2" fill="none" stroke="currentColor" stroke-width="1.5"/><line x1="8" y1="21" x2="16" y2="21" stroke="currentColor" stroke-width="1.5"/><line x1="12" y1="17" x2="12" y2="21" stroke="currentColor" stroke-width="1.5"/>',
    cpu: '<rect x="5" y="5" width="14" height="14" rx="2" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M9 1v4M12 1v4M15 1v4M9 19v4M12 19v4M15 19v4M1 9h4M1 12h4M1 15h4M19 9h4M19 12h4M19 15h4" stroke="currentColor" stroke-width="1.5"/>',
    idle: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5" stroke-dasharray="3 3"/>',
    // 办公
    word: '<rect x="5" y="2" width="14" height="20" rx="2" fill="none" stroke="currentColor" stroke-width="1.5"/><text x="12" y="14" text-anchor="middle" font-size="9" fill="currentColor" font-weight="bold">W</text>',
    excel: '<rect x="5" y="2" width="14" height="20" rx="2" fill="none" stroke="currentColor" stroke-width="1.5"/><text x="12" y="14" text-anchor="middle" font-size="9" fill="currentColor" font-weight="bold">X</text>',
    powerpoint: '<rect x="5" y="2" width="14" height="20" rx="2" fill="none" stroke="currentColor" stroke-width="1.5"/><text x="12" y="14" text-anchor="middle" font-size="9" fill="currentColor" font-weight="bold">P</text>',
    outlook: '<rect x="5" y="2" width="14" height="20" rx="2" fill="none" stroke="currentColor" stroke-width="1.5"/><text x="12" y="14" text-anchor="middle" font-size="9" fill="currentColor" font-weight="bold">O</text>',
    onenote: '<rect x="5" y="2" width="14" height="20" rx="2" fill="none" stroke="currentColor" stroke-width="1.5"/><text x="12" y="14" text-anchor="middle" font-size="9" fill="currentColor" font-weight="bold">N</text>',
    notepad: '<rect x="5" y="2" width="14" height="20" rx="2" fill="none" stroke="currentColor" stroke-width="1.5"/><line x1="8" y1="8" x2="16" y2="8" stroke="currentColor" stroke-width="1"/><line x1="8" y1="12" x2="16" y2="12" stroke="currentColor" stroke-width="1"/><line x1="8" y1="16" x2="13" y2="16" stroke="currentColor" stroke-width="1"/>',
    notepadpp: '<rect x="5" y="2" width="14" height="20" rx="2" fill="currentColor" opacity="0.1" stroke="currentColor" stroke-width="1.5"/><path d="M8 8l3 3-3 3" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>',
    // 多媒体
    spotify: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M8 10c2-1 6-1 8 0M8 14c1.5-.5 4.5-.5 6 0" fill="none" stroke="currentColor" stroke-width="1.5"/>',
    music: '<circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M9 18V8l8-2v10" fill="none" stroke="currentColor" stroke-width="1.5"/><circle cx="7" cy="18" r="2" fill="currentColor" opacity="0.3"/><circle cx="15" cy="16" r="2" fill="currentColor" opacity="0.3"/>',
    video: '<rect x="2" y="5" width="15" height="14" rx="2" fill="none" stroke="currentColor" stroke-width="1.5"/><polygon points="17,8 22,12 17,16" fill="currentColor" opacity="0.3"/>',
    cloud: '<path d="M18 10h-1.26A8 8 0 109 20h9a5 5 0 000-10z" fill="currentColor" opacity="0.15" stroke="currentColor" stroke-width="1.5"/>',
    download: '<path d="M21 15v4a2 2 0 01-2 2H5a2 2 0 01-2-2v-4M7 10l5 5 5-5M12 15V3" fill="none" stroke="currentColor" stroke-width="1.5"/>',
    vm: '<rect x="3" y="3" width="18" height="18" rx="2" fill="none" stroke="currentColor" stroke-width="1.5"/><line x1="3" y1="9" x2="21" y2="9" stroke="currentColor" stroke-width="1"/><circle cx="7" cy="6" r="1.5" fill="currentColor" opacity="0.5"/><circle cx="12" cy="6" r="1.5" fill="currentColor" opacity="0.5"/>',
    mysql: '<ellipse cx="12" cy="6" rx="8" ry="3" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M4 6v12c0 1.66 3.58 3 8 3s8-1.34 8-3V6" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M4 12c0 1.66 3.58 3 8 3s8-1.34 8-3" fill="none" stroke="currentColor" stroke-width="1.5"/>',
    redis: '<rect x="3" y="3" width="18" height="18" rx="4" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M8 9c0-1 2-2 4-2s4 1 4 2-2 2-4 2-4-1-4-2z" fill="currentColor" opacity="0.3"/><path d="M8 15c0-1 2-2 4-2s4 1 4 2-2 2-4 2-4-1-4-2z" fill="currentColor" opacity="0.2"/>',
    search: '<circle cx="11" cy="11" r="7" fill="none" stroke="currentColor" stroke-width="1.5"/><line x1="16.5" y1="16.5" x2="21" y2="21" stroke="currentColor" stroke-width="1.5"/>',
    keyboard: '<rect x="2" y="6" width="20" height="12" rx="2" fill="none" stroke="currentColor" stroke-width="1.5"/><line x1="6" y1="10" x2="7" y2="10" stroke="currentColor" stroke-width="2" stroke-linecap="round"/><line x1="10" y1="10" x2="14" y2="10" stroke="currentColor" stroke-width="2" stroke-linecap="round"/><line x1="17" y1="10" x2="18" y2="10" stroke="currentColor" stroke-width="2" stroke-linecap="round"/><line x1="8" y1="14" x2="16" y2="14" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>',
    default: '<rect x="3" y="3" width="18" height="18" rx="4" fill="none" stroke="currentColor" stroke-width="1.5"/><path d="M9 9h6v6H9z" fill="currentColor" opacity="0.2"/>',
  }

  return { svg: svgs[type] || svgs.default, color }
}

// 进程图标子组件
const ProcessIcon = defineComponent({
  props: { name: { type: String, required: true } },
  setup(props) {
    return () => {
      const { svg, color } = getProcessSvg(props.name)
      return h('div', {
        class: 'proc-icon-wrap',
        style: { color }
      }, h('svg', {
        width: '18', height: '18', viewBox: '0 0 24 24',
        fill: 'none', stroke: 'currentColor', 'stroke-width': '1.5',
        innerHTML: svg
      }))
    }
  }
})

const processes = ref<ProcessInfo[]>([])
const keyword = ref('')
const sortField = ref<SortField>('cpu')
const sortDir = ref<SortDir>('desc')
const page = ref(1)
const pageSize = ref(100)
const lastUpdate = ref(0)
const connected = ref(false)
const refreshing = ref(false)
const tableWrapperRef = ref<HTMLElement>()

let sseSource: EventSource | null = null

// 排序图标子组件
const SortIcon = defineComponent({
  props: { field: { type: String, required: true } },
  setup(props) {
    return () => {
      if (sortField.value !== props.field) {
        return h('span', { class: 'sort-icon inactive' }, '↕')
      }
      return h('span', { class: 'sort-icon active' }, sortDir.value === 'asc' ? '↑' : '↓')
    }
  }
})

// 过滤
const filteredProcesses = computed(() => {
  if (!keyword.value.trim()) return processes.value
  const kw = keyword.value.toLowerCase()
  return processes.value.filter(p => p.name.toLowerCase().includes(kw))
})

// 排序
const sortedProcesses = computed(() => {
  const arr = [...filteredProcesses.value]
  const dir = sortDir.value === 'asc' ? 1 : -1
  arr.sort((a, b) => {
    switch (sortField.value) {
      case 'name': return dir * a.name.localeCompare(b.name)
      case 'pid': return dir * (a.pid - b.pid)
      case 'cpu': return dir * (a.cpuPercent - b.cpuPercent)
      case 'memory': return dir * (a.memoryBytes - b.memoryBytes)
      case 'threads': return dir * (a.threadCount - b.threadCount)
      case 'startTime': return dir * (a.startTime - b.startTime)
      case 'user': return dir * (a.user || '').localeCompare(b.user || '')
      default: return 0
    }
  })
  return arr
})

// 分页
const totalPages = computed(() => Math.max(1, Math.ceil(sortedProcesses.value.length / pageSize.value)))
const startIdx = computed(() => (page.value - 1) * pageSize.value)
const endIdx = computed(() => Math.min(page.value * pageSize.value, sortedProcesses.value.length))
const paginatedProcesses = computed(() => sortedProcesses.value.slice(startIdx.value, endIdx.value))

function toggleSort(field: SortField) {
  if (sortField.value === field) {
    sortDir.value = sortDir.value === 'asc' ? 'desc' : 'asc'
  } else {
    sortField.value = field
    sortDir.value = field === 'name' || field === 'pid' || field === 'startTime' || field === 'user' ? 'asc' : 'desc'
  }
  page.value = 1
}

function handleSearch() {
  page.value = 1
}

// 格式化
function formatBytes(bytes: number): string {
  if (!bytes) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB', 'TB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return `${(bytes / Math.pow(k, i)).toFixed(1)} ${sizes[i]}`
}

function formatState(state: string): string {
  const map: Record<string, string> = {
    RUNNING: '运行中',
    SLEEPING: '休眠',
    ZOMBIE: '僵尸',
    STOPPED: '已停止',
    IDLE: '空闲'
  }
  return map[state] || state
}

function getStatusClass(state: string): string {
  if (state === 'RUNNING') return 'running'
  if (state === 'ZOMBIE') return 'zombie'
  if (state === 'STOPPED') return 'stopped'
  return 'sleeping'
}

function formatStartTime(ts: number): string {
  if (!ts) return '-'
  const d = new Date(ts)
  const now = new Date()
  const diff = now.getTime() - d.getTime()
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)} 分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)} 小时前`
  if (diff < 604800000) return `${Math.floor(diff / 86400000)} 天前`
  return `${d.getMonth() + 1}/${d.getDate()} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

function formatTime(ts: number): string {
  const d = new Date(ts)
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}:${String(d.getSeconds()).padStart(2, '0')}`
}

// 结束进程
async function killProcess(proc: ProcessInfo) {
  try {
    await ElMessageBox.confirm(
      `确认结束进程 "${proc.name}" (PID: ${proc.pid})？`,
      '结束进程',
      { confirmButtonText: '结束', cancelButtonText: '取消', type: 'warning' }
    )
    const res = await systemApi.killProcess(proc.pid)
    if (res.data.code === 200) {
      ElMessage.success('进程已结束')
    } else {
      ElMessage.error(res.data.message)
    }
  } catch {
    // 取消
  }
}

// 手动刷新
async function refreshManual() {
  refreshing.value = true
  try {
    const res = await systemApi.getProcesses()
    if (res.data.code === 200) {
      processes.value = res.data.data
      lastUpdate.value = Date.now()
    }
  } catch {
    ElMessage.error('刷新失败')
  } finally {
    refreshing.value = false
  }
}

// SSE 连接
function connectSSE() {
  if (sseSource) {
    sseSource.close()
  }

  const token = localStorage.getItem('token')
  const url = token
    ? `/api/system/processes/stream?token=${encodeURIComponent(token)}`
    : '/api/system/processes/stream'

  sseSource = new EventSource(url)

  sseSource.addEventListener('processes', (event) => {
    try {
      const data = JSON.parse(event.data)
      if (Array.isArray(data)) {
        processes.value = data
        lastUpdate.value = Date.now()
        connected.value = true
      }
    } catch (e) {
      console.error('SSE 数据解析失败:', e)
    }
  })

  sseSource.addEventListener('summary', (event) => {
    // 汇总信息，可用于统计卡片等
    try {
      // const summary = JSON.parse(event.data)
    } catch {}
  })

  sseSource.onerror = () => {
    connected.value = false
    // 5 秒后重连
    setTimeout(() => {
      if (sseSource?.readyState === EventSource.CLOSED) {
        connectSSE()
      }
    }, 5000)
  }

  sseSource.onopen = () => {
    connected.value = true
  }
}

// 初始加载（SSE 连接前的 fallback）
async function initialLoad() {
  try {
    const res = await systemApi.getProcesses()
    if (res.data.code === 200) {
      processes.value = res.data.data
      lastUpdate.value = Date.now()
    }
  } catch {
    // 静默
  }
}

onMounted(() => {
  initialLoad()
  // 稍后启动 SSE（等页面稳定）
  setTimeout(() => connectSSE(), 500)
})

onUnmounted(() => {
  if (sseSource) {
    sseSource.close()
    sseSource = null
  }
})
</script>

<style scoped>
.process-view {
  display: flex;
  flex-direction: column;
  height: 100%;
  gap: 0;
  background: #0f0f1a;
  border-radius: 14px;
  border: 1px solid rgba(99, 102, 241, 0.1);
  overflow: hidden;
}

/* 工具栏 */
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 20px;
  background: rgba(26, 26, 46, 0.8);
  border-bottom: 1px solid rgba(99, 102, 241, 0.1);
  flex-shrink: 0;
  gap: 12px;
  flex-wrap: wrap;
}

.toolbar-left,
.toolbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.search-box {
  display: flex;
  align-items: center;
  background: rgba(15, 15, 26, 0.8);
  border: 1px solid rgba(99, 102, 241, 0.15);
  border-radius: 8px;
  padding: 6px 12px;
  gap: 8px;
  transition: border-color 0.2s;
}

.search-box:focus-within {
  border-color: #6366f1;
}

.search-icon {
  color: #64748b;
  flex-shrink: 0;
}

.clear-icon {
  color: #64748b;
  cursor: pointer;
  flex-shrink: 0;
}

.clear-icon:hover {
  color: #94a3b8;
}

.search-input {
  background: none;
  border: none;
  outline: none;
  color: #e2e8f0;
  font-size: 13px;
  width: 180px;
}

.search-input::placeholder {
  color: #475569;
}

.dot {
  display: inline-block;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #666;
  margin-right: 4px;
}

.dot.active {
  background: #4ade80;
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}

.update-time {
  font-size: 12px;
  color: #475569;
  font-family: 'Courier New', monospace;
}

/* 表格 */
.table-wrapper {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
}

.table-wrapper::-webkit-scrollbar {
  width: 6px;
}

.table-wrapper::-webkit-scrollbar-track {
  background: transparent;
}

.table-wrapper::-webkit-scrollbar-thumb {
  background: rgba(99, 102, 241, 0.3);
  border-radius: 3px;
}

.process-table {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
}

thead {
  position: sticky;
  top: 0;
  z-index: 10;
}

thead tr {
  background: rgba(22, 22, 40, 0.95);
  backdrop-filter: blur(8px);
}

th {
  padding: 10px 12px;
  text-align: left;
  font-size: 12px;
  font-weight: 600;
  color: #64748b;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  border-bottom: 1px solid rgba(99, 102, 241, 0.15);
  white-space: nowrap;
  user-select: none;
}

th:not(.col-action) {
  cursor: pointer;
}

th:not(.col-action):hover {
  color: #a5b4fc;
}

.th-content {
  display: flex;
  align-items: center;
  gap: 4px;
}

.sort-icon {
  font-size: 10px;
  opacity: 0.3;
}

.sort-icon.active {
  opacity: 1;
  color: #6366f1;
}

.col-name { width: 25%; }
.col-pid { width: 7%; }
.col-status { width: 8%; }
.col-user { width: 10%; }
.col-memory { width: 13%; }
.col-cpu { width: 8%; }
.col-threads { width: 7%; }
.col-uptime { width: 12%; }
.col-action { width: 6%; text-align: center; }

/* 行 */
.process-row {
  transition: background 0.15s;
  border-bottom: 1px solid rgba(99, 102, 241, 0.05);
}

.process-row:hover {
  background: rgba(99, 102, 241, 0.06);
}

td {
  padding: 8px 12px;
  font-size: 13px;
  color: #cbd5e1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mono {
  font-family: 'JetBrains Mono', 'Fira Code', 'Courier New', monospace;
  font-size: 12px;
}

/* 进程名单元格 */
.name-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.proc-icon-wrap {
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  background: rgba(99, 102, 241, 0.08);
  flex-shrink: 0;
  transition: all 0.2s;
}

.process-row:hover .proc-icon-wrap {
  background: rgba(99, 102, 241, 0.15);
  transform: scale(1.05);
}

.name-info {
  flex: 1;
  min-width: 0;
}

.proc-name {
  display: block;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #e2e8f0;
}

.mem-bar-wrap {
  height: 3px;
  background: rgba(99, 102, 241, 0.1);
  border-radius: 2px;
  margin-top: 4px;
  overflow: hidden;
}

.mem-bar {
  height: 100%;
  background: linear-gradient(90deg, #6366f1, #a78bfa);
  border-radius: 2px;
  transition: width 0.5s ease;
}

/* 状态徽章 */
.status-badge {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
}

.status-badge.running {
  background: rgba(16, 185, 129, 0.15);
  color: #34d399;
}

.status-badge.sleeping {
  background: rgba(99, 102, 241, 0.15);
  color: #818cf8;
}

.status-badge.zombie {
  background: rgba(239, 68, 68, 0.15);
  color: #f87171;
}

.status-badge.stopped {
  background: rgba(245, 158, 11, 0.15);
  color: #fbbf24;
}

/* CPU 值 */
.cpu-value {
  color: #94a3b8;
}

.cpu-value.high {
  color: #f87171;
  font-weight: 600;
}

.mem-pct {
  color: #475569;
  font-size: 11px;
}

/* 空行 */
.empty-row {
  text-align: center;
  padding: 40px !important;
  color: #475569;
  font-size: 14px;
}

/* 分页 */
.pagination {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 20px;
  background: rgba(26, 26, 46, 0.8);
  border-top: 1px solid rgba(99, 102, 241, 0.1);
  flex-shrink: 0;
}

.page-info {
  font-size: 12px;
  color: #64748b;
}

.page-controls {
  display: flex;
  align-items: center;
  gap: 8px;
}

.page-num {
  font-size: 12px;
  color: #94a3b8;
  min-width: 50px;
  text-align: center;
}

.page-size-select {
  background: rgba(15, 15, 26, 0.8);
  border: 1px solid rgba(99, 102, 241, 0.15);
  border-radius: 4px;
  color: #94a3b8;
  font-size: 12px;
  padding: 2px 4px;
  outline: none;
}

.page-size-select:focus {
  border-color: #6366f1;
}

/* 响应式 */
@media (max-width: 900px) {
  .toolbar {
    padding: 10px 14px;
  }

  .col-user,
  .col-uptime {
    display: none;
  }

  .col-name { width: 35%; }
  .col-memory { width: 18%; }

  .search-input {
    width: 120px;
  }
}

@media (max-width: 600px) {
  .col-status,
  .col-threads {
    display: none;
  }

  .col-name { width: 40%; }
  .col-memory { width: 22%; }
  .col-cpu { width: 12%; }
  .col-pid { width: 10%; }
}
</style>

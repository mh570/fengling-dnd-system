<template>
  <div class="terminal-wrapper">
    <!-- 左侧终端 -->
    <div class="terminal-container" :style="{ width: panelVisible ? 'calc(100% - 340px)' : '100%' }">
      <!-- 顶部工具栏 -->
      <div class="terminal-toolbar">
        <div class="toolbar-left">
          <span class="toolbar-icon">&#9000;</span>
          <span class="toolbar-title">远程终端</span>
          <span class="session-badge">PowerShell</span>
          <span class="verified-badge">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5">
              <path d="M20 6L9 17l-5-5"/>
            </svg>
            已验证
          </span>
        </div>
        <div class="toolbar-right">
          <button class="tool-btn" @click="togglePanel" :title="panelVisible ? '隐藏命令提示' : '显示命令提示'">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <rect x="3" y="3" width="7" height="18" rx="1"/>
              <path d="M15 3h6v18h-6z"/>
            </svg>
            {{ panelVisible ? '隐藏提示' : '命令提示' }}
          </button>
          <button class="tool-btn" @click="clearOutput" title="清屏">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M3 6h18M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
            </svg>
            清屏
          </button>
          <button class="tool-btn danger" v-if="isExecuting" @click="abortExecution" title="中断执行 (Ctrl+C)">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <rect x="6" y="6" width="12" height="12" rx="1" fill="currentColor"/>
            </svg>
            中断
          </button>
          <button class="tool-btn" @click="toggleFullscreen" title="全屏">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M8 3H5a2 2 0 0 0-2 2v3m18 0V5a2 2 0 0 0-2-2h-3m0 18h3a2 2 0 0 0 2-2v-3M3 16v3a2 2 0 0 0 2 2h3"/>
            </svg>
          </button>
        </div>
      </div>

      <!-- 终端输出区域 -->
      <div class="terminal-output" ref="outputRef" @click="focusInput">
        <div class="terminal-lines">
          <div
            v-for="(line, index) in outputLines"
            :key="index"
            :class="['terminal-line', line.type]"
          >
            <span class="line-prefix" v-if="line.prefix">{{ line.prefix }}</span>
            <span class="line-content" v-html="highlightOutput(line.text)"></span>
          </div>
          <div v-if="isExecuting" class="terminal-line executing">
            <span class="executing-indicator">
              <span class="dot"></span><span class="dot"></span><span class="dot"></span>
            </span>
            执行中...
          </div>
        </div>
      </div>

      <!-- 输入区域 -->
      <div class="terminal-input-area">
        <div class="input-line">
          <span class="prompt">PS&gt;</span>
          <input
            ref="inputRef"
            v-model="currentCommand"
            class="terminal-input"
            @keydown.enter="executeCommand"
            @keydown.up="historyUp"
            @keydown.down="historyDown"
            @keydown.ctrl.c="onCtrlC"
            placeholder="输入命令并按回车执行..."
            spellcheck="false"
            autocomplete="off"
            :disabled="isExecuting"
          />
          <button
            class="execute-btn"
            @click="executeCommand"
            :disabled="isExecuting || !currentCommand.trim()"
          >
            执行
          </button>
        </div>
        <div class="input-hint" v-if="!currentCommand && commandHistory.length > 0">
          按 ↑/↓ 浏览历史命令 · 共 {{ commandHistory.length }} 条历史
        </div>
      </div>

      <!-- 快捷命令 -->
      <div class="quick-commands">
        <span class="quick-label">快捷命令:</span>
        <button
          v-for="cmd in quickCommands"
          :key="cmd.cmd"
          class="quick-btn"
          @click="runQuickCommand(cmd.cmd)"
        >
          {{ cmd.label }}
        </button>
      </div>
    </div>

    <!-- 右侧命令提示面板 -->
    <div class="cmd-panel" v-show="panelVisible">
      <div class="panel-header">
        <span class="panel-title">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/>
            <path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/>
          </svg>
          命令速查手册
        </span>
        <input
          class="cmd-search"
          v-model="searchText"
          placeholder="搜索命令..."
          spellcheck="false"
        />
      </div>
      <div class="panel-body">
        <div
          v-for="category in filteredCategories"
          :key="category.name"
          class="cmd-category"
        >
          <div
            class="category-header"
            :class="{ expanded: expandedCategories[category.name] }"
            @click="toggleCategory(category.name)"
          >
            <span class="cat-icon">{{ category.icon }}</span>
            <span class="cat-name">{{ category.name }}</span>
            <span class="cat-count">{{ getFilteredCommands(category).length }}</span>
            <span class="cat-arrow">{{ expandedCategories[category.name] ? '▾' : '▸' }}</span>
          </div>
          <div class="category-commands" v-show="expandedCategories[category.name]">
            <div
              v-for="cmd in getFilteredCommands(category)"
              :key="cmd.command"
              class="cmd-item"
              @click="insertCommand(cmd.command)"
            >
              <span class="cmd-name">{{ cmd.command }}</span>
              <span class="cmd-desc">{{ cmd.desc }}</span>
            </div>
          </div>
        </div>
      </div>
      <div class="panel-footer">
        <span>点击命令自动填入终端</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, nextTick, onMounted, onUnmounted } from 'vue'
import { terminalApi } from '@/api'
import { useLogStore } from '@/stores/log'

interface OutputLine {
  type: 'command' | 'output' | 'error' | 'info' | 'success'
  text: string
  prefix?: string
}

interface CmdItem {
  command: string
  desc: string
}

interface CmdCategory {
  name: string
  icon: string
  commands: CmdItem[]
}

const outputRef = ref<HTMLElement>()
const inputRef = ref<HTMLInputElement>()
const currentCommand = ref('')
const isExecuting = ref(false)
const outputLines = ref<OutputLine[]>([])
const commandHistory = ref<string[]>([])
const historyIndex = ref(-1)
const panelVisible = ref(true)
const searchText = ref('')
const logStore = useLogStore()
let abortController: AbortController | null = null
let sessionId = ref<string | null>(null)
const expandedCategories = reactive<Record<string, boolean>>({
  '文件与目录': true,
  '系统信息': false,
  '网络管理': false,
  '进程管理': false,
  '用户与权限': false,
  '磁盘与存储': false,
  '服务管理': false,
  '注册表': false,
  '计划任务': false,
  '软件包管理': false,
  '文本处理': false,
  'PowerShell 常用': false,
})

const commandCategories: CmdCategory[] = [
  {
    name: '文件与目录',
    icon: '📁',
    commands: [
      { command: 'dir', desc: '列出当前目录文件' },
      { command: 'dir /s /b', desc: '递归列出所有文件' },
      { command: 'dir /a', desc: '显示所有文件(含隐藏)' },
      { command: 'dir /od', desc: '按日期排序' },
      { command: 'dir /os', desc: '按大小排序' },
      { command: 'cd <path>', desc: '切换目录' },
      { command: 'cd ..', desc: '返回上级目录' },
      { command: 'cd \\', desc: '返回根目录' },
      { command: 'mkdir <name>', desc: '创建目录' },
      { command: 'md <name>', desc: '创建目录(简写)' },
      { command: 'rmdir <name>', desc: '删除空目录' },
      { command: 'rmdir /s /q <name>', desc: '强制删除目录及内容' },
      { command: 'del <file>', desc: '删除文件' },
      { command: 'del /s /q <pattern>', desc: '递归强制删除匹配文件' },
      { command: 'copy <src> <dst>', desc: '复制文件' },
      { command: 'xcopy <src> <dst> /e /i', desc: '递归复制目录' },
      { command: 'robocopy <src> <dst> /e', desc: '高级复制(支持断点续传)' },
      { command: 'move <src> <dst>', desc: '移动/重命名文件' },
      { command: 'rename <old> <new>', desc: '重命名文件' },
      { command: 'ren <old> <new>', desc: '重命名(简写)' },
      { command: 'type <file>', desc: '显示文件内容' },
      { command: 'echo <text> > <file>', desc: '写入文本到文件' },
      { command: 'echo <text> >> <file>', desc: '追加文本到文件' },
      { command: 'tree /f', desc: '以树形结构显示目录' },
      { command: 'where <filename>', desc: '查找文件位置' },
      { command: 'attrib +h <file>', desc: '设置文件隐藏属性' },
      { command: 'attrib -h <file>', desc: '取消隐藏属性' },
      { command: 'comp <file1> <file2>', desc: '比较两个文件' },
      { command: 'fc <file1> <file2>', desc: '文件内容对比' },
    ]
  },
  {
    name: '系统信息',
    icon: '💻',
    commands: [
      { command: 'systeminfo', desc: '完整系统信息' },
      { command: 'hostname', desc: '显示计算机名' },
      { command: 'ver', desc: '显示Windows版本' },
      { command: 'wmic os get Caption,Version,BuildNumber', desc: '系统版本详情' },
      { command: 'wmic computersystem get Model,Manufacturer', desc: '电脑型号/厂商' },
      { command: 'wmic cpu get Name,NumberOfCores,MaxClockSpeed', desc: 'CPU信息' },
      { command: 'wmic baseboard get Product,Manufacturer', desc: '主板信息' },
      { command: 'wmic bios get SerialNumber,Version', desc: 'BIOS信息(含序列号)' },
      { command: 'wmic memorychip get Capacity,Speed,Manufacturer', desc: '内存条详情' },
      { command: 'wmic path win32_VideoController get Name', desc: '显卡信息' },
      { command: 'wmic diskdrive get Model,Size,MediaType', desc: '硬盘信息' },
      { command: 'set', desc: '显示所有环境变量' },
      { command: 'echo %COMPUTERNAME%', desc: '计算机名' },
      { command: 'echo %USERNAME%', desc: '当前用户名' },
      { command: 'echo %USERPROFILE%', desc: '用户目录路径' },
      { command: 'echo %PROCESSOR_ARCHITECTURE%', desc: '系统架构' },
      { command: 'date /t && time /t', desc: '当前日期和时间' },
      { command: 'powershell "Get-ComputerInfo | Select WindowsVersion,OsBuildNumber"', desc: 'PowerShell获取版本' },
    ]
  },
  {
    name: '网络管理',
    icon: '🌐',
    commands: [
      { command: 'ipconfig', desc: '网络适配器配置' },
      { command: 'ipconfig /all', desc: '完整网络配置(含DNS)' },
      { command: 'ipconfig /flushdns', desc: '清除DNS缓存' },
      { command: 'ipconfig /release', desc: '释放IP地址' },
      { command: 'ipconfig /renew', desc: '重新获取IP地址' },
      { command: 'ping <host>', desc: '测试网络连通性' },
      { command: 'ping <host> -t', desc: '持续Ping测试' },
      { command: 'ping <host> -n 4', desc: '发送4个包测试' },
      { command: 'tracert <host>', desc: '路由跟踪' },
      { command: 'netstat -ano', desc: '所有网络连接和端口' },
      { command: 'netstat -ano | findstr LISTENING', desc: '正在监听的端口' },
      { command: 'netstat -ano | findstr :<port>', desc: '查找指定端口占用' },
      { command: 'netstat -b', desc: '显示端口对应程序名' },
      { command: 'nslookup <domain>', desc: 'DNS查询' },
      { command: 'arp -a', desc: 'ARP缓存表' },
      { command: 'route print', desc: '路由表' },
      { command: 'netsh wlan show networks', desc: '列出可用WiFi' },
      { command: 'netsh wlan show profiles', desc: '已保存的WiFi配置' },
      { command: 'netsh advfirewall show allprofiles', desc: '防火墙状态' },
      { command: 'netsh interface ip show config', desc: 'IP配置详情' },
      { command: 'net user <name> <password> /add', desc: '创建新用户' },
      { command: 'net share', desc: '查看共享资源' },
      { command: 'net view \\\\<host>', desc: '查看远程共享' },
    ]
  },
  {
    name: '进程管理',
    icon: '⚡',
    commands: [
      { command: 'tasklist', desc: '所有运行中的进程' },
      { command: 'tasklist /svc', desc: '进程及对应服务' },
      { command: 'tasklist /v', desc: '详细进程信息' },
      { command: 'tasklist | findstr <name>', desc: '搜索指定进程' },
      { command: 'taskkill /PID <pid> /F', desc: '强制结束进程(PID)' },
      { command: 'taskkill /IM <name> /F', desc: '强制结束进程(名称)' },
      { command: 'taskkill /IM <name> /T /F', desc: '强制结束进程及子进程' },
      { command: 'start <program>', desc: '启动程序' },
      { command: 'start <program> /min', desc: '最小化启动' },
      { command: 'wmic process where "name=\'<name>\'" get ProcessId,CommandLine', desc: '按名称查进程详情' },
      { command: 'wmic process call create "<cmd>"', desc: '创建新进程' },
      { command: 'qprocess', desc: '当前用户进程' },
      { command: 'query process', desc: '所有进程(旧版)' },
    ]
  },
  {
    name: '用户与权限',
    icon: '👤',
    commands: [
      { command: 'whoami', desc: '当前用户和组' },
      { command: 'whoami /priv', desc: '当前用户权限' },
      { command: 'whoami /all', desc: '完整用户信息' },
      { command: 'net user', desc: '列出所有本地用户' },
      { command: 'net user <name>', desc: '查看用户详情' },
      { command: 'net user <name> <password>', desc: '修改用户密码' },
      { command: 'net localgroup', desc: '列出所有本地组' },
      { command: 'net localgroup administrators', desc: '管理员组成员' },
      { command: 'net localgroup "<group>" <user> /add', desc: '将用户加入组' },
      { command: 'icacls <file> /grant <user>:(OI)(CI)F', desc: '授予完全控制权限' },
      { command: 'icacls <file>', desc: '查看文件权限' },
      { command: 'takeown /f <file> /r /d y', desc: '获取文件所有权' },
      { command: 'runas /user:<admin> "<cmd>"', desc: '以管理员身份运行' },
    ]
  },
  {
    name: '磁盘与存储',
    icon: '💿',
    commands: [
      { command: 'wmic logicaldisk get caption,description,freespace,size', desc: '所有磁盘空间信息' },
      { command: 'wmic diskdrive get model,size,status', desc: '物理磁盘信息' },
      { command: 'wmic volume get label,capacity,freespace', desc: '卷标详情' },
      { command: 'fsutil volume diskfree C:', desc: 'C盘空间详情' },
      { command: 'chkdsk C: /f', desc: '检查并修复磁盘' },
      { command: 'chkdsk C: /f /r', desc: '检查并修复坏扇区' },
      { command: 'format <drive>: /fs:ntfs /q', desc: '快速格式化磁盘' },
      { command: 'diskpart', desc: '进入磁盘分区工具' },
      { command: 'mountvol', desc: '列出挂载的卷' },
      { command: 'defrag C: /O', desc: '优化磁盘碎片' },
    ]
  },
  {
    name: '服务管理',
    icon: '🔧',
    commands: [
      { command: 'sc query', desc: '列出所有服务状态' },
      { command: 'sc query <name>', desc: '查看指定服务状态' },
      { command: 'sc start <name>', desc: '启动服务' },
      { command: 'sc stop <name>', desc: '停止服务' },
      { command: 'sc config <name> start=auto', desc: '设为自动启动' },
      { command: 'sc config <name> start=demand', desc: '设为手动启动' },
      { command: 'sc config <name> start=disabled', desc: '禁用服务' },
      { command: 'sc delete <name>', desc: '删除服务' },
      { command: 'net start', desc: '列出正在运行的服务' },
      { command: 'net start <name>', desc: '启动服务(旧版)' },
      { command: 'net stop <name>', desc: '停止服务(旧版)' },
      { command: 'powershell "Get-Service | Where-Object {$_.Status -eq \'Running\'}"', desc: 'PowerShell列出运行中服务' },
    ]
  },
  {
    name: '注册表',
    icon: '📋',
    commands: [
      { command: 'reg query HKLM\\SOFTWARE\\<path>', desc: '查询注册表键值' },
      { command: 'reg add HKLM\\SOFTWARE\\<path> /v <name> /t REG_SZ /d <value> /f', desc: '添加注册表值' },
      { command: 'reg delete HKLM\\SOFTWARE\\<path> /v <name> /f', desc: '删除注册表值' },
      { command: 'reg export HKLM\\SOFTWARE\\<path> <file>.reg', desc: '导出注册表' },
      { command: 'reg import <file>.reg', desc: '导入注册表' },
      { command: 'reg query HKLM\\SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\Run', desc: '查看开机启动项' },
      { command: 'reg query HKCU\\SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\Run', desc: '当前用户启动项' },
    ]
  },
  {
    name: '计划任务',
    icon: '📅',
    commands: [
      { command: 'schtasks /query /fo LIST', desc: '列出所有计划任务' },
      { command: 'schtasks /create /tn "<name>" /tr "<cmd>" /sc daily /st 09:00', desc: '创建每日定时任务' },
      { command: 'schtasks /create /tn "<name>" /tr "<cmd>" /sc onlogon', desc: '创建登录时运行任务' },
      { command: 'schtasks /delete /tn "<name>" /f', desc: '删除计划任务' },
      { command: 'schtasks /run /tn "<name>"', desc: '立即运行计划任务' },
      { command: 'schtasks /end /tn "<name>"', desc: '停止运行中的任务' },
      { command: 'schtasks /change /tn "<name>" /enable', desc: '启用计划任务' },
      { command: 'schtasks /change /tn "<name>" /disable', desc: '禁用计划任务' },
    ]
  },
  {
    name: '软件包管理',
    icon: '📦',
    commands: [
      { command: 'wmic product get name,version', desc: '已安装程序列表' },
      { command: 'wmic product where "name=\'<name>\'" call uninstall', desc: '卸载指定程序' },
      { command: 'winget list', desc: 'winget已安装软件' },
      { command: 'winget install <name>', desc: 'winget安装软件' },
      { command: 'winget upgrade --all', desc: 'winget升级所有软件' },
      { command: 'winget search <keyword>', desc: 'winget搜索软件' },
      { command: 'dism /online /get-features', desc: '系统功能列表' },
      { command: 'dism /online /enable-feature /featurename:<name> /all', desc: '启用系统功能' },
      { command: 'powershell "Get-WindowsOptionalFeature -Online | Where-Object {$_.State -eq \'Enabled\'}"', desc: '已启用的Windows功能' },
    ]
  },
  {
    name: '文本处理',
    icon: '📝',
    commands: [
      { command: 'findstr "<text>" <file>', desc: '在文件中搜索文本' },
      { command: 'findstr /s /i "<text>" *.log', desc: '递归搜索(忽略大小写)' },
      { command: 'findstr /n "<text>" <file>', desc: '搜索并显示行号' },
      { command: 'findstr /c:"str1" /c:"str2" <file>', desc: '搜索多个字符串' },
      { command: 'find "<text>" <file>', desc: '简单搜索' },
      { command: 'sort <file>', desc: '对文件内容排序' },
      { command: 'more <file>', desc: '分页查看文件' },
      { command: 'powershell "Get-Content <file> | Select-String \'<pattern>\'"', desc: 'PowerShell正则搜索' },
      { command: 'powershell "(Get-Content <file>) -replace \'old\',\'new\' | Set-Content <file>"', desc: 'PowerShell批量替换' },
      { command: 'for %f in (*.txt) do @type "%f"', desc: '遍历文件并执行操作' },
    ]
  },
  {
    name: 'PowerShell 常用',
    icon: '⚡',
    commands: [
      { command: 'powershell "Get-Process | Sort-Object CPU -Descending | Select -First 10"', desc: 'CPU占用Top10进程' },
      { command: 'powershell "Get-Process | Sort-Object WorkingSet64 -Descending | Select -First 10"', desc: '内存占用Top10进程' },
      { command: 'powershell "Get-ChildItem C:\\ -Recurse -ErrorAction SilentlyContinue | Measure-Object -Property Length -Sum"', desc: 'C盘文件总大小' },
      { command: 'powershell "Get-EventLog -LogName System -Newest 10"', desc: '最近10条系统日志' },
      { command: 'powershell "Test-Connection <host> -Count 4"', desc: 'PowerShell Ping测试' },
      { command: 'powershell "Invoke-WebRequest <url> -OutFile <file>"', desc: '下载文件' },
      { command: 'powershell "[System.Environment]::OSVersion"', desc: '系统版本信息' },
      { command: 'powershell "(Get-WmiObject Win32_PhysicalMemory | Measure-Object Capacity -Sum).Sum / 1GB"', desc: '总内存(GB)' },
      { command: 'powershell "Get-NetIPAddress | Where-Object {$_.AddressFamily -eq \'IPv4\'}"', desc: '所有IPv4地址' },
      { command: 'powershell "Get-FileHash <file> -Algorithm SHA256"', desc: '文件SHA256哈希' },
    ]
  },
]

const quickCommands = [
  { label: '系统信息', cmd: 'systeminfo' },
  { label: '网络配置', cmd: 'ipconfig /all' },
  { label: '进程列表', cmd: 'tasklist' },
  { label: '磁盘空间', cmd: 'wmic logicaldisk get size,freespace,caption' },
  { label: '环境变量', cmd: 'set' },
  { label: '目录列表', cmd: 'dir' },
  { label: '端口占用', cmd: 'netstat -ano | findstr LISTENING' },
  { label: '内存信息', cmd: 'wmic OS get TotalVisibleMemorySize,FreePhysicalMemory' },
]

// 搜索过滤
const filteredCategories = computed(() => {
  if (!searchText.value.trim()) return commandCategories
  const kw = searchText.value.toLowerCase()
  return commandCategories.map(cat => ({
    ...cat,
    commands: cat.commands.filter(c =>
      c.command.toLowerCase().includes(kw) || c.desc.toLowerCase().includes(kw)
    )
  })).filter(cat => cat.commands.length > 0)
})

function getFilteredCommands(category: CmdCategory): CmdItem[] {
  if (!searchText.value.trim()) return category.commands
  const kw = searchText.value.toLowerCase()
  return category.commands.filter(c =>
    c.command.toLowerCase().includes(kw) || c.desc.toLowerCase().includes(kw)
  )
}

function toggleCategory(name: string) {
  expandedCategories[name] = !expandedCategories[name]
}

function togglePanel() {
  panelVisible.value = !panelVisible.value
}

function insertCommand(cmd: string) {
  currentCommand.value = cmd
  nextTick(() => focusInput())
}

onMounted(async () => {
  await initTerminal()
})

onUnmounted(async () => {
  if (sessionId.value) {
    try {
      await terminalApi.closeSession(sessionId.value)
    } catch (e) {
      // ignore
    }
  }
})

async function initTerminal() {
  addLine('info', '正在连接远程终端...', '>> ')
  try {
    const res = await terminalApi.createSession()
    const data = res.data || res
    if (data.code === 200 && data.sessionId) {
      sessionId.value = data.sessionId
      addLine('info', '远程终端已连接 — Windows PowerShell 会话', '>> ')
      addLine('info', '右侧面板提供命令速查，点击命令自动填入', '>> ')
      addLine('info', '当前时间: ' + new Date().toLocaleString('zh-CN'), '>> ')
      addLine('info', '按 Ctrl+C 可中断正在执行的命令', '>> ')
      logStore.info('远程终端', '终端会话已创建: ' + data.sessionId)
    } else {
      addLine('error', '终端连接失败: ' + (data.message || '未知错误'))
      logStore.error('远程终端', '会话创建失败')
    }
  } catch (e: any) {
    addLine('error', '终端连接失败: ' + (e.response?.data?.message || e.message))
    logStore.error('远程终端', '连接失败', e.message)
  }
  nextTick(() => focusInput())
}

function addLine(type: OutputLine['type'], text: string, prefix?: string) {
  outputLines.value.push({ type, text, prefix })
  nextTick(() => {
    if (outputRef.value) {
      outputRef.value.scrollTop = outputRef.value.scrollHeight
    }
  })
}

async function executeCommand() {
  const cmd = currentCommand.value.trim()
  if (!cmd || isExecuting.value) return

  if (!sessionId.value) {
    addLine('error', '终端未连接，正在重新连接...')
    logStore.error('远程终端', '会话不存在，尝试重新创建')
    await initTerminal()
    if (!sessionId.value) return
  }

  commandHistory.value.unshift(cmd)
  if (commandHistory.value.length > 200) commandHistory.value.pop()
  historyIndex.value = -1

  addLine('command', cmd, 'PS> ')
  currentCommand.value = ''
  isExecuting.value = true

  abortController = new AbortController()
  const startTime = Date.now()

  try {
    const res = await terminalApi.executeInSession(sessionId.value, cmd)

    // 如果已中断，忽略结果
    if (abortController.signal.aborted) return

    const data = res.data || res
    const elapsed = Date.now() - startTime

    if (data.code === 200 && data.output !== undefined) {
      if (data.output && data.output.trim()) {
        const lines = data.output.split('\n')
        lines.forEach(line => {
          const type = data.success ? 'output' : 'error'
          addLine(type, line)
        })
      }

      if (!data.success) {
        addLine('error', `命令执行失败 (耗时 ${elapsed}ms)`)
        logStore.error('远程终端', `执行失败: ${cmd}`, `耗时 ${elapsed}ms`)
      } else if (data.output && data.output.trim()) {
        addLine('success', `  -- 完成 (${elapsed}ms)`)
        logStore.info('远程终端', `执行成功: ${cmd}`, `耗时 ${elapsed}ms, 输出 ${data.output.split('\n').length} 行`)
      } else {
        addLine('success', `命令执行成功 (${elapsed}ms)`)
        logStore.info('远程终端', `执行成功: ${cmd}`, `耗时 ${elapsed}ms`)
      }
    } else if (data.code === 401) {
      addLine('error', '登录已过期，请重新登录')
      logStore.error('远程终端', '认证失败')
    } else {
      addLine('error', '请求失败: ' + (data.message || '未知错误'))
      // 会话可能已断开，尝试重新创建
      if (data.message?.includes('断开') || data.message?.includes('断开')) {
        sessionId.value = null
        addLine('info', '正在重新连接终端...')
        await initTerminal()
      }
    }
  } catch (e: any) {
    if (abortController.signal.aborted) {
      addLine('info', '命令已被用户中断')
      logStore.warn('远程终端', `已中断: ${cmd}`)
    } else if (e.name === 'CanceledError' || e.name === 'AbortError') {
      addLine('info', '命令已被用户中断')
      logStore.warn('远程终端', `已中断: ${cmd}`)
    } else {
      addLine('error', `请求失败: ${e.response?.data?.message || e.message}`)
      logStore.error('远程终端', `请求失败: ${cmd}`, e.message)
    }
  } finally {
    isExecuting.value = false
    abortController = null
    nextTick(() => focusInput())
  }
}

function abortExecution() {
  if (abortController) {
    abortController.abort()
    isExecuting.value = false
    addLine('info', '正在中断执行...')
  }
}

function historyUp() {
  if (commandHistory.value.length > 0) {
    if (historyIndex.value < commandHistory.value.length - 1) {
      historyIndex.value++
      currentCommand.value = commandHistory.value[historyIndex.value]
    }
  }
}

function historyDown() {
  if (historyIndex.value > 0) {
    historyIndex.value--
    currentCommand.value = commandHistory.value[historyIndex.value]
  } else {
    historyIndex.value = -1
    currentCommand.value = ''
  }
}

function focusInput() {
  nextTick(() => inputRef.value?.focus())
}

function clearOutput() {
  outputLines.value = []
  addLine('info', '终端已清屏 — ' + new Date().toLocaleString('zh-CN'), '>> ')
}

function onCtrlC() {
  if (isExecuting.value) {
    abortExecution()
  } else {
    currentCommand.value = ''
    addLine('info', '^C')
  }
}

function toggleFullscreen() {
  const el = document.querySelector('.terminal-wrapper') as HTMLElement
  if (!document.fullscreenElement) {
    el?.requestFullscreen?.()
  } else {
    document.exitFullscreen?.()
  }
}

function runQuickCommand(cmd: string) {
  currentCommand.value = cmd
  executeCommand()
}

function highlightOutput(text: string): string {
  text = text.replace(/(error|错误|失败|denied|拒绝|not found|找不到)/gi,
    '<span class="hl-error">$1</span>')
  text = text.replace(/([A-Z]:\\[^\s:]+)/g, '<span class="hl-path">$1</span>')
  text = text.replace(/(\d[\d,]*\.\d{1,2})\s*(GB|MB|KB|TB|%|字节)/g,
    '<span class="hl-number">$1 $2</span>')
  return text
}
</script>

<style scoped>
.terminal-wrapper {
  display: flex;
  height: calc(100vh - 64px);
  background: var(--terminal-bg, #0d1117);
  color: var(--terminal-fg, #c9d1d9);
  font-family: 'Cascadia Code', 'Fira Code', 'JetBrains Mono', 'Consolas', 'Microsoft YaHei', monospace;
  overflow: hidden;
}

/* ===== 终端区域 ===== */
.terminal-container {
  display: flex;
  flex-direction: column;
  min-width: 0;
  transition: width 0.3s ease;
}

/* ===== 终端工具栏 ===== */
.terminal-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 16px;
  background: var(--terminal-header-bg, #161b22);
  border-bottom: 1px solid var(--border-color, #30363d);
  flex-shrink: 0;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.toolbar-icon {
  font-size: 18px;
}

.toolbar-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--terminal-fg, #e6edf3);
}

.session-badge {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
  background: rgba(56, 139, 253, 0.15);
  color: #58a6ff;
  font-family: system-ui, sans-serif;
}

.verified-badge {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
  background: rgba(63, 185, 80, 0.15);
  color: #3fb950;
  font-family: system-ui, sans-serif;
}

.toolbar-right {
  display: flex;
  gap: 6px;
}

.tool-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border: 1px solid var(--border-color, #30363d);
  border-radius: 6px;
  background: transparent;
  color: var(--text-secondary, #8b949e);
  cursor: pointer;
  font-size: 12px;
  font-family: system-ui, sans-serif;
  transition: all 0.2s;
}

.tool-btn:hover {
  background: var(--hover-bg, #21262d);
  color: var(--text-primary, #e6edf3);
}

.terminal-output {
  flex: 1;
  overflow-y: auto;
  padding: 12px 16px;
  font-size: 13px;
  line-height: 1.6;
  cursor: text;
}

.terminal-output::-webkit-scrollbar {
  width: 8px;
}

.terminal-output::-webkit-scrollbar-track {
  background: transparent;
}

.terminal-output::-webkit-scrollbar-thumb {
  background: var(--scrollbar-color, #30363d);
  border-radius: 4px;
}

.terminal-line {
  white-space: pre-wrap;
  word-break: break-all;
}

.terminal-line.command {
  color: #79c0ff;
}

.terminal-line.command .line-prefix {
  color: #58a6ff;
}

.terminal-line.output {
  color: var(--terminal-fg, #c9d1d9);
}

.terminal-line.error {
  color: #f85149;
}

.terminal-line.info {
  color: #8b949e;
}

.terminal-line.success {
  color: #3fb950;
}

.line-prefix {
  margin-right: 4px;
}

.executing-indicator {
  display: inline-flex;
  gap: 3px;
  margin-right: 8px;
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #58a6ff;
  animation: pulse 1.2s ease-in-out infinite;
}

.dot:nth-child(2) { animation-delay: 0.2s; }
.dot:nth-child(3) { animation-delay: 0.4s; }

@keyframes pulse {
  0%, 80%, 100% { opacity: 0.3; transform: scale(0.8); }
  40% { opacity: 1; transform: scale(1); }
}

.terminal-input-area {
  padding: 8px 16px;
  border-top: 1px solid var(--border-color, #30363d);
  background: var(--terminal-header-bg, #161b22);
  flex-shrink: 0;
}

.input-line {
  display: flex;
  align-items: center;
  gap: 8px;
}

.prompt {
  color: #3fb950;
  font-weight: 700;
  font-size: 13px;
  white-space: nowrap;
}

.terminal-input {
  flex: 1;
  background: transparent;
  border: none;
  outline: none;
  color: var(--terminal-fg, #e6edf3);
  font-size: 13px;
  font-family: inherit;
  caret-color: #58a6ff;
}

.terminal-input::placeholder {
  color: var(--text-muted, #484f58);
}

.terminal-input:disabled {
  opacity: 0.5;
}

.execute-btn {
  padding: 4px 16px;
  border: 1px solid #238636;
  border-radius: 6px;
  background: #238636;
  color: white;
  cursor: pointer;
  font-size: 12px;
  font-family: system-ui, sans-serif;
  transition: all 0.2s;
  white-space: nowrap;
}

.execute-btn:hover:not(:disabled) {
  background: #2ea043;
}

.execute-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.input-hint {
  font-size: 11px;
  color: var(--text-muted, #484f58);
  margin-top: 4px;
  padding-left: 56px;
  font-family: system-ui, sans-serif;
}

.quick-commands {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 16px;
  border-top: 1px solid var(--border-color, #30363d);
  background: var(--terminal-header-bg, #161b22);
  flex-wrap: wrap;
  flex-shrink: 0;
}

.quick-label {
  font-size: 11px;
  color: var(--text-muted, #484f58);
  font-family: system-ui, sans-serif;
}

.quick-btn {
  padding: 2px 10px;
  border: 1px solid var(--border-color, #30363d);
  border-radius: 12px;
  background: transparent;
  color: var(--text-secondary, #8b949e);
  cursor: pointer;
  font-size: 11px;
  font-family: system-ui, 'Microsoft YaHei', sans-serif;
  transition: all 0.2s;
  white-space: nowrap;
}

.quick-btn:hover {
  background: var(--hover-bg, #21262d);
  color: var(--text-primary, #e6edf3);
  border-color: #58a6ff;
}

/* ===== 右侧命令提示面板 ===== */
.cmd-panel {
  width: 340px;
  min-width: 340px;
  display: flex;
  flex-direction: column;
  background: var(--terminal-header-bg, #161b22);
  border-left: 1px solid var(--border-color, #30363d);
  overflow: hidden;
}

.panel-header {
  padding: 10px 14px;
  border-bottom: 1px solid var(--border-color, #30363d);
  flex-shrink: 0;
}

.panel-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: var(--terminal-fg, #e6edf3);
  font-family: system-ui, 'Microsoft YaHei', sans-serif;
  margin-bottom: 8px;
}

.panel-title svg {
  color: #58a6ff;
}

.cmd-search {
  width: 100%;
  box-sizing: border-box;
  padding: 6px 10px;
  border: 1px solid var(--border-color, #30363d);
  border-radius: 6px;
  background: var(--terminal-bg, #0d1117);
  color: var(--terminal-fg, #c9d1d9);
  font-size: 12px;
  font-family: system-ui, 'Microsoft YaHei', sans-serif;
  outline: none;
  transition: border-color 0.2s;
}

.cmd-search:focus {
  border-color: #58a6ff;
}

.cmd-search::placeholder {
  color: var(--text-muted, #484f58);
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  padding: 6px 0;
}

.panel-body::-webkit-scrollbar {
  width: 6px;
}

.panel-body::-webkit-scrollbar-track {
  background: transparent;
}

.panel-body::-webkit-scrollbar-thumb {
  background: var(--scrollbar-color, #30363d);
  border-radius: 3px;
}

/* 分类头部 */
.cmd-category {
  margin-bottom: 2px;
}

.category-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 14px;
  cursor: pointer;
  user-select: none;
  font-family: system-ui, 'Microsoft YaHei', sans-serif;
  transition: background 0.15s;
}

.category-header:hover {
  background: var(--hover-bg, #21262d);
}

.category-header.expanded {
  background: rgba(56, 139, 253, 0.06);
}

.cat-icon {
  font-size: 14px;
  flex-shrink: 0;
}

.cat-name {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--terminal-fg, #e6edf3);
  flex: 1;
}

.cat-count {
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 8px;
  background: rgba(56, 139, 253, 0.12);
  color: #58a6ff;
}

.cat-arrow {
  font-size: 11px;
  color: var(--text-muted, #484f58);
  flex-shrink: 0;
}

/* 命令项 */
.category-commands {
  padding: 2px 0 4px 0;
}

.cmd-item {
  display: flex;
  align-items: baseline;
  gap: 8px;
  padding: 4px 14px 4px 38px;
  cursor: pointer;
  font-family: 'Cascadia Code', 'Fira Code', 'Consolas', monospace;
  transition: background 0.15s;
  line-height: 1.4;
}

.cmd-item:hover {
  background: rgba(56, 139, 253, 0.1);
}

.cmd-item:hover .cmd-name {
  color: #79c0ff;
}

.cmd-item:hover .cmd-desc {
  color: var(--text-secondary, #8b949e);
}

.cmd-name {
  font-size: 11.5px;
  color: #7ee787;
  white-space: nowrap;
  flex-shrink: 0;
  transition: color 0.15s;
}

.cmd-desc {
  font-size: 11px;
  color: var(--text-muted, #484f58);
  font-family: system-ui, 'Microsoft YaHei', sans-serif;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: color 0.15s;
}

/* 面板底部 */
.panel-footer {
  padding: 6px 14px;
  border-top: 1px solid var(--border-color, #30363d);
  font-size: 10px;
  color: var(--text-muted, #484f58);
  font-family: system-ui, 'Microsoft YaHei', sans-serif;
  text-align: center;
  flex-shrink: 0;
}

/* ===== 高亮 ===== */
:deep(.hl-error) {
  color: #f85149;
  font-weight: 600;
}

:deep(.hl-path) {
  color: #d2a8ff;
}

:deep(.hl-number) {
  color: #79c0ff;
  font-weight: 600;
}
/* ==================== 响应式 ==================== */
@media (max-width: 768px) {
  .terminal-container {
    flex-direction: column;
  }
  
  .terminal-left {
    width: 100%;
    height: 50vh;
    border-right: none;
    border-bottom: 1px solid var(--border-color, #30363d);
  }
  
  .terminal-right {
    width: 100%;
    height: 50vh;
  }
  
  .session-panel {
    padding: 10px;
  }
  
  .session-card {
    padding: 10px 12px;
  }
  
  .terminal-output {
    font-size: 12px;
  }
  
  .terminal-input-row {
    padding: 8px 10px;
  }
  
  .terminal-input {
    font-size: 14px;
  }
  
  .cmd-list {
    padding: 8px;
  }
  
  .cmd-item {
    padding: 10px;
    gap: 10px;
  }
  
  .cmd-icon {
    width: 32px;
    height: 32px;
  }
  
  .cmd-name {
    font-size: 13px;
  }
  
  .cmd-desc {
    font-size: 10px;
  }
}
</style>

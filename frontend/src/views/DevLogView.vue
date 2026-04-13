<template>
  <div class="devlog-container">
    <!-- 项目概览卡片 -->
    <div class="overview-card">
      <div class="overview-header">
        <div class="project-badge">
          <el-icon size="20"><Bell /></el-icon>
          <span>凤铃远程管理系统</span>
        </div>
        <div class="overview-meta">
          <el-tag type="primary" effect="plain" size="small">v1.0.1</el-tag>
          <el-tag type="success" effect="plain" size="small">Vue 3 + Spring Boot</el-tag>
        </div>
      </div>
      <p class="overview-desc">
        凤铃是一个功能丰富的远程管理系统，集成了 AI 多模型对话、DND 跑团、系统监控、
        远程终端、进程管理、MySQL 数据库管理、音乐播放器等功能模块。
      </p>
      <div class="tech-stack">
        <div class="tech-item">
          <span class="tech-label">前端</span>
          <span class="tech-value">Vue 3 + TypeScript + Vite + Element Plus + ECharts</span>
        </div>
        <div class="tech-item">
          <span class="tech-label">后端</span>
          <span class="tech-value">Spring Boot 3.2.3 + Java 17 + MySQL + Redis + Elasticsearch</span>
        </div>
        <div class="tech-item">
          <span class="tech-label">AI</span>
          <span class="tech-value">DeepSeek / 通义千问 / 智谱GLM / SiliconFlow / Gemini</span>
        </div>
      </div>
    </div>

    <div class="devlog-content">
      <!-- 左栏：项目结构（可折叠树图） -->
      <div class="structure-panel">
        <h3 class="panel-title">
          <el-icon><FolderOpened /></el-icon>
          项目结构
          <span class="panel-hint">（点击展开）</span>
        </h3>

        <!-- 前端结构树 -->
        <div class="tree-section">
          <div class="tree-header" @click="toggleTree('frontend')">
            <el-icon :class="expandedTrees.frontend ? 'rotate-icon' : ''">
              <ArrowRight />
            </el-icon>
            <span class="tree-root">frontend/ — 前端源码</span>
            <span class="tree-count">{{ expandedTrees.frontend ? '' : '(6项)' }}</span>
          </div>
          <div class="tree-children" v-show="expandedTrees.frontend">
            <div class="tree-child" v-for="item in frontendStructure" :key="item.path">
              <span class="tree-icon" v-html="item.icon"></span>
              <span class="tree-path">{{ item.path }}</span>
              <span class="tree-desc">{{ item.desc }}</span>
            </div>
          </div>
        </div>

        <!-- 后端结构树 -->
        <div class="tree-section">
          <div class="tree-header" @click="toggleTree('backend')">
            <el-icon :class="expandedTrees.backend ? 'rotate-icon' : ''">
              <ArrowRight />
            </el-icon>
            <span class="tree-root">backend/ — 后端源码</span>
            <span class="tree-count">{{ expandedTrees.backend ? '' : '(6项)' }}</span>
          </div>
          <div class="tree-children" v-show="expandedTrees.backend">
            <div class="tree-child" v-for="item in backendStructure" :key="item.path">
              <span class="tree-icon" v-html="item.icon"></span>
              <span class="tree-path">{{ item.path }}</span>
              <span class="tree-desc">{{ item.desc }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 右栏：功能模块 + 开发日志 -->
      <div class="log-panel">
        <!-- 功能模块 -->
        <h3 class="panel-title">
          <el-icon><Grid /></el-icon>
          功能模块
        </h3>
        <div class="module-grid">
          <div class="module-card" v-for="mod in modules" :key="mod.name" @click="scrollToLog(mod.name)">
            <div class="module-icon" :style="{ background: mod.color }">
              <el-icon :size="20"><component :is="mod.icon" /></el-icon>
            </div>
            <div class="module-info">
              <span class="module-name">{{ mod.name }}</span>
              <span class="module-route">{{ mod.route }}</span>
            </div>
            <span class="module-status" :class="mod.status">{{ statusText(mod.status) }}</span>
          </div>
        </div>

        <!-- 开发日志：按日期阶段分组 -->
        <h3 class="panel-title" style="margin-top: 28px;">
          <el-icon><Timer /></el-icon>
          开发日志
        </h3>
        <div class="timeline-container">
          <!-- 按日期分组显示 -->
          <template v-for="dateGroup in groupedLogs" :key="dateGroup.date">
            <!-- 日期阶段标题 -->
            <div class="date-section">
              <div class="date-header">
                <span class="date-label">{{ dateGroup.date }}</span>
                <span class="date-count">{{ dateGroup.projects.length }} 个项目</span>
              </div>
              
              <!-- 该日期下的所有日志（按项目树形展示） -->
              <div class="logs-tree">
                <template v-for="projectGroup in dateGroup.projects" :key="projectGroup.module">
                  <div class="project-branch">
                    <div class="project-node" :style="{ borderLeftColor: getModuleColor(projectGroup.module) }">
                      <span class="project-name">{{ projectGroup.module }}</span>
                      <span class="project-badge" :class="getTypeClass(projectGroup.logs[0]?.type)">
                        {{ projectGroup.logs.length }} 项
                      </span>
                    </div>
                    <div class="project-logs">
                      <div
                        class="log-item"
                        v-for="(log, idx) in projectGroup.logs"
                        :key="idx"
                        :id="'log-' + log.module + '-' + log.time"
                      >
                        <div class="log-type-tag" :class="log.type">
                          {{ typeText(log.type) }}
                        </div>
                        <div class="log-content">
                          <span class="log-desc">{{ log.desc }}</span>
                          <span class="log-time">{{ log.time }}</span>
                        </div>
                      </div>
                    </div>
                  </div>
                </template>
              </div>
            </div>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'

// ===== 项目结构数据（树形） =====
const frontendStructure = [
  { path: 'src/views/', icon: '<span style="color:#e5c07b">📁</span>', desc: '页面组件（11个视图）' },
  { path: 'src/layouts/MainLayout.vue', icon: '<span style="color:#42b983">🖼️</span>', desc: '全局布局 + 侧边栏' },
  { path: 'src/router/index.ts', icon: '<span style="color:#61dafb">🔗</span>', desc: '路由配置 + 守卫' },
  { path: 'src/api/index.ts', icon: '<span style="color:#c678dd">📡</span>', desc: 'API 请求封装' },
  { path: 'src/stores/', icon: '<span style="color:#e5c07b">📁</span>', desc: 'Pinia 状态管理' },
  { path: 'src/assets/', icon: '<span style="color:#e5c07b">📁</span>', desc: '静态资源' },
]

const backendStructure = [
  { path: 'src/main/java/.../controller/', icon: '<span style="color:#e5c07b">📁</span>', desc: 'API 控制器' },
  { path: 'src/main/java/.../service/', icon: '<span style="color:#e5c07b">📁</span>', desc: '业务逻辑层' },
  { path: 'src/main/java/.../entity/', icon: '<span style="color:#e5c07b">📁</span>', desc: 'JPA 实体类' },
  { path: 'src/main/java/.../repository/', icon: '<span style="color:#e5c07b">📁</span>', desc: '数据访问层' },
  { path: 'src/main/java/.../config/', icon: '<span style="color:#e5c07b">📁</span>', desc: '配置类（Security/AI/MVC）' },
  { path: 'resources/', icon: '<span style="color:#e5c07b">📁</span>', desc: '静态资源（头像/图片/音乐）' },
]

// 树形展开状态
const expandedTrees = ref({
  frontend: false,
  backend: false,
})

function toggleTree(tree: 'frontend' | 'backend') {
  expandedTrees.value[tree] = !expandedTrees.value[tree]
}

// ===== 功能模块 =====
const modules = [
  { name: 'AI 对话', route: '/chat', icon: 'ChatDotRound', color: 'linear-gradient(135deg, #6366f1, #8b5cf6)', status: 'done' },
  { name: 'DND 跑团', route: '/dnd', icon: 'MagicStick', color: 'linear-gradient(135deg, #f59e0b, #ef4444)', status: 'done' },
  { name: '系统概览', route: '/dashboard', icon: 'Monitor', color: 'linear-gradient(135deg, #10b981, #059669)', status: 'done' },
  { name: '远程终端', route: '/terminal', icon: 'Promotion', color: 'linear-gradient(135deg, #3b82f6, #2563eb)', status: 'done' },
  { name: 'MySQL管理', route: '/mysql', icon: 'Coin', color: 'linear-gradient(135deg, #06b6d4, #0891b2)', status: 'done' },
  { name: '进程管理', route: '/processes', icon: 'List', color: 'linear-gradient(135deg, #8b5cf6, #7c3aed)', status: 'done' },
  { name: '系统日志', route: '/logs', icon: 'Document', color: 'linear-gradient(135deg, #f97316, #ea580c)', status: 'done' },
  { name: '音乐播放器', route: '/music', icon: 'Headset', color: 'linear-gradient(135deg, #ec4899, #db2777)', status: 'wip' },
  { name: '角色管理', route: '/dnd/characters', icon: 'User', color: 'linear-gradient(135deg, #f59e0b, #d97706)', status: 'done' },
  { name: '开发日志', route: '/devlog', icon: 'Notebook', color: 'linear-gradient(135deg, #64748b, #475569)', status: 'done' },
  { name: '文本菜单', route: '/text-menu', icon: 'DocumentText', color: 'linear-gradient(135deg, #14b8a6, #0d9488)', status: 'done' },
]

// ===== 开发日志数据 =====
interface DevLog {
  module: string
  type: string
  desc: string
  time: string
}

const devLogs: DevLog[] = [
  { module: '终端', type: 'feat', desc: '添加 Ctrl+C 中断功能 + AbortController + 日志记录', time: '2026-04-04 09:00' },
  { module: '系统概览', type: 'feat', desc: '系统概览页面添加 overflow-y: auto 滚动支持', time: '2026-04-04 09:15' },
  { module: '音乐', type: 'feat', desc: '音乐播放器集成酷狗在线搜索（后端代理 + 前端下拉搜索面板）', time: '2026-04-04 09:45' },
  { module: '系统日志', type: 'feat', desc: '系统日志后端持久化（SysLog 实体 + MySQL + Redis 缓存 + SSE 实时推送）', time: '2026-04-04 10:20' },
  { module: '系统日志', type: 'feat', desc: '前端日志页面对接后端 SSE 实时日志，前端日志同步到后端', time: '2026-04-04 10:45' },
  { module: '进程管理', type: 'feat', desc: '添加软件图标一对一映射（浏览器/通讯/开发工具等 60+ 软件图标）', time: '2026-04-04 11:10' },
  { module: '终端', type: 'feat', desc: '改为 Session 模式（createSession/executeInSession/closeSession），移除密钥机制', time: '2026-04-04 11:30' },
  { module: '终端', type: 'fix', desc: '修复终端 Session 输出为空问题（添加标记机制 + 轮询读取 buffer）', time: '2026-04-04 11:50' },
  { module: '音乐', type: 'feat', desc: '添加"扫描电脑音乐"功能（后端 scanLocalMusic API + 前端弹窗面板）', time: '2026-04-04 12:15' },
  { module: '终端', type: 'fix', desc: '修复 PowerShell 中文乱码（chcp 65001 + OutputEncoding UTF-8）', time: '2026-04-04 12:40' },
  { module: '音乐', type: 'refactor', desc: '移除本地音乐扫描功能，改为纯在线搜索模式', time: '2026-04-04 13:00' },
  { module: '系统概览', type: 'feat', desc: 'CPU 使用率历史图表支持可配置刷新间隔（10秒/1分钟/1小时）', time: '2026-04-04 13:30' },
  { module: '系统概览', type: 'feat', desc: '后端 CpuHistoryService 持续记录（每10秒采样到 Redis，保留24小时）', time: '2026-04-04 13:50' },
  { module: '音乐', type: 'fix', desc: '中文搜索修复（RestTemplate URI 避免二次编码 + UTF-8 Converter）', time: '2026-04-04 14:10' },
  { module: 'DND', type: 'fix', desc: '前端 fetch 路径修复（/dnd/chat → /api/dnd/chat）', time: '2026-04-04 14:30' },
  { module: 'AI 对话', type: 'feat', desc: '添加 AI 头像（resources/images/79b03d320932e57b.jpg），欢迎页同步更换', time: '2026-04-04 14:50' },
  { module: '资源', type: 'feat', desc: '创建资源库目录 resources/avatars + resources/images + resources/music', time: '2026-04-04 15:00' },
  { module: '资源', type: 'feat', desc: '后端 WebMvcConfig 静态资源映射（/resources/** → resources/）', time: '2026-04-04 15:10' },
  { module: 'DND', type: 'feat', desc: 'DND 跑团系统后端完整实现（角色/会话/消息实体 + 多角色对话分发）', time: '2026-04-04 15:40' },
  { module: 'DND', type: 'feat', desc: 'DND 跑团前端（多角色对话窗口 + DM/NPC 头像切换 + NPC 快捷栏）', time: '2026-04-04 16:20' },
  { module: 'DND', type: 'feat', desc: '侧边栏添加 DND 跑团菜单项（MagicStick 图标），加入全屏路由', time: '2026-04-04 16:40' },
  { module: 'DND', type: 'fix', desc: '本地降级修复（SSE 发送内容 + [DONE] 信号，之前只发 [DONE] 导致前端空内容）', time: '2026-04-04 17:00' },
  { module: 'AI 对话', type: 'feat', desc: 'AI 多模型架构（AiProviderConfig 统一管理 DeepSeek/通义千问/智谱GLM/SiliconFlow/Gemini）', time: '2026-04-04 17:30' },
  { module: 'AI 对话', type: 'feat', desc: '前端 AI 对话添加模型选择器下拉面板（可切换已配置的 AI 模型）', time: '2026-04-04 18:00' },
  { module: 'AI 对话', type: 'feat', desc: '配置 3 个 API Key：DeepSeek + 通义千问 + 智谱GLM，均已测试通过', time: '2026-04-04 18:20' },
  { module: 'DND', type: 'fix', desc: 'DND API 路径重复（/api/api/dnd/...），前端路径修正', time: '2026-04-04 18:40' },
  { module: 'AI 对话', type: 'fix', desc: '删除对话后不能发送问题，增加 abortController.abort() + isLoading=false', time: '2026-04-04 18:55' },
  { module: 'AI 对话', type: 'fix', desc: 'AI 头像不显示（图片复制到 backend/resources/ + SecurityConfig 放行）', time: '2026-04-04 19:10' },
  { module: 'AI 对话', type: 'fix', desc: 'fetchProviders() token 未定义，改为 localStorage.getItem', time: '2026-04-04 19:20' },
  { module: 'AI 对话', type: 'fix', desc: 'SSE 流式对话修复（Spring Security 6 ASYNC DispatcherType + SecurityContext 传递）', time: '2026-04-04 19:40' },
  { module: 'AI 对话', type: 'fix', desc: 'DeepSeek API 余额不足（402），默认模型切换到通义千问', time: '2026-04-04 19:55' },
  { module: '系统', type: 'fix', desc: 'RestTemplate 添加超时配置（connectTimeout=10s, readTimeout=120s）', time: '2026-04-04 20:00' },
  { module: '系统监控', type: 'feat', desc: '后端系统监控扩展（CPU/内存/GPU/磁盘/网络），OSHI 库 + nvidia-smi', time: '2026-04-04 20:10' },
  { module: '系统概览', type: 'feat', desc: '前端 Dashboard 重写（ECharts 折线图 + 饼图，GPU 信息卡片）', time: '2026-04-04 20:30' },
  { module: 'DND', type: 'feat', desc: 'DND 角色卡扩展（种族/等级/六维属性/外貌/职业/背包系统）', time: '2026-04-04 20:40' },
  { module: 'DND', type: 'feat', desc: 'DND CRUD API 完整实现（创建/查询/更新/删除角色和会话）', time: '2026-04-04 20:50' },
  { module: 'DND', type: 'feat', desc: 'DND 角色管理前端页面（角色卡片 + 完整角色卡 + 实时保存）', time: '2026-04-04 21:00' },
  { module: 'DND', type: 'feat', desc: 'DND 冒险大厅重写 + DndAdventureView 冒险模式页面', time: '2026-04-04 21:10' },
  { module: '开发日志', type: 'feat', desc: '创建开发日志页面（项目结构 + 功能模块 + 开发时间线）', time: '2026-04-04 21:15' },
  { module: '音乐', type: 'fix', desc: '修复 loadLoginStatus 函数重复声明Bug（第532行和第962行重复定义）', time: '2026-04-05 00:02' },
  { module: 'DND', type: 'feat', desc: 'DND 角色分类重构：DM（主持人）/ PLAYER（主角）/ PARTNER（伙伴NPC）三分类体系', time: '2026-04-05 01:00' },
  { module: '文本菜单', type: 'feat', desc: '新增文本菜单功能模块（TextMenu 后端实体 + CRUD API + 前端页面），添加左侧导航入口', time: '2026-04-05 01:30' },
  { module: 'DND', type: 'feat', desc: 'DND 冒险大厅添加删除按钮（红色垃圾桶图标）+ ElMessageBox 二次确认窗口', time: '2026-04-05 02:00' },
  { module: '音乐', type: 'feat', desc: '酷狗登录弹窗改版：添加分步骤 kg_token 获取指引（F12→Application→Cookies）', time: '2026-04-05 02:30' },
  { module: '音乐', type: 'feat', desc: 'MoeKoe Music 集成：后端添加代理接口 + 前端浮动播放器', time: '2026-04-05 17:30' },
  { module: '音乐', type: 'feat', desc: 'MoeKoe 代理支持VIP歌曲（getPlayUrlWithProxy 自动fallback到MoeKoe）', time: '2026-04-05 17:35' },
  { module: '音乐', type: 'fix', desc: '修复本地音乐 blob URL 失效问题：后端添加文件上传API，前端改为先上传再保存', time: '2026-04-05 17:50' },
  { module: '音乐', type: 'feat', desc: '浮动播放器与主播放器同步：添加 music-play-state-changed 事件 + 删除曲目同步更新', time: '2026-04-05 17:55' },
  { module: '开发日志', type: 'feat', desc: '版本号更新到 v1.0.1，功能模块添加文本菜单', time: '2026-04-05 17:57' },
  { module: '音乐', type: 'feat', desc: '酷狗手机号验证码登录：KuGouLoginService + Controller接口 + 前端登录UI', time: '2026-04-05 21:50' },
  { module: '系统监控', type: 'fix', desc: 'ProcessCollectorService 定时任务 TransactionRequiredException：collectProcessesToDb() 添加 @Transactional 注解修复', time: '2026-04-09 18:10' },
  { module: '音乐', type: 'feat', desc: '音乐搜索结果过滤 Live 版本（MusicService 关键词黑名单过滤 + Java 17 重新编译）', time: '2026-04-10 09:00' },
  { module: '音乐', type: 'known-issue', desc: '⚠ VIP 版权歌曲播放失败（The element has no supported sources）：酷狗 VIP 歌曲链接受版权保护，MoeKoe 等第三方代理在本地 localhost 环境下无法绕过版权限制。问题未解决，标记为已知限制。', time: '2026-04-10 09:30' },
  { module: 'DND', type: 'feat', desc: 'DND系统重构：新增DndStore状态管理（会话/角色/地图/Token）、扩展API接口（地图管理+Token管理）、新增DndMapView地图组件（AI生成地图/上传地图/场景切换/Token拖拽）', time: '2026-04-10 11:30' },
  { module: 'DND', type: 'feat', desc: 'DndAdventureView布局重构：新增地图面板区域（右侧可折叠）、侧边栏新增"地图管理"Tab、顶部工具栏新增"显示/隐藏地图"切换按钮', time: '2026-04-10 11:35' },
  { module: 'DND', type: 'plan', desc: 'Phase 1地图系统MVP：地图上传与展示✓、AI地图生成(SD WebUI待后端)、场景切换✓、Token标记(待完善)', time: '2026-04-10 11:40' },
  { module: 'DND', type: 'plan', desc: 'Phase 2 AI地图生成：需实现后端/DndMapController + Stable Diffusion API调用 + Prompt优化模板', time: '2026-04-10 11:45' },
  { module: 'DND', type: 'plan', desc: 'Phase 3 Token系统(高级)：Token创建/拖拽(待完善)、战争迷雾(DM控制可见区域)、网格系统', time: '2026-04-10 11:50' },
  { module: 'DND', type: 'refactor', desc: '侧边栏菜单优化：新增"测试计划"入口路由、DndTestPlanView加入全屏路由列表', time: '2026-04-10 11:55' },
]

// 按日期分组 + 按项目归类
const groupedLogs = computed(() => {
  const groups: Record<string, Record<string, DevLog[]>> = {}
  
  devLogs.forEach(log => {
    // time 格式: '2026-04-04 09:00' → 提取日期部分
    const date = log.time.substring(0, 10)
    if (!groups[date]) {
      groups[date] = {}
    }
    if (!groups[date][log.module]) {
      groups[date][log.module] = []
    }
    groups[date][log.module].push(log)
  })
  
  // 转换为数组格式
  return Object.entries(groups).map(([date, projects]) => ({
    date,
    projects: Object.entries(projects).map(([module, logs]) => ({
      module,
      logs: logs.sort((a, b) => a.time.localeCompare(b.time))
    })).sort((a, b) => {
      // 按模块首条记录的时间排序
      const aTime = a.logs[0]?.time || ''
      const bTime = b.logs[0]?.time || ''
      return aTime.localeCompare(bTime)
    })
  }))
})

// ===== 工具函数 =====
function statusText(status: string) {
  return status === 'done' ? '已完成' : status === 'progress' ? '进行中' : status === 'wip' ? '有已知问题' : '计划中'
}

function typeText(type: string) {
  const map: Record<string, string> = { feat: '新功能', fix: 'Bug修复', refactor: '重构', docs: '文档', style: '样式', 'known-issue': '已知问题' }
  return map[type] || type
}

const moduleColorMap: Record<string, string> = {
  '终端': '#3b82f6',
  '系统概览': '#10b981',
  '音乐': '#ec4899',
  '系统日志': '#f97316',
  '进程管理': '#8b5cf6',
  'DND': '#f59e0b',
  'AI 对话': '#6366f1',
  '资源': '#64748b',
  '系统': '#06b6d4',
  '系统监控': '#059669',
  '开发日志': '#475569',
}

function getModuleColor(module: string): string {
  return moduleColorMap[module] || '#6366f1'
}

function getTypeClass(type: string): string {
  return type
}

function scrollToLog(module: string) {
  // 跳转到该模块的第一条日志
  const el = document.querySelector(`[id^="log-${module}-"]`)
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'center' })
    el.classList.add('highlight')
    setTimeout(() => el.classList.remove('highlight'), 2000)
  }
}
</script>

<style scoped>
.devlog-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 4px 0;
}

/* 概览卡片 */
.overview-card {
  background: var(--bg-secondary);
  border: 1px solid var(--border-primary);
  border-radius: 16px;
  padding: 24px;
  margin-bottom: 24px;
}

.overview-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.project-badge {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary);
}

.overview-meta {
  display: flex;
  gap: 8px;
}

.overview-desc {
  color: var(--text-secondary);
  font-size: 14px;
  line-height: 1.7;
  margin-bottom: 16px;
}

.tech-stack {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}

.tech-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px;
  background: var(--bg-primary);
  border: 1px solid var(--border-primary);
  border-radius: 8px;
  font-size: 13px;
}

.tech-label {
  font-weight: 600;
  color: var(--accent);
}

.tech-value {
  color: var(--text-secondary);
}

/* 主内容区 */
.devlog-content {
  display: grid;
  grid-template-columns: 1fr 1.4fr;
  gap: 24px;
}

/* 面板标题 */
.panel-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 16px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--border-primary);
}

.panel-title .el-icon {
  color: var(--accent);
}

.panel-hint {
  font-size: 12px;
  font-weight: 400;
  color: var(--text-muted);
  margin-left: 8px;
}

/* 左栏：可折叠树结构 */
.tree-section {
  margin-bottom: 12px;
}

.tree-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  background: var(--bg-secondary);
  border: 1px solid var(--border-primary);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.tree-header:hover {
  border-color: var(--accent);
  background: var(--accent-bg);
}

.tree-header .el-icon {
  transition: transform 0.2s;
  color: var(--text-muted);
}

.tree-header .rotate-icon {
  transform: rotate(90deg);
}

.tree-root {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.tree-count {
  font-size: 11px;
  color: var(--text-muted);
  margin-left: auto;
}

.tree-children {
  margin-top: 8px;
  padding-left: 20px;
  border-left: 2px solid var(--border-primary);
}

.tree-child {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  font-size: 12px;
}

.tree-icon {
  flex-shrink: 0;
}

.tree-path {
  font-family: 'Cascadia Code', 'Fira Code', monospace;
  color: var(--accent);
  white-space: nowrap;
}

.tree-desc {
  color: var(--text-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 右栏：功能模块 */
.module-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 10px;
}

.module-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  background: var(--bg-secondary);
  border: 1px solid var(--border-primary);
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.module-card:hover {
  border-color: var(--accent);
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
}

.module-icon {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  flex-shrink: 0;
}

.module-info {
  flex: 1;
  min-width: 0;
}

.module-name {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.module-route {
  display: block;
  font-size: 11px;
  color: var(--text-muted);
  font-family: 'Cascadia Code', monospace;
}

.module-status {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
  flex-shrink: 0;
}

.module-status.done {
  background: rgba(16, 185, 129, 0.15);
  color: #10b981;
}

.module-status.progress {
  background: rgba(59, 130, 246, 0.15);
  color: #3b82f6;
}

.module-status.wip {
  background: rgba(245, 158, 11, 0.15);
  color: #f59e0b;
}

.module-status.plan {
  background: rgba(148, 163, 184, 0.15);
  color: #94a3b8;
}

/* 开发日志：日期阶段 + 树图结构 */
.timeline-container {
  max-height: 600px;
  overflow-y: auto;
}

.date-section {
  margin-bottom: 20px;
}

.date-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  background: var(--bg-secondary);
  border: 1px solid var(--border-primary);
  border-radius: 10px;
  margin-bottom: 12px;
}

.date-label {
  font-size: 14px;
  font-weight: 700;
  color: var(--text-primary);
}

.date-count {
  font-size: 12px;
  color: var(--text-muted);
  background: var(--bg-primary);
  padding: 2px 10px;
  border-radius: 10px;
}

/* 项目分支树形 */
.logs-tree {
  padding-left: 12px;
}

.project-branch {
  margin-bottom: 10px;
}

.project-node {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 14px;
  background: var(--bg-secondary);
  border: 1px solid var(--border-primary);
  border-left: 4px solid;
  border-radius: 8px;
  margin-bottom: 8px;
}

.project-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.project-badge {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
  margin-left: auto;
  background: var(--bg-primary);
  color: var(--text-muted);
}

.project-badge.feat {
  background: rgba(16, 185, 129, 0.15);
  color: #10b981;
}

.project-badge.fix {
  background: rgba(239, 68, 68, 0.15);
  color: #ef4444;
}

.project-badge.refactor {
  background: rgba(139, 92, 246, 0.15);
  color: #8b5cf6;
}

.project-badge.known-issue {
  background: rgba(245, 158, 11, 0.15);
  color: #f59e0b;
}

.project-logs {
  padding-left: 20px;
  border-left: 2px dashed var(--border-primary);
}

.log-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 8px 12px;
  background: var(--bg-primary);
  border: 1px solid var(--border-secondary);
  border-radius: 8px;
  margin-bottom: 6px;
  transition: all 0.2s;
}

.log-item.highlight {
  animation: pulse-highlight 2s ease;
}

@keyframes pulse-highlight {
  0%, 100% { background: var(--bg-primary); }
  50% { background: var(--accent-bg); }
}

.log-type-tag {
  font-size: 10px;
  padding: 2px 8px;
  border-radius: 6px;
  flex-shrink: 0;
  white-space: nowrap;
}

.log-type-tag.feat {
  background: rgba(16, 185, 129, 0.15);
  color: #10b981;
}

.log-type-tag.fix {
  background: rgba(239, 68, 68, 0.15);
  color: #ef4444;
}

.log-type-tag.refactor {
  background: rgba(139, 92, 246, 0.15);
  color: #8b5cf6;
}

.log-type-tag.known-issue {
  background: rgba(245, 158, 11, 0.15);
  color: #f59e0b;
}

.log-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.log-desc {
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.5;
}

.log-time {
  font-size: 10px;
  color: var(--text-muted);
  font-family: 'Cascadia Code', monospace;
}

/* 响应式 */
@media (max-width: 1024px) {
  .devlog-content {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .module-grid {
    grid-template-columns: 1fr;
  }

  .tech-stack {
    flex-direction: column;
  }
}
</style>
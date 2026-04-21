<template>
  <el-container class="main-layout">
    <!-- 移动端顶部导航栏 -->
    <header class="mobile-header hide-desktop">
      <button class="mobile-menu-btn" @click="mobileMenuOpen = true">
        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <line x1="3" y1="6" x2="21" y2="6"/>
          <line x1="3" y1="12" x2="21" y2="12"/>
          <line x1="3" y1="18" x2="21" y2="18"/>
        </svg>
      </button>
      <div class="mobile-logo">
        <el-icon size="24" color="#6366f1"><Bell /></el-icon>
        <span>凤铃管理</span>
      </div>
      <div class="mobile-header-right"></div>
    </header>

    <!-- 移动端抽屉菜单 -->
    <el-drawer
      v-model="mobileMenuOpen"
      direction="ltr"
      size="280px"
      :show-close="false"
      class="mobile-drawer hide-desktop"
    >
      <template #header>
        <div class="drawer-header">
          <el-icon size="28" color="#6366f1"><Bell /></el-icon>
          <span>凤铃管理</span>
          <button class="drawer-close-btn" @click="mobileMenuOpen = false">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="18" y1="6" x2="6" y2="18"/>
              <line x1="6" y1="6" x2="18" y2="18"/>
            </svg>
          </button>
        </div>
      </template>
      <nav class="mobile-nav">
        <!-- AI 对话 -->
        <!-- <router-link to="/emotional/characters" class="mobile-nav-item" @click="mobileMenuOpen = false">
          <el-icon><User /></el-icon>
          <span>情感角色</span>
        </router-link> -->
        
        <!-- DND 跑团 -->
        <div class="mobile-nav-group">
          <div class="mobile-nav-group-title">DND 跑团</div>
          <router-link to="/dnd" class="mobile-nav-item sub" @click="mobileMenuOpen = false">
            <el-icon><MapLocation /></el-icon>
            <span>冒险大厅</span>
          </router-link>
          <router-link to="/dnd/characters" class="mobile-nav-item sub" @click="mobileMenuOpen = false">
            <el-icon><User /></el-icon>
            <span>角色管理</span>
          </router-link>
        </div>
        
        <!-- 系统 -->
        <router-link to="/dashboard" class="mobile-nav-item" @click="mobileMenuOpen = false">
          <el-icon><Monitor /></el-icon>
          <span>系统概览</span>
        </router-link>
        
        <!-- CMD 工具 -->
        <div class="mobile-nav-group">
          <div class="mobile-nav-group-title">CMD 工具</div>
          <router-link to="/terminal" class="mobile-nav-item sub" @click="mobileMenuOpen = false">
            <el-icon><Promotion /></el-icon>
            <span>远程终端</span>
          </router-link>
          <router-link to="/mysql" class="mobile-nav-item sub" @click="mobileMenuOpen = false">
            <el-icon><Coin /></el-icon>
            <span>MySQL数据库</span>
          </router-link>
          <router-link to="/processes" class="mobile-nav-item sub" @click="mobileMenuOpen = false">
            <el-icon><List /></el-icon>
            <span>进程管理</span>
          </router-link>
        </div>
        
        <!-- 其他 -->
        <router-link to="/music" class="mobile-nav-item" @click="mobileMenuOpen = false">
          <el-icon><Headset /></el-icon>
          <span>音乐播放器</span>
        </router-link>
        <router-link to="/logs" class="mobile-nav-item" @click="mobileMenuOpen = false">
          <el-icon><Document /></el-icon>
          <span>系统日志</span>
        </router-link>
        <router-link to="/devlog" class="mobile-nav-item" @click="mobileMenuOpen = false">
          <el-icon><Notebook /></el-icon>
          <span>开发日志</span>
        </router-link>
      </nav>
      <template #footer>
        <div class="mobile-nav-footer">
          <button class="theme-toggle-btn" @click="themeStore.toggleTheme()">
            <svg v-if="themeStore.mode === 'dark'" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="5"/><line x1="12" y1="1" x2="12" y2="3"/><line x1="12" y1="21" x2="12" y2="23"/><line x1="4.22" y1="4.22" x2="5.64" y2="5.64"/><line x1="18.36" y1="18.36" x2="19.78" y2="19.78"/><line x1="1" y1="12" x2="3" y2="12"/><line x1="21" y1="12" x2="23" y2="12"/><line x1="4.22" y1="19.78" x2="5.64" y2="18.36"/><line x1="18.36" y1="5.64" x2="19.78" y2="4.22"/></svg>
            <svg v-else width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>
            <span>{{ themeStore.mode === 'dark' ? '浅色模式' : '深色模式' }}</span>
          </button>
          <div class="mobile-user">
            <el-avatar :size="32" style="background: linear-gradient(135deg, #4f46e5, #7c3aed)">
              {{ authStore.username.charAt(0).toUpperCase() }}
            </el-avatar>
            <span>{{ authStore.username }}</span>
            <el-button type="danger" text size="small" @click="handleLogout">
              <el-icon><SwitchButton /></el-icon>
            </el-button>
          </div>
        </div>
      </template>
    </el-drawer>

    <!-- PC端侧边栏 -->
    <el-aside :width="sidebarCollapsed ? '0px' : '220px'" class="sidebar hide-mobile" :class="{ collapsed: sidebarCollapsed }">
      <div class="sidebar-inner">

      <el-menu
        :default-active="activeMenu"
        :default-openeds="cmdMenuOpen ? ['cmd-group'] : []"
        router
        class="sidebar-menu"
        background-color="transparent"
      >
        <!-- AI 对话（含子菜单）-->
        <!-- <el-sub-menu index="chat-group">
          <template #title>
            <el-icon><ChatDotRound /></el-icon>
            <span>AI 对话</span>
          </template>
          <el-menu-item index="/emotional/characters">
            <el-icon><User /></el-icon>
            <template #title>情感角色</template>
          </el-menu-item>
        </el-sub-menu> -->
        <!-- DND 跑团（含子菜单） -->
        <el-sub-menu index="dnd-group">
          <template #title>
            <el-icon><MagicStick /></el-icon>
            <span>DND 跑团</span>
          </template>
          <el-menu-item index="/dnd">
            <el-icon><MapLocation /></el-icon>
            <template #title>冒险大厅</template>
          </el-menu-item>
          <el-menu-item index="/dnd/characters">
            <el-icon><User /></el-icon>
            <template #title>角色管理</template>
          </el-menu-item>
          <el-menu-item index="/dnd/test-plan">
            <el-icon><Document /></el-icon>
            <template #title>测试计划</template>
          </el-menu-item>
        </el-sub-menu>

        <el-menu-item index="/dashboard">
          <el-icon><Monitor /></el-icon>
          <template #title>系统概览</template>
        </el-menu-item>

        <!-- CMD 工具 -->
        <el-sub-menu index="cmd-group" :default-opened="true">
          <template #title>
            <el-icon><Position /></el-icon>
            <span>CMD 工具</span>
          </template>
          <el-menu-item index="/terminal">
            <el-icon><Promotion /></el-icon>
            <template #title>远程终端</template>
          </el-menu-item>
          <el-menu-item index="/mysql">
            <el-icon><Coin /></el-icon>
            <template #title>MySQL数据库主机</template>
          </el-menu-item>
          <el-menu-item index="/processes">
            <el-icon><List /></el-icon>
            <template #title>进程管理</template>
          </el-menu-item>
        </el-sub-menu>

        <!-- 音乐 -->
        <el-menu-item index="/music">
          <el-icon><Headset /></el-icon>
          <template #title>音乐播放器</template>
        </el-menu-item>

        <!-- 系统日志 -->
        <el-menu-item index="/logs">
          <el-icon><Document /></el-icon>
          <template #title>系统日志</template>
        </el-menu-item>

        <!-- 开发日志 -->
        <el-menu-item index="/devlog">
          <el-icon><Notebook /></el-icon>
          <template #title>开发日志</template>
        </el-menu-item>

        <!-- 文本菜单 -->
        <el-menu-item index="/textmenu">
          <el-icon><Tickets /></el-icon>
          <template #title>文本菜单</template>
        </el-menu-item>

        <!-- UI 设计样本 -->
        <el-menu-item index="/design-sample">
          <el-icon><MagicStick /></el-icon>
          <template #title>UI 设计样本</template>
        </el-menu-item>
      </el-menu>

      <!-- 底部操作区 -->
      <div class="sidebar-footer">
        <button class="theme-toggle-btn" @click="themeStore.toggleTheme()" :title="themeStore.mode === 'dark' ? '切换到浅色模式' : '切换到深色模式'">
          <svg v-if="themeStore.mode === 'dark'" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="5"/><line x1="12" y1="1" x2="12" y2="3"/><line x1="12" y1="21" x2="12" y2="23"/><line x1="4.22" y1="4.22" x2="5.64" y2="5.64"/><line x1="18.36" y1="18.36" x2="19.78" y2="19.78"/><line x1="1" y1="12" x2="3" y2="12"/><line x1="21" y1="12" x2="23" y2="12"/><line x1="4.22" y1="19.78" x2="5.64" y2="18.36"/><line x1="18.36" y1="5.64" x2="19.78" y2="4.22"/></svg>
          <svg v-else width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>
          <span>{{ themeStore.mode === 'dark' ? '浅色' : '深色' }}</span>
        </button>
        <div class="user-row">
          <div class="user-info">
            <el-avatar :size="30" style="background: linear-gradient(135deg, #4f46e5, #7c3aed)">
              {{ authStore.username.charAt(0).toUpperCase() }}
            </el-avatar>
            <span class="username">{{ authStore.username }}</span>
          </div>
          <el-button
            type="danger"
            text
            size="small"
            @click="handleLogout"
          >
            <el-icon><SwitchButton /></el-icon>
          </el-button>
        </div>
      </div>
      </div>
    </el-aside>

    <!-- 侧边栏折叠按钮 -->
    <div class="sidebar-toggle" :class="{ collapsed: sidebarCollapsed }">
      <button @click="sidebarCollapsed = !sidebarCollapsed" :title="sidebarCollapsed ? '展开菜单' : '折叠菜单'">
        <svg v-if="sidebarCollapsed" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="9 18 15 12 9 6"/></svg>
        <svg v-else width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="15 18 9 12 15 6"/></svg>
      </button>
    </div>

    <!-- 主内容区 -->
        <el-main class="main-content" :class="{ 'no-padding': isFullScreen }">
      <!-- 非全屏页面显示通用头部 -->
      <div v-if="!isFullScreen" class="main-header">
        <h2>{{ currentTitle }}</h2>
        <div class="header-right">
          <span class="time-display">{{ currentTime }}</span>
          <el-tag type="success" size="small" effect="dark">
            <el-icon><CircleCheck /></el-icon> 已连接
          </el-tag>
        </div>
      </div>
      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </el-main>
  </el-container>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import { ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const themeStore = useThemeStore()

const currentTime = ref('')
const cmdMenuOpen = ref(true)
const sidebarCollapsed = ref(false)
const mobileMenuOpen = ref(false)
const activeMenu = computed(() => route.path)
const fullScreenRoutes = ['/terminal', '/dnd', '/dnd/test-plan']
const isFullScreen = computed(() => fullScreenRoutes.includes(route.path) || route.path.startsWith('/dnd/') || route.path.startsWith('/emotional/chat'))
const currentTitle = computed(() => {
  const meta = route.meta as any
  return meta?.title || '凤铃远程管理'
})

// ===== 时钟 =====
let timer: any = null

onMounted(() => {
  updateClock()
  timer = setInterval(updateClock, 1000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

function updateClock() {
  const now = new Date()
  const pad = (n: number) => n.toString().padStart(2, '0')
  currentTime.value = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

async function handleLogout() {
  await ElMessageBox.confirm('确认退出登录？', '提示', {
    confirmButtonText: '退出',
    cancelButtonText: '取消',
    type: 'warning'
  })
  authStore.logout()
  router.push('/login')
}


</script>

<style scoped>
.main-layout {
  height: 100vh;
  background: var(--bg-primary);
  transition: background var(--transition-speed) ease;
}

/* 侧边栏 */
.sidebar {
  background: linear-gradient(180deg, var(--sidebar-gradient-start) 0%, var(--sidebar-gradient-end) 100%);
  border-right: 1px solid var(--border-primary);
  display: flex;
  flex-direction: column;
  transition: width var(--transition-speed) ease, opacity var(--transition-speed) ease;
  overflow: hidden;
}

.sidebar.collapsed {
  width: 0 !important;
  border-right: none;
}

.sidebar-inner {
  width: 220px;
  height: 100%;
  display: flex;
  flex-direction: column;
}

/* 侧边栏折叠按钮 - 固定在顶部 */
.sidebar-toggle {
  position: relative;
  z-index: 100;
  transition: margin-left var(--transition-speed) ease;
}

.sidebar-toggle button {
  position: absolute;
  top: 16px;
  left: 0;
  width: 20px;
  height: 48px;
  background: var(--accent);
  border: none;
  border-radius: 0 6px 6px 0;
  color: white;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.sidebar-toggle button:hover {
  background: var(--accent);
  width: 24px;
}

.sidebar-toggle.collapsed button {
  left: 0;
}

.sidebar-logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 24px 20px;
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
  border-bottom: 1px solid var(--border-primary);
}

.sidebar-menu {
  flex: 1;
  border-right: none !important;
  padding: 12px 0;
}

.sidebar-menu :deep(.el-menu-item) {
  color: var(--text-secondary) !important;
  margin: 4px 12px;
  border-radius: 10px;
  height: 44px;
  transition: all 0.2s;
}

.sidebar-menu :deep(.el-menu-item:hover),
.sidebar-menu :deep(.el-menu-item.is-active) {
  background: var(--accent-bg) !important;
  color: var(--accent) !important;
}

.sidebar-menu :deep(.el-menu-item.is-active) {
  border-left: 3px solid var(--accent);
}

/* 子菜单样式 */
.sidebar-menu :deep(.el-sub-menu__title) {
  color: var(--text-secondary) !important;
  margin: 4px 12px;
  border-radius: 10px;
  height: 44px;
  transition: all 0.2s;
}

.sidebar-menu :deep(.el-sub-menu__title:hover) {
  background: var(--accent-bg) !important;
  color: var(--accent) !important;
}

.sidebar-menu :deep(.el-sub-menu .el-menu) {
  background: transparent !important;
}

.sidebar-menu :deep(.el-sub-menu .el-menu .el-menu-item) {
  padding-left: 52px !important;
  height: 38px;
  line-height: 38px;
  font-size: 13px;
}

.sidebar-menu :deep(.el-sub-menu.is-active > .el-sub-menu__title) {
  color: var(--accent) !important;
}

.sidebar-menu :deep(.el-sub-menu .el-menu .el-menu-item.is-active) {
  border-left: 3px solid var(--accent);
  border-radius: 0 10px 10px 0;
  margin-right: 12px;
}

/* 底部区域 */
.sidebar-footer {
  padding: 12px 16px;
  border-top: 1px solid var(--border-primary);
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.theme-toggle-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 8px 12px;
  border-radius: 8px;
  background: var(--accent-bg);
  border: 1px solid var(--accent-border);
  color: var(--accent);
  cursor: pointer;
  font-size: 13px;
  font-weight: 500;
  transition: all 0.2s;
}

.theme-toggle-btn:hover {
  background: var(--accent-bg);
  opacity: 0.85;
}

.user-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.username {
  font-size: 13px;
  color: var(--text-secondary);
  font-weight: 500;
}

/* 主内容区 */
.main-content {
  background: var(--bg-primary);
  padding: 24px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  transition: background var(--transition-speed) ease;
}

.main-content.no-padding {
  padding: 0;
  overflow: hidden;
}

.main-content.no-padding > * {
  flex: 1;
  min-height: 0;
}

.main-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border-primary);
  flex-shrink: 0;
}

.main-header h2 {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.time-display {
  font-size: 13px;
  color: var(--text-muted);
  font-family: 'Courier New', monospace;
}

/* ==================== 移动端顶部导航栏 ==================== */
.mobile-header {
  display: none;
  align-items: center;
  justify-content: space-between;
  height: 56px;
  padding: 0 16px;
  background: var(--bg-secondary);
  border-bottom: 1px solid var(--border-primary);
  position: sticky;
  top: 0;
  z-index: 1000;
}

.mobile-menu-btn {
  background: none;
  border: none;
  color: var(--text-primary);
  cursor: pointer;
  padding: 8px;
  border-radius: 8px;
}

.mobile-menu-btn:hover {
  background: var(--accent-bg);
}

.mobile-logo {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
}

.mobile-header-right {
  width: 40px;
}

/* ==================== 移动端抽屉菜单 ==================== */
.drawer-header {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 16px;
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
  border-bottom: 1px solid var(--border-primary);
}

.drawer-close-btn {
  margin-left: auto;
  background: none;
  border: none;
  color: var(--text-secondary);
  cursor: pointer;
  padding: 8px;
  border-radius: 8px;
}

.drawer-close-btn:hover {
  background: var(--accent-bg);
}

.mobile-nav {
  flex: 1;
  padding: 16px;
  overflow-y: auto;
}

.mobile-nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border-radius: 12px;
  color: var(--text-secondary);
  text-decoration: none;
  transition: all 0.2s;
  margin-bottom: 4px;
}

.mobile-nav-item:hover,
.mobile-nav-item.router-link-active {
  background: var(--accent-bg);
  color: var(--accent);
}

.mobile-nav-item.sub {
  padding-left: 44px;
  font-size: 14px;
}

.mobile-nav-group {
  margin-bottom: 16px;
}

.mobile-nav-group-title {
  padding: 8px 16px;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.mobile-nav-footer {
  padding: 16px;
  border-top: 1px solid var(--border-primary);
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.mobile-user {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  color: var(--text-secondary);
}

/* 移动端抽屉样式覆盖 */
:deep(.mobile-drawer) {
  --el-drawer-bg-color: var(--bg-secondary) !important;
}

:deep(.mobile-drawer .el-drawer__header) {
  margin-bottom: 0;
  padding: 0;
}

:deep(.mobile-drawer .el-drawer__body) {
  padding: 0;
  display: flex;
  flex-direction: column;
}

/* ==================== 响应式显示/隐藏 ==================== */
@media (max-width: 767px) {
  .mobile-header {
    display: flex;
  }
  
  .sidebar {
    display: none !important;
  }
  
  .main-content {
    padding: 16px !important;
    margin-left: 0 !important;
  }
  
  .main-content.no-padding {
    padding: 0 !important;
  }
  
  .main-header {
    display: none !important;
  }
}

/* ==================== PC端侧边栏折叠按钮响应式 ==================== */
@media (min-width: 768px) {
  .sidebar-toggle {
    display: block;
  }
}

@media (max-width: 767px) {
  .sidebar-toggle {
    display: none !important;
  }
}


</style>

<template>
  <router-view />
  <MusicPlayer v-if="showPlayer" />
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import MusicPlayer from '@/components/MusicPlayer.vue'

const route = useRoute()
const authStore = useAuthStore()
const themeStore = useThemeStore()

const showPlayer = computed(() => {
  return authStore.isLoggedIn && route.path !== '/login'
})
</script>

<style>
/* ==================== 全局 CSS 变量（双主题） ==================== */
:root {
  --font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', sans-serif;
  --sidebar-width: 220px;
  --transition-speed: 0.25s;
}

/* 深色主题 */
:root,
[data-theme="dark"] {
  --bg-primary: #0f0f1a;
  --bg-secondary: #1a1a2e;
  --bg-card: #16161e;
  --bg-card-hover: #1a1b2e;
  --bg-input: #16161e;
  --bg-overlay: rgba(0, 0, 0, 0.5);
  --border-primary: #292e42;
  --border-light: #3b4261;
  --text-primary: #c0caf5;
  --text-secondary: #a9b1d6;
  --text-muted: #565f89;
  --text-dim: #3b4261;
  --accent: #7aa2f7;
  --accent-hover: #89b4fa;
  --accent-bg: rgba(122, 162, 247, 0.08);
  --accent-border: rgba(122, 162, 247, 0.15);
  --danger: #f7768e;
  --success: #9ece6a;
  --warning: #e0af68;
  --info: #7dcfff;
  --sidebar-gradient-start: #1a1a2e;
  --sidebar-gradient-end: #16213e;
  --scrollbar-thumb: #3b4261;
  --scrollbar-track: transparent;
  --shadow-sm: 0 1px 3px rgba(0, 0, 0, 0.3);
  --shadow-md: 0 4px 12px rgba(0, 0, 0, 0.4);
  --code-bg: #292e42;
  --code-text: #bb9af7;
  --pre-bg: #16161e;
  --user-bubble-bg: #292e42;
  --ai-bubble-bg: transparent;
  --badge-running: #9ece6a;
  --badge-sleeping: #bb9af7;
  --badge-zombie: #f7768e;
  --badge-stopped: #e0af68;
}

/* 浅色主题 */
[data-theme="light"] {
  --bg-primary: #f5f7fa;
  --bg-secondary: #ffffff;
  --bg-card: #ffffff;
  --bg-card-hover: #f0f2f5;
  --bg-input: #ffffff;
  --bg-overlay: rgba(0, 0, 0, 0.3);
  --border-primary: #e4e7ed;
  --border-light: #dcdfe6;
  --text-primary: #303133;
  --text-secondary: #606266;
  --text-muted: #909399;
  --text-dim: #c0c4cc;
  --accent: #409eff;
  --accent-hover: #66b1ff;
  --accent-bg: rgba(64, 158, 255, 0.06);
  --accent-border: rgba(64, 158, 255, 0.2);
  --danger: #f56c6c;
  --success: #67c23a;
  --warning: #e6a23c;
  --info: #909399;
  --sidebar-gradient-start: #ffffff;
  --sidebar-gradient-end: #f5f7fa;
  --scrollbar-thumb: #c0c4cc;
  --scrollbar-track: transparent;
  --shadow-sm: 0 1px 3px rgba(0, 0, 0, 0.08);
  --shadow-md: 0 4px 12px rgba(0, 0, 0, 0.1);
  --code-bg: #f5f7fa;
  --code-text: #c4559a;
  --pre-bg: #f5f7fa;
  --user-bubble-bg: #ecf5ff;
  --ai-bubble-bg: transparent;
  --badge-running: #67c23a;
  --badge-sleeping: #909399;
  --badge-zombie: #f56c6c;
  --badge-stopped: #e6a23c;
}

* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: var(--font-family);
  background: var(--bg-primary);
  color: var(--text-primary);
  transition: background var(--transition-speed) ease, color var(--transition-speed) ease;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
}

[data-theme="light"] .el-aside {
  background: linear-gradient(180deg, #ffffff 0%, #f5f7fa 100%) !important;
  border-right: 1px solid #e4e7ed !important;
}

[data-theme="light"] .el-menu {
  background: transparent !important;
}

[data-theme="light"] .el-menu-item {
  color: #606266 !important;
}

[data-theme="light"] .el-menu-item:hover,
[data-theme="light"] .el-menu-item.is-active {
  background: rgba(64, 158, 255, 0.08) !important;
  color: #409eff !important;
}

[data-theme="light"] .el-menu-item.is-active {
  border-left-color: #409eff !important;
}

[data-theme="light"] .el-main {
  background: #f5f7fa !important;
}

[data-theme="light"] .el-tag--success {
  background: rgba(103, 194, 58, 0.1);
}

::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

::-webkit-scrollbar-track {
  background: var(--scrollbar-track);
}

::-webkit-scrollbar-thumb {
  background: var(--scrollbar-thumb);
  border-radius: 3px;
}

::-webkit-scrollbar-thumb:hover {
  opacity: 0.8;
}

.fade-enter-active, .fade-leave-active {
  transition: all 0.2s ease;
}

.fade-enter-from, .fade-leave-to {
  opacity: 0;
  transform: translateX(8px);
}
</style>

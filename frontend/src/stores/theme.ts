import { defineStore } from 'pinia'
import { ref, watch } from 'vue'

export type ThemeMode = 'dark' | 'light'

export const useThemeStore = defineStore('theme', () => {
  const mode = ref<ThemeMode>(
    (localStorage.getItem('fengling_theme') as ThemeMode) || 'dark'
  )

  function setTheme(newMode: ThemeMode) {
    mode.value = newMode
    localStorage.setItem('fengling_theme', newMode)
    applyTheme(newMode)
  }

  function toggleTheme() {
    setTheme(mode.value === 'dark' ? 'light' : 'dark')
  }

  function applyTheme(theme: ThemeMode) {
    const html = document.documentElement
    html.setAttribute('data-theme', theme)
    // 同步修改 el-menu 等全局样式
    if (theme === 'light') {
      html.classList.add('light-theme')
      html.classList.remove('dark-theme')
    } else {
      html.classList.add('dark-theme')
      html.classList.remove('light-theme')
    }
  }

  // 初始化时应用主题
  applyTheme(mode.value)

  return { mode, setTheme, toggleTheme }
})

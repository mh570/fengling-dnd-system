import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '@/api'
import { ElMessage } from 'element-plus'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(localStorage.getItem('token') || '')
  const username = ref<string>(localStorage.getItem('username') || '')

  const isLoggedIn = computed(() => !!token.value)

  async function login(uname: string, password: string) {
    const res = await authApi.login({ username: uname, password })
    const data = res.data
    if (data.code === 200 && data.data) {
      token.value = data.data.token
      username.value = data.data.username
      localStorage.setItem('token', data.data.token)
      localStorage.setItem('username', data.data.username)
      return { success: true }
    }
    return { success: false, message: data.message }
  }

  async function tryAutoLogin(): Promise<boolean> {
    const savedToken = localStorage.getItem('token')
    if (!savedToken) return false
    try {
      token.value = savedToken
      const res = await authApi.verify()
      if (res.data.code === 200) {
        username.value = res.data.data
        localStorage.setItem('username', res.data.data)
        return true
      }
    } catch {
      // Token 无效
    }
    logout()
    return false
  }

  function logout() {
    token.value = ''
    username.value = ''
    localStorage.removeItem('token')
    localStorage.removeItem('username')
  }

  return { token, username, isLoggedIn, login, tryAutoLogin, logout }
})

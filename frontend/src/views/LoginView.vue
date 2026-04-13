<template>
  <div class="login-container">
    <!-- 背景动画粒子 -->
    <div class="bg-particles">
      <div v-for="i in 12" :key="i" class="particle" :style="particleStyle(i)"></div>
    </div>

    <div class="login-card">
      <!-- Logo & 标题 -->
      <div class="login-header">
        <div class="logo">
          <el-icon size="48" color="#6366f1"><Bell /></el-icon>
        </div>
        <h1 class="title">凤铃 AI 助手</h1>
        <p class="subtitle">Fengling AI Assistant</p>
      </div>

      <!-- 登录表单 -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        size="large"
        class="login-form"
        @keyup.enter="handleLogin"
      >
        <el-form-item prop="username">
          <el-input
            v-model="form.username"
            placeholder="用户名"
            prefix-icon="User"
            clearable
            :disabled="loading"
          />
        </el-form-item>

        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="密码"
            prefix-icon="Lock"
            show-password
            clearable
            :disabled="loading"
          />
        </el-form-item>

        <!-- 错误提示 -->
        <transition name="fade">
          <div v-if="errorMsg" class="error-alert">
            <el-icon><Warning /></el-icon>
            <span>{{ errorMsg }}</span>
          </div>
        </transition>

        <!-- 失败次数提示 -->
        <transition name="fade">
          <div v-if="failCount > 0 && failCount < 4" class="warn-alert">
            <el-icon><InfoFilled /></el-icon>
            <span>已失败 {{ failCount }} 次，还剩 {{ 4 - failCount }} 次机会</span>
          </div>
        </transition>

        <el-form-item>
          <el-button
            type="primary"
            class="login-btn"
            :loading="loading"
            @click="handleLogin"
          >
            {{ loading ? '登录中...' : '安全登录' }}
          </el-button>
        </el-form-item>
      </el-form>

      <div class="login-footer">
        <el-icon><Shield /></el-icon>
        <span>AI 对话 · 安全加密 · 智能助手</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import type { FormInstance, FormRules } from 'element-plus'

const router = useRouter()
const authStore = useAuthStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const errorMsg = ref('')
const failCount = ref(0)

const form = reactive({
  username: '',
  password: ''
})

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  errorMsg.value = ''

  try {
    const result = await authStore.login(form.username, form.password)
    if (result.success) {
      router.push('/')
    } else {
      failCount.value++
      errorMsg.value = result.message || '登录失败'
    }
  } catch (e: any) {
    errorMsg.value = e?.response?.data?.message || '网络错误，请检查后端服务'
  } finally {
    loading.value = false
  }
}

// 背景粒子样式
function particleStyle(i: number) {
  const size = 4 + (i % 4) * 3
  const top = (i * 37 + 10) % 90
  const left = (i * 53 + 5) % 95
  const delay = (i * 0.7) % 5
  const duration = 8 + (i % 5) * 2
  return {
    width: `${size}px`,
    height: `${size}px`,
    top: `${top}%`,
    left: `${left}%`,
    animationDelay: `${delay}s`,
    animationDuration: `${duration}s`
  }
}
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #0f0f1a 0%, #1a1a2e 50%, #16213e 100%);
  position: relative;
  overflow: hidden;
}

/* 背景粒子动画 */
.bg-particles {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.particle {
  position: absolute;
  border-radius: 50%;
  background: rgba(99, 102, 241, 0.3);
  animation: float linear infinite;
}

@keyframes float {
  0% { transform: translateY(0) scale(1); opacity: 0.3; }
  50% { transform: translateY(-80px) scale(1.2); opacity: 0.6; }
  100% { transform: translateY(0) scale(1); opacity: 0.3; }
}

.login-card {
  background: rgba(26, 26, 46, 0.85);
  backdrop-filter: blur(20px);
  border: 1px solid rgba(99, 102, 241, 0.2);
  border-radius: 20px;
  padding: 48px 40px;
  width: 420px;
  box-shadow: 0 25px 60px rgba(0, 0, 0, 0.5), 0 0 40px rgba(99, 102, 241, 0.1);
  position: relative;
  z-index: 1;
}

.login-header {
  text-align: center;
  margin-bottom: 36px;
}

.logo {
  width: 72px;
  height: 72px;
  background: linear-gradient(135deg, #4f46e5, #7c3aed);
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 16px;
  box-shadow: 0 8px 24px rgba(99, 102, 241, 0.4);
}

.title {
  font-size: 24px;
  font-weight: 700;
  color: #f8fafc;
  margin-bottom: 6px;
  letter-spacing: 0.05em;
}

.subtitle {
  font-size: 13px;
  color: #64748b;
  letter-spacing: 0.1em;
}

.login-form {
  margin-top: 8px;
}

.login-form :deep(.el-input__wrapper) {
  background: rgba(15, 15, 26, 0.6) !important;
  border: 1px solid rgba(99, 102, 241, 0.2) !important;
  box-shadow: none !important;
  border-radius: 10px !important;
  transition: border-color 0.2s;
}

.login-form :deep(.el-input__wrapper:hover),
.login-form :deep(.el-input__wrapper.is-focus) {
  border-color: rgba(99, 102, 241, 0.6) !important;
  box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.1) !important;
}

.login-form :deep(.el-input__inner) {
  color: #e2e8f0 !important;
}

.login-form :deep(.el-input__prefix-icon) {
  color: #6366f1 !important;
}

.error-alert {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid rgba(239, 68, 68, 0.3);
  border-radius: 8px;
  color: #f87171;
  font-size: 13px;
  margin-bottom: 16px;
}

.warn-alert {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  background: rgba(245, 158, 11, 0.1);
  border: 1px solid rgba(245, 158, 11, 0.3);
  border-radius: 8px;
  color: #fbbf24;
  font-size: 13px;
  margin-bottom: 16px;
}

.login-btn {
  width: 100%;
  height: 46px;
  background: linear-gradient(135deg, #4f46e5, #7c3aed) !important;
  border: none !important;
  border-radius: 10px !important;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.05em;
  box-shadow: 0 4px 20px rgba(99, 102, 241, 0.4);
  transition: all 0.2s;
}

.login-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 8px 25px rgba(99, 102, 241, 0.5) !important;
}

.login-footer {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  margin-top: 24px;
  color: #475569;
  font-size: 12px;
}

/* Element Plus form item spacing */
.login-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

.fade-enter-active, .fade-leave-active {
  transition: all 0.3s ease;
}
.fade-enter-from, .fade-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

/* ==================== 响应式 - 平板 ==================== */
@media (max-width: 900px) {
  .login-card {
    width: 90%;
    max-width: 420px;
    padding: 40px 32px;
  }
}

/* ==================== 响应式 - 手机 ==================== */
@media (max-width: 768px) {
  .login-container {
    min-height: 100vh;
    min-height: 100dvh;
    align-items: flex-start;
    padding: 40px 20px;
    padding-top: max(40px, env(safe-area-inset-top));
    padding-bottom: max(40px, env(safe-area-inset-bottom));
  }

  .login-card {
    width: 100%;
    max-width: 400px;
    padding: 32px 24px;
    border-radius: 16px;
    box-shadow: 0 20px 40px rgba(0, 0, 0, 0.4), 0 0 30px rgba(99, 102, 241, 0.08);
  }

  .login-header {
    margin-bottom: 28px;
  }

  .logo {
    width: 60px;
    height: 60px;
    border-radius: 16px;
    margin-bottom: 12px;
    box-shadow: 0 6px 18px rgba(99, 102, 241, 0.35);
  }

  .title {
    font-size: 22px;
  }

  .subtitle {
    font-size: 12px;
  }

  .login-form :deep(.el-form-item) {
    margin-bottom: 16px;
  }

  .login-btn {
    height: 44px;
    font-size: 15px;
  }

  .error-alert,
  .warn-alert {
    font-size: 12px;
    padding: 8px 12px;
    margin-bottom: 12px;
  }

  .login-footer {
    font-size: 11px;
    margin-top: 20px;
  }
}

/* ==================== 响应式 - 小屏手机 ==================== */
@media (max-width: 380px) {
  .login-container {
    padding: 24px 16px;
    padding-top: max(24px, env(safe-area-inset-top));
  }

  .login-card {
    padding: 28px 20px;
    border-radius: 14px;
  }

  .logo {
    width: 52px;
    height: 52px;
    border-radius: 14px;
  }

  .title {
    font-size: 20px;
  }

  .login-btn {
    height: 42px;
    font-size: 14px;
  }
}
</style>

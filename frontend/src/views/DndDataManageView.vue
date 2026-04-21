<template>
  <div class="data-manage-view">
    <!-- 头部 -->
    <div class="dm-header">
      <div class="dm-title">
        <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="#f59e0b" stroke-width="1.5">
          <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/>
          <polyline points="7 10 12 15 17 10"/>
          <line x1="12" y1="15" x2="12" y2="3"/>
        </svg>
        <div>
          <h1>D&D 5e 数据管理</h1>
          <p>从官方 SRD 导入物品和职业特性数据</p>
        </div>
      </div>
      <button class="dm-close" @click="$router.push('/dnd')">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <line x1="18" y1="6" x2="6" y2="18"/>
          <line x1="6" y1="6" x2="18" y2="18"/>
        </svg>
      </button>
    </div>

    <!-- 统计卡片 -->
    <div class="dm-stats">
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(59,130,246,0.15); color: #3b82f6;">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M6 9l6 6 6-6"/>
          </svg>
        </div>
        <div class="stat-info">
          <span class="stat-value">{{ status.totalItems || 0 }}</span>
          <span class="stat-label">已导入物品</span>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(139,92,246,0.15); color: #8b5cf6;">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/>
            <polyline points="14 2 14 8 20 8"/>
          </svg>
        </div>
        <div class="stat-info">
          <span class="stat-value">{{ status.totalClassFeatures || 0 }}</span>
          <span class="stat-label">已导入特性</span>
        </div>
      </div>

      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(16,185,129,0.15); color: #10b981;">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="12" r="10"/>
            <polyline points="12 6 12 12 16 14"/>
          </svg>
        </div>
        <div class="stat-info">
          <span class="stat-value">{{ lastUpdateTime }}</span>
          <span class="stat-label">最后更新</span>
        </div>
      </div>
    </div>

    <!-- 导入操作区 -->
    <div class="dm-actions">
      <h3>数据导入</h3>
      <div class="action-buttons">
        <button 
          class="action-btn" 
          :disabled="importing || !status.importEnabled"
          @click="importItems"
        >
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/>
            <polyline points="17 8 12 3 7 8"/>
            <line x1="12" y1="3" x2="12" y2="15"/>
          </svg>
          <span>导入物品 (237个)</span>
        </button>

        <button 
          class="action-btn" 
          :disabled="importing || !status.importEnabled"
          @click="importFeatures"
        >
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/>
            <polyline points="14 2 14 8 20 8"/>
            <line x1="16" y1="13" x2="8" y2="13"/>
            <line x1="16" y1="17" x2="8" y2="17"/>
            <polyline points="10 9 9 9 8 9"/>
          </svg>
          <span>导入职业特性 (1138条)</span>
        </button>

        <button 
          v-if="isAdmin"
          class="action-btn action-btn-primary" 
          :disabled="importing || !status.importEnabled"
          @click="importAll"
        >
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="4 17 10 11 4 5"/>
            <line x1="12" y1="19" x2="20" y2="19"/>
          </svg>
          <span>全部导入 (管理员)</span>
        </button>
      </div>

      <div v-if="!status.importEnabled" class="import-disabled">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <circle cx="12" cy="12" r="10"/>
          <line x1="15" y1="9" x2="9" y2="15"/>
          <line x1="9" y1="9" x2="15" y2="15"/>
        </svg>
        <span>数据导入功能已禁用，请联系管理员</span>
      </div>
    </div>

    <!-- 进度显示 -->
    <div v-if="importing" class="dm-progress">
      <div class="progress-header">
        <span class="progress-title">正在导入...</span>
        <span class="progress-percent">{{ progressPercent }}%</span>
      </div>
      <div class="progress-bar">
        <div class="progress-fill" :style="{ width: progressPercent + '%' }"></div>
      </div>
      <div class="progress-stats">
        <span>成功: {{ importResult.importedCount || 0 }}</span>
        <span>跳过: {{ importResult.skippedCount || 0 }}</span>
        <span>失败: {{ importResult.failedCount || 0 }}</span>
      </div>
    </div>

    <!-- 导入结果 -->
    <div v-if="showResult" class="dm-result" :class="{ success: importResult.success, error: !importResult.success }">
      <div class="result-icon">
        <svg v-if="importResult.success" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/>
          <polyline points="22 4 12 14.01 9 11.01"/>
        </svg>
        <svg v-else width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <circle cx="12" cy="12" r="10"/>
          <line x1="15" y1="9" x2="9" y2="15"/>
          <line x1="9" y1="9" x2="15" y2="15"/>
        </svg>
      </div>
      <div class="result-info">
        <h4>{{ importResult.success ? '导入成功' : '导入失败' }}</h4>
        <p v-if="importResult.success">
          共 {{ importResult.totalCount }} 条数据，成功导入 {{ importResult.importedCount }} 条，
          跳过 {{ importResult.skippedCount }} 条，失败 {{ importResult.failedCount }} 条
          <span v-if="importResult.durationMs">(耗时 {{ (importResult.durationMs / 1000).toFixed(1) }}s)</span>
        </p>
        <p v-else>{{ importResult.errorMessage }}</p>
      </div>
      <button class="result-close" @click="showResult = false">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <line x1="18" y1="6" x2="6" y2="18"/>
          <line x1="6" y1="6" x2="18" y2="18"/>
        </svg>
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'

// 状态
const status = ref({
  totalItems: 0,
  totalClassFeatures: 0,
  isImporting: false,
  importEnabled: true
})

const importing = ref(false)
const importResult = ref<any>({})
const showResult = ref(false)
const progressPercent = ref(0)
const isAdmin = ref(false) // TODO: 从用户信息获取

// 计算属性
const lastUpdateTime = computed(() => {
  // TODO: 从后端获取最后更新时间
  return '从未'
})

// 获取导入状态
const fetchStatus = async () => {
  try {
    const response = await fetch('/api/dnd/import/status')
    const data = await response.json()
    if (data.code === 200) {
      status.value = data.data
    }
  } catch (error) {
    console.error('获取导入状态失败:', error)
  }
}

// 导入物品
const importItems = async () => {
  importing.value = true
  showResult.value = false
  progressPercent.value = 0
  
  // 模拟进度
  const progressInterval = setInterval(() => {
    if (progressPercent.value < 90) {
      progressPercent.value += Math.random() * 10
    }
  }, 500)
  
  try {
    const response = await fetch('/api/dnd/import/items', {
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${localStorage.getItem('token')}`
      }
    })
    const data = await response.json()
    
    clearInterval(progressInterval)
    progressPercent.value = 100
    
    if (data.code === 200) {
      importResult.value = data.data
      importResult.value.success = true
      ElMessage.success('物品导入成功')
      await fetchStatus() // 刷新状态
    } else {
      importResult.value = {
        success: false,
        errorMessage: data.message || '导入失败'
      }
      ElMessage.error(data.message || '导入失败')
    }
  } catch (error) {
    clearInterval(progressInterval)
    importResult.value = {
      success: false,
      errorMessage: '网络错误，请稍后重试'
    }
    ElMessage.error('网络错误')
  } finally {
    importing.value = false
    showResult.value = true
  }
}

// 导入职业特性
const importFeatures = async () => {
  importing.value = true
  showResult.value = false
  progressPercent.value = 0
  
  // 模拟进度
  const progressInterval = setInterval(() => {
    if (progressPercent.value < 90) {
      progressPercent.value += Math.random() * 5
    }
  }, 500)
  
  try {
    const response = await fetch('/api/dnd/import/features', {
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${localStorage.getItem('token')}`
      }
    })
    const data = await response.json()
    
    clearInterval(progressInterval)
    progressPercent.value = 100
    
    if (data.code === 200) {
      importResult.value = data.data
      importResult.value.success = true
      ElMessage.success('职业特性导入成功')
      await fetchStatus()
    } else {
      importResult.value = {
        success: false,
        errorMessage: data.message || '导入失败'
      }
      ElMessage.error(data.message || '导入失败')
    }
  } catch (error) {
    clearInterval(progressInterval)
    importResult.value = {
      success: false,
      errorMessage: '网络错误，请稍后重试'
    }
    ElMessage.error('网络错误')
  } finally {
    importing.value = false
    showResult.value = true
  }
}

// 全部导入（管理员）
const importAll = async () => {
  try {
    const response = await fetch('/api/dnd/import/all', {
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${localStorage.getItem('token')}`
      }
    })
    const data = await response.json()
    
    if (data.code === 200) {
      ElMessage.success('后台导入任务已启动')
    } else {
      ElMessage.error(data.message || '启动失败')
    }
  } catch (error) {
    ElMessage.error('网络错误')
  }
}

onMounted(() => {
  fetchStatus()
  // TODO: 检查用户是否为管理员
})
</script>

<style scoped>
.data-manage-view {
  max-width: 900px;
  margin: 0 auto;
  padding: 24px;
  color: #e2e8f0;
}

/* 头部 */
.dm-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #1e293b;
}

.dm-title {
  display: flex;
  align-items: center;
  gap: 12px;
}

.dm-title h1 {
  font-size: 1.4rem;
  font-weight: 600;
  margin: 0;
}

.dm-title p {
  font-size: 0.85rem;
  color: #94a3b8;
  margin: 4px 0 0 0;
}

.dm-close {
  background: transparent;
  border: 1px solid #334155;
  color: #94a3b8;
  width: 36px;
  height: 36px;
  border-radius: 8px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.dm-close:hover {
  background: rgba(239,68,68,0.1);
  border-color: #ef4444;
  color: #ef4444;
}

/* 统计卡片 */
.dm-stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 16px;
  margin-bottom: 24px;
}

.stat-card {
  background: #111827;
  border: 1px solid #1e293b;
  border-radius: 12px;
  padding: 16px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.stat-icon {
  width: 44px;
  height: 44px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.stat-info {
  display: flex;
  flex-direction: column;
}

.stat-value {
  font-size: 1.5rem;
  font-weight: 700;
  color: #f8fafc;
}

.stat-label {
  font-size: 0.8rem;
  color: #64748b;
}

/* 操作区 */
.dm-actions {
  background: #111827;
  border: 1px solid #1e293b;
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 24px;
}

.dm-actions h3 {
  font-size: 1rem;
  font-weight: 600;
  margin: 0 0 16px 0;
  color: #f8fafc;
}

.action-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.action-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 20px;
  background: #1e293b;
  border: 1px solid #334155;
  border-radius: 8px;
  color: #e2e8f0;
  font-size: 0.9rem;
  cursor: pointer;
  transition: all 0.2s;
}

.action-btn:hover:not(:disabled) {
  background: #334155;
  border-color: #475569;
}

.action-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.action-btn-primary {
  background: linear-gradient(135deg, #3b82f6, #8b5cf6);
  border-color: transparent;
}

.action-btn-primary:hover:not(:disabled) {
  opacity: 0.9;
}

.import-disabled {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 16px;
  padding: 12px;
  background: rgba(239,68,68,0.1);
  border: 1px solid rgba(239,68,68,0.3);
  border-radius: 8px;
  color: #ef4444;
  font-size: 0.85rem;
}

/* 进度条 */
.dm-progress {
  background: #111827;
  border: 1px solid #1e293b;
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 24px;
}

.progress-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
}

.progress-title {
  font-weight: 500;
}

.progress-percent {
  color: #3b82f6;
  font-weight: 600;
}

.progress-bar {
  height: 8px;
  background: #1e293b;
  border-radius: 4px;
  overflow: hidden;
  margin-bottom: 12px;
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, #3b82f6, #8b5cf6);
  border-radius: 4px;
  transition: width 0.3s ease;
}

.progress-stats {
  display: flex;
  gap: 24px;
  font-size: 0.85rem;
  color: #64748b;
}

/* 结果 */
.dm-result {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 20px;
  border-radius: 12px;
  margin-bottom: 24px;
}

.dm-result.success {
  background: rgba(16,185,129,0.1);
  border: 1px solid rgba(16,185,129,0.3);
}

.dm-result.error {
  background: rgba(239,68,68,0.1);
  border: 1px solid rgba(239,68,68,0.3);
}

.result-icon {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.dm-result.success .result-icon {
  background: rgba(16,185,129,0.2);
  color: #10b981;
}

.dm-result.error .result-icon {
  background: rgba(239,68,68,0.2);
  color: #ef4444;
}

.result-info {
  flex: 1;
}

.result-info h4 {
  margin: 0 0 4px 0;
  font-size: 1rem;
}

.result-info p {
  margin: 0;
  font-size: 0.85rem;
  color: #94a3b8;
}

.result-close {
  background: transparent;
  border: none;
  color: #64748b;
  cursor: pointer;
  padding: 4px;
}

.result-close:hover {
  color: #e2e8f0;
}
</style>

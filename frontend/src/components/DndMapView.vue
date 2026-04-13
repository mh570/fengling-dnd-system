<template>
  <div class="dnd-map-view" :class="{ collapsed: !isOpen }">
    <!-- 地图工具栏 -->
    <div class="map-toolbar">
      <div class="toolbar-title">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <polygon points="1 6 1 22 8 18 16 22 23 18 23 2 16 6 8 2 1 6"/>
          <line x1="8" y1="2" x2="8" y2="18"/>
          <line x1="16" y1="6" x2="16" y2="22"/>
        </svg>
        <span>地图</span>
      </div>
      <div class="toolbar-actions">
        <!-- 生成地图按钮 -->
        <button class="tool-btn generate" @click="openGenerateDialog" :disabled="isGenerating" title="AI生成地图">
          <svg v-if="!isGenerating" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
          </svg>
          <span v-else class="loading-spinner"></span>
          <span>生成</span>
        </button>
        <!-- 上传地图按钮 -->
        <button class="tool-btn" @click="triggerFileUpload" title="上传地图">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/>
            <polyline points="17 8 12 3 7 8"/>
            <line x1="12" y1="3" x2="12" y2="15"/>
          </svg>
          <span>上传</span>
        </button>
        <input ref="fileInput" type="file" accept="image/*" style="display:none" @change="handleFileUpload" />
        <!-- 切换地图按钮 -->
        <button class="tool-btn" @click="openMapSwitchDialog" title="切换场景">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <rect x="3" y="3" width="7" height="7"/>
            <rect x="14" y="3" width="7" height="7"/>
            <rect x="14" y="14" width="7" height="7"/>
            <rect x="3" y="14" width="7" height="7"/>
          </svg>
          <span>场景</span>
        </button>
      </div>
    </div>

    <!-- 地图画布区域 -->
    <div class="map-canvas-container" ref="canvasContainer">
      <!-- 无地图时的空状态 -->
      <div v-if="!currentMap" class="map-empty">
        <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" opacity="0.4">
          <polygon points="1 6 1 22 8 18 16 22 23 18 23 2 16 6 8 2 1 6"/>
          <line x1="8" y1="2" x2="8" y2="18"/>
          <line x1="16" y1="6" x2="16" y2="22"/>
        </svg>
        <p>还没有地图</p>
        <div class="empty-actions">
          <button class="empty-btn primary" @click="openGenerateDialog">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
            </svg>
            AI生成
          </button>
          <button class="empty-btn" @click="triggerFileUpload">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/>
              <polyline points="17 8 12 3 7 8"/>
              <line x1="12" y1="3" x2="12" y2="15"/>
            </svg>
            上传地图
          </button>
        </div>
      </div>

      <!-- 地图画布 -->
      <div v-else class="map-canvas-wrapper" :style="canvasStyle">
        <img
          :src="currentMap.imageUrl"
          class="map-image"
          @load="onMapLoad"
          draggable="false"
        />
        <!-- 网格覆盖层 -->
        <svg
          v-if="showGrid"
          class="grid-overlay"
          :width="currentMap.width"
          :height="currentMap.height"
        >
          <!-- 垂直网格线 -->
          <line
            v-for="i in gridColumns + 1"
            :key="'v' + i"
            :x1="(i - 1) * gridSize"
            y1="0"
            :x2="(i - 1) * gridSize"
            :y2="currentMap.height"
          />
          <!-- 水平网格线 -->
          <line
            v-for="i in gridRows + 1"
            :key="'h' + i"
            x1="0"
            :y1="(i - 1) * gridSize"
            :x2="currentMap.width"
            :y2="(i - 1) * gridSize"
          />
        </svg>
        <!-- Token层 -->
        <div class="tokens-layer">
          <div
            v-for="token in tokens"
            :key="token.tokenId"
            class="token"
            :class="{ selected: token.tokenId === selectedTokenId, npc: token.isNpc }"
            :style="getTokenStyle(token)"
            @mousedown="startDragToken($event, token)"
            @click.stop="selectToken(token.tokenId)"
            :title="token.name"
          >
            <img v-if="token.imageUrl" :src="token.imageUrl" class="token-image" />
            <div v-else class="token-avatar" :style="{ backgroundColor: token.color }">
              {{ token.name.charAt(0) }}
            </div>
            <!-- HP条 -->
            <div v-if="token.hp && token.maxHp" class="token-hp-bar">
              <div class="token-hp-fill" :style="{ width: (token.hp / token.maxHp * 100) + '%' }"></div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Token工具栏 -->
    <div v-if="currentMap" class="token-toolbar">
      <button class="token-add-btn" @click="openTokenCreateDialog">
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <line x1="12" y1="5" x2="12" y2="19"/>
          <line x1="5" y1="12" x2="19" y2="12"/>
        </svg>
        添加Token
      </button>
      <label class="grid-toggle">
        <input type="checkbox" v-model="showGrid" />
        <span>网格</span>
      </label>
      <select v-model="gridSize" class="grid-size-select" title="网格大小">
        <option :value="50">50px</option>
        <option :value="70">70px</option>
        <option :value="100">100px</option>
      </select>
    </div>

    <!-- 地图切换弹窗 -->
    <el-dialog v-model="mapSwitchDialogVisible" title="切换场景" width="400px">
      <div class="map-list">
        <div
          v-for="map in maps"
          :key="map.mapId"
          class="map-item"
          :class="{ active: map.mapId === currentMap?.mapId }"
          @click="switchMap(map.mapId)"
        >
          <img :src="map.imageUrl" class="map-thumb" />
          <div class="map-info">
            <span class="map-name">{{ map.name }}</span>
            <span class="map-size">{{ map.width }}x{{ map.height }}</span>
          </div>
          <button class="delete-map-btn" @click.stop="confirmDeleteMap(map)" v-if="map.mapId !== currentMap?.mapId">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="3 6 5 6 21 6"/>
              <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
            </svg>
          </button>
        </div>
        <div v-if="maps.length === 0" class="map-list-empty">
          还没有地图
        </div>
      </div>
    </el-dialog>

    <!-- AI生成地图弹窗 -->
    <el-dialog v-model="generateDialogVisible" title="AI生成地图" width="500px">
      <div class="generate-form">
        <div class="form-hint">
          <p>描述你想要的地牢或场景，AI将为你生成一张地图。</p>
          <p class="examples">例如：</p>
          <ul class="example-list">
            <li>有4个房间的地牢，每个房间有宝箱</li>
            <li>城镇广场，周围有旅店和商店</li>
            <li>森林深处的小屋，有河流经过</li>
          </ul>
        </div>
        <el-input
          v-model="generatePrompt"
          type="textarea"
          :rows="4"
          placeholder="描述你想要的地图场景..."
        />
        <div class="generate-actions">
          <el-button @click="generateDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="generateMap" :loading="isGenerating" :disabled="!generatePrompt.trim()">
            开始生成
          </el-button>
        </div>
      </div>
    </el-dialog>

    <!-- 创建Token弹窗 -->
    <el-dialog v-model="tokenDialogVisible" title="添加Token" width="400px">
      <el-form :model="newToken" label-width="80px">
        <el-form-item label="名称">
          <el-input v-model="newToken.name" placeholder="Token名称" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="newToken.isNpc" placeholder="选择类型">
            <el-option :label="'NPC/怪物'" :value="true" />
            <el-option :label="'玩家角色'" :value="false" />
          </el-select>
        </el-form-item>
        <el-form-item label="颜色">
          <el-color-picker v-model="newToken.color" />
        </el-form-item>
        <el-form-item label="大小">
          <el-select v-model="newToken.size" placeholder="Token大小">
            <el-option :label="'小型 (1格)'" :value="1" />
            <el-option :label="'中型 (2格)'" :value="2" />
            <el-option :label="'大型 (3格)'" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="位置">
          <div class="position-inputs">
            <el-input-number v-model="newToken.x" :min="0" :max="gridColumns - 1" label="X" />
            <el-input-number v-model="newToken.y" :min="0" :max="gridRows - 1" label="Y" />
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="tokenDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="createToken" :disabled="!newToken.name">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useDndStore, type DndMap, type DndToken } from '@/stores/dnd'
import { dndApi } from '@/api'
import request from '@/utils/request'

const props = defineProps<{
  isOpen: boolean
}>()

const dndStore = useDndStore()

// ==================== 状态 ====================
const canvasContainer = ref<HTMLDivElement>()
const fileInput = ref<HTMLInputElement>()
const currentMap = computed(() => dndStore.currentMap)
const maps = computed(() => dndStore.maps)
const tokens = computed(() => dndStore.currentMapTokens)
const selectedTokenId = computed(() => dndStore.selectedTokenId)
const isGenerating = computed(() => dndStore.isGenerating)

const showGrid = ref(true)
const gridSize = ref(70) // 默认70px网格
const gridColumns = computed(() => currentMap.value ? Math.floor(currentMap.value.width / gridSize.value) : 0)
const gridRows = computed(() => currentMap.value ? Math.floor(currentMap.value.height / gridSize.value) : 0)

const canvasStyle = computed(() => ({
  width: currentMap.value ? `${currentMap.value.width}px` : '100%',
  height: currentMap.value ? `${currentMap.value.height}px` : '400px'
}))

// ==================== 弹窗状态 ====================
const mapSwitchDialogVisible = ref(false)
const generateDialogVisible = ref(false)
const tokenDialogVisible = ref(false)
const generatePrompt = ref('')

const newToken = ref({
  name: '',
  isNpc: true,
  color: '#a78bfa',
  size: 1,
  x: 0,
  y: 0
})

// ==================== Token拖拽 ====================
let isDragging = false
let draggedToken: DndToken | null = null
let dragOffset = { x: 0, y: 0 }

function getTokenStyle(token: DndToken) {
  const size = token.size * gridSize.value
  return {
    left: `${token.x * gridSize.value}px`,
    top: `${token.y * gridSize.value}px`,
    width: `${size}px`,
    height: `${size}px`,
    borderColor: token.color
  }
}

function startDragToken(e: MouseEvent, token: DndToken) {
  isDragging = true
  draggedToken = token
  const rect = (e.target as HTMLElement).closest('.token')?.getBoundingClientRect()
  if (rect) {
    dragOffset.x = e.clientX - rect.left
    dragOffset.y = e.clientY - rect.top
  }
  document.addEventListener('mousemove', onDragToken)
  document.addEventListener('mouseup', stopDragToken)
}

function onDragToken(e: MouseEvent) {
  if (!isDragging || !draggedToken || !canvasContainer.value) return

  const containerRect = canvasContainer.value.getBoundingClientRect()
  const x = e.clientX - containerRect.left - dragOffset.x
  const y = e.clientY - containerRect.top - dragOffset.y

  // 转换为网格坐标
  const gridX = Math.floor(x / gridSize.value)
  const gridY = Math.floor(y / gridSize.value)

  // 边界检查
  const maxX = gridColumns.value - draggedToken.size
  const maxY = gridRows.value - draggedToken.size
  const newX = Math.max(0, Math.min(gridX, maxX))
  const newY = Math.max(0, Math.min(gridY, maxY))

  // 更新位置
  const el = document.querySelector(`.token[data-id="${draggedToken.tokenId}"]`) as HTMLElement
  if (el) {
    el.style.left = `${newX * gridSize.value}px`
    el.style.top = `${newY * gridSize.value}px`
  }

  // 存储临时位置
  draggedToken.x = newX
  draggedToken.y = newY
}

function stopDragToken() {
  if (draggedToken) {
    dndStore.moveToken(draggedToken.tokenId, draggedToken.x, draggedToken.y)
  }
  isDragging = false
  draggedToken = null
  document.removeEventListener('mousemove', onDragToken)
  document.removeEventListener('mouseup', stopDragToken)
}

// ==================== 文件上传 ====================
function triggerFileUpload() {
  fileInput.value?.click()
}

async function handleFileUpload(e: Event) {
  const file = (e.target as HTMLInputElement).files?.[0]
  if (!file || !currentMap.value) return

  const formData = new FormData()
  formData.append('file', file)

  try {
    ElMessage.info('上传中...')
    const res = await request.post('/dnd/maps/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })

    if (res.data.code === 200) {
      ElMessage.success('地图上传成功')
      if (currentMap.value) {
        await dndStore.loadMaps(currentMap.value.sessionId)
      }
    }
  } catch (err: any) {
    ElMessage.error('上传失败: ' + (err.message || '未知错误'))
  }

  // 清空input
  if (fileInput.value) fileInput.value.value = ''
}

// ==================== 地图切换 ====================
function openMapSwitchDialog() {
  mapSwitchDialogVisible.value = true
}

async function switchMap(mapId: string) {
  await dndStore.setActiveMap(mapId)
  mapSwitchDialogVisible.value = false
  ElMessage.success('场景切换成功')
}

async function confirmDeleteMap(map: DndMap) {
  await ElMessageBox.confirm(`确定要删除地图"${map.name}"吗？`, '删除确认', { type: 'warning' })
  await dndStore.deleteMap(map.mapId)
  ElMessage.success('地图已删除')
}

// ==================== AI生成地图 ====================
function openGenerateDialog() {
  generatePrompt.value = ''
  generateDialogVisible.value = true
}

async function generateMap() {
  if (!generatePrompt.value.trim() || !dndStore.currentSessionId) return

  try {
    const map = await dndStore.generateMap(dndStore.currentSessionId, generatePrompt.value)
    if (map) {
      generateDialogVisible.value = false
      ElMessage.success('地图生成成功')
    }
  } catch (err: any) {
    ElMessage.error('生成失败: ' + (err.message || '未知错误'))
  }
}

// ==================== Token管理 ====================
function openTokenCreateDialog() {
  newToken.value = {
    name: '',
    isNpc: true,
    color: '#a78bfa',
    size: 1,
    x: 0,
    y: 0
  }
  tokenDialogVisible.value = true
}

async function createToken() {
  if (!currentMap.value || !newToken.value.name) return

  try {
    await dndStore.createToken({
      mapId: currentMap.value.mapId,
      name: newToken.value.name,
      isNpc: newToken.value.isNpc,
      color: newToken.value.color,
      size: newToken.value.size,
      x: newToken.value.x,
      y: newToken.value.y,
      visible: true
    })
    tokenDialogVisible.value = false
    ElMessage.success('Token添加成功')
  } catch (err: any) {
    ElMessage.error('添加失败: ' + (err.message || '未知错误'))
  }
}

function selectToken(tokenId: string) {
  dndStore.selectToken(tokenId === selectedTokenId.value ? null : tokenId)
}

function onMapLoad() {
  // 地图加载完成
}

// ==================== 生命周期 ====================
onUnmounted(() => {
  document.removeEventListener('mousemove', onDragToken)
  document.removeEventListener('mouseup', stopDragToken)
})
</script>

<style scoped>
.dnd-map-view {
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 100%;
  background: var(--panel-bg);
  transition: all 0.3s ease;
  overflow: hidden;
}

.dnd-map-view.collapsed {
  height: 0;
}

/* 工具栏 */
.map-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  border-bottom: 1px solid var(--border-color);
  background: var(--panel-bg);
  flex-shrink: 0;
}

.toolbar-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: #a78bfa;
}

.toolbar-actions {
  display: flex;
  gap: 6px;
}

.tool-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 5px 10px;
  border-radius: 6px;
  border: 1px solid var(--border-color);
  background: var(--hover-bg);
  color: var(--text-secondary);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.15s;
}

.tool-btn:hover {
  border-color: rgba(167, 139, 250, 0.4);
  color: var(--text-primary);
}

.tool-btn.generate {
  background: rgba(167, 139, 250, 0.1);
  border-color: rgba(167, 139, 250, 0.3);
  color: #a78bfa;
}

.tool-btn.generate:hover {
  background: rgba(167, 139, 250, 0.2);
}

.loading-spinner {
  width: 12px;
  height: 12px;
  border: 2px solid rgba(167, 139, 250, 0.3);
  border-top-color: #a78bfa;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* 地图画布区域 */
.map-canvas-container {
  flex: 1;
  overflow: auto;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-secondary);
  padding: 12px;
}

.map-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: var(--text-muted);
}

.map-empty p {
  font-size: 14px;
  margin: 0;
}

.empty-actions {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}

.empty-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border-radius: 8px;
  border: 1px solid var(--border-color);
  background: var(--panel-bg);
  color: var(--text-secondary);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.15s;
}

.empty-btn:hover {
  border-color: rgba(167, 139, 250, 0.4);
  color: var(--text-primary);
}

.empty-btn.primary {
  background: rgba(167, 139, 250, 0.15);
  border-color: rgba(167, 139, 250, 0.3);
  color: #a78bfa;
}

.empty-btn.primary:hover {
  background: rgba(167, 139, 250, 0.25);
}

/* 地图画布 */
.map-canvas-wrapper {
  position: relative;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.3);
}

.map-image {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.grid-overlay {
  position: absolute;
  top: 0;
  left: 0;
  pointer-events: none;
}

.grid-overlay line {
  stroke: rgba(255, 255, 255, 0.3);
  stroke-width: 1;
}

/* Token层 */
.tokens-layer {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
}

.token {
  position: absolute;
  border-radius: 50%;
  border: 3px solid;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: move;
  pointer-events: auto;
  transition: box-shadow 0.15s;
  overflow: hidden;
  background: rgba(0, 0, 0, 0.5);
}

.token:hover {
  box-shadow: 0 0 0 3px rgba(167, 139, 250, 0.5);
}

.token.selected {
  box-shadow: 0 0 0 4px rgba(167, 139, 250, 0.8);
}

.token-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.token-avatar {
  width: 60%;
  height: 60%;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: 700;
  color: white;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.5);
}

.token-hp-bar {
  position: absolute;
  bottom: -4px;
  left: 10%;
  width: 80%;
  height: 4px;
  background: rgba(0, 0, 0, 0.5);
  border-radius: 2px;
  overflow: hidden;
}

.token-hp-fill {
  height: 100%;
  background: #34d399;
  transition: width 0.3s;
}

/* Token工具栏 */
.token-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border-top: 1px solid var(--border-color);
  background: var(--panel-bg);
  flex-shrink: 0;
}

.token-add-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 5px 10px;
  border-radius: 6px;
  border: 1px solid rgba(52, 211, 153, 0.3);
  background: rgba(52, 211, 153, 0.1);
  color: #34d399;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.15s;
}

.token-add-btn:hover {
  background: rgba(52, 211, 153, 0.2);
}

.grid-toggle {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--text-secondary);
  cursor: pointer;
}

.grid-toggle input {
  cursor: pointer;
}

.grid-size-select {
  padding: 4px 8px;
  border-radius: 4px;
  border: 1px solid var(--border-color);
  background: var(--hover-bg);
  color: var(--text-primary);
  font-size: 12px;
  cursor: pointer;
}

/* 地图列表弹窗 */
.map-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 400px;
  overflow-y: auto;
}

.map-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px;
  border-radius: 8px;
  border: 1px solid var(--border-color);
  cursor: pointer;
  transition: all 0.15s;
}

.map-item:hover {
  background: var(--hover-bg);
}

.map-item.active {
  border-color: rgba(167, 139, 250, 0.5);
  background: rgba(167, 139, 250, 0.1);
}

.map-thumb {
  width: 60px;
  height: 40px;
  object-fit: cover;
  border-radius: 4px;
}

.map-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.map-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
}

.map-size {
  font-size: 11px;
  color: var(--text-tertiary);
}

.delete-map-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 6px;
  border: none;
  background: rgba(239, 68, 68, 0.1);
  color: #ef4444;
  cursor: pointer;
  transition: all 0.15s;
}

.delete-map-btn:hover {
  background: rgba(239, 68, 68, 0.2);
}

.map-list-empty {
  text-align: center;
  padding: 32px;
  color: var(--text-muted);
  font-size: 13px;
}

/* 生成地图表单 */
.generate-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.form-hint {
  padding: 12px;
  background: var(--hover-bg);
  border-radius: 8px;
  font-size: 13px;
  color: var(--text-secondary);
}

.form-hint p {
  margin: 0 0 8px;
}

.form-hint .examples {
  font-weight: 500;
  margin-bottom: 4px;
}

.example-list {
  margin: 0;
  padding-left: 20px;
  font-size: 12px;
  color: var(--text-tertiary);
}

.example-list li {
  margin-bottom: 2px;
}

.generate-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

/* 创建Token表单 */
.position-inputs {
  display: flex;
  gap: 8px;
}
</style>

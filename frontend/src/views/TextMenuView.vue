<template>
  <div class="textmenu-view">
    <!-- 顶部标题栏 -->
    <div class="page-header">
      <h2>文本菜单</h2>
      <button class="add-btn" @click="openCreateDialog">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>
        </svg>
        新建文本
      </button>
    </div>

    <!-- 文本列表 -->
    <div class="menu-list" v-if="menus.length > 0">
      <div v-for="menu in menus" :key="menu.id" class="menu-item">
        <div class="menu-header" @click="selectedMenu = selectedMenu === menu.id ? null : menu.id">
          <div class="menu-info">
            <span class="menu-title">{{ menu.title }}</span>
            <span class="menu-category" v-if="menu.category">[{{ menu.category }}]</span>
          </div>
          <div class="menu-actions">
            <button class="action-btn" @click.stop="editMenu(menu)" title="编辑">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/>
                <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
              </svg>
            </button>
            <button class="action-btn delete" @click.stop="deleteMenu(menu.id)" title="删除">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
              </svg>
            </button>
          </div>
        </div>
        <!-- 展开的内容 -->
        <div v-if="selectedMenu === menu.id" class="menu-content">
          <pre>{{ menu.content || '（无内容）' }}</pre>
        </div>
      </div>
    </div>
    <div v-else class="empty-state">
      <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="#64748b" stroke-width="1.5">
        <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/>
        <polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/>
      </svg>
      <p>还没有文本菜单，点击上方按钮创建</p>
    </div>

    <!-- 创建/编辑弹窗 -->
    <div class="dialog-overlay" v-if="dialogVisible" @click.self="dialogVisible = false">
      <div class="dialog">
        <div class="dialog-header">{{ isEdit ? '编辑文本' : '新建文本' }}</div>
        <div class="dialog-body">
          <div class="form-item">
            <label>标题</label>
            <input v-model="form.title" placeholder="输入标题" />
          </div>
          <div class="form-item">
            <label>分类（可选）</label>
            <input v-model="form.category" placeholder="如：任务、NPC、地点" />
          </div>
          <div class="form-item">
            <label>内容</label>
            <textarea v-model="form.content" rows="10" placeholder="输入文本内容..."></textarea>
          </div>
          <div class="form-item">
            <label>排序</label>
            <input type="number" v-model.number="form.sortOrder" min="0" />
          </div>
        </div>
        <div class="dialog-footer">
          <button class="btn-cancel" @click="dialogVisible = false">取消</button>
          <button class="btn-confirm" @click="saveMenu" :disabled="!form.title">保存</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

interface TextMenu {
  id: number
  title: string
  content?: string
  category?: string
  sortOrder?: number
}

const menus = ref<TextMenu[]>([])
const selectedMenu = ref<number | null>(null)
const dialogVisible = ref(false)
const isEdit = ref(false)
const form = ref({
  id: 0,
  title: '',
  content: '',
  category: '',
  sortOrder: 0
})

onMounted(loadMenus)

async function loadMenus() {
  try {
    const res = await request.get('/text-menu')
    if (res.data.code === 200) {
      menus.value = res.data.data || []
    }
  } catch (e) { console.warn('加载失败', e) }
}

function openCreateDialog() {
  isEdit.value = false
  form.value = { id: 0, title: '', content: '', category: '', sortOrder: menus.value.length }
  dialogVisible.value = true
}

function editMenu(menu: TextMenu) {
  isEdit.value = true
  form.value = { ...menu }
  dialogVisible.value = true
}

async function saveMenu() {
  try {
    if (isEdit.value) {
      await request.put(`/text-menu/${form.value.id}`, form.value)
      ElMessage.success('更新成功')
    } else {
      await request.post('/text-menu', form.value)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    await loadMenus()
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || '保存失败')
  }
}

async function deleteMenu(id: number) {
  try {
    await ElMessageBox.confirm('确定要删除这个文本吗？', '确认删除', { type: 'warning' })
    await request.delete(`/text-menu/${id}`)
    ElMessage.success('删除成功')
    await loadMenus()
  } catch (e: any) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}
</script>

<style scoped>
.textmenu-view {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.page-header h2 {
  font-size: 20px;
  font-weight: 600;
  color: var(--text-primary);
}

.add-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  background: var(--accent);
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;
}

.add-btn:hover {
  opacity: 0.9;
  transform: translateY(-1px);
}

.menu-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.menu-item {
  background: var(--bg-secondary);
  border: 1px solid var(--border-primary);
  border-radius: 12px;
  overflow: hidden;
}

.menu-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  cursor: pointer;
  transition: background 0.2s;
}

.menu-header:hover {
  background: var(--bg-tertiary);
}

.menu-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.menu-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
}

.menu-category {
  font-size: 12px;
  color: var(--text-muted);
}

.menu-actions {
  display: flex;
  gap: 8px;
}

.action-btn {
  padding: 6px;
  background: transparent;
  border: 1px solid var(--border-secondary);
  border-radius: 6px;
  cursor: pointer;
  color: var(--text-secondary);
  transition: all 0.2s;
}

.action-btn:hover {
  background: var(--bg-primary);
  color: var(--accent);
}

.action-btn.delete:hover {
  color: #ef4444;
}

.menu-content {
  padding: 0 16px 16px;
  border-top: 1px solid var(--border-secondary);
}

.menu-content pre {
  margin: 12px 0 0;
  padding: 12px;
  background: var(--bg-primary);
  border-radius: 8px;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-wrap: break-word;
  color: var(--text-secondary);
  max-height: 300px;
  overflow-y: auto;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  color: var(--text-muted);
}

.empty-state svg {
  margin-bottom: 16px;
}

.empty-state p {
  font-size: 14px;
}

/* 弹窗样式 */
.dialog-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.dialog {
  background: var(--bg-secondary);
  border: 1px solid var(--border-primary);
  border-radius: 16px;
  width: 500px;
  max-height: 80vh;
  overflow-y: auto;
}

.dialog-header {
  padding: 20px 24px;
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
  border-bottom: 1px solid var(--border-primary);
}

.dialog-body {
  padding: 24px;
}

.form-item {
  margin-bottom: 16px;
}

.form-item label {
  display: block;
  font-size: 13px;
  font-weight: 500;
  color: var(--text-secondary);
  margin-bottom: 6px;
}

.form-item input,
.form-item textarea {
  width: 100%;
  padding: 10px 12px;
  background: var(--bg-primary);
  border: 1px solid var(--border-primary);
  border-radius: 8px;
  color: var(--text-primary);
  font-size: 14px;
}

.form-item input:focus,
.form-item textarea:focus {
  outline: none;
  border-color: var(--accent);
}

.form-item textarea {
  resize: vertical;
  font-family: inherit;
}

.dialog-footer {
  padding: 16px 24px;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  border-top: 1px solid var(--border-primary);
}

.btn-cancel {
  padding: 10px 20px;
  background: transparent;
  border: 1px solid var(--border-primary);
  border-radius: 8px;
  color: var(--text-secondary);
  cursor: pointer;
  font-size: 14px;
}

.btn-cancel:hover {
  background: var(--bg-primary);
}

.btn-confirm {
  padding: 10px 20px;
  background: var(--accent);
  border: none;
  border-radius: 8px;
  color: white;
  cursor: pointer;
  font-size: 14px;
}

.btn-confirm:hover {
  opacity: 0.9;
}

.btn-confirm:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
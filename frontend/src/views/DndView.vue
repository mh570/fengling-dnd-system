<template>
  <div class="dnd-hall">
    <!-- 背景装饰 -->
    <div class="hall-bg">
      <div class="hall-particles"></div>
    </div>

    <!-- 顶部 -->
    <div class="hall-header">
      <div class="hall-logo">
        <svg width="36" height="36" viewBox="0 0 24 24" fill="none" stroke="#a78bfa" stroke-width="1.5">
          <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
        </svg>
        <div>
          <h1>DND 龙与地下城</h1>
          <p>选择你的冒险，开始旅程</p>
        </div>
      </div>
      <div class="hall-actions">
        <button class="hall-btn hall-btn-data" @click="$router.push('/dnd/data-manage')">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/>
            <polyline points="7 10 12 15 17 10"/>
            <line x1="12" y1="15" x2="12" y2="3"/>
          </svg>
          <span>数据管理</span>
        </button>
        <button class="hall-btn hall-btn-characters" @click="$router.push('/dnd/characters')">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/>
            <circle cx="9" cy="7" r="4"/>
            <path d="M23 21v-2a4 4 0 0 0-3-3.87"/>
            <path d="M16 3.13a4 4 0 0 1 0 7.75"/>
          </svg>
          <span>角色管理</span>
        </button>
        <button class="hall-btn hall-btn-create" @click="openCreateSession">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <line x1="12" y1="5" x2="12" y2="19"/>
            <line x1="5" y1="12" x2="19" y2="12"/>
          </svg>
          <span>新冒险</span>
        </button>
      </div>
    </div>

    <!-- 冒险列表 -->
    <div class="hall-content">
      <div v-if="sessions.length === 0" class="hall-empty">
        <div class="empty-icon">
          <svg width="56" height="56" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1" opacity="0.4">
            <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
          </svg>
        </div>
        <h3>还没有冒险记录</h3>
        <p>点击"新冒险"开始你的第一个 DND 跑团故事</p>
        <button class="start-first-btn" @click="openCreateSession">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"/>
          </svg>
          开始第一次冒险
        </button>
      </div>

      <div v-else class="session-grid">
        <div
          v-for="s in sessions"
          :key="s.sessionId"
          class="session-card"
          :class="s.status.toLowerCase()"
          @click="enterAdventure(s.sessionId)"
        >
          <div class="card-banner" :class="s.status.toLowerCase()">
            <div class="banner-icon">
              <svg v-if="s.status === 'ACTIVE'" width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
              </svg>
              <svg v-else-if="s.status === 'PAUSED'" width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                <circle cx="12" cy="12" r="10"/>
                <polyline points="12 6 12 12 16 14"/>
              </svg>
              <svg v-else width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                <rect x="3" y="11" width="18" height="11" rx="2" ry="2"/>
                <path d="M7 11V7a5 5 0 0 1 10 0v4"/>
              </svg>
            </div>
          </div>
          <div class="card-body">
            <div class="card-header">
              <h3 class="card-title">{{ s.title }}</h3>
              <span class="card-status" :class="s.status.toLowerCase()">{{ statusLabel(s.status) }}</span>
            </div>
            <p v-if="s.worldSetting" class="card-desc">{{ s.worldSetting }}</p>
            <div class="card-footer">
              <span class="card-dm" v-if="getDmName(s.dmCharacterId)">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
                </svg>
                DM: {{ getDmName(s.dmCharacterId) }}
              </span>
              <div class="card-actions">
                <button class="card-delete-btn" @click.stop="confirmDeleteSession(s)">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
                  </svg>
                </button>
                <button class="card-enter-btn" @click.stop="enterAdventure(s.sessionId)">
                  进入冒险
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <line x1="5" y1="12" x2="19" y2="12"/>
                    <polyline points="12 5 19 12 12 19"/>
                  </svg>
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 创建冒险弹窗 -->
    <el-dialog v-model="sessionDialogVisible" title="创建新冒险" width="520px" :close-on-click-modal="false" class="dnd-dialog">
      <el-form :model="newSession" label-width="80px">
        <el-form-item label="冒险标题">
          <el-input v-model="newSession.title" placeholder="例如：迷雾森林的低语" />
        </el-form-item>
        <el-form-item label="DM 角色">
          <el-select v-model="newSession.dmCharacterId" placeholder="选择 DM" style="width:100%">
            <el-option v-for="c in dmCharacters" :key="c.characterId" :label="c.name" :value="c.characterId" />
          </el-select>
          <div v-if="dmCharacters.length === 0" style="color:#f59e0b;font-size:12px;margin-top:4px">
            请先在角色管理中创建至少一个 DM 角色
            <a href="#" @click.prevent="$router.push('/dnd/characters')" style="color:#a78bfa;margin-left:4px">前往创建</a>
          </div>
        </el-form-item>
        <el-form-item label="主角角色">
          <el-select v-model="newSession.playerCharacterId" placeholder="选择你的角色" style="width:100%">
            <el-option v-for="c in playerChars" :key="c.characterId" :label="c.name + ' (' + c.characterClass + ' Lv.' + c.level + ')'" :value="c.characterId" />
          </el-select>
          <div v-if="playerChars.length === 0" style="color:#f59e0b;font-size:12px;margin-top:4px">
            请先在角色管理中创建至少一个主角角色
            <a href="#" @click.prevent="$router.push('/dnd/characters')" style="color:#a78bfa;margin-left:4px">前往创建</a>
          </div>
        </el-form-item>
        <el-form-item label="世界观设定">
          <el-input v-model="newSession.worldSetting" type="textarea" :rows="3" placeholder="描述你的世界背景、时代设定等..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="sessionDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="createSession" :disabled="!newSession.title || !newSession.dmCharacterId || !newSession.playerCharacterId">开始冒险</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

interface DndSession {
  sessionId: string
  title: string
  dmCharacterId: string
  playerCharacterId?: string
  worldSetting?: string
  status: string
}

interface DndCharacter {
  characterId: string
  type: string  // 角色类型：DM/PLAYER/PARTNER
  name: string
  characterClass?: string
  level?: number
}

const router = useRouter()

const sessions = ref<DndSession[]>([])
const characters = ref<DndCharacter[]>([])

const sessionDialogVisible = ref(false)
const newSession = ref({ title: '', dmCharacterId: '', playerCharacterId: '', worldSetting: '' })

const dmCharacters = computed(() => characters.value.filter(c => c.roleType === 'DM' || c.characterType === 'DM'))
const playerChars = computed(() => characters.value.filter(c => c.roleType === 'PLAYER' || c.roleType === 'PARTNER' || c.characterType === 'PLAYER' || c.characterType === 'PARTNER'))

function statusLabel(status: string): string {
  const map: Record<string, string> = { ACTIVE: '进行中', PAUSED: '已暂停', ENDED: '已结束' }
  return map[status] || status
}

function getDmName(dmCharacterId: string): string {
  const c = characters.value.find(ch => ch.characterId === dmCharacterId)
  return c?.name || ''
}

function enterAdventure(sessionId: string) {
  console.log('Entering adventure with sessionId:', sessionId)
  router.push(`/dnd/adventure/${sessionId}`)
}

function openCreateSession() {
  newSession.value = { title: '', dmCharacterId: '', playerCharacterId: '', worldSetting: '' }
  sessionDialogVisible.value = true
}

async function loadSessions() {
  try {
    const res = await request.get('/dnd/sessions')
    if (res.data.code === 200) sessions.value = res.data.data || []
  } catch (e) { console.warn('加载冒险列表失败', e) }
}

async function loadCharacters() {
  try {
    const res = await request.get('/ai-characters')
    if (res.data.code === 200) characters.value = res.data.data || []
  } catch (e) { console.warn('加载角色列表失败', e) }
}

async function createSession() {
  try {
    const res = await request.post('/dnd/sessions', newSession.value)
    if (res.data.code === 200) {
      ElMessage.success('冒险创建成功')
      sessionDialogVisible.value = false
      await loadSessions()
      const s = res.data.data
      if (s?.sessionId) {
        console.log('===== createSession =====')
        console.log('newSession:', newSession.value)
        console.log('characters.value:', characters.value)
        
        // 获取选中的 DM 和主角完整对象，传递给冒险页面
        const dmChar = characters.value.find(c => c.characterId === newSession.value.dmCharacterId)
        const playerChar = characters.value.find(c => c.characterId === newSession.value.playerCharacterId)
        
        console.log('dmChar:', dmChar)
        console.log('playerChar:', playerChar)
        
        const pendingData = {
          title: newSession.value.title,
          worldSetting: newSession.value.worldSetting,
          dmCharacter: dmChar || null,
          protagonist: playerChar || null
        }
        console.log('pendingData:', pendingData)
        
        // 使用 sessionStorage 传递数据（比 history.state 更可靠）
        sessionStorage.setItem('pendingAdventure', JSON.stringify(pendingData))
        console.log('sessionStorage已保存')
        
        router.push(`/dnd/adventure/${s.sessionId}`)
      }
    }
  } catch (e: any) { ElMessage.error('创建失败: ' + (e.message || '未知错误')) }
}

async function confirmDeleteSession(session: DndSession) {
  await ElMessageBox.confirm(`确定要删除冒险「${session.title}」吗？此操作不可恢复。`, '删除确认', {
    confirmButtonText: '删除',
    cancelButtonText: '取消',
    type: 'warning'
  })
  try {
    await request.delete(`/dnd/sessions/${session.sessionId}`)
    ElMessage.success('删除成功')
    loadSessions()
  } catch (e: any) { ElMessage.error('删除失败') }
}

onMounted(async () => {
  await Promise.all([loadSessions(), loadCharacters()])
})
</script>

<style scoped>
.dnd-hall {
  height: 100%;
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
  background: var(--chat-bg);
}

/* 背景 */
.hall-bg {
  position: absolute;
  inset: 0;
  pointer-events: none;
  z-index: 0;
}
.hall-particles {
  position: absolute;
  inset: 0;
  background: radial-gradient(ellipse at 20% 20%, rgba(167, 139, 250, 0.06) 0%, transparent 60%),
              radial-gradient(ellipse at 80% 80%, rgba(99, 102, 241, 0.04) 0%, transparent 60%);
}

/* 顶部 */
.hall-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24px 32px 16px;
  position: relative;
  z-index: 1;
  flex-shrink: 0;
}
.hall-logo {
  display: flex;
  align-items: center;
  gap: 16px;
}
.hall-logo h1 {
  font-size: 20px;
  font-weight: 700;
  color: #a78bfa;
  margin: 0;
  line-height: 1.3;
}
.hall-logo p {
  font-size: 13px;
  color: var(--text-tertiary);
  margin: 2px 0 0;
}

.hall-actions {
  display: flex;
  gap: 8px;
}
.hall-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border-radius: 10px;
  border: 1px solid var(--border-color);
  background: var(--panel-bg);
  color: var(--text-secondary);
  cursor: pointer;
  font-size: 13px;
  font-weight: 500;
  transition: all 0.2s;
}
.hall-btn:hover {
  border-color: rgba(167, 139, 250, 0.4);
  color: var(--text-primary);
  background: var(--hover-bg);
}
.hall-btn-create {
  background: rgba(167, 139, 250, 0.15);
  border-color: rgba(167, 139, 250, 0.3);
  color: #a78bfa;
}
.hall-btn-create:hover {
  background: rgba(167, 139, 250, 0.25);
  border-color: rgba(167, 139, 250, 0.5);
  color: #a78bfa;
}
.hall-btn-data {
  background: rgba(245, 158, 11, 0.15);
  border-color: rgba(245, 158, 11, 0.3);
  color: #f59e0b;
}
.hall-btn-data:hover {
  background: rgba(245, 158, 11, 0.25);
  border-color: rgba(245, 158, 11, 0.5);
  color: #f59e0b;
}

/* 内容 */
.hall-content {
  flex: 1;
  overflow-y: auto;
  padding: 0 32px 32px;
  position: relative;
  z-index: 1;
}

/* 空状态 */
.hall-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  text-align: center;
}
.empty-icon { margin-bottom: 16px; }
.hall-empty h3 {
  font-size: 16px;
  color: var(--text-primary);
  margin: 0 0 6px;
}
.hall-empty p {
  font-size: 13px;
  color: var(--text-tertiary);
  margin: 0 0 20px;
}
.start-first-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 24px;
  border-radius: 12px;
  background: linear-gradient(135deg, #7c3aed, #a78bfa);
  border: none;
  color: white;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}
.start-first-btn:hover { opacity: 0.85; transform: translateY(-1px); }

/* 卡片网格 */
.session-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 16px;
}

.session-card {
  border-radius: 14px;
  overflow: hidden;
  background: var(--panel-bg);
  border: 1px solid var(--border-color);
  cursor: pointer;
  transition: all 0.25s;
}
.session-card:hover {
  border-color: rgba(167, 139, 250, 0.4);
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
}

.card-banner {
  height: 80px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
}
.card-banner.active {
  background: linear-gradient(135deg, rgba(167, 139, 250, 0.2), rgba(99, 102, 241, 0.15));
}
.card-banner.paused {
  background: linear-gradient(135deg, rgba(245, 158, 11, 0.15), rgba(234, 88, 12, 0.1));
}
.card-banner.ended {
  background: linear-gradient(135deg, rgba(100, 116, 139, 0.15), rgba(71, 85, 105, 0.1));
}
.banner-icon { opacity: 0.6; }
.card-banner.active .banner-icon { color: #a78bfa; }
.card-banner.paused .banner-icon { color: #f59e0b; }
.card-banner.ended .banner-icon { color: #64748b; }

.card-body {
  padding: 14px 18px 16px;
}
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}
.card-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}
.card-status {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 6px;
  font-weight: 500;
  flex-shrink: 0;
  margin-left: 8px;
}
.card-status.active { background: rgba(52, 211, 153, 0.12); color: #34d399; }
.card-status.paused { background: rgba(245, 158, 11, 0.12); color: #f59e0b; }
.card-status.ended { background: rgba(100, 116, 139, 0.12); color: #64748b; }

.card-desc {
  font-size: 13px;
  color: var(--text-tertiary);
  margin: 0 0 12px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  line-height: 1.6;
}

.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.card-dm {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--text-tertiary);
}
.card-dm svg { color: #a78bfa; opacity: 0.6; }

.card-enter-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 5px 12px;
  border-radius: 8px;
  background: rgba(167, 139, 250, 0.1);
  border: 1px solid rgba(167, 139, 250, 0.2);
  color: #a78bfa;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}
.card-enter-btn:hover {
  background: rgba(167, 139, 250, 0.2);
  border-color: rgba(167, 139, 250, 0.4);
}

.card-actions {
  display: flex;
  gap: 4px;
}
.card-delete-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 6px;
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid rgba(239, 68, 68, 0.2);
  color: #ef4444;
  cursor: pointer;
  transition: all 0.2s;
}
.card-delete-btn:hover {
  background: rgba(239, 68, 68, 0.2);
  border-color: rgba(239, 68, 68, 0.4);
}

/* 滚动条 */
.hall-content::-webkit-scrollbar { width: 4px; }
.hall-content::-webkit-scrollbar-track { background: transparent; }
.hall-content::-webkit-scrollbar-thumb { background: var(--border-light); border-radius: 2px; }

/* 响应式 */
@media (max-width: 768px) {
  .hall-header { flex-direction: column; align-items: flex-start; gap: 12px; padding: 16px 16px 12px; }
  .hall-content { padding: 0 16px 16px; }
  .session-grid { grid-template-columns: 1fr; }
}
</style>

<template>
  <div class="sqlyog-view">
    <!-- 连接面板 (SQLyog 风格) -->
    <div class="connect-panel" v-if="!connected">
      <div class="connect-header">
        <div class="connect-logo">
          <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <ellipse cx="12" cy="5" rx="9" ry="3"/>
            <path d="M3 5v14c0 1.66 4.03 3 9 3s9-1.34 9-3V5"/>
            <path d="M3 12c0 1.66 4.03 3 9 3s9-1.34 9-3"/>
          </svg>
        </div>
        <h2>MySQL 数据库连接</h2>
        <p class="connect-subtitle">配置数据库连接信息</p>
      </div>

      <div class="connect-form">
        <div class="form-section">
          <div class="section-title">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <rect x="2" y="3" width="20" height="14" rx="2"/><line x1="8" y1="21" x2="16" y2="21"/><line x1="12" y1="17" x2="12" y2="21"/>
            </svg>
            连接信息
          </div>
          <div class="form-grid">
            <div class="form-item">
              <label>MySQL 主机地址</label>
              <input v-model="connForm.host" placeholder="localhost 或 IP 地址" />
            </div>
            <div class="form-item">
              <label>端口</label>
              <input v-model.number="connForm.port" type="number" placeholder="3306" />
            </div>
            <div class="form-item">
              <label>用户名</label>
              <input v-model="connForm.username" placeholder="root" />
            </div>
            <div class="form-item">
              <label>密码</label>
              <div class="password-input">
                <input v-model="connForm.password" :type="showPassword ? 'text' : 'password'" placeholder="数据库密码" />
                <button class="pwd-toggle" @click="showPassword = !showPassword" type="button">
                  <svg v-if="!showPassword" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
                  <svg v-else width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/><line x1="1" y1="1" x2="23" y2="23"/></svg>
                </button>
              </div>
            </div>
          </div>
        </div>

        <div class="form-section">
          <div class="section-title">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <ellipse cx="12" cy="5" rx="9" ry="3"/><path d="M21 12c0 1.66-4 3-9 3s-9-1.34-9-3"/><path d="M3 5v14c0 1.66 4 3 9 3s9-1.34 9-3V5"/>
            </svg>
            默认数据库（可选）
          </div>
          <div class="form-item full-width">
            <input v-model="connForm.database" placeholder="输入默认数据库名称，留空可在连接后选择" />
          </div>
        </div>

        <div class="form-actions">
          <label class="remember-check">
            <input type="checkbox" v-model="rememberPassword" />
            <span class="checkmark"></span>
            <span>记住密码</span>
          </label>
          <div class="btn-group">
            <button class="btn btn-secondary" @click="testConnection" :disabled="connecting">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
              {{ testing ? '测试中...' : '测试连接' }}
            </button>
            <button class="btn btn-primary" @click="handleConnect" :disabled="connecting">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4"/><polyline points="10 17 15 12 10 7"/><line x1="15" y1="12" x2="3" y2="12"/></svg>
              {{ connecting ? '连接中...' : '连接' }}
            </button>
          </div>
        </div>

        <div v-if="connectMessage" class="connect-message" :class="connectMessageType">
          {{ connectMessage }}
        </div>

        <!-- 保存的连接列表 -->
        <div class="saved-connections" v-if="savedConnections.length > 0">
          <div class="section-title">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M19 21l-7-5-7 5V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2z"/></svg>
            已保存的连接
          </div>
          <div class="saved-list">
            <div v-for="(conn, idx) in savedConnections" :key="idx" class="saved-item" @click="loadSavedConnection(conn)">
              <div class="saved-info">
                <span class="saved-host">{{ conn.host }}:{{ conn.port }}</span>
                <span class="saved-user">{{ conn.username }}</span>
              </div>
              <button class="saved-delete" @click.stop="deleteSavedConnection(idx)" title="删除">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- SQLyog 风格主面板 -->
    <div class="main-panel" v-else>
      <!-- 顶部菜单栏 -->
      <div class="menu-bar">
        <div class="menu-left">
          <span class="menu-item active">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
            {{ connForm.username }}@{{ connForm.host }}:{{ connForm.port }}
          </span>
          <span class="menu-divider">|</span>
          <span class="menu-item" v-if="selectedDatabase">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><ellipse cx="12" cy="5" rx="9" ry="3"/><path d="M3 5v14c0 1.66 4.03 3 9 3s9-1.34 9-3V5"/></svg>
            {{ selectedDatabase }}
          </span>
        </div>
        <div class="menu-right">
          <button class="menu-btn" @click="refreshAll" title="刷新全部">
            <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="23 4 23 10 17 10"/><polyline points="1 20 1 14 7 14"/><path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"/></svg>
          </button>
          <button class="menu-btn" @click="exportData" title="导出数据">
            <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>
          </button>
          <button class="menu-btn danger" @click="disconnect" title="断开连接">
            <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M18.36 6.64A9 9 0 0 1 20.77 15"/><path d="M6.34 17.36A9 9 0 0 1 3.23 9"/><line x1="12" y1="2" x2="12" y2="22"/></svg>
          </button>
        </div>
      </div>

      <!-- 主体：左树右编辑 -->
      <div class="panel-body">
        <!-- 左侧对象浏览器 -->
        <div class="object-browser">
          <div class="browser-header">
            <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/><rect x="14" y="14" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/></svg>
            对象浏览器
          </div>

          <!-- 数据库列表 -->
          <div class="tree-group">
            <div class="tree-group-header" @click="dbTreeOpen = !dbTreeOpen">
              <svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" :style="{ transform: dbTreeOpen ? 'rotate(90deg)' : '' }"><polyline points="9 18 15 12 9 6"/></svg>
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z"/></svg>
              数据库 ({{ databases.length }})
            </div>
            <div v-if="dbTreeOpen" class="tree-group-body">
              <div v-for="db in databases" :key="db"
                   class="tree-node" :class="{ active: db === selectedDatabase }"
                   @click="selectDatabase(db)">
                <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <ellipse cx="12" cy="5" rx="9" ry="3"/><path d="M3 5v14c0 1.66 4.03 3 9 3s9-1.34 9-3V5"/>
                </svg>
                <span class="node-label">{{ db }}</span>
              </div>
              <div v-if="databases.length === 0" class="tree-empty">暂无数据库</div>
            </div>
          </div>

          <!-- 数据表列表 -->
          <div class="tree-group" v-if="selectedDatabase">
            <div class="tree-group-header" @click="tblTreeOpen = !tblTreeOpen">
              <svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" :style="{ transform: tblTreeOpen ? 'rotate(90deg)' : '' }"><polyline points="9 18 15 12 9 6"/></svg>
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="18" height="18" rx="2"/><line x1="3" y1="9" x2="21" y2="9"/><line x1="9" y1="21" x2="9" y2="9"/></svg>
              表 ({{ tables.length }})
            </div>
            <div v-if="tblTreeOpen" class="tree-group-body">
              <div v-for="tbl in tables" :key="tbl.name"
                   class="tree-node" :class="{ active: tbl.name === selectedTable }"
                   @click="selectTable(tbl.name)">
                <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <rect x="3" y="3" width="18" height="18" rx="2"/><line x1="3" y1="9" x2="21" y2="9"/><line x1="3" y1="15" x2="21" y2="15"/>
                </svg>
                <span class="node-label">{{ tbl.name }}</span>
                <span class="node-comment" v-if="tbl.comment">{{ tbl.comment }}</span>
              </div>
              <div v-if="tables.length === 0" class="tree-empty">暂无数据表</div>
            </div>
          </div>
        </div>

        <!-- 右侧：可拖拽分割区域 -->
        <div class="right-panel">
          <!-- Tab 标签栏 -->
          <div class="tab-bar">
            <div class="tab active">
              <svg width="11" height="11" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z"/><line x1="4" y1="22" x2="4" y2="15"/></svg>
              SQL 编辑器
            </div>
            <div class="tab" v-if="selectedTable" :class="{ active: activeTab === 'data' }" @click="activeTab = 'data'">
              <svg width="11" height="11" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="18" height="18" rx="2"/><line x1="3" y1="9" x2="21" y2="9"/><line x1="3" y1="15" x2="21" y2="15"/></svg>
              {{ selectedTable }} 数据
            </div>
            <div class="tab" v-if="showResultTab" :class="{ active: activeTab === 'result' }" @click="activeTab = 'result'">
              <svg width="11" height="11" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="22 12 18 12 15 21 9 3 6 12 2 12"/></svg>
              查询结果
            </div>
            <div class="tab-spacer"></div>
            <div class="tab-info" v-if="selectedTable && activeTab === 'data'">
              {{ tableData.total }} 条记录 · 第 {{ tableData.page }}/{{ tableData.totalPages }} 页
            </div>
          </div>

          <!-- SQL 编辑器区 -->
          <div class="sql-area" v-show="activeTab === 'sql'">
            <div class="sql-toolbar">
              <button class="sql-tool-btn primary" @click="executeCustomSql" :disabled="executingSql">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="currentColor"><polygon points="5 3 19 12 5 21 5 3"/></svg>
                {{ executingSql ? '执行中...' : '执行 (Ctrl+Enter)' }}
              </button>
              <button class="sql-tool-btn" @click="clearSql">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
                清空
              </button>
              <button class="sql-tool-btn" @click="formatSql">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="21" y1="10" x2="3" y2="10"/><line x1="21" y1="6" x2="3" y2="6"/><line x1="21" y1="14" x2="3" y2="14"/><line x1="21" y1="18" x2="3" y2="18"/></svg>
                格式化
              </button>
            </div>
            <div class="sql-editor-wrap">
              <div class="line-numbers">
                <span v-for="n in sqlLineCount" :key="n">{{ n }}</span>
              </div>
              <textarea
                v-model="sqlInput"
                placeholder="输入 SQL 语句...&#10;&#10;示例:&#10;SELECT * FROM users LIMIT 100;&#10;SHOW TABLES;&#10;DESCRIBE table_name;"
                @keydown.ctrl.enter="executeCustomSql"
                @input="updateLineCount"
                spellcheck="false"
                ref="sqlTextareaRef"
              ></textarea>
            </div>

            <!-- 查询结果（内嵌在SQL编辑器下方） -->
            <div class="query-result" v-if="resultMessage || resultHeaders.length > 0">
              <div class="qr-header">
                <span :class="resultSuccess ? 'qr-success' : 'qr-error'">
                  <svg v-if="resultSuccess" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
                  <svg v-else width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/></svg>
                  {{ resultMessage }}
                </span>
                <span class="qr-count" v-if="resultRows.length > 0">{{ resultRows.length }} 行 · {{ (performanceTime / 1000).toFixed(3) }}s</span>
              </div>
              <div class="table-scroll" v-if="resultHeaders.length > 0">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th class="row-num-header">#</th>
                      <th v-for="h in resultHeaders" :key="h" @click="sortResult(h)">
                        {{ h }}
                        <svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" class="sort-icon"><path d="M7 15l5 5 5-5"/><path d="M7 9l5-5 5 5"/></svg>
                      </th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="(row, idx) in resultRows" :key="idx" :class="{ even: idx % 2 === 0 }">
                      <td class="row-num">{{ idx + 1 }}</td>
                      <td v-for="(cell, ci) in row" :key="ci" :class="cell === 'NULL' ? 'null-cell' : ''">
                        <span :class="isNumber(cell) ? 'num-cell' : ''">{{ cell }}</span>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>
          </div>

          <!-- 表数据区 -->
          <div class="data-area" v-if="activeTab === 'data' && selectedTable && tableData.headers.length > 0">
            <div class="data-toolbar">
              <div class="pagination">
                <button class="pg-btn" @click="firstPage" :disabled="tableData.page <= 1" title="首页">
                  <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="11 17 6 12 11 7"/><polyline points="18 17 13 12 18 7"/></svg>
                </button>
                <button class="pg-btn" @click="prevPage" :disabled="tableData.page <= 1">&lt;</button>
                <span class="pg-info">{{ tableData.page }} / {{ tableData.totalPages }}</span>
                <button class="pg-btn" @click="nextPage" :disabled="tableData.page >= tableData.totalPages">&gt;</button>
                <button class="pg-btn" @click="lastPage" :disabled="tableData.page >= tableData.totalPages" title="末页">
                  <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="13 17 18 12 13 7"/><polyline points="6 17 11 12 6 7"/></svg>
                </button>
              </div>
              <span class="total-info">共 {{ tableData.total }} 条记录</span>
            </div>
            <div class="table-scroll">
              <table class="data-table">
                <thead>
                  <tr>
                    <th class="row-num-header">#</th>
                    <th v-for="h in tableData.headers" :key="h">{{ h }}</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="(row, idx) in tableData.rows" :key="idx" :class="{ even: idx % 2 === 0 }">
                    <td class="row-num">{{ (tableData.page - 1) * tableData.pageSize + idx + 1 }}</td>
                    <td v-for="(cell, ci) in row" :key="ci" :class="cell === 'NULL' ? 'null-cell' : ''">
                      <span :class="isNumber(cell) ? 'num-cell' : ''">{{ cell }}</span>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </div>

      <!-- 底部状态栏 -->
      <div class="status-bar">
        <div class="status-left">
          <span class="status-item success">
            <svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
            已连接
          </span>
          <span class="status-divider">|</span>
          <span class="status-item">{{ connForm.host }}:{{ connForm.port }}</span>
          <span class="status-divider">|</span>
          <span class="status-item">{{ selectedDatabase || '未选择数据库' }}</span>
        </div>
        <div class="status-right">
          <span class="status-item" v-if="autoRefresh">
            <svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" class="spin"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
            自动刷新 {{ refreshInterval }}s
          </span>
          <button class="status-btn" @click="toggleAutoRefresh" :class="{ active: autoRefresh }">
            {{ autoRefresh ? '停止刷新' : '自动刷新' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'

const connForm = reactive({ host: 'localhost', port: 3306, username: 'root', password: '', database: '' })
const connected = ref(false)
const connecting = ref(false)
const testing = ref(false)
const connectMessage = ref('')
const connectMessageType = ref<'success' | 'error' | ''>('')
const showPassword = ref(false)
const rememberPassword = ref(false)
const savedConnections = ref<any[]>([])
const activeTab = ref('sql')

const databases = ref<string[]>([])
const tables = ref<any[]>([])
const selectedDatabase = ref('')
const selectedTable = ref('')
const dbTreeOpen = ref(true)
const tblTreeOpen = ref(true)

const sqlInput = ref('')
const sqlTextareaRef = ref<HTMLTextAreaElement>()
const sqlLineCount = ref(20)
const executingSql = ref(false)
const performanceTime = ref(0)
const resultHeaders = ref<string[]>([])
const resultRows = ref<any[][]>([])
const resultMessage = ref('')
const resultSuccess = ref(true)
const showResultTab = ref(false)

const tableData = reactive({ headers: [] as string[], rows: [] as any[][], total: 0, page: 1, pageSize: 100, totalPages: 0 })

const autoRefresh = ref(false)
const refreshInterval = ref(10)
let refreshTimer: ReturnType<typeof setInterval> | null = null

const sortColumn = ref('')
const sortDirection = ref<'asc' | 'desc'>('asc')

// 加载保存的连接和记住的密码
onMounted(() => {
  const saved = localStorage.getItem('mysql_saved_connections')
  if (saved) savedConnections.value = JSON.parse(saved)
  const pwd = localStorage.getItem('mysql_remembered_password')
  if (pwd) {
    try {
      const data = JSON.parse(pwd)
      connForm.host = data.host || 'localhost'
      connForm.port = data.port || 3306
      connForm.username = data.username || 'root'
      connForm.password = data.password || ''
      connForm.database = data.database || ''
      rememberPassword.value = true
    } catch {}
  }
  updateLineCount()
})

function updateLineCount() {
  const lines = sqlInput.value.split('\n')
  sqlLineCount.value = Math.max(20, lines.length + 5)
}

function isNumber(v: any): boolean {
  return v !== null && v !== '' && !isNaN(Number(v)) && v !== 'NULL'
}

function saveConnection() {
  if (rememberPassword.value) {
    localStorage.setItem('mysql_remembered_password', JSON.stringify({
      host: connForm.host, port: connForm.port,
      username: connForm.username, password: connForm.password,
      database: connForm.database
    }))
  } else {
    localStorage.removeItem('mysql_remembered_password')
  }
  // 保存连接列表（不含密码）
  const list = savedConnections.value.filter(c => !(c.host === connForm.host && c.port === connForm.port && c.username === connForm.username))
  list.unshift({ host: connForm.host, port: connForm.port, username: connForm.username, database: connForm.database })
  if (list.length > 10) list.pop()
  savedConnections.value = list
  localStorage.setItem('mysql_saved_connections', JSON.stringify(list))
}

function loadSavedConnection(conn: any) {
  connForm.host = conn.host
  connForm.port = conn.port
  connForm.username = conn.username
  connForm.database = conn.database || ''
  if (rememberPassword.value) {
    const pwd = localStorage.getItem('mysql_remembered_password')
    if (pwd) {
      try {
        const data = JSON.parse(pwd)
        if (data.host === conn.host && data.port === conn.port && data.username === conn.username) {
          connForm.password = data.password
        }
      } catch {}
    }
  }
}

function deleteSavedConnection(idx: number) {
  savedConnections.value.splice(idx, 1)
  localStorage.setItem('mysql_saved_connections', JSON.stringify(savedConnections.value))
}

async function testConnection() {
  testing.value = true
  connectMessage.value = ''
  try {
    const res = await fetch('/api/mysql/connect', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + localStorage.getItem('token') },
      body: JSON.stringify(connForm)
    })
    const data = await res.json()
    if (data.success) {
      connectMessage.value = '连接测试成功！'
      connectMessageType.value = 'success'
    } else {
      connectMessage.value = data.message || '连接测试失败'
      connectMessageType.value = 'error'
    }
  } catch (e: any) {
    connectMessage.value = '连接测试失败: ' + e.message
    connectMessageType.value = 'error'
  }
  testing.value = false
}

async function handleConnect() {
  connecting.value = true
  connectMessage.value = ''
  try {
    const res = await fetch('/api/mysql/connect', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + localStorage.getItem('token') },
      body: JSON.stringify(connForm)
    })
    const data = await res.json()
    if (data.success) {
      connected.value = true
      saveConnection()
      ElMessage.success('数据库连接成功')
      await loadDatabases()
      if (connForm.database) {
        await selectDatabase(connForm.database)
      }
    } else {
      connectMessage.value = data.message || '连接失败'
      connectMessageType.value = 'error'
    }
  } catch (e: any) {
    connectMessage.value = '连接失败: ' + e.message
    connectMessageType.value = 'error'
  }
  connecting.value = false
}

async function loadDatabases() {
  try {
    const res = await fetch('/api/mysql/databases', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + localStorage.getItem('token') },
      body: JSON.stringify(connForm)
    })
    const data = await res.json()
    if (data.success) databases.value = data.databases
  } catch (e: any) { ElMessage.error(e.message) }
}

async function selectDatabase(db: string) {
  selectedDatabase.value = db
  selectedTable.value = ''
  connForm.database = db
  tables.value = []
  clearResult()
  activeTab.value = 'sql'
  try {
    const res = await fetch('/api/mysql/tables', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + localStorage.getItem('token') },
      body: JSON.stringify(connForm)
    })
    const data = await res.json()
    if (data.success) tables.value = data.tables
  } catch (e: any) { ElMessage.error(e.message) }
}

async function selectTable(tableName: string) {
  selectedTable.value = tableName
  clearResult()
  activeTab.value = 'data'
  tableData.page = 1
  await loadTableData()
}

async function loadTableData() {
  if (!selectedDatabase.value || !selectedTable.value) return
  try {
    const res = await fetch('/api/mysql/data', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + localStorage.getItem('token') },
      body: JSON.stringify({ ...connForm, database: selectedDatabase.value, table: selectedTable.value, page: tableData.page, pageSize: tableData.pageSize })
    })
    const data = await res.json()
    if (data.success) {
      tableData.headers = data.headers
      tableData.rows = data.rows
      tableData.total = data.total
      tableData.totalPages = data.totalPages
    } else {
      ElMessage.error(data.message)
    }
  } catch (e: any) { ElMessage.error(e.message) }
}

function firstPage() { tableData.page = 1; loadTableData() }
function prevPage() { if (tableData.page > 1) { tableData.page--; loadTableData() } }
function nextPage() { if (tableData.page < tableData.totalPages) { tableData.page++; loadTableData() } }
function lastPage() { tableData.page = tableData.totalPages; loadTableData() }

async function executeCustomSql() {
  if (!sqlInput.value.trim()) return
  executingSql.value = true
  performanceTime.value = 0
  const start = performance.now()
  try {
    const res = await fetch('/api/mysql/execute', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + localStorage.getItem('token') },
      body: JSON.stringify({ ...connForm, database: selectedDatabase.value, sql: sqlInput.value.trim() })
    })
    const data = await res.json()
    performanceTime.value = performance.now() - start
    resultSuccess.value = data.success
    resultMessage.value = data.message
    if (data.type === 'query') {
      resultHeaders.value = data.headers
      resultRows.value = data.rows
      showResultTab.value = true
    } else {
      resultHeaders.value = []
      resultRows.value = []
      showResultTab.value = false
    }
    if (data.success && data.type === 'update') {
      if (selectedTable.value) loadTableData()
      ElMessage.success(data.message)
    }
    if (!data.success) ElMessage.error(data.message)
  } catch (e: any) {
    performanceTime.value = performance.now() - start
    resultSuccess.value = false
    resultMessage.value = e.message
    resultHeaders.value = []
    resultRows.value = []
  } finally {
    executingSql.value = false
  }
}

function clearSql() { sqlInput.value = ''; updateLineCount() }
function clearResult() { resultHeaders.value = []; resultRows.value = []; resultMessage.value = ''; showResultTab.value = false }

function formatSql() {
  let sql = sqlInput.value.trim()
  const keywords = ['SELECT', 'FROM', 'WHERE', 'AND', 'OR', 'INSERT', 'INTO', 'VALUES', 'UPDATE', 'SET', 'DELETE', 'CREATE', 'TABLE', 'DROP', 'ALTER', 'ADD', 'COLUMN', 'INDEX', 'JOIN', 'LEFT', 'RIGHT', 'INNER', 'OUTER', 'ON', 'GROUP BY', 'ORDER BY', 'HAVING', 'LIMIT', 'OFFSET', 'UNION', 'DISTINCT', 'AS', 'IN', 'NOT', 'NULL', 'IS', 'LIKE', 'BETWEEN', 'EXISTS', 'CASE', 'WHEN', 'THEN', 'ELSE', 'END', 'COUNT', 'SUM', 'AVG', 'MAX', 'MIN']
  keywords.forEach(kw => {
    const regex = new RegExp('\\b' + kw.replace(/ /g, '\\s+') + '\\b', 'gi')
    sql = sql.replace(regex, '\n' + kw)
  })
  sqlInput.value = sql.replace(/^\n+/, '').replace(/\n{3,}/g, '\n\n')
  updateLineCount()
  ElMessage.success('SQL 已格式化')
}

function sortResult(column: string) {
  if (sortColumn.value === column) {
    sortDirection.value = sortDirection.value === 'asc' ? 'desc' : 'asc'
  } else {
    sortColumn.value = column
    sortDirection.value = 'asc'
  }
  resultRows.value.sort((a, b) => {
    const ai = a[resultHeaders.value.indexOf(column)]
    const bi = b[resultHeaders.value.indexOf(column)]
    const cmp = isNumber(ai) && isNumber(bi) ? Number(ai) - Number(bi) : String(ai).localeCompare(String(bi))
    return sortDirection.value === 'asc' ? cmp : -cmp
  })
}

function refreshAll() {
  loadDatabases()
  if (selectedDatabase.value) selectDatabase(selectedDatabase.value)
  if (selectedTable.value) loadTableData()
  ElMessage.success('已刷新')
}

function exportData() {
  if (resultRows.value.length > 0) {
    let csv = resultHeaders.value.join(',') + '\n'
    resultRows.value.forEach(row => {
      csv += row.map(c => `"${String(c).replace(/"/g, '""')}"`).join(',') + '\n'
    })
    const blob = new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `query_result_${Date.now()}.csv`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('数据已导出为 CSV')
  } else if (tableData.rows.length > 0) {
    let csv = tableData.headers.join(',') + '\n'
    tableData.rows.forEach(row => {
      csv += row.map(c => `"${String(c).replace(/"/g, '""')}"`).join(',') + '\n'
    })
    const blob = new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `${selectedTable}_${Date.now()}.csv`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('数据已导出为 CSV')
  } else {
    ElMessage.warning('暂无数据可导出')
  }
}

function toggleAutoRefresh() {
  autoRefresh.value = !autoRefresh.value
  if (autoRefresh.value) {
    refreshTimer = setInterval(() => {
      if (selectedTable.value) loadTableData()
    }, refreshInterval.value * 1000)
    ElMessage.success(`已开启 ${refreshInterval.value}秒自动刷新`)
  } else {
    if (refreshTimer) clearInterval(refreshTimer)
    refreshTimer = null
    ElMessage.info('已关闭自动刷新')
  }
}

function disconnect() {
  connected.value = false
  databases.value = []
  tables.value = []
  selectedDatabase.value = ''
  selectedTable.value = ''
  clearResult()
  activeTab.value = 'sql'
  if (refreshTimer) clearInterval(refreshTimer)
  autoRefresh.value = false
}

onUnmounted(() => { if (refreshTimer) clearInterval(refreshTimer) })
</script>

<style scoped>
.sqlyog-view {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--bg-primary);
  color: var(--text-primary);
  font-family: -apple-system, 'Segoe UI', 'Microsoft YaHei', sans-serif;
}

/* ===== 连接面板 ===== */
.connect-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow-y: auto;
}

.connect-header {
  text-align: center;
  padding: 36px 32px 20px;
}

.connect-logo {
  color: var(--accent);
  margin-bottom: 12px;
}

.connect-header h2 {
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
  margin: 0 0 6px;
}

.connect-subtitle {
  font-size: 13px;
  color: var(--text-muted);
  margin: 0;
}

.connect-form {
  max-width: 520px;
  width: 100%;
  margin: 0 auto;
  padding: 0 32px 32px;
}

.form-section {
  margin-bottom: 20px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.8px;
  color: var(--text-muted);
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border-primary);
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.form-item {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.form-item.full-width {
  grid-column: 1 / -1;
}

.form-item label {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary);
}

.form-item input {
  padding: 9px 12px;
  border-radius: 8px;
  border: 1px solid var(--border-primary);
  background: var(--bg-input);
  color: var(--text-primary);
  font-size: 13px;
  outline: none;
  transition: border 0.2s;
}

.form-item input:focus {
  border-color: var(--accent);
  box-shadow: 0 0 0 2px rgba(99, 102, 241, 0.15);
}

.password-input {
  position: relative;
}

.password-input input {
  width: 100%;
  padding-right: 36px;
}

.pwd-toggle {
  position: absolute;
  right: 8px;
  top: 50%;
  transform: translateY(-50%);
  background: none;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  padding: 4px;
  display: flex;
  align-items: center;
}

.pwd-toggle:hover {
  color: var(--accent);
}

.form-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 20px;
}

.remember-check {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--text-secondary);
  cursor: pointer;
  user-select: none;
}

.remember-check input[type="checkbox"] {
  width: 16px;
  height: 16px;
  accent-color: var(--accent);
}

.btn-group {
  display: flex;
  gap: 10px;
}

.btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 9px 20px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid var(--border-primary);
}

.btn:disabled { opacity: 0.5; cursor: not-allowed; }

.btn-secondary {
  background: var(--bg-card);
  color: var(--text-secondary);
}

.btn-secondary:hover:not(:disabled) {
  border-color: var(--accent);
  color: var(--accent);
}

.btn-primary {
  background: var(--accent);
  color: #fff;
  border-color: var(--accent);
}

.btn-primary:hover:not(:disabled) {
  opacity: 0.85;
}

.connect-message {
  margin-top: 12px;
  padding: 8px 12px;
  border-radius: 8px;
  font-size: 13px;
}

.connect-message.success {
  background: rgba(34, 197, 94, 0.1);
  border: 1px solid rgba(34, 197, 94, 0.3);
  color: #22c55e;
}

.connect-message.error {
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid rgba(239, 68, 68, 0.3);
  color: #ef4444;
}

.saved-connections {
  margin-top: 24px;
}

.saved-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.saved-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  border: 1px solid var(--border-primary);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.15s;
}

.saved-item:hover {
  border-color: var(--accent);
  background: var(--accent-bg);
}

.saved-info {
  display: flex;
  gap: 12px;
  align-items: center;
}

.saved-host {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.saved-user {
  font-size: 11px;
  color: var(--text-muted);
}

.saved-delete {
  background: none;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
}

.saved-delete:hover {
  color: var(--danger, #ef4444);
  background: rgba(239, 68, 68, 0.1);
}

/* ===== 主面板 ===== */
.main-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
}

/* 菜单栏 */
.menu-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 12px;
  height: 32px;
  background: var(--bg-secondary);
  border-bottom: 1px solid var(--border-primary);
  flex-shrink: 0;
}

.menu-left, .menu-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  color: var(--text-muted);
}

.menu-item.active { color: var(--success, #22c55e); }

.menu-divider {
  color: var(--border-primary);
  font-size: 11px;
}

.menu-btn {
  display: flex;
  align-items: center;
  padding: 4px 8px;
  border-radius: 4px;
  border: none;
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
  font-size: 12px;
  transition: all 0.15s;
}

.menu-btn:hover { background: var(--accent-bg); color: var(--accent); }
.menu-btn.danger:hover { background: rgba(239, 68, 68, 0.1); color: #ef4444; }

/* 主体区域 */
.panel-body {
  display: flex;
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

/* 左侧对象浏览器 */
.object-browser {
  width: 240px;
  min-width: 180px;
  border-right: 1px solid var(--border-primary);
  background: var(--bg-card);
  overflow-y: auto;
  display: flex;
  flex-direction: column;
}

.browser-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  font-size: 11px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.6px;
  color: var(--text-muted);
  border-bottom: 1px solid var(--border-primary);
  background: var(--bg-secondary);
  flex-shrink: 0;
}

.tree-group {
  border-bottom: 1px solid var(--border-primary);
}

.tree-group-header {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary);
  cursor: pointer;
  transition: background 0.1s;
}

.tree-group-header:hover {
  background: var(--accent-bg);
}

.tree-group-body {
  padding: 2px 0;
}

.tree-node {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 5px 12px 5px 30px;
  font-size: 12px;
  color: var(--text-secondary);
  cursor: pointer;
  transition: background 0.1s;
}

.tree-node:hover {
  background: var(--accent-bg);
  color: var(--accent);
}

.tree-node.active {
  background: var(--accent-bg);
  color: var(--accent);
  font-weight: 600;
}

.node-label { flex-shrink: 0; }
.node-comment { font-size: 10px; color: var(--text-muted); margin-left: auto; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.tree-empty { padding: 12px 12px 12px 30px; font-size: 11px; color: var(--text-muted); }

/* 右侧面板 */
.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
  overflow: hidden;
}

/* Tab 标签栏 */
.tab-bar {
  display: flex;
  align-items: center;
  background: var(--bg-secondary);
  border-bottom: 1px solid var(--border-primary);
  flex-shrink: 0;
  overflow-x: auto;
}

.tab {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 7px 14px;
  font-size: 12px;
  color: var(--text-muted);
  cursor: pointer;
  border-bottom: 2px solid transparent;
  transition: all 0.15s;
  white-space: nowrap;
}

.tab:hover { color: var(--text-primary); }

.tab.active {
  color: var(--accent);
  border-bottom-color: var(--accent);
  background: var(--bg-primary);
}

.tab-spacer { flex: 1; }

.tab-info {
  font-size: 11px;
  color: var(--text-muted);
  padding-right: 12px;
}

/* SQL 编辑器 */
.sql-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
}

.sql-toolbar {
  display: flex;
  gap: 6px;
  padding: 6px 10px;
  border-bottom: 1px solid var(--border-primary);
  background: var(--bg-secondary);
  flex-shrink: 0;
}

.sql-tool-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 4px 12px;
  border-radius: 6px;
  border: 1px solid var(--border-primary);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: 11px;
  cursor: pointer;
  transition: all 0.15s;
}

.sql-tool-btn:hover { border-color: var(--accent); color: var(--accent); }
.sql-tool-btn.primary { background: var(--accent); color: #fff; border-color: var(--accent); }
.sql-tool-btn.primary:hover { opacity: 0.85; }
.sql-tool-btn:disabled { opacity: 0.5; cursor: not-allowed; }

.sql-editor-wrap {
  flex: 1;
  display: flex;
  min-height: 120px;
  overflow: hidden;
}

.line-numbers {
  padding: 10px 0;
  min-width: 36px;
  text-align: right;
  font-family: 'Consolas', 'Courier New', monospace;
  font-size: 12px;
  line-height: 1.5;
  color: var(--text-dim, #484f58);
  background: var(--bg-input);
  border-right: 1px solid var(--border-primary);
  user-select: none;
  overflow: hidden;
  padding-right: 8px;
}

.line-numbers span {
  display: block;
}

.sql-editor-wrap textarea {
  flex: 1;
  padding: 10px 12px;
  border: none;
  resize: none;
  background: var(--bg-input);
  color: var(--text-primary);
  font-family: 'Consolas', 'Courier New', monospace;
  font-size: 12px;
  line-height: 1.5;
  outline: none;
  tab-size: 2;
}

/* 查询结果 */
.query-result {
  border-top: 2px solid var(--border-primary);
  max-height: 40%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.qr-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 12px;
  background: var(--bg-secondary);
  font-size: 12px;
  flex-shrink: 0;
}

.qr-success { color: var(--success, #22c55e); display: flex; align-items: center; gap: 4px; }
.qr-error { color: var(--danger, #ef4444); display: flex; align-items: center; gap: 4px; }
.qr-count { color: var(--text-muted); font-size: 11px; }

/* 数据表格 */
.table-scroll {
  flex: 1;
  overflow: auto;
}

.data-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
}

.data-table th {
  position: sticky;
  top: 0;
  background: var(--bg-secondary);
  padding: 6px 10px;
  text-align: left;
  font-weight: 600;
  font-size: 11px;
  color: var(--text-muted);
  border-bottom: 1px solid var(--border-primary);
  white-space: nowrap;
  cursor: default;
  user-select: none;
  z-index: 1;
}

.data-table th .sort-icon { opacity: 0.3; margin-left: 2px; vertical-align: middle; }
.data-table th:hover .sort-icon { opacity: 0.7; }

.row-num-header {
  width: 40px;
  min-width: 40px;
  text-align: center !important;
}

.data-table td {
  padding: 5px 10px;
  border-bottom: 1px solid var(--border-primary);
  white-space: nowrap;
  max-width: 300px;
  overflow: hidden;
  text-overflow: ellipsis;
  color: var(--text-secondary);
}

.data-table tr.even td { background: var(--bg-card); }
.data-table tr:hover td { background: var(--accent-bg); }
.null-cell { color: var(--text-dim) !important; font-style: italic; }
.num-cell { color: var(--accent); font-family: 'Consolas', monospace; }
.row-num { text-align: center; color: var(--text-dim); font-size: 11px; user-select: none; }

/* 数据区 */
.data-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
}

.data-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 12px;
  border-bottom: 1px solid var(--border-primary);
  background: var(--bg-secondary);
  flex-shrink: 0;
}

.pagination {
  display: flex;
  align-items: center;
  gap: 4px;
}

.pg-btn {
  width: 26px;
  height: 26px;
  border-radius: 5px;
  border: 1px solid var(--border-primary);
  background: var(--bg-card);
  color: var(--text-secondary);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
}

.pg-btn:hover:not(:disabled) { border-color: var(--accent); color: var(--accent); }
.pg-btn:disabled { opacity: 0.3; cursor: not-allowed; }

.pg-info { font-size: 12px; color: var(--text-secondary); padding: 0 8px; }
.total-info { font-size: 11px; color: var(--text-muted); }

/* 状态栏 */
.status-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 12px;
  height: 24px;
  background: var(--bg-secondary);
  border-top: 1px solid var(--border-primary);
  flex-shrink: 0;
}

.status-left, .status-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.status-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: var(--text-muted);
}

.status-item.success { color: var(--success, #22c55e); }
.status-divider { color: var(--border-primary); font-size: 10px; }

.status-btn {
  font-size: 10px;
  padding: 2px 8px;
  border-radius: 3px;
  border: 1px solid var(--border-primary);
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
}

.status-btn:hover { border-color: var(--accent); color: var(--accent); }
.status-btn.active { color: var(--accent); border-color: var(--accent); background: var(--accent-bg); }

.spin { animation: spin 1s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }

/* 滚动条 */
.table-scroll::-webkit-scrollbar,
.object-browser::-webkit-scrollbar,
.sql-editor-wrap textarea::-webkit-scrollbar {
  width: 7px;
  height: 7px;
}

.table-scroll::-webkit-scrollbar-track,
.object-browser::-webkit-scrollbar-track,
.sql-editor-wrap textarea::-webkit-scrollbar-track {
  background: transparent;
}

.table-scroll::-webkit-scrollbar-thumb,
.object-browser::-webkit-scrollbar-thumb,
.sql-editor-wrap textarea::-webkit-scrollbar-thumb {
  background: var(--border-primary);
  border-radius: 4px;
}

/* ==================== 响应式 ==================== */
@media (max-width: 768px) {
  .main-container {
    flex-direction: column;
  }
  
  .left-panel {
    width: 100%;
    height: 30vh;
    border-right: none;
    border-bottom: 1px solid var(--border-primary);
  }
  
  .right-panel {
    width: 100%;
    flex: 1;
  }
  
  .top-section {
    flex-direction: column;
  }
  
  .sql-input-area {
    width: 100%;
  }
  
  .toolbar {
    padding: 8px 10px;
    flex-wrap: wrap;
    gap: 6px;
  }
  
  .toolbar-left,
  .toolbar-right {
    width: 100%;
    justify-content: flex-start;
  }
  
  .status-bar {
    padding: 6px 10px;
    font-size: 10px;
    flex-wrap: wrap;
    gap: 4px;
  }
  
  .table-container {
    overflow-x: auto;
  }
  
  .table-scroll {
    min-width: 600px;
  }
  
  .data-table th,
  .data-table td {
    padding: 8px 10px;
    font-size: 12px;
  }
  
  .sql-editor-wrap textarea {
    font-size: 13px;
    min-height: 80px;
  }
}
</style>

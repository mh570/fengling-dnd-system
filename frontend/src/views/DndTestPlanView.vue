<template>
  <div class="dnd-view">
    <div class="dnd-header">
      <h2>
        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>
        代开发 DND 测试计划
      </h2>
      <div class="header-actions">
        <button class="action-btn" @click="addSection">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
          新增模块
        </button>
        <button class="action-btn export" @click="exportPlan">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>
          导出计划
        </button>
      </div>
    </div>

    <div class="plan-content">
      <!-- 项目信息 -->
      <div class="section project-info">
        <h3>项目信息</h3>
        <div class="info-grid">
          <div class="info-item">
            <label>项目名称</label>
            <input v-model="projectInfo.name" placeholder="输入项目名称" />
          </div>
          <div class="info-item">
            <label>项目版本</label>
            <input v-model="projectInfo.version" placeholder="v1.0.0" />
          </div>
          <div class="info-item">
            <label>测试负责人</label>
            <input v-model="projectInfo.tester" placeholder="测试负责人" />
          </div>
          <div class="info-item">
            <label>计划日期</label>
            <input v-model="projectInfo.date" type="date" />
          </div>
        </div>
      </div>

      <!-- 测试模块列表 -->
      <div class="section" v-for="(section, sIdx) in sections" :key="sIdx">
        <div class="section-header" @click="toggleSection(sIdx)">
          <div class="section-title-row">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" :style="{ transform: section.expanded ? 'rotate(0deg)' : 'rotate(-90deg)' }"><polyline points="6 9 12 15 18 9"/></svg>
            <input v-model="section.title" class="section-title-input" placeholder="测试模块名称" />
            <span class="test-count">{{ section.cases.filter(c => c.passed !== null).length }}/{{ section.cases.length }}</span>
          </div>
          <div class="section-actions">
            <button class="sm-btn" @click.stop="addCase(sIdx)" title="新增测试用例">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
            </button>
            <button class="sm-btn danger" @click.stop="removeSection(sIdx)" title="删除模块">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
            </button>
          </div>
        </div>

        <div v-if="section.expanded" class="cases-list">
          <table>
            <thead>
              <tr>
                <th style="width:40px">#</th>
                <th style="width:30%">测试内容</th>
                <th style="width:25%">预期结果</th>
                <th style="width:20%">实际结果</th>
                <th style="width:60px">优先级</th>
                <th style="width:100px">状态</th>
                <th style="width:60px">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(tc, cIdx) in section.cases" :key="cIdx">
                <td class="row-num">{{ cIdx + 1 }}</td>
                <td><input v-model="tc.content" placeholder="测试内容描述" class="cell-input" /></td>
                <td><input v-model="tc.expected" placeholder="预期结果" class="cell-input" /></td>
                <td><input v-model="tc.actual" placeholder="实际结果" class="cell-input" /></td>
                <td>
                  <select v-model="tc.priority" class="cell-select">
                    <option value="high">高</option>
                    <option value="medium">中</option>
                    <option value="low">低</option>
                  </select>
                </td>
                <td>
                  <div class="status-group">
                    <button class="status-btn pass" :class="{ active: tc.passed === true }" @click="tc.passed = true" title="通过">
                      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20 6 9 17 4 12"/></svg>
                    </button>
                    <button class="status-btn fail" :class="{ active: tc.passed === false }" @click="tc.passed = false" title="失败">
                      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
                    </button>
                  </div>
                </td>
                <td>
                  <button class="sm-btn danger" @click="removeCase(sIdx, cIdx)">
                    <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
          <div class="section-summary">
            通过: <strong>{{ passCount(sIdx) }}</strong> /
            失败: <strong>{{ failCount(sIdx) }}</strong> /
            未测: <strong>{{ pendingCount(sIdx) }}</strong>
          </div>
        </div>
      </div>

      <!-- 统计概览 -->
      <div class="stats-bar">
        <div class="stat-item">
          <span class="stat-label">总用例数</span>
          <span class="stat-value">{{ totalCases }}</span>
        </div>
        <div class="stat-item pass">
          <span class="stat-label">通过</span>
          <span class="stat-value">{{ totalPass }}</span>
        </div>
        <div class="stat-item fail">
          <span class="stat-label">失败</span>
          <span class="stat-value">{{ totalFail }}</span>
        </div>
        <div class="stat-item">
          <span class="stat-label">未测</span>
          <span class="stat-value">{{ totalPending }}</span>
        </div>
        <div class="stat-item">
          <span class="stat-label">通过率</span>
          <span class="stat-value">{{ passRate }}%</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'

interface TestCase {
  content: string; expected: string; actual: string; priority: string; passed: boolean | null
}
interface TestSection {
  title: string; expanded: boolean; cases: TestCase[]
}

const projectInfo = reactive({ name: '', version: 'v1.0.0', tester: '', date: new Date().toISOString().slice(0, 10) })

const sections = reactive<TestSection[]>([
  {
    title: '功能测试',
    expanded: true,
    cases: [
      { content: '', expected: '', actual: '', priority: 'high', passed: null },
      { content: '', expected: '', actual: '', priority: 'medium', passed: null },
    ]
  },
  {
    title: '性能测试',
    expanded: false,
    cases: [
      { content: '', expected: '', actual: '', priority: 'high', passed: null },
    ]
  }
])

function addSection() {
  sections.push({ title: '新测试模块', expanded: true, cases: [{ content: '', expected: '', actual: '', priority: 'medium', passed: null }] })
}
function removeSection(idx: number) { sections.splice(idx, 1) }
function toggleSection(idx: number) { sections[idx].expanded = !sections[idx].expanded }
function addCase(sIdx: number) { sections[sIdx].cases.push({ content: '', expected: '', actual: '', priority: 'medium', passed: null }) }
function removeCase(sIdx: number, cIdx: number) { sections[sIdx].cases.splice(cIdx, 1) }

const passCount = (sIdx: number) => sections[sIdx].cases.filter(c => c.passed === true).length
const failCount = (sIdx: number) => sections[sIdx].cases.filter(c => c.passed === false).length
const pendingCount = (sIdx: number) => sections[sIdx].cases.filter(c => c.passed === null).length

const totalCases = computed(() => sections.reduce((s, sec) => s + sec.cases.length, 0))
const totalPass = computed(() => sections.reduce((s, sec) => s + sec.cases.filter(c => c.passed === true).length, 0))
const totalFail = computed(() => sections.reduce((s, sec) => s + sec.cases.filter(c => c.passed === false).length, 0))
const totalPending = computed(() => totalCases.value - totalPass.value - totalFail.value)
const passRate = computed(() => {
  const tested = totalPass.value + totalFail.value
  return tested === 0 ? 0 : Math.round(totalPass.value / tested * 100)
})

function exportPlan() {
  let md = `# ${projectInfo.name || 'DND 测试计划'}\n\n`
  md += `- 版本: ${projectInfo.version}\n- 测试负责人: ${projectInfo.tester}\n- 计划日期: ${projectInfo.date}\n\n`
  md += `## 统计概览\n\n| 指标 | 数值 |\n|------|------|\n| 总用例数 | ${totalCases.value} |\n| 通过 | ${totalPass.value} |\n| 失败 | ${totalFail.value} |\n| 未测 | ${totalPending.value} |\n| 通过率 | ${passRate.value}% |\n\n`
  sections.forEach((sec, i) => {
    md += `## ${i + 1}. ${sec.title}\n\n`
    sec.cases.forEach((tc, j) => {
      const status = tc.passed === true ? 'PASS' : tc.passed === false ? 'FAIL' : 'PENDING'
      const pri = tc.priority === 'high' ? '高' : tc.priority === 'medium' ? '中' : '低'
      md += `### ${j + 1}. [${status}] ${tc.content || '(待填写)'}\n- 优先级: ${pri}\n- 预期结果: ${tc.expected || '(待填写)'}\n- 实际结果: ${tc.actual || '(待填写)'}\n\n`
    })
  })
  const blob = new Blob([md], { type: 'text/markdown' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `${projectInfo.name || 'dnd_test_plan'}_${projectInfo.date}.md`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('测试计划已导出为 Markdown 文件')
}
</script>

<style scoped>
.dnd-view {
  height: 100%; overflow-y: auto; padding: 24px;
  background: var(--bg-primary); color: var(--text-primary);
}
.dnd-header {
  display: flex; align-items: center; justify-content: space-between;
  margin-bottom: 24px; padding-bottom: 16px; border-bottom: 1px solid var(--border-primary);
}
.dnd-header h2 {
  display: flex; align-items: center; gap: 10px; font-size: 20px; font-weight: 700;
}
.header-actions { display: flex; gap: 10px; }
.action-btn {
  display: flex; align-items: center; gap: 6px;
  padding: 8px 16px; border-radius: 8px; border: 1px solid var(--accent);
  background: transparent; color: var(--accent); font-size: 13px; font-weight: 500; cursor: pointer;
}
.action-btn:hover { background: var(--accent-bg); }
.action-btn.export { border-color: var(--success); color: var(--success); }
.action-btn.export:hover { background: rgba(110, 231, 183, 0.1); }

.plan-content { display: flex; flex-direction: column; gap: 20px; }
.section {
  background: var(--bg-card); border: 1px solid var(--border-primary); border-radius: 12px; overflow: hidden;
}
.section h3 {
  padding: 14px 20px; font-size: 15px; font-weight: 600;
  border-bottom: 1px solid var(--border-primary); color: var(--accent);
}
.project-info { padding: 0; }
.info-grid {
  display: grid; grid-template-columns: 1fr 1fr; gap: 12px; padding: 16px 20px;
}
.info-item { display: flex; flex-direction: column; gap: 6px; }
.info-item label { font-size: 12px; font-weight: 600; color: var(--text-muted); text-transform: uppercase; letter-spacing: 0.5px; }
.info-item input {
  padding: 8px 12px; border-radius: 8px; border: 1px solid var(--border-primary);
  background: var(--bg-input); color: var(--text-primary); font-size: 14px; outline: none;
}
.info-item input:focus { border-color: var(--accent); }

.section-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 12px 16px; cursor: pointer; background: var(--bg-secondary);
  border-bottom: 1px solid var(--border-primary);
  transition: background 0.15s;
}
.section-header:hover { background: var(--accent-bg); }
.section-title-row { display: flex; align-items: center; gap: 10px; flex: 1; }
.section-title-input {
  font-size: 15px; font-weight: 600; color: var(--text-primary);
  background: transparent; border: none; outline: none; flex: 1;
}
.test-count {
  font-size: 12px; padding: 2px 8px; border-radius: 10px;
  background: var(--accent-bg); color: var(--accent); font-weight: 600;
}
.section-actions { display: flex; gap: 6px; }
.sm-btn {
  width: 28px; height: 28px; border-radius: 6px; border: 1px solid var(--border-primary);
  background: var(--bg-card); color: var(--text-muted); cursor: pointer;
  display: flex; align-items: center; justify-content: center;
}
.sm-btn:hover { color: var(--accent); border-color: var(--accent); }
.sm-btn.danger:hover { color: var(--danger); border-color: var(--danger); }

.cases-list { padding: 0; }
.cases-list table { width: 100%; border-collapse: collapse; font-size: 13px; }
.cases-list th {
  padding: 10px 12px; text-align: left; font-size: 11px; font-weight: 700;
  color: var(--text-muted); text-transform: uppercase; letter-spacing: 0.5px;
  border-bottom: 1px solid var(--border-primary); background: var(--bg-secondary);
}
.cases-list td { padding: 6px 8px; border-bottom: 1px solid var(--border-primary); }
.row-num { text-align: center; color: var(--text-dim); font-size: 12px; font-weight: 600; }
.cell-input {
  width: 100%; padding: 6px 10px; border-radius: 6px; border: 1px solid transparent;
  background: transparent; color: var(--text-primary); font-size: 13px; outline: none;
}
.cell-input:focus { border-color: var(--accent); background: var(--bg-input); }
.cell-select {
  padding: 4px 8px; border-radius: 6px; border: 1px solid var(--border-primary);
  background: var(--bg-input); color: var(--text-primary); font-size: 12px; outline: none;
}
.status-group { display: flex; gap: 4px; }
.status-btn {
  width: 28px; height: 28px; border-radius: 6px; border: 1px solid var(--border-primary);
  background: var(--bg-card); cursor: pointer; display: flex; align-items: center; justify-content: center;
}
.status-btn.pass { color: var(--text-muted); }
.status-btn.pass.active { background: rgba(110, 231, 183, 0.15); color: var(--success); border-color: var(--success); }
.status-btn.fail { color: var(--text-muted); }
.status-btn.fail.active { background: rgba(247, 118, 142, 0.15); color: var(--danger); border-color: var(--danger); }
.section-summary {
  padding: 10px 16px; border-top: 1px solid var(--border-primary);
  font-size: 12px; color: var(--text-muted);
}

.stats-bar {
  display: flex; gap: 12px; padding: 16px 20px;
  background: var(--bg-card); border: 1px solid var(--border-primary); border-radius: 12px;
}
.stat-item {
  flex: 1; text-align: center; padding: 12px; border-radius: 8px;
  background: var(--bg-secondary);
}
.stat-label { display: block; font-size: 11px; color: var(--text-muted); margin-bottom: 4px; text-transform: uppercase; }
.stat-value { display: block; font-size: 22px; font-weight: 700; }
.stat-item.pass .stat-value { color: var(--success); }
.stat-item.fail .stat-value { color: var(--danger); }
</style>

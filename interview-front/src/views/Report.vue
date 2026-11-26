<template>
<div class="report-page">
  <h2>面试评测报告</h2>

  <div v-if="loading" class="state-box" v-loading="loading" element-loading-text="报告加载中…">
    <p class="state-text">报告加载中…</p>
  </div>

  <div v-else-if="errorType === 'notScored'" class="state-box">
    <el-result icon="warning" title="本场面试尚未评分，请先完成面试">
      <template #extra>
        <el-button type="primary" @click="goBack">返回</el-button>
      </template>
    </el-result>
  </div>

  <div v-else-if="errorType === 'failed'" class="state-box">
    <el-result icon="error" title="报告加载失败，请稍后重试">
      <template #extra>
        <el-button type="primary" @click="goBack">返回</el-button>
      </template>
    </el-result>
  </div>

  <div v-else-if="report">
    <el-card class="block">
      <div class="score-line">
        <span class="score-label">综合得分</span>
        <span class="score-value">{{ report.totalScore }}</span>
      </div>
      <p class="summary">{{ report.summary }}</p>
    </el-card>

    <el-card class="block">
      <h3>五项能力雷达图</h3>
      <div ref="radarRef" class="radar"></div>
    </el-card>

    <el-card class="block">
      <h3>五项明细</h3>
      <el-table :data="report.items || []" border>
        <el-table-column prop="dimension" label="维度" />
        <el-table-column prop="score" label="得分" />
        <el-table-column prop="fullScore" label="满分" />
        <el-table-column prop="reason" label="评分理由" />
      </el-table>
    </el-card>

    <el-card class="block">
      <h3>关键问题</h3>
      <div v-if="(report.keyIssues || []).length">
        <div v-for="(k, idx) in report.keyIssues" :key="idx" class="issue-item">
          <strong>第 {{ idx + 1 }} 题（题号 {{ k.questionId }}）</strong>
          <span>{{ k.issue }}</span>
          <span class="issue-score">本题得分：{{ k.score }}</span>
        </div>
      </div>
      <p v-else class="empty-hint">本场没有明显薄弱题</p>
    </el-card>

    <el-card class="block">
      <h3>改进建议</h3>
      <ol class="suggest-list">
        <li v-for="(s, idx) in (report.suggestions || [])" :key="idx">{{ s }}</li>
      </ol>
      <p v-if="!(report.suggestions || []).length" class="empty-hint">暂无改进建议</p>
    </el-card>
  </div>
</div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as echarts from 'echarts'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()

const radarRef = ref(null)
const report = ref(null)
const loading = ref(true)
const errorType = ref('') // '' | 'notScored' | 'failed'
let chart = null

// 404 判定：兼容 HTTP 404 / 业务 code=404 / 后端消息里带"未评分"
const isNotFound = (e) => {
  const status = e?.response?.status
  const code = e?.response?.data?.code ?? e?.code
  const msg = e?.message || e?.response?.data?.message || ''
  return status === 404 || code === 404 || /尚未评分|未评分|not found|404/i.test(msg)
}

const loadReport = async () => {
  loading.value = true
  errorType.value = ''
  report.value = null
  try {
    // request.js 请求拦截器已自动带 Authorization: Bearer <token>
    const res = await request.get(`/interviews/${route.params.sessionId}/report`)
    report.value = res.data || {}
  } catch (e) {
    errorType.value = isNotFound(e) ? 'notScored' : 'failed'
  } finally {
    loading.value = false
  }

  // 关键：loading 关闭后雷达图 div 才挂载，等 DOM 更新完成再初始化
  await nextTick()
  if (report.value && (report.value.items || []).length) {
    renderChart()
  }
}

const renderChart = () => {
  if (!radarRef.value || !report.value) return
  if (chart) chart.dispose()
  chart = echarts.init(radarRef.value)

  const items = report.value.items || []
  if (!items.length) return

  // 5 个轴，名称取 dimension，满分取 fullScore（样例为 20）
  const indicator = items.map(i => ({ name: i.dimension, max: i.fullScore || 20 }))
  const values = items.map(i => Number(i.score) || 0)

  chart.setOption({
    tooltip: {},
    legend: { data: ['评测得分'], bottom: 0 },
    radar: {
      indicator,
      axisName: { color: '#334155' },
      splitArea: { areaStyle: { color: ['#fff', '#f8fafc'] } }
    },
    series: [{
      type: 'radar',
      data: [{
        value: values,
        name: '评测得分',
        lineStyle: { color: '#f97316' },
        itemStyle: { color: '#f97316' },
        areaStyle: { color: 'rgba(249,115,22,0.25)' }
      }]
    }]
  })
}

const goBack = () => {
  router.push('/history')
}

const handleResize = () => { if (chart) chart.resize() }

onMounted(() => {
  loadReport()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  if (chart) {
    chart.dispose()
    chart = null
  }
})
</script>

<style scoped>
.report-page { padding: 20px; }
.block { margin-bottom: 16px; }
.state-box {
  min-height: 300px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
}
.state-text { color: #64748b; }
.score-line { display: flex; align-items: baseline; gap: 12px; }
.score-label { color: #64748b; font-size: 14px; }
.score-value { font-size: 48px; font-weight: 700; color: #f97316; line-height: 1; }
.summary { margin-top: 12px; color: #334155; line-height: 1.7; }
.radar { width: 100%; max-width: 560px; height: 420px; margin: 0 auto; }
.issue-item {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px solid #e2e8f0;
}
.issue-score { margin-left: auto; color: #f97316; }
.empty-hint { color: #94a3b8; padding: 12px 0; }
.suggest-list { margin: 0; padding-left: 22px; line-height: 1.9; color: #334155; }
h3 { margin: 0 0 12px; font-size: 16px; color: #1e293b; }
</style>
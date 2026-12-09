<template>
<div class="page">
  <h2>班级统计</h2>

  <el-card class="filter-card">
    <div class="filter-bar">
      <el-select
        v-model="filters.className"
        placeholder="选择或输入班级"
        filterable
        allow-create
        clearable
        style="width:220px"
      >
        <el-option v-for="name in classList" :key="name" :label="name" :value="name" />
      </el-select>
      <el-select
        v-model="filters.directionId"
        placeholder="岗位方向（全部）"
        clearable
        style="width:200px;margin-left:10px"
      >
        <el-option v-for="d in directionList" :key="d.id" :label="d.name" :value="d.id" />
      </el-select>
      <el-button type="primary" style="margin-left:10px" @click="handleQuery">查询</el-button>
      <el-button style="margin-left:8px" @click="handleReset">重置</el-button>
    </div>
  </el-card>

  <div class="stat-row">
    <el-card class="stat-card">
      <div class="stat-value">{{ stat.studentCount ?? '-' }}</div>
      <div class="stat-label">学生总人数</div>
    </el-card>
    <el-card class="stat-card">
      <div class="stat-value">{{ stat.evaluatedCount ?? 0 }}</div>
      <div class="stat-label">已评分数</div>
    </el-card>
    <el-card class="stat-card">
      <div class="stat-value">{{ avgScoreText }}</div>
      <div class="stat-label">班级平均分</div>
    </el-card>
  </div>

  <template v-if="hasData">
    <el-card class="chart-card">
      <h3>五维能力均分</h3>
      <div ref="radarRef" class="chart"></div>
    </el-card>
    <el-card class="chart-card">
      <h3>分数段分布</h3>
      <div ref="barRef" class="chart"></div>
    </el-card>
    <el-card class="chart-card">
      <h3>维度均分明细</h3>
      <el-table :data="dimensionRows" border>
        <el-table-column prop="name" label="维度" />
        <el-table-column prop="value" label="均分" />
      </el-table>
    </el-card>
  </template>
  <el-card v-else class="chart-card">
    <el-empty description="当前筛选条件下暂无已评分面试" />
  </el-card>
</div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import request from '@/utils/request'

// 五维固定顺序（与 api.md #16 / StatsService.DIMENSION_ORDER 一致）
const DIMENSIONS = ['专业知识', '逻辑思维', '语言表达', '岗位匹配', '应变能力']

const filters = ref({ className: '', directionId: null })
const directionList = ref([])
const classList = ref(['26演示软件1班', '26演示软件2班'])
const stat = ref({})
const radarRef = ref(null)
const barRef = ref(null)
let radarChart = null
let barChart = null

const avgScoreText = computed(() => {
  const v = stat.value.avgScore
  return v === null || v === undefined ? '暂无已评分面试' : v
})
const hasData = computed(() => Number(stat.value.evaluatedCount || 0) > 0)
const dimensionRows = computed(() =>
  DIMENSIONS.map(name => ({ name, value: stat.value.dimensionAvg?.[name] ?? '-' }))
)

const loadDirections = async () => {
  try {
    directionList.value = (await request.get('/directions')).data || []
  } catch (e) { /* 拦截器已提示 */ }
}

// 班级下拉不再写死，按当前在读学生动态取
const loadClasses = async () => {
  try {
    const res = await request.get('/users/classes')
    if (Array.isArray(res.data) && res.data.length) {
      classList.value = res.data
    }
  } catch (e) { /* 拦截器已提示 */ }
}

// api.md #19 GET /stats/class
const loadStat = async () => {
  const params = {}
  if (filters.value.className) params.className = filters.value.className
  if (filters.value.directionId !== null) params.directionId = filters.value.directionId
  try {
    stat.value = (await request.get('/stats/class', { params })).data || {}
  } catch (e) {
    stat.value = {}
  }
  await nextTick()
  renderCharts()
}

const renderCharts = () => {
  // 重复查询先销毁旧实例，避免 canvas 叠加
  if (radarChart) { radarChart.dispose(); radarChart = null }
  if (barChart) { barChart.dispose(); barChart = null }
  if (!hasData.value) return

  if (radarRef.value) {
    radarChart = echarts.init(radarRef.value)
    const avg = stat.value.dimensionAvg || {}
    radarChart.setOption({
      tooltip: {},
      legend: { data: ['维度均分'], bottom: 0 },
      radar: {
        indicator: DIMENSIONS.map(name => ({ name, max: 20 })),
        axisName: { color: '#334155' },
        splitArea: { areaStyle: { color: ['#fff', '#f8fafc'] } }
      },
      series: [{
        type: 'radar',
        data: [{
          value: DIMENSIONS.map(name => avg[name] ?? null),
          name: '维度均分',
          lineStyle: { color: '#f97316' },
          itemStyle: { color: '#f97316' },
          areaStyle: { color: 'rgba(249,115,22,0.25)' }
        }]
      }]
    })
  }

  if (barRef.value) {
    barChart = echarts.init(barRef.value)
    const dist = stat.value.distribution || []
    barChart.setOption({
      tooltip: {},
      xAxis: { type: 'category', data: dist.map(d => d.range) },
      yAxis: { type: 'value', min: 0 },
      series: [{
        type: 'bar',
        data: dist.map(d => d.count),
        itemStyle: { color: '#f97316' }
      }]
    })
  }
}

const handleQuery = () => { loadStat() }
const handleReset = () => {
  filters.value.className = ''
  filters.value.directionId = null
  loadStat()
}
const handleResize = () => {
  if (radarChart) radarChart.resize()
  if (barChart) barChart.resize()
}

onMounted(() => {
  loadDirections()
  loadClasses()
  loadStat()
  window.addEventListener('resize', handleResize)
})
onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  if (radarChart) radarChart.dispose()
  if (barChart) barChart.dispose()
})
</script>

<style scoped>
.page { padding: 20px; }
.filter-card { margin-bottom: 16px; }
.filter-bar { display: flex; align-items: center; flex-wrap: wrap; }
.stat-row { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; margin-bottom: 16px; }
.stat-card { text-align: center; }
.stat-value { font-size: 28px; font-weight: 700; color: #f97316; }
.stat-label { margin-top: 6px; color: #64748b; font-size: 14px; }
.chart-card { margin-bottom: 16px; }
.chart { height: 320px; }
h3 { margin: 0 0 12px; font-size: 16px; color: #1e293b; }
</style>
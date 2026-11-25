<template>
<div class="report-page">
  <h2>面试评测报告</h2>
  <div v-if="report">
    <el-card>
      <p>会话ID：{{ report.sessionId }}</p>
      <p>综合得分：{{ report.totalScore }}</p>
      <p>总体评价：{{ report.summary }}</p>
      <p>改进建议：</p>
      <ul>
        <li v-for="(s, idx) in (report.suggestions || [])" :key="idx">{{ s }}</li>
      </ul>
    </el-card>
    <div ref="radarRef" style="width:520px;height:420px;margin-top:20px"></div>
  </div>
</div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import * as echarts from 'echarts'
import request from '@/utils/request'

const route = useRoute()
const radarRef = ref(null)
const report = ref(null)
let chart = null

const loadReport = async () => {
  try {
    const res = await request.get(`/interviews/${route.params.sessionId}/report`)
    report.value = res.data
    await nextTick()
    renderChart()
  } catch (e) { /* 拦截器已提示 */ }
}

const renderChart = () => {
  if (!radarRef.value || !report.value) return
  if (chart) chart.dispose()
  chart = echarts.init(radarRef.value)

  const items = report.value.items || []
  if (!items.length) return

  const indicator = items.map(i => ({ name: i.dimension, max: i.fullScore }))
  const scoreArr = items.map(i => i.score)
  chart.setOption({
    title: { text: '五项能力评测雷达图' },
    radar: { indicator },
    series: [{
      type: 'radar',
      data: [{ name: '评测得分', value: scoreArr }]
    }]
  })
}

onMounted(loadReport)
onUnmounted(() => {
  if (chart) {
    chart.dispose()
    chart = null
  }
})
</script>

<style scoped>
.report-page { padding: 20px; }
</style>
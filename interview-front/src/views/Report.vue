<template>
<div class="report-page">
  <h2>面试评测报告</h2>
  <div v-if="report">
    <el-card>
      <p>会话ID：{{report.sessionId}}</p>
      <p>综合得分：{{report.totalScore}}</p>
      <p>总体评价：{{report.summary}}</p>
      <p>改进建议：</p>
      <ul>
        <li v-for="(s,idx) in report.suggestions" :key="idx">{{s}}</li>
      </ul>
    </el-card>
    <div ref="radarRef" style="width:520px;height:420px;margin-top:20px"></div>
  </div>
</div>
</template>

<script setup>
import {ref,onMounted,nextTick} from 'vue'
import {useRoute} from 'vue-router'
import * as echarts from 'echarts'
import request from '@/utils/request'
const route = useRoute()
const radarRef = ref(null)
const report = ref(null)

const loadReport = async ()=>{
  const sid = route.params.sessionId
  const res = await request.get(`/interviews/${sid}/report`)
  report.value = res.data
  await nextTick()
  renderChart()
}

const renderChart = ()=>{
  if(!radarRef.value) return
  const myChart = echarts.init(radarRef.value)
  const items = report.value.items
  const indicator = items.map(i=>({name:i.dimension,max:i.fullScore}))
  const scoreArr = items.map(i=>i.score)
  myChart.setOption({
    title:{text:"五项能力评测雷达图"},
    radar:{ indicator },
    series:[{
      type:'radar',
      data:[{name:'评测得分',value:scoreArr}]
    }]
  })
}

onMounted(()=>{
  loadReport()
})
</script>
<style scoped>
.report-page {
  padding:20px;
}
</style>

<template>
  <div class="page-container">
    <div class="page-title">班级统计</div>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>面试成绩分布</template>
          <div ref="barChartRef" class="chart-box"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>平均能力维度</template>
          <div ref="radarChartRef" class="chart-box"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-table :data="studentList" border stripe style="margin-top: 20px">
      <el-table-column prop="realName" label="姓名" width="120" />
      <el-table-column prop="className" label="班级" width="160" />
      <el-table-column prop="sessionCount" label="面试场次" width="100" />
      <el-table-column prop="avgScore" label="平均分" width="100" />
      <el-table-column prop="latestScore" label="最近得分" width="100" />
      <el-table-column label="状态">
        <template #default="{ row }">
          <el-tag :type="row.latestScore >= 80 ? 'success' : row.latestScore >= 60 ? 'warning' : 'danger'">
            {{ row.latestScore >= 80 ? '优秀' : row.latestScore >= 60 ? '合格' : '待提升' }}
          </el-tag>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import request from '@/utils/request'

const barChartRef = ref()
const radarChartRef = ref()
const studentList = ref([])

const renderBar = () => {
  const chart = echarts.init(barChartRef.value)
  chart.setOption({
    tooltip: {},
    xAxis: { type: 'category', data: ['<60', '60-70', '70-80', '80-90', '>90'] },
    yAxis: { type: 'value' },
    series: [{
      data: [0, 1, 1, 0, 0],
      type: 'bar',
      itemStyle: { color: '#f97316', borderRadius: [6, 6, 0, 0] },
      barWidth: '40%'
    }]
  })
}

const renderRadar = () => {
  const chart = echarts.init(radarChartRef.value)
  chart.setOption({
    tooltip: {},
    radar: {
      indicator: [
        { name: '专业知识', max: 20 },
        { name: '逻辑思维', max: 20 },
        { name: '语言表达', max: 20 },
        { name: '岗位匹配', max: 20 },
        { name: '应变能力', max: 20 }
      ]
    },
    series: [{
      type: 'radar',
      data: [{
        value: [16.75, 15.5, 14.0, 16.25, 16.75],
        name: '班级平均',
        areaStyle: { color: 'rgba(249,115,22,0.25)' },
        lineStyle: { color: '#f97316' },
        itemStyle: { color: '#f97316' }
      }]
    }]
  })
}

const loadData = async () => {
  const res = await request.get('/report/class-stat')
  studentList.value = res || [
    { realName: '林小舟', className: '26演示软件1班', sessionCount: 2, avgScore: 79.25, latestScore: 82.0 },
    { realName: '许清岚', className: '26演示软件1班', sessionCount: 0, avgScore: null, latestScore: null },
    { realName: '赵启航', className: '26演示软件1班', sessionCount: 0, avgScore: null, latestScore: null }
  ]
}

onMounted(async () => {
  await nextTick()
  renderBar()
  renderRadar()
  loadData()
})
</script>

<style scoped>
.chart-box {
  height: 280px;
}
</style>

<template>
<div class="page">
  <h2>班级统计</h2>
  <el-card>
    <p>学生总人数：{{ stat.studentCount ?? '-' }}</p>
    <p>班级平均分：{{ stat.avgScore ?? '-' }}</p>

    <div v-if="dimensionList.length" style="margin-top:16px">
      <h3>维度均分</h3>
      <p v-for="d in dimensionList" :key="d.name">{{ d.name }}：{{ d.value }}</p>
    </div>

    <div v-if="(stat.distribution || []).length" style="margin-top:16px">
      <h3>分数分布</h3>
      <p v-for="d in stat.distribution" :key="d.range">{{ d.range }}：{{ d.count }} 人</p>
    </div>
  </el-card>
</div>
</template>

<script setup>
import {ref,computed,onMounted} from 'vue'
import request from '@/utils/request'

const stat = ref({})

// api.md #19 返回 dimensionAvg: { '专业知识': 16.8, ... }
const dimensionList = computed(()=>{
  const m = stat.value.dimensionAvg || {}
  return Object.keys(m).map(k=>({name:k,value:m[k]}))
})

const loadStat = async ()=>{
  try {
    const res = await request.get('/stats/class')
    stat.value = res.data || {}
  } catch (e) {
    // 拦截器已提示；保留空白统计，不影响渲染
  }
}

onMounted(loadStat)
</script>
<style scoped>
.page { padding:20px; }
</style>
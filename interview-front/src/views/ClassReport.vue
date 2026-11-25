<template>
<div class="page">
  <h2>班级统计</h2>
  <el-card>
    <p>学生总人数：{{stat.studentCount}}</p>
    <p>班级平均分：{{stat.avgScore}}</p>
  </el-card>
</div>
</template>

<script setup>
import {ref,onMounted} from 'vue'
import request from '@/utils/request'
const stat = ref({})

const loadStat = async ()=>{
  const res = await request.get('/stats/class')
  stat.value = res.data
}
onMounted(loadStat)
</script>
<style scoped>
.page {
  padding:20px;
}
</style>

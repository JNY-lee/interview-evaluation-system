<template>
<div class="page">
  <h2>我的面试历史记录</h2>
  <el-table :data="tableData" border>
    <el-table-column prop="directionName" label="岗位方向"/>
    <el-table-column prop="roundNo" label="轮次"/>
    <el-table-column prop="totalScore" label="总分"/>
    <el-table-column prop="startTime" label="开始时间"/>
    <el-table-column label="操作">
      <template #default="scope">
        <el-button size="small" @click="goReport(scope.row.sessionId)">查看报告</el-button>
      </template>
    </el-table-column>
  </el-table>
  <el-pagination :total="total" v-model:current-page="pageNum" v-model:page-size="pageSize" @change="load"></el-pagination>
</div>
</template>

<script setup>
import {ref,onMounted} from 'vue'
import {useRouter} from 'vue-router'
import request from '@/utils/request'
const router = useRouter()
const tableData = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)

const load = async ()=>{
  const res = await request.get('/interviews/history',{params:{pageNum:pageNum.value,pageSize:pageSize.value}})
  tableData.value = res.data.records
  total.value = res.data.total
}
const goReport = (sid)=>{
  router.push({name:'report',params:{sessionId:sid}})
}
onMounted(load)
</script>
<style scoped>
.page {
  padding:20px;
}
</style>

<template>
<div class="page">
  <h2>我的面试历史记录</h2>
  <el-table :data="tableData" border v-loading="loading">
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
  <el-pagination
    :total="total"
    v-model:current-page="pageNum"
    v-model:page-size="pageSize"
    layout="total, prev, pager, next"
    @change="load"
    style="margin-top:12px"
  />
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
const loading = ref(false)

const load = async ()=>{
  loading.value = true
  try {
    const res = await request.get('/interviews/history',{
      params:{pageNum:pageNum.value,pageSize:pageSize.value}
    })
    tableData.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    tableData.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const goReport = (sid)=>{
  // 修正：router 里 name 是 'Report'（大写 R），大小写敏感
  router.push({name:'Report',params:{sessionId:sid}})
}

onMounted(load)
</script>
<style scoped>
.page { padding:20px; }
</style>
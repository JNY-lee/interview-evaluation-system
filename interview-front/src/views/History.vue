<template>
<div class="page">
  <h2>我的面试历史记录</h2>

  
  <div v-if="!loading && !tableData.length" class="empty-box">
    <p>你还没有面试记录，去开始一场模拟面试吧</p>
    <el-button type="primary" @click="$router.push('/interview')">去开始面试</el-button>
  </div>

  <template v-else>
    <el-table :data="tableData" border v-loading="loading">
      <el-table-column prop="directionName" label="岗位方向" />
      <el-table-column prop="roundNo" label="轮次" />
      <el-table-column label="总分">
        <template #default="{ row }">{{ row.totalScore ?? '-' }}</template>
      </el-table-column>
      <el-table-column prop="startTime" label="开始时间" />
      <el-table-column label="状态">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作">
        <template #default="{ row }">
          <el-button
            size="small"
            type="primary"
            :disabled="row.status !== 3"
            @click="goReport(row.sessionId)"
          >查看报告</el-button>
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
  </template>
</div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'

const router = useRouter()
const tableData = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)

// status: 1 进行中 / 2 已结束 / 3 已评分
const statusText = (s) => ({ 1: '进行中', 2: '已结束', 3: '已评分' })[s] || '未知'
const statusType = (s) => ({ 1: 'primary', 2: 'info', 3: 'success' })[s] || 'info'

const load = async () => {
  loading.value = true
  try {
    const res = await request.get('/interviews/history', {
      params: { pageNum: pageNum.value, pageSize: pageSize.value }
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

// 跳 /report/:sessionId
const goReport = (sid) => {
  if (!sid) return
  router.push('/report/' + sid)
}

onMounted(load)
</script>

<style scoped>
.page { padding: 20px; }
.empty-box { text-align: center; padding: 80px 0; color: #64748b; }
.empty-box p { margin-bottom: 16px; }
</style>
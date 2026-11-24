<template>
  <div class="page-container">
    <div class="page-title">我的面试记录</div>

    <el-table :data="tableData" border stripe>
      <el-table-column prop="id" label="场次编号" width="100" />
      <el-table-column prop="directionName" label="岗位方向" width="160" />
      <el-table-column prop="startTime" label="开始时间" width="180" />
      <el-table-column prop="endTime" label="结束时间" width="180" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 3 ? 'success' : row.status === 2 ? 'warning' : 'info'">
            {{ ['', '进行中', '已结束', '已评分'][row.status] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="totalScore" label="总分" width="100">
        <template #default="{ row }">
          <span v-if="row.totalScore" class="score">{{ row.totalScore }}</span>
          <span v-else>--</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="140">
        <template #default="{ row }">
          <el-button text type="primary" :disabled="row.status !== 3" @click="viewReport(row)">
            查看报告
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'

const router = useRouter()
const tableData = ref([])

const loadList = async () => {
  const res = await request.get('/interview/my-sessions')
  tableData.value = res || [
    { id: 1, directionName: 'Java 后端开发', startTime: '2026-11-10 19:30:00', endTime: '2026-11-10 19:52:00', status: 3, totalScore: 76.50 },
    { id: 2, directionName: 'Java 后端开发', startTime: '2026-11-17 20:10:00', endTime: '2026-11-17 20:35:00', status: 3, totalScore: 82.00 }
  ]
}

const viewReport = (row) => {
  router.push(`/report/${row.id}`)
}

onMounted(loadList)
</script>

<style scoped>
.score {
  font-weight: 700;
  color: var(--primary-orange);
  font-size: 16px;
}
</style>

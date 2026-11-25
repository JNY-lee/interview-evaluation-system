<template>
  <div class="home-page">
    <div class="welcome-card">
      <h3>欢迎回来，{{ userStore.realName || userStore.username }}</h3>
      <p>{{ userStore.isTeacher
        ? '您可以管理题库、查看班级面试统计数据'
        : '您可以选择岗位开始模拟面试，查看历史面试记录与评测报告' }}</p>
    </div>

    <div class="stat-row">
      <div class="stat-card" v-for="item in statList" :key="item.label">
        <div class="stat-value">{{ item.value }}</div>
        <div class="stat-label">{{ item.label }}</div>
      </div>
    </div>

    <div class="quick-row">
      <el-card v-if="userStore.isTeacher" shadow="hover" class="quick-card" @click="$router.push('/question-bank')">
        <el-icon class="quick-icon" :size="28"><Collection /></el-icon>
        <div class="quick-title">题库管理</div>
        <div class="quick-desc">维护各岗位面试题目、参考答案与评分要点</div>
      </el-card>
      <el-card v-if="userStore.isTeacher" shadow="hover" class="quick-card" @click="$router.push('/class-report')">
        <el-icon class="quick-icon" :size="28"><DataAnalysis /></el-icon>
        <div class="quick-title">班级统计</div>
        <div class="quick-desc">查看学生面试成绩分布与能力维度分析</div>
      </el-card>
      <el-card v-if="userStore.isStudent" shadow="hover" class="quick-card" @click="$router.push('/interview')">
        <el-icon class="quick-icon" :size="28"><Microphone /></el-icon>
        <div class="quick-title">开始面试</div>
        <div class="quick-desc">选择岗位方向，进入模拟面试流程</div>
      </el-card>
      <el-card v-if="userStore.isStudent" shadow="hover" class="quick-card" @click="$router.push('/history')">
        <el-icon class="quick-icon" :size="28"><Document /></el-icon>
        <div class="quick-title">我的记录</div>
        <div class="quick-desc">查看历史面试会话、得分与评测报告</div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUserStore } from '@/store/user'
import { Collection, DataAnalysis, Microphone, Document } from '@element-plus/icons-vue'
import request from '@/utils/request'

const userStore = useUserStore()
const classStat = ref({})
const trend = ref({})

// 教师读 api.md #19 /stats/class；学生读 #18 /stats/trend
const statList = computed(() => {
  if (userStore.isTeacher) {
    return [
      { label: '学生人数', value: classStat.value.studentCount ?? '-' },
      { label: '班级平均分', value: classStat.value.avgScore ?? '-' }
    ]
  }
  return [
    { label: '参加场次', value: trend.value.scores?.length ?? '-' },
    { label: '最近得分', value: trend.value.scores?.length ? trend.value.scores.at(-1) : '-' }
  ]
})

onMounted(async () => {
  try {
    if (userStore.isTeacher) {
      classStat.value = (await request.get('/stats/class')).data || {}
    } else {
      trend.value = (await request.get('/stats/trend')).data || {}
    }
  } catch (e) {
    // 拦截器已提示；后端未补齐接口时首页显示 '-'，不影响渲染
  }
})
</script>

<style scoped>
.welcome-card {
  background: linear-gradient(135deg, #1e293b 0%, #334155 100%);
  color: #fff;
  border-radius: 12px;
  padding: 28px;
  margin-bottom: 24px;
}
.welcome-card h3 { font-size: 22px; margin-bottom: 8px; }
.welcome-card p { color: #cbd5e1; font-size: 14px; }
.stat-row { display: grid; grid-template-columns: repeat(2, 1fr); gap: 16px; margin-bottom: 24px; }
.stat-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.06);
}
.stat-value { font-size: 28px; font-weight: 700; color: var(--primary-orange); }
.stat-label { margin-top: 6px; color: #64748b; font-size: 14px; }
.quick-row { display: grid; grid-template-columns: repeat(2, 1fr); gap: 16px; }
.quick-card { cursor: pointer; border-radius: 12px; padding: 20px; }
.quick-icon { color: var(--primary-orange); margin-bottom: 12px; }
.quick-title { font-size: 16px; font-weight: 600; color: #1e293b; margin-bottom: 6px; }
.quick-desc { color: #64748b; font-size: 13px; }
</style>
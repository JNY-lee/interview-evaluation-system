<template>
  <div class="home-page">
    <div class="welcome-card">
      <h3>欢迎回来，{{ userStore.username }}</h3>
      <p>{{ userStore.isAdmin ? '您可以在左侧菜单管理用户账户' : '欢迎登录用户管理系统' }}</p>
    </div>

    <div class="stat-row">
      <div class="stat-card" v-for="item in statList" :key="item.label">
        <div class="stat-value">{{ item.value }}</div>
        <div class="stat-label">{{ item.label }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUserStore } from '@/store/user'
import request from '@/utils/request'

const userStore = useUserStore()
const users = ref([])

// 后端 GET /api/users 返回 User 数组（需要 Bearer token）
const statList = computed(() => [
  { label: '用户总数', value: users.value.length },
  { label: '管理员', value: users.value.filter(u => u.role === 1).length },
  { label: '普通用户', value: users.value.filter(u => u.role === 2).length }
])

const loadUsers = async () => {
  try {
    users.value = await request.get('/users')
  } catch (e) {
    // 拦截器已提示
  }
}

onMounted(loadUsers)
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
.stat-row { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.stat-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.06);
}
.stat-value { font-size: 28px; font-weight: 700; color: var(--primary-orange); }
.stat-label { margin-top: 6px; color: #64748b; font-size: 14px; }
</style>
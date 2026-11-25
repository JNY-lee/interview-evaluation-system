<template>
  <el-container class="layout-wrapper">
    <el-aside width="220px" class="sidebar">
      <div class="logo">
        <span class="logo-dot"></span>
        <span class="logo-text">用户管理系统</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        class="side-menu"
        router
        background-color="#1e293b"
        text-color="#cbd5e1"
        active-text-color="#f97316"
      >
        <el-menu-item index="/home">
          <el-icon><HomeFilled /></el-icon>
          <span>首页</span>
        </el-menu-item>
        <el-menu-item v-if="userStore.isAdmin" index="/users">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="top-bar">
        <div class="page-crumb">{{ route.meta.title || '首页' }}</div>
        <div class="user-info">
          <el-tag :type="userStore.isAdmin ? 'warning' : 'primary'" effect="plain">
            {{ userStore.isAdmin ? '管理员' : '普通用户' }}
          </el-tag>
          <span class="user-name">{{ userStore.username }}</span>
          <el-button text @click="handleLogout">
            <el-icon><SwitchButton /></el-icon>
            退出登录
          </el-button>
        </div>
      </el-header>
      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { ElMessage } from 'element-plus'
import { HomeFilled, User, SwitchButton } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeMenu = computed(() => route.path)

const handleLogout = () => {
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.layout-wrapper { height: 100%; }
.sidebar { background: var(--cold-sidebar); display: flex; flex-direction: column; }
.logo {
  height: 64px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 20px;
  color: #fff;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}
.logo-dot { width: 10px; height: 10px; border-radius: 50%; background: var(--primary-orange); }
.logo-text { font-size: 16px; font-weight: 600; }
.side-menu { border-right: none; flex: 1; padding-top: 12px; }
.side-menu :deep(.el-menu-item) {
  height: 48px;
  line-height: 48px;
  border-left: 3px solid transparent;
}
.side-menu :deep(.el-menu-item.is-active) {
  background: rgba(249, 115, 22, 0.12);
  border-left-color: var(--primary-orange);
}
.top-bar {
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--border-cold);
  padding: 0 24px;
}
.page-crumb { font-size: 16px; font-weight: 600; color: #1e293b; }
.user-info { display: flex; align-items: center; gap: 12px; }
.user-name { color: var(--cold-text); font-size: 14px; }
.main-content { background: var(--cold-bg); padding: 24px; }
</style>
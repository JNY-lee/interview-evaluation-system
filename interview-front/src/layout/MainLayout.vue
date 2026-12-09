<template>
  <el-container class="layout-wrapper">
    <el-aside width="220px" class="sidebar">
      <div class="logo">
        <span class="logo-dot"></span>
        <span class="logo-text">智能面试评测</span>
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

        
        <template v-if="userStore.isTeacher">
          <el-menu-item index="/question-bank">
            <el-icon><Collection /></el-icon>
            <span>题库管理</span>
          </el-menu-item>
          <el-menu-item index="/students">
            <el-icon><UserFilled /></el-icon>
            <span>学生管理</span>
          </el-menu-item>
          <el-menu-item index="/class-report">
            <el-icon><DataAnalysis /></el-icon>
            <span>班级统计</span>
          </el-menu-item>
        </template>

        
        <template v-if="userStore.isStudent">
          <el-menu-item index="/interview">
            <el-icon><Microphone /></el-icon>
            <span>开始面试</span>
          </el-menu-item>
          <el-menu-item index="/history">
            <el-icon><Document /></el-icon>
            <span>我的记录</span>
          </el-menu-item>
        </template>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="top-bar">
        <div class="page-crumb">{{ route.meta.title || '首页' }}</div>
        <div class="user-info">
          <el-tag :type="userStore.isTeacher ? 'warning' : 'primary'" effect="plain">
            {{ userStore.isTeacher ? '教师' : '学生' }}
          </el-tag>
          <span class="user-name">{{ userStore.realName || userStore.username }}</span>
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
import {
  HomeFilled, Collection, DataAnalysis, Microphone, Document, SwitchButton, UserFilled
} from '@element-plus/icons-vue'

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
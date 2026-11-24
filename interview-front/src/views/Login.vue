<template>
  <div class="login-wrapper">
    <div class="login-card">
      <div class="login-header">
        <div class="logo-bar">
          <span class="logo-dot"></span>
          <h2>智能模拟面试评测系统</h2>
        </div>
        <p class="subtitle">Mock Interview Evaluation Platform</p>
      </div>

      <el-form ref="loginFormRef" :model="loginForm" :rules="rules" class="login-form" @keyup.enter="handleLogin">
        <el-form-item prop="username">
          <el-input v-model="loginForm.username" placeholder="登录账号" size="large" :prefix-icon="User" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="loginForm.password" type="password" placeholder="登录密码" size="large" :prefix-icon="Lock" show-password />
        </el-form-item>

        <el-button type="primary" size="large" class="login-btn" :loading="loading" @click="handleLogin">
          登 录
        </el-button>

        <div class="demo-tip">
          <p>测试账号：</p>
          <p>教师：teacher01 / 123456</p>
          <p>学生：student01 / 123456</p>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { User, Lock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()
const loginFormRef = ref()
const loading = ref(false)

const loginForm = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const handleLogin = async () => {
  await loginFormRef.value.validate()
  loading.value = true
  try {
    const res = await request.post('/user/login', loginForm)
    userStore.setUser(res)
    ElMessage.success('登录成功')
    router.push('/home')
  } catch (e) {
    // 拦截器已统一报错
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrapper {
  height: 100%;
  background: linear-gradient(135deg, #f1f5f9 0%, #e0e7ff 100%);
  display: flex;
  align-items: center;
  justify-content: center;
}

.login-card {
  width: 420px;
  background: #fff;
  border-radius: 16px;
  padding: 40px 36px;
  box-shadow: 0 10px 40px rgba(15, 23, 42, 0.1);
}

.login-header {
  text-align: center;
  margin-bottom: 32px;
}

.logo-bar {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  margin-bottom: 8px;
}

.logo-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: var(--primary-orange);
}

h2 {
  font-size: 20px;
  color: #1e293b;
}

.subtitle {
  color: #94a3b8;
  font-size: 13px;
  letter-spacing: 1px;
}

.login-form {
  margin-top: 20px;
}

.login-btn {
  width: 100%;
  background: var(--primary-orange);
  border-color: var(--primary-orange);
  height: 44px;
  font-size: 16px;
}

.login-btn:hover {
  background: var(--primary-orange-light);
  border-color: var(--primary-orange-light);
}

.demo-tip {
  margin-top: 24px;
  padding: 16px;
  background: #f8fafc;
  border-radius: 8px;
  color: #64748b;
  font-size: 13px;
  line-height: 1.8;
}
</style>

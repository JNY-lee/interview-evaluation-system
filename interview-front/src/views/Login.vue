<template>
  <div class="login-wrap">
    <div class="login-card">
      <h2 class="title">智能模拟面试评测系统</h2>
      <el-form :model="loginForm" label-width="80px">
        <el-form-item label="账号">
          <el-input v-model="loginForm.username" placeholder="请输入账号" @keyup.enter="handleLogin" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="请输入密码"
            show-password
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" class="login-btn" :loading="loading" @click="handleLogin">登录</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import request from '@/utils/request'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)

const loginForm = ref({ username: '', password: '' })

const handleLogin = async () => {
  if (!loginForm.value.username || !loginForm.value.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  loading.value = true
  try {
    // api.md #1：POST /auth/login → { code:200, message:'ok', data:{token,userId,username,realName,role} }
    const res = await request.post('/auth/login', loginForm.value)
    userStore.setUser(res.data)
    ElMessage.success('登录成功')
    router.push('/home')
  } catch (e) {
    // 错误提示已由响应拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrap {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #2c3e50, #405570);
}
.login-card {
  width: 420px;
  background: #fff;
  padding: 40px;
  border-radius: 12px;
}
.title {
  text-align: center;
  color: #e67722;
  margin-bottom: 30px;
}
.login-btn {
  width: 100%;
  background-color: #e67722;
  border-color: #e67722;
}
</style>
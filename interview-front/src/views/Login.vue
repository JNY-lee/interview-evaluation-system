<template>
  <div class="login-wrap">
    <div class="login-card">
      <h2 class="title">用户管理系统</h2>
      <el-form :model="loginForm" label-width="80px">
        <el-form-item label="账号">
          <el-input v-model="loginForm.username" placeholder="admin" @keyup.enter="handleLogin" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="admin"
            show-password
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" class="login-btn" :loading="loading" @click="handleLogin">登录</el-button>
        </el-form-item>
      </el-form>
      <p class="tip">测试账号：admin / admin</p>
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
    // 后端 POST /api/users/login 返回纯文本 JWT，不是 JSON。
    // transformResponse 保证 axios 原样返回字符串。
    const token = await request.post('/users/login', loginForm.value, {
      transformResponse: [data => data]
    })
    userStore.setToken(token)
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
.tip {
  margin-top: 16px;
  text-align: center;
  color: #94a3b8;
  font-size: 13px;
}
</style>
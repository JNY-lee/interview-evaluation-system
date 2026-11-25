<template>
  <div class="login-wrap">
    <div class="login-card">
      <h2 class="title">智能模拟面试评测系统</h2>
      <el-form ref="loginFormRef" :model="loginForm" label-width="80px">
        <el-form-item label="账号">
          <el-input v-model="loginForm.username" placeholder="teacher01 / student01"></el-input>
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="loginForm.password" type="password" placeholder="123456"></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" class="login-btn" @click="handleLogin">登录</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import request from '@/utils/request'

const router = useRouter()
const userStore = useUserStore()

const loginForm = ref({
  username: '',
  password: ''
})

const handleLogin = async () => {
  const res = await request.post('/auth/login', loginForm.value)
  // api.md登录返回 {token,userId,username,realName,role}
  userStore.setUser(res.data)
  router.push('/home')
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
  padding:40px;
  border-radius:12px;
}
.title {
  text-align:center;
  color:#e67722;
  margin-bottom:30px;
}
.login-btn {
  width:100%;
  background-color:#e67722;
  border-color:#e67722;
}
</style>

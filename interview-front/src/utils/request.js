import axios from 'axios'
import { ElMessage } from 'element-plus'

const service = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 请求拦截器：带上 Authorization: Bearer token
service.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  err => Promise.reject(err)
)

// 响应拦截器：
// 后端返回的是裸数据（字符串 / 对象 / Page），没有 {code,message,data} 包装，
// 因此这里直接返回 res.data，不能检查 data.code。
service.interceptors.response.use(
  res => res.data,
  err => {
    if (err.response && err.response.status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('username')
      localStorage.removeItem('role')
      location.href = '/#/login'
      ElMessage.warning('登录已失效，请重新登录')
    } else {
      const data = err.response?.data
      // 后端错误消息多为纯文本（如 "User already exists"）
      const msg = typeof data === 'string'
        ? data
        : (data?.message || err.message || '网络请求异常')
      ElMessage.error(msg)
    }
    return Promise.reject(err)
  }
)

export default service
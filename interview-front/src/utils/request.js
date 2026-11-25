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

// 响应拦截器，严格按照 api.md 契约 code/message
service.interceptors.response.use(
  res => {
    const data = res.data
    // api.md：200成功，其他业务码代表业务错误
    if (data.code !== 200) {
      ElMessage.error(data.message || '请求业务异常')
      // 业务层面401：未登录/token失效
      if (data.code === 401) {
        localStorage.removeItem('token')
        localStorage.removeItem('role')
        localStorage.removeItem('userId')
        localStorage.removeItem('username')
        localStorage.removeItem('realName')
        location.href = '/#/login'
      }
      return Promise.reject(new Error(data.message || '请求业务异常'))
    }
    return data
  },
  err => {
    // HTTP状态码401（token过期）
    if (err.response && err.response.status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('role')
      localStorage.removeItem('userId')
      localStorage.removeItem('username')
      localStorage.removeItem('realName')
      location.href = '/#/login'
      ElMessage.warning('登录已失效，请重新登录')
    } else {
      ElMessage.error(err.response?.data?.message || err.message || '网络请求异常')
    }
    return Promise.reject(err)
  }
)

export default service

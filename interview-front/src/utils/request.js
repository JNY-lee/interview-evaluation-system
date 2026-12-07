import axios from 'axios'
import { ElMessage } from 'element-plus'

const service = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 请求拦截器：统一携带 Authorization: Bearer <token>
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

// 清除登录态（业务 401 / HTTP 401 共用）
function clearLoginState() {
  ;['token', 'userId', 'username', 'realName', 'role', 'className']
    .forEach(key => localStorage.removeItem(key))
}

// 登录态失效：清空本地登录信息后整页重载，交给路由守卫统一跳登录页
function redirectToLogin() {
  clearLoginState()
  setTimeout(() => window.location.reload(), 300)
}

// 响应拦截器：严格按 docs/api.md 的 { code, message, data } 契约
// 报告接口 404 属于业务预期（这场还没评分），由页面自己展示空状态，不弹全局红条
const isSilent404 = (err) => {
  const status = err?.response?.status
  const url = err?.config?.url || ''
  return status === 404 && /\/interviews\/\d+\/report\/?$/.test(url)
}

// 登录接口的 401 属于"用户名或密码错误"，只弹后端 message，不清登录态、不跳登录页
const isLoginRequest = (url = '') => /\/auth\/login\/?$/.test(url)

service.interceptors.response.use(
  res => {
    const body = res.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code !== 200) {
        ElMessage.error(body.message || '请求失败')
        if (body.code === 401 && !isLoginRequest(res.config?.url)) {
          redirectToLogin()
        }
        return Promise.reject(new Error(body.message || '请求失败'))
      }
    }
    // 返回整个包装体，页面统一用 res.data 取业务数据
    return body
  },
  err => {
    if (err.response && err.response.status === 401) {
      if (isLoginRequest(err?.config?.url)) {
        // 登录接口：只弹后端返回的 message（如"用户名或密码错误"），不清登录态、不跳登录页
        ElMessage.error(err.response.data?.message || '登录失败')
      } else {
        ElMessage.warning('登录已失效，请重新登录')
        redirectToLogin()
      }
    } else if (isSilent404(err)) {
      // 报告未生成：交给报告页渲染空状态
    } else {
      const data = err.response?.data
      ElMessage.error(data?.message || err.message || '网络请求异常')
    }
    return Promise.reject(err)
  }
)

export default service
import { defineStore } from 'pinia'

// 后端登录只返回 JWT 字符串，token 里的 payload 含 sub(用户名) 和 role
function parseJwt(token) {
  try {
    const part = token.split('.')[1]
    const base64 = part.replace(/-/g, '+').replace(/_/g, '/')
    const json = decodeURIComponent(
      atob(base64)
        .split('')
        .map(c => '%' + c.charCodeAt(0).toString(16).padStart(2, '0'))
        .join('')
    )
    return JSON.parse(json)
  } catch (e) {
    return {}
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    role: Number(localStorage.getItem('role')) || 0,
    username: localStorage.getItem('username') || ''
  }),
  getters: {
    isAdmin: state => state.role === 1,
    isUser: state => state.role === 2
  },
  actions: {
    setToken(token) {
      this.token = token
      const payload = parseJwt(token)
      this.username = payload.sub || ''
      this.role = Number(payload.role) || 2
      localStorage.setItem('token', token)
      localStorage.setItem('username', this.username)
      localStorage.setItem('role', String(this.role))
    },
    logout() {
      this.token = ''
      this.role = 0
      this.username = ''
      localStorage.removeItem('token')
      localStorage.removeItem('username')
      localStorage.removeItem('role')
    }
  }
})
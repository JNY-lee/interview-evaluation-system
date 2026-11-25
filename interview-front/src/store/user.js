import { defineStore } from 'pinia'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    userId: Number(localStorage.getItem('userId')) || 0,
    role: Number(localStorage.getItem('role')) || 0,
    username: localStorage.getItem('username') || '',
    realName: localStorage.getItem('realName') || '',
    className: localStorage.getItem('className') || ''
  }),
  getters: {
    isTeacher: state => state.role === 1,
    isStudent: state => state.role === 2
  },
  actions: {
    // api.md #1 登录返回：{ token, userId, username, realName, role }
    setUser(info = {}) {
      this.token = info.token || ''
      this.userId = info.userId || 0
      this.role = info.role || 0
      this.username = info.username || ''
      this.realName = info.realName || ''
      this.className = info.className || ''
      localStorage.setItem('token', this.token)
      localStorage.setItem('userId', String(this.userId))
      localStorage.setItem('role', String(this.role))
      localStorage.setItem('username', this.username)
      localStorage.setItem('realName', this.realName)
      if (this.className) localStorage.setItem('className', this.className)
    },
    logout() {
      this.token = ''
      this.userId = 0
      this.role = 0
      this.username = ''
      this.realName = ''
      this.className = ''
      localStorage.clear()
    }
  }
})
import { defineStore } from 'pinia'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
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
    setUser(info) {
      this.token = info.token
      this.role = info.role
      this.username = info.username
      this.realName = info.realName
      this.className = info.className || ''
      localStorage.setItem('token', info.token)
      localStorage.setItem('role', info.role)
      localStorage.setItem('username', info.username)
      localStorage.setItem('realName', info.realName)
      if (info.className) localStorage.setItem('className', info.className)
    },
    logout() {
      this.token = ''
      this.role = 0
      this.username = ''
      this.realName = ''
      this.className = ''
      localStorage.clear()
    }
  }
})

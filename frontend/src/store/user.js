import { defineStore } from 'pinia'
export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    role: localStorage.getItem('role') || '',
    username: localStorage.getItem('username') || '',
    userId: Number(localStorage.getItem('userId') || 0)
  }),
  actions: {
    login(data, name) {
      this.token = data.token
      this.role = data.role
      this.userId = data.userId
      this.username = name
      localStorage.setItem('token', data.token)
      localStorage.setItem('role', data.role)
      localStorage.setItem('userId', String(data.userId))
      localStorage.setItem('username', name)
    },
    logout() {
      this.token = ''
      this.role = ''
      this.username = ''
      this.userId = 0
      localStorage.clear()
    }
  }
})

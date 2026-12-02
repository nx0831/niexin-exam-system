import { defineStore } from 'pinia'
export const useUserStore = defineStore('user', {
  state: () => ({ token: localStorage.getItem('token') || '', role: localStorage.getItem('role') || '', userId: null }),
  actions: {
    login(data) {
      this.token = data.token; this.role = data.role; this.userId = data.userId
      localStorage.setItem('token', data.token); localStorage.setItem('role', data.role)
    },
    logout() { this.token = ''; this.role = ''; localStorage.clear() }
  }
})

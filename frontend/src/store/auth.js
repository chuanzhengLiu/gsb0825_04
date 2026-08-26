import { defineStore } from 'pinia'
import api from '../api'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('innflow_token') || '',
    user: JSON.parse(localStorage.getItem('innflow_user') || 'null')
  }),
  getters: {
    isLoggedIn: (s) => !!s.token,
    isManager: (s) => s.user?.role === 'MANAGER',
    isCleaner: (s) => s.user?.role === 'CLEANER'
  },
  actions: {
    async login(username, password) {
      const resp = await api.post('/api/auth/login', { username, password })
      this.token = resp.token
      this.user = resp.user
      localStorage.setItem('innflow_token', resp.token)
      localStorage.setItem('innflow_user', JSON.stringify(resp.user))
    },
    async logout() {
      try {
        await api.post('/api/auth/logout')
      } catch (e) {
        // 忽略
      }
      this.token = ''
      this.user = null
      localStorage.removeItem('innflow_token')
      localStorage.removeItem('innflow_user')
    },
    restore() {
      this.token = localStorage.getItem('innflow_token') || ''
      this.user = JSON.parse(localStorage.getItem('innflow_user') || 'null')
    }
  }
})

import { defineStore } from 'pinia'

export const useAppStore = defineStore('app', {
  state: () => ({
    snackbar: { show: false, text: '', color: 'success' },
  }),
  actions: {
    toast(text, color = 'success') {
      this.snackbar = { show: true, text, color }
    },
    toastError(e) {
      this.toast((e && e.message) || String(e) || '操作失败', 'error')
    },
  },
})

import { defineStore } from 'pinia'

let seq = 0

export const useUiStore = defineStore('ui', {
  state: () => ({
    snackbar: { show: false, text: '', color: 'info', timeout: 3500 }
  }),
  actions: {
    notify(text, color = 'info') {
      this.snackbar = { show: true, text, color, timeout: 3500, key: ++seq }
    },
    success(text) {
      this.notify(text, 'success')
    },
    error(text) {
      this.notify(text, 'error')
    }
  }
})

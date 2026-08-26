import { createApp } from 'vue'
import { createPinia } from 'pinia'
import 'vuetify/styles'
import '@mdi/font/css/materialdesignicons.css'
import { createVuetify } from 'vuetify'
import * as components from 'vuetify/components'
import * as directives from 'vuetify/directives'
import App from './App.vue'
import router from './router'
import { useAuthStore } from './store/auth'

const vuetify = createVuetify({
  components,
  directives,
  theme: {
    defaultTheme: 'light',
    themes: {
      light: {
        colors: {
          primary: '#2E7D5B',
          secondary: '#6D8B74',
          accent: '#E07856'
        }
      }
    }
  }
})

const app = createApp(App)
app.use(createPinia())
useAuthStore().restore()
app.use(router)
app.use(vuetify)
app.mount('#app')

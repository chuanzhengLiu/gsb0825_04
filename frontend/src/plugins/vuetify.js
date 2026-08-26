import 'vuetify/styles'
import { createVuetify } from 'vuetify'
import { aliases, mdi } from 'vuetify/iconsets/mdi'

const innflowTheme = {
  dark: false,
  colors: {
    primary: '#2E7D32',
    secondary: '#558B2F',
    accent: '#8D6E63',
    available: '#43A047',
    booked: '#1E88E5',
    occupied: '#6A1B9A',
    pending: '#FB8C00',
    maintenance: '#757575',
    error: '#E53935',
    background: '#F5F7FA'
  }
}

export default createVuetify({
  theme: {
    defaultTheme: 'innflowTheme',
    themes: { innflowTheme }
  },
  icons: {
    defaultSet: 'mdi',
    aliases,
    sets: { mdi }
  }
})

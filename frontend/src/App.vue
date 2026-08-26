<script setup>
import { ref, watch } from 'vue'
import { useDisplay } from 'vuetify'
import { useAppStore } from './stores/app'

const app = useAppStore()
const { mobile } = useDisplay()
const drawer = ref(!mobile.value)
watch(mobile, (v) => { drawer.value = !v })

const navItems = [
  { title: '房态日历', icon: 'mdi-calendar-month', to: '/calendar' },
  { title: '订单管理', icon: 'mdi-clipboard-text-outline', to: '/orders' },
  { title: '清洁排班', icon: 'mdi-broom', to: '/cleaning' },
  { title: '检查清单', icon: 'mdi-format-list-checks', to: '/checklist' },
  { title: '异常上报', icon: 'mdi-alert-circle-outline', to: '/reports' },
  { title: '收入统计', icon: 'mdi-chart-bar', to: '/stats' },
  { title: '客人信息', icon: 'mdi-account-group-outline', to: '/guests' },
  { title: '房间管理', icon: 'mdi-bed-outline', to: '/rooms' },
]
</script>

<template>
  <v-app>
    <v-navigation-drawer v-model="drawer" :temporary="mobile">
      <v-list-item title="InnFlow" subtitle="民宿房态与清洁排班" class="py-3">
        <template #prepend>
          <v-icon color="primary" size="large">mdi-home-city-outline</v-icon>
        </template>
      </v-list-item>
      <v-divider />
      <v-list nav density="comfortable">
        <v-list-item
          v-for="item in navItems"
          :key="item.to"
          :to="item.to"
          :title="item.title"
          :prepend-icon="item.icon"
          rounded="lg"
        />
      </v-list>
    </v-navigation-drawer>

    <v-app-bar color="primary" density="comfortable">
      <v-app-bar-nav-icon @click="drawer = !drawer" />
      <v-app-bar-title>{{ $route.meta.title || 'InnFlow' }}</v-app-bar-title>
    </v-app-bar>

    <v-main>
      <v-container fluid class="pa-3 pa-md-5">
        <router-view />
      </v-container>
    </v-main>

    <v-snackbar v-model="app.snackbar.show" :color="app.snackbar.color" :timeout="3000" location="top">
      {{ app.snackbar.text }}
      <template #actions>
        <v-btn variant="text" icon="mdi-close" @click="app.snackbar.show = false" />
      </template>
    </v-snackbar>
  </v-app>
</template>

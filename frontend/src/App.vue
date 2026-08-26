<template>
  <v-app>
    <v-navigation-drawer v-model="drawer" v-if="!mobile" permanent>
      <v-list-item title="InnFlow" subtitle="民宿房态与清洁排班" class="py-4">
        <template #prepend>
          <v-icon color="primary" size="32">mdi-home-city</v-icon>
        </template>
      </v-list-item>
      <v-divider />
      <v-list nav density="compact">
        <v-list-item
          v-for="item in navItems"
          :key="item.to"
          :to="item.to"
          :prepend-icon="item.icon"
          :title="item.title"
        />
      </v-list>
    </v-navigation-drawer>

    <v-app-bar color="primary" density="comfortable">
      <v-app-bar-nav-icon v-if="!mobile" @click="drawer = !drawer" />
      <v-app-bar-title>{{ currentTitle }}</v-app-bar-title>
    </v-app-bar>

    <v-main>
      <v-container fluid class="pa-4">
        <router-view />
      </v-container>
    </v-main>

    <!-- 移动端底部导航，保洁员手机使用 -->
    <v-bottom-navigation v-if="mobile" grow color="primary">
      <v-btn to="/calendar"><v-icon>mdi-calendar</v-icon>房态</v-btn>
      <v-btn to="/cleaning"><v-icon>mdi-broom</v-icon>清洁</v-btn>
      <v-btn to="/issues"><v-icon>mdi-alert</v-icon>异常</v-btn>
    </v-bottom-navigation>
  </v-app>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useDisplay } from 'vuetify'
import { useRoute } from 'vue-router'

const { mobile } = useDisplay()
const route = useRoute()
const drawer = ref(true)

const navItems = [
  { to: '/calendar', icon: 'mdi-calendar-month', title: '房态日历' },
  { to: '/bookings', icon: 'mdi-book-open-variant', title: '订单管理' },
  { to: '/cleaning', icon: 'mdi-broom', title: '清洁排班' },
  { to: '/issues', icon: 'mdi-alert-circle', title: '房务异常' },
  { to: '/revenue', icon: 'mdi-chart-bar', title: '收入统计' },
  { to: '/guests', icon: 'mdi-account-group', title: '客人登记' },
  { to: '/rooms', icon: 'mdi-door', title: '房间管理' }
]

const currentTitle = computed(() => route.meta.title || 'InnFlow')
</script>

<template>
  <v-app v-if="auth.isLoggedIn">
    <v-navigation-drawer v-model="drawer" :rail="false" temporary>
      <template #prepend>
        <div class="d-flex align-center pa-4">
          <v-icon color="primary" size="28" class="mr-2">mdi-home-city</v-icon>
          <div>
            <div class="text-h6 font-weight-bold">InnFlow</div>
            <div class="text-caption text-medium-emphasis">民宿房态与清洁排班</div>
          </div>
        </div>
      </template>
      <v-list nav density="comfortable">
        <v-list-item
          v-for="item in visibleMenus"
          :key="item.path"
          :to="item.path"
          :prepend-icon="item.icon"
          :title="item.title"
          @click="drawer = false"
        />
      </v-list>
    </v-navigation-drawer>

    <v-app-bar flat color="primary" density="comfortable">
      <v-app-bar-nav-icon @click="drawer = !drawer" />
      <v-toolbar-title class="font-weight-medium">{{ currentTitle }}</v-toolbar-title>
      <v-spacer />
      <v-chip variant="tonal" color="white" class="mr-2" size="small">
        <v-icon start size="16">{{ auth.isManager ? 'mdi-account-tie' : 'mdi-account-hard-hat' }}</v-icon>
        {{ auth.user?.realName }} · {{ auth.isManager ? '店长' : '保洁员' }}
      </v-chip>
      <v-btn icon variant="text" @click="onLogout">
        <v-icon>mdi-logout</v-icon>
      </v-btn>
    </v-app-bar>

    <v-main>
      <v-container fluid class="py-4">
        <router-view />
      </v-container>
    </v-main>

    <v-snackbar v-model="ui.snackbar.show" :color="ui.snackbar.color" :timeout="ui.snackbar.timeout" location="top">
      {{ ui.snackbar.text }}
    </v-snackbar>
  </v-app>

  <v-app v-else>
    <v-main>
      <router-view />
    </v-main>
  </v-app>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from './store/auth'
import { useUiStore } from './store/ui'

const auth = useAuthStore()
const ui = useUiStore()
const route = useRoute()
const router = useRouter()
const drawer = ref(false)

const menus = [
  { path: '/calendar', title: '房态日历', icon: 'mdi-calendar-month' },
  { path: '/orders', title: '订单管理', icon: 'mdi-clipboard-list', manager: true },
  { path: '/cleaning', title: '清洁排班', icon: 'mdi-broom', manager: true },
  { path: '/my-tasks', title: '我的清洁任务', icon: 'mdi-clipboard-check', cleaner: true },
  { path: '/exceptions', title: '房务异常', icon: 'mdi-alert-circle' },
  { path: '/stats', title: '收入统计', icon: 'mdi-chart-line', manager: true },
  { path: '/guests', title: '客人登记', icon: 'mdi-account-group', manager: true },
  { path: '/settings', title: '基础设置', icon: 'mdi-cog', manager: true }
]

const visibleMenus = computed(() =>
  menus.filter((m) => {
    if (m.manager) return auth.isManager
    if (m.cleaner) return auth.isCleaner
    return true
  })
)

const currentTitle = computed(() => route.meta.title || 'InnFlow')

async function onLogout() {
  await auth.logout()
  router.push('/login')
}
</script>

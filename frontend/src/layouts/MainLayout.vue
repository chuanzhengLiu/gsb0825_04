<template>
  <v-app>
    <v-navigation-drawer v-model="drawer" :rail="rail" permanent @update:model-value="drawer = $event">
      <v-list-item
        prepend-avatar="🏨"
        title="InnFlow"
        subtitle="民宿管理系统"
        class="pl-3"
      >
        <template #append>
          <v-btn variant="text" icon="mdi-chevron-left" @click="rail = !rail" />
        </template>
      </v-list-item>
      <v-divider />
      <v-list nav density="comfortable">
        <v-list-item
          v-for="item in menuItems"
          :key="item.to"
          :to="item.to"
          :prepend-icon="item.icon"
          :title="item.title"
          color="primary"
          rounded="lg"
          class="mx-2 my-1"
        />
      </v-list>
      <template #append>
        <div class="pa-4 text-caption text-medium-emphasis">
          <div v-if="!rail">© 2026 InnFlow</div>
        </div>
      </template>
    </v-navigation-drawer>

    <v-app-bar flat color="white" border="bottom">
      <v-app-bar-nav-icon @click="drawer = !drawer" />
      <v-app-bar-title class="text-subtitle-1 font-weight-medium">
        {{ currentTitle }}
      </v-app-bar-title>
      <v-spacer />
      <v-btn variant="text" prepend-icon="mdi-broom" to="/cleaning" class="mr-2">
        保洁入口
      </v-btn>
      <v-chip color="primary" variant="tonal" prepend-icon="mdi-account-circle">
        店长
      </v-chip>
    </v-app-bar>

    <v-main>
      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </v-main>
  </v-app>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const drawer = ref(true)
const rail = ref(false)

const menuItems = [
  { to: '/dashboard', title: '工作台', icon: 'mdi-view-dashboard' },
  { to: '/calendar', title: '房态日历', icon: 'mdi-calendar-month' },
  { to: '/bookings', title: '订单管理', icon: 'mdi-clipboard-list' },
  { to: '/cleaning', title: '清洁排班', icon: 'mdi-broom' },
  { to: '/exceptions', title: '房务异常', icon: 'mdi-alert-circle' },
  { to: '/work-orders', title: '维修工单', icon: 'mdi-clipboard-wrench' },
  { to: '/revenue', title: '收入统计', icon: 'mdi-chart-line' },
  { to: '/guests', title: '客人信息', icon: 'mdi-account-group' },
  { to: '/settings', title: '基础设置', icon: 'mdi-cog' }
]

const currentTitle = computed(() => route.meta.title || 'InnFlow')
</script>

<style scoped>
.fade-enter-active, .fade-leave-active {
  transition: opacity 0.15s ease;
}
.fade-enter-from, .fade-leave-to {
  opacity: 0;
}
</style>

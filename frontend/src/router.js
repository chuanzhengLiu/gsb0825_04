import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', component: () => import('./views/LoginView.vue'), meta: { public: true } },
  { path: '/', redirect: '/calendar' },
  { path: '/calendar', component: () => import('./views/CalendarView.vue'), meta: { title: '房态日历', icon: 'mdi-calendar-month' } },
  { path: '/orders', component: () => import('./views/OrdersView.vue'), meta: { title: '订单管理', icon: 'mdi-clipboard-list', manager: true } },
  { path: '/cleaning', component: () => import('./views/CleaningView.vue'), meta: { title: '清洁排班', icon: 'mdi-broom', manager: true } },
  { path: '/my-tasks', component: () => import('./views/MyTasksView.vue'), meta: { title: '我的清洁任务', icon: 'mdi-clipboard-check', cleaner: true } },
  { path: '/tasks/:id', component: () => import('./views/TaskDetailView.vue'), meta: { title: '清洁检查清单', icon: 'mdi-checkbox-marked' } },
  { path: '/exceptions', component: () => import('./views/ExceptionsView.vue'), meta: { title: '房务异常', icon: 'mdi-alert-circle' } },
  { path: '/stats', component: () => import('./views/StatsView.vue'), meta: { title: '收入统计', icon: 'mdi-chart-line', manager: true } },
  { path: '/guests', component: () => import('./views/GuestsView.vue'), meta: { title: '客人登记', icon: 'mdi-account-group', manager: true } },
  { path: '/settings', component: () => import('./views/SettingsView.vue'), meta: { title: '基础设置', icon: 'mdi-cog', manager: true } }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const token = localStorage.getItem('innflow_token')
  const user = JSON.parse(localStorage.getItem('innflow_user') || 'null')
  if (!to.meta.public && !token) {
    return { path: '/login' }
  }
  if (to.meta.manager && user?.role !== 'MANAGER') {
    return { path: user?.role === 'CLEANER' ? '/my-tasks' : '/calendar' }
  }
  if (to.meta.cleaner && user?.role !== 'CLEANER' && user?.role !== 'MANAGER') {
    return { path: '/calendar' }
  }
  if (to.path === '/login' && token) {
    return { path: '/' }
  }
  return true
})

export default router

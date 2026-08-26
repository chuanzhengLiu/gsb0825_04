import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    children: [
      { path: '', redirect: '/dashboard' },
      { path: 'dashboard', name: 'dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '工作台', icon: 'mdi-view-dashboard' } },
      { path: 'calendar', name: 'calendar', component: () => import('../views/RoomCalendar.vue'), meta: { title: '房态日历', icon: 'mdi-calendar-month' } },
      { path: 'bookings', name: 'bookings', component: () => import('../views/Bookings.vue'), meta: { title: '订单管理', icon: 'mdi-clipboard-list' } },
      { path: 'cleaning', name: 'cleaning', component: () => import('../views/CleaningSchedule.vue'), meta: { title: '清洁排班', icon: 'mdi-broom' } },
      { path: 'checklist/:taskId', name: 'checklist', component: () => import('../views/Checklist.vue'), meta: { title: '清洁检查清单', icon: 'mdi-check-circle', mobile: true } },
      { path: 'exceptions', name: 'exceptions', component: () => import('../views/Exceptions.vue'), meta: { title: '房务异常', icon: 'mdi-alert-circle' } },
      { path: 'work-orders', name: 'work-orders', component: () => import('../views/WorkOrders.vue'), meta: { title: '维修工单', icon: 'mdi-clipboard-wrench' } },
      { path: 'revenue', name: 'revenue', component: () => import('../views/Revenue.vue'), meta: { title: '收入统计', icon: 'mdi-chart-line' } },
      { path: 'guests', name: 'guests', component: () => import('../views/Guests.vue'), meta: { title: '客人信息', icon: 'mdi-account-group' } },
      { path: 'settings', name: 'settings', component: () => import('../views/Settings.vue'), meta: { title: '基础设置', icon: 'mdi-cog' } }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.afterEach((to) => {
  document.title = `${to.meta.title || 'InnFlow'} - InnFlow 民宿管理`
})

export default router

import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/', redirect: '/calendar' },
  { path: '/calendar', name: 'calendar', component: () => import('../views/CalendarView.vue'), meta: { title: '房态日历' } },
  { path: '/orders', name: 'orders', component: () => import('../views/OrdersView.vue'), meta: { title: '订单管理' } },
  { path: '/cleaning', name: 'cleaning', component: () => import('../views/CleaningView.vue'), meta: { title: '清洁排班' } },
  { path: '/checklist', name: 'checklist', component: () => import('../views/ChecklistView.vue'), meta: { title: '检查清单' } },
  { path: '/reports', name: 'reports', component: () => import('../views/ReportsView.vue'), meta: { title: '异常上报' } },
  { path: '/stats', name: 'stats', component: () => import('../views/StatsView.vue'), meta: { title: '收入统计' } },
  { path: '/guests', name: 'guests', component: () => import('../views/GuestsView.vue'), meta: { title: '客人信息' } },
  { path: '/rooms', name: 'rooms', component: () => import('../views/RoomsView.vue'), meta: { title: '房间管理' } },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.afterEach((to) => {
  document.title = `${to.meta.title || ''} - InnFlow`
})

export default router

import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/', redirect: '/calendar' },
  { path: '/calendar', name: 'calendar', component: () => import('../views/CalendarView.vue'), meta: { title: '房态日历' } },
  { path: '/bookings', name: 'bookings', component: () => import('../views/BookingsView.vue'), meta: { title: '订单管理' } },
  { path: '/cleaning', name: 'cleaning', component: () => import('../views/CleaningView.vue'), meta: { title: '清洁排班' } },
  { path: '/checklist/:taskId', name: 'checklist', component: () => import('../views/ChecklistView.vue'), meta: { title: '清洁检查', mobile: true } },
  { path: '/issues', name: 'issues', component: () => import('../views/IssuesView.vue'), meta: { title: '房务异常' } },
  { path: '/revenue', name: 'revenue', component: () => import('../views/RevenueView.vue'), meta: { title: '收入统计' } },
  { path: '/guests', name: 'guests', component: () => import('../views/GuestsView.vue'), meta: { title: '客人登记' } },
  { path: '/rooms', name: 'rooms', component: () => import('../views/RoomsView.vue'), meta: { title: '房间管理' } }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router

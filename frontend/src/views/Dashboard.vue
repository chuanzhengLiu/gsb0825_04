<template>
  <div class="page-container">
    <div class="page-title">工作台</div>
    <div class="page-subtitle">{{ today }} · 今日房态与运营概览</div>

    <v-row>
      <v-col cols="6" md="3" v-for="card in statCards" :key="card.label">
        <v-card :color="card.color" variant="tonal" rounded="lg" class="pa-4">
          <div class="d-flex align-center">
            <v-icon size="32" :color="card.color">{{ card.icon }}</v-icon>
            <div class="ml-3">
              <div class="text-h5 font-weight-bold">{{ card.value }}</div>
              <div class="text-caption">{{ card.label }}</div>
            </div>
          </div>
        </v-card>
      </v-col>
    </v-row>

    <v-row>
      <v-col cols="12" md="8">
        <v-card rounded="lg">
          <v-card-title class="text-subtitle-1 font-weight-bold">
            <v-icon start>mdi-bed-empty</v-icon>今日房态分布
          </v-card-title>
          <v-card-text>
            <v-row dense>
              <v-col cols="6" md="4" v-for="s in roomStatusBreakdown" :key="s.key">
                <v-card variant="flat" :color="s.bg" class="pa-3 text-center">
                  <div class="text-h5 font-weight-bold white--text">{{ s.value }}</div>
                  <div class="text-caption white--text">{{ s.label }}</div>
                </v-card>
              </v-col>
            </v-row>
          </v-card-text>
        </v-card>
      </v-col>

      <v-col cols="12" md="4">
        <v-card rounded="lg" class="h-100">
          <v-card-title class="text-subtitle-1 font-weight-bold">
            <v-icon start>mdi-broom</v-icon>清洁任务
          </v-card-title>
          <v-card-text>
            <div class="d-flex justify-space-between mb-2">
              <span class="text-body-2">待处理清洁任务</span>
              <v-chip color="warning" variant="tonal" size="small">{{ stats.pendingCleaningTasks || 0 }}</v-chip>
            </div>
            <div class="d-flex justify-space-between mb-2">
              <span class="text-body-2">未分配任务</span>
              <v-chip color="error" variant="tonal" size="small">{{ stats.unassignedCleaningTasks || 0 }}</v-chip>
            </div>
            <div class="d-flex justify-space-between mb-2">
              <span class="text-body-2">未处理异常</span>
              <v-chip color="error" variant="tonal" size="small">{{ stats.openExceptions || 0 }}</v-chip>
            </div>
            <div class="d-flex justify-space-between mb-2">
              <span class="text-body-2">待处理维修工单</span>
              <v-chip color="error" variant="tonal" size="small">{{ stats.pendingWorkOrders || 0 }}</v-chip>
            </div>
            <v-btn block color="primary" class="mt-3 mb-2" prepend-icon="mdi-calendar-check" to="/cleaning">
              前往清洁排班
            </v-btn>
            <v-btn block color="warning" variant="tonal" prepend-icon="mdi-clipboard-wrench" to="/work-orders">
              前往维修工单
            </v-btn>
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>

    <v-card rounded="lg" class="mt-4">
      <v-card-title class="text-subtitle-1 font-weight-bold">
        <v-icon start>mdi-lightning-bolt</v-icon>快捷操作
      </v-card-title>
      <v-card-text>
        <v-btn color="primary" prepend-icon="mdi-calendar-month" to="/calendar" class="mr-3 mt-2">查看房态日历</v-btn>
        <v-btn color="success" prepend-icon="mdi-plus-circle" @click="$router.push('/bookings')" class="mr-3 mt-2">录入新订单</v-btn>
        <v-btn color="warning" prepend-icon="mdi-alert" to="/exceptions" class="mr-3 mt-2">上报异常</v-btn>
        <v-btn color="info" prepend-icon="mdi-chart-pie" to="/revenue" class="mt-2">查看收入统计</v-btn>
      </v-card-text>
    </v-card>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import dayjs from 'dayjs'
import { api } from '../api'

const stats = ref({})
const today = dayjs().format('YYYY年MM月DD日 dddd')

const statCards = computed(() => [
  { label: '总房间数', value: stats.value.totalRooms || 0, icon: 'mdi-door', color: 'primary' },
  { label: '今日入住', value: stats.value.occupiedRooms || 0, icon: 'mdi-bed', color: 'occupied' },
  { label: '待清洁', value: stats.value.pendingCleaningRooms || 0, icon: 'mdi-broom', color: 'warning' },
  { label: '维护中', value: stats.value.maintenanceRooms || 0, icon: 'mdi-tools', color: 'grey' }
])

const roomStatusBreakdown = computed(() => [
  { key: 'available', label: '空闲', value: stats.value.availableRooms || 0, bg: '#43A047' },
  { key: 'occupied', label: '入住中', value: stats.value.occupiedRooms || 0, bg: '#6A1B9A' },
  { key: 'booked', label: '已预订', value: stats.value.todayBookings || 0, bg: '#1E88E5' },
  { key: 'pending', label: '待清洁', value: stats.value.pendingCleaningRooms || 0, bg: '#FB8C00' },
  { key: 'maintenance', label: '维护中', value: stats.value.maintenanceRooms || 0, bg: '#757575' },
  { key: 'checkin', label: '今日入住数', value: stats.value.todayCheckIns || 0, bg: '#00897B' }
])

onMounted(async () => {
  try {
    stats.value = await api.dashboard.stats()
  } catch (e) {
    console.error(e)
  }
})
</script>

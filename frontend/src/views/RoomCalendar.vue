<template>
  <div class="page-container">
    <div class="page-title">房态日历</div>
    <div class="page-subtitle">可视化查看每间房每日房态，点击单元格查看订单详情</div>

    <v-card rounded="lg" class="mb-4">
      <v-card-text class="d-flex align-center flex-wrap ga-3 py-3">
        <v-btn icon="mdi-chevron-left" variant="tonal" @click="prevWeek" />
        <v-btn icon="mdi-chevron-right" variant="tonal" @click="nextWeek" />
        <v-btn variant="tonal" @click="goToday" class="ml-1">今天</v-btn>
        <v-select
          v-model="rangeDays"
          :items="rangeOptions"
          density="comfortable"
          variant="outlined"
          hide-details
          style="max-width: 130px"
          class="ml-2"
        />
        <div class="text-subtitle-1 font-weight-medium ml-3">
          {{ startDate.format('YYYY-MM-DD') }} ~ {{ endDate.format('YYYY-MM-DD') }}
        </div>
        <v-spacer />
        <v-chip v-for="legend in legends" :key="legend.key"
          :color="legend.color" variant="flat" size="small" class="mr-1" label>
          {{ legend.label }}
        </v-chip>
      </v-card-text>
    </v-card>

    <v-card rounded="lg">
      <div class="table-scroll">
        <table class="calendar-table">
          <thead>
            <tr>
              <th class="room-th">房间</th>
              <th v-for="d in dates" :key="d.format('YYYY-MM-DD')" class="date-th"
                :class="{ 'today-col': d.isSame(dayjs(), 'day') }">
                <div class="text-caption">{{ d.format('ddd') }}</div>
                <div class="font-weight-bold">{{ d.format('MM/DD') }}</div>
              </th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="room in calendar" :key="room.roomId">
              <td class="room-td">
                <div class="font-weight-medium">{{ room.roomNumber }}</div>
                <div class="text-caption text-medium-emphasis">{{ room.roomName }}</div>
                <div class="text-caption text-medium-emphasis">{{ room.roomTypeName }}</div>
              </td>
              <td v-for="day in room.days" :key="day.date" class="date-td">
                <div
                  class="status-cell"
                  :class="bgClass(day.status)"
                  @click="onCellClick(room, day)"
                >
                  <span class="font-weight-medium">{{ statusLabel(day.status) }}</span>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <v-empty-state v-if="calendar.length === 0" icon="mdi-calendar" text="暂无房间数据，请先在基础设置中添加房间" />
    </v-card>

    <v-dialog v-model="detailOpen" max-width="520">
      <v-card v-if="selectedDay">
        <v-card-title>
          <v-icon start>{{ iconForStatus(selectedDay.status) }}</v-icon>
          {{ selectedRoom?.roomName }} ({{ selectedDay.date }})
        </v-card-title>
        <v-card-text>
          <v-list density="compact">
            <v-list-item>
              <template #prepend><v-icon>mdi-tag</v-icon></template>
              <v-list-item-title>房态：{{ statusLabel(selectedDay.status) }}</v-list-item-title>
            </v-list-item>
            <v-list-item v-if="selectedDay.orderNo">
              <template #prepend><v-icon>mdi-receipt</v-icon></template>
              <v-list-item-title>订单号：{{ selectedDay.orderNo }}</v-list-item-title>
            </v-list-item>
            <v-list-item v-if="selectedDay.channel">
              <template #prepend><v-icon>mdi-web</v-icon></template>
              <v-list-item-title>渠道：{{ channelLabel(selectedDay.channel) }}</v-list-item-title>
            </v-list-item>
            <v-list-item v-if="selectedDay.guestName">
              <template #prepend><v-icon>mdi-account</v-icon></template>
              <v-list-item-title>客人：{{ selectedDay.guestName }}</v-list-item-title>
            </v-list-item>
            <v-list-item v-if="selectedDay.cleaningStatus">
              <template #prepend><v-icon>mdi-broom</v-icon></template>
              <v-list-item-title>
                清洁：{{ taskStatusLabel(selectedDay.cleaningStatus) }}
                <span v-if="selectedDay.cleanerName">（{{ selectedDay.cleanerName }}）</span>
              </v-list-item-title>
            </v-list-item>
            <v-list-item v-if="selectedDay.maintenance">
              <template #prepend><v-icon>mdi-tools</v-icon></template>
              <v-list-item-title>房间维护中</v-list-item-title>
            </v-list-item>
          </v-list>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="detailOpen = false">关闭</v-btn>
          <v-btn color="primary" variant="flat" v-if="selectedDay.bookingId"
            @click="detailOpen = false; $router.push('/bookings')">查看订单</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import dayjs from 'dayjs'
import { api, STATUS_LABELS, CHANNEL_LABELS, TASK_STATUS_LABELS } from '../api'

const startDate = ref(dayjs().startOf('week'))
const rangeDays = ref(14)
const rangeOptions = [7, 14, 21, 30]
const calendar = ref([])
const detailOpen = ref(false)
const selectedRoom = ref(null)
const selectedDay = ref(null)

const endDate = computed(() => startDate.value.add(rangeDays.value - 1, 'day'))
const dates = computed(() => {
  const arr = []
  for (let i = 0; i < rangeDays.value; i++) {
    arr.push(startDate.value.add(i, 'day'))
  }
  return arr
})

const legends = [
  { key: 'AVAILABLE', label: '空闲', color: '#43A047' },
  { key: 'BOOKED', label: '已订', color: '#1E88E5' },
  { key: 'OCCUPIED', label: '入住中', color: '#6A1B9A' },
  { key: 'PENDING_CLEANING', label: '待清洁', color: '#FB8C00' },
  { key: 'MAINTENANCE', label: '维护中', color: '#757575' }
]

async function loadCalendar() {
  try {
    calendar.value = await api.bookings.calendar({
      start: startDate.value.format('YYYY-MM-DD'),
      end: endDate.value.format('YYYY-MM-DD')
    })
  } catch (e) {
    console.error(e)
  }
}

function prevWeek() { startDate.value = startDate.value.subtract(rangeDays.value, 'day') }
function nextWeek() { startDate.value = startDate.value.add(rangeDays.value, 'day') }
function goToday() { startDate.value = dayjs().startOf('week') }

function bgClass(status) {
  return {
    AVAILABLE: 'bg-available',
    BOOKED: 'bg-booked',
    OCCUPIED: 'bg-occupied',
    PENDING_CLEANING: 'bg-pending',
    MAINTENANCE: 'bg-maintenance'
  }[status] || 'bg-available'
}
function statusLabel(s) { return STATUS_LABELS[s] || s }
function channelLabel(c) { return CHANNEL_LABELS[c] || c }
function taskStatusLabel(s) { return TASK_STATUS_LABELS[s] || s }
function iconForStatus(s) {
  return {
    AVAILABLE: 'mdi-check-circle',
    BOOKED: 'mdi-bookmark',
    OCCUPIED: 'mdi-bed',
    PENDING_CLEANING: 'mdi-broom',
    MAINTENANCE: 'mdi-tools'
  }[s] || 'mdi-information'
}

function onCellClick(room, day) {
  selectedRoom.value = room
  selectedDay.value = day
  detailOpen.value = true
}

watch([startDate, rangeDays], loadCalendar)
onMounted(loadCalendar)
</script>

<style scoped>
.table-scroll {
  overflow-x: auto;
}
.calendar-table {
  width: 100%;
  border-collapse: separate;
  border-spacing: 4px;
  table-layout: fixed;
}
.calendar-table th, .calendar-table td {
  padding: 4px;
  text-align: center;
  vertical-align: middle;
}
.room-th {
  width: 130px;
  min-width: 130px;
  position: sticky;
  left: 0;
  background: #fff;
  z-index: 2;
}
.date-th {
  min-width: 72px;
  font-size: 12px;
  color: #555;
}
.today-col {
  background: #E8F5E9;
  border-radius: 6px;
}
.room-td {
  position: sticky;
  left: 0;
  background: #fff;
  z-index: 2;
  border-bottom: 1px solid #f0f0f0;
  text-align: left;
  padding-left: 10px;
}
.date-td {
  min-width: 72px;
}
@media (max-width: 600px) {
  .room-th, .room-td { width: 90px; min-width: 90px; }
  .date-th, .date-td { min-width: 52px; }
}
</style>

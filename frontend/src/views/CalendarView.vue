<script setup>
import { computed, onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import api from '../api'
import { useAppStore } from '../stores/app'
import { DAY_STATUS, dayStatus } from '../utils/dicts'
import BookingFormDialog from '../components/BookingFormDialog.vue'
import BookingDetailDialog from '../components/BookingDetailDialog.vue'

const app = useAppStore()
const WEEKDAYS = ['日', '一', '二', '三', '四', '五', '六']

const startDate = ref(dayjs().format('YYYY-MM-DD'))
const dayCount = ref(14)
const rows = ref([])
const rooms = ref([])
const bookingMap = ref({})
const loading = ref(false)

const dates = computed(() =>
  Array.from({ length: dayCount.value }, (_, i) => dayjs(startDate.value).add(i, 'day')),
)
const today = dayjs().format('YYYY-MM-DD')

async function load() {
  loading.value = true
  try {
    const start = startDate.value
    const end = dayjs(startDate.value).add(dayCount.value - 1, 'day').format('YYYY-MM-DD')
    const [cal, orders, roomList] = await Promise.all([
      api.get('/calendar', { params: { start, end } }),
      api.get('/orders', { params: { start, end } }).catch(() => []),
      api.get('/rooms').catch(() => []),
    ])
    rows.value = cal || []
    rooms.value = roomList || []
    const map = {}
    for (const o of orders || []) map[o.id] = o
    bookingMap.value = map
  } catch (e) {
    app.toastError(e)
  } finally {
    loading.value = false
  }
}

function shift(n) {
  startDate.value = dayjs(startDate.value).add(n * dayCount.value, 'day').format('YYYY-MM-DD')
  load()
}
function goToday() {
  startDate.value = dayjs().format('YYYY-MM-DD')
  load()
}
function onRangeChange() {
  load()
}

function cellOf(row, date) {
  const d = date.format('YYYY-MM-DD')
  return (row.days || []).find((x) => x.date === d) || { date: d, status: 'VACANT' }
}

// 新建订单（点击空格）
const formOpen = ref(false)
const preset = ref(null)
function openCreate(row, cell) {
  preset.value = { roomId: row.roomId, checkInDate: cell.date }
  editing.value = null
  formOpen.value = true
}
const editing = ref(null)

// 订单详情（点击占用格）
const detailOpen = ref(false)
const currentBooking = ref(null)
function openDetail(cell) {
  const b = bookingMap.value[cell.bookingId]
  currentBooking.value = b || { id: cell.bookingId }
  detailOpen.value = true
}

function onCellClick(row, cell) {
  if (cell.status === 'VACANT' && !row.maintenance) openCreate(row, cell)
  else if (cell.bookingId) openDetail(cell)
}

onMounted(load)
</script>

<template>
  <div>
    <!-- 工具栏 -->
    <div class="d-flex flex-wrap align-center ga-2 mb-3">
      <v-btn icon="mdi-chevron-left" variant="tonal" size="small" @click="shift(-1)" />
      <v-btn variant="tonal" size="small" @click="goToday">今天</v-btn>
      <v-btn icon="mdi-chevron-right" variant="tonal" size="small" @click="shift(1)" />
      <v-text-field
        v-model="startDate"
        type="date"
        label="起始日期"
        density="compact"
        hide-details
        style="max-width: 170px"
        @change="onRangeChange"
      />
      <v-select
        v-model="dayCount"
        :items="[7, 14, 21, 30]"
        label="天数"
        density="compact"
        hide-details
        style="max-width: 100px"
        @update:model-value="onRangeChange"
      />
      <v-btn color="primary" prepend-icon="mdi-plus" @click="preset = null; editing = null; formOpen = true">
        新建订单
      </v-btn>
      <v-spacer />
      <!-- 图例 -->
      <div class="d-flex flex-wrap ga-2">
        <v-chip
          v-for="(s, key) in DAY_STATUS"
          :key="key"
          size="small"
          label
          :style="{ backgroundColor: s.color, color: '#fff' }"
        >{{ s.text }}</v-chip>
      </div>
    </div>

    <v-progress-linear v-if="loading" indeterminate class="mb-2" />

    <!-- 房态网格 -->
    <div class="cal-wrap">
      <table class="cal-table">
        <thead>
          <tr>
            <th class="room-col">房间</th>
            <th
              v-for="d in dates"
              :key="d.format('YYYY-MM-DD')"
              :class="{ today: d.format('YYYY-MM-DD') === today }"
            >
              <div>{{ d.format('MM-DD') }}</div>
              <div class="weekday">周{{ WEEKDAYS[d.day()] }}</div>
            </th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.roomId">
            <td class="room-col">
              <div class="d-flex align-center">
                <div>
                  <div class="font-weight-medium">{{ row.roomName }}</div>
                  <div class="text-caption text-medium-emphasis">{{ row.roomType }}</div>
                </div>
                <v-chip v-if="row.maintenance" size="x-small" color="grey" class="ml-1" label>维护</v-chip>
              </div>
            </td>
            <td
              v-for="d in dates"
              :key="d.format('YYYY-MM-DD')"
              class="cal-cell"
              :class="{ clickable: true }"
              :style="{ backgroundColor: dayStatus(cellOf(row, d).status).color }"
              :title="`${row.roomName} ${d.format('YYYY-MM-DD')} ${dayStatus(cellOf(row, d).status).text}`"
              @click="onCellClick(row, cellOf(row, d))"
            >
              <span v-if="cellOf(row, d).status === 'MAINTENANCE'" class="cell-icon">🔧</span>
            </td>
          </tr>
          <tr v-if="!rows.length && !loading">
            <td :colspan="dayCount + 1" class="text-center text-medium-emphasis py-6">暂无房间数据</td>
          </tr>
        </tbody>
      </table>
    </div>
    <div class="text-caption text-medium-emphasis mt-2">
      点击空格可新建订单；点击占用格查看订单详情并办理入住/退房/取消。
    </div>

    <BookingFormDialog
      v-model="formOpen"
      :rooms="rooms.length ? rooms : rows.map((r) => ({ id: r.roomId, name: r.roomName, roomType: r.roomType }))"
      :booking="editing"
      :preset="preset"
      @saved="load"
    />
    <BookingDetailDialog v-model="detailOpen" :booking="currentBooking" @changed="load" />
  </div>
</template>

<style scoped>
.cal-wrap {
  overflow-x: auto;
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  background: #fff;
}
.cal-table {
  border-collapse: separate;
  border-spacing: 2px;
  min-width: 100%;
}
.cal-table th,
.cal-table td {
  padding: 4px 6px;
  text-align: center;
  font-size: 12px;
  white-space: nowrap;
}
.cal-table th {
  background: #f5f5f5;
  border-radius: 4px;
  font-weight: 500;
}
.cal-table th.today {
  background: #bbdefb;
}
.weekday {
  font-size: 11px;
  color: #757575;
}
.room-col {
  position: sticky;
  left: 0;
  z-index: 3;
  background: #fff;
  min-width: 110px;
  max-width: 150px;
  text-align: left !important;
  box-shadow: 2px 0 4px rgba(0, 0, 0, 0.06);
}
th.room-col {
  background: #f5f5f5;
  z-index: 4;
}
.cal-cell {
  min-width: 44px;
  height: 38px;
  border-radius: 4px;
  cursor: pointer;
  transition: transform 0.1s, opacity 0.1s;
}
.cal-cell:hover {
  opacity: 0.8;
  transform: scale(1.05);
}
.cell-icon {
  font-size: 13px;
}
</style>

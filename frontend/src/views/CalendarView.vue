<template>
  <div>
    <v-card flat>
      <v-card-text>
        <div class="d-flex align-center flex-wrap ga-2 mb-3">
          <v-btn variant="tonal" prepend-icon="mdi-chevron-left" @click="shift(-7)">上周</v-btn>
          <v-btn variant="tonal" @click="goToday">今天</v-btn>
          <v-btn variant="tonal" append-icon="mdi-chevron-right" @click="shift(7)">下周</v-btn>
          <div class="text-subtitle-1 font-weight-medium ml-2">
            {{ data.start }} ~ {{ data.end }}
          </div>
          <v-spacer />
          <v-btn color="primary" prepend-icon="mdi-plus" variant="flat" @click="openNew(null)">录入订单</v-btn>
        </div>

        <div class="d-flex flex-wrap ga-3 mb-3">
          <div v-for="(st, key) in ROOM_STATUS_STYLE" :key="key" class="d-flex align-center">
            <span class="legend-dot" :style="{ background: st.color }" />
            <span class="text-body-2">{{ st.label }}</span>
          </div>
        </div>

        <v-skeleton-loader v-if="loading" type="table" />

        <div v-else class="calendar-scroll">
          <table class="calendar-table">
            <thead>
              <tr>
                <th class="room-col">房间</th>
                <th v-for="d in data.dates" :key="d" class="date-col" :class="{ 'is-today': d === today }">
                  <div class="text-body-2">{{ d.substring(5) }}</div>
                  <div class="text-caption">周{{ weekday(d) }}</div>
                </th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="room in data.rooms" :key="room.id">
                <td class="room-col">
                  <div class="font-weight-medium">{{ room.roomNo }}</div>
                  <div class="text-caption text-medium-emphasis">{{ room.roomType }}</div>
                </td>
                <td
                  v-for="d in data.dates"
                  :key="d"
                  class="date-cell"
                  :class="{ 'is-today-cell': d === today }"
                  :style="cellStyle(room.id, d)"
                  @click="onCellClick(room, d)"
                >
                  <div class="cell-label">{{ cell(room.id, d)?.statusLabel }}</div>
                  <div v-if="cell(room.id, d)?.guestName" class="cell-guest">
                    <v-avatar size="14" rounded="sm" class="mr-1" :style="{ background: channelColor(cell(room.id, d).channel) }" />
                    {{ cell(room.id, d).guestName }}
                  </div>
                  <div v-if="cell(room.id, d)?.assigneeName && cell(room.id, d).status === 'TO_CLEAN'" class="cell-task">
                    <v-icon size="11" class="mr-1">mdi-broom</v-icon>{{ cell(room.id, d).assigneeName }}
                  </div>
                  <div v-if="cell(room.id, d)?.maintenanceReason" class="cell-task">{{ cell(room.id, d).maintenanceReason }}</div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </v-card-text>
    </v-card>

    <OrderDialog
      v-model="orderDialog"
      :rooms="roomOptions"
      :order="editingOrder"
      :preset="preset"
      @saved="reload"
    />

    <v-dialog v-model="detailDialog" max-width="480">
      <v-card v-if="detailCell">
        <v-card-title class="text-body-1">
          {{ detailRoom?.roomNo }} 房 · {{ detailCell.statusLabel }}
        </v-card-title>
        <v-card-text v-if="detailCell.orderId">
          <v-list density="compact">
            <v-list-item>
              <template #prepend><v-icon>mdi-account</v-icon></template>
              <v-list-item-title>客人：{{ detailCell.guestName || '—' }} {{ detailCell.guestPhone }}</v-list-item-title>
            </v-list-item>
            <v-list-item>
              <template #prepend><v-icon>mdi-store</v-icon></template>
              <v-list-item-title>渠道：{{ detailCell.channelName }}（订单 {{ detailCell.orderNo }}）</v-list-item-title>
            </v-list-item>
            <v-list-item>
              <template #prepend><v-icon>mdi-calendar-range</v-icon></template>
              <v-list-item-title>{{ detailCell.checkInDate }} 入住 ~ {{ detailCell.checkOutDate }} 退房</v-list-item-title>
            </v-list-item>
          </v-list>
          <div v-if="detailOrder" class="d-flex ga-2 flex-wrap mt-3">
            <v-btn size="small" color="success" variant="tonal" v-if="detailOrder.status === 'CONFIRMED'" @click="act('check-in')">办理入住</v-btn>
            <v-btn size="small" color="warning" variant="tonal" v-if="detailOrder.status === 'CHECKED_IN'" @click="act('check-out')">办理退房</v-btn>
            <v-btn size="small" variant="tonal" v-if="detailOrder.status === 'CONFIRMED'" @click="editOrder">编辑</v-btn>
            <v-btn size="small" color="error" variant="tonal" v-if="['CONFIRMED','CHECKED_IN'].includes(detailOrder.status)" @click="act('cancel')">取消订单</v-btn>
          </div>
        </v-card-text>
        <v-card-text v-else-if="detailCell.taskId">
          <p class="text-body-2">该房退客后待清洁，清洁排班见「清洁排班」看板。</p>
          <p class="text-caption text-medium-emphasis">负责人：{{ detailCell.assigneeName }}</p>
        </v-card-text>
        <v-card-text v-else-if="detailCell.maintenanceReason">
          <p class="text-body-2">封房维护中：{{ detailCell.maintenanceReason }}</p>
        </v-card-text>
        <v-card-text v-else>
          <p class="text-body-2">当日空闲，可直接录入订单。</p>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="detailDialog = false">关闭</v-btn>
          <v-btn color="primary" variant="flat" v-if="!detailCell.orderId" @click="openNew(detailRoom?.id, detailDate)">在此日期订房</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import api from '../api'
import { useUiStore } from '../store/ui'
import { ROOM_STATUS_STYLE, CHANNEL_MAP, weekday, todayStr, addDays } from '../constants'
import OrderDialog from '../components/OrderDialog.vue'

const ui = useUiStore()
const loading = ref(false)
const data = ref({ start: '', end: '', dates: [], rooms: [], cells: {} })
const rooms = ref([])
const roomTypes = ref([])
const orders = ref([])
const today = todayStr()

const orderDialog = ref(false)
const editingOrder = ref(null)
const preset = ref(null)
const detailDialog = ref(false)
const detailCell = ref(null)
const detailRoom = ref(null)
const detailDate = ref(null)

const roomOptions = computed(() =>
  rooms.value.map((r) => ({
    ...r,
    roomLabel: `${r.roomNo} ${r.name || ''}（${roomTypes.value.find((t) => t.id === r.roomTypeId)?.name || ''}）`
  }))
)

function cell(roomId, date) {
  return data.value.cells[`${roomId}_${date}`]
}

function cellStyle(roomId, date) {
  const c = cell(roomId, date)
  if (!c) return {}
  const st = ROOM_STATUS_STYLE[c.status] || ROOM_STATUS_STYLE.AVAILABLE
  return {
    background: st.bg,
    borderColor: st.color,
    color: st.text
  }
}

function channelColor(ch) {
  return CHANNEL_MAP[ch]?.color || '#999'
}

async function load() {
  loading.value = true
  try {
    const [cal, rms, types, ords] = await Promise.all([
      api.get(`/api/calendar?start=${data.value.start}&end=${data.value.end}`),
      api.get('/api/rooms'),
      api.get('/api/room-types'),
      api.get('/api/orders')
    ])
    data.value = cal
    rooms.value = rms
    roomTypes.value = types
    orders.value = ords
  } finally {
    loading.value = false
  }
}

function reload() {
  load()
}

function shift(days) {
  data.value.start = addDays(data.value.start, days)
  data.value.end = addDays(data.value.end, days)
  load()
}

function goToday() {
  data.value.start = today
  data.value.end = addDays(today, 13)
  load()
}

function onCellClick(room, date) {
  const c = cell(room.id, date)
  detailCell.value = c
  detailRoom.value = room
  detailDate.value = date
  detailDialog.value = true
}

const detailOrder = computed(() =>
  detailCell.value?.orderId ? orders.value.find((o) => o.id === detailCell.value.orderId) : null
)

function openNew(roomId, date) {
  detailDialog.value = false
  editingOrder.value = null
  preset.value = { roomId: roomId || null, date: date || today }
  orderDialog.value = true
}

function editOrder() {
  editingOrder.value = detailOrder.value
  preset.value = null
  detailDialog.value = false
  orderDialog.value = true
}

async function act(action) {
  const id = detailCell.value.orderId
  try {
    await api.post(`/api/orders/${id}/${action}`)
    ui.success(action === 'check-in' ? '已办理入住' : action === 'check-out' ? '已办理退房，清洁任务已生成' : '订单已取消')
    detailDialog.value = false
    await load()
  } catch (e) {
    ui.error(e.message)
  }
}

onMounted(() => {
  data.value.start = today
  data.value.end = addDays(today, 13)
  load()
})
</script>

<style scoped>
.calendar-scroll {
  overflow-x: auto;
}
.calendar-table {
  border-collapse: separate;
  border-spacing: 2px;
  width: 100%;
  min-width: 960px;
}
.calendar-table th {
  background: #fafafa;
  padding: 6px 4px;
  font-weight: 500;
  text-align: center;
  border-radius: 4px;
}
.calendar-table .room-col {
  min-width: 84px;
  text-align: left;
  padding: 6px 10px;
  position: sticky;
  left: 0;
  background: white;
  z-index: 2;
}
.calendar-table .date-col {
  min-width: 88px;
  width: 88px;
}
.calendar-table th.is-today {
  background: #e8f5e9;
  color: #2e7d5b;
}
.date-cell {
  height: 56px;
  padding: 4px 6px;
  border-left: 3px solid transparent;
  border-radius: 4px;
  cursor: pointer;
  vertical-align: top;
  transition: transform 0.08s;
}
.date-cell:hover {
  filter: brightness(0.97);
  outline: 2px solid rgba(46, 125, 91, 0.35);
}
.is-today-cell {
  outline: 2px dashed rgba(46, 125, 91, 0.35);
}
.cell-label {
  font-size: 12px;
  font-weight: 700;
}
.cell-guest {
  font-size: 11px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  display: flex;
  align-items: center;
}
.cell-task {
  font-size: 10px;
  opacity: 0.85;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  display: flex;
  align-items: center;
}
.legend-dot {
  width: 12px;
  height: 12px;
  border-radius: 3px;
  display: inline-block;
  margin-right: 4px;
}
</style>

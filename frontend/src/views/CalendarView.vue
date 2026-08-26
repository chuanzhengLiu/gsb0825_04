<template>
  <div>
    <v-card class="mb-4" flat>
      <v-card-text class="d-flex flex-wrap align-center ga-3">
        <v-text-field
          v-model="from" type="date" label="起始日期" density="compact"
          hide-details style="max-width: 180px" @update:modelValue="load"
        />
        <v-text-field
          v-model="to" type="date" label="结束日期" density="compact"
          hide-details style="max-width: 180px" @update:modelValue="load"
        />
        <v-btn color="primary" variant="tonal" @click="load">
          <v-icon start>mdi-refresh</v-icon>刷新
        </v-btn>
        <v-spacer />
        <div class="d-flex flex-wrap ga-2">
          <v-chip
            v-for="(v, k) in ROOM_STATUS" :key="k" size="small"
            :style="{ backgroundColor: v.color, color: v.text }"
          >{{ v.label }}</v-chip>
        </div>
      </v-card-text>
    </v-card>

    <v-alert v-if="error" type="error" class="mb-4" closable @click:close="error = ''">{{ error }}</v-alert>

    <v-card>
      <v-progress-linear v-if="loading" indeterminate color="primary" />
      <div class="calendar-scroll">
        <table class="calendar-table">
          <thead>
            <tr>
              <th class="room-col">房间</th>
              <th v-for="d in days" :key="d" class="day-col">
                <div class="day-head">{{ d.substring(5) }}</div>
              </th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in rows" :key="row.roomId">
              <td class="room-col">
                <div class="font-weight-medium">{{ row.roomName }}</div>
                <div class="text-caption text-grey">{{ row.roomType }}</div>
              </td>
              <td
                v-for="cell in row.cells" :key="cell.date"
                class="day-cell"
                :style="cellStyle(cell)"
                :title="cellTitle(cell)"
              >
                <span v-if="cell.guestName" class="cell-name">{{ cell.guestName }}</span>
              </td>
            </tr>
            <tr v-if="!rows.length && !loading">
              <td :colspan="days.length + 1" class="text-center pa-6 text-grey">
                暂无房间，请先在“房间管理”中添加
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </v-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api from '../api'
import { ROOM_STATUS } from '../constants'

const today = new Date()
const from = ref(iso(today))
const to = ref(iso(new Date(today.getTime() + 13 * 86400000)))
const rows = ref([])
const days = ref([])
const loading = ref(false)
const error = ref('')

function iso(d) { return d.toISOString().substring(0, 10) }

function buildDays() {
  const list = []
  let d = new Date(from.value)
  const end = new Date(to.value)
  while (d <= end) {
    list.push(iso(d))
    d = new Date(d.getTime() + 86400000)
  }
  days.value = list
}

async function load() {
  if (new Date(to.value) < new Date(from.value)) {
    error.value = '结束日期不能早于起始日期'
    return
  }
  loading.value = true
  error.value = ''
  try {
    buildDays()
    const { data } = await api.get('/calendar', { params: { from: from.value, to: to.value } })
    rows.value = data
  } catch (e) {
    error.value = e.response?.data?.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function cellStyle(cell) {
  const s = ROOM_STATUS[cell.status] || ROOM_STATUS.FREE
  return { backgroundColor: s.color, color: s.text }
}

function cellTitle(cell) {
  const s = ROOM_STATUS[cell.status] || ROOM_STATUS.FREE
  let t = `${cell.date} ${s.label}`
  if (cell.guestName) t += ` / ${cell.guestName}`
  if (cell.channelLabel) t += ` (${cell.channelLabel})`
  return t
}

onMounted(load)
</script>

<style scoped>
.calendar-scroll { overflow-x: auto; }
.calendar-table { border-collapse: collapse; width: 100%; min-width: 600px; }
.calendar-table th, .calendar-table td { border: 1px solid #eee; }
.room-col { position: sticky; left: 0; background: #fff; z-index: 2; min-width: 120px; padding: 6px 10px; text-align: left; }
.day-col { min-width: 46px; }
.day-head { font-size: 12px; padding: 4px; text-align: center; }
.day-cell { height: 44px; text-align: center; vertical-align: middle; font-size: 11px; }
.cell-name { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; display: inline-block; max-width: 44px; }
</style>

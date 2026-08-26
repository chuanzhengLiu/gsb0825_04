<template>
  <div>
    <div class="d-flex align-center mb-4">
      <h2 class="text-h6">订单管理</h2>
      <v-spacer />
      <v-btn color="primary" @click="openDialog">
        <v-icon start>mdi-plus</v-icon>录入订单
      </v-btn>
    </div>

    <v-alert v-if="error" type="error" class="mb-4" closable @click:close="error = ''">{{ error }}</v-alert>

    <v-card>
      <v-data-table :headers="headers" :items="bookings" :loading="loading" density="comfortable">
        <template #item.channel="{ item }">
          <v-chip size="small" label>{{ channelLabel(item.channel) }}</v-chip>
        </template>
        <template #item.dates="{ item }">
          {{ item.checkIn }} → {{ item.checkOut }}
        </template>
        <template #item.status="{ item }">
          <v-chip size="small" :color="statusColor(item.status)">{{ BOOKING_STATUS[item.status] }}</v-chip>
        </template>
        <template #item.actions="{ item }">
          <v-btn
            v-if="item.status === 'BOOKED'" size="small" variant="text" color="success"
            @click="setStatus(item, 'CHECKED_IN')">入住</v-btn>
          <v-btn
            v-if="item.status === 'CHECKED_IN'" size="small" variant="text" color="warning"
            @click="setStatus(item, 'CHECKED_OUT')">退房</v-btn>
          <v-btn
            v-if="item.status === 'BOOKED' || item.status === 'CHECKED_IN'"
            size="small" variant="text" color="error" @click="cancel(item)">取消</v-btn>
        </template>
      </v-data-table>
    </v-card>

    <!-- 录入订单对话框 -->
    <v-dialog v-model="dialog" max-width="560" persistent>
      <v-card>
        <v-card-title>录入订单</v-card-title>
        <v-card-text>
          <v-select
            v-model="form.roomId" :items="rooms" item-title="name" item-value="id"
            label="房间" :rules="[v => !!v || '必选']" @update:modelValue="onFormChange" />
          <v-select
            v-model="form.channel" :items="CHANNELS" item-title="label" item-value="value"
            label="渠道" :rules="[v => !!v || '必选']" />
          <v-text-field v-model="form.channelOrderNo" label="渠道订单号（选填）" />
          <v-text-field v-model="form.guestName" label="客人姓名" :rules="[v => !!v || '必填']" />
          <v-text-field v-model="form.guestPhone" label="联系电话（选填）" />
          <div class="d-flex ga-3">
            <v-text-field
              v-model="form.checkIn" type="date" label="入住日期" @update:modelValue="onFormChange" />
            <v-text-field
              v-model="form.checkOut" type="date" label="退房日期" @update:modelValue="onFormChange" />
          </div>
          <v-text-field v-model.number="form.amount" type="number" label="订单金额" prefix="¥" />

          <!-- 冲突自动识别提示 -->
          <v-alert
            v-if="conflict.checked && conflict.conflict" type="error" variant="tonal" density="compact" class="mt-2">
            <div class="font-weight-medium">检测到房态冲突，无法录入：</div>
            <div v-for="c in conflict.list" :key="c.id" class="text-caption">
              · {{ channelLabel(c.channel) }} {{ c.guestName }} {{ c.checkIn }}→{{ c.checkOut }}
            </div>
          </v-alert>
          <v-alert
            v-else-if="conflict.checked && !conflict.conflict" type="success" variant="tonal" density="compact" class="mt-2">
            所选日期无冲突，可以录入
          </v-alert>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="dialog = false">取消</v-btn>
          <v-btn
            color="primary" :loading="saving"
            :disabled="conflict.conflict" @click="save">保存</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import api from '../api'
import { CHANNELS, BOOKING_STATUS } from '../constants'

const headers = [
  { title: '房间', key: 'roomId' },
  { title: '渠道', key: 'channel' },
  { title: '客人', key: 'guestName' },
  { title: '日期', key: 'dates' },
  { title: '金额', key: 'amount' },
  { title: '状态', key: 'status' },
  { title: '操作', key: 'actions', sortable: false }
]

const bookings = ref([])
const rooms = ref([])
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const dialog = ref(false)

const form = reactive({
  roomId: null, channel: 'MEITUAN', channelOrderNo: '', guestName: '',
  guestPhone: '', checkIn: '', checkOut: '', amount: 0
})
const conflict = reactive({ checked: false, conflict: false, list: [] })

function channelLabel(v) { return CHANNELS.find(c => c.value === v)?.label || v }
function statusColor(s) {
  return { BOOKED: 'blue', CHECKED_IN: 'green', CHECKED_OUT: 'grey', CANCELLED: 'red' }[s]
}

async function loadBookings() {
  loading.value = true
  try {
    const { data } = await api.get('/bookings')
    bookings.value = data
  } catch (e) {
    error.value = e.response?.data?.message || '加载订单失败'
  } finally {
    loading.value = false
  }
}

async function loadRooms() {
  const { data } = await api.get('/rooms')
  rooms.value = data
}

function openDialog() {
  Object.assign(form, {
    roomId: null, channel: 'MEITUAN', channelOrderNo: '', guestName: '',
    guestPhone: '', checkIn: '', checkOut: '', amount: 0
  })
  conflict.checked = false
  conflict.conflict = false
  conflict.list = []
  dialog.value = true
}

// 录入时自动识别冲突：房间+日期齐全即预检
async function onFormChange() {
  if (!form.roomId || !form.checkIn || !form.checkOut) {
    conflict.checked = false
    return
  }
  if (new Date(form.checkOut) <= new Date(form.checkIn)) {
    conflict.checked = false
    return
  }
  try {
    const { data } = await api.get('/bookings/check-conflict', {
      params: { roomId: form.roomId, checkIn: form.checkIn, checkOut: form.checkOut }
    })
    conflict.checked = true
    conflict.conflict = data.conflict
    conflict.list = data.conflictingBookings || []
  } catch (e) {
    conflict.checked = false
  }
}

async function save() {
  saving.value = true
  error.value = ''
  try {
    await api.post('/bookings', form)
    dialog.value = false
    await loadBookings()
  } catch (e) {
    // 后端二次冲突校验（并发兜底）
    error.value = e.response?.data?.message || '保存失败'
  } finally {
    saving.value = false
  }
}

async function setStatus(item, status) {
  try {
    await api.patch(`/bookings/${item.id}/status`, { status })
    await loadBookings()
  } catch (e) {
    error.value = e.response?.data?.message || '操作失败'
  }
}

async function cancel(item) {
  try {
    await api.post(`/bookings/${item.id}/cancel`)
    await loadBookings()
  } catch (e) {
    error.value = e.response?.data?.message || '取消失败'
  }
}

onMounted(() => { loadRooms(); loadBookings() })
</script>

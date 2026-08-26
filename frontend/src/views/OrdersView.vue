<script setup>
import { onMounted, reactive, ref } from 'vue'
import api from '../api'
import { useAppStore } from '../stores/app'
import { CHANNELS, ORDER_STATUS, channelText, fmtDate, fmtMoney, orderStatus } from '../utils/dicts'
import BookingFormDialog from '../components/BookingFormDialog.vue'
import GuestsDialog from '../components/GuestsDialog.vue'
import ConfirmDialog from '../components/ConfirmDialog.vue'

const app = useAppStore()
const orders = ref([])
const rooms = ref([])
const loading = ref(false)

const filters = reactive({ channel: null, status: null, start: '', end: '' })

const headers = [
  { title: '订单号', key: 'id', width: 80 },
  { title: '房间', key: 'roomName' },
  { title: '渠道', key: 'channel' },
  { title: '渠道单号', key: 'channelOrderNo' },
  { title: '客人', key: 'guestName' },
  { title: '电话', key: 'guestPhone' },
  { title: '人数', key: 'guestCount', align: 'center' },
  { title: '入住', key: 'checkInDate' },
  { title: '退房', key: 'checkOutDate' },
  { title: '金额', key: 'totalAmount', align: 'end' },
  { title: '状态', key: 'status', align: 'center' },
  { title: '备注', key: 'note' },
  { title: '操作', key: 'actions', sortable: false, align: 'center', width: 210 },
]

async function load() {
  loading.value = true
  try {
    const params = {}
    if (filters.channel) params.channel = filters.channel
    if (filters.status) params.status = filters.status
    if (filters.start) params.start = filters.start
    if (filters.end) params.end = filters.end
    orders.value = await api.get('/orders', { params })
  } catch (e) {
    app.toastError(e)
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  Object.assign(filters, { channel: null, status: null, start: '', end: '' })
  load()
}

// 新建 / 编辑
const formOpen = ref(false)
const editing = ref(null)
function openCreate() {
  editing.value = null
  formOpen.value = true
}
function openEdit(item) {
  editing.value = { ...item }
  formOpen.value = true
}

// 客人登记
const guestsOpen = ref(false)
const guestBooking = ref(null)
function openGuests(item) {
  guestBooking.value = item
  guestsOpen.value = true
}

// 删除确认
const confirmOpen = ref(false)
const toDelete = ref(null)
function askDelete(item) {
  toDelete.value = item
  confirmOpen.value = true
}
async function doDelete() {
  try {
    await api.delete(`/orders/${toDelete.value.id}`)
    app.toast('订单已删除')
    load()
  } catch (e) {
    app.toastError(e)
  }
}

async function act(item, action, okText) {
  try {
    await api.post(`/orders/${item.id}/${action}`)
    app.toast(okText)
    load()
  } catch (e) {
    app.toastError(e)
  }
}

onMounted(async () => {
  load()
  try {
    rooms.value = await api.get('/rooms')
  } catch { /* 房间列表仅用于下拉，失败不影响列表 */ }
})
</script>

<template>
  <div>
    <!-- 筛选栏 -->
    <v-card class="mb-3 pa-3" variant="outlined">
      <div class="d-flex flex-wrap align-center ga-2">
        <v-select
          v-model="filters.channel"
          :items="CHANNELS"
          item-title="text"
          item-value="value"
          label="渠道"
          density="compact"
          hide-details
          clearable
          style="max-width: 140px"
        />
        <v-select
          v-model="filters.status"
          :items="ORDER_STATUS"
          item-title="text"
          item-value="value"
          label="状态"
          density="compact"
          hide-details
          clearable
          style="max-width: 140px"
        />
        <v-text-field v-model="filters.start" type="date" label="入住开始" density="compact" hide-details style="max-width: 165px" />
        <v-text-field v-model="filters.end" type="date" label="入住结束" density="compact" hide-details style="max-width: 165px" />
        <v-btn color="primary" variant="tonal" prepend-icon="mdi-magnify" @click="load">查询</v-btn>
        <v-btn variant="text" @click="resetFilters">重置</v-btn>
        <v-spacer />
        <v-btn color="primary" prepend-icon="mdi-plus" @click="openCreate">新建订单</v-btn>
      </div>
    </v-card>

    <v-data-table
      :headers="headers"
      :items="orders"
      :loading="loading"
      items-per-page="15"
      density="compact"
      hover
      no-data-text="暂无订单"
    >
      <template #item.roomName="{ item }">{{ item.roomName || `#${item.roomId}` }}</template>
      <template #item.channel="{ item }">{{ channelText(item.channel) }}</template>
      <template #item.checkInDate="{ item }">{{ fmtDate(item.checkInDate) }}</template>
      <template #item.checkOutDate="{ item }">{{ fmtDate(item.checkOutDate) }}</template>
      <template #item.totalAmount="{ item }">{{ fmtMoney(item.totalAmount) }}</template>
      <template #item.note="{ item }">
        <span class="text-truncate d-inline-block" style="max-width: 120px">{{ item.note || '-' }}</span>
      </template>
      <template #item.status="{ item }">
        <v-chip :color="orderStatus(item.status).color" size="small" label>{{ orderStatus(item.status).text }}</v-chip>
      </template>
      <template #item.actions="{ item }">
        <div class="d-flex flex-wrap justify-center ga-1">
          <v-btn
            v-if="item.status === 'CONFIRMED'"
            size="x-small"
            color="orange"
            variant="tonal"
            @click="act(item, 'checkin', '已办理入住')"
          >入住</v-btn>
          <v-btn
            v-if="item.status === 'CHECKED_IN'"
            size="x-small"
            color="green"
            variant="tonal"
            @click="act(item, 'checkout', '已办理退房')"
          >退房</v-btn>
          <v-btn
            v-if="item.status === 'CONFIRMED' || item.status === 'CHECKED_IN'"
            size="x-small"
            color="red"
            variant="tonal"
            @click="act(item, 'cancel', '订单已取消')"
          >取消</v-btn>
          <v-btn
            v-if="item.status === 'CONFIRMED'"
            size="x-small"
            variant="tonal"
            @click="openEdit(item)"
          >编辑</v-btn>
          <v-btn size="x-small" variant="tonal" color="indigo" @click="openGuests(item)">客人</v-btn>
          <v-btn size="x-small" variant="tonal" color="error" icon="mdi-delete-outline" @click="askDelete(item)" />
        </div>
      </template>
    </v-data-table>

    <BookingFormDialog v-model="formOpen" :rooms="rooms" :booking="editing" @saved="load" />
    <GuestsDialog v-model="guestsOpen" :booking="guestBooking" />
    <ConfirmDialog
      v-model="confirmOpen"
      title="删除订单"
      :text="`确定删除订单 #${toDelete?.id}（${toDelete?.guestName}）吗？该操作不可恢复。`"
      @confirm="doDelete"
    />
  </div>
</template>

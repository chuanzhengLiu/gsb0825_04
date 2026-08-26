<template>
  <div>
    <v-card flat>
      <v-card-text>
        <div class="d-flex flex-wrap ga-2 align-center mb-3">
          <v-select
            v-model="filters.channel"
            :items="[{ value: '', title: '全部渠道' }, ...CHANNELS.map((c) => ({ value: c.value, title: c.label }))]"
            density="compact"
            variant="outlined"
            hide-details
            style="max-width: 140px"
            @update:model-value="load"
          />
          <v-select
            v-model="filters.status"
            :items="[{ value: '', title: '全部状态' }, ...ORDER_STATUSES.map((s) => ({ value: s.value, title: s.label }))]"
            density="compact"
            variant="outlined"
            hide-details
            style="max-width: 140px"
            @update:model-value="load"
          />
          <v-text-field
            v-model="filters.keyword"
            placeholder="搜索客人/电话/订单号"
            density="compact"
            variant="outlined"
            hide-details
            clearable
            style="max-width: 240px"
            @update:model-value="debouncedLoad"
          />
          <v-spacer />
          <v-btn color="primary" prepend-icon="mdi-plus" variant="flat" @click="openNew">录入订单</v-btn>
        </div>

        <v-data-table
          :items="orders"
          :headers="headers"
          density="comfortable"
          hover
          :loading="loading"
          no-data-text="暂无订单"
          mobile-breakpoint="600px"
        >
          <template #item.channel="{ item }">
            <v-chip size="x-small" variant="flat" :style="{ background: channelColor(item.channel), color: '#fff' }">
              {{ CHANNEL_MAP[item.channel]?.label || item.channel }}
            </v-chip>
          </template>
          <template #item.status="{ item }">
            <v-chip size="x-small" :color="ORDER_STATUS_MAP[item.status]?.color" variant="tonal">
              {{ ORDER_STATUS_MAP[item.status]?.label || item.status }}
            </v-chip>
          </template>
          <template #item.dates="{ item }">
            <div class="text-body-2">{{ item.checkInDate }} → {{ item.checkOutDate }}</div>
            <div class="text-caption text-medium-emphasis">{{ item.nights }} 晚</div>
          </template>
          <template #item.amount="{ item }">
            ¥{{ item.amount || 0 }}
          </template>
          <template #item.actions="{ item }">
            <v-btn size="x-small" variant="tonal" color="success" v-if="item.status === 'CONFIRMED'" @click="act(item, 'check-in')">入住</v-btn>
            <v-btn size="x-small" variant="tonal" color="warning" v-if="item.status === 'CHECKED_IN'" @click="act(item, 'check-out')">退房</v-btn>
            <v-btn size="x-small" variant="tonal" v-if="item.status !== 'CANCELLED' && item.status !== 'CHECKED_OUT'" @click="openEdit(item)">编辑</v-btn>
            <v-btn size="x-small" variant="tonal" color="error" v-if="['CONFIRMED','CHECKED_IN'].includes(item.status)" @click="cancelOrder(item)">取消</v-btn>
          </template>
        </v-data-table>
      </v-card-text>
    </v-card>

    <OrderDialog
      v-model="dialog"
      :rooms="roomOptions"
      :order="editing"
      @saved="load"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import api from '../api'
import { useUiStore } from '../store/ui'
import { CHANNELS, CHANNEL_MAP, ORDER_STATUSES, ORDER_STATUS_MAP } from '../constants'
import OrderDialog from '../components/OrderDialog.vue'

const ui = useUiStore()
const orders = ref([])
const rooms = ref([])
const roomTypes = ref([])
const loading = ref(false)
const dialog = ref(false)
const editing = ref(null)
const filters = ref({ channel: '', status: '', keyword: '' })

const headers = [
  { title: '订单号', key: 'orderNo', width: '170px' },
  { title: '渠道', key: 'channel', width: '90px' },
  { title: '房间', key: 'roomNo', width: '80px' },
  { title: '客人', key: 'guestName', width: '120px' },
  { title: '入住日期', key: 'dates', width: '200px' },
  { title: '金额', key: 'amount', width: '100px' },
  { title: '状态', key: 'status', width: '100px' },
  { title: '操作', key: 'actions', width: '220px' }
]

const roomOptions = computed(() =>
  rooms.value.map((r) => ({
    ...r,
    roomLabel: `${r.roomNo} ${r.name || ''}（${roomTypes.value.find((t) => t.id === r.roomTypeId)?.name || ''}）`
  }))
)

function channelColor(ch) {
  return CHANNEL_MAP[ch]?.color || '#999'
}

async function load() {
  loading.value = true
  try {
    const params = new URLSearchParams()
    if (filters.value.channel) params.set('channel', filters.value.channel)
    if (filters.value.status) params.set('status', filters.value.status)
    if (filters.value.keyword) params.set('keyword', filters.value.keyword)
    orders.value = await api.get(`/api/orders?${params}`)
  } finally {
    loading.value = false
  }
}

let timer = null
function debouncedLoad() {
  clearTimeout(timer)
  timer = setTimeout(load, 300)
}

function openNew() {
  editing.value = null
  dialog.value = true
}

function openEdit(item) {
  editing.value = item
  dialog.value = true
}

async function act(item, action) {
  try {
    await api.post(`/api/orders/${item.id}/${action}`)
    ui.success(action === 'check-in' ? '已办理入住' : '已办理退房，清洁任务已自动生成')
    load()
  } catch (e) {
    ui.error(e.message)
  }
}

async function cancelOrder(item) {
  try {
    await api.post(`/api/orders/${item.id}/cancel`)
    ui.success('订单已取消')
    load()
  } catch (e) {
    ui.error(e.message)
  }
}

onMounted(async () => {
  const [rms, types] = await Promise.all([api.get('/api/rooms'), api.get('/api/room-types')])
  rooms.value = rms
  roomTypes.value = types
  load()
})
</script>

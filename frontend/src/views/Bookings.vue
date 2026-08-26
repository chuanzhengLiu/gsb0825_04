<template>
  <div class="page-container">
    <div class="page-title">订单管理</div>
    <div class="page-subtitle">多渠道订单录入，系统自动检测房态冲突</div>

    <v-card rounded="lg" class="mb-4">
      <v-card-text class="d-flex align-center flex-wrap ga-3 py-3">
        <v-text-field
          v-model="filterText"
          placeholder="搜索订单号/客人/电话"
          prepend-inner-icon="mdi-magnify"
          density="comfortable"
          variant="outlined"
          hide-details
          style="max-width: 280px"
          clearable
        />
        <v-select
          v-model="filterChannel"
          :items="channelOptions"
          placeholder="渠道"
          density="comfortable"
          variant="outlined"
          hide-details
          style="max-width: 150px"
          clearable
        />
        <v-select
          v-model="filterStatus"
          :items="statusOptions"
          placeholder="状态"
          density="comfortable"
          variant="outlined"
          hide-details
          style="max-width: 150px"
          clearable
        />
        <v-spacer />
        <v-btn color="primary" prepend-icon="mdi-plus" @click="openCreate">录入订单</v-btn>
      </v-card-text>
    </v-card>

    <v-card rounded="lg">
      <v-table density="comfortable" :items-per-page="10" hover>
        <thead>
          <tr>
            <th class="text-left">订单号</th>
            <th class="text-left">房间</th>
            <th class="text-left">渠道</th>
            <th class="text-left">客人</th>
            <th class="text-left">入住</th>
            <th class="text-left">退房</th>
            <th class="text-right">金额</th>
            <th class="text-center">状态</th>
            <th class="text-center">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="b in filteredBookings" :key="b.id">
            <td class="text-caption font-weight-medium">{{ b.orderNo }}</td>
            <td>{{ roomMap[b.roomId]?.roomNumber }} {{ roomMap[b.roomId]?.name }}</td>
            <td>
              <v-chip size="x-small" :color="channelColor(b.channel)" variant="flat" label class="white--text">
                {{ CHANNEL_LABELS[b.channel] }}
              </v-chip>
            </td>
            <td>{{ b.guestName || '-' }}</td>
            <td>{{ b.checkInDate }}</td>
            <td>{{ b.checkOutDate }}</td>
            <td class="text-right">¥{{ Number(b.totalAmount).toFixed(2) }}</td>
            <td class="text-center">
              <v-chip size="x-small" :color="bookingStatusColor(b.status)" variant="tonal" label>
                {{ BOOKING_STATUS_LABELS[b.status] }}
              </v-chip>
            </td>
            <td class="text-center">
              <v-btn size="x-small" variant="text" icon="mdi-pencil" @click="openEdit(b)" />
              <v-btn size="x-small" variant="text" icon="mdi-bed" v-if="b.status==='CONFIRMED'"
                @click="changeStatus(b, 'CHECKED_IN')" />
              <v-btn size="x-small" variant="text" icon="mdi-door-open" v-if="b.status==='CHECKED_IN'"
                @click="changeStatus(b, 'CHECKED_OUT')" />
              <v-btn size="x-small" variant="text" icon="mdi-close-circle" v-if="b.status!=='CANCELLED' && b.status!=='CHECKED_OUT'"
                @click="changeStatus(b, 'CANCELLED')" />
              <v-btn size="x-small" variant="text" icon="mdi-delete" color="error" @click="remove(b)" />
            </td>
          </tr>
          <tr v-if="filteredBookings.length === 0">
            <td colspan="9" class="text-center py-6 text-medium-emphasis">暂无订单数据</td>
          </tr>
        </tbody>
      </v-table>
    </v-card>

    <v-dialog v-model="formOpen" max-width="620" scrollable>
      <v-card>
        <v-card-title>{{ editingId ? '编辑订单' : '录入新订单' }}</v-card-title>
        <v-card-text>
          <v-alert v-if="conflict.hasConflict" type="error" variant="tonal" class="mb-3" border="start">
            <div class="font-weight-bold">⚠ 检测到房态冲突</div>
            <div class="text-caption mt-1">{{ conflict.message }}</div>
            <v-list density="compact" v-if="conflict.conflicts?.length" class="mt-2">
              <v-list-item v-for="c in conflict.conflicts" :key="c.bookingId" class="px-0">
                <v-list-item-title class="text-caption">
                  {{ c.roomNumber }} · {{ c.channel === 'MAINTENANCE' ? '维护中' : CHANNEL_LABELS[c.channel] }}
                  · {{ c.guestName || '-' }}
                </v-list-item-title>
                <v-list-item-subtitle class="text-caption">
                  {{ c.checkInDate }} ~ {{ c.checkOutDate }}
                </v-list-item-subtitle>
              </v-list-item>
            </v-list>
            <div class="text-caption mt-1">请更换房间或调整日期后再保存。</div>
          </v-alert>

          <v-row dense>
            <v-col cols="12" md="6">
              <v-select v-model="form.roomId" :items="roomOptions" item-title="label" item-value="id"
                label="房间" variant="outlined" density="comfortable" :error="conflict.hasConflict"
                @update:model-value="checkConflict" required />
            </v-col>
            <v-col cols="12" md="6">
              <v-select v-model="form.channel" :items="channelOptions" label="渠道"
                variant="outlined" density="comfortable" required />
            </v-col>
            <v-col cols="12" md="6">
              <v-text-field v-model="form.guestName" label="客人姓名" variant="outlined" density="comfortable" />
            </v-col>
            <v-col cols="12" md="6">
              <v-text-field v-model="form.guestPhone" label="客人电话" variant="outlined" density="comfortable" />
            </v-col>
            <v-col cols="12" md="6">
              <v-text-field v-model="form.idCard" label="身份证号(公安旅业预留)" variant="outlined" density="comfortable" />
            </v-col>
            <v-col cols="12" md="6">
              <v-text-field v-model.number="form.totalAmount" label="订单金额(元)" type="number" prefix="¥"
                variant="outlined" density="comfortable" />
            </v-col>
            <v-col cols="12" md="6">
              <v-text-field v-model="form.checkInDate" label="入住日期" type="date"
                variant="outlined" density="comfortable" required @update:model-value="checkConflict" />
            </v-col>
            <v-col cols="12" md="6">
              <v-text-field v-model="form.checkOutDate" label="退房日期" type="date"
                variant="outlined" density="comfortable" required @update:model-value="checkConflict" />
            </v-col>
            <v-col cols="12">
              <v-checkbox v-model="form.autoAssignCleaner" label="退房后自动生成清洁任务并分配保洁员" color="primary" hide-details />
            </v-col>
            <v-col cols="12">
              <v-textarea v-model="form.note" label="备注" variant="outlined" density="comfortable" rows="2" />
            </v-col>
          </v-row>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="formOpen = false">取消</v-btn>
          <v-btn color="primary" variant="flat" :loading="saving" :disabled="conflict.hasConflict" @click="save">
            {{ conflict.hasConflict ? '存在冲突' : '保存' }}
          </v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { api, CHANNEL_LABELS, CHANNEL_COLORS, BOOKING_STATUS_LABELS } from '../api'

const bookings = ref([])
const rooms = ref([])
const filterText = ref('')
const filterChannel = ref(null)
const filterStatus = ref(null)
const formOpen = ref(false)
const saving = ref(false)
const editingId = ref(null)
const conflict = ref({ hasConflict: false, message: '', conflicts: [] })

const channelOptions = ['MEITUAN', 'CTRIP', 'TUJIA', 'OFFLINE', 'OTHER']
const statusOptions = ['CONFIRMED', 'CHECKED_IN', 'CHECKED_OUT', 'CANCELLED']

const roomMap = computed(() => {
  const m = {}
  rooms.value.forEach(r => { m[r.id] = r })
  return m
})
const roomOptions = computed(() =>
  rooms.value.map(r => ({ id: r.id, label: `${r.roomNumber} ${r.name}` }))
)

const filteredBookings = computed(() => {
  return bookings.value.filter(b => {
    if (filterChannel.value && b.channel !== filterChannel.value) return false
    if (filterStatus.value && b.status !== filterStatus.value) return false
    if (filterText.value) {
      const t = filterText.value.toLowerCase()
      return (b.orderNo || '').toLowerCase().includes(t) ||
        (b.guestName || '').toLowerCase().includes(t) ||
        (b.guestPhone || '').includes(t)
    }
    return true
  })
})

const emptyForm = () => ({
  roomId: null, channel: 'MEITUAN', guestName: '', guestPhone: '', idCard: '',
  checkInDate: '', checkOutDate: '', totalAmount: 0, note: '', autoAssignCleaner: true
})
const form = ref(emptyForm())

async function load() {
  try {
    const [b, r] = await Promise.all([api.bookings.list(), api.rooms.list()])
    bookings.value = b
    rooms.value = r
  } catch (e) {
    console.error(e)
  }
}

function openCreate() {
  editingId.value = null
  form.value = emptyForm()
  conflict.value = { hasConflict: false, message: '', conflicts: [] }
  formOpen.value = true
}

function openEdit(b) {
  editingId.value = b.id
  form.value = { ...b, autoAssignCleaner: true }
  conflict.value = { hasConflict: false, message: '', conflicts: [] }
  formOpen.value = true
}

async function checkConflict() {
  if (!form.value.roomId || !form.value.checkInDate || !form.value.checkOutDate) return
  if (form.value.checkOutDate <= form.value.checkInDate) {
    conflict.value = { hasConflict: true, message: '退房日期必须晚于入住日期', conflicts: [] }
    return
  }
  try {
    conflict.value = await api.bookings.checkConflict({
      roomId: form.value.roomId,
      checkIn: form.value.checkInDate,
      checkOut: form.value.checkOutDate,
      excludeId: editingId.value
    })
  } catch (e) {
    conflict.value = { hasConflict: true, message: e.message, conflicts: [] }
  }
}

async function save() {
  if (conflict.value.hasConflict) return
  saving.value = true
  try {
    if (editingId.value) {
      await api.bookings.update(editingId.value, form.value)
    } else {
      await api.bookings.create(form.value)
    }
    formOpen.value = false
    await load()
  } catch (e) {
    alert(e.message)
  } finally {
    saving.value = false
  }
}

async function changeStatus(b, status) {
  try {
    await api.bookings.updateStatus(b.id, status)
    await load()
  } catch (e) {
    alert(e.message)
  }
}

async function remove(b) {
  if (!confirm(`确定删除订单 ${b.orderNo} 吗？`)) return
  try {
    await api.bookings.remove(b.id)
    await load()
  } catch (e) {
    alert(e.message)
  }
}

function channelColor(c) { return CHANNEL_COLORS[c] || '#9E9E9E' }
function bookingStatusColor(s) {
  return { CONFIRMED: 'info', CHECKED_IN: 'success', CHECKED_OUT: 'grey', CANCELLED: 'error' }[s] || 'grey'
}

onMounted(load)
</script>

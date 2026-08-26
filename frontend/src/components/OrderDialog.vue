<template>
  <v-dialog :model-value="modelValue" @update:model-value="$emit('update:modelValue', $event)" max-width="640" scrollable>
    <v-card>
      <v-card-title class="d-flex align-center">
        <v-icon class="mr-2" color="primary">{{ form.id ? 'mdi-pencil' : 'mdi-plus-circle' }}</v-icon>
        {{ form.id ? '编辑订单' : '录入订单' }}
        <v-spacer />
        <v-btn icon variant="text" @click="close"><v-icon>mdi-close</v-icon></v-btn>
      </v-card-title>

      <v-card-text>
        <v-row dense>
          <v-col cols="12" sm="6">
            <v-select
              v-model="form.channel"
              :items="CHANNELS"
              item-title="label"
              item-value="value"
              label="订单渠道"
              variant="outlined"
              density="comfortable"
            >
              <template #selection="{ item }">
                <v-avatar size="22" rounded="sm" class="mr-2" :style="{ background: item.raw.color }" />
                {{ item.raw.label }}
              </template>
              <template #item="{ item }">
                <v-avatar size="22" rounded="sm" class="mr-3" :style="{ background: item.raw.color }" />
                {{ item.raw.label }}
              </template>
            </v-select>
          </v-col>
          <v-col cols="12" sm="6">
            <v-select
              v-model="form.roomId"
              :items="rooms"
              item-title="roomLabel"
              item-value="id"
              label="房间"
              variant="outlined"
              density="comfortable"
            />
          </v-col>
          <v-col cols="12" sm="6">
            <v-text-field v-model="form.guestName" label="客人姓名" variant="outlined" density="comfortable" />
          </v-col>
          <v-col cols="12" sm="6">
            <v-text-field v-model="form.guestPhone" label="客人电话" variant="outlined" density="comfortable" />
          </v-col>
          <v-col cols="12" sm="6">
            <v-text-field v-model="form.checkInDate" label="入住日期" type="date" variant="outlined" density="comfortable" />
          </v-col>
          <v-col cols="12" sm="6">
            <v-text-field v-model="form.checkOutDate" label="退房日期" type="date" variant="outlined" density="comfortable" />
          </v-col>
          <v-col cols="12" sm="6">
            <v-text-field v-model.number="form.amount" label="订单金额（元）" type="number" prefix="¥" variant="outlined" density="comfortable" />
          </v-col>
          <v-col cols="12" sm="6">
            <v-text-field v-model="form.channelOrderNo" label="平台订单号（可选）" variant="outlined" density="comfortable" />
          </v-col>
          <v-col cols="12">
            <v-text-field v-model="form.remark" label="备注" variant="outlined" density="comfortable" />
          </v-col>
        </v-row>

        <v-alert v-if="nightsCount > 0" type="info" density="compact" variant="tonal" class="mt-2">
          共 {{ nightsCount }} 晚
        </v-alert>

        <v-alert v-if="conflicts.length" type="error" variant="tonal" density="comfortable" class="mt-2">
          <div class="font-weight-bold mb-1">检测到 {{ conflicts.length }} 处房态冲突，无法保存：</div>
          <v-list density="compact" nav class="py-0">
            <v-list-item v-for="(c, i) in conflicts" :key="i" class="px-0">
              <template #prepend><v-icon color="error" size="20">mdi-alert-octagon</v-icon></template>
              <v-list-item-title class="text-body-2">{{ c.message }}</v-list-item-title>
            </v-list-item>
          </v-list>
        </v-alert>
      </v-card-text>

      <v-card-actions>
        <v-spacer />
        <v-btn variant="text" @click="close">取消</v-btn>
        <v-btn color="primary" variant="flat" :loading="saving" :disabled="conflicts.length > 0" @click="save">
          保存订单
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import api from '../api'
import { CHANNELS, addDays, todayStr } from '../constants'

const props = defineProps({
  modelValue: Boolean,
  rooms: { type: Array, default: () => [] },
  order: { type: Object, default: null },
  preset: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue', 'saved'])

const blank = () => ({
  id: null,
  channel: 'MEITUAN',
  roomId: null,
  guestName: '',
  guestPhone: '',
  checkInDate: todayStr(),
  checkOutDate: addDays(todayStr(), 1),
  amount: null,
  channelOrderNo: '',
  remark: ''
})

const form = reactive(blank())
const conflicts = ref([])
const saving = ref(false)
let checkTimer = null

watch(
  () => props.modelValue,
  (open) => {
    if (!open) return
    Object.assign(form, blank())
    if (props.order) {
      Object.assign(form, {
        id: props.order.id,
        channel: props.order.channel,
        roomId: props.order.roomId,
        guestName: props.order.guestName || '',
        guestPhone: props.order.guestPhone || '',
        checkInDate: props.order.checkInDate,
        checkOutDate: props.order.checkOutDate,
        amount: props.order.amount,
        channelOrderNo: props.order.channelOrderNo || '',
        remark: props.order.remark || ''
      })
    } else if (props.preset) {
      if (props.preset.roomId) form.roomId = props.preset.roomId
      if (props.preset.date) {
        form.checkInDate = props.preset.date
        form.checkOutDate = addDays(props.preset.date, 1)
      }
    }
    conflicts.value = []
    runCheck()
  }
)

watch(
  () => [form.roomId, form.checkInDate, form.checkOutDate],
  () => runCheck()
)

const nightsCount = computed(() => {
  if (!form.checkInDate || !form.checkOutDate) return 0
  const a = new Date(form.checkInDate + 'T00:00:00')
  const b = new Date(form.checkOutDate + 'T00:00:00')
  const n = Math.round((b - a) / 86400000)
  return n > 0 ? n : 0
})

function runCheck() {
  clearTimeout(checkTimer)
  if (!form.roomId || !form.checkInDate || !form.checkOutDate || form.checkOutDate <= form.checkInDate) {
    conflicts.value = []
    return
  }
  checkTimer = setTimeout(async () => {
    try {
      const resp = await api.post('/api/orders/conflict-check', {
        roomId: form.roomId,
        checkInDate: form.checkInDate,
        checkOutDate: form.checkOutDate,
        excludeId: form.id
      })
      conflicts.value = resp.conflicts || []
    } catch (e) {
      // 忽略预检错误，保存时仍会强校验
    }
  }, 300)
}

async function save() {
  saving.value = true
  try {
    const payload = { ...form }
    if (form.id) {
      await api.put(`/api/orders/${form.id}`, payload)
    } else {
      await api.post('/api/orders', payload)
    }
    emit('saved')
    close()
  } catch (e) {
    conflicts.value = e.conflicts || []
  } finally {
    saving.value = false
  }
}

function close() {
  emit('update:modelValue', false)
}
</script>

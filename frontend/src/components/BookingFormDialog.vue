<script setup>
import { computed, reactive, ref, watch } from 'vue'
import api from '../api'
import { useAppStore } from '../stores/app'
import { CHANNELS, channelText, fmtDate, fmtMoney, roomName } from '../utils/dicts'

const props = defineProps({
  modelValue: Boolean,
  rooms: { type: Array, default: () => [] },
  booking: { type: Object, default: null }, // 编辑时传入订单对象
  preset: { type: Object, default: null }, // 新建时预填 { roomId, checkInDate }
})
const emit = defineEmits(['update:modelValue', 'saved'])
const app = useAppStore()

const empty = {
  roomId: null,
  channel: 'MEITUAN',
  channelOrderNo: '',
  guestName: '',
  guestPhone: '',
  guestCount: 1,
  checkInDate: '',
  checkOutDate: '',
  totalAmount: null,
  note: '',
}
const form = reactive({ ...empty })
const saving = ref(false)
const checking = ref(false)
const conflicts = ref([])
const errorMsg = ref('')

const isEdit = computed(() => !!props.booking?.id)
const title = computed(() => (isEdit.value ? '编辑订单' : '新建订单'))

watch(
  () => props.modelValue,
  (v) => {
    if (!v) return
    conflicts.value = []
    errorMsg.value = ''
    if (props.booking) {
      Object.assign(form, empty, {
        roomId: props.booking.roomId ?? null,
        channel: props.booking.channel ?? 'MEITUAN',
        channelOrderNo: props.booking.channelOrderNo ?? '',
        guestName: props.booking.guestName ?? '',
        guestPhone: props.booking.guestPhone ?? '',
        guestCount: props.booking.guestCount ?? 1,
        checkInDate: props.booking.checkInDate ?? '',
        checkOutDate: props.booking.checkOutDate ?? '',
        totalAmount: props.booking.totalAmount ?? null,
        note: props.booking.note ?? '',
      })
    } else {
      Object.assign(form, empty)
      if (props.preset?.roomId) form.roomId = props.preset.roomId
      if (props.preset?.checkInDate) {
        form.checkInDate = props.preset.checkInDate
        form.checkOutDate = props.preset.checkOutDate || ''
      }
    }
    checkConflict()
  },
)

// 房间或日期变化后立即做冲突检测
watch(
  () => [form.roomId, form.checkInDate, form.checkOutDate],
  () => checkConflict(),
)

async function checkConflict() {
  conflicts.value = []
  errorMsg.value = ''
  if (!form.roomId || !form.checkInDate || !form.checkOutDate) return
  if (form.checkOutDate <= form.checkInDate) return
  checking.value = true
  try {
    const res = await api.get('/orders/check-conflict', {
      params: {
        roomId: form.roomId,
        checkIn: form.checkInDate,
        checkOut: form.checkOutDate,
        excludeId: isEdit.value ? props.booking.id : undefined,
      },
    })
    if (res?.conflict) conflicts.value = res.conflicts || []
  } catch (e) {
    // 检测接口失败不阻塞表单，仅提示
    errorMsg.value = e?.message || '冲突检测失败'
  } finally {
    checking.value = false
  }
}

const dateError = computed(() =>
  form.checkInDate && form.checkOutDate && form.checkOutDate <= form.checkInDate
    ? '退房日期必须晚于入住日期'
    : '',
)

const canSubmit = computed(
  () =>
    form.roomId &&
    form.guestName &&
    form.checkInDate &&
    form.checkOutDate &&
    !dateError.value &&
    conflicts.value.length === 0 &&
    !checking.value &&
    !saving.value,
)

async function submit() {
  if (!canSubmit.value) return
  saving.value = true
  errorMsg.value = ''
  try {
    const body = {
      roomId: form.roomId,
      channel: form.channel,
      channelOrderNo: form.channelOrderNo,
      guestName: form.guestName,
      guestPhone: form.guestPhone,
      guestCount: Number(form.guestCount) || 1,
      checkInDate: form.checkInDate,
      checkOutDate: form.checkOutDate,
      totalAmount: Number(form.totalAmount) || 0,
      note: form.note,
    }
    if (isEdit.value) {
      await api.put(`/orders/${props.booking.id}`, body)
      app.toast('订单已更新')
    } else {
      await api.post('/orders', body)
      app.toast('订单已创建')
    }
    emit('update:modelValue', false)
    emit('saved')
  } catch (e) {
    // 后端 409 兜底：展示冲突订单列表
    if (e?.conflicts?.length) {
      conflicts.value = e.conflicts
      errorMsg.value = e.message || '订单日期冲突'
    } else {
      errorMsg.value = e?.message || '保存失败'
    }
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="640" scrollable @update:model-value="emit('update:modelValue', $event)">
    <v-card>
      <v-card-title>{{ title }}</v-card-title>
      <v-card-text>
        <v-alert v-if="errorMsg" type="error" variant="tonal" density="compact" class="mb-3">{{ errorMsg }}</v-alert>
        <v-alert v-if="conflicts.length" type="error" variant="tonal" class="mb-3" icon="mdi-calendar-remove">
          <div class="font-weight-bold mb-1">该房间在所选日期已有以下订单，无法提交：</div>
          <div v-for="c in conflicts" :key="c.id" class="text-body-2">
            · {{ channelText(c.channel) }} / {{ c.guestName || '客人' }}：
            {{ fmtDate(c.checkInDate) }} ~ {{ fmtDate(c.checkOutDate) }}
            <span v-if="c.channelOrderNo">（单号 {{ c.channelOrderNo }}）</span>
          </div>
        </v-alert>
        <v-row dense>
          <v-col cols="12" sm="6">
            <v-select
              v-model="form.roomId"
              :items="rooms"
              :item-title="(r) => roomName(r)"
              item-value="id"
              label="房间 *"
              :disabled="isEdit"
            />
          </v-col>
          <v-col cols="12" sm="6">
            <v-select v-model="form.channel" :items="CHANNELS" item-title="text" item-value="value" label="渠道 *" />
          </v-col>
          <v-col cols="12" sm="6">
            <v-text-field v-model="form.channelOrderNo" label="渠道订单号" />
          </v-col>
          <v-col cols="12" sm="6">
            <v-text-field v-model="form.guestName" label="客人姓名 *" />
          </v-col>
          <v-col cols="12" sm="6">
            <v-text-field v-model="form.guestPhone" label="客人电话" />
          </v-col>
          <v-col cols="12" sm="6">
            <v-text-field v-model.number="form.guestCount" type="number" min="1" label="入住人数" />
          </v-col>
          <v-col cols="12" sm="6">
            <v-text-field v-model="form.checkInDate" type="date" label="入住日期 *" />
          </v-col>
          <v-col cols="12" sm="6">
            <v-text-field
              v-model="form.checkOutDate"
              type="date"
              label="退房日期 *"
              :error-messages="dateError"
            />
          </v-col>
          <v-col cols="12" sm="6">
            <v-text-field v-model.number="form.totalAmount" type="number" min="0" label="订单金额（¥）" prefix="¥" />
          </v-col>
          <v-col cols="12">
            <v-textarea v-model="form.note" label="备注" rows="2" auto-grow />
          </v-col>
        </v-row>
        <div v-if="form.checkInDate && form.checkOutDate && !dateError" class="text-caption text-medium-emphasis">
          共 {{ Math.max(0, (new Date(form.checkOutDate) - new Date(form.checkInDate)) / 86400000) }} 晚
          <span v-if="form.totalAmount">，合计 {{ fmtMoney(form.totalAmount) }}</span>
          <v-progress-circular v-if="checking" indeterminate size="14" width="2" class="ml-2" />
        </div>
      </v-card-text>
      <v-card-actions>
        <v-spacer />
        <v-btn variant="text" @click="emit('update:modelValue', false)">取消</v-btn>
        <v-btn color="primary" variant="elevated" :disabled="!canSubmit" :loading="saving" @click="submit">保存</v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

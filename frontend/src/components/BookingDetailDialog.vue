<script setup>
import { ref, watch } from 'vue'
import api from '../api'
import { useAppStore } from '../stores/app'
import { channelText, fmtDate, fmtMoney, orderStatus } from '../utils/dicts'

const props = defineProps({
  modelValue: Boolean,
  booking: { type: Object, default: null },
})
const emit = defineEmits(['update:modelValue', 'changed'])
const app = useAppStore()
const acting = ref(false)
const b = ref(null)
watch(
  () => props.booking,
  (v) => { b.value = v },
  { immediate: true },
)

async function act(action, okText) {
  if (!b.value) return
  acting.value = true
  try {
    await api.post(`/orders/${b.value.id}/${action}`)
    app.toast(okText)
    emit('update:modelValue', false)
    emit('changed')
  } catch (e) {
    app.toastError(e)
  } finally {
    acting.value = false
  }
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="480" @update:model-value="emit('update:modelValue', $event)">
    <v-card v-if="b">
      <v-card-title class="d-flex align-center">
        订单 #{{ b.id }}
        <v-chip class="ml-2" :color="orderStatus(b.status).color" size="small" label>
          {{ orderStatus(b.status).text }}
        </v-chip>
      </v-card-title>
      <v-card-text>
        <v-list density="compact">
          <v-list-item title="房间" :subtitle="b.roomName || `#${b.roomId}`" prepend-icon="mdi-bed-outline" />
          <v-list-item title="渠道" :subtitle="`${channelText(b.channel)}${b.channelOrderNo ? ' / ' + b.channelOrderNo : ''}`" prepend-icon="mdi-storefront-outline" />
          <v-list-item title="客人" :subtitle="`${b.guestName || '-'}${b.guestPhone ? ' / ' + b.guestPhone : ''}${b.guestCount ? ' / ' + b.guestCount + '人' : ''}`" prepend-icon="mdi-account-outline" />
          <v-list-item title="入住日期" :subtitle="fmtDate(b.checkInDate)" prepend-icon="mdi-login" />
          <v-list-item title="退房日期" :subtitle="fmtDate(b.checkOutDate)" prepend-icon="mdi-logout" />
          <v-list-item title="金额" :subtitle="fmtMoney(b.totalAmount)" prepend-icon="mdi-currency-cny" />
          <v-list-item v-if="b.note" title="备注" :subtitle="b.note" prepend-icon="mdi-note-text-outline" />
        </v-list>
      </v-card-text>
      <v-card-actions class="flex-wrap">
        <v-btn
          v-if="b.status === 'CONFIRMED'"
          color="orange"
          variant="elevated"
          :loading="acting"
          @click="act('checkin', '已办理入住')"
        >办理入住</v-btn>
        <v-btn
          v-if="b.status === 'CHECKED_IN'"
          color="green"
          variant="elevated"
          :loading="acting"
          @click="act('checkout', '已办理退房')"
        >办理退房</v-btn>
        <v-btn
          v-if="b.status === 'CONFIRMED' || b.status === 'CHECKED_IN'"
          color="red"
          variant="text"
          :loading="acting"
          @click="act('cancel', '订单已取消')"
        >取消订单</v-btn>
        <v-spacer />
        <v-btn variant="text" @click="emit('update:modelValue', false)">关闭</v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

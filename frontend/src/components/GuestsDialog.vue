<script setup>
import { reactive, ref, watch } from 'vue'
import api from '../api'
import { useAppStore } from '../stores/app'

const props = defineProps({
  modelValue: Boolean,
  booking: { type: Object, default: null },
})
const emit = defineEmits(['update:modelValue'])
const app = useAppStore()

const guests = ref([])
const loading = ref(false)
const saving = ref(false)
const editingId = ref(null)
const form = reactive({ name: '', idCard: '', phone: '' })

watch(
  () => props.modelValue,
  (v) => {
    if (v && props.booking) {
      resetForm()
      load()
    }
  },
)

async function load() {
  loading.value = true
  try {
    guests.value = await api.get(`/orders/${props.booking.id}/guests`)
  } catch (e) {
    app.toastError(e)
  } finally {
    loading.value = false
  }
}

function resetForm() {
  editingId.value = null
  Object.assign(form, { name: '', idCard: '', phone: '' })
}

function startEdit(g) {
  editingId.value = g.id
  Object.assign(form, { name: g.name || '', idCard: g.idCard || '', phone: g.phone || '' })
}

async function save() {
  if (!form.name) {
    app.toast('请填写客人姓名', 'warning')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await api.put(`/guests/${editingId.value}`, { ...form })
      app.toast('客人信息已更新')
    } else {
      await api.post(`/orders/${props.booking.id}/guests`, { ...form })
      app.toast('客人已登记')
    }
    resetForm()
    load()
  } catch (e) {
    app.toastError(e)
  } finally {
    saving.value = false
  }
}

async function remove(g) {
  try {
    await api.delete(`/guests/${g.id}`)
    app.toast('已删除')
    load()
  } catch (e) {
    app.toastError(e)
  }
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="560" scrollable @update:model-value="emit('update:modelValue', $event)">
    <v-card>
      <v-card-title>登记入住人 - 订单 #{{ booking?.id }}（{{ booking?.guestName }}）</v-card-title>
      <v-card-text>
        <v-form class="mb-2" @submit.prevent="save">
          <v-row dense align="center">
            <v-col cols="12" sm="4">
              <v-text-field v-model="form.name" label="姓名 *" density="compact" hide-details />
            </v-col>
            <v-col cols="12" sm="4">
              <v-text-field v-model="form.idCard" label="证件号" density="compact" hide-details />
            </v-col>
            <v-col cols="12" sm="4">
              <v-text-field v-model="form.phone" label="电话" density="compact" hide-details />
            </v-col>
            <v-col cols="12" class="d-flex ga-2">
              <v-btn color="primary" size="small" :loading="saving" @click="save">
                {{ editingId ? '保存修改' : '添加客人' }}
              </v-btn>
              <v-btn v-if="editingId" size="small" variant="text" @click="resetForm">取消编辑</v-btn>
            </v-col>
          </v-row>
        </v-form>
        <v-divider class="my-2" />
        <v-progress-linear v-if="loading" indeterminate />
        <v-list v-else density="compact">
          <v-list-item v-for="g in guests" :key="g.id">
            <v-list-item-title>{{ g.name }}</v-list-item-title>
            <v-list-item-subtitle>
              <span v-if="g.idCard">证件：{{ g.idCard }}</span>
              <span v-if="g.phone" class="ml-2">电话：{{ g.phone }}</span>
            </v-list-item-subtitle>
            <template #append>
              <v-btn icon="mdi-pencil-outline" size="small" variant="text" @click="startEdit(g)" />
              <v-btn icon="mdi-delete-outline" size="small" variant="text" color="error" @click="remove(g)" />
            </template>
          </v-list-item>
          <div v-if="!guests.length" class="text-center text-medium-emphasis py-4">暂未登记入住人</div>
        </v-list>
      </v-card-text>
      <v-card-actions>
        <v-spacer />
        <v-btn variant="text" @click="emit('update:modelValue', false)">关闭</v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

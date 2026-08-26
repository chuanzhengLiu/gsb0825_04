<template>
  <div>
    <div class="d-flex align-center mb-3">
      <div class="text-h6 d-flex align-center">
        <v-icon class="mr-2">mdi-account-group</v-icon>入住人登记
      </div>
      <v-spacer />
      <v-btn color="primary" variant="flat" prepend-icon="mdi-account-plus" @click="openRegister">登记入住人</v-btn>
    </div>

    <v-card flat rounded="lg">
      <v-card-text>
        <v-data-table
          :items="guests"
          :headers="headers"
          density="comfortable"
          hover
          no-data-text="暂无登记"
          mobile-breakpoint="560px"
        >
          <template #item.policeSynced="{ item }">
            <v-tooltip v-if="item.policeSyncMsg" :text="item.policeSyncMsg">
              <template #activator="{ props }">
                <v-chip v-bind="props" size="x-small" :color="item.policeSynced ? 'success' : 'warning'" variant="tonal">
                  {{ item.policeSynced ? '已推送旅业系统' : '未推送' }}
                </v-chip>
              </template>
            </v-tooltip>
            <v-chip v-else size="x-small" :color="item.policeSynced ? 'success' : 'warning'" variant="tonal">
              {{ item.policeSynced ? '已推送' : '未推送' }}
            </v-chip>
          </template>
          <template #item.actions="{ item }">
            <v-btn size="x-small" variant="tonal" color="primary" :loading="syncingId === item.id"
                   :disabled="item.policeSynced" @click="sync(item)">
              {{ item.policeSynced ? '已同步' : '推送旅业系统' }}
            </v-btn>
          </template>
        </v-data-table>
      </v-card-text>
    </v-card>

    <v-dialog v-model="dialog" max-width="520">
      <v-card>
        <v-card-title>入住人登记</v-card-title>
        <v-card-text>
          <v-select
            v-model="form.orderId"
            :items="orderOptions"
            item-title="label"
            item-value="id"
            label="关联订单"
            variant="outlined"
            density="compact"
            class="mb-3"
          />
          <v-text-field v-model="form.name" label="姓名" variant="outlined" density="compact" class="mb-3" />
          <v-row dense>
            <v-col cols="7">
              <v-text-field v-model="form.phone" label="手机号" variant="outlined" density="compact" class="mb-3" />
            </v-col>
            <v-col cols="5">
              <v-select v-model="form.gender" :items="[{ value: 'M', title: '男' }, { value: 'F', title: '女' }]"
                        label="性别" variant="outlined" density="compact" class="mb-3" />
            </v-col>
          </v-row>
          <v-text-field v-model="form.idCard" label="身份证号" variant="outlined" density="compact" class="mb-3" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="dialog = false">取消</v-btn>
          <v-btn color="primary" variant="flat" :loading="saving" @click="submit">保存并同步</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import api from '../api'
import { useUiStore } from '../store/ui'

const ui = useUiStore()
const guests = ref([])
const orders = ref([])
const dialog = ref(false)
const saving = ref(false)
const syncingId = ref(null)
const form = ref({ orderId: null, name: '', phone: '', idCard: '', gender: 'M' })

const headers = [
  { title: '订单号', key: 'orderNo', width: '170px' },
  { title: '房间', key: 'roomNo', width: '80px' },
  { title: '姓名', key: 'name', width: '110px' },
  { title: '手机号', key: 'phone', width: '140px' },
  { title: '身份证', key: 'idCard', width: '190px' },
  { title: '入住日期', key: 'checkInDate', width: '200px' },
  { title: '旅业系统', key: 'policeSynced', width: '150px' },
  { title: '操作', key: 'actions', width: '150px' }
]

const orderOptions = computed(() =>
  orders.value
    .filter((o) => ['CONFIRMED', 'CHECKED_IN'].includes(o.status))
    .map((o) => ({ id: o.id, label: `${o.roomNo}房 ${o.guestName || ''}（${o.checkInDate} 入住，${o.channelName} ${o.orderNo}）` }))
)

async function load() {
  const [g, o] = await Promise.all([api.get('/api/guests'), api.get('/api/orders')])
  guests.value = g
  orders.value = o
}

function openRegister() {
  form.value = { orderId: orderOptions.value[0]?.id || null, name: '', phone: '', idCard: '', gender: 'M' }
  dialog.value = true
}

async function submit() {
  if (!form.value.orderId || !form.value.name) {
    ui.error('请选择订单并填写姓名')
    return
  }
  saving.value = true
  try {
    const guest = await api.post('/api/guests', { ...form.value })
    ui.success('登记成功，正在推送旅业系统...')
    dialog.value = false
    await api.post(`/api/guests/${guest.id}/sync-police`)
    ui.success('已推送公安旅业系统（接口预留，当前为模拟受理）')
    load()
  } catch (e) {
    ui.error(e.message)
  } finally {
    saving.value = false
  }
}

async function sync(item) {
  syncingId.value = item.id
  try {
    await api.post(`/api/guests/${item.id}/sync-police`)
    ui.success('推送成功')
    load()
  } catch (e) {
    ui.error(e.message)
  } finally {
    syncingId.value = null
  }
}

onMounted(load)
</script>

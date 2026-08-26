<template>
  <div>
    <div class="d-flex align-center mb-4">
      <h2 class="text-h6">房间管理</h2>
      <v-spacer />
      <v-btn color="primary" @click="openDialog()"><v-icon start>mdi-plus</v-icon>新增房间</v-btn>
    </div>

    <v-alert v-if="error" type="error" class="mb-4" closable @click:close="error = ''">{{ error }}</v-alert>

    <v-card>
      <v-data-table :headers="headers" :items="rooms" :loading="loading">
        <template #item.pricePerNight="{ item }">¥{{ Number(item.pricePerNight).toFixed(2) }}</template>
        <template #item.maintenance="{ item }">
          <v-chip size="small" :color="item.maintenance ? 'error' : 'success'">
            {{ item.maintenance ? '维护中' : '正常' }}
          </v-chip>
        </template>
        <template #item.actions="{ item }">
          <v-btn size="small" variant="text" @click="openDialog(item)">编辑</v-btn>
          <v-btn size="small" variant="text" :color="item.maintenance ? 'success' : 'warning'"
            @click="toggleMaintenance(item)">
            {{ item.maintenance ? '解除维护' : '设为维护' }}
          </v-btn>
          <v-btn size="small" variant="text" color="error" @click="remove(item)">删除</v-btn>
        </template>
      </v-data-table>
    </v-card>

    <v-dialog v-model="dialog" max-width="440">
      <v-card>
        <v-card-title>{{ form.id ? '编辑房间' : '新增房间' }}</v-card-title>
        <v-card-text>
          <v-text-field v-model="form.name" label="房间名/门牌号" />
          <v-text-field v-model="form.roomType" label="房型" />
          <v-text-field v-model.number="form.pricePerNight" type="number" label="每晚价格" prefix="¥" />
          <v-switch v-model="form.maintenance" label="维护中" color="error" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="dialog = false">取消</v-btn>
          <v-btn color="primary" :loading="saving" @click="save">保存</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import api from '../api'

const headers = [
  { title: '房间', key: 'name' },
  { title: '房型', key: 'roomType' },
  { title: '价格', key: 'pricePerNight' },
  { title: '状态', key: 'maintenance' },
  { title: '操作', key: 'actions', sortable: false }
]

const rooms = ref([])
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const dialog = ref(false)
const form = reactive({ id: null, name: '', roomType: '', pricePerNight: 0, maintenance: false })

async function load() {
  loading.value = true
  try {
    const { data } = await api.get('/rooms')
    rooms.value = data
  } catch (e) {
    error.value = e.response?.data?.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function openDialog(item) {
  if (item) {
    Object.assign(form, item)
  } else {
    Object.assign(form, { id: null, name: '', roomType: '', pricePerNight: 0, maintenance: false })
  }
  dialog.value = true
}

async function save() {
  if (!form.name || !form.roomType) {
    error.value = '房间名和房型必填'
    return
  }
  saving.value = true
  error.value = ''
  try {
    if (form.id) {
      await api.put(`/rooms/${form.id}`, form)
    } else {
      await api.post('/rooms', form)
    }
    dialog.value = false
    await load()
  } catch (e) {
    error.value = e.response?.data?.message || '保存失败'
  } finally {
    saving.value = false
  }
}

async function toggleMaintenance(item) {
  await api.patch(`/rooms/${item.id}/maintenance`, { maintenance: !item.maintenance })
  await load()
}

async function remove(item) {
  try {
    await api.delete(`/rooms/${item.id}`)
    await load()
  } catch (e) {
    error.value = e.response?.data?.message || '删除失败（可能存在关联订单）'
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="d-flex align-center mb-4">
      <h2 class="text-h6">客人登记</h2>
      <v-spacer />
      <v-btn color="primary" @click="dialog = true"><v-icon start>mdi-account-plus</v-icon>登记入住人</v-btn>
    </div>

    <v-alert type="info" variant="tonal" density="compact" class="mb-4">
      入住人信息已对接公安旅业系统接口（预留）。证件信息仅用于合规登记，不对外泄露。
    </v-alert>
    <v-alert v-if="error" type="error" class="mb-4" closable @click:close="error = ''">{{ error }}</v-alert>

    <v-card>
      <v-data-table :headers="headers" :items="guests">
        <template #item.idCard="{ item }">{{ maskId(item.idCard) }}</template>
        <template #item.reportedToPs="{ item }">
          <v-chip size="small" :color="item.reportedToPs ? 'success' : 'grey'">
            {{ item.reportedToPs ? '已上报' : '未上报' }}
          </v-chip>
        </template>
      </v-data-table>
    </v-card>

    <v-dialog v-model="dialog" max-width="440">
      <v-card>
        <v-card-title>登记入住人</v-card-title>
        <v-card-text>
          <v-text-field v-model="form.name" label="姓名" />
          <v-text-field v-model="form.idCard" label="证件号" />
          <v-text-field v-model="form.phone" label="联系电话（选填）" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="dialog = false">取消</v-btn>
          <v-btn color="primary" :loading="saving" @click="submit">登记</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import api from '../api'

const headers = [
  { title: '姓名', key: 'name' },
  { title: '证件号', key: 'idCard' },
  { title: '电话', key: 'phone' },
  { title: '公安上报', key: 'reportedToPs' },
  { title: '登记时间', key: 'createdAt' }
]

const guests = ref([])
const dialog = ref(false)
const saving = ref(false)
const error = ref('')
const form = reactive({ name: '', idCard: '', phone: '' })

// 列表脱敏展示证件号
function maskId(id) {
  if (!id || id.length < 8) return id
  return id.substring(0, 4) + '****' + id.substring(id.length - 4)
}

async function load() {
  try {
    const { data } = await api.get('/guests')
    guests.value = data
  } catch (e) {
    error.value = e.response?.data?.message || '加载失败'
  }
}

async function submit() {
  if (!form.name || !form.idCard) {
    error.value = '姓名和证件号必填'
    return
  }
  saving.value = true
  error.value = ''
  try {
    await api.post('/guests', form)
    dialog.value = false
    Object.assign(form, { name: '', idCard: '', phone: '' })
    await load()
  } catch (e) {
    error.value = e.response?.data?.message || '登记失败'
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

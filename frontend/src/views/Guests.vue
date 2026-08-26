<template>
  <div class="page-container">
    <div class="page-title">客人信息</div>
    <div class="page-subtitle">入住人登记（公安旅业系统对接预留）</div>

    <v-card rounded="lg" class="mb-4">
      <v-card-text class="d-flex align-center py-3">
        <v-text-field v-model="filterText" placeholder="搜索姓名/电话/身份证"
          prepend-inner-icon="mdi-magnify" density="comfortable" variant="outlined"
          hide-details style="max-width:300px" clearable />
        <v-spacer />
        <v-btn color="primary" prepend-icon="mdi-plus" @click="openCreate">登记客人</v-btn>
      </v-card-text>
    </v-card>

    <v-card rounded="lg">
      <v-table density="comfortable" hover>
        <thead>
          <tr>
            <th>姓名</th>
            <th>性别</th>
            <th>电话</th>
            <th>身份证号</th>
            <th>关联订单</th>
            <th>入住时间</th>
            <th class="text-center">公安同步</th>
            <th class="text-center">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="g in filteredGuests" :key="g.id">
            <td class="font-weight-medium">{{ g.name }}</td>
            <td>{{ g.gender || '-' }}</td>
            <td>{{ g.phone || '-' }}</td>
            <td class="text-caption">{{ g.idCard || '-' }}</td>
            <td class="text-caption">{{ g.bookingId || '-' }}</td>
            <td class="text-caption">{{ g.checkInTime || '-' }}</td>
            <td class="text-center">
              <v-chip size="x-small" :color="g.syncedToPolice ? 'success' : 'warning'" variant="tonal" label>
                {{ g.syncedToPolice ? '已同步' : '未同步' }}
              </v-chip>
            </td>
            <td class="text-center">
              <v-btn size="x-small" variant="text" icon="mdi-pencil" @click="openEdit(g)" />
              <v-btn size="x-small" variant="text" icon="mdi-sync" :color="g.syncedToPolice ? 'grey' : 'primary'"
                :disabled="g.syncedToPolice" @click="syncPolice(g)" />
              <v-btn size="x-small" variant="text" icon="mdi-delete" color="error" @click="remove(g)" />
            </td>
          </tr>
          <tr v-if="filteredGuests.length === 0">
            <td colspan="8" class="text-center py-6 text-medium-emphasis">暂无客人信息</td>
          </tr>
        </tbody>
      </v-table>
    </v-card>

    <v-dialog v-model="formOpen" max-width="520">
      <v-card>
        <v-card-title>{{ editingId ? '编辑客人' : '登记客人' }}</v-card-title>
        <v-card-text>
          <v-row dense>
            <v-col cols="12" md="6">
              <v-text-field v-model="form.name" label="姓名" variant="outlined" density="comfortable" />
            </v-col>
            <v-col cols="12" md="6">
              <v-select v-model="form.gender" :items="['男','女']" label="性别" variant="outlined" density="comfortable" clearable />
            </v-col>
            <v-col cols="12" md="6">
              <v-text-field v-model="form.phone" label="电话" variant="outlined" density="comfortable" />
            </v-col>
            <v-col cols="12" md="6">
              <v-text-field v-model="form.idCard" label="身份证号" variant="outlined" density="comfortable" />
            </v-col>
            <v-col cols="12" md="6">
              <v-text-field v-model="form.checkInTime" label="入住时间" type="datetime-local"
                variant="outlined" density="comfortable" />
            </v-col>
            <v-col cols="12" md="6">
              <v-text-field v-model="form.checkOutTime" label="退房时间" type="datetime-local"
                variant="outlined" density="comfortable" />
            </v-col>
            <v-col cols="12">
              <v-textarea v-model="form.note" label="备注" variant="outlined" density="comfortable" rows="2" />
            </v-col>
          </v-row>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="formOpen = false">取消</v-btn>
          <v-btn color="primary" variant="flat" @click="save">保存</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { api } from '../api'

const guests = ref([])
const filterText = ref('')
const formOpen = ref(false)
const editingId = ref(null)
const form = ref({})

const filteredGuests = computed(() => {
  if (!filterText.value) return guests.value
  const t = filterText.value.toLowerCase()
  return guests.value.filter(g =>
    (g.name || '').toLowerCase().includes(t) ||
    (g.phone || '').includes(t) ||
    (g.idCard || '').includes(t)
  )
})

async function load() {
  try {
    guests.value = await api.guests.list()
  } catch (e) {
    console.error(e)
  }
}

function openCreate() {
  editingId.value = null
  form.value = { name: '', gender: '', phone: '', idCard: '', checkInTime: '', checkOutTime: '', note: '' }
  formOpen.value = true
}
function openEdit(g) {
  editingId.value = g.id
  form.value = { ...g }
  formOpen.value = true
}
async function save() {
  try {
    if (editingId.value) {
      await api.guests.update(editingId.value, form.value)
    } else {
      await api.guests.create(form.value)
    }
    formOpen.value = false
    await load()
  } catch (e) {
    alert(e.message)
  }
}
async function syncPolice(g) {
  try {
    await api.guests.syncPolice(g.id)
    await load()
  } catch (e) {
    alert(e.message)
  }
}
async function remove(g) {
  if (!confirm(`确定删除客人 ${g.name}？`)) return
  try {
    await api.guests.remove(g.id)
    await load()
  } catch (e) {
    alert(e.message)
  }
}

onMounted(load)
</script>

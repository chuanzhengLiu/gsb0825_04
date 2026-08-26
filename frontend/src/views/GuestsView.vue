<script setup>
import { onMounted, ref } from 'vue'
import api from '../api'
import { useAppStore } from '../stores/app'

const app = useAppStore()
const keyword = ref('')
const guests = ref([])
const loading = ref(false)

const headers = [
  { title: '姓名', key: 'name' },
  { title: '证件号', key: 'idCard' },
  { title: '电话', key: 'phone' },
  { title: '关联订单', key: 'bookingId', align: 'center' },
  { title: '房间', key: 'roomName' },
  { title: '订单客人', key: 'guestName' },
]

async function load() {
  loading.value = true
  try {
    const params = {}
    if (keyword.value.trim()) params.name = keyword.value.trim()
    guests.value = await api.get('/guests', { params })
  } catch (e) {
    app.toastError(e)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <v-card class="mb-3 pa-3" variant="outlined">
      <div class="d-flex flex-wrap align-center ga-2">
        <v-text-field
          v-model="keyword"
          label="按姓名搜索"
          density="compact"
          hide-details
          clearable
          prepend-inner-icon="mdi-magnify"
          style="max-width: 260px"
          @keyup.enter="load"
          @click:clear="load"
        />
        <v-btn color="primary" variant="tonal" @click="load">搜索</v-btn>
      </div>
    </v-card>

    <v-data-table
      :headers="headers"
      :items="guests"
      :loading="loading"
      items-per-page="15"
      density="compact"
      hover
      no-data-text="暂无客人记录"
    >
      <template #item.idCard="{ item }">{{ item.idCard || '-' }}</template>
      <template #item.phone="{ item }">{{ item.phone || '-' }}</template>
      <template #item.bookingId="{ item }">
        <v-chip v-if="item.bookingId" size="small" variant="tonal" label>#{{ item.bookingId }}</v-chip>
        <span v-else>-</span>
      </template>
      <template #item.roomName="{ item }">{{ item.roomName || '-' }}</template>
      <template #item.guestName="{ item }">{{ item.guestName || '-' }}</template>
    </v-data-table>
  </div>
</template>

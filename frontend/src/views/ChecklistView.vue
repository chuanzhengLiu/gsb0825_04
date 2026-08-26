<template>
  <div style="max-width:520px;margin:0 auto">
    <v-btn variant="text" @click="$router.back()"><v-icon start>mdi-arrow-left</v-icon>返回</v-btn>
    <v-card class="mt-2" v-if="task">
      <v-card-title>清洁检查</v-card-title>
      <v-card-subtitle>{{ room?.name }} · {{ task.scheduledDate }}</v-card-subtitle>
      <v-card-text>
        <v-progress-linear :model-value="progress" color="success" height="8" rounded class="mb-4" />
        <div class="text-caption mb-2">已完成 {{ doneCount }} / {{ checklist.length }}</div>
        <v-list lines="one">
          <v-list-item v-for="item in checklist" :key="item.id" class="px-0">
            <template #prepend>
              <v-checkbox-btn :model-value="item.checked" @update:modelValue="toggle(item, $event)" />
            </template>
            <v-list-item-title :class="{ 'text-decoration-line-through text-grey': item.checked }">
              {{ item.content }}
            </v-list-item-title>
          </v-list-item>
        </v-list>
      </v-card-text>
      <v-card-actions>
        <v-btn block color="success" :disabled="doneCount < checklist.length" @click="markDone">
          全部完成，标记清洁完毕
        </v-btn>
      </v-card-actions>
    </v-card>
    <v-alert v-if="error" type="error" class="mt-4">{{ error }}</v-alert>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import api from '../api'

const route = useRoute()
const router = useRouter()
const taskId = route.params.taskId
const task = ref(null)
const room = ref(null)
const checklist = ref([])
const error = ref('')

const doneCount = computed(() => checklist.value.filter(i => i.checked).length)
const progress = computed(() => checklist.value.length ? (doneCount.value / checklist.value.length) * 100 : 0)

async function load() {
  try {
    const { data } = await api.get(`/cleaning/tasks/${taskId}`)
    task.value = data
    const [cl, rm] = await Promise.all([
      api.get(`/cleaning/tasks/${taskId}/checklist`),
      api.get(`/rooms/${data.roomId}`)
    ])
    checklist.value = cl.data
    room.value = rm.data
  } catch (e) {
    error.value = e.response?.data?.message || '加载失败'
  }
}

async function toggle(item, checked) {
  await api.patch(`/cleaning/checklist/${item.id}`, { checked })
  item.checked = checked
}

async function markDone() {
  await api.patch(`/cleaning/tasks/${taskId}/status`, { status: 'DONE' })
  router.push('/cleaning')
}

onMounted(load)
</script>

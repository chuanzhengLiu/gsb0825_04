<template>
  <div style="max-width: 720px; margin: 0 auto;">
    <v-btn variant="text" prepend-icon="mdi-arrow-left" :to="auth.isManager ? '/cleaning' : '/my-tasks'" class="mb-2">返回</v-btn>

    <v-skeleton-loader v-if="loading" type="article" />

    <template v-else-if="task">
      <v-card flat class="mb-3" rounded="lg">
        <v-card-text>
          <div class="d-flex align-center flex-wrap ga-2">
            <span class="text-h6 font-weight-bold">{{ task.roomNo }} 房清洁</span>
            <v-chip size="small" :color="TASK_STATUS_MAP[task.status]?.color" variant="tonal">
              {{ TASK_STATUS_MAP[task.status]?.label }}
            </v-chip>
            <v-spacer />
            <span class="text-body-2 text-medium-emphasis">计划 {{ task.taskDate }}</span>
          </div>
          <v-row dense class="mt-1">
            <v-col cols="6">
              <div class="text-caption text-medium-emphasis">房型</div>
              <div class="text-body-2">{{ task.roomType }}</div>
            </v-col>
            <v-col cols="6">
              <div class="text-caption text-medium-emphasis">负责人</div>
              <div class="text-body-2">{{ task.assigneeName }}</div>
            </v-col>
            <v-col cols="12" v-if="task.remark">
              <div class="text-caption text-medium-emphasis">备注</div>
              <div class="text-body-2">{{ task.remark }}</div>
            </v-col>
          </v-row>
          <v-progress-linear
            :model-value="items.length ? (doneCount / items.length) * 100 : 0"
            height="10"
            rounded
            color="success"
            track-color="grey-lighten-2"
          />
          <div class="text-caption text-center mt-1">检查清单完成进度 {{ doneCount }}/{{ items.length }}</div>
        </v-card-text>
      </v-card>

      <v-card flat rounded="lg">
        <v-card-title class="text-subtitle-1">
          <v-icon class="mr-2">mdi-clipboard-check</v-icon>清洁检查清单
        </v-card-title>
        <v-card-text>
          <v-list density="comfortable" class="check-list">
            <v-list-item v-for="item in items" :key="item.id" rounded="lg" class="mb-1 check-item"
              :class="{ checked: item.checked }">
              <v-list-item-content>
                <v-list-item-title class="text-body-1">
                  <v-icon v-if="item.checked" color="success" class="mr-2">mdi-checkbox-marked-circle</v-icon>
                  <v-icon v-else color="grey-lighten-1" class="mr-2">mdi-checkbox-blank-circle-outline</v-icon>
                  {{ item.name }}
                  <v-chip v-if="item.required" size="x-small" color="error" variant="plain" class="ml-1">必检</v-chip>
                </v-list-item-title>
              </v-list-item-content>
              <template #append>
                <v-switch
                  :model-value="item.checked"
                  color="success"
                  hide-details
                  density="compact"
                  :disabled="['DONE','INSPECTED','CANCELLED'].includes(task.status)"
                  @update:model-value="(v) => toggleItem(item, v)"
                />
              </template>
            </v-list-item>
          </v-list>
        </v-card-text>
      </v-card>

      <div class="d-flex flex-wrap ga-2 mt-4">
        <v-btn
          v-if="['PENDING','ASSIGNED'].includes(task.status)"
          color="info" variant="flat" block class="flex-grow-1"
          @click="changeStatus('IN_PROGRESS')"
        >
          <v-icon class="mr-2">mdi-play</v-icon>开始清洁
        </v-btn>
        <v-btn
          v-if="['ASSIGNED','IN_PROGRESS'].includes(task.status)"
          color="success" variant="flat" block class="flex-grow-1"
          @click="changeStatus('DONE')"
        >
          <v-icon class="mr-2">mdi-check-all</v-icon>完成清洁
        </v-btn>
        <v-btn
          v-if="auth.isManager && task.status === 'DONE'"
          color="primary" variant="flat" block class="flex-grow-1"
          @click="changeStatus('INSPECTED')"
        >
          <v-icon class="mr-2">mdi-clipboard-check-outline</v-icon>店长检查确认
        </v-btn>
        <v-btn
          prepend-icon="mdi-alert-circle"
          color="error" variant="tonal" block class="flex-grow-1"
          :to="{ path: '/exceptions', query: { roomId: task.roomId, taskId: task.id } }"
        >
          上报异常
        </v-btn>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import api from '../api'
import { useAuthStore } from '../store/auth'
import { useUiStore } from '../store/ui'
import { TASK_STATUS_MAP } from '../constants'

const route = useRoute()
const auth = useAuthStore()
const ui = useUiStore()
const task = ref(null)
const items = ref([])
const loading = ref(true)

const doneCount = computed(() => items.value.filter((i) => i.checked).length)
const missingRequired = computed(() => items.value.filter((i) => i.required && !i.checked).length)

async function load() {
  loading.value = true
  try {
    const id = route.params.id
    const [t, list] = await Promise.all([
      api.get(`/api/cleaning-tasks/${id}`),
      api.get(`/api/cleaning-tasks/${id}/checklist`)
    ])
    task.value = t
    items.value = list
  } catch (e) {
    ui.error(e.message)
  } finally {
    loading.value = false
  }
}

async function toggleItem(item, checked) {
  item.checked = checked
  try {
    const updated = await api.patch(`/api/checklist-items/${item.id}`, { checked })
    item.checked = updated.checked
    if (checked) {
      ui.success(`已勾选：${item.name}`)
    }
  } catch (e) {
    item.checked = !checked
    ui.error(e.message)
  }
}

async function changeStatus(status) {
  if (status === 'DONE' && missingRequired.value > 0) {
    ui.error(`还有 ${missingRequired.value} 项必检检查项未完成，不能完工`)
    return
  }
  try {
    await api.post(`/api/cleaning-tasks/${task.value.id}/status`, { status })
    ui.success(status === 'IN_PROGRESS' ? '已开始清洁' : status === 'DONE' ? '清洁完成，已提交店长检查' : '已检查确认')
    await load()
  } catch (e) {
    ui.error(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.check-item {
  border: 1px solid #e0e0e0;
}
.check-item.checked {
  background: #f1f8e9;
  border-color: #aed581;
}
</style>

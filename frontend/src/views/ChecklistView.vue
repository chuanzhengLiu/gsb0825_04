<script setup>
import { computed, onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import api from '../api'
import { useAppStore } from '../stores/app'
import { fmtDate, taskStatus } from '../utils/dicts'

const app = useAppStore()
const date = ref(dayjs().format('YYYY-MM-DD'))
const tasks = ref([])
const loadingTasks = ref(false)
const currentTask = ref(null)
const items = ref([])
const loadingItems = ref(false)
const completing = ref(false)

const checkedCount = computed(() => items.value.filter((i) => i.checked).length)
const progress = computed(() => (items.value.length ? Math.round((checkedCount.value / items.value.length) * 100) : 0))
const allChecked = computed(() => items.value.length > 0 && checkedCount.value === items.value.length)

// 兼容后端返回的不同字段命名
function normalize(list) {
  return (list || []).map((it) => ({
    recordId: it.recordId ?? it.id,
    content: it.content ?? it.itemContent ?? it.title ?? '',
    checked: it.checked ?? it.done ?? (it.checkedAt != null) ?? false,
    checkedAt: it.checkedAt ?? null,
    sortOrder: it.sortOrder ?? 0,
  }))
}

async function loadTasks() {
  loadingTasks.value = true
  currentTask.value = null
  items.value = []
  try {
    tasks.value = await api.get('/tasks', { params: { date: date.value } })
    if (tasks.value.length) selectTask(tasks.value[0])
  } catch (e) {
    app.toastError(e)
  } finally {
    loadingTasks.value = false
  }
}

async function selectTask(task) {
  currentTask.value = task
  loadingItems.value = true
  try {
    const list = await api.get(`/tasks/${task.id}/checklist`)
    items.value = normalize(list).sort((a, b) => a.sortOrder - b.sortOrder)
  } catch (e) {
    app.toastError(e)
  } finally {
    loadingItems.value = false
  }
}

async function toggle(item) {
  // 先本地切换，失败回滚
  const old = item.checked
  item.checked = !old
  try {
    await api.post(`/tasks/${currentTask.value.id}/checklist/${item.recordId}/toggle`)
  } catch (e) {
    item.checked = old
    app.toastError(e)
  }
}

async function startTask() {
  try {
    await api.post(`/tasks/${currentTask.value.id}/start`)
    app.toast('已开始清洁')
    reloadCurrent()
  } catch (e) {
    app.toastError(e)
  }
}

async function completeTask() {
  completing.value = true
  try {
    await api.post(`/tasks/${currentTask.value.id}/complete`)
    app.toast('清洁已完成')
    reloadCurrent()
  } catch (e) {
    // 清单未全勾时后端返回 400，直接提示 message
    app.toastError(e)
  } finally {
    completing.value = false
  }
}

async function reloadCurrent() {
  const id = currentTask.value?.id
  await loadTasks()
  const t = tasks.value.find((x) => x.id === id)
  if (t) await selectTask(t)
}

onMounted(loadTasks)
</script>

<template>
  <div class="checklist-page mx-auto" style="max-width: 640px">
    <!-- 日期选择 -->
    <v-text-field
      v-model="date"
      type="date"
      label="任务日期"
      density="comfortable"
      class="mb-3"
      @change="loadTasks"
    />

    <!-- 任务选择（大按钮，适合手机点按） -->
    <v-progress-linear v-if="loadingTasks" indeterminate class="mb-2" />
    <div v-if="tasks.length" class="d-flex flex-wrap ga-2 mb-3">
      <v-btn
        v-for="t in tasks"
        :key="t.id"
        :color="currentTask?.id === t.id ? 'primary' : undefined"
        :variant="currentTask?.id === t.id ? 'elevated' : 'tonal'"
        size="large"
        @click="selectTask(t)"
      >
        {{ t.roomName || `房间#${t.roomId}` }}
      </v-btn>
    </div>
    <v-alert v-else-if="!loadingTasks" type="info" variant="tonal" class="mb-3">
      {{ fmtDate(date) }} 暂无清洁任务
    </v-alert>

    <template v-if="currentTask">
      <!-- 任务信息 + 进度 -->
      <v-card variant="outlined" class="mb-3 pa-3">
        <div class="d-flex align-center flex-wrap ga-2">
          <span class="text-h6">{{ currentTask.roomName || `房间#${currentTask.roomId}` }}</span>
          <v-chip :color="taskStatus(currentTask.status).color" size="small" label>
            {{ taskStatus(currentTask.status).text }}
          </v-chip>
          <span v-if="currentTask.cleanerName" class="text-body-2 text-medium-emphasis">
            保洁员：{{ currentTask.cleanerName }}
          </span>
        </div>
        <v-progress-linear
          class="mt-3"
          :model-value="progress"
          :color="allChecked ? 'green' : 'primary'"
          height="14"
          rounded
        >
          <span class="text-caption">{{ checkedCount }}/{{ items.length }}</span>
        </v-progress-linear>
      </v-card>

      <!-- 清单项（大勾选框） -->
      <v-progress-linear v-if="loadingItems" indeterminate class="mb-2" />
      <v-card v-else variant="outlined">
        <v-list lines="two">
          <v-list-item
            v-for="item in items"
            :key="item.recordId"
            class="check-item"
            @click="toggle(item)"
          >
            <template #prepend>
              <v-checkbox-btn :model-value="item.checked" color="green" class="big-check" @click.stop="toggle(item)" />
            </template>
            <v-list-item-title :class="{ 'text-decoration-line-through text-medium-emphasis': item.checked }">
              {{ item.content }}
            </v-list-item-title>
            <v-list-item-subtitle v-if="item.checkedAt">完成于 {{ item.checkedAt }}</v-list-item-subtitle>
          </v-list-item>
          <div v-if="!items.length" class="text-center text-medium-emphasis py-6">该任务暂无清单项</div>
        </v-list>
      </v-card>

      <!-- 操作按钮 -->
      <div class="mt-4 d-flex flex-column ga-2">
        <v-btn
          v-if="currentTask.status === 'ASSIGNED'"
          color="orange"
          size="x-large"
          block
          @click="startTask"
        >开始清洁</v-btn>
        <v-btn
          v-if="currentTask.status === 'IN_PROGRESS'"
          color="green"
          size="x-large"
          block
          :disabled="!allChecked"
          :loading="completing"
          @click="completeTask"
        >
          {{ allChecked ? '完成清洁' : `完成清洁（还有 ${items.length - checkedCount} 项未勾选）` }}
        </v-btn>
        <v-chip v-if="currentTask.status === 'DONE'" color="green" size="large" label class="justify-center">
          ✔ 本任务已完成
        </v-chip>
      </div>
    </template>
  </div>
</template>

<style scoped>
.check-item {
  min-height: 56px;
  cursor: pointer;
}
:deep(.big-check .v-selection-control__input) {
  font-size: 28px;
}
:deep(.big-check .v-icon) {
  font-size: 32px;
}
</style>

<template>
  <div class="page-container">
    <div class="page-title">清洁排班</div>
    <div class="page-subtitle">退房自动生成清洁任务，拖拽任务卡片到保洁员列即可调整分配</div>

    <v-card rounded="lg" class="mb-4">
      <v-card-text class="d-flex align-center flex-wrap ga-3 py-3">
        <v-btn icon="mdi-chevron-left" variant="tonal" @click="prevDay" />
        <v-btn icon="mdi-chevron-right" variant="tonal" @click="nextDay" />
        <v-btn variant="tonal" @click="goToday" class="ml-1">今天</v-btn>
        <v-text-field v-model="dateStr" type="date" variant="outlined" density="comfortable"
          hide-details style="max-width:180px" class="ml-2" @update:model-value="load" />
        <v-spacer />
        <span class="text-body-2 text-medium-emphasis">
          共 {{ tasks.length }} 个任务 · 未分配 {{ unassignedTasks.length }} 个
        </span>
        <v-btn color="primary" prepend-icon="mdi-auto-fix" variant="flat"
          @click="autoAssignAll" :disabled="unassignedTasks.length === 0">
          一键智能分配
        </v-btn>
        <v-btn color="success" prepend-icon="mdi-plus" variant="flat" @click="openCreate">
          手动添加
        </v-btn>
      </v-card-text>
    </v-card>

    <div class="schedule-board">
      <v-card rounded="lg" class="cleaner-column unassigned"
        :class="{ 'drag-over': dragOverCleaner === 'unassigned' }"
        @dragover.prevent="dragOverCleaner = 'unassigned'"
        @dragleave="dragOverCleaner = null"
        @drop.prevent="onDrop(null)">
        <v-card-title class="text-subtitle-2 py-2 justify-space-between">
          <span><v-icon start size="18">mdi-account-question</v-icon>未分配</span>
          <v-chip size="x-small" color="error" variant="tonal">{{ unassignedTasks.length }}</v-chip>
        </v-card-title>
        <v-divider />
        <div class="task-list">
          <v-card v-for="t in unassignedTasks" :key="t.id" class="task-card"
            :class="taskCardClass(t.status)" draggable="true"
            @dragstart="onDragStart(t)" @dragend="onDragEnd"
            @click="openTask(t)">
            <div class="d-flex align-center">
              <v-icon start size="16">mdi-broom</v-icon>
              <span class="font-weight-medium text-body-2">{{ roomLabel(t.roomId) }}</span>
            </div>
            <div class="text-caption text-medium-emphasis mt-1">{{ t.notes || '退房清洁' }}</div>
            <div class="text-caption mt-1">
              <v-chip size="x-small" :color="taskStatusColor(t.status)" variant="tonal" label>
                {{ TASK_STATUS_LABELS[t.status] }}
              </v-chip>
            </div>
          </v-card>
          <div v-if="unassignedTasks.length === 0" class="text-center text-caption text-medium-emphasis pa-4">
            暂无未分配任务
          </div>
        </div>
      </v-card>

      <v-card v-for="cleaner in cleaners" :key="cleaner.id" rounded="lg" class="cleaner-column"
        :class="{ 'drag-over': dragOverCleaner === cleaner.id }"
        @dragover.prevent="dragOverCleaner = cleaner.id"
        @dragleave="dragOverCleaner = null"
        @drop.prevent="onDrop(cleaner.id)">
        <v-card-title class="text-subtitle-2 py-2 justify-space-between">
          <span>
            <v-avatar size="22" class="mr-1" :color="cleaner.color" variant="flat">
              <span class="text-caption white--text">{{ cleaner.name.charAt(0) }}</span>
            </v-avatar>
            {{ cleaner.name }}
          </span>
          <v-chip size="x-small" variant="tonal" :color="cleaner.color">
            {{ tasksFor(cleaner.id).length }}
          </v-chip>
        </v-card-title>
        <v-divider />
        <div class="task-list">
          <v-card v-for="t in tasksFor(cleaner.id)" :key="t.id" class="task-card"
            :class="taskCardClass(t.status)" draggable="true"
            @dragstart="onDragStart(t)" @dragend="onDragEnd"
            @click="openTask(t)">
            <div class="d-flex align-center">
              <v-icon start size="16">mdi-broom</v-icon>
              <span class="font-weight-medium text-body-2">{{ roomLabel(t.roomId) }}</span>
            </div>
            <div class="text-caption text-medium-emphasis mt-1">{{ t.notes || '退房清洁' }}</div>
            <div class="d-flex align-center mt-1 ga-2">
              <v-chip size="x-small" :color="taskStatusColor(t.status)" variant="tonal" label>
                {{ TASK_STATUS_LABELS[t.status] }}
              </v-chip>
              <v-btn size="x-small" variant="text" icon="mdi-check-circle" color="success"
                @click.stop="markComplete(t)" v-if="t.status !== 'COMPLETED'" />
            </div>
          </v-card>
          <div v-if="tasksFor(cleaner.id).length === 0" class="text-center text-caption text-medium-emphasis pa-4">
            拖入任务分配给该保洁员
          </div>
        </div>
      </v-card>
    </div>

    <v-dialog v-model="taskOpen" max-width="440">
      <v-card v-if="selectedTask">
        <v-card-title>清洁任务详情</v-card-title>
        <v-card-text>
          <v-list density="compact">
            <v-list-item><template #prepend><v-icon>mdi-identifier</v-icon></template>
              <v-list-item-title>{{ selectedTask.taskNo }}</v-list-item-title></v-list-item>
            <v-list-item><template #prepend><v-icon>mdi-door</v-icon></template>
              <v-list-item-title>{{ roomLabel(selectedTask.roomId) }}</v-list-item-title></v-list-item>
            <v-list-item><template #prepend><v-icon>mdi-calendar</v-icon></template>
              <v-list-item-title>{{ selectedTask.scheduledDate }}</v-list-item-title></v-list-item>
            <v-list-item><template #prepend><v-icon>mdi-account</v-icon></template>
              <v-list-item-title>{{ cleanerLabel(selectedTask.cleanerId) || '未分配' }}</v-list-item-title></v-list-item>
            <v-list-item><template #prepend><v-icon>mdi-information</v-icon></template>
              <v-list-item-title>{{ selectedTask.notes || '-' }}</v-list-item-title></v-list-item>
          </v-list>
        </v-card-text>
        <v-card-actions>
          <v-btn color="error" variant="text" @click="removeTask">删除</v-btn>
          <v-spacer />
          <v-btn @click="taskOpen = false">关闭</v-btn>
          <v-btn color="primary" variant="flat" prepend-icon="mdi-check-circle"
            v-if="selectedTask.status !== 'COMPLETED'" @click="goChecklist">
            填写检查清单
          </v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <v-dialog v-model="createOpen" max-width="440">
      <v-card>
        <v-card-title>手动添加清洁任务</v-card-title>
        <v-card-text>
          <v-select v-model="createForm.roomId" :items="roomOptions" item-title="label" item-value="id"
            label="房间" variant="outlined" density="comfortable" />
          <v-select v-model="createForm.cleanerId" :items="cleanerOptions" item-title="name" item-value="id"
            label="分配保洁员(可选)" variant="outlined" density="comfortable" clearable />
          <v-text-field v-model="createForm.scheduledDate" label="计划日期" type="date"
            variant="outlined" density="comfortable" />
          <v-text-field v-model="createForm.notes" label="备注" variant="outlined" density="comfortable" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="createOpen = false">取消</v-btn>
          <v-btn color="primary" variant="flat" @click="createTask">创建</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import dayjs from 'dayjs'
import { useRouter } from 'vue-router'
import { api, TASK_STATUS_LABELS } from '../api'

const router = useRouter()
const dateStr = ref(dayjs().format('YYYY-MM-DD'))
const tasks = ref([])
const cleaners = ref([])
const rooms = ref([])
const dragOverCleaner = ref(null)
const draggingTask = ref(null)
const taskOpen = ref(false)
const selectedTask = ref(null)
const createOpen = ref(false)
const createForm = ref({ roomId: null, cleanerId: null, scheduledDate: dateStr.value, notes: '' })

const roomMap = computed(() => Object.fromEntries(rooms.value.map(r => [r.id, r])))
const cleanerMap = computed(() => Object.fromEntries(cleaners.value.map(c => [c.id, c])))
const roomOptions = computed(() => rooms.value.map(r => ({ id: r.id, label: `${r.roomNumber} ${r.name}` })))
const cleanerOptions = computed(() => cleaners.value)

const unassignedTasks = computed(() => tasks.value.filter(t => !t.cleanerId))

function tasksFor(cleanerId) {
  return tasks.value.filter(t => t.cleanerId === cleanerId)
}
function roomLabel(id) {
  const r = roomMap.value[id]
  return r ? `${r.roomNumber} ${r.name}` : '-'
}
function cleanerLabel(id) {
  return cleanerMap.value[id]?.name || ''
}
function taskStatusColor(s) {
  return { PENDING: 'error', ASSIGNED: 'warning', IN_PROGRESS: 'info', COMPLETED: 'success' }[s]
}
function taskCardClass(s) {
  return { 'task-done': s === 'COMPLETED' }
}

async function load() {
  try {
    const start = dateStr.value
    const end = dateStr.value
    const [t, c, r] = await Promise.all([
      api.cleaning.list({ start, end }),
      api.cleaners.list(),
      api.rooms.list()
    ])
    tasks.value = t
    cleaners.value = c
    rooms.value = r
  } catch (e) {
    console.error(e)
  }
}

function prevDay() { dateStr.value = dayjs(dateStr.value).subtract(1, 'day').format('YYYY-MM-DD'); load() }
function nextDay() { dateStr.value = dayjs(dateStr.value).add(1, 'day').format('YYYY-MM-DD'); load() }
function goToday() { dateStr.value = dayjs().format('YYYY-MM-DD'); load() }

function onDragStart(task) {
  draggingTask.value = task
}
function onDragEnd() {
  draggingTask.value = null
  dragOverCleaner.value = null
}
async function onDrop(cleanerId) {
  const task = draggingTask.value
  dragOverCleaner.value = null
  if (!task) return
  if ((task.cleanerId || null) === (cleanerId || null)) return
  try {
    await api.cleaning.assign(task.id, cleanerId)
    await load()
  } catch (e) {
    alert(e.message)
  }
}

async function autoAssignAll() {
  try {
    for (const t of unassignedTasks.value) {
      await api.cleaning.autoAssign(t.id)
    }
    await load()
  } catch (e) {
    alert(e.message)
  }
}

async function markComplete(t) {
  try {
    await api.cleaning.updateStatus(t.id, 'COMPLETED')
    await load()
  } catch (e) {
    alert(e.message)
  }
}

function openTask(t) {
  selectedTask.value = t
  taskOpen.value = true
}

function goChecklist() {
  const id = selectedTask.value.id
  taskOpen.value = false
  router.push(`/checklist/${id}`)
}

function openCreate() {
  createForm.value = { roomId: rooms.value[0]?.id || null, cleanerId: null, scheduledDate: dateStr.value, notes: '' }
  createOpen.value = true
}

async function createTask() {
  try {
    await api.cleaning.create(createForm.value)
    createOpen.value = false
    await load()
  } catch (e) {
    alert(e.message)
  }
}

async function removeTask() {
  if (!confirm('确定删除该清洁任务？')) return
  try {
    await api.cleaning.remove(selectedTask.value.id)
    taskOpen.value = false
    await load()
  } catch (e) {
    alert(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.schedule-board {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 12px;
}
.cleaner-column {
  min-height: 300px;
  transition: background 0.15s;
}
.cleaner-column.unassigned {
  border: 2px dashed #BDBDBD;
}
.cleaner-column.drag-over {
  background: #E8F5E9;
  border-color: #43A047;
}
.task-list {
  padding: 8px;
  min-height: 200px;
  max-height: 60vh;
  overflow-y: auto;
}
.task-card {
  padding: 8px 10px;
  margin-bottom: 6px;
  cursor: grab;
  border-left: 3px solid #1E88E5;
  transition: box-shadow 0.15s, transform 0.1s;
}
.task-card:hover {
  box-shadow: 0 2px 8px rgba(0,0,0,0.12);
}
.task-card:active {
  cursor: grabbing;
}
.task-done {
  opacity: 0.65;
  border-left-color: #43A047;
}
.ga-2 { gap: 8px; }
</style>

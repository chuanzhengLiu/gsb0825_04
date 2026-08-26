<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import api from '../api'
import { useAppStore } from '../stores/app'
import { roomName } from '../utils/dicts'
import ConfirmDialog from '../components/ConfirmDialog.vue'
import TaskCard from '../components/TaskCard.vue'

const app = useAppStore()
const date = ref(dayjs().format('YYYY-MM-DD'))
const tasks = ref([])
const cleaners = ref([])
const rooms = ref([])
const loading = ref(false)

const activeCleaners = computed(() => cleaners.value.filter((c) => c.active !== false))
const unassignedTasks = computed(() => tasks.value.filter((t) => !t.cleanerId))
const tasksOf = (cleanerId) => tasks.value.filter((t) => t.cleanerId === cleanerId)

async function load() {
  loading.value = true
  try {
    tasks.value = await api.get('/tasks', { params: { date: date.value } })
  } catch (e) {
    app.toastError(e)
  } finally {
    loading.value = false
  }
}

function shiftDay(n) {
  date.value = dayjs(date.value).add(n, 'day').format('YYYY-MM-DD')
  load()
}

// ---------- 拖拽 ----------
const dragId = ref(null)
const dragOver = ref(null)
function onDragStart(e, task) {
  dragId.value = task.id
  e.dataTransfer.effectAllowed = 'move'
  e.dataTransfer.setData('text/plain', String(task.id))
}
function onDragEnd() {
  dragId.value = null
  dragOver.value = null
}
function onDrop(e, zone) {
  e.preventDefault()
  const id = Number(e.dataTransfer.getData('text/plain')) || dragId.value
  dragOver.value = null
  if (!id) return
  moveTask(id, zone)
}

// zone: { type: 'cleaner', cleanerId } | { type: 'unassigned' } | { type: 'date', date }
async function moveTask(id, zone) {
  const task = tasks.value.find((t) => t.id === id)
  if (!task) return
  try {
    if (zone.type === 'cleaner') {
      if (task.cleanerId === zone.cleanerId) return
      await api.post(`/tasks/${id}/assign`, { cleanerId: zone.cleanerId })
      app.toast('已分配')
    } else if (zone.type === 'unassigned') {
      if (!task.cleanerId) return
      await api.put(`/tasks/${id}`, { cleanerId: null })
      app.toast('已改为未分配')
    } else if (zone.type === 'date') {
      if (task.taskDate === zone.date) return
      await api.put(`/tasks/${id}`, { taskDate: zone.date })
      app.toast(`已调整到 ${zone.date}`)
    }
    load()
  } catch (e) {
    app.toastError(e)
  }
}

// ---------- 任务操作 ----------
async function startTask(task) {
  try {
    await api.post(`/tasks/${task.id}/start`)
    app.toast('已开始清洁')
    load()
  } catch (e) {
    app.toastError(e)
  }
}

async function completeTask(task) {
  try {
    await api.post(`/tasks/${task.id}/complete`)
    app.toast('清洁已完成')
    load()
  } catch (e) {
    // 清单未全勾时后端返回 400，message 直接提示
    app.toastError(e)
  }
}

// ---------- 新建任务 ----------
const taskDialog = ref(false)
const taskForm = reactive({ roomId: null, taskDate: '', note: '' })
const taskSaving = ref(false)
function openTaskDialog() {
  Object.assign(taskForm, { roomId: null, taskDate: date.value, note: '' })
  taskDialog.value = true
}
async function saveTask() {
  if (!taskForm.roomId || !taskForm.taskDate) {
    app.toast('请选择房间和日期', 'warning')
    return
  }
  taskSaving.value = true
  try {
    await api.post('/tasks', { roomId: taskForm.roomId, taskDate: taskForm.taskDate, note: taskForm.note })
    app.toast('任务已创建')
    taskDialog.value = false
    load()
  } catch (e) {
    app.toastError(e)
  } finally {
    taskSaving.value = false
  }
}

// ---------- 保洁员管理 ----------
const cleanerDialog = ref(false)
const cleanerSaving = ref(false)
const cleanerEditingId = ref(null)
const cleanerForm = reactive({ name: '', phone: '', active: true })
const confirmOpen = ref(false)
const cleanerToDelete = ref(null)

function resetCleanerForm() {
  cleanerEditingId.value = null
  Object.assign(cleanerForm, { name: '', phone: '', active: true })
}
function editCleaner(c) {
  cleanerEditingId.value = c.id
  Object.assign(cleanerForm, { name: c.name || '', phone: c.phone || '', active: c.active !== false })
}
async function saveCleaner() {
  if (!cleanerForm.name) {
    app.toast('请填写姓名', 'warning')
    return
  }
  cleanerSaving.value = true
  try {
    if (cleanerEditingId.value) {
      await api.put(`/cleaners/${cleanerEditingId.value}`, { ...cleanerForm })
      app.toast('保洁员已更新')
    } else {
      await api.post('/cleaners', { ...cleanerForm })
      app.toast('保洁员已添加')
    }
    resetCleanerForm()
    loadCleaners()
  } catch (e) {
    app.toastError(e)
  } finally {
    cleanerSaving.value = false
  }
}
function askDeleteCleaner(c) {
  cleanerToDelete.value = c
  confirmOpen.value = true
}
async function doDeleteCleaner() {
  try {
    await api.delete(`/cleaners/${cleanerToDelete.value.id}`)
    app.toast('已删除')
    loadCleaners()
    load()
  } catch (e) {
    app.toastError(e)
  }
}

async function loadCleaners() {
  try {
    cleaners.value = await api.get('/cleaners')
  } catch (e) {
    app.toastError(e)
  }
}

onMounted(() => {
  load()
  loadCleaners()
  api.get('/rooms').then((r) => { rooms.value = r || [] }).catch(() => {})
})
</script>

<template>
  <div>
    <!-- 工具栏 -->
    <div class="d-flex flex-wrap align-center ga-2 mb-3">
      <v-btn
        icon="mdi-chevron-left"
        variant="tonal"
        size="small"
        :class="{ 'drop-target': dragOver === 'prev' }"
        @click="shiftDay(-1)"
        @dragover.prevent="dragOver = 'prev'"
        @dragleave="dragOver = null"
        @drop="onDrop($event, { type: 'date', date: dayjs(date).subtract(1, 'day').format('YYYY-MM-DD') })"
      />
      <v-text-field
        v-model="date"
        type="date"
        label="日期"
        density="compact"
        hide-details
        style="max-width: 170px"
        @change="load"
      />
      <v-btn
        icon="mdi-chevron-right"
        variant="tonal"
        size="small"
        :class="{ 'drop-target': dragOver === 'next' }"
        @click="shiftDay(1)"
        @dragover.prevent="dragOver = 'next'"
        @dragleave="dragOver = null"
        @drop="onDrop($event, { type: 'date', date: dayjs(date).add(1, 'day').format('YYYY-MM-DD') })"
      />
      <v-btn variant="tonal" size="small" @click="date = dayjs().format('YYYY-MM-DD'); load()">今天</v-btn>
      <v-spacer />
      <v-btn variant="tonal" prepend-icon="mdi-account-hard-hat-outline" @click="cleanerDialog = true">保洁员管理</v-btn>
      <v-btn color="primary" prepend-icon="mdi-plus" @click="openTaskDialog">新建任务</v-btn>
    </div>
    <div class="text-caption text-medium-emphasis mb-2">
      拖拽任务卡片可在保洁员之间分配；拖到左右箭头可调整任务日期。
    </div>

    <v-progress-linear v-if="loading" indeterminate class="mb-2" />

    <!-- 看板 -->
    <div class="board">
      <!-- 未分配列 -->
      <div
        class="board-col"
        :class="{ 'drop-target': dragOver === 'unassigned' }"
        @dragover.prevent="dragOver = 'unassigned'"
        @dragleave="dragOver = null"
        @drop="onDrop($event, { type: 'unassigned' })"
      >
        <div class="col-header">
          <v-icon size="small" class="mr-1">mdi-inbox-outline</v-icon>未分配
          <v-chip size="x-small" class="ml-2">{{ unassignedTasks.length }}</v-chip>
        </div>
        <TaskCard
          v-for="t in unassignedTasks"
          :key="t.id"
          :task="t"
          :dragging="dragId === t.id"
          @dragstart="onDragStart"
          @dragend="onDragEnd"
          @start="startTask"
          @complete="completeTask"
        />
        <div v-if="!unassignedTasks.length" class="empty-hint">无未分配任务</div>
      </div>

      <!-- 每个保洁员一列 -->
      <div
        v-for="c in activeCleaners"
        :key="c.id"
        class="board-col"
        :class="{ 'drop-target': dragOver === c.id }"
        @dragover.prevent="dragOver = c.id"
        @dragleave="dragOver = null"
        @drop="onDrop($event, { type: 'cleaner', cleanerId: c.id })"
      >
        <div class="col-header">
          <v-icon size="small" class="mr-1">mdi-account-outline</v-icon>{{ c.name }}
          <v-chip size="x-small" class="ml-2">{{ tasksOf(c.id).length }}</v-chip>
          <div class="text-caption text-medium-emphasis ml-auto">{{ c.phone }}</div>
        </div>
        <TaskCard
          v-for="t in tasksOf(c.id)"
          :key="t.id"
          :task="t"
          :dragging="dragId === t.id"
          @dragstart="onDragStart"
          @dragend="onDragEnd"
          @start="startTask"
          @complete="completeTask"
        />
        <div v-if="!tasksOf(c.id).length" class="empty-hint">拖拽任务到此分配</div>
      </div>
      <div v-if="!activeCleaners.length && !loading" class="text-medium-emphasis pa-4">
        暂无保洁员，请先点击右上角「保洁员管理」添加。
      </div>
    </div>

    <!-- 新建任务对话框 -->
    <v-dialog v-model="taskDialog" max-width="440">
      <v-card>
        <v-card-title>新建清洁任务</v-card-title>
        <v-card-text>
          <v-select
            v-model="taskForm.roomId"
            :items="rooms"
            :item-title="(r) => roomName(r)"
            item-value="id"
            label="房间 *"
            class="mb-2"
          />
          <v-text-field v-model="taskForm.taskDate" type="date" label="任务日期 *" class="mb-2" />
          <v-textarea v-model="taskForm.note" label="备注" rows="2" auto-grow />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="taskDialog = false">取消</v-btn>
          <v-btn color="primary" :loading="taskSaving" @click="saveTask">创建</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- 保洁员管理对话框 -->
    <v-dialog v-model="cleanerDialog" max-width="560" scrollable>
      <v-card>
        <v-card-title>保洁员管理</v-card-title>
        <v-card-text>
          <v-row dense align="center" class="mb-2">
            <v-col cols="12" sm="4">
              <v-text-field v-model="cleanerForm.name" label="姓名 *" density="compact" hide-details />
            </v-col>
            <v-col cols="12" sm="4">
              <v-text-field v-model="cleanerForm.phone" label="电话" density="compact" hide-details />
            </v-col>
            <v-col cols="6" sm="2">
              <v-switch v-model="cleanerForm.active" label="在职" color="green" density="compact" hide-details />
            </v-col>
            <v-col cols="6" sm="2" class="d-flex ga-1">
              <v-btn color="primary" size="small" :loading="cleanerSaving" @click="saveCleaner">
                {{ cleanerEditingId ? '保存' : '添加' }}
              </v-btn>
              <v-btn v-if="cleanerEditingId" size="small" variant="text" @click="resetCleanerForm">取消</v-btn>
            </v-col>
          </v-row>
          <v-divider class="my-2" />
          <v-list density="compact">
            <v-list-item v-for="c in cleaners" :key="c.id">
              <v-list-item-title>
                {{ c.name }}
                <v-chip v-if="c.active === false" size="x-small" color="grey" class="ml-1" label>停用</v-chip>
              </v-list-item-title>
              <v-list-item-subtitle>{{ c.phone || '-' }}</v-list-item-subtitle>
              <template #append>
                <v-btn icon="mdi-pencil-outline" size="small" variant="text" @click="editCleaner(c)" />
                <v-btn icon="mdi-delete-outline" size="small" variant="text" color="error" @click="askDeleteCleaner(c)" />
              </template>
            </v-list-item>
            <div v-if="!cleaners.length" class="text-center text-medium-emphasis py-4">暂无保洁员</div>
          </v-list>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="cleanerDialog = false">关闭</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <ConfirmDialog
      v-model="confirmOpen"
      title="删除保洁员"
      :text="`确定删除保洁员「${cleanerToDelete?.name}」吗？`"
      @confirm="doDeleteCleaner"
    />
  </div>
</template>

<style scoped>
.board {
  display: flex;
  gap: 12px;
  overflow-x: auto;
  align-items: flex-start;
  padding-bottom: 8px;
}
.board-col {
  min-width: 240px;
  width: 260px;
  flex-shrink: 0;
  background: #f5f5f5;
  border-radius: 10px;
  padding: 8px;
  min-height: 200px;
  transition: outline 0.1s;
}
.board-col.drop-target,
.drop-target {
  outline: 2px dashed #1565c0;
  outline-offset: 2px;
}
.col-header {
  display: flex;
  align-items: center;
  font-weight: 500;
  padding: 4px 4px 8px;
}
.empty-hint {
  text-align: center;
  color: #9e9e9e;
  font-size: 12px;
  padding: 16px 0;
}
</style>

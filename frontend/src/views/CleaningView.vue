<template>
  <div>
    <div class="d-flex align-center flex-wrap ga-3 mb-4">
      <h2 class="text-h6">清洁排班</h2>
      <v-spacer />
      <v-text-field v-model="from" type="date" label="起" density="compact" hide-details style="max-width:160px" @update:modelValue="load" />
      <v-text-field v-model="to" type="date" label="止" density="compact" hide-details style="max-width:160px" @update:modelValue="load" />
    </div>

    <v-alert v-if="error" type="error" class="mb-4" closable @click:close="error = ''">{{ error }}</v-alert>
    <v-alert type="info" variant="tonal" density="compact" class="mb-4">
      拖动任务卡片到某位保洁员列即可改派；退房时系统会按负载自动分配。
    </v-alert>

    <div class="board">
      <!-- 未分配列 -->
      <div class="column" @dragover.prevent @drop="onDrop(null)">
        <div class="column-head">
          <v-icon size="18">mdi-account-question</v-icon> 未分配
          <v-chip size="x-small" class="ml-1">{{ grouped['']?.length || 0 }}</v-chip>
        </div>
        <TaskCard v-for="t in grouped[''] || []" :key="t.id" :task="t" :rooms="roomMap"
          @dragstart="onDragStart(t)" @open="openChecklist(t)" @status="cycleStatus(t)" />
      </div>
      <!-- 每位保洁员一列 -->
      <div v-for="c in cleaners" :key="c.id" class="column" @dragover.prevent @drop="onDrop(c.id)">
        <div class="column-head">
          <v-icon size="18">mdi-account</v-icon> {{ c.name }}
          <v-chip size="x-small" class="ml-1">{{ grouped[c.id]?.length || 0 }}</v-chip>
        </div>
        <TaskCard v-for="t in grouped[c.id] || []" :key="t.id" :task="t" :rooms="roomMap"
          @dragstart="onDragStart(t)" @open="openChecklist(t)" @status="cycleStatus(t)" />
      </div>
    </div>

    <!-- 检查清单抽屉 -->
    <v-dialog v-model="checklistDialog" max-width="480">
      <v-card v-if="activeTask">
        <v-card-title>清洁检查清单 · {{ roomMap[activeTask.roomId]?.name }}</v-card-title>
        <v-card-text>
          <v-list>
            <v-list-item v-for="item in checklist" :key="item.id">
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
          <v-spacer />
          <v-btn variant="text" @click="checklistDialog = false">关闭</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, h } from 'vue'
import api from '../api'
import { CLEANING_STATUS } from '../constants'

// 内联任务卡片组件
const TaskCard = {
  props: ['task', 'rooms'],
  emits: ['dragstart', 'open', 'status'],
  setup(props, { emit }) {
    const s = computed(() => CLEANING_STATUS[props.task.status])
    return () => h('div', {
      class: 'task-card', draggable: true,
      onDragstart: () => emit('dragstart')
    }, [
      h('div', { class: 'd-flex align-center justify-space-between' }, [
        h('strong', props.rooms[props.task.roomId]?.name || ('房间#' + props.task.roomId)),
        h('span', { class: 'text-caption text-grey' }, props.task.scheduledDate)
      ]),
      h('div', { class: 'mt-1 d-flex align-center ga-1' }, [
        h('span', {
          class: `status-dot status-${props.task.status}`,
          onClick: () => emit('status'),
          style: 'cursor:pointer'
        }, s.value.label),
        h('span', { class: 'flex-grow-1' }),
        h('button', { class: 'link-btn', onClick: () => emit('open') }, '检查清单')
      ])
    ])
  }
}

const today = new Date()
const from = ref(today.toISOString().substring(0, 10))
const to = ref(new Date(today.getTime() + 6 * 86400000).toISOString().substring(0, 10))
const tasks = ref([])
const cleaners = ref([])
const rooms = ref([])
const error = ref('')
let dragging = null

const roomMap = computed(() => Object.fromEntries(rooms.value.map(r => [r.id, r])))

const grouped = computed(() => {
  const g = {}
  for (const t of tasks.value) {
    const key = t.cleanerId ?? ''
    ;(g[key] ||= []).push(t)
  }
  return g
})

const checklistDialog = ref(false)
const activeTask = ref(null)
const checklist = ref([])

async function load() {
  error.value = ''
  try {
    const [tk, cl, rm] = await Promise.all([
      api.get('/cleaning/tasks', { params: { from: from.value, to: to.value } }),
      api.get('/cleaners'),
      api.get('/rooms')
    ])
    tasks.value = tk.data
    cleaners.value = cl.data.filter(c => c.active)
    rooms.value = rm.data
  } catch (e) {
    error.value = e.response?.data?.message || '加载失败'
  }
}

function onDragStart(t) { dragging = t }

async function onDrop(cleanerId) {
  if (!dragging) return
  const t = dragging
  dragging = null
  if (t.cleanerId === cleanerId) return
  try {
    await api.patch(`/cleaning/tasks/${t.id}/assign`, { cleanerId })
    await load()
  } catch (e) {
    error.value = e.response?.data?.message || '改派失败'
  }
}

const STATUS_CYCLE = { PENDING: 'IN_PROGRESS', IN_PROGRESS: 'DONE', DONE: 'PENDING' }
async function cycleStatus(t) {
  try {
    await api.patch(`/cleaning/tasks/${t.id}/status`, { status: STATUS_CYCLE[t.status] })
    await load()
  } catch (e) {
    error.value = e.response?.data?.message || '状态更新失败'
  }
}

async function openChecklist(t) {
  activeTask.value = t
  const { data } = await api.get(`/cleaning/tasks/${t.id}/checklist`)
  checklist.value = data
  checklistDialog.value = true
}

async function toggle(item, checked) {
  await api.patch(`/cleaning/checklist/${item.id}`, { checked })
  item.checked = checked
}

onMounted(load)
</script>

<style scoped>
.board { display: flex; gap: 12px; overflow-x: auto; padding-bottom: 8px; }
.column { min-width: 220px; background: #f5f5f5; border-radius: 8px; padding: 8px; }
.column-head { font-weight: 600; padding: 4px 6px 8px; display: flex; align-items: center; }
.task-card { background: #fff; border-radius: 6px; padding: 8px 10px; margin-bottom: 8px; box-shadow: 0 1px 3px rgba(0,0,0,.12); cursor: grab; }
.status-dot { font-size: 12px; padding: 1px 6px; border-radius: 10px; }
.status-PENDING { background: #FFF3E0; color: #E65100; }
.status-IN_PROGRESS { background: #E3F2FD; color: #1565C0; }
.status-DONE { background: #E8F5E9; color: #2E7D32; }
.link-btn { background: none; border: none; color: #3F7D58; cursor: pointer; font-size: 12px; }
</style>

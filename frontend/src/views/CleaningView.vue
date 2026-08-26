<template>
  <div>
    <div class="d-flex flex-wrap ga-2 align-center mb-3">
      <div class="text-subtitle-1 font-weight-medium">清洁排班看板</div>
      <v-spacer />
      <v-btn variant="tonal" prepend-icon="mdi-auto-fix" @click="autoAssign">一键自动派单</v-btn>
      <v-btn color="primary" variant="flat" prepend-icon="mdi-plus" @click="manualDialog = true">新建清洁任务</v-btn>
    </div>

    <v-skeleton-loader v-if="loading" type="list-item" />

    <v-row v-else dense class="kanban-row">
      <v-col v-for="col in columns" :key="col.date" cols="12" sm="6" md="auto" class="kanban-col">
        <v-card variant="tonal" class="pa-2 kanban-card" :class="{ 'is-today-col': col.isToday }">
          <div class="text-subtitle-2 text-center py-1 font-weight-medium">
            {{ col.date.substring(5) }}
            <span class="text-caption">周{{ weekday(col.date) }}</span>
            <v-chip v-if="col.isToday" size="x-small" color="primary" variant="flat" class="ml-1">今天</v-chip>
          </div>

          <draggable
            :list="col.tasks"
            group="cleaning-tasks"
            item-key="id"
            class="drag-area"
            :animation="180"
            @add="onAdd($event, col.date)"
          >
            <template #item="{ element }">
              <v-card
                class="task-card pa-2 mb-2"
                :class="'status-' + element.status"
                :to="`/tasks/${element.id}`"
              >
                <div class="d-flex align-center">
                  <v-icon size="18" color="warning" class="mr-1">mdi-broom</v-icon>
                  <span class="font-weight-medium">{{ element.roomNo }} 房</span>
                  <v-spacer />
                  <v-chip size="x-small" :color="TASK_STATUS_MAP[element.status]?.color" variant="tonal">
                    {{ TASK_STATUS_MAP[element.status]?.label }}
                  </v-chip>
                </div>
                <div class="text-caption text-medium-emphasis mt-1">{{ element.roomType }} · {{ element.taskNo }}</div>
                <div class="d-flex align-center mt-1" @click.stop>
                  <v-select
                    :model-value="element.assigneeId"
                    :items="cleanerOptions"
                    item-title="realName"
                    item-value="id"
                    density="compact"
                    variant="plain"
                    hide-details
                    class="assignee-select"
                    :disabled="['DONE','INSPECTED','CANCELLED'].includes(element.status)"
                    @update:model-value="(v) => changeAssignee(element, v)"
                  >
                    <template #prepend-inner>
                      <v-icon size="16" color="grey">mdi-account-hard-hat</v-icon>
                    </template>
                  </v-select>
                </div>
                <div class="text-caption">
                  <v-progress-linear
                    :model-value="element.checklistTotal ? (element.checklistDone / element.checklistTotal) * 100 : 0"
                    height="6"
                    rounded
                    color="primary"
                    track-color="grey-lighten-2"
                  />
                  <span class="text-medium-emphasis">检查清单 {{ element.checklistDone }}/{{ element.checklistTotal }}</span>
                </div>
              </v-card>
            </template>
          </draggable>

          <div v-if="!col.tasks.length" class="text-center text-caption text-medium-emphasis py-4">
            拖拽任务到此日期
          </div>
        </v-card>
      </v-col>
    </v-row>

    <v-dialog v-model="manualDialog" max-width="460">
      <v-card>
        <v-card-title>新建清洁任务</v-card-title>
        <v-card-text>
          <v-select v-model="manual.roomId" :items="roomOptions" item-title="roomLabel" item-value="id" label="房间" variant="outlined" density="compact" class="mb-2" />
          <v-text-field v-model="manual.taskDate" label="日期" type="date" variant="outlined" density="compact" class="mb-2" />
          <v-select v-model="manual.assigneeId" :items="cleanerOptions" item-title="realName" item-value="id" label="负责人（留空自动派单）" variant="outlined" density="compact" clearable class="mb-2" />
          <v-text-field v-model="manual.remark" label="备注" variant="outlined" density="compact" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="manualDialog = false">取消</v-btn>
          <v-btn color="primary" variant="flat" :loading="saving" @click="createManual">创建</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import draggable from 'vuedraggable'
import api from '../api'
import { useUiStore } from '../store/ui'
import { TASK_STATUS_MAP, weekday, todayStr, addDays } from '../constants'

const ui = useUiStore()
const tasks = ref([])
const cleaners = ref([])
const rooms = ref([])
const roomTypes = ref([])
const loading = ref(false)
const saving = ref(false)
const manualDialog = ref(false)
const manual = ref({ roomId: null, taskDate: todayStr(), assigneeId: null, remark: '' })

const columns = computed(() => {
  const today = todayStr()
  const cols = []
  for (let i = 0; i < 7; i++) {
    const date = addDays(today, i)
    cols.push({
      date,
      isToday: date === today,
      tasks: tasks.value
        .filter((t) => t.taskDate === date && t.status !== 'CANCELLED')
        .sort((a, b) => (b.priority || 0) - (a.priority || 0) || a.id - b.id)
    })
  }
  return cols
})

const cleanerOptions = computed(() => cleaners.value)
const roomOptions = computed(() =>
  rooms.value.map((r) => ({
    ...r,
    roomLabel: `${r.roomNo} ${r.name || ''}（${roomTypes.value.find((t) => t.id === r.roomTypeId)?.name || ''}）`
  }))
)

async function load() {
  loading.value = true
  try {
    const today = todayStr()
    const [ts, cs, rms, types] = await Promise.all([
      api.get(`/api/cleaning-tasks?from=${addDays(today, -3)}&to=${addDays(today, 9)}`),
      api.get('/api/users/cleaners'),
      api.get('/api/rooms'),
      api.get('/api/room-types')
    ])
    tasks.value = ts
    cleaners.value = cs
    rooms.value = rms
    roomTypes.value = types
  } finally {
    loading.value = false
  }
}

async function onAdd(evt, date) {
  const task = evt.added.element
  try {
    await api.patch(`/api/cleaning-tasks/${task.id}/schedule`, { taskDate: date })
    ui.success(`${task.roomNo} 房清洁已调整至 ${date}`)
    await load()
  } catch (e) {
    ui.error(e.message)
    await load()
  }
}

async function changeAssignee(task, assigneeId) {
  try {
    await api.patch(`/api/cleaning-tasks/${task.id}/schedule`, { assigneeId })
    ui.success(`已改派 ${cleaners.value.find((c) => c.id === assigneeId)?.realName || ''}`)
    await load()
  } catch (e) {
    ui.error(e.message)
    await load()
  }
}

async function autoAssign() {
  try {
    const resp = await api.post(`/api/cleaning-tasks/auto-assign?date=${todayStr()}`)
    ui.success(`已自动派单 ${resp.assigned} 个任务`)
    load()
  } catch (e) {
    ui.error(e.message)
  }
}

async function createManual() {
  saving.value = true
  try {
    await api.post('/api/cleaning-tasks', { ...manual.value })
    ui.success('清洁任务已创建')
    manualDialog.value = false
    manual.value = { roomId: null, taskDate: todayStr(), assigneeId: null, remark: '' }
    load()
  } catch (e) {
    ui.error(e.message)
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.kanban-row {
  flex-wrap: nowrap;
  overflow-x: auto;
}
.kanban-col {
  min-width: 240px;
  max-width: 260px;
}
.kanban-card {
  min-height: 320px;
  background: #fafafa;
}
.is-today-col :deep(.v-card) {
  background: #e8f5e9;
}
.drag-area {
  min-height: 240px;
}
.task-card {
  cursor: grab;
  border-left: 4px solid #fb8c00;
  text-decoration: none;
}
.task-card.status-IN_PROGRESS {
  border-left-color: #42a5f5;
}
.task-card.status-DONE,
.task-card.status-INSPECTED {
  border-left-color: #66bb6a;
  opacity: 0.85;
}
.task-card.status-PENDING {
  border-left-color: #ef5350;
}
.assignee-select :deep(.v-field) {
  max-height: 34px;
  min-height: 34px;
}
</style>

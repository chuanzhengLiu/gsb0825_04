<template>
  <div>
    <div class="text-h6 mb-3 d-flex align-center">
      <v-icon class="mr-2">mdi-clipboard-check</v-icon>我的清洁任务
    </div>

    <v-progress-circular v-if="loading" indeterminate class="d-block mx-auto mt-10" />

    <v-row v-else dense>
      <v-col cols="12" md="6" lg="4" v-for="t in pendingTasks" :key="'p' + t.id">
        <v-card class="task-card pa-4" border="thick" color="warning" outlined>
          <div class="d-flex align-center">
            <v-icon color="warning" class="mr-2">mdi-clock-alert</v-icon>
            <span class="text-subtitle-1 font-weight-bold">{{ t.roomNo }} 房 · {{ t.roomType }}</span>
            <v-spacer />
            <v-chip size="small" color="warning" variant="tonal">{{ overdueLabel(t.taskDate) }}</v-chip>
          </div>
          <div class="text-body-2 text-medium-emphasis mt-1">计划日期：{{ t.taskDate }}（任务号 {{ t.taskNo }}）</div>
          <div class="d-flex align-center mt-2">
            <v-progress-linear
              class="flex-grow-1 mr-2"
              :model-value="t.checklistTotal ? (t.checklistDone / t.checklistTotal) * 100 : 0"
              height="8" rounded color="primary"
            />
            <span class="text-body-2">{{ t.checklistDone }}/{{ t.checklistTotal }}</span>
          </div>
          <v-btn block color="primary" variant="flat" class="mt-3" :to="`/tasks/${t.id}`">
            {{ t.status === 'IN_PROGRESS' ? '继续清洁' : '开始清洁' }}
          </v-btn>
        </v-card>
      </v-col>

      <v-col cols="12" md="6" lg="4" v-for="t in futureTasks" :key="'f' + t.id">
        <v-card class="task-card pa-4" variant="tonal">
          <div class="d-flex align-center">
            <v-icon color="info" class="mr-2">mdi-calendar-clock</v-icon>
            <span class="text-subtitle-1 font-weight-bold">{{ t.roomNo }} 房 · {{ t.roomType }}</span>
            <v-spacer />
            <v-chip size="small" :color="TASK_STATUS_MAP[t.status]?.color" variant="tonal">
              {{ TASK_STATUS_MAP[t.status]?.label }}
            </v-chip>
          </div>
          <div class="text-body-2 text-medium-emphasis mt-1">计划日期：{{ t.taskDate }}</div>
          <v-btn block variant="outlined" color="primary" class="mt-3" :to="`/tasks/${t.id}`">查看任务</v-btn>
        </v-card>
      </v-col>
    </v-row>

    <v-card v-if="!loading && !tasks.length" class="pa-8 text-center text-medium-emphasis">
      <v-icon size="48" color="success">mdi-check-circle</v-icon>
      <div class="mt-2">暂无待处理的清洁任务</div>
    </v-card>

    <template v-if="doneTasks.length">
      <v-divider class="my-4" />
      <div class="text-subtitle-1 mb-2 text-medium-emphasis">近期已完成</div>
      <v-row dense>
        <v-col cols="12" md="6" lg="4" v-for="t in doneTasks" :key="'d' + t.id">
          <v-card class="pa-3" variant="tonal" color="grey">
            <div class="d-flex align-center">
              <v-icon color="success" class="mr-2" size="20">mdi-check-circle</v-icon>
              <span class="text-body-2">{{ t.roomNo }} 房 · {{ t.taskDate }}</span>
              <v-spacer />
              <span class="text-caption text-medium-emphasis">{{ TASK_STATUS_MAP[t.status]?.label }}</span>
            </div>
          </v-card>
        </v-col>
      </v-row>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import api from '../api'
import { TASK_STATUS_MAP, todayStr, addDays } from '../constants'

const tasks = ref([])
const loading = ref(true)

const pendingTasks = computed(() =>
  tasks.value
    .filter((t) => ['ASSIGNED', 'IN_PROGRESS', 'PENDING'].includes(t.status))
    .sort((a, b) => a.taskDate.localeCompare(b.taskDate))
)
const futureTasks = computed(() => pendingTasks.value.filter((t) => t.taskDate > todayStr()))
const doneTasks = computed(() =>
  tasks.value.filter((t) => ['DONE', 'INSPECTED', 'CANCELLED'].includes(t.status)).slice(0, 20)
)

function overdueLabel(date) {
  if (date < todayStr()) return '已逾期'
  if (date === todayStr()) return '今日到期'
  return '待清洁'
}

async function load() {
  loading.value = true
  try {
    const today = todayStr()
    tasks.value = await api.get(`/api/cleaning-tasks?from=${addDays(today, -14)}&to=${addDays(today, 14)}`)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.task-card {
  border-style: solid;
  border-width: 1px;
}
</style>

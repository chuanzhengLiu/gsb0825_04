<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import dayjs from 'dayjs'
import api from '../api'
import { useAppStore } from '../stores/app'
import { REPORT_STATUS, fmtDate, reportStatus, roomName } from '../utils/dicts'

const app = useAppStore()
const reports = ref([])
const rooms = ref([])
const tasks = ref([])
const loading = ref(false)
const statusFilter = ref(null)

const form = reactive({ roomId: null, taskId: null, reporterName: '', description: '', photoUrl: '' })
const saving = ref(false)

// 关联任务下拉：选定房间后仅显示该房近一个月的任务
const roomTasks = computed(() => tasks.value.filter((t) => t.roomId === form.roomId))
watch(() => form.roomId, () => { form.taskId = null })

async function load() {
  loading.value = true
  try {
    const params = {}
    if (statusFilter.value) params.status = statusFilter.value
    reports.value = await api.get('/reports', { params })
  } catch (e) {
    app.toastError(e)
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!form.roomId || !form.reporterName || !form.description) {
    app.toast('请填写房间、上报人和问题描述', 'warning')
    return
  }
  saving.value = true
  try {
    await api.post('/reports', {
      roomId: form.roomId,
      taskId: form.taskId || undefined,
      reporterName: form.reporterName,
      description: form.description,
      photoUrl: form.photoUrl || undefined,
    })
    app.toast('上报成功')
    Object.assign(form, { roomId: null, taskId: null, reporterName: '', description: '', photoUrl: '' })
    load()
  } catch (e) {
    app.toastError(e)
  } finally {
    saving.value = false
  }
}

async function act(item, action, okText) {
  try {
    await api.post(`/reports/${item.id}/${action}`)
    app.toast(okText)
    load()
  } catch (e) {
    app.toastError(e)
  }
}

onMounted(() => {
  load()
  api.get('/rooms').then((r) => { rooms.value = r || [] }).catch(() => {})
  // 拉取近一个月任务供“关联任务”选择
  api.get('/tasks', {
    params: {
      start: dayjs().subtract(30, 'day').format('YYYY-MM-DD'),
      end: dayjs().add(7, 'day').format('YYYY-MM-DD'),
    },
  }).then((r) => { tasks.value = r || [] }).catch(() => {})
})
</script>

<template>
  <div>
    <!-- 上报表单 -->
    <v-card class="mb-4" variant="outlined">
      <v-card-title class="text-subtitle-1">新增异常上报</v-card-title>
      <v-card-text>
        <v-row dense>
          <v-col cols="12" sm="3">
            <v-select
              v-model="form.roomId"
              :items="rooms"
              :item-title="(r) => roomName(r)"
              item-value="id"
              label="房间 *"
              density="compact"
            />
          </v-col>
          <v-col cols="12" sm="3">
            <v-text-field v-model="form.reporterName" label="上报人 *" density="compact" />
          </v-col>
          <v-col cols="12" sm="3">
            <v-select
              v-model="form.taskId"
              :items="roomTasks"
              :item-title="(t) => `${fmtDate(t.taskDate)} ${t.roomName || '#' + t.roomId}`"
              item-value="id"
              label="关联任务（可选）"
              density="compact"
              clearable
              :disabled="!form.roomId"
            />
          </v-col>
          <v-col cols="12" sm="3">
            <v-text-field v-model="form.photoUrl" label="照片 URL" density="compact" prepend-inner-icon="mdi-image-outline" />
          </v-col>
          <v-col cols="12">
            <v-textarea v-model="form.description" label="问题描述 *" rows="2" auto-grow density="compact" />
          </v-col>
        </v-row>
      </v-card-text>
      <v-card-actions class="pt-0">
        <v-spacer />
        <v-btn color="primary" :loading="saving" prepend-icon="mdi-send" @click="submit">提交上报</v-btn>
      </v-card-actions>
    </v-card>

    <!-- 列表 -->
    <div class="d-flex align-center ga-2 mb-3">
      <v-select
        v-model="statusFilter"
        :items="REPORT_STATUS"
        item-title="text"
        item-value="value"
        label="状态筛选"
        density="compact"
        hide-details
        clearable
        style="max-width: 160px"
        @update:model-value="load"
      />
      <v-btn icon="mdi-refresh" variant="tonal" size="small" @click="load" />
    </div>
    <v-progress-linear v-if="loading" indeterminate class="mb-2" />

    <v-row dense>
      <v-col v-for="r in reports" :key="r.id" cols="12" sm="6" md="4">
        <v-card variant="outlined" height="100%">
          <v-img v-if="r.photoUrl" :src="r.photoUrl" height="140" cover class="bg-grey-lighten-3">
            <template #error>
              <div class="d-flex align-center justify-center fill-height text-medium-emphasis">图片加载失败</div>
            </template>
          </v-img>
          <v-card-title class="text-subtitle-1 d-flex align-center">
            {{ r.roomName || `房间#${r.roomId}` }}
            <v-chip class="ml-2" :color="reportStatus(r.status).color" size="small" label>
              {{ reportStatus(r.status).text }}
            </v-chip>
          </v-card-title>
          <v-card-text class="text-body-2">
            <div class="mb-1">{{ r.description }}</div>
            <div class="text-medium-emphasis">
              上报人：{{ r.reporterName }}
              <span v-if="r.taskId"> · 关联任务 #{{ r.taskId }}</span>
            </div>
            <div v-if="r.createdAt" class="text-caption text-medium-emphasis">{{ fmtDate(r.createdAt) }}</div>
          </v-card-text>
          <v-card-actions>
            <v-btn
              v-if="r.status === 'OPEN'"
              size="small"
              color="orange"
              variant="tonal"
              @click="act(r, 'start', '已开始处理')"
            >开始处理</v-btn>
            <v-btn
              v-if="r.status === 'OPEN' || r.status === 'IN_PROGRESS'"
              size="small"
              color="green"
              variant="tonal"
              @click="act(r, 'resolve', '已标记解决')"
            >标记解决</v-btn>
          </v-card-actions>
        </v-card>
      </v-col>
      <v-col v-if="!reports.length && !loading" cols="12">
        <div class="text-center text-medium-emphasis py-8">暂无异常上报</div>
      </v-col>
    </v-row>
  </div>
</template>

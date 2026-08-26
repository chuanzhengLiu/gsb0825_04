<template>
  <div>
    <div class="d-flex align-center mb-3">
      <div class="text-h6 d-flex align-center">
        <v-icon class="mr-2">mdi-alert-circle</v-icon>房务异常上报
      </div>
      <v-spacer />
      <v-btn color="error" variant="flat" prepend-icon="mdi-camera-plus" @click="openReport">上报异常</v-btn>
    </div>

    <v-skeleton-loader v-if="loading" type="list-item" />

    <v-row v-else dense>
      <v-col cols="12" md="6" lg="4" v-for="r in reports" :key="r.id">
        <v-card rounded="lg" class="pa-4" :class="{ resolved: r.status === 'RESOLVED' }">
          <div class="d-flex align-center">
            <v-chip size="small" :color="EXCEPTION_STATUS_MAP[r.status]?.color" variant="tonal">
              {{ EXCEPTION_STATUS_MAP[r.status]?.label }}
            </v-chip>
            <v-chip size="x-small" class="ml-2" :color="sevColor(r.severity)" variant="outlined">
              {{ r.severity === 'HIGH' ? '严重' : r.severity === 'LOW' ? '轻微' : '一般' }}
            </v-chip>
            <v-spacer />
            <span class="text-caption text-medium-emphasis">{{ fmtDateTime(r.createdAt) }}</span>
          </div>
          <div class="text-subtitle-1 font-weight-medium mt-2">{{ r.title || '房务异常' }}</div>
          <div class="text-body-2 text-medium-emphasis">房号 {{ r.roomNo }} · {{ r.reportNo }} · 上报人 {{ r.reporterName }}</div>
          <div class="text-body-2 mt-2">{{ r.description }}</div>
          <div class="d-flex ga-2 mt-2 flex-wrap">
            <v-img
              v-for="(p, i) in r.photos"
              :key="i"
              :src="p"
              max-width="96"
              max-height="96"
              rounded
              class="photo-thumb"
              @click="preview = p"
            />
          </div>
          <div v-if="r.resolutionRemark" class="text-caption text-success mt-2">
            处理结果：{{ r.resolutionRemark }}
          </div>
          <div class="mt-3 d-flex ga-2" v-if="auth.isManager && r.status !== 'RESOLVED'">
            <v-btn size="small" variant="tonal" color="warning" v-if="r.status === 'OPEN'" @click="updateStatus(r, 'REPAIRING')">
              派工维修
            </v-btn>
            <v-btn size="small" variant="tonal" color="success" v-if="r.status === 'REPAIRING'" @click="openResolve(r)">
              维修完成
            </v-btn>
          </div>
        </v-card>
      </v-col>
    </v-row>

    <v-dialog v-model="dialog" max-width="520" scrollable>
      <v-card>
        <v-card-title>上报房务异常</v-card-title>
        <v-card-text>
          <v-select v-model="form.roomId" :items="roomOptions" item-title="roomLabel" item-value="id" label="房间" variant="outlined" density="compact" class="mb-3" />
          <v-text-field v-model="form.title" label="标题（如：空调漏水）" variant="outlined" density="compact" class="mb-3" />
          <v-textarea v-model="form.description" label="异常描述" rows="3" variant="outlined" density="compact" class="mb-3" />
          <v-select
            v-model="form.severity"
            :items="[{ value: 'LOW', title: '轻微' }, { value: 'MEDIUM', title: '一般' }, { value: 'HIGH', title: '严重' }]"
            label="严重程度" variant="outlined" density="compact" class="mb-3"
          />
          <label class="photo-upload">
            <input ref="fileInput" type="file" accept="image/*" capture="environment" multiple @change="onFiles" hidden />
            <v-card variant="tonal" class="pa-4 text-center text-medium-emphasis d-flex align-center justify-center" style="border: 2px dashed #ccc">
              <v-icon class="mr-2">mdi-camera</v-icon>拍照上传现场照片（可多选）
            </v-card>
          </label>
          <div class="d-flex ga-2 mt-2 flex-wrap">
            <v-chip v-for="(f, i) in form.files" :key="i" closable @click:close="form.files.splice(i, 1)">
              {{ f.name }}
            </v-chip>
          </div>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="dialog = false">取消</v-btn>
          <v-btn color="error" variant="flat" :loading="saving" @click="submit">提交上报</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <v-dialog v-model="resolveDialog" max-width="440">
      <v-card>
        <v-card-title>维修完成登记</v-card-title>
        <v-card-text>
          <v-textarea v-model="resolution" label="处理结果说明" rows="2" variant="outlined" density="compact" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="resolveDialog = false">取消</v-btn>
          <v-btn color="success" variant="flat" @click="confirmResolve">确认完成</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <v-dialog :model-value="!!preview" max-width="600" @update:model-value="preview = ''">
      <v-card>
        <v-img :src="preview" max-width="600" contain />
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="preview = ''">关闭</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import api from '../api'
import { useAuthStore } from '../store/auth'
import { useUiStore } from '../store/ui'
import { EXCEPTION_STATUS_MAP, fmtDateTime } from '../constants'

const auth = useAuthStore()
const ui = useUiStore()
const route = useRoute()
const reports = ref([])
const rooms = ref([])
const roomTypes = ref([])
const loading = ref(true)
const dialog = ref(false)
const saving = ref(false)
const form = ref({ roomId: null, title: '', description: '', severity: 'MEDIUM', files: [], taskId: null })
const fileInput = ref(null)
const preview = ref('')
const resolveDialog = ref(false)
const resolution = ref('')
const resolving = ref(null)

const roomOptions = computed(() =>
  rooms.value.map((r) => ({
    ...r,
    roomLabel: `${r.roomNo} ${r.name || ''}（${roomTypes.value.find((t) => t.id === r.roomTypeId)?.name || ''}）`
  }))
)

function sevColor(s) {
  return s === 'HIGH' ? 'error' : s === 'LOW' ? 'info' : 'warning'
}

async function load() {
  loading.value = true
  try {
    const [list, rms, types] = await Promise.all([
      api.get('/api/exceptions'),
      api.get('/api/rooms'),
      api.get('/api/room-types')
    ])
    reports.value = list
    rooms.value = rms
    roomTypes.value = types
  } finally {
    loading.value = false
  }
}

function openReport() {
  form.value = {
    roomId: route.query.roomId ? Number(route.query.roomId) : rooms.value[0]?.id,
    title: '',
    description: '',
    severity: 'MEDIUM',
    files: [],
    taskId: route.query.taskId ? Number(route.query.taskId) : null
  }
  dialog.value = true
}

function onFiles(e) {
  form.value.files.push(...Array.from(e.target.files || []))
}

async function submit() {
  if (!form.value.roomId || !form.value.description) {
    ui.error('请选择房间并填写异常描述')
    return
  }
  saving.value = true
  try {
    const fd = new FormData()
    fd.append('roomId', form.value.roomId)
    if (form.value.taskId) fd.append('taskId', form.value.taskId)
    fd.append('title', form.value.title)
    fd.append('description', form.value.description)
    fd.append('severity', form.value.severity)
    form.value.files.forEach((f) => fd.append('files', f))
    await api.post('/api/exceptions', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    ui.success('异常已上报，维修团队已收到通知')
    dialog.value = false
    load()
  } catch (e) {
    ui.error(e.message)
  } finally {
    saving.value = false
  }
}

async function updateStatus(r, status) {
  try {
    await api.patch(`/api/exceptions/${r.id}/status`, { status })
    ui.success(status === 'REPAIRING' ? '已派工维修' : '已更新')
    load()
  } catch (e) {
    ui.error(e.message)
  }
}

function openResolve(r) {
  resolving.value = r
  resolution.value = ''
  resolveDialog.value = true
}

async function confirmResolve() {
  try {
    await api.patch(`/api/exceptions/${resolving.value.id}/status`, {
      status: 'RESOLVED',
      resolutionRemark: resolution.value
    })
    ui.success('维修已完成')
    resolveDialog.value = false
    load()
  } catch (e) {
    ui.error(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.photo-thumb {
  border-radius: 8px;
  border: 1px solid #e0e0e0;
  cursor: pointer;
}
.photo-upload {
  display: block;
  cursor: pointer;
}
.resolved {
  opacity: 0.75;
}
</style>

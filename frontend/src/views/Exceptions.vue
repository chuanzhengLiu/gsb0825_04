<template>
  <div class="page-container">
    <div class="page-title">房务异常</div>
    <div class="page-subtitle">保洁员上报的设施损坏与异常，跟踪处理进度</div>

    <v-card rounded="lg" class="mb-4">
      <v-card-text class="d-flex align-center flex-wrap ga-3 py-3">
        <v-btn-toggle v-model="filterStatus" mandatory density="comfortable" variant="outlined" divided>
          <v-btn value="REPORTED">待处理</v-btn>
          <v-btn value="PROCESSING">处理中</v-btn>
          <v-btn value="RESOLVED">已解决</v-btn>
          <v-btn :value="null">全部</v-btn>
        </v-btn-toggle>
        <v-spacer />
        <v-btn color="error" prepend-icon="mdi-plus" @click="openCreate">上报异常</v-btn>
      </v-card-text>
    </v-card>

    <v-row>
      <v-col cols="12" md="6" lg="4" v-for="e in filteredExceptions" :key="e.id">
        <v-card rounded="lg" class="h-100">
          <v-card-item>
            <template #prepend>
              <v-avatar :color="statusColor(e.status)" variant="flat" rounded>
                <v-icon color="white">{{ statusIcon(e.status) }}</v-icon>
              </v-avatar>
            </template>
            <v-card-title class="text-subtitle-2">{{ roomLabel(e.roomId) }}</v-card-title>
            <v-card-subtitle class="d-flex flex-wrap ga-2">
              <v-chip size="x-small" :color="typeColor(e.type)" variant="tonal" label>{{ typeLabel(e.type) }}</v-chip>
              <v-chip v-if="workOrderOf(e.id)" size="x-small"
                :color="woStatusColor(workOrderOf(e.id).status)" variant="flat" label class="white--text cursor-pointer"
                @click="router.push('/work-orders')">
                工单：{{ woStatusLabel(workOrderOf(e.id).status) }}
              </v-chip>
            </v-card-subtitle>
          </v-card-item>
          <v-card-text class="text-body-2 pt-0">
            {{ e.description }}
          </v-card-text>
          <v-card-text v-if="e.photoUrl" class="pt-0">
            <v-img :src="e.photoUrl" max-height="160" cover rounded class="mb-2" />
          </v-card-text>
          <v-divider />
          <v-card-actions class="py-2">
            <span class="text-caption text-medium-emphasis">{{ e.createdAt }}</span>
            <v-spacer />
            <v-btn v-if="e.status === 'REPORTED'" size="small" variant="text"
              @click="updateStatus(e, 'PROCESSING')">开始处理</v-btn>
            <v-btn v-if="e.status !== 'RESOLVED'" size="small" color="success" variant="text"
              @click="openResolve(e)">解决</v-btn>
            <v-btn size="small" color="error" variant="text" icon="mdi-delete" @click="remove(e)" />
          </v-card-actions>
        </v-card>
      </v-col>
    </v-row>

    <v-empty-state v-if="filteredExceptions.length === 0" icon="mdi-check-circle"
      title="暂无异常" text="所有房间状态良好" />

    <v-dialog v-model="formOpen" max-width="480">
      <v-card>
        <v-card-title>上报房务异常</v-card-title>
        <v-card-text>
          <v-select v-model="form.roomId" :items="roomOptions" item-title="label" item-value="id"
            label="房间" variant="outlined" density="comfortable" />
          <v-select v-model="form.type" :items="exceptionTypes.map(t => ({value:t, title:typeLabel(t)}))"
            item-title="title" item-value="value" label="异常类型" variant="outlined" density="comfortable" />
          <v-textarea v-model="form.description" label="异常描述" variant="outlined"
            density="comfortable" rows="3" />
          <div class="text-caption text-medium-emphasis mb-1">现场照片（手机可直接拍照）</div>
          <PhotoUpload v-model="form.photoUrl" />
          <v-alert type="info" variant="tonal" density="compact" class="mt-3 mb-0">
            提交后将自动生成维修工单并通知维修人员
          </v-alert>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="formOpen = false">取消</v-btn>
          <v-btn color="error" variant="flat" @click="save">提交</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <v-dialog v-model="resolveOpen" max-width="420">
      <v-card>
        <v-card-title>标记为已解决</v-card-title>
        <v-card-text>
          <v-textarea v-model="resolution" label="处理结果说明" variant="outlined" density="comfortable" rows="3" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="resolveOpen = false">取消</v-btn>
          <v-btn color="success" variant="flat" @click="confirmResolve">确认解决</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { api, WORK_ORDER_STATUS_LABELS, WORK_ORDER_STATUS_COLORS } from '../api'
import PhotoUpload from '../components/PhotoUpload.vue'

const router = useRouter()
const exceptions = ref([])
const rooms = ref([])
const workOrders = ref([])
const filterStatus = ref('REPORTED')
const formOpen = ref(false)
const resolveOpen = ref(false)
const resolving = ref(null)
const resolution = ref('')

const exceptionTypes = ['PLUMBING', 'ELECTRICAL', 'FURNITURE', 'APPLIANCE', 'CLEANLINESS', 'OTHER']
const form = ref({ roomId: null, type: 'PLUMBING', description: '', photoUrl: '' })

const workOrderMap = computed(() =>
  Object.fromEntries(workOrders.value.filter(w => w.exceptionId).map(w => [w.exceptionId, w]))
)
function workOrderOf(exceptionId) { return workOrderMap.value[exceptionId] }
function woStatusLabel(s) { return WORK_ORDER_STATUS_LABELS[s] || s }
function woStatusColor(s) { return WORK_ORDER_STATUS_COLORS[s] || 'grey' }

const roomMap = computed(() => Object.fromEntries(rooms.value.map(r => [r.id, r])))
const roomOptions = computed(() => rooms.value.map(r => ({ id: r.id, label: `${r.roomNumber} ${r.name}` })))

const filteredExceptions = computed(() => {
  if (!filterStatus.value) return exceptions.value
  return exceptions.value.filter(e => e.status === filterStatus.value)
})

function roomLabel(id) {
  const r = roomMap.value[id]
  return r ? `${r.roomNumber} ${r.name}` : '-'
}
function typeLabel(t) {
  return { PLUMBING: '水管卫浴', ELECTRICAL: '电路电器', FURNITURE: '家具损坏', APPLIANCE: '家电故障', CLEANLINESS: '清洁问题', OTHER: '其他' }[t]
}
function typeColor(t) {
  return { PLUMBING: 'info', ELECTRICAL: 'warning', FURNITURE: 'amber', APPLIANCE: 'purple', CLEANLINESS: 'teal', OTHER: 'grey' }[t]
}
function statusColor(s) {
  return { REPORTED: 'error', PROCESSING: 'warning', RESOLVED: 'success' }[s]
}
function statusIcon(s) {
  return { REPORTED: 'mdi-alert-circle', PROCESSING: 'mdi-wrench', RESOLVED: 'mdi-check-circle' }[s]
}

async function load() {
  try {
    const [e, r, w] = await Promise.all([
      api.exceptions.list(), api.rooms.list(), api.workOrders.list()
    ])
    exceptions.value = e
    rooms.value = r
    workOrders.value = w
  } catch (err) {
    console.error(err)
  }
}

function openCreate() {
  form.value = { roomId: rooms.value[0]?.id || null, type: 'PLUMBING', description: '', photoUrl: '' }
  formOpen.value = true
}

async function save() {
  try {
    await api.exceptions.create(form.value)
    formOpen.value = false
    await load()
  } catch (e) {
    alert(e.message)
  }
}

async function updateStatus(e, status) {
  try {
    await api.exceptions.updateStatus(e.id, status, null)
    await load()
  } catch (err) {
    alert(err.message)
  }
}

function openResolve(e) {
  resolving.value = e
  resolution.value = ''
  resolveOpen.value = true
}

async function confirmResolve() {
  try {
    await api.exceptions.updateStatus(resolving.value.id, 'RESOLVED', resolution.value)
    resolveOpen.value = false
    await load()
  } catch (err) {
    alert(err.message)
  }
}

async function remove(e) {
  if (!confirm('确定删除该异常记录？')) return
  try {
    await api.exceptions.remove(e.id)
    await load()
  } catch (err) {
    alert(err.message)
  }
}

onMounted(load)
</script>

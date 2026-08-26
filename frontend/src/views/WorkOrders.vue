<template>
  <div class="page-container">
    <div class="page-title">维修工单</div>
    <div class="page-subtitle">保洁上报的房务异常自动生成工单，维修人员接单、处理、完工</div>

    <v-card rounded="lg" class="mb-4">
      <v-card-text class="d-flex align-center flex-wrap ga-3 py-3">
        <v-btn-toggle v-model="filterStatus" mandatory density="comfortable" variant="outlined" divided>
          <v-btn :value="null">全部</v-btn>
          <v-btn value="PENDING">待接单</v-btn>
          <v-btn value="ASSIGNED">已派单</v-btn>
          <v-btn value="IN_PROGRESS">维修中</v-btn>
          <v-btn value="COMPLETED">已完成</v-btn>
        </v-btn-toggle>
        <v-spacer />
        <v-chip v-if="pendingCount > 0" color="error" variant="flat" label class="white--text mr-2" prepend-icon="mdi-bell">
          {{ pendingCount }} 个待处理工单
        </v-chip>
        <v-btn color="primary" prepend-icon="mdi-plus" variant="tonal" @click="openCreate">新建工单</v-btn>
      </v-card-text>
    </v-card>

    <v-row>
      <v-col cols="12" md="6" lg="4" v-for="w in filteredOrders" :key="w.id">
        <v-card rounded="lg" class="h-100 d-flex flex-column" :class="priorityBorder(w.priority)">
          <v-card-item>
            <template #prepend>
              <v-avatar :color="priorityColor(w.priority)" variant="flat" rounded size="40">
                <v-icon color="white">{{ priorityIcon(w.priority) }}</v-icon>
              </v-avatar>
            </template>
            <v-card-title class="text-subtitle-2 d-flex align-center ga-2">
              {{ w.title }}
              <v-chip size="x-small" :color="statusColor(w.status)" variant="flat" label class="white--text">
                {{ statusLabel(w.status) }}
              </v-chip>
            </v-card-title>
            <v-card-subtitle>
              <v-chip size="x-small" :color="typeColor(w.type)" variant="tonal" label>
                {{ typeLabel(w.type) }}
              </v-chip>
              <v-chip size="x-small" variant="tonal" label class="ml-1">
                {{ roomLabel(w.roomId) }}
              </v-chip>
            </v-card-subtitle>
          </v-card-item>

          <v-card-text class="text-body-2 pt-0 flex-grow-1">
            <div class="mb-2">{{ w.description }}</div>
            <v-img v-if="w.photoUrl" :src="w.photoUrl" max-height="140" cover rounded class="mb-2 cursor-pointer"
              @click="openPhoto(w.photoUrl)" />
            <div class="text-caption text-medium-emphasis">
              <v-icon start size="14">mdi-account-wrench</v-icon>
              {{ w.assignee || '未分配' }}
              <span v-if="w.contact"> · {{ w.contact }}</span>
            </div>
            <div class="text-caption text-medium-emphasis" v-if="w.scheduledDate">
              <v-icon start size="14">mdi-calendar-clock</v-icon>预约：{{ w.scheduledDate }}
            </div>
            <div class="text-caption text-medium-emphasis">
              <v-icon start size="14">mdi-clock-outline</v-icon>{{ w.createdAt }}
            </div>
          </v-card-text>

          <v-divider />
          <v-card-actions class="py-2 flex-wrap ga-2">
            <v-btn v-if="w.status === 'PENDING'" size="small" color="primary" variant="flat"
              prepend-icon="mdi-hand-extended" @click="openAssign(w)">接单/派单</v-btn>
            <v-btn v-if="w.status === 'ASSIGNED'" size="small" color="info" variant="flat"
              prepend-icon="mdi-play" @click="changeStatus(w, 'IN_PROGRESS')">开始维修</v-btn>
            <v-btn v-if="w.status !== 'COMPLETED' && w.status !== 'CANCELLED'" size="small"
              color="success" variant="flat" prepend-icon="mdi-check" @click="openComplete(w)">完工</v-btn>
            <v-spacer />
            <v-btn v-if="w.status !== 'COMPLETED' && w.status !== 'CANCELLED'" size="small"
              variant="text" icon="mdi-pencil" @click="openEdit(w)" />
            <v-btn size="small" variant="text" icon="mdi-delete" color="error" @click="remove(w)" />
          </v-card-actions>
        </v-card>
      </v-col>
    </v-row>

    <v-empty-state v-if="filteredOrders.length === 0" icon="mdi-clipboard-check"
      title="暂无工单" text="所有报修都已处理完毕" />

    <v-dialog v-model="assignOpen" max-width="400">
      <v-card>
        <v-card-title>{{ assigning?.id ? '派单' : '接单' }}</v-card-title>
        <v-card-text>
          <v-text-field v-model="assignForm.assignee" label="维修负责人" variant="outlined" density="comfortable"
            prepend-icon="mdi-account-wrench" />
          <v-text-field v-model="assignForm.contact" label="联系方式(可选)" variant="outlined" density="comfortable"
            prepend-icon="mdi-phone" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="assignOpen = false">取消</v-btn>
          <v-btn color="primary" variant="flat" @click="confirmAssign">确认</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <v-dialog v-model="completeOpen" max-width="440">
      <v-card>
        <v-card-title>完工登记</v-card-title>
        <v-card-text>
          <v-textarea v-model="resolution" label="处理结果说明" variant="outlined" density="comfortable" rows="3" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="completeOpen = false">取消</v-btn>
          <v-btn color="success" variant="flat" @click="confirmComplete">确认完工</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <v-dialog v-model="formOpen" max-width="520">
      <v-card>
        <v-card-title>{{ form.id ? '编辑工单' : '新建工单' }}</v-card-title>
        <v-card-text>
          <v-select v-model="form.roomId" :items="roomOptions" item-title="label" item-value="id"
            label="房间" variant="outlined" density="comfortable" />
          <v-text-field v-model="form.title" label="标题" variant="outlined" density="comfortable" />
          <v-select v-model="form.type" :items="typeOptions" item-title="title" item-value="value"
            label="类型" variant="outlined" density="comfortable" />
          <v-select v-model="form.priority" :items="priorityOptions" item-title="title" item-value="value"
            label="优先级" variant="outlined" density="comfortable" />
          <v-textarea v-model="form.description" label="问题描述" variant="outlined" density="comfortable" rows="2" />
          <div class="text-caption text-medium-emphasis mb-1 mt-2">现场照片</div>
          <PhotoUpload v-model="form.photoUrl" />
          <v-text-field v-model="form.assignee" label="负责人(可选)" variant="outlined" density="comfortable" class="mt-3" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="formOpen = false">取消</v-btn>
          <v-btn color="primary" variant="flat" @click="save">保存</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <v-dialog v-model="previewOpen" max-width="600">
      <v-img :src="photoPreview" @click="previewOpen = false" class="cursor-pointer" />
    </v-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import {
  api, MAINTENANCE_TYPE_LABELS,
  WORK_ORDER_STATUS_LABELS, WORK_ORDER_STATUS_COLORS,
  WORK_ORDER_PRIORITY_LABELS, WORK_ORDER_PRIORITY_COLORS
} from '../api'
import PhotoUpload from '../components/PhotoUpload.vue'

const orders = ref([])
const rooms = ref([])
const filterStatus = ref('PENDING')
const assignOpen = ref(false)
const completeOpen = ref(false)
const formOpen = ref(false)
const assigning = ref(null)
const completing = ref(null)
const resolution = ref('')
const photoPreview = ref('')
const previewOpen = ref(false)
const assignForm = ref({ assignee: '', contact: '' })

const typeOptions = Object.keys(MAINTENANCE_TYPE_LABELS).map(v => ({ value: v, title: MAINTENANCE_TYPE_LABELS[v] }))
const priorityOptions = Object.keys(WORK_ORDER_PRIORITY_LABELS).map(v => ({ value: v, title: WORK_ORDER_PRIORITY_LABELS[v] }))
const roomMap = computed(() => Object.fromEntries(rooms.value.map(r => [r.id, r])))
const roomOptions = computed(() => rooms.value.map(r => ({ id: r.id, label: `${r.roomNumber} ${r.name}` })))

const filteredOrders = computed(() => {
  if (!filterStatus.value) return orders.value
  return orders.value.filter(o => o.status === filterStatus.value)
})
const pendingCount = computed(() =>
  orders.value.filter(o => ['PENDING', 'ASSIGNED', 'IN_PROGRESS'].includes(o.status)).length
)

function roomLabel(id) { const r = roomMap.value[id]; return r ? `${r.roomNumber} ${r.name}` : `#${id}` }
function openPhoto(url) { photoPreview.value = url; previewOpen.value = true }
function statusLabel(s) { return WORK_ORDER_STATUS_LABELS[s] || s }
function statusColor(s) { return WORK_ORDER_STATUS_COLORS[s] || 'grey' }
function typeLabel(t) { return MAINTENANCE_TYPE_LABELS[t] || t }
function typeColor(t) {
  return { PLUMBING: 'info', ELECTRICAL: 'warning', FURNITURE: 'amber', APPLIANCE: 'purple', CLEANLINESS: 'teal', OTHER: 'grey' }[t]
}
function priorityLabel(p) { return WORK_ORDER_PRIORITY_LABELS[p] || p }
function priorityColor(p) { return WORK_ORDER_PRIORITY_COLORS[p] || 'grey' }
function priorityIcon(p) {
  return { LOW: 'mdi-arrow-down', MEDIUM: 'mdi-minus', HIGH: 'mdi-arrow-up', URGENT: 'mdi-alert' }[p] || 'mdi-wrench'
}
function priorityBorder(p) {
  return {
    LOW: 'border-low', MEDIUM: 'border-medium', HIGH: 'border-high', URGENT: 'border-urgent'
  }[p] || 'border-medium'
}

async function load() {
  try {
    const [o, r] = await Promise.all([api.workOrders.list(), api.rooms.list()])
    orders.value = o
    rooms.value = r
  } catch (e) {
    console.error(e)
  }
}

function openAssign(w) {
  assigning.value = w
  assignForm.value = { assignee: w.assignee || '', contact: w.contact || '' }
  assignOpen.value = true
}
async function confirmAssign() {
  try {
    await api.workOrders.assign(assigning.value.id, assignForm.value.assignee, assignForm.value.contact)
    assignOpen.value = false
    await load()
  } catch (e) { alert(e.message) }
}

async function changeStatus(w, status) {
  try {
    await api.workOrders.updateStatus(w.id, status)
    await load()
  } catch (e) { alert(e.message) }
}

function openComplete(w) {
  completing.value = w
  resolution.value = w.resolution || ''
  completeOpen.value = true
}
async function confirmComplete() {
  try {
    await api.workOrders.updateStatus(completing.value.id, 'COMPLETED', resolution.value)
    completeOpen.value = false
    await load()
  } catch (e) { alert(e.message) }
}

const emptyForm = () => ({
  id: null, roomId: null, title: '', type: 'OTHER', priority: 'MEDIUM',
  description: '', photoUrl: '', assignee: ''
})
const form = ref(emptyForm())
function openCreate() {
  form.value = emptyForm()
  form.value.roomId = rooms.value[0]?.id || null
  formOpen.value = true
}
function openEdit(w) {
  form.value = { ...w }
  formOpen.value = true
}
async function save() {
  try {
    if (form.value.id) await api.workOrders.update(form.value.id, form.value)
    else await api.workOrders.create(form.value)
    formOpen.value = false
    await load()
  } catch (e) { alert(e.message) }
}

async function remove(w) {
  if (!confirm(`确定删除工单 ${w.orderNo}？`)) return
  try {
    await api.workOrders.remove(w.id)
    await load()
  } catch (e) { alert(e.message) }
}

onMounted(load)
</script>

<style scoped>
.border-low { border-left: 4px solid #9e9e9e; }
.border-medium { border-left: 4px solid #2196f3; }
.border-high { border-left: 4px solid #fb8c00; }
.border-urgent { border-left: 4px solid #e53935; }
.ga-2 { gap: 8px; }
.ga-3 { gap: 12px; }
</style>

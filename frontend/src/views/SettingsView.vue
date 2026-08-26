<template>
  <div>
    <v-card flat rounded="lg">
      <v-tabs v-model="tab" color="primary" density="comfortable" grow>
        <v-tab value="rooms">房间与房型</v-tab>
        <v-tab value="staff">员工（保洁员）</v-tab>
        <v-tab value="checklist">清洁检查项</v-tab>
        <v-tab value="maintenance">封房维护</v-tab>
      </v-tabs>
      <v-divider />
      <v-card-text class="pt-4">
        <!-- 房间与房型 -->
        <div v-if="tab === 'rooms'">
          <div class="d-flex mb-3">
            <v-spacer />
            <v-btn size="small" variant="tonal" prepend-icon="mdi-plus" @click="editType(null)" class="mr-2">新房型</v-btn>
            <v-btn size="small" color="primary" variant="flat" prepend-icon="mdi-plus" @click="editRoom(null)">新房间</v-btn>
          </div>
          <div class="text-subtitle-2 mb-1">房间</div>
          <v-data-table
            :items="rooms"
            :headers="roomHeaders"
            density="compact"
            class="mb-6"
            mobile-breakpoint="500px"
          >
            <template #item.actions="{ item }">
              <v-btn size="x-small" variant="text" @click="editRoom(item)">编辑</v-btn>
            </template>
          </v-data-table>
          <div class="text-subtitle-2 mb-1">房型</div>
          <v-data-table :items="roomTypes" :headers="typeHeaders" density="compact" mobile-breakpoint="500px">
            <template #item.actions="{ item }">
              <v-btn size="x-small" variant="text" @click="editType(item)">编辑</v-btn>
            </template>
          </v-data-table>
        </div>

        <!-- 员工 -->
        <div v-else-if="tab === 'staff'">
          <div class="d-flex mb-3">
            <v-spacer />
            <v-btn size="small" color="primary" variant="flat" prepend-icon="mdi-account-plus" @click="openStaff(null)">新增员工</v-btn>
          </div>
          <v-data-table :items="staff" :headers="staffHeaders" density="compact" mobile-breakpoint="500px">
            <template #item.role="{ item }">
              <v-chip size="x-small" :color="item.role === 'MANAGER' ? 'primary' : 'secondary'" variant="tonal">
                {{ item.role === 'MANAGER' ? '店长' : '保洁员' }}
              </v-chip>
            </template>
            <template #item.active="{ item }">
              <v-icon :color="item.active ? 'success' : 'grey'">{{ item.active ? 'mdi-check-circle' : 'mdi-close-circle' }}</v-icon>
            </template>
            <template #item.actions="{ item }">
              <v-btn size="x-small" variant="text" @click="openStaff(item)">编辑</v-btn>
            </template>
          </v-data-table>
        </div>

        <!-- 检查项 -->
        <div v-else-if="tab === 'checklist'">
          <div class="d-flex mb-3">
            <span class="text-body-2 text-medium-emphasis">固定清洁检查项（新建清洁任务时自动带入）</span>
            <v-spacer />
            <v-btn size="small" color="primary" variant="flat" prepend-icon="mdi-plus" @click="openChecklist(null)">新增检查项</v-btn>
          </div>
          <v-list lines="two" class="border rounded">
            <v-list-item v-for="t in checklists" :key="t.id">
              <template #prepend>
                <v-icon :color="t.required ? 'error' : 'grey'">mdi-checkbox-marked-outline</v-icon>
              </template>
              <v-list-item-title>{{ t.name }}</v-list-item-title>
              <v-list-item-subtitle>
                {{ t.required ? '必检' : '非必检' }} · 适用 {{ t.roomTypeId ? (typeName(t.roomTypeId)) : '全部房型' }} · 排序 {{ t.sortOrder }}
              </v-list-item-subtitle>
              <template #append>
                <v-btn size="x-small" variant="text" @click="openChecklist(t)">编辑</v-btn>
              </template>
            </v-list-item>
          </v-list>
        </div>

        <!-- 封房维护 -->
        <div v-else>
          <div class="d-flex mb-3">
            <span class="text-body-2 text-medium-emphasis">封房期间日历显示“维护中”，且该房不可被预订</span>
            <v-spacer />
            <v-btn size="small" color="primary" variant="flat" prepend-icon="mdi-wrench" @click="openMaint">封房</v-btn>
          </div>
          <v-data-table :items="maintenances" :headers="maintHeaders" density="compact" mobile-breakpoint="500px">
            <template #item.actions="{ item }">
              <v-btn size="x-small" variant="text" color="success" @click="closeMaint(item)">结束封房</v-btn>
            </template>
          </v-data-table>
        </div>
      </v-card-text>
    </v-card>

    <!-- 房间编辑 -->
    <v-dialog v-model="roomDialog" max-width="460">
      <v-card>
        <v-card-title>{{ roomForm.id ? '编辑房间' : '新增房间' }}</v-card-title>
        <v-card-text>
          <v-text-field v-model="roomForm.roomNo" label="房号" variant="outlined" density="compact" class="mb-2" />
          <v-text-field v-model="roomForm.name" label="房间名称" variant="outlined" density="compact" class="mb-2" />
          <v-select v-model="roomForm.roomTypeId" :items="roomTypes" item-title="name" item-value="id" label="房型" variant="outlined" density="compact" class="mb-2" />
          <v-row dense>
            <v-col cols="6"><v-text-field v-model.number="roomForm.floor" label="楼层" type="number" variant="outlined" density="compact" class="mb-2" /></v-col>
            <v-col cols="6"><v-text-field v-model.number="roomForm.capacity" label="可住人数" type="number" variant="outlined" density="compact" class="mb-2" /></v-col>
          </v-row>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="roomDialog = false">取消</v-btn>
          <v-btn color="primary" variant="flat" @click="saveRoom">保存</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- 房型编辑 -->
    <v-dialog v-model="typeDialog" max-width="460">
      <v-card>
        <v-card-title>{{ typeForm.id ? '编辑房型' : '新增房型' }}</v-card-title>
        <v-card-text>
          <v-text-field v-model="typeForm.name" label="房型名称" variant="outlined" density="compact" class="mb-2" />
          <v-text-field v-model.number="typeForm.basePrice" label="基准房价" type="number" prefix="¥" variant="outlined" density="compact" class="mb-2" />
          <v-text-field v-model="typeForm.description" label="描述" variant="outlined" density="compact" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="typeDialog = false">取消</v-btn>
          <v-btn color="primary" variant="flat" @click="saveType">保存</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- 员工编辑 -->
    <v-dialog v-model="staffDialog" max-width="460">
      <v-card>
        <v-card-title>{{ staffForm.id ? '编辑员工' : '新增员工' }}</v-card-title>
        <v-card-text>
          <v-text-field v-model="staffForm.username" label="登录用户名" variant="outlined" density="compact" class="mb-2" :disabled="!!staffForm.id" />
          <v-text-field v-model="staffForm.realName" label="姓名" variant="outlined" density="compact" class="mb-2" />
          <v-text-field v-model="staffForm.phone" label="手机号" variant="outlined" density="compact" class="mb-2" />
          <v-select v-model="staffForm.role" :items="[{ value: 'CLEANER', title: '保洁员' }, { value: 'MANAGER', title: '店长' }]" label="角色" variant="outlined" density="compact" class="mb-2" />
          <v-text-field v-model="staffForm.password" :label="staffForm.id ? '重置密码（留空不改）' : '初始密码'" variant="outlined" density="compact" class="mb-2" />
          <v-switch v-model="staffForm.active" label="账号启用" color="primary" hide-details />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="staffDialog = false">取消</v-btn>
          <v-btn color="primary" variant="flat" @click="saveStaff">保存</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- 检查项编辑 -->
    <v-dialog v-model="checkDialog" max-width="460">
      <v-card>
        <v-card-title>{{ checkForm.id ? '编辑检查项' : '新增检查项' }}</v-card-title>
        <v-card-text>
          <v-text-field v-model="checkForm.name" label="检查项名称" variant="outlined" density="compact" class="mb-2" />
          <v-select v-model="checkForm.roomTypeId" :items="[{ id: null, name: '全部房型' }, ...roomTypes]" item-title="name" item-value="id" label="适用房型" variant="outlined" density="compact" clearable class="mb-2" />
          <v-text-field v-model.number="checkForm.sortOrder" label="排序" type="number" variant="outlined" density="compact" class="mb-2" />
          <v-switch v-model="checkForm.required" label="必检项（不勾完不能完工）" color="error" hide-details />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="checkDialog = false">取消</v-btn>
          <v-btn color="primary" variant="flat" @click="saveChecklist">保存</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- 封房 -->
    <v-dialog v-model="maintDialog" max-width="460">
      <v-card>
        <v-card-title>封房维护</v-card-title>
        <v-card-text>
          <v-select v-model="maintForm.roomId" :items="roomOptions" item-title="roomLabel" item-value="id" label="房间" variant="outlined" density="compact" class="mb-2" />
          <v-row dense>
            <v-col cols="6"><v-text-field v-model="maintForm.startDate" label="开始日期" type="date" variant="outlined" density="compact" class="mb-2" /></v-col>
            <v-col cols="6"><v-text-field v-model="maintForm.endDate" label="结束日期" type="date" variant="outlined" density="compact" class="mb-2" /></v-col>
          </v-row>
          <v-text-field v-model="maintForm.reason" label="维护原因" variant="outlined" density="compact" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="maintDialog = false">取消</v-btn>
          <v-btn color="primary" variant="flat" @click="saveMaint">确认封房</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import api from '../api'
import { useUiStore } from '../store/ui'
import { todayStr } from '../constants'

const ui = useUiStore()
const tab = ref('rooms')
const rooms = ref([])
const roomTypes = ref([])
const staff = ref([])
const checklists = ref([])
const maintenances = ref([])

const roomDialog = ref(false)
const typeDialog = ref(false)
const staffDialog = ref(false)
const checkDialog = ref(false)
const maintDialog = ref(false)

const blankRoom = () => ({ id: null, roomNo: '', name: '', roomTypeId: null, floor: 1, capacity: 2 })
const blankType = () => ({ id: null, name: '', basePrice: null, description: '' })
const blankStaff = () => ({ id: null, username: '', realName: '', phone: '', role: 'CLEANER', password: '', active: true })
const blankCheck = () => ({ id: null, name: '', roomTypeId: null, sortOrder: 1, required: true })
const blankMaint = () => ({ roomId: null, startDate: todayStr(), endDate: todayStr(), reason: '' })

const roomForm = ref(blankRoom())
const typeForm = ref(blankType())
const staffForm = ref(blankStaff())
const checkForm = ref(blankCheck())
const maintForm = ref(blankMaint())

const roomHeaders = [
  { title: '房号', key: 'roomNo' },
  { title: '名称', key: 'name' },
  { title: '房型', key: 'typeName' },
  { title: '楼层', key: 'floor' },
  { title: '可住', key: 'capacity' },
  { title: '操作', key: 'actions', width: '80px' }
]
const typeHeaders = [
  { title: '房型', key: 'name' },
  { title: '基准房价', key: 'basePrice' },
  { title: '描述', key: 'description' },
  { title: '操作', key: 'actions', width: '80px' }
]
const staffHeaders = [
  { title: '用户名', key: 'username' },
  { title: '姓名', key: 'realName' },
  { title: '角色', key: 'role' },
  { title: '电话', key: 'phone' },
  { title: '启用', key: 'active' },
  { title: '操作', key: 'actions', width: '80px' }
]
const maintHeaders = [
  { title: '房间', key: 'roomNo' },
  { title: '开始', key: 'startDate' },
  { title: '结束', key: 'endDate' },
  { title: '原因', key: 'reason' },
  { title: '操作', key: 'actions', width: '110px' }
]

const roomOptions = computed(() =>
  rooms.value.map((r) => ({ id: r.id, roomLabel: `${r.roomNo} ${r.name || ''}` }))
)

function typeName(id) {
  return roomTypes.value.find((t) => t.id === id)?.name || '-'
}

async function loadRooms() {
  const [rms, types] = await Promise.all([
    api.get('/api/rooms?includeInactive=true'),
    api.get('/api/room-types')
  ])
  rooms.value = rms.map((r) => ({ ...r, typeName: typeName(r.roomTypeId) }))
  roomTypes.value = types
}

async function loadStaff() {
  staff.value = await api.get('/api/users')
}

async function loadChecklist() {
  checklists.value = (await api.get('/api/checklist-templates')).filter((t) => t.active)
}

async function loadMaint() {
  maintenances.value = await api.get('/api/maintenances')
}

function editRoom(r) {
  roomForm.value = r ? { ...r } : blankRoom()
  roomDialog.value = true
}

async function saveRoom() {
  try {
    await api(roomForm.value.id ? { method: 'put', url: `/api/rooms/${roomForm.value.id}`, data: roomForm.value }
      : { method: 'post', url: '/api/rooms', data: roomForm.value })
    ui.success('房间已保存')
    roomDialog.value = false
    loadRooms()
  } catch (e) {
    ui.error(e.message)
  }
}

function editType(t) {
  typeForm.value = t ? { ...t } : blankType()
  typeDialog.value = true
}

async function saveType() {
  try {
    await api(typeForm.value.id ? { method: 'put', url: `/api/room-types/${typeForm.value.id}`, data: typeForm.value }
      : { method: 'post', url: '/api/room-types', data: typeForm.value })
    ui.success('房型已保存')
    typeDialog.value = false
    loadRooms()
  } catch (e) {
    ui.error(e.message)
  }
}

function openStaff(s) {
  staffForm.value = s ? { ...s, password: '' } : blankStaff()
  staffDialog.value = true
}

async function saveStaff() {
  try {
    if (staffForm.value.id) {
      await api.put(`/api/users/${staffForm.value.id}`, {
        realName: staffForm.value.realName,
        phone: staffForm.value.phone,
        role: staffForm.value.role,
        active: staffForm.value.active,
        newPassword: staffForm.value.password || null
      })
    } else {
      await api.post('/api/users', staffForm.value)
    }
    ui.success('员工已保存')
    staffDialog.value = false
    loadStaff()
  } catch (e) {
    ui.error(e.message)
  }
}

function openChecklist(t) {
  checkForm.value = t ? { ...t } : blankCheck()
  checkDialog.value = true
}

async function saveChecklist() {
  try {
    await api(checkForm.value.id ? { method: 'put', url: `/api/checklist-templates/${checkForm.value.id}`, data: checkForm.value }
      : { method: 'post', url: '/api/checklist-templates', data: checkForm.value })
    ui.success('检查项已保存')
    checkDialog.value = false
    loadChecklist()
  } catch (e) {
    ui.error(e.message)
  }
}

function openMaint() {
  maintForm.value = blankMaint()
  maintDialog.value = true
}

async function saveMaint() {
  try {
    await api.post('/api/maintenances', maintForm.value)
    ui.success('封房成功')
    maintDialog.value = false
    loadMaint()
  } catch (e) {
    ui.error(e.message)
  }
}

async function closeMaint(item) {
  try {
    await api.patch(`/api/maintenances/${item.id}/close`)
    ui.success('封房已结束')
    loadMaint()
  } catch (e) {
    ui.error(e.message)
  }
}

onMounted(() => {
  loadRooms()
  loadStaff()
  loadChecklist()
  loadMaint()
})
</script>

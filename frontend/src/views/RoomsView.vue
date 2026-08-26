<script setup>
import { onMounted, reactive, ref } from 'vue'
import api from '../api'
import { useAppStore } from '../stores/app'
import { fmtMoney, roomName } from '../utils/dicts'
import ConfirmDialog from '../components/ConfirmDialog.vue'

const app = useAppStore()
const rooms = ref([])
const loading = ref(false)

const headers = [
  { title: '名称', key: 'name' },
  { title: '房型', key: 'type' },
  { title: '楼层', key: 'floor', align: 'center' },
  { title: '价格', key: 'pricePerNight', align: 'end' },
  { title: '容纳人数', key: 'capacity', align: 'center' },
  { title: '维护中', key: 'maintenance', align: 'center' },
  { title: '操作', key: 'actions', sortable: false, align: 'center', width: 220 },
]

async function load() {
  loading.value = true
  try {
    rooms.value = await api.get('/rooms')
  } catch (e) {
    app.toastError(e)
  } finally {
    loading.value = false
  }
}

// ---------- 房间 CRUD ----------
const dialog = ref(false)
const saving = ref(false)
const editingId = ref(null)
const emptyForm = { name: '', type: '', floor: 1, pricePerNight: 0, capacity: 2, maintenance: false }
const form = reactive({ ...emptyForm })

function openCreate() {
  editingId.value = null
  Object.assign(form, emptyForm)
  dialog.value = true
}

function openEdit(item) {
  editingId.value = item.id
  Object.assign(form, {
    name: roomName(item) === '-' ? '' : roomName(item),
    type: item.type || '',
    floor: item.floor ?? 1,
    pricePerNight: item.pricePerNight ?? 0,
    capacity: item.capacity ?? 2,
    maintenance: !!item.maintenance,
  })
  dialog.value = true
}

async function save() {
  if (!form.name || !form.type) {
    app.toast('请填写名称和房型', 'warning')
    return
  }
  saving.value = true
  try {
    const body = { ...form, floor: Number(form.floor) || 1, pricePerNight: Number(form.pricePerNight) || 0, capacity: Number(form.capacity) || 1 }
    if (editingId.value) {
      await api.put(`/rooms/${editingId.value}`, body)
      app.toast('房间已更新')
    } else {
      await api.post('/rooms', body)
      app.toast('房间已创建')
    }
    dialog.value = false
    load()
  } catch (e) {
    app.toastError(e)
  } finally {
    saving.value = false
  }
}

async function toggleMaintenance(item, val) {
  try {
    await api.put(`/rooms/${item.id}`, {
      name: roomName(item),
      type: item.type,
      floor: item.floor,
      pricePerNight: item.pricePerNight,
      capacity: item.capacity,
      maintenance: val,
    })
    app.toast(val ? '已设为维护中' : '已恢复正常')
    load()
  } catch (e) {
    app.toastError(e)
    load()
  }
}

const confirmOpen = ref(false)
const toDelete = ref(null)
function askDelete(item) {
  toDelete.value = item
  confirmOpen.value = true
}
async function doDelete() {
  try {
    await api.delete(`/rooms/${toDelete.value.id}`)
    app.toast('房间已删除')
    load()
  } catch (e) {
    app.toastError(e)
  }
}

// ---------- 房间固定清单维护 ----------
const checklistDialog = ref(false)
const checklistRoom = ref(null)
const checklistItems = ref([])
const checklistLoading = ref(false)
const newItem = reactive({ content: '', sortOrder: 1 })
const addingItem = ref(false)

async function openChecklist(item) {
  checklistRoom.value = item
  checklistDialog.value = true
  await loadChecklist()
}

async function loadChecklist() {
  checklistLoading.value = true
  try {
    const list = await api.get(`/rooms/${checklistRoom.value.id}/checklist`)
    checklistItems.value = (list || []).slice().sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0))
    const maxOrder = checklistItems.value.reduce((m, i) => Math.max(m, i.sortOrder ?? 0), 0)
    newItem.sortOrder = maxOrder + 1
  } catch (e) {
    app.toastError(e)
  } finally {
    checklistLoading.value = false
  }
}

async function addItem() {
  if (!newItem.content) {
    app.toast('请填写清单内容', 'warning')
    return
  }
  addingItem.value = true
  try {
    await api.post(`/rooms/${checklistRoom.value.id}/checklist`, {
      content: newItem.content,
      sortOrder: Number(newItem.sortOrder) || 0,
    })
    newItem.content = ''
    loadChecklist()
  } catch (e) {
    app.toastError(e)
  } finally {
    addingItem.value = false
  }
}

async function removeItem(item) {
  try {
    await api.delete(`/checklist-items/${item.id}`)
    app.toast('已删除')
    loadChecklist()
  } catch (e) {
    app.toastError(e)
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="d-flex align-center mb-3">
      <span class="text-h6">房间列表</span>
      <v-spacer />
      <v-btn color="primary" prepend-icon="mdi-plus" @click="openCreate">新增房间</v-btn>
    </div>

    <v-data-table
      :headers="headers"
      :items="rooms"
      :loading="loading"
      items-per-page="15"
      density="compact"
      hover
      no-data-text="暂无房间"
    >
      <template #item.name="{ item }">{{ roomName(item) }}</template>
      <template #item.pricePerNight="{ item }">{{ fmtMoney(item.pricePerNight) }}</template>
      <template #item.maintenance="{ item }">
        <v-switch
          :model-value="!!item.maintenance"
          color="grey"
          density="compact"
          hide-details
          inset
          @update:model-value="toggleMaintenance(item, $event)"
        />
      </template>
      <template #item.actions="{ item }">
        <div class="d-flex justify-center ga-1">
          <v-btn size="x-small" variant="tonal" color="teal" @click="openChecklist(item)">清单</v-btn>
          <v-btn size="x-small" variant="tonal" @click="openEdit(item)">编辑</v-btn>
          <v-btn size="x-small" variant="tonal" color="error" icon="mdi-delete-outline" @click="askDelete(item)" />
        </div>
      </template>
    </v-data-table>

    <!-- 房间编辑对话框 -->
    <v-dialog v-model="dialog" max-width="480">
      <v-card>
        <v-card-title>{{ editingId ? '编辑房间' : '新增房间' }}</v-card-title>
        <v-card-text>
          <v-row dense>
            <v-col cols="12" sm="6">
              <v-text-field v-model="form.name" label="名称 *" />
            </v-col>
            <v-col cols="12" sm="6">
              <v-text-field v-model="form.type" label="房型 *（如：大床房）" />
            </v-col>
            <v-col cols="12" sm="6">
              <v-text-field v-model.number="form.floor" type="number" label="楼层" />
            </v-col>
            <v-col cols="12" sm="6">
              <v-text-field v-model.number="form.pricePerNight" type="number" min="0" label="价格（¥）" prefix="¥" />
            </v-col>
            <v-col cols="12" sm="6">
              <v-text-field v-model.number="form.capacity" type="number" min="1" label="容纳人数" />
            </v-col>
            <v-col cols="12" sm="6" class="d-flex align-center">
              <v-switch v-model="form.maintenance" label="维护中" color="grey" hide-details inset />
            </v-col>
          </v-row>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="dialog = false">取消</v-btn>
          <v-btn color="primary" :loading="saving" @click="save">保存</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- 房间清单维护对话框 -->
    <v-dialog v-model="checklistDialog" max-width="520" scrollable>
      <v-card>
        <v-card-title>清洁清单 - {{ roomName(checklistRoom) }}</v-card-title>
        <v-card-text>
          <v-row dense align="center" class="mb-2">
            <v-col cols="8">
              <v-text-field v-model="newItem.content" label="新增清单项（如：更换床单）" density="compact" hide-details @keyup.enter="addItem" />
            </v-col>
            <v-col cols="2">
              <v-text-field v-model.number="newItem.sortOrder" type="number" label="顺序" density="compact" hide-details />
            </v-col>
            <v-col cols="2">
              <v-btn color="primary" size="small" :loading="addingItem" @click="addItem">添加</v-btn>
            </v-col>
          </v-row>
          <v-divider class="my-2" />
          <v-progress-linear v-if="checklistLoading" indeterminate />
          <v-list v-else density="compact">
            <v-list-item v-for="it in checklistItems" :key="it.id">
              <v-list-item-title>{{ it.sortOrder }}. {{ it.content ?? it.itemContent }}</v-list-item-title>
              <template #append>
                <v-btn icon="mdi-delete-outline" size="small" variant="text" color="error" @click="removeItem(it)" />
              </template>
            </v-list-item>
            <div v-if="!checklistItems.length" class="text-center text-medium-emphasis py-4">暂无清单项</div>
          </v-list>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="checklistDialog = false">关闭</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <ConfirmDialog
      v-model="confirmOpen"
      title="删除房间"
      :text="`确定删除房间「${roomName(toDelete)}」吗？`"
      @confirm="doDelete"
    />
  </div>
</template>

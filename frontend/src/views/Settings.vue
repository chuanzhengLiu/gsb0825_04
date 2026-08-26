<template>
  <div class="page-container">
    <div class="page-title">基础设置</div>
    <div class="page-subtitle">管理房间、房型、保洁员与检查清单模板</div>

    <v-tabs v-model="tab" color="primary" grow>
      <v-tab value="rooms">房间管理</v-tab>
      <v-tab value="cleaners">保洁员</v-tab>
      <v-tab value="templates">检查清单</v-tab>
      <v-tab value="maintenance">房间维护</v-tab>
    </v-tabs>

    <v-card rounded="lg" flat>
      <v-card-text>
        <div v-if="tab === 'rooms'">
          <div class="d-flex mb-3">
            <v-spacer />
            <v-btn color="primary" prepend-icon="mdi-plus" size="small" @click="openRoom(null)">添加房间</v-btn>
          </div>
          <v-table density="compact" hover>
            <thead>
              <tr><th>房号</th><th>名称</th><th>房型</th><th>楼层</th><th>状态</th><th></th></tr>
            </thead>
            <tbody>
              <tr v-for="r in rooms" :key="r.id">
                <td>{{ r.roomNumber }}</td>
                <td>{{ r.name }}</td>
                <td>{{ typeName(r.roomTypeId) }}</td>
                <td>{{ r.floor || '-' }}</td>
                <td>
                  <v-chip size="x-small" :color="r.active ? 'success' : 'grey'" variant="tonal" label>
                    {{ r.active ? '启用' : '停用' }}
                  </v-chip>
                </td>
                <td class="text-right">
                  <v-btn size="x-small" variant="text" icon="mdi-pencil" @click="openRoom(r)" />
                  <v-btn size="x-small" variant="text" icon="mdi-delete" color="error" @click="deleteRoom(r)" />
                </td>
              </tr>
            </tbody>
          </v-table>
        </div>

        <div v-if="tab === 'cleaners'">
          <div class="d-flex mb-3">
            <v-spacer />
            <v-btn color="primary" prepend-icon="mdi-plus" size="small" @click="openCleaner(null)">添加保洁员</v-btn>
          </div>
          <v-row>
            <v-col cols="12" md="6" lg="4" v-for="c in cleaners" :key="c.id">
              <v-card variant="tonal" rounded="lg" class="pa-3">
                <div class="d-flex align-center">
                  <v-avatar :color="c.color" size="40"><span class="white--text font-weight-bold">{{ c.name.charAt(0) }}</span></v-avatar>
                  <div class="ml-3">
                    <div class="font-weight-bold">{{ c.name }}</div>
                    <div class="text-caption">{{ c.phone || '未填电话' }}</div>
                  </div>
                  <v-spacer />
                  <v-btn size="x-small" variant="text" icon="mdi-pencil" @click="openCleaner(c)" />
                  <v-btn size="x-small" variant="text" icon="mdi-delete" color="error" @click="deleteCleaner(c)" />
                </div>
              </v-card>
            </v-col>
          </v-row>
        </div>

        <div v-if="tab === 'templates'">
          <div class="d-flex mb-3">
            <v-spacer />
            <v-btn color="primary" prepend-icon="mdi-plus" size="small" @click="openTemplate(null)">新建模板</v-btn>
          </div>
          <v-expansion-panels v-model="openedPanels">
            <v-expansion-panel v-for="t in templates" :key="t.id" :value="t.id">
              <v-expansion-panel-title>
                <v-icon start>mdi-clipboard-check</v-icon>
                {{ t.name }}
                <v-chip size="x-small" class="ml-2" variant="tonal">{{ t.roomTypeId ? typeName(t.roomTypeId) : '通用' }}</v-chip>
              </v-expansion-panel-title>
              <v-expansion-panel-text>
                <div class="d-flex mb-2">
                  <v-spacer />
                  <v-btn size="x-small" variant="text" prepend-icon="mdi-plus" @click="openItem(t)">添加检查项</v-btn>
                </div>
                <v-list density="compact">
                  <v-list-item v-for="item in itemsByTemplate(t.id)" :key="item.id">
                    <template #prepend><v-icon color="success">mdi-check</v-icon></template>
                    <v-list-item-title class="text-body-2">{{ item.content }}</v-list-item-title>
                    <template #append>
                      <v-btn size="x-small" variant="text" icon="mdi-delete" color="error" @click="deleteItem(item)" />
                    </template>
                  </v-list-item>
                  <v-list-item v-if="itemsByTemplate(t.id).length === 0">
                    <v-list-item-subtitle class="text-center">暂无检查项</v-list-item-subtitle>
                  </v-list-item>
                </v-list>
              </v-expansion-panel-text>
            </v-expansion-panel>
          </v-expansion-panels>
        </div>

        <div v-if="tab === 'maintenance'">
          <div class="d-flex mb-3">
            <v-spacer />
            <v-btn color="warning" prepend-icon="mdi-plus" size="small" @click="openMaintenance">添加维护记录</v-btn>
          </div>
          <v-table density="compact" hover>
            <thead>
              <tr><th>房间</th><th>开始</th><th>结束</th><th>原因</th><th></th></tr>
            </thead>
            <tbody>
              <tr v-for="m in maintenances" :key="m.id">
                <td>{{ roomLabel(m.roomId) }}</td>
                <td>{{ m.startDate }}</td>
                <td>{{ m.endDate }}</td>
                <td>{{ m.reason || '-' }}</td>
                <td class="text-right">
                  <v-btn size="x-small" variant="text" icon="mdi-delete" color="error" @click="deleteMaintenance(m)" />
                </td>
              </tr>
              <tr v-if="maintenances.length === 0"><td colspan="5" class="text-center text-medium-emphasis">暂无维护记录</td></tr>
            </tbody>
          </v-table>
        </div>
      </v-card-text>
    </v-card>

    <v-dialog v-model="roomDialog" max-width="460">
      <v-card>
        <v-card-title>{{ roomForm.id ? '编辑房间' : '添加房间' }}</v-card-title>
        <v-card-text>
          <v-text-field v-model="roomForm.roomNumber" label="房号" variant="outlined" density="comfortable" />
          <v-text-field v-model="roomForm.name" label="房间名称" variant="outlined" density="comfortable" />
          <v-select v-model="roomForm.roomTypeId" :items="roomTypes" item-title="name" item-value="id"
            label="房型" variant="outlined" density="comfortable" />
          <v-text-field v-model="roomForm.floor" label="楼层" variant="outlined" density="comfortable" />
          <v-select v-model="roomForm.checklistTemplateId" :items="templateOptions" item-title="name" item-value="id"
            label="检查清单模板" variant="outlined" density="comfortable" clearable />
          <v-switch v-model="roomForm.active" label="启用" color="primary" hide-details />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="roomDialog = false">取消</v-btn>
          <v-btn color="primary" variant="flat" @click="saveRoom">保存</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <v-dialog v-model="cleanerDialog" max-width="420">
      <v-card>
        <v-card-title>{{ cleanerForm.id ? '编辑保洁员' : '添加保洁员' }}</v-card-title>
        <v-card-text>
          <v-text-field v-model="cleanerForm.name" label="姓名" variant="outlined" density="comfortable" />
          <v-text-field v-model="cleanerForm.phone" label="电话" variant="outlined" density="comfortable" />
          <v-color-picker v-model="cleanerForm.color" mode="hexa" hide-canvas class="mt-2" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="cleanerDialog = false">取消</v-btn>
          <v-btn color="primary" variant="flat" @click="saveCleaner">保存</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <v-dialog v-model="templateDialog" max-width="420">
      <v-card>
        <v-card-title>{{ templateForm.id ? '编辑模板' : '新建模板' }}</v-card-title>
        <v-card-text>
          <v-text-field v-model="templateForm.name" label="模板名称" variant="outlined" density="comfortable" />
          <v-select v-model="templateForm.roomTypeId" :items="roomTypes" item-title="name" item-value="id"
            label="适用房型(空=通用)" variant="outlined" density="comfortable" clearable />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="templateDialog = false">取消</v-btn>
          <v-btn color="primary" variant="flat" @click="saveTemplate">保存</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <v-dialog v-model="itemDialog" max-width="420">
      <v-card>
        <v-card-title>添加检查项</v-card-title>
        <v-card-text>
          <v-text-field v-model="itemForm.content" label="检查项内容" variant="outlined" density="comfortable" />
          <v-text-field v-model.number="itemForm.sortOrder" label="排序" type="number" variant="outlined" density="comfortable" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="itemDialog = false">取消</v-btn>
          <v-btn color="primary" variant="flat" @click="saveItem">保存</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <v-dialog v-model="maintenanceDialog" max-width="420">
      <v-card>
        <v-card-title>添加房间维护</v-card-title>
        <v-card-text>
          <v-select v-model="maintenanceForm.roomId" :items="rooms" item-title="roomNumber" item-value="id"
            label="房间" variant="outlined" density="comfortable" />
          <v-text-field v-model="maintenanceForm.startDate" label="开始日期" type="date" variant="outlined" density="comfortable" />
          <v-text-field v-model="maintenanceForm.endDate" label="结束日期" type="date" variant="outlined" density="comfortable" />
          <v-text-field v-model="maintenanceForm.reason" label="维护原因" variant="outlined" density="comfortable" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="maintenanceDialog = false">取消</v-btn>
          <v-btn color="warning" variant="flat" @click="saveMaintenance">保存</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { api } from '../api'

const tab = ref('rooms')
const rooms = ref([])
const roomTypes = ref([])
const cleaners = ref([])
const templates = ref([])
const items = ref([])
const maintenances = ref([])
const openedPanels = ref([])

const roomDialog = ref(false)
const roomForm = ref({})
const cleanerDialog = ref(false)
const cleanerForm = ref({})
const templateDialog = ref(false)
const templateForm = ref({})
const itemDialog = ref(false)
const itemForm = ref({ templateId: null, content: '', sortOrder: 0 })
const maintenanceDialog = ref(false)
const maintenanceForm = ref({})

const templateOptions = ref([])

function typeName(id) { return roomTypes.value.find(t => t.id === id)?.name || '-' }
function roomLabel(id) { const r = rooms.value.find(x => x.id === id); return r ? `${r.roomNumber} ${r.name}` : '-' }
function itemsByTemplate(tid) { return items.value.filter(i => i.templateId === tid) }

async function loadAll() {
  try {
    const [r, t, c, tp, m] = await Promise.all([
      api.rooms.list(), api.rooms.types(), api.cleaners.list(),
      api.checklistTemplates.list(), api.maintenance.list()
    ])
    rooms.value = r
    roomTypes.value = t
    cleaners.value = c
    templates.value = tp
    maintenances.value = m
    const allItems = await Promise.all(tp.map(x => api.checklistTemplates.items(x.id)))
    items.value = allItems.flat()
  } catch (e) {
    console.error(e)
  }
}

function openRoom(r) {
  roomForm.value = r ? { ...r } : { roomNumber: '', name: '', roomTypeId: roomTypes.value[0]?.id, floor: '', checklistTemplateId: null, active: true }
  templateOptions.value = templates.value
  roomDialog.value = true
}
async function saveRoom() {
  try {
    if (roomForm.value.id) await api.rooms.update(roomForm.value.id, roomForm.value)
    else await api.rooms.create(roomForm.value)
    roomDialog.value = false
    await loadAll()
  } catch (e) { alert(e.message) }
}
async function deleteRoom(r) {
  if (!confirm(`确定删除房间 ${r.roomNumber}？`)) return
  try { await api.rooms.remove(r.id); await loadAll() } catch (e) { alert(e.message) }
}

function openCleaner(c) {
  cleanerForm.value = c ? { ...c } : { name: '', phone: '', color: '#1976d2', active: true }
  cleanerDialog.value = true
}
async function saveCleaner() {
  try {
    if (cleanerForm.value.id) await api.cleaners.update(cleanerForm.value.id, cleanerForm.value)
    else await api.cleaners.create(cleanerForm.value)
    cleanerDialog.value = false
    await loadAll()
  } catch (e) { alert(e.message) }
}
async function deleteCleaner(c) {
  if (!confirm(`确定删除保洁员 ${c.name}？`)) return
  try { await api.cleaners.remove(c.id); await loadAll() } catch (e) { alert(e.message) }
}

function openTemplate(t) {
  templateForm.value = t ? { ...t } : { name: '', roomTypeId: null }
  templateDialog.value = true
}
async function saveTemplate() {
  try {
    if (templateForm.value.id) await api.checklistTemplates.update(templateForm.value.id, templateForm.value)
    else await api.checklistTemplates.create(templateForm.value)
    templateDialog.value = false
    await loadAll()
  } catch (e) { alert(e.message) }
}

function openItem(t) {
  itemForm.value = { templateId: t.id, content: '', sortOrder: itemsByTemplate(t.id).length + 1 }
  itemDialog.value = true
}
async function saveItem() {
  try {
    await api.checklistTemplates.addItem(itemForm.value.templateId, itemForm.value)
    itemDialog.value = false
    await loadAll()
  } catch (e) { alert(e.message) }
}
async function deleteItem(item) {
  if (!confirm('确定删除该检查项？')) return
  try { await api.checklistTemplates.removeItem(item.id); await loadAll() } catch (e) { alert(e.message) }
}

function openMaintenance() {
  maintenanceForm.value = { roomId: rooms.value[0]?.id, startDate: '', endDate: '', reason: '' }
  maintenanceDialog.value = true
}
async function saveMaintenance() {
  try {
    await api.maintenance.create(maintenanceForm.value)
    maintenanceDialog.value = false
    await loadAll()
  } catch (e) { alert(e.message) }
}
async function deleteMaintenance(m) {
  if (!confirm('确定删除该维护记录？')) return
  try { await api.maintenance.remove(m.id); await loadAll() } catch (e) { alert(e.message) }
}

onMounted(loadAll)
</script>

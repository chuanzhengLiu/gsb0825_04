<template>
  <div class="page-container checklist-page">
    <v-card rounded="lg" class="mx-auto" max-width="640">
      <v-card-title class="d-flex align-center">
        <v-btn icon variant="text" @click="$router.back()" class="mr-2"><v-icon>mdi-arrow-left</v-icon></v-btn>
        <div>
          <div class="text-subtitle-1 font-weight-bold">清洁检查清单</div>
          <div class="text-caption text-medium-emphasis">任务编号：{{ task?.taskNo }} · 请逐项检查确认</div>
        </div>
        <v-spacer />
        <v-chip v-if="checklist.completed" color="success" variant="flat" label class="white--text" prepend-icon="mdi-check-all">
          已全部完成
        </v-chip>
      </v-card-title>
      <v-divider />

      <v-card-text v-if="task" class="pa-4">
        <v-row dense class="mb-3">
          <v-col cols="6">
            <div class="text-caption text-medium-emphasis">房间</div>
            <div class="font-weight-medium">{{ roomLabel }}</div>
          </v-col>
          <v-col cols="6">
            <div class="text-caption text-medium-emphasis">计划日期</div>
            <div class="font-weight-medium">{{ task.scheduledDate }}</div>
          </v-col>
        </v-row>

        <v-divider class="mb-3" />

        <div v-if="checklist.items?.length">
          <div v-for="item in checklist.items" :key="item.id"
            class="checklist-item d-flex align-center pa-3 mb-2"
            :class="{ checked: item.checked }"
            @click="toggle(item)">
            <v-checkbox-btn :model-value="item.checked" color="success" hide-details class="mt-0" />
            <div class="ml-2 flex-grow-1">
              <div class="text-body-2" :class="{ 'text-decoration-line-through text-medium-emphasis': item.checked }">
                {{ item.content }}
              </div>
              <div class="text-caption text-medium-emphasis" v-if="item.checkedAt">{{ item.checkedAt }}</div>
            </div>
            <v-icon v-if="item.checked" color="success">mdi-check-circle</v-icon>
          </div>
        </div>

        <div class="d-flex align-center mt-4">
          <v-btn color="warning" prepend-icon="mdi-alert-circle" variant="tonal" @click="reportDialog = true">
            上报房务异常
          </v-btn>
          <v-spacer />
          <v-btn color="primary" prepend-icon="mdi-flag" variant="flat"
            v-if="task.status !== 'COMPLETED'" @click="startWork">
            {{ task.status === 'IN_PROGRESS' ? '继续清洁' : '开始清洁' }}
          </v-btn>
          <v-btn color="success" prepend-icon="mdi-check-circle" variant="flat"
            v-if="checklist.completed && task.status === 'COMPLETED'" disabled>
            已完成
          </v-btn>
        </div>
      </v-card-text>
    </v-card>

    <v-dialog v-model="reportDialog" max-width="420">
      <v-card>
        <v-card-title>上报房务异常</v-card-title>
        <v-card-text>
          <v-select v-model="exceptionForm.type" :items="exceptionTypes" label="异常类型"
            variant="outlined" density="comfortable" />
          <v-textarea v-model="exceptionForm.description" label="异常描述" variant="outlined"
            density="comfortable" rows="3" />
          <div class="text-caption text-medium-emphasis mb-1 mt-2">现场照片（手机可直接拍照）</div>
          <PhotoUpload v-model="exceptionForm.photoUrl" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn @click="reportDialog = false">取消</v-btn>
          <v-btn color="error" variant="flat" @click="submitException">提交上报</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'
import PhotoUpload from '../components/PhotoUpload.vue'

const route = useRoute()
const router = useRouter()
const taskId = computed(() => route.params.taskId)
const task = ref(null)
const checklist = ref({ items: [] })
const rooms = ref([])
const reportDialog = ref(false)
const exceptionForm = ref({ type: 'PLUMBING', description: '', photoUrl: '' })

const exceptionTypes = ['PLUMBING', 'ELECTRICAL', 'FURNITURE', 'APPLIANCE', 'CLEANLINESS', 'OTHER']
const exceptionTypeLabels = {
  PLUMBING: '水管卫浴', ELECTRICAL: '电路电器', FURNITURE: '家具损坏',
  APPLIANCE: '家电故障', CLEANLINESS: '清洁问题', OTHER: '其他'
}

const roomLabel = computed(() => {
  const r = rooms.value.find(x => x.id === task.value?.roomId)
  return r ? `${r.roomNumber} ${r.name}` : '-'
})

async function load() {
  try {
    const [t, c, r] = await Promise.all([
      api.cleaning.get(taskId.value),
      api.checklists.getByTask(taskId.value),
      api.rooms.list()
    ])
    task.value = t
    checklist.value = c
    rooms.value = r
  } catch (e) {
    alert(e.message)
  }
}

async function toggle(item) {
  try {
    checklist.value = await api.checklists.toggleItem(item.id, !item.checked)
    if (checklist.value.completed) {
      await load()
    }
  } catch (e) {
    alert(e.message)
  }
}

async function startWork() {
  try {
    if (task.value.status === 'PENDING' || task.value.status === 'ASSIGNED') {
      await api.cleaning.updateStatus(task.value.id, 'IN_PROGRESS')
    }
    await load()
  } catch (e) {
    alert(e.message)
  }
}

async function submitException() {
  try {
    await api.exceptions.create({
      roomId: task.value.roomId,
      taskId: task.value.id,
      type: exceptionForm.value.type,
      description: exceptionForm.value.description,
      photoUrl: exceptionForm.value.photoUrl
    })
    reportDialog.value = false
    exceptionForm.value = { type: 'PLUMBING', description: '', photoUrl: '' }
    alert('异常已上报，将通知维修处理')
  } catch (e) {
    alert(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.checklist-page {
  max-width: 700px;
}
.checklist-item {
  border: 1px solid #E0E0E0;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.15s;
}
.checklist-item:hover {
  border-color: #43A047;
  background: #F1F8E9;
}
.checklist-item.checked {
  background: #F1F8E9;
  border-color: #A5D6A7;
}
</style>

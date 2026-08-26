<template>
  <div>
    <div class="d-flex align-center mb-4">
      <h2 class="text-h6">房务异常上报</h2>
      <v-spacer />
      <v-btn color="primary" @click="dialog = true"><v-icon start>mdi-camera</v-icon>上报异常</v-btn>
    </div>

    <v-alert v-if="error" type="error" class="mb-4" closable @click:close="error = ''">{{ error }}</v-alert>

    <v-row>
      <v-col v-for="issue in issues" :key="issue.id" cols="12" sm="6" md="4">
        <v-card>
          <v-img v-if="issue.photoPath" :src="`/uploads/${issue.photoPath}`" height="160" cover />
          <v-card-title class="text-subtitle-1">
            {{ roomMap[issue.roomId]?.name || ('房间#' + issue.roomId) }}
          </v-card-title>
          <v-card-text>
            <div>{{ issue.description }}</div>
            <div class="text-caption text-grey mt-1">上报人：{{ issue.reporter || '—' }}</div>
            <v-chip size="small" :color="ISSUE_STATUS[issue.status]?.color" class="mt-2">
              {{ ISSUE_STATUS[issue.status]?.label }}
            </v-chip>
          </v-card-text>
          <v-card-actions v-if="issue.status !== 'RESOLVED'">
            <v-spacer />
            <v-btn variant="text" color="success" @click="resolve(issue)">标记已解决</v-btn>
          </v-card-actions>
        </v-card>
      </v-col>
      <v-col v-if="!issues.length" cols="12">
        <v-alert type="info" variant="tonal">暂无异常上报</v-alert>
      </v-col>
    </v-row>

    <v-dialog v-model="dialog" max-width="480">
      <v-card>
        <v-card-title>上报房务异常</v-card-title>
        <v-card-text>
          <v-select v-model="form.roomId" :items="rooms" item-title="name" item-value="id" label="房间" />
          <v-text-field v-model="form.reporter" label="上报人（保洁员）" />
          <v-textarea v-model="form.description" label="异常描述" rows="3" />
          <v-file-input v-model="form.photo" label="拍照上传" accept="image/*" prepend-icon="mdi-camera" />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="dialog = false">取消</v-btn>
          <v-btn color="primary" :loading="saving" @click="submit">提交</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import api from '../api'
import { ISSUE_STATUS } from '../constants'

const issues = ref([])
const rooms = ref([])
const dialog = ref(false)
const saving = ref(false)
const error = ref('')
const form = reactive({ roomId: null, reporter: '', description: '', photo: null })

const roomMap = computed(() => Object.fromEntries(rooms.value.map(r => [r.id, r])))

async function load() {
  try {
    const [is, rm] = await Promise.all([api.get('/issues'), api.get('/rooms')])
    issues.value = is.data
    rooms.value = rm.data
  } catch (e) {
    error.value = e.response?.data?.message || '加载失败'
  }
}

async function submit() {
  if (!form.roomId || !form.description) {
    error.value = '请填写房间和异常描述'
    return
  }
  saving.value = true
  error.value = ''
  try {
    const fd = new FormData()
    fd.append('roomId', form.roomId)
    if (form.reporter) fd.append('reporter', form.reporter)
    fd.append('description', form.description)
    const file = Array.isArray(form.photo) ? form.photo[0] : form.photo
    if (file) fd.append('photo', file)
    await api.post('/issues', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    dialog.value = false
    Object.assign(form, { roomId: null, reporter: '', description: '', photo: null })
    await load()
  } catch (e) {
    error.value = e.response?.data?.message || '提交失败'
  } finally {
    saving.value = false
  }
}

async function resolve(issue) {
  await api.post(`/issues/${issue.id}/resolve`)
  await load()
}

onMounted(load)
</script>

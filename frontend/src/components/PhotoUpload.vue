<template>
  <div class="photo-upload">
    <input
      ref="cameraInput"
      type="file"
      accept="image/*"
      capture="environment"
      class="d-none"
      @change="onFileChange"
    />
    <input
      ref="albumInput"
      type="file"
      accept="image/*"
      class="d-none"
      @change="onFileChange"
    />

    <div v-if="modelValue" class="preview-wrapper">
      <v-img :src="modelValue" max-height="220" cover rounded class="preview-img" />
      <v-btn
        icon="mdi-close-circle"
        size="small"
        color="white"
        variant="flat"
        class="remove-btn"
        @click="remove"
      />
    </div>

    <div v-else class="upload-actions d-flex flex-wrap ga-2">
      <v-btn
        color="primary"
        variant="tonal"
        prepend-icon="mdi-camera"
        :loading="uploading"
        @click="triggerCamera"
      >
        拍照上传
      </v-btn>
      <v-btn
        color="secondary"
        variant="tonal"
        prepend-icon="mdi-image"
        :loading="uploading"
        @click="triggerAlbum"
      >
        从相册选择
      </v-btn>
    </div>

    <div v-if="uploading" class="text-caption text-medium-emphasis mt-2">
      正在上传，请稍候...
    </div>
    <div v-if="errorMsg" class="text-caption text-error mt-1">{{ errorMsg }}</div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { api } from '../api'

const props = defineProps({
  modelValue: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue', 'uploaded'])

const cameraInput = ref(null)
const albumInput = ref(null)
const uploading = ref(false)
const errorMsg = ref('')

function triggerCamera() {
  errorMsg.value = ''
  cameraInput.value?.click()
}
function triggerAlbum() {
  errorMsg.value = ''
  albumInput.value?.click()
}

async function onFileChange(e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return
  if (!file.type.startsWith('image/')) {
    errorMsg.value = '请选择图片文件'
    return
  }
  if (file.size > 10 * 1024 * 1024) {
    errorMsg.value = '图片不能超过 10MB'
    return
  }
  uploading.value = true
  errorMsg.value = ''
  try {
    const res = await api.upload.photo(file)
    emit('update:modelValue', res.url)
    emit('uploaded', res.url)
  } catch (err) {
    errorMsg.value = err.message || '上传失败'
  } finally {
    uploading.value = false
  }
}

function remove() {
  emit('update:modelValue', '')
}
</script>

<style scoped>
.photo-upload {
  width: 100%;
}
.preview-wrapper {
  position: relative;
  display: inline-block;
  max-width: 100%;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #e0e0e0;
}
.remove-btn {
  position: absolute;
  top: 6px;
  right: 6px;
  background: rgba(0, 0, 0, 0.5);
}
.ga-2 { gap: 8px; }
</style>

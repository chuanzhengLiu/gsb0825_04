<script setup>
import { taskStatus } from '../utils/dicts'

defineProps({
  task: { type: Object, required: true },
  dragging: Boolean,
})
const emit = defineEmits(['dragstart', 'dragend', 'start', 'complete'])
</script>

<template>
  <div
    class="task-card"
    :class="{ dragging }"
    draggable="true"
    @dragstart="emit('dragstart', $event, task)"
    @dragend="emit('dragend')"
  >
    <div class="d-flex align-center">
      <span class="font-weight-medium">{{ task.roomName || `房间#${task.roomId}` }}</span>
      <v-chip class="ml-auto" size="x-small" :color="taskStatus(task.status).color" label>
        {{ taskStatus(task.status).text }}
      </v-chip>
    </div>
    <div v-if="task.bookingId" class="text-caption text-medium-emphasis">关联订单 #{{ task.bookingId }}</div>
    <div v-if="task.note" class="text-caption text-medium-emphasis">{{ task.note }}</div>
    <div v-if="task.status === 'ASSIGNED' || task.status === 'IN_PROGRESS'" class="d-flex ga-2 mt-2">
      <v-btn
        v-if="task.status === 'ASSIGNED'"
        size="x-small"
        color="orange"
        variant="elevated"
        @click="emit('start', task)"
      >开始清洁</v-btn>
      <v-btn
        v-if="task.status === 'IN_PROGRESS'"
        size="x-small"
        color="green"
        variant="elevated"
        @click="emit('complete', task)"
      >完成清洁</v-btn>
    </div>
  </div>
</template>

<style scoped>
.task-card {
  background: #fff;
  border-radius: 8px;
  padding: 8px 10px;
  margin-bottom: 8px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.12);
  cursor: grab;
  user-select: none;
}
.task-card.dragging {
  opacity: 0.5;
}
</style>

<script setup>
defineProps({
  modelValue: Boolean,
  title: { type: String, default: '确认操作' },
  text: { type: String, default: '' },
})
const emit = defineEmits(['update:modelValue', 'confirm'])

function close() { emit('update:modelValue', false) }
function ok() { emit('confirm'); close() }
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="420" @update:model-value="emit('update:modelValue', $event)">
    <v-card>
      <v-card-title>{{ title }}</v-card-title>
      <v-card-text>{{ text }}</v-card-text>
      <v-card-actions>
        <v-spacer />
        <v-btn variant="text" @click="close">取消</v-btn>
        <v-btn color="error" variant="elevated" @click="ok">确认</v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

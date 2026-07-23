<template>
  <el-dialog
    :model-value="modelValue"
    title="附件预览"
    width="80%"
    top="5vh"
    @update:model-value="$emit('update:modelValue', $event)"
  >
    <iframe v-if="previewUrl" :src="previewUrl" class="preview-frame" />
    <el-empty v-else description="无可预览的附件" />
  </el-dialog>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  modelValue: Boolean,
  filePath: { type: String, default: '' }
})

defineEmits(['update:modelValue'])

const previewUrl = computed(() => props.filePath.replace('/download/', '/preview/'))
</script>

<style scoped>
.preview-frame {
  width: 100%;
  height: 70vh;
  border: 0;
}
</style>

<template>
  <div class="flex flex-col items-center justify-center rounded-md border border-dashed border-slate-300 bg-white px-6 py-12 text-center">
    <el-icon class="mb-3 text-3xl text-slate-400"><component :is="icon" /></el-icon>
    <div class="text-base font-medium text-slate-800">{{ title }}</div>
    <div v-if="description" class="mt-1 max-w-md text-sm text-slate-500">{{ description }}</div>
  </div>
</template>

<script setup lang="ts">
import { Box } from '@element-plus/icons-vue'
import type { Component } from 'vue'

withDefaults(defineProps<{
  title: string
  description?: string
  icon?: Component
}>(), {
  description: '',
  icon: () => Box
})
</script>

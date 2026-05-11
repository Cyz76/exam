<template>
  <div class="page-shell">
    <div class="mb-5">
      <h2 class="section-title">仪表盘</h2>
      <p class="muted mt-1">考试、题库、用户和成绩概览。</p>
    </div>

    <el-skeleton v-if="loading" :rows="6" animated />
    <div v-else class="grid gap-4 sm:grid-cols-2 xl:grid-cols-5">
      <div v-for="card in cards" :key="card.label" class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
        <div class="text-sm text-slate-500">{{ card.label }}</div>
        <div class="mt-3 text-3xl font-semibold text-slate-900">{{ card.value }}</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { dashboardStatsApi } from '../../api/stats'
import type { DashboardStats } from '../../types/api'

const loading = ref(false)
const stats = ref<DashboardStats | null>(null)

const cards = computed(() => [
  { label: '用户数', value: stats.value?.userCount ?? 0 },
  { label: '考试数', value: stats.value?.examCount ?? 0 },
  { label: '活跃考试', value: stats.value?.activeExamCount ?? 0 },
  { label: '题目数', value: stats.value?.questionCount ?? 0 },
  { label: '平均分', value: stats.value?.averageScore ?? 0 }
])

onMounted(async () => {
  loading.value = true
  try {
    stats.value = await dashboardStatsApi()
  } finally {
    loading.value = false
  }
})
</script>

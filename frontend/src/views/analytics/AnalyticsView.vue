<template>
  <div class="analytics-page">
    <section class="analytics-hero">
      <div class="min-w-0">
        <div class="flex flex-wrap items-center gap-2">
          <el-tag effect="dark" type="success">{{ roleTitle }}</el-tag>
          <el-tag effect="plain">成绩统计</el-tag>
        </div>
        <h1 class="mt-4 text-3xl font-semibold text-slate-950">考试成绩分析看板</h1>
        <p class="mt-2 max-w-3xl text-sm leading-6 text-slate-600">
          汇总考试、题库、参与人数、平均分、及格率和题目得分率，帮助教师和管理员快速判断考试质量与学生掌握情况。
        </p>
      </div>
      <div class="flex w-full flex-col gap-3 lg:w-[420px]">
        <el-select v-model="selectedExamId" filterable placeholder="选择考试查看明细" @change="loadExamStats">
          <el-option v-for="exam in exams" :key="exam.id" :label="exam.name" :value="exam.id" />
        </el-select>
        <div class="grid grid-cols-2 gap-3">
          <div class="rounded-md bg-white/70 p-3">
            <div class="text-xs text-slate-500">当前考试</div>
            <div class="mt-1 truncate text-sm font-semibold text-slate-900">{{ currentExam?.name || '暂无考试' }}</div>
          </div>
          <div class="rounded-md bg-white/70 p-3">
            <div class="text-xs text-slate-500">考试状态</div>
            <div class="mt-1 text-sm font-semibold text-slate-900">{{ currentExam ? examStatusLabel(currentExam.status) : '-' }}</div>
          </div>
        </div>
      </div>
    </section>

    <section class="mt-5 grid gap-4 sm:grid-cols-2 xl:grid-cols-5">
      <div v-for="card in overviewCards" :key="card.label" class="metric-card">
        <div class="flex items-start justify-between gap-3">
          <div>
            <div class="text-sm text-slate-500">{{ card.label }}</div>
            <div class="mt-2 text-3xl font-semibold" :class="card.valueClass">{{ card.value }}</div>
          </div>
          <div class="flex h-11 w-11 items-center justify-center rounded-md" :class="card.iconClass">
            <component :is="card.icon" class="h-6 w-6" />
          </div>
        </div>
        <div class="mt-3 text-xs text-slate-500">{{ card.note }}</div>
      </div>
    </section>

    <section class="mt-5 grid gap-4 xl:grid-cols-[minmax(0,1fr)_380px]">
      <div class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
        <div class="mb-5 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h2 class="text-xl font-semibold text-slate-900">{{ examStats?.examName || '考试明细' }}</h2>
            <p class="mt-1 text-sm text-slate-500">平均分、及格率与题目得分率综合展示</p>
          </div>
          <el-button :icon="Refresh" :loading="loading" @click="reload">刷新数据</el-button>
        </div>

        <el-skeleton v-if="loading" :rows="8" animated />
        <div v-else-if="examStats" class="grid gap-5 2xl:grid-cols-[360px_minmax(0,1fr)]">
          <div class="rounded-md bg-slate-50 p-5">
            <div class="grid gap-4 sm:grid-cols-3 2xl:grid-cols-1">
              <div class="text-center">
                <div class="ring-chart mx-auto" :style="ringStyle(passRateNumber, '#10b981')">
                  <div class="ring-inner">
                    <strong>{{ passRateNumber }}%</strong>
                    <span>及格率</span>
                  </div>
                </div>
              </div>
              <div class="rounded-md bg-white p-4">
                <div class="text-sm text-slate-500">平均分</div>
                <div class="mt-2 text-3xl font-semibold text-blue-700">{{ examStats.averageScore || 0 }}</div>
                <el-progress class="mt-3" :percentage="averageScoreRate" :stroke-width="10" />
              </div>
              <div class="rounded-md bg-white p-4">
                <div class="text-sm text-slate-500">参与人数</div>
                <div class="mt-2 text-3xl font-semibold text-slate-900">{{ examStats.participantCount }}</div>
                <div class="mt-3 text-xs text-slate-500">已有成绩记录的学生人数</div>
              </div>
            </div>
          </div>

          <div class="min-w-0 rounded-md border border-slate-200 p-5">
            <div class="mb-4 flex items-center justify-between">
              <h3 class="text-base font-semibold text-slate-900">题目得分率分布</h3>
              <el-tag effect="plain">{{ questionRows.length }} 题</el-tag>
            </div>
            <div v-if="questionRows.length" class="space-y-3">
              <div v-for="bucket in accuracyBuckets" :key="bucket.label">
                <div class="mb-1 flex items-center justify-between text-sm">
                  <span class="text-slate-600">{{ bucket.label }}</span>
                  <span class="font-medium text-slate-900">{{ bucket.count }} 题</span>
                </div>
                <div class="h-3 overflow-hidden rounded bg-slate-100">
                  <div class="h-full rounded" :class="bucket.class" :style="{ width: `${bucket.percent}%` }" />
                </div>
              </div>
            </div>
            <div v-else class="rounded-md border border-dashed border-slate-300 bg-slate-50 py-12 text-center text-sm text-slate-500">
              暂无题目统计数据
            </div>
          </div>
        </div>
        <div v-else class="rounded-md border border-dashed border-slate-300 bg-slate-50 py-14 text-center text-sm text-slate-500">
          暂无可分析的考试，请先创建并发布考试。
        </div>
      </div>

      <aside class="space-y-4">
        <section class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
          <h3 class="text-base font-semibold text-slate-900">考试概览</h3>
          <div class="mt-4 space-y-3">
            <div v-for="item in examSummary" :key="item.label" class="flex items-center justify-between rounded-md bg-slate-50 px-3 py-3">
              <span class="text-sm text-slate-600">{{ item.label }}</span>
              <strong class="text-slate-900">{{ item.value }}</strong>
            </div>
          </div>
        </section>

        <section class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
          <h3 class="text-base font-semibold text-slate-900">分析建议</h3>
          <div class="mt-4 space-y-3 text-sm leading-6 text-slate-600">
            <p v-for="tip in insightTips" :key="tip" class="rounded-md bg-slate-50 p-3">{{ tip }}</p>
          </div>
        </section>
      </aside>
    </section>

    <section class="mt-5 rounded-md border border-slate-200 bg-white p-5 shadow-sm">
      <div class="mb-5 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 class="text-xl font-semibold text-slate-900">题目得分率排行</h2>
          <p class="mt-1 text-sm text-slate-500">用于识别高失分题、命题难度和知识薄弱点</p>
        </div>
        <el-segmented v-model="rankingMode" :options="rankingOptions" />
      </div>

      <div v-if="rankedQuestions.length" class="grid gap-3 lg:grid-cols-2">
        <article v-for="item in rankedQuestions" :key="item.questionId" class="question-rank">
          <div class="flex items-start justify-between gap-4">
            <div class="min-w-0">
              <div class="line-clamp-2 text-sm font-medium leading-6 text-slate-900">{{ item.stem || '题目已删除' }}</div>
              <div class="mt-2 text-xs text-slate-500">作答人数：{{ item.answerCount }}</div>
            </div>
            <div class="shrink-0 text-right">
              <div class="text-xl font-semibold" :class="accuracyColor(item.accuracyRate)">{{ Number(item.accuracyRate || 0) }}%</div>
              <div class="mt-1 text-xs text-slate-500">得分率</div>
            </div>
          </div>
          <el-progress class="mt-3" :percentage="Number(item.accuracyRate || 0)" :stroke-width="10" :status="progressStatus(item.accuracyRate)" />
        </article>
      </div>
      <div v-else class="rounded-md border border-dashed border-slate-300 bg-slate-50 py-14 text-center text-sm text-slate-500">
        当前考试暂无题目得分率记录
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Collection, DataAnalysis, Files, Refresh, TrendCharts, User } from '@element-plus/icons-vue'
import { examsPageApi } from '../../api/exams'
import { dashboardStatsApi, examStatsApi } from '../../api/stats'
import { useAuthStore } from '../../stores/auth'
import type { DashboardStats, Exam, ExamStats, QuestionAccuracy } from '../../types/api'

const auth = useAuthStore()
const loading = ref(false)
const stats = ref<DashboardStats | null>(null)
const exams = ref<Exam[]>([])
const selectedExamId = ref<number>()
const examStats = ref<ExamStats | null>(null)
const rankingMode = ref<'LOW' | 'HIGH'>('LOW')

const rankingOptions = [
  { label: '低分题', value: 'LOW' },
  { label: '高分题', value: 'HIGH' }
]

const roleTitle = computed(() => auth.hasRole('ADMIN') ? '管理员视图' : '教师视图')
const currentExam = computed(() => exams.value.find(item => item.id === selectedExamId.value))
const questionRows = computed(() => examStats.value?.questionAccuracy || [])
const passRateNumber = computed(() => Number(examStats.value?.passRate || 0))
const averageScoreRate = computed(() => Math.min(100, Number(examStats.value?.averageScore || 0)))

const overviewCards = computed(() => [
  {
    label: '用户总数',
    value: stats.value?.userCount ?? 0,
    note: '系统内学生、教师、管理员账号',
    icon: User,
    iconClass: 'bg-blue-50 text-blue-700',
    valueClass: 'text-blue-700'
  },
  {
    label: '考试总数',
    value: stats.value?.examCount ?? 0,
    note: '包含草稿、已发布和已结束考试',
    icon: Files,
    iconClass: 'bg-teal-50 text-teal-700',
    valueClass: 'text-teal-700'
  },
  {
    label: '活跃考试',
    value: stats.value?.activeExamCount ?? 0,
    note: '当前时间可参加的考试',
    icon: DataAnalysis,
    iconClass: 'bg-emerald-50 text-emerald-700',
    valueClass: 'text-emerald-700'
  },
  {
    label: '题库题量',
    value: stats.value?.questionCount ?? 0,
    note: '公共题库与教师私有题库合计',
    icon: Collection,
    iconClass: 'bg-amber-50 text-amber-700',
    valueClass: 'text-amber-700'
  },
  {
    label: '全局平均分',
    value: stats.value?.averageScore ?? 0,
    note: '基于所有已生成成绩计算',
    icon: TrendCharts,
    iconClass: 'bg-slate-100 text-slate-700',
    valueClass: 'text-slate-900'
  }
])

const examSummary = computed(() => [
  { label: '考试名称', value: examStats.value?.examName || '-' },
  { label: '参与人数', value: examStats.value?.participantCount ?? 0 },
  { label: '平均分', value: examStats.value?.averageScore ?? 0 },
  { label: '及格率', value: `${examStats.value?.passRate ?? 0}%` },
  { label: '统计题量', value: questionRows.value.length }
])

const accuracyBuckets = computed(() => {
  const buckets = [
    { label: '优秀掌握 80%-100%', min: 80, max: 100, class: 'bg-emerald-500' },
    { label: '基本掌握 60%-79%', min: 60, max: 79.999, class: 'bg-blue-500' },
    { label: '需要巩固 40%-59%', min: 40, max: 59.999, class: 'bg-amber-500' },
    { label: '薄弱题目 0%-39%', min: 0, max: 39.999, class: 'bg-rose-500' }
  ]
  const total = Math.max(questionRows.value.length, 1)
  return buckets.map(bucket => {
    const count = questionRows.value.filter(item => {
      const rate = Number(item.accuracyRate || 0)
      return rate >= bucket.min && rate <= bucket.max
    }).length
    return { ...bucket, count, percent: Math.round((count / total) * 100) }
  })
})

const rankedQuestions = computed(() => {
  const rows = [...questionRows.value]
  rows.sort((a, b) => {
    const diff = Number(a.accuracyRate || 0) - Number(b.accuracyRate || 0)
    return rankingMode.value === 'LOW' ? diff : -diff
  })
  return rows.slice(0, 8)
})

const insightTips = computed(() => {
  if (!examStats.value) return ['请选择一场考试查看分析建议。']
  const tips: string[] = []
  if (passRateNumber.value < 60) tips.push('当前考试及格率偏低，建议复盘试卷难度、课程覆盖范围和学生薄弱章节。')
  else tips.push('当前考试及格率处于可接受区间，可继续关注低得分题目的知识点分布。')
  const lowCount = questionRows.value.filter(item => Number(item.accuracyRate || 0) < 40).length
  if (lowCount > 0) tips.push(`共有 ${lowCount} 道题得分率低于 40%，适合作为后续讲评和补充练习重点。`)
  if (Number(examStats.value.participantCount || 0) === 0) tips.push('当前考试暂无学生成绩，发布考试后可在此查看趋势。')
  return tips
})

async function reload() {
  loading.value = true
  try {
    stats.value = await dashboardStatsApi()
    const page = await examsPageApi({ page: 1, size: 100 })
    exams.value = page.records
    if (!selectedExamId.value) selectedExamId.value = exams.value[0]?.id
    await loadExamStats()
  } finally {
    loading.value = false
  }
}

async function loadExamStats() {
  if (!selectedExamId.value) {
    examStats.value = null
    return
  }
  examStats.value = await examStatsApi(selectedExamId.value)
}

function ringStyle(value: number, color: string) {
  const percent = Math.min(100, Math.max(0, value))
  return {
    background: `conic-gradient(${color} ${percent}%, #e2e8f0 ${percent}% 100%)`
  }
}

function accuracyColor(value: number) {
  const rate = Number(value || 0)
  if (rate >= 80) return 'text-emerald-700'
  if (rate >= 60) return 'text-blue-700'
  if (rate >= 40) return 'text-amber-600'
  return 'text-rose-600'
}

function progressStatus(value: number) {
  const rate = Number(value || 0)
  if (rate >= 80) return 'success'
  if (rate < 40) return 'exception'
  return undefined
}

function examStatusLabel(status: string) {
  const map: Record<string, string> = {
    DRAFT: '草稿',
    PUBLISHED: '已发布',
    ENDED: '已结束'
  }
  return map[status] || status
}

onMounted(reload)
</script>

<style scoped>
.analytics-page {
  width: 100%;
  min-height: calc(100vh - 64px);
  overflow-x: hidden;
  background:
    radial-gradient(circle at 0% 0%, rgba(20, 184, 166, 0.12), transparent 30%),
    radial-gradient(circle at 100% 2%, rgba(59, 130, 246, 0.12), transparent 28%),
    #f1f5f9;
  padding: 20px 24px;
}

.analytics-hero {
  display: flex;
  gap: 24px;
  align-items: stretch;
  justify-content: space-between;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.86);
  padding: 24px;
  box-shadow: 0 18px 42px rgba(15, 23, 42, 0.07);
  backdrop-filter: blur(18px);
}

.metric-card,
.question-rank {
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #fff;
  padding: 20px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.05);
}

.ring-chart {
  display: grid;
  width: 180px;
  height: 180px;
  place-items: center;
  border-radius: 50%;
}

.ring-inner {
  display: grid;
  width: 132px;
  height: 132px;
  place-items: center;
  border-radius: 50%;
  background: #fff;
  color: #0f172a;
  text-align: center;
}

.ring-inner strong {
  display: block;
  font-size: 32px;
  line-height: 1;
}

.ring-inner span {
  display: block;
  margin-top: -24px;
  font-size: 12px;
  color: #64748b;
}

.line-clamp-2 {
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

@media (max-width: 1024px) {
  .analytics-page {
    padding: 16px;
  }

  .analytics-hero {
    flex-direction: column;
  }
}
</style>

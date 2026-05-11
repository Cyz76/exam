<template>
  <div class="student-home">
    <section class="w-full px-4 py-6 sm:px-6 lg:px-8 xl:px-10">
      <el-carousel class="overflow-hidden rounded-md shadow-sm" height="380px" indicator-position="outside">
        <el-carousel-item v-for="slide in slides" :key="slide.title">
          <div class="slide-panel" :style="{ backgroundImage: `linear-gradient(90deg, rgba(15,23,42,.78), rgba(15,23,42,.28)), url(${slide.image})` }">
            <div class="max-w-2xl p-8 text-white sm:p-10">
              <el-tag class="mb-4" effect="dark" type="success">{{ slide.tag }}</el-tag>
              <h1 class="text-4xl font-semibold leading-tight">{{ slide.title }}</h1>
              <p class="mt-4 text-base leading-7 text-white/82">{{ slide.description }}</p>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>

      <section class="mt-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <div v-for="card in statCards" :key="card.label" class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
          <div class="flex items-center justify-between gap-3">
            <div>
              <div class="text-sm text-slate-500">{{ card.label }}</div>
              <div class="mt-2 text-3xl font-semibold" :class="card.valueClass">{{ card.value }}</div>
            </div>
            <div class="flex h-10 w-10 items-center justify-center rounded-md" :class="card.iconClass">
              <component :is="card.icon" class="h-5 w-5" />
            </div>
          </div>
          <div class="mt-3 text-xs text-slate-500">{{ card.note }}</div>
        </div>
      </section>

      <section id="exam-list" class="mt-6 scroll-mt-24 grid gap-4 lg:grid-cols-[minmax(0,1fr)_360px]">
        <div class="min-w-0 rounded-md border border-slate-200 bg-white p-5 shadow-sm">
          <div class="mb-5 flex flex-col gap-3 xl:flex-row xl:items-center xl:justify-between">
            <div>
              <h2 class="text-lg font-semibold text-slate-900">已发布考试</h2>
              <p class="mt-1 text-sm text-slate-500">选择可参加考试，进入后系统会自动计时和保存答案。</p>
            </div>
            <div class="flex flex-wrap gap-2">
              <el-input v-model="keyword" clearable class="w-full sm:w-64" placeholder="搜索考试名称" :prefix-icon="Search" />
              <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
            </div>
          </div>

          <el-skeleton v-if="loading" :rows="6" animated />
          <EmptyState v-else-if="filteredExams.length === 0" title="暂无可参加考试" description="当前没有匹配的已发布考试，可以稍后刷新查看。" />
          <div v-else class="grid gap-4 xl:grid-cols-2 2xl:grid-cols-3">
            <article v-for="exam in filteredExams" :key="exam.id" class="exam-card">
              <div class="flex items-start justify-between gap-3">
                <div class="min-w-0">
                  <h3 class="truncate text-lg font-semibold text-slate-900">{{ exam.name }}</h3>
                  <p class="mt-2 line-clamp-2 text-sm leading-6 text-slate-500">{{ exam.description || '暂无考试说明' }}</p>
                </div>
                <el-tag :type="examStatusTag(exam)" effect="plain">{{ examStatusLabel(exam) }}</el-tag>
              </div>

              <div class="mt-5 grid grid-cols-3 gap-3">
                <div class="rounded-md bg-slate-50 p-3">
                  <div class="text-xs text-slate-500">题量</div>
                  <div class="mt-1 text-lg font-semibold text-slate-900">{{ exam.questionCount }}</div>
                </div>
                <div class="rounded-md bg-slate-50 p-3">
                  <div class="text-xs text-slate-500">总分</div>
                  <div class="mt-1 text-lg font-semibold text-slate-900">{{ exam.totalScore }}</div>
                </div>
                <div class="rounded-md bg-slate-50 p-3">
                  <div class="text-xs text-slate-500">时长</div>
                  <div class="mt-1 text-lg font-semibold text-slate-900">{{ exam.durationMinutes }}</div>
                </div>
              </div>

              <div class="mt-4 space-y-2 text-sm text-slate-500">
                <div class="flex items-center gap-2">
                  <Calendar class="h-4 w-4" />
                  <span>{{ formatDate(exam.startTime) }} 至 {{ formatDate(exam.endTime) }}</span>
                </div>
                <div class="flex items-center gap-2">
                  <DocumentChecked class="h-4 w-4" />
                  <span>及格线 {{ exam.passScore }}，提交后客观题自动判分</span>
                </div>
              </div>

              <div class="mt-5 flex items-center justify-between">
                <el-tag effect="plain">{{ exam.paperMode === 'RANDOM' ? '随机组卷' : '固定试卷' }}</el-tag>
                <el-button
                  :type="examActionType(exam)"
                  :plain="Boolean(examScore(exam))"
                  :loading="startingId === exam.id"
                  @click="handleExamAction(exam)"
                >
                  {{ examActionLabel(exam) }}
                  <component :is="examActionIcon(exam)" class="ml-1 h-4 w-4" />
                </el-button>
              </div>
            </article>
          </div>
        </div>

        <aside class="space-y-4">
          <div class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
            <h3 class="text-base font-semibold text-slate-900">学习入口</h3>
            <div class="mt-4 grid gap-2">
              <el-button class="justify-start" :icon="EditPen" @click="scrollToExamList">参加考试</el-button>
              <el-button class="justify-start" :icon="Finished" @click="router.push('/student/scores')">查看成绩</el-button>
              <el-button class="justify-start" :icon="DocumentChecked" @click="showGuide">考试须知</el-button>
            </div>
          </div>

          <div class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
            <h3 class="text-base font-semibold text-slate-900">考试须知</h3>
            <div class="mt-3 space-y-2 text-sm leading-6 text-slate-600">
              <p>1. 进入考试后请注意倒计时，系统会定时自动保存。</p>
              <p>2. 提交后不能继续修改答案，主观题需等待教师阅卷。</p>
              <p>3. 成绩详情中可查看每道题得分、标准答案和教师评语。</p>
            </div>
          </div>
        </aside>
      </section>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { ArrowRight, Calendar, Collection, DocumentChecked, EditPen, Finished, Refresh, Search, TrendCharts, View } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import EmptyState from '../../components/EmptyState.vue'
import { availableExamsApi, startExamApi } from '../../api/studentExam'
import { myScoresApi } from '../../api/scores'
import type { Exam, Score } from '../../types/api'

const router = useRouter()
const loading = ref(false)
const startingId = ref<number | null>(null)
const exams = ref<Exam[]>([])
const scores = ref<Score[]>([])
const keyword = ref('')

const slides = [
  {
    tag: '在线考试',
    title: '随时查看可参加考试',
    description: '学生端聚合已发布考试、考试时间、题量和成绩入口，减少查找成本。',
    image: 'https://images.unsplash.com/photo-1523240795612-9a054b0db644?auto=format&fit=crop&w=1800&q=80'
  },
  {
    tag: '自动保存',
    title: '答题过程更安心',
    description: '系统支持限时答题、自动保存和到时提交，降低网络波动带来的影响。',
    image: 'https://images.unsplash.com/photo-1516321318423-f06f85e504b3?auto=format&fit=crop&w=1800&q=80'
  },
  {
    tag: '成绩反馈',
    title: '批阅后查看逐题结果',
    description: '成绩详情展示得分、标准答案、教师评语和题目解析，方便复盘。',
    image: 'https://images.unsplash.com/photo-1454165804606-c3d57bc86b40?auto=format&fit=crop&w=1800&q=80'
  }
]

const filteredExams = computed(() => {
  const word = keyword.value.trim().toLowerCase()
  if (!word) return exams.value
  return exams.value.filter(exam => `${exam.name} ${exam.description || ''}`.toLowerCase().includes(word))
})

const scoreByExamId = computed(() => {
  return new Map(scores.value.map(score => [score.examId, score]))
})

const nextExam = computed(() => exams.value[0])
const averageDuration = computed(() => {
  if (!exams.value.length) return 0
  return Math.round(exams.value.reduce((sum, exam) => sum + Number(exam.durationMinutes || 0), 0) / exams.value.length)
})

const statCards = computed(() => [
  {
    label: '可参加考试',
    value: exams.value.length,
    note: '当前已发布且在考试时间内',
    icon: Collection,
    iconClass: 'bg-blue-50 text-blue-700',
    valueClass: 'text-blue-700'
  },
  {
    label: '平均时长',
    value: `${averageDuration.value} 分钟`,
    note: '按当前可参加考试计算',
    icon: Calendar,
    iconClass: 'bg-emerald-50 text-emerald-700',
    valueClass: 'text-emerald-700'
  },
  {
    label: '最近截止',
    value: nextExam.value ? formatShortDate(nextExam.value.endTime) : '-',
    note: nextExam.value?.name || '暂无考试',
    icon: DocumentChecked,
    iconClass: 'bg-amber-50 text-amber-700',
    valueClass: 'text-amber-700'
  },
  {
    label: '成绩入口',
    value: '可查看',
    note: '支持逐题结果和教师评语',
    icon: TrendCharts,
    iconClass: 'bg-slate-100 text-slate-700',
    valueClass: 'text-slate-900'
  }
])

async function load() {
  loading.value = true
  try {
    const [examRows, scoreRows] = await Promise.all([availableExamsApi(), myScoresApi()])
    exams.value = examRows
    scores.value = scoreRows
  } finally {
    loading.value = false
  }
}

function examScore(exam: Exam) {
  return scoreByExamId.value.get(exam.id)
}

function examStatusLabel(exam: Exam) {
  const score = examScore(exam)
  if (score?.status === 'PENDING_MANUAL') return '待批阅'
  if (score) return '已完成'
  return '已发布'
}

function examStatusTag(exam: Exam) {
  const score = examScore(exam)
  if (score?.status === 'PENDING_MANUAL') return 'warning'
  if (score) return 'success'
  return 'primary'
}

function examActionLabel(exam: Exam) {
  const score = examScore(exam)
  if (score?.status === 'PENDING_MANUAL') return '查看提交'
  if (score) return '查看成绩'
  return '进入考试'
}

function examActionType(exam: Exam) {
  const score = examScore(exam)
  if (score?.status === 'PENDING_MANUAL') return 'warning'
  if (score) return 'success'
  return 'primary'
}

function examActionIcon(exam: Exam) {
  return examScore(exam) ? View : ArrowRight
}

function handleExamAction(exam: Exam) {
  const score = examScore(exam)
  if (score) {
    router.push({ path: '/student/scores', query: { recordId: score.recordId } })
    return
  }
  start(exam.id)
}

async function start(examId: number) {
  startingId.value = examId
  try {
    const record = await startExamApi(examId)
    router.push(`/student/exam/${record.id}`)
  } finally {
    startingId.value = null
  }
}

function formatDate(value: string) {
  return value?.replace('T', ' ').slice(0, 16)
}

function formatShortDate(value: string) {
  const normalized = formatDate(value)
  return normalized ? normalized.slice(5, 16) : '-'
}

function scrollToExamList() {
  document.querySelector('#exam-list')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function showGuide() {
  ElMessage.info('考试过程中请保持网络稳定，提交前确认所有题目均已作答')
}

onMounted(load)
</script>

<style scoped>
.student-home {
  width: 100%;
  min-height: calc(100vh - 64px);
  overflow-x: hidden;
  background:
    radial-gradient(circle at 10% 0%, rgba(20, 184, 166, 0.12), transparent 32%),
    radial-gradient(circle at 100% 10%, rgba(59, 130, 246, 0.12), transparent 30%),
    #f1f5f9;
}

.slide-panel {
  height: 100%;
  background-position: center;
  background-size: cover;
}

.exam-card {
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #fff;
  padding: 20px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.05);
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.exam-card:hover {
  border-color: #99f6e4;
  box-shadow: 0 16px 36px rgba(15, 23, 42, 0.08);
  transform: translateY(-2px);
}

.line-clamp-2 {
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}
</style>

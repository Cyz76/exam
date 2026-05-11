<template>
  <div class="page-shell">
    <section class="mb-5 rounded-md border border-slate-200 bg-white p-5 shadow-sm">
      <div class="flex flex-col gap-4 xl:flex-row xl:items-center xl:justify-between">
        <div class="min-w-0">
          <div class="flex items-center gap-3">
            <div class="flex h-11 w-11 items-center justify-center rounded-md bg-blue-50 text-blue-700">
              <Medal class="h-6 w-6" />
            </div>
            <div>
              <h2 class="section-title">我的成绩</h2>
              <p class="muted mt-1">成绩总览、批阅进度和逐题反馈集中展示。</p>
            </div>
          </div>
        </div>
        <div class="flex min-w-0 flex-wrap items-center gap-2">
          <el-input v-model="keyword" clearable class="w-full sm:w-64" placeholder="搜索考试名称" :prefix-icon="Search" />
          <div class="max-w-full overflow-x-auto">
            <el-segmented v-model="statusFilter" :options="statusOptions" />
          </div>
          <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
        </div>
      </div>
    </section>

    <section class="mb-5 grid gap-4 sm:grid-cols-2 xl:grid-cols-5">
      <div v-for="item in summaryCards" :key="item.label" class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
        <div class="flex items-center justify-between gap-3">
          <div>
            <div class="text-sm text-slate-500">{{ item.label }}</div>
            <div class="mt-2 text-3xl font-semibold" :class="item.valueClass">{{ item.value }}</div>
          </div>
          <div class="flex h-10 w-10 items-center justify-center rounded-md" :class="item.iconClass">
            <component :is="item.icon" class="h-5 w-5" />
          </div>
        </div>
        <div class="mt-3 text-xs text-slate-500">{{ item.note }}</div>
      </div>
    </section>

    <section class="mb-5 grid min-w-0 gap-4 xl:grid-cols-[minmax(0,1fr)_360px]">
      <div class="min-w-0 rounded-md border border-slate-200 bg-white p-5 shadow-sm">
        <div class="mb-4 flex items-center justify-between gap-3">
          <div>
            <h3 class="text-base font-semibold text-slate-900">成绩列表</h3>
            <div class="mt-1 text-sm text-slate-500">共 {{ filteredRows.length }} 条记录</div>
          </div>
        </div>
        <div v-if="loading || filteredRows.length > 0" class="min-w-0 overflow-hidden rounded-md border border-slate-200">
          <el-table v-loading="loading" :data="filteredRows" class="w-full score-table" empty-text="暂无成绩">
            <el-table-column prop="examName" label="考试" width="220" show-overflow-tooltip />
            <el-table-column label="分数构成" width="180">
              <template #default="{ row }">
                <div class="space-y-1.5 py-1">
                  <div class="grid grid-cols-[52px_48px] items-center justify-start gap-2 text-sm">
                    <span class="text-slate-500">客观题</span>
                    <span class="font-medium text-slate-800">{{ row.objectiveScore }}</span>
                  </div>
                  <div class="grid grid-cols-[52px_48px] items-center justify-start gap-2 text-sm">
                    <span class="text-slate-500">主观题</span>
                    <span class="font-medium text-slate-800">{{ row.subjectiveScore }}</span>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="总分" width="130" align="center">
              <template #default="{ row }">
                <div class="inline-flex min-w-[86px] items-baseline justify-center rounded-md bg-slate-50 px-3 py-2">
                  <span class="text-xl font-semibold text-slate-900">{{ row.totalScore }}</span>
                  <span class="mx-1 text-sm text-slate-400">/</span>
                  <span class="text-sm font-medium text-slate-500">100</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="结果" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.passed ? 'success' : 'warning'">{{ row.passed ? '通过' : '未通过' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="126" align="center">
              <template #default="{ row }">
                <el-tag :type="statusTag(row.status)" effect="plain">{{ statusLabel(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="updatedAt" label="更新时间" min-width="165" show-overflow-tooltip />
            <el-table-column label="操作" width="116" align="center">
              <template #default="{ row }">
                <el-button type="primary" link :icon="View" @click="openDetail(row)">查看详情</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div v-else class="rounded-md border border-dashed border-slate-300 bg-slate-50 px-6 py-14 text-center">
          <div class="mx-auto flex h-12 w-12 items-center justify-center rounded-md bg-white text-slate-500">
            <Search class="h-6 w-6" />
          </div>
          <div class="mt-4 text-base font-medium text-slate-900">没有匹配的成绩记录</div>
          <div class="mt-2 text-sm text-slate-500">换一个考试名称或状态筛选条件再看看。</div>
        </div>
      </div>

      <aside class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
        <div class="mb-4 flex items-center justify-between">
          <h3 class="text-base font-semibold text-slate-900">状态分布</h3>
          <el-tag effect="plain">{{ rows.length }} 场</el-tag>
        </div>
        <div class="space-y-4">
          <div>
            <div class="mb-2 flex items-center justify-between text-sm">
              <span class="text-slate-600">批阅完成</span>
              <span class="font-medium text-slate-900">{{ finishedCount }} / {{ rows.length }}</span>
            </div>
            <el-progress :percentage="completionRate" :stroke-width="10" status="success" />
          </div>
          <div>
            <div class="mb-2 flex items-center justify-between text-sm">
              <span class="text-slate-600">考试通过</span>
              <span class="font-medium text-slate-900">{{ passedCount }} / {{ rows.length }}</span>
            </div>
            <el-progress :percentage="passRate" :stroke-width="10" />
          </div>
          <div class="rounded-md bg-slate-50 p-4">
            <div class="text-sm text-slate-500">最近一次成绩</div>
            <div class="mt-2 text-2xl font-semibold text-slate-900">{{ latestScore?.totalScore ?? '-' }}</div>
            <div class="mt-1 truncate text-sm text-slate-500">{{ latestScore?.examName || '暂无记录' }}</div>
          </div>
        </div>
      </aside>
    </section>

    <el-dialog v-model="detailVisible" title="成绩详情" width="1120px" top="4vh" append-to-body>
      <div v-loading="detailLoading" class="min-h-[320px]">
        <div v-if="currentDetail" class="space-y-5">
          <section class="rounded-md border border-slate-200 bg-white p-5">
            <div class="flex flex-col gap-4 xl:flex-row xl:items-center xl:justify-between">
              <div class="min-w-0">
                <div class="truncate text-xl font-semibold text-slate-900">{{ currentDetail.examName }}</div>
                <div class="mt-2 flex flex-wrap gap-2">
                  <el-tag :type="statusTag(currentDetail.status)" effect="plain">{{ statusLabel(currentDetail.status) }}</el-tag>
                  <el-tag :type="currentDetail.passed ? 'success' : 'warning'">{{ currentDetail.passed ? '通过' : '未通过' }}</el-tag>
                  <el-tag effect="plain">{{ currentDetail.answers.length }} 题</el-tag>
                </div>
              </div>
              <div class="grid w-full gap-3 sm:grid-cols-3 xl:w-[460px]">
                <div class="rounded-md bg-slate-50 p-3">
                  <div class="text-xs text-slate-500">客观题</div>
                  <div class="mt-1 text-xl font-semibold text-slate-900">{{ currentDetail.objectiveScore }}</div>
                </div>
                <div class="rounded-md bg-slate-50 p-3">
                  <div class="text-xs text-slate-500">主观题</div>
                  <div class="mt-1 text-xl font-semibold text-slate-900">{{ currentDetail.subjectiveScore }}</div>
                </div>
                <div class="rounded-md bg-blue-50 p-3">
                  <div class="text-xs text-blue-700">总分</div>
                  <div class="mt-1 text-xl font-semibold text-blue-800">{{ currentDetail.totalScore }}</div>
                </div>
              </div>
            </div>
            <div class="mt-5">
              <div class="mb-2 flex items-center justify-between text-sm">
                <span class="text-slate-600">整卷得分率</span>
                <span class="font-medium text-slate-900">{{ detailScoreRate }}%</span>
              </div>
              <el-progress :percentage="detailScoreRate" :stroke-width="12" :status="currentDetail.passed ? 'success' : undefined" />
            </div>
          </section>

          <section class="grid gap-4 lg:grid-cols-[300px_minmax(0,1fr)]">
            <aside class="rounded-md border border-slate-200 bg-white p-4">
              <h3 class="text-base font-semibold text-slate-900">题型表现</h3>
              <div class="mt-4 space-y-4">
                <div v-for="item in typeStats" :key="item.type" class="space-y-2">
                  <div class="flex items-center justify-between text-sm">
                    <span class="text-slate-700">{{ typeLabel(item.type) }}</span>
                    <span class="font-medium text-slate-900">{{ item.score }} / {{ item.maxScore }}</span>
                  </div>
                  <el-progress :percentage="item.rate" :stroke-width="9" />
                </div>
              </div>
              <div class="mt-5 grid grid-cols-3 gap-2">
                <div v-for="item in quickStats" :key="item.label" class="rounded-md bg-slate-50 p-3 text-center">
                  <div class="text-lg font-semibold" :class="item.class">{{ item.value }}</div>
                  <div class="mt-1 text-xs text-slate-500">{{ item.label }}</div>
                </div>
              </div>
            </aside>

            <el-scrollbar max-height="60vh">
              <div class="space-y-3 pr-2">
                <section
                  v-for="(item, index) in currentDetail.answers"
                  :key="item.questionId"
                  class="rounded-md border bg-white p-4 shadow-sm"
                  :class="answerBorderClass(item)"
                >
                  <div class="flex flex-col gap-3 lg:flex-row lg:items-start lg:justify-between">
                    <div class="min-w-0">
                      <div class="flex flex-wrap items-center gap-2">
                        <span class="font-semibold text-slate-900">{{ index + 1 }}. {{ item.stem }}</span>
                        <el-tag size="small" effect="plain">{{ typeLabel(item.type) }}</el-tag>
                        <el-tag size="small" :type="gradeTag(item)" effect="plain">{{ gradeLabel(item) }}</el-tag>
                      </div>
                      <div class="mt-2 flex flex-wrap gap-2 text-xs text-slate-500">
                        <span v-if="item.subject">{{ item.subject }}</span>
                        <span v-if="item.chapter">{{ item.chapter }}</span>
                        <span v-if="item.difficulty">难度：{{ difficultyLabel(item.difficulty) }}</span>
                      </div>
                    </div>
                    <div class="shrink-0 text-right">
                      <div class="text-sm text-slate-500">本题得分</div>
                      <div class="mt-1 text-xl font-semibold" :class="scoreClass(item)">
                        {{ item.score ?? 0 }} / {{ item.maxScore ?? 0 }}
                      </div>
                    </div>
                  </div>

                  <div v-if="item.options?.length" class="mt-4 grid gap-2 md:grid-cols-2">
                    <div
                      v-for="option in item.options"
                      :key="option.label"
                      class="rounded-md border px-3 py-2 text-sm"
                      :class="optionClass(item, option)"
                    >
                      <div class="flex items-start justify-between gap-3">
                        <div>
                          <span class="font-semibold">{{ option.label }}.</span>
                          <span class="ml-1">{{ option.content }}</span>
                        </div>
                        <div class="flex shrink-0 gap-1">
                          <el-tag v-if="isOptionSelected(item, option.label)" size="small" effect="plain">已选</el-tag>
                          <el-tag v-if="option.correct" size="small" type="success" effect="plain">正确</el-tag>
                        </div>
                      </div>
                    </div>
                  </div>

                  <div class="mt-4 grid gap-3 lg:grid-cols-2">
                    <div class="rounded-md bg-slate-50 p-3">
                      <div class="mb-1 text-xs font-medium text-slate-500">我的答案</div>
                      <div class="whitespace-pre-wrap text-sm text-slate-800">{{ formatAnswer(item.answerJson, item.options) }}</div>
                    </div>
                    <div class="rounded-md bg-emerald-50 p-3">
                      <div class="mb-1 text-xs font-medium text-emerald-700">参考答案</div>
                      <div class="whitespace-pre-wrap text-sm text-slate-800">{{ formatAnswer(item.correctAnswerJson, item.options) }}</div>
                    </div>
                  </div>

                  <div v-if="item.comment || item.analysis" class="mt-3 grid gap-3 lg:grid-cols-2">
                    <div v-if="item.comment" class="rounded-md bg-blue-50 p-3">
                      <div class="mb-1 text-xs font-medium text-blue-700">教师评语</div>
                      <div class="whitespace-pre-wrap text-sm text-slate-800">{{ item.comment }}</div>
                    </div>
                    <div v-if="item.analysis" class="rounded-md bg-amber-50 p-3">
                      <div class="mb-1 text-xs font-medium text-amber-700">题目解析</div>
                      <div class="whitespace-pre-wrap text-sm text-slate-800">{{ item.analysis }}</div>
                    </div>
                  </div>
                </section>
              </div>
            </el-scrollbar>
          </section>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Checked, Collection, Medal, Refresh, Search, TrendCharts, View, Warning } from '@element-plus/icons-vue'
import { myScoresApi, scoreDetailApi } from '../../api/scores'
import type { QuestionOption, QuestionType, Score, ScoreAnswer, ScoreDetail } from '../../types/api'

const loading = ref(false)
const detailLoading = ref(false)
const detailVisible = ref(false)
const rows = ref<Score[]>([])
const currentDetail = ref<ScoreDetail | null>(null)
const keyword = ref('')
const statusFilter = ref('ALL')
const route = useRoute()

const statusOptions = [
  { label: '全部', value: 'ALL' },
  { label: '已完成', value: 'FINISHED' },
  { label: '待批阅', value: 'PENDING_MANUAL' },
  { label: '通过', value: 'PASSED' },
  { label: '未通过', value: 'FAILED' }
]

const typeMap: Record<QuestionType, string> = {
  SINGLE: '单选题',
  MULTIPLE: '多选题',
  JUDGE: '判断题',
  FILL_BLANK: '填空题',
  SHORT_ANSWER: '简答题'
}

const filteredRows = computed(() => {
  const word = keyword.value.trim().toLowerCase()
  return rows.value.filter(item => {
    const matchesKeyword = !word || item.examName.toLowerCase().includes(word)
    const matchesStatus =
      statusFilter.value === 'ALL' ||
      item.status === statusFilter.value ||
      (statusFilter.value === 'PASSED' && item.passed) ||
      (statusFilter.value === 'FAILED' && !item.passed)
    return matchesKeyword && matchesStatus
  })
})

const finishedCount = computed(() => rows.value.filter(item => item.status === 'FINISHED').length)
const pendingCount = computed(() => rows.value.filter(item => item.status === 'PENDING_MANUAL').length)
const passedCount = computed(() => rows.value.filter(item => item.passed).length)
const latestScore = computed(() => rows.value[0])
const averageScore = computed(() => {
  if (!rows.value.length) return 0
  const total = rows.value.reduce((sum, item) => sum + Number(item.totalScore || 0), 0)
  return Number((total / rows.value.length).toFixed(1))
})
const bestScore = computed(() => {
  if (!rows.value.length) return 0
  return Math.max(...rows.value.map(item => Number(item.totalScore || 0)))
})
const completionRate = computed(() => percent(finishedCount.value, rows.value.length))
const passRate = computed(() => percent(passedCount.value, rows.value.length))

const summaryCards = computed(() => [
  {
    label: '考试记录',
    value: rows.value.length,
    note: `已完成 ${finishedCount.value} 场，待批阅 ${pendingCount.value} 场`,
    icon: Collection,
    iconClass: 'bg-slate-100 text-slate-700',
    valueClass: 'text-slate-900'
  },
  {
    label: '平均分',
    value: averageScore.value,
    note: '按当前全部成绩计算',
    icon: TrendCharts,
    iconClass: 'bg-blue-50 text-blue-700',
    valueClass: 'text-blue-700'
  },
  {
    label: '最高分',
    value: bestScore.value,
    note: latestScore.value ? `最近更新：${latestScore.value.examName}` : '暂无记录',
    icon: Medal,
    iconClass: 'bg-amber-50 text-amber-700',
    valueClass: 'text-amber-700'
  },
  {
    label: '通过率',
    value: `${passRate.value}%`,
    note: `通过 ${passedCount.value} 场`,
    icon: Checked,
    iconClass: 'bg-emerald-50 text-emerald-700',
    valueClass: 'text-emerald-700'
  },
  {
    label: '待批阅',
    value: pendingCount.value,
    note: '主观题完成后会刷新总分',
    icon: Warning,
    iconClass: 'bg-rose-50 text-rose-700',
    valueClass: pendingCount.value > 0 ? 'text-rose-700' : 'text-slate-900'
  }
])

const detailMaxScore = computed(() => {
  return currentDetail.value?.answers.reduce((sum, item) => sum + Number(item.maxScore || 0), 0) || 0
})
const detailScoreRate = computed(() => percent(Number(currentDetail.value?.totalScore || 0), detailMaxScore.value))

const typeStats = computed(() => {
  if (!currentDetail.value) return []
  const map = new Map<QuestionType, { type: QuestionType; score: number; maxScore: number }>()
  currentDetail.value.answers.forEach(item => {
    const current = map.get(item.type) || { type: item.type, score: 0, maxScore: 0 }
    current.score += Number(item.score || 0)
    current.maxScore += Number(item.maxScore || 0)
    map.set(item.type, current)
  })
  return Array.from(map.values()).map(item => ({
    ...item,
    score: Number(item.score.toFixed(1)),
    maxScore: Number(item.maxScore.toFixed(1)),
    rate: percent(item.score, item.maxScore)
  }))
})

const quickStats = computed(() => {
  const answers = currentDetail.value?.answers || []
  const full = answers.filter(item => Number(item.maxScore || 0) > 0 && Number(item.score || 0) >= Number(item.maxScore || 0)).length
  const partial = answers.filter(item => Number(item.score || 0) > 0 && Number(item.score || 0) < Number(item.maxScore || 0)).length
  const zero = answers.filter(item => Number(item.score || 0) <= 0).length
  return [
    { label: '满分题', value: full, class: 'text-emerald-700' },
    { label: '部分得分', value: partial, class: 'text-amber-600' },
    { label: '未得分', value: zero, class: 'text-red-600' }
  ]
})

async function load() {
  loading.value = true
  try {
    rows.value = await myScoresApi()
  } finally {
    loading.value = false
  }
}

async function openDetail(row: Score) {
  detailVisible.value = true
  detailLoading.value = true
  currentDetail.value = null
  try {
    currentDetail.value = await scoreDetailApi(row.recordId)
  } finally {
    detailLoading.value = false
  }
}

async function openDetailFromQuery() {
  const rawRecordId = route.query.recordId
  const recordId = Number(Array.isArray(rawRecordId) ? rawRecordId[0] : rawRecordId)
  if (!recordId || !rows.value.length) return
  const row = rows.value.find(item => item.recordId === recordId)
  if (row) await openDetail(row)
}

function percent(value: number, total: number) {
  if (!total) return 0
  return Math.min(100, Math.max(0, Number(((value / total) * 100).toFixed(1))))
}

function typeLabel(type: QuestionType) {
  return typeMap[type] || type
}

function statusLabel(status: string) {
  const map: Record<string, string> = {
    PENDING_MANUAL: '待人工批阅',
    AUTO_GRADED: '自动判分',
    FINISHED: '已完成'
  }
  return map[status] || status
}

function statusTag(status: string) {
  if (status === 'FINISHED') return 'success'
  if (status === 'PENDING_MANUAL') return 'warning'
  return 'info'
}

function difficultyLabel(difficulty: string) {
  const map: Record<string, string> = {
    EASY: '简单',
    MEDIUM: '中等',
    HARD: '困难'
  }
  return map[difficulty] || difficulty
}

function gradeLabel(item: ScoreAnswer) {
  if (item.gradeStatus === 'PENDING_MANUAL') return '待人工批阅'
  const score = Number(item.score || 0)
  const maxScore = Number(item.maxScore || 0)
  if (maxScore > 0 && score >= maxScore) return '满分'
  if (score > 0) return '部分得分'
  return '未得分'
}

function gradeTag(item: ScoreAnswer) {
  if (item.gradeStatus === 'PENDING_MANUAL') return 'warning'
  const score = Number(item.score || 0)
  const maxScore = Number(item.maxScore || 0)
  if (maxScore > 0 && score >= maxScore) return 'success'
  if (score > 0) return 'warning'
  return 'danger'
}

function scoreClass(item: ScoreAnswer) {
  const score = Number(item.score || 0)
  const maxScore = Number(item.maxScore || 0)
  if (maxScore > 0 && score >= maxScore) return 'text-emerald-700'
  if (score > 0) return 'text-amber-600'
  return 'text-red-600'
}

function answerBorderClass(item: ScoreAnswer) {
  const score = Number(item.score || 0)
  const maxScore = Number(item.maxScore || 0)
  if (item.gradeStatus === 'PENDING_MANUAL') return 'border-amber-200'
  if (maxScore > 0 && score >= maxScore) return 'border-emerald-200'
  if (score > 0) return 'border-amber-200'
  return 'border-red-200'
}

function parseAnswer(answerJson?: string) {
  if (!answerJson) return []
  try {
    const parsed = JSON.parse(answerJson)
    if (Array.isArray(parsed)) return parsed.map(item => String(item))
    if (parsed === null || parsed === undefined) return []
    return [String(parsed)]
  } catch {
    return [answerJson]
  }
}

function formatAnswer(answerJson?: string, options: QuestionOption[] = []) {
  const values = parseAnswer(answerJson)
  if (!values.length) return '未作答'
  return values
    .map(value => {
      const option = options.find(item => item.label === value)
      return option ? `${option.label}. ${option.content}` : value
    })
    .join('\n')
}

function isOptionSelected(item: ScoreAnswer, label: string) {
  return parseAnswer(item.answerJson).includes(label)
}

function optionClass(item: ScoreAnswer, option: QuestionOption) {
  const selected = isOptionSelected(item, option.label)
  if (option.correct) return 'border-emerald-200 bg-emerald-50 text-emerald-900'
  if (selected) return 'border-red-200 bg-red-50 text-red-900'
  return 'border-slate-200 bg-white text-slate-700'
}

watch(() => route.query.recordId, () => {
  openDetailFromQuery()
})

onMounted(async () => {
  await load()
  await openDetailFromQuery()
})
</script>

<style scoped>
:deep(.score-table .el-table__cell) {
  padding: 10px 0;
}

:deep(.score-table .cell) {
  line-height: 1.45;
}
</style>

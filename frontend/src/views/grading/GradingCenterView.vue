<template>
  <div class="page-shell">
    <section class="mb-5 rounded-md border border-slate-200 bg-white p-5 shadow-sm">
      <div class="flex flex-col gap-4 xl:flex-row xl:items-center xl:justify-between">
        <div class="flex items-center gap-3">
          <div class="flex h-11 w-11 items-center justify-center rounded-md bg-blue-50 text-blue-700">
            <DocumentChecked class="h-6 w-6" />
          </div>
          <div>
            <h2 class="section-title">阅卷中心</h2>
            <p class="muted mt-1">集中处理学生提交后的主观题评分与评语。</p>
          </div>
        </div>

        <div class="flex min-w-0 flex-wrap items-center gap-2">
          <el-input v-model="keyword" clearable class="w-full sm:w-72" placeholder="搜索考试、学生或题干" :prefix-icon="Search" />
          <el-select v-model="examFilter" clearable filterable class="w-full sm:w-56" placeholder="按考试筛选">
            <el-option v-for="exam in examOptions" :key="exam" :label="exam" :value="exam" />
          </el-select>
          <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
        </div>
      </div>
    </section>

    <section class="mb-5 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      <div v-for="item in statCards" :key="item.label" class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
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

    <section class="grid min-w-0 gap-4 xl:grid-cols-[minmax(0,1fr)_340px]">
      <div class="min-w-0 rounded-md border border-slate-200 bg-white p-5 shadow-sm">
        <div class="mb-4 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h3 class="text-base font-semibold text-slate-900">待批任务</h3>
            <div class="mt-1 text-sm text-slate-500">当前显示 {{ filteredRows.length }} 题</div>
          </div>
          <el-tag effect="plain">{{ recordGroups.length }} 份答卷</el-tag>
        </div>

        <div v-if="loading || filteredRows.length > 0" class="min-w-0 overflow-hidden rounded-md border border-slate-200">
          <el-table v-loading="loading" :data="filteredRows" class="w-full grading-table" empty-text="暂无待批任务">
            <el-table-column label="考试 / 学生" width="240">
              <template #default="{ row }">
                <div class="min-w-0 py-1">
                  <div class="truncate font-medium text-slate-900">{{ row.examName }}</div>
                  <div class="mt-1 flex items-center gap-2 text-sm text-slate-500">
                    <UserFilled class="h-4 w-4" />
                    <span>{{ row.username }}</span>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="题目" min-width="260">
              <template #default="{ row }">
                <div class="clamp-2 text-sm font-medium leading-6 text-slate-800">{{ row.stem }}</div>
              </template>
            </el-table-column>
            <el-table-column label="学生答案" min-width="260">
              <template #default="{ row }">
                <div class="clamp-2 text-sm leading-6 text-slate-600">{{ answerText(row.answerJson) }}</div>
              </template>
            </el-table-column>
            <el-table-column label="满分" width="90" align="center">
              <template #default="{ row }">
                <span class="font-semibold text-slate-900">{{ row.maxScore }}</span>
              </template>
            </el-table-column>
            <el-table-column label="答卷进度" width="128" align="center">
              <template #default="{ row }">
                <el-tag :type="recordPendingCount(row.recordId) > 1 ? 'warning' : 'success'" effect="plain">
                  剩余 {{ recordPendingCount(row.recordId) }} 题
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" align="center">
              <template #default="{ row }">
                <el-button type="primary" :icon="Edit" @click="openGrade(row)">评分</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div v-else class="rounded-md border border-dashed border-slate-300 bg-slate-50 px-6 py-16 text-center">
          <div class="mx-auto flex h-12 w-12 items-center justify-center rounded-md bg-white text-slate-500">
            <Checked class="h-6 w-6" />
          </div>
          <div class="mt-4 text-base font-medium text-slate-900">暂无待批任务</div>
          <div class="mt-2 text-sm text-slate-500">当前筛选条件下没有需要人工批阅的主观题。</div>
        </div>
      </div>

      <aside class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
        <div class="mb-4 flex items-center justify-between">
          <h3 class="text-base font-semibold text-slate-900">答卷队列</h3>
          <el-tag effect="plain">{{ recordGroups.length }}</el-tag>
        </div>
        <div v-if="recordGroups.length" class="space-y-3">
          <div v-for="item in recordGroups.slice(0, 6)" :key="item.recordId" class="rounded-md border border-slate-200 bg-slate-50 p-3">
            <div class="truncate text-sm font-medium text-slate-900">{{ item.examName }}</div>
            <div class="mt-2 flex items-center justify-between text-sm">
              <span class="text-slate-500">{{ item.username }}</span>
              <span class="font-semibold text-slate-900">{{ item.count }} 题</span>
            </div>
            <el-progress class="mt-3" :percentage="recordProgress(item.count)" :stroke-width="8" />
          </div>
        </div>
        <div v-else class="rounded-md bg-slate-50 p-6 text-center text-sm text-slate-500">没有待处理答卷</div>

        <div class="mt-5 rounded-md bg-blue-50 p-4">
          <div class="text-sm font-medium text-blue-800">评分参考</div>
          <div class="mt-2 space-y-1 text-xs leading-5 text-blue-700">
            <div>满分：答案完整，表达清楚。</div>
            <div>部分分：要点基本正确，但不完整。</div>
            <div>零分：答案无关、空白或明显错误。</div>
          </div>
        </div>
      </aside>
    </section>

    <el-dialog v-model="dialogVisible" title="主观题评分" width="1180px" top="5vh" append-to-body>
      <div v-if="current" class="space-y-4">
        <section class="rounded-md border border-slate-200 bg-slate-50 p-4">
          <div class="flex flex-col gap-3 lg:flex-row lg:items-start lg:justify-between">
            <div class="min-w-0">
              <div class="truncate text-base font-semibold text-slate-900">{{ current.examName }}</div>
              <div class="mt-2 flex flex-wrap gap-2">
                <el-tag effect="plain">{{ current.username }}</el-tag>
                <el-tag type="warning" effect="plain">简答题</el-tag>
                <el-tag type="info" effect="plain">满分 {{ current.maxScore }}</el-tag>
              </div>
            </div>
            <div class="text-right">
              <div class="text-sm text-slate-500">当前得分</div>
              <div class="mt-1 text-2xl font-semibold text-blue-700">{{ gradeForm.score }} / {{ current.maxScore }}</div>
            </div>
          </div>
        </section>

        <section class="grid gap-4 xl:grid-cols-[minmax(0,1fr)_minmax(0,1fr)]">
          <div class="rounded-md border border-slate-200 bg-white p-4">
            <div class="mb-2 text-sm font-medium text-slate-500">题目</div>
            <div class="whitespace-pre-wrap text-sm leading-7 text-slate-900">{{ current.stem }}</div>
          </div>
          <div class="rounded-md border border-slate-200 bg-white p-4">
            <div class="mb-2 text-sm font-medium text-slate-500">学生答案</div>
            <div class="whitespace-pre-wrap text-sm leading-7 text-slate-900">{{ answerText(current.answerJson) }}</div>
          </div>
        </section>

        <section class="grid gap-4 xl:grid-cols-[minmax(0,1fr)_minmax(0,1fr)]">
          <div class="rounded-md border border-emerald-200 bg-emerald-50 p-4">
            <div class="mb-2 text-sm font-medium text-emerald-700">标准答案</div>
            <div class="whitespace-pre-wrap text-sm leading-7 text-slate-900">{{ answerText(current.correctAnswerJson || '') }}</div>
          </div>
          <div class="rounded-md border border-amber-200 bg-amber-50 p-4">
            <div class="mb-2 text-sm font-medium text-amber-700">题目解析</div>
            <div class="whitespace-pre-wrap text-sm leading-7 text-slate-900">{{ current.analysis || '暂无解析' }}</div>
          </div>
        </section>

        <el-form label-position="top">
          <el-form-item label="得分">
            <div class="w-full rounded-md border border-slate-200 bg-white p-4">
              <div class="flex flex-col gap-4 md:flex-row md:items-center">
                <el-input-number v-model="gradeForm.score" :min="0" :max="Number(current.maxScore || 0)" :step="0.5" />
                <el-slider v-model="gradeForm.score" class="flex-1" :min="0" :max="Number(current.maxScore || 0)" :step="0.5" />
              </div>
              <div class="mt-3 flex flex-wrap gap-2">
                <el-button size="small" @click="setScore(0)">0 分</el-button>
                <el-button size="small" @click="setScore(Number(current.maxScore || 0) / 2)">半分值</el-button>
                <el-button size="small" type="success" plain @click="setScore(Number(current.maxScore || 0))">满分</el-button>
              </div>
            </div>
          </el-form-item>

          <el-form-item label="评语">
            <el-input v-model="gradeForm.comment" type="textarea" :rows="4" maxlength="300" show-word-limit placeholder="填写教师评语，学生可在成绩详情中查看" />
          </el-form-item>
        </el-form>

        <div class="flex flex-wrap gap-2">
          <el-button v-for="item in commentTemplates" :key="item" size="small" @click="useTemplate(item)">
            {{ item }}
          </el-button>
        </div>
      </div>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveGrade">保存评分</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Checked, Collection, DocumentChecked, Edit, Refresh, Search, UserFilled, Warning } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { gradeAnswerApi, gradingTasksApi } from '../../api/grading'
import type { GradingTask } from '../../types/api'

const loading = ref(false)
const saving = ref(false)
const rows = ref<GradingTask[]>([])
const current = ref<GradingTask | null>(null)
const dialogVisible = ref(false)
const keyword = ref('')
const examFilter = ref('')
const gradeForm = reactive({ score: 0, comment: '' })

const commentTemplates = ['要点完整，表达清晰', '思路正确，细节不足', '回答不完整', '与题意不符', '未作答']

const examOptions = computed(() => Array.from(new Set(rows.value.map(item => item.examName))).filter(Boolean))

const filteredRows = computed(() => {
  const word = keyword.value.trim().toLowerCase()
  return rows.value.filter(item => {
    const matchesExam = !examFilter.value || item.examName === examFilter.value
    const source = `${item.examName} ${item.username} ${item.stem} ${answerText(item.answerJson)}`.toLowerCase()
    const matchesKeyword = !word || source.includes(word)
    return matchesExam && matchesKeyword
  })
})

const recordGroups = computed(() => {
  const map = new Map<number, { recordId: number; examName: string; username: string; count: number }>()
  filteredRows.value.forEach(item => {
    const currentItem = map.get(item.recordId) || {
      recordId: item.recordId,
      examName: item.examName,
      username: item.username,
      count: 0
    }
    currentItem.count += 1
    map.set(item.recordId, currentItem)
  })
  return Array.from(map.values()).sort((a, b) => b.count - a.count)
})

const studentCount = computed(() => new Set(filteredRows.value.map(item => item.userId)).size)
const averageMaxScore = computed(() => {
  if (!filteredRows.value.length) return 0
  const total = filteredRows.value.reduce((sum, item) => sum + Number(item.maxScore || 0), 0)
  return Number((total / filteredRows.value.length).toFixed(1))
})

const statCards = computed(() => [
  {
    label: '待批题目',
    value: filteredRows.value.length,
    note: '当前筛选范围',
    icon: DocumentChecked,
    iconClass: 'bg-blue-50 text-blue-700',
    valueClass: 'text-blue-700'
  },
  {
    label: '涉及答卷',
    value: recordGroups.value.length,
    note: '按学生考试记录聚合',
    icon: Collection,
    iconClass: 'bg-slate-100 text-slate-700',
    valueClass: 'text-slate-900'
  },
  {
    label: '涉及学生',
    value: studentCount.value,
    note: '等待人工评分',
    icon: UserFilled,
    iconClass: 'bg-emerald-50 text-emerald-700',
    valueClass: 'text-emerald-700'
  },
  {
    label: '平均题分',
    value: averageMaxScore.value,
    note: '主观题满分均值',
    icon: Warning,
    iconClass: 'bg-amber-50 text-amber-700',
    valueClass: 'text-amber-700'
  }
])

function answerText(answerJson: string) {
  if (!answerJson) return '未作答'
  try {
    const parsed = JSON.parse(answerJson)
    if (Array.isArray(parsed)) return parsed.length ? parsed.join('\n') : '未作答'
    if (parsed === null || parsed === undefined || String(parsed).trim() === '') return '未作答'
    return String(parsed)
  } catch {
    return answerJson
  }
}

function recordPendingCount(recordId: number) {
  return rows.value.filter(item => item.recordId === recordId).length
}

function recordProgress(count: number) {
  if (!count) return 100
  return Math.max(12, Math.min(100, 100 - (count - 1) * 18))
}

async function load() {
  loading.value = true
  try {
    rows.value = await gradingTasksApi()
  } finally {
    loading.value = false
  }
}

function openGrade(row: GradingTask) {
  current.value = row
  gradeForm.score = Number(row.score || 0)
  gradeForm.comment = row.comment || ''
  dialogVisible.value = true
}

function setScore(score: number) {
  gradeForm.score = Number(score.toFixed(1))
}

function useTemplate(text: string) {
  gradeForm.comment = text
}

async function saveGrade() {
  if (!current.value) return
  saving.value = true
  try {
    await gradeAnswerApi(current.value.answerId, gradeForm)
    ElMessage.success('评分已保存')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.clamp-2 {
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

:deep(.grading-table .el-table__cell) {
  padding: 11px 0;
}

:deep(.grading-table .cell) {
  line-height: 1.45;
}
</style>

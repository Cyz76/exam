<template>
  <div class="exam-workbench">
    <el-skeleton v-if="loading" class="p-6" :rows="12" animated />

    <div v-else-if="session.paper" class="w-full px-4 py-5 sm:px-6 lg:px-8 xl:px-10">
      <section class="exam-topbar">
        <div class="min-w-0">
          <div class="flex flex-wrap items-center gap-2">
            <el-tag effect="plain">在线答题</el-tag>
            <el-tag :type="answeredRate === 100 ? 'success' : 'warning'" effect="plain">
              已答 {{ session.answeredCount }} / {{ questionCount }}
            </el-tag>
          </div>
          <h1 class="mt-3 truncate text-2xl font-semibold text-slate-950">{{ session.paper.examName }}</h1>
          <p class="mt-2 text-sm text-slate-500">
            开始时间 {{ formatDate(session.paper.recordStartTime) }}，系统每 30 秒自动保存一次。
          </p>
        </div>

        <div class="grid gap-3 sm:grid-cols-3 lg:w-[520px]">
          <div class="rounded-md bg-slate-50 px-4 py-3">
            <div class="text-xs text-slate-500">题目数量</div>
            <div class="mt-1 text-xl font-semibold text-slate-900">{{ questionCount }}</div>
          </div>
          <div class="rounded-md bg-slate-50 px-4 py-3">
            <div class="text-xs text-slate-500">考试时长</div>
            <div class="mt-1 text-xl font-semibold text-slate-900">{{ session.paper.durationMinutes }} 分钟</div>
          </div>
          <div class="rounded-md px-4 py-3" :class="timeCardClass">
            <div class="text-xs">剩余时间</div>
            <div class="mt-1 font-mono text-2xl font-semibold tracking-normal">{{ remainingText }}</div>
          </div>
        </div>
      </section>

      <section class="mt-5 grid min-w-0 gap-4 xl:grid-cols-[300px_minmax(0,1fr)_320px]">
        <aside class="answer-sheet-panel h-max rounded-md border border-slate-200 bg-white p-5 shadow-sm">
          <div class="flex items-center justify-between">
            <div>
              <h2 class="text-base font-semibold text-slate-900">答题卡</h2>
              <p class="mt-1 text-xs text-slate-500">点击题号快速定位</p>
            </div>
            <el-progress type="circle" :width="58" :percentage="answeredRate" />
          </div>

          <div class="mt-5 grid grid-cols-5 gap-2">
            <button
              v-for="question in session.paper.questions"
              :key="question.questionId"
              type="button"
              class="question-index"
              :class="questionIndexClass(question.questionId)"
              @click="scrollToQuestion(question.questionId)"
            >
              {{ question.sortOrder }}
            </button>
          </div>

          <div class="mt-5 grid grid-cols-2 gap-2 text-xs">
            <div class="flex items-center gap-2 rounded bg-slate-50 px-2 py-2 text-slate-600">
              <span class="h-3 w-3 rounded border border-slate-300 bg-white" />
              未作答
            </div>
            <div class="flex items-center gap-2 rounded bg-teal-50 px-2 py-2 text-teal-700">
              <span class="h-3 w-3 rounded bg-teal-600" />
              已作答
            </div>
          </div>

          <div class="mt-5 space-y-3">
            <div v-for="item in questionTypeStats" :key="item.type" class="flex items-center justify-between text-sm">
              <span class="text-slate-500">{{ item.label }}</span>
              <span class="font-medium text-slate-900">{{ item.count }} 题</span>
            </div>
          </div>
        </aside>

        <main class="min-w-0 space-y-4">
          <article
            v-for="question in session.paper.questions"
            :id="`question-${question.questionId}`"
            :key="question.questionId"
            class="question-card"
            :class="activeQuestionId === question.questionId ? 'border-teal-300 ring-2 ring-teal-100' : 'border-slate-200'"
          >
            <div class="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
              <div class="min-w-0">
                <div class="mb-3 flex flex-wrap items-center gap-2">
                  <span class="rounded-md bg-slate-900 px-2.5 py-1 text-sm font-semibold text-white">
                    {{ question.sortOrder }}
                  </span>
                  <el-tag effect="plain">{{ typeLabel(question.type) }}</el-tag>
                  <el-tag type="success" effect="plain">{{ question.score }} 分</el-tag>
                  <el-tag v-if="isAnswered(question.questionId)" type="primary" effect="plain">已作答</el-tag>
                </div>
                <h2 class="whitespace-pre-wrap text-lg font-semibold leading-8 text-slate-950">{{ question.stem }}</h2>
              </div>
            </div>

            <div class="mt-5">
              <el-radio-group
                v-if="question.type === 'SINGLE' || question.type === 'JUDGE'"
                v-model="session.answers[question.questionId]"
                class="option-list"
              >
                <el-radio
                  v-for="option in question.options"
                  :key="option.label"
                  :label="option.label"
                  class="option-choice"
                  :class="optionSelected(question.questionId, option.label) ? 'is-selected' : ''"
                >
                  <span class="option-label">{{ option.label }}</span>
                  <span class="option-content">{{ option.content }}</span>
                </el-radio>
              </el-radio-group>

              <el-checkbox-group
                v-else-if="question.type === 'MULTIPLE'"
                v-model="session.answers[question.questionId]"
                class="option-list"
              >
                <el-checkbox
                  v-for="option in question.options"
                  :key="option.label"
                  :label="option.label"
                  class="option-choice"
                  :class="optionSelected(question.questionId, option.label) ? 'is-selected' : ''"
                >
                  <span class="option-label">{{ option.label }}</span>
                  <span class="option-content">{{ option.content }}</span>
                </el-checkbox>
              </el-checkbox-group>

              <el-input
                v-else-if="question.type === 'FILL_BLANK'"
                v-model="session.answers[question.questionId]"
                size="large"
                placeholder="请输入填空题答案"
              />

              <el-input
                v-else
                v-model="session.answers[question.questionId]"
                type="textarea"
                :rows="8"
                resize="vertical"
                placeholder="请输入简答题作答内容，建议分点说明"
              />
            </div>
          </article>
        </main>

        <aside class="h-max space-y-4 xl:sticky xl:top-24">
          <section class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
            <div class="flex items-start justify-between gap-3">
              <div>
                <h2 class="text-base font-semibold text-slate-900">考试进度</h2>
                <p class="mt-1 text-sm text-slate-500">请在提交前确认全部题目</p>
              </div>
              <div class="rounded-md bg-teal-50 px-3 py-2 text-right text-teal-700">
                <div class="text-xs">完成度</div>
                <div class="text-lg font-semibold">{{ answeredRate }}%</div>
              </div>
            </div>

            <el-progress class="mt-5" :percentage="answeredRate" :stroke-width="12" :status="answeredRate === 100 ? 'success' : undefined" />

            <div class="mt-5 grid grid-cols-2 gap-3">
              <div class="rounded-md bg-slate-50 p-3">
                <div class="text-xs text-slate-500">已作答</div>
                <div class="mt-1 text-xl font-semibold text-slate-900">{{ session.answeredCount }}</div>
              </div>
              <div class="rounded-md bg-slate-50 p-3">
                <div class="text-xs text-slate-500">未作答</div>
                <div class="mt-1 text-xl font-semibold text-slate-900">{{ unansweredCount }}</div>
              </div>
            </div>
          </section>

          <section class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
            <div class="flex items-center justify-between">
              <div class="text-sm text-slate-500">保存状态</div>
              <el-tag :type="saveTagType" effect="plain">{{ saveStatus }}</el-tag>
            </div>
            <div class="mt-2 text-sm text-slate-600">
              {{ lastSavedAt ? `最近保存：${lastSavedAt}` : '进入考试后会自动保存作答内容' }}
            </div>

            <div class="exam-submit-actions mt-5">
              <el-button class="w-full" :icon="Refresh" :loading="saving" @click="save">
                保存答案
              </el-button>
              <el-button type="primary" class="w-full" :icon="Checked" :loading="submitting" @click="submit">
                提交试卷
              </el-button>
            </div>
          </section>

          <section class="rounded-md border border-amber-200 bg-amber-50 p-5 text-sm leading-6 text-amber-900">
            <div class="mb-2 flex items-center gap-2 font-semibold">
              <Warning class="h-4 w-4" />
              答题提醒
            </div>
            <p>提交后不能继续修改。客观题会自动判分，简答题需要等待教师批阅后查看最终成绩。</p>
          </section>
        </aside>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { Checked, Refresh, Warning } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { paperApi, saveAnswersApi, submitExamApi } from '../../api/studentExam'
import { useExamSessionStore } from '../../stores/examSession'
import type { QuestionType } from '../../types/api'

const route = useRoute()
const router = useRouter()
const session = useExamSessionStore()
const loading = ref(false)
const saving = ref(false)
const submitting = ref(false)
const activeQuestionId = ref<number | null>(null)
const lastSavedAt = ref('')
const saveStatus = ref('未保存')
const recordId = Number(route.params.recordId)
let timer: number | undefined
let autosaveTimer: number | undefined

const typeMap: Record<QuestionType, string> = {
  SINGLE: '单选题',
  MULTIPLE: '多选题',
  JUDGE: '判断题',
  FILL_BLANK: '填空题',
  SHORT_ANSWER: '简答题'
}

const questionCount = computed(() => session.paper?.questions.length || 0)
const unansweredCount = computed(() => Math.max(questionCount.value - session.answeredCount, 0))
const answeredRate = computed(() => {
  if (!questionCount.value) return 0
  return Math.round((session.answeredCount / questionCount.value) * 100)
})

const remainingText = computed(() => {
  const seconds = Math.max(session.remainingSeconds, 0)
  const h = Math.floor(seconds / 3600).toString().padStart(2, '0')
  const m = Math.floor((seconds % 3600) / 60).toString().padStart(2, '0')
  const s = Math.floor(seconds % 60).toString().padStart(2, '0')
  return `${h}:${m}:${s}`
})

const timeCardClass = computed(() => {
  if (session.remainingSeconds <= 300) return 'bg-red-50 text-red-700'
  if (session.remainingSeconds <= 900) return 'bg-amber-50 text-amber-700'
  return 'bg-teal-50 text-teal-700'
})

const saveTagType = computed(() => {
  if (saveStatus.value === '已保存') return 'success'
  if (saveStatus.value === '保存中') return 'warning'
  return 'info'
})

const questionTypeStats = computed(() => {
  const map = new Map<QuestionType, number>()
  session.paper?.questions.forEach(question => {
    map.set(question.type, (map.get(question.type) || 0) + 1)
  })
  return Array.from(map.entries()).map(([type, count]) => ({
    type,
    count,
    label: typeLabel(type)
  }))
})

function typeLabel(type: QuestionType) {
  return typeMap[type] || type
}

function isAnswered(questionId: number) {
  const value = session.answers[questionId]
  if (Array.isArray(value)) return value.length > 0
  return Boolean(String(value || '').trim())
}

function optionSelected(questionId: number, label: string) {
  const value = session.answers[questionId]
  return Array.isArray(value) ? value.includes(label) : value === label
}

function questionIndexClass(questionId: number) {
  if (activeQuestionId.value === questionId) return 'border-slate-900 bg-slate-900 text-white'
  if (isAnswered(questionId)) return 'border-teal-600 bg-teal-50 text-teal-700'
  return 'border-slate-200 bg-white text-slate-500 hover:border-slate-400 hover:text-slate-900'
}

function answerPayload() {
  return session.paper!.questions.map(question => {
    const value = session.answers[question.questionId]
    const values = Array.isArray(value) ? value : value ? [value] : []
    return { questionId: question.questionId, answerJson: JSON.stringify(values) }
  })
}

function updateRemaining() {
  if (!session.paper) return
  const recordStart = new Date(session.paper.recordStartTime).getTime()
  const durationDeadline = recordStart + session.paper.durationMinutes * 60 * 1000
  const examDeadline = new Date(session.paper.endTime).getTime()
  const deadline = Math.min(durationDeadline, examDeadline)
  session.remainingSeconds = Math.floor((deadline - Date.now()) / 1000)
  if (session.remainingSeconds <= 0 && !submitting.value) {
    submit(true)
  }
}

async function save(showMessage = true) {
  saving.value = true
  saveStatus.value = '保存中'
  try {
    await saveAnswersApi(recordId, answerPayload())
    lastSavedAt.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
    saveStatus.value = '已保存'
    if (showMessage) ElMessage.success('答案已保存')
  } finally {
    saving.value = false
  }
}

async function submit(auto = false) {
  if (!auto) {
    const message = unansweredCount.value > 0
      ? `还有 ${unansweredCount.value} 道题未作答，确认提交试卷吗？提交后不能继续修改。`
      : '确认提交试卷吗？提交后不能继续修改。'
    await ElMessageBox.confirm(message, '提交试卷', { type: 'warning' })
  }
  submitting.value = true
  try {
    await save(false)
    const score = await submitExamApi(recordId)
    ElMessage.success(score.status === 'PENDING_MANUAL' ? '已提交，等待阅卷' : '已提交并完成判分')
    router.push('/student/scores')
  } finally {
    submitting.value = false
  }
}

function scrollToQuestion(questionId: number) {
  activeQuestionId.value = questionId
  document.querySelector(`#question-${questionId}`)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function formatDate(value: string) {
  return value?.replace('T', ' ').slice(0, 16)
}

onMounted(async () => {
  loading.value = true
  try {
    const paper = await paperApi(recordId)
    session.setPaper(paper)
    activeQuestionId.value = paper.questions[0]?.questionId || null
    updateRemaining()
    timer = window.setInterval(updateRemaining, 1000)
    autosaveTimer = window.setInterval(() => save(false), 30000)
  } finally {
    loading.value = false
  }
})

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
  if (autosaveTimer) window.clearInterval(autosaveTimer)
})
</script>

<style scoped>
.exam-workbench {
  width: 100%;
  min-height: calc(100vh - 64px);
  overflow-x: hidden;
  background:
    radial-gradient(circle at 0% 0%, rgba(20, 184, 166, 0.12), transparent 30%),
    radial-gradient(circle at 100% 0%, rgba(59, 130, 246, 0.1), transparent 30%),
    #f1f5f9;
}

.exam-topbar {
  display: flex;
  gap: 20px;
  align-items: stretch;
  justify-content: space-between;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.88);
  padding: 22px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.05);
  backdrop-filter: blur(16px);
}

.question-card {
  scroll-margin-top: 84px;
  border-width: 1px;
  border-radius: 8px;
  background: #fff;
  padding: 24px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.05);
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.question-card:hover {
  border-color: #99f6e4;
  box-shadow: 0 18px 38px rgba(15, 23, 42, 0.08);
}

.question-index {
  display: flex;
  aspect-ratio: 1 / 1;
  align-items: center;
  justify-content: center;
  border-width: 1px;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 600;
  transition: all 0.16s ease;
}

.option-list {
  display: grid;
  width: 100%;
  gap: 12px;
}

:deep(.option-choice) {
  width: 100%;
  min-height: 54px;
  margin-right: 0;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #fff;
  padding: 14px 16px;
  transition: border-color 0.16s ease, background-color 0.16s ease, box-shadow 0.16s ease;
}

:deep(.option-choice:hover),
:deep(.option-choice.is-selected) {
  border-color: #14b8a6;
  background: #f0fdfa;
  box-shadow: 0 8px 20px rgba(20, 184, 166, 0.08);
}

:deep(.option-choice .el-radio__label),
:deep(.option-choice .el-checkbox__label) {
  display: inline-flex;
  width: calc(100% - 24px);
  align-items: flex-start;
  gap: 10px;
  color: #334155;
  white-space: normal;
  line-height: 1.55;
}

.option-label {
  display: inline-flex;
  min-width: 28px;
  height: 28px;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  background: #f1f5f9;
  color: #0f172a;
  font-weight: 700;
}

.option-content {
  min-width: 0;
  flex: 1;
}

.answer-sheet-panel {
  align-self: start;
}

.exam-submit-actions {
  display: grid;
  gap: 10px;
}

.exam-submit-actions :deep(.el-button) {
  width: 100%;
  margin-left: 0;
  justify-content: center;
}

@media (max-width: 1024px) {
  .exam-topbar {
    flex-direction: column;
  }
}

@media (min-width: 1280px) {
  .answer-sheet-panel {
    position: sticky;
    top: 72px;
    z-index: 18;
    max-height: calc(100vh - 84px);
    overflow-y: auto;
  }
}
</style>

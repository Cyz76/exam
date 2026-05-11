<template>
  <div class="page-shell">
    <div class="toolbar">
      <div>
        <h2 class="section-title">题库管理</h2>
        <p class="muted mt-1">按课程和章节折叠查看题库，并按题型、难度、关键词组合筛选。</p>
      </div>
      <div class="flex flex-wrap gap-2">
        <el-input v-model="query.keyword" clearable placeholder="搜索题干、课程或章节" class="w-56" @keyup.enter="search" />
        <el-select v-model="query.difficulty" clearable placeholder="难度" class="w-36" @change="search">
          <el-option label="简单" value="EASY" />
          <el-option label="中等" value="MEDIUM" />
          <el-option label="困难" value="HARD" />
        </el-select>
        <el-select v-model="query.bankType" clearable placeholder="题库范围" class="w-40" @change="handleBankTypeChange">
          <el-option label="系统公共题库" value="PUBLIC" />
          <el-option :label="auth.hasRole('ADMIN') ? '教师私有题库' : '我的私有题库'" value="PRIVATE" />
        </el-select>
        <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增题目</el-button>
        <el-button :icon="Upload" @click="importVisible = true">JSON 导入</el-button>
      </div>
    </div>

    <div class="grid min-w-0 gap-4 lg:grid-cols-[320px_minmax(0,1fr)]">
      <aside class="h-max rounded-md border border-slate-200 bg-white p-4 shadow-sm lg:sticky lg:top-20">
        <div class="mb-4 flex items-center justify-between">
          <div class="font-semibold text-slate-900">题库分类</div>
          <el-tag effect="plain">{{ totalCategoryCount }} 题</el-tag>
        </div>

        <div class="mb-4 rounded-md bg-slate-50 p-3">
          <div class="mb-2 text-sm font-medium text-slate-800">题型筛选</div>
          <div class="grid grid-cols-2 gap-2">
            <button
              v-for="item in typeFilters"
              :key="item.value || 'ALL'"
              class="rounded border px-2 py-1.5 text-sm"
              :class="query.type === item.value ? 'border-teal-600 bg-teal-50 font-medium text-teal-700' : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-100'"
              @click="selectType(item.value)"
            >
              {{ item.label }}
            </button>
          </div>
        </div>

        <button
          class="mb-3 flex w-full items-center justify-between rounded px-3 py-2 text-left text-sm"
          :class="!query.subject ? 'bg-teal-50 font-medium text-teal-700' : 'text-slate-700 hover:bg-slate-50'"
          @click="selectAll"
        >
          <span>全部课程</span>
          <span>{{ totalCategoryCount }}</span>
        </button>

        <el-scrollbar max-height="640px">
          <el-collapse v-model="expandedSubjects">
            <el-collapse-item v-for="subject in categories" :key="subject.subject" :name="subject.subject">
              <template #title>
                <div class="flex min-w-0 flex-1 items-center justify-between pr-2">
                  <span class="truncate text-sm font-medium text-slate-800">{{ subject.subject }}</span>
                  <div class="ml-2 flex items-center gap-2">
                    <span class="text-xs text-slate-500">{{ subject.count }}</span>
                    <el-button size="small" text type="primary" @click.stop="selectSubject(subject.subject)">查看</el-button>
                  </div>
                </div>
              </template>

              <div class="space-y-1 pb-2 pl-2">
                <button
                  v-for="chapter in subject.chapters"
                  :key="`${subject.subject}-${chapter.chapter}`"
                  class="flex w-full items-center justify-between rounded px-3 py-1.5 text-left text-xs"
                  :class="query.subject === subject.subject && query.chapter === chapter.chapter ? 'bg-slate-900 font-medium text-white' : 'text-slate-600 hover:bg-slate-50'"
                  @click="selectChapter(subject.subject, chapter.chapter)"
                >
                  <span class="truncate">{{ chapter.chapter }}</span>
                  <span class="ml-2">{{ chapter.count }}</span>
                </button>
              </div>
            </el-collapse-item>
          </el-collapse>
        </el-scrollbar>
      </aside>

      <section class="min-w-0 overflow-hidden">
        <div class="mb-3 flex flex-wrap items-center justify-between gap-3 rounded-md border border-slate-200 bg-white p-4 shadow-sm">
          <div>
            <div class="text-base font-semibold text-slate-900">{{ activeTitle }}</div>
            <div class="mt-1 text-sm text-slate-500">当前结果 {{ total }} 道题</div>
          </div>
          <div class="flex flex-wrap gap-2">
            <el-tag v-if="query.subject" closable @close="clearSubject">课程：{{ query.subject }}</el-tag>
            <el-tag v-if="query.chapter" closable @close="clearChapter">章节：{{ query.chapter }}</el-tag>
            <el-tag v-if="query.type" closable @close="selectType('')">题型：{{ typeLabel(query.type as QuestionType) }}</el-tag>
            <el-tag v-if="query.difficulty" closable @close="query.difficulty = ''; search()">难度：{{ difficultyLabel(query.difficulty) }}</el-tag>
            <el-tag v-if="query.bankType" closable @close="clearBankType">题库：{{ bankTypeLabel(query.bankType) }}</el-tag>
          </div>
        </div>

        <el-table
          v-if="loading || rows.length > 0"
          v-loading="loading"
          :data="rows"
          class="w-full rounded-md border border-slate-200"
          style="width: 100%"
          empty-text="暂无题目"
        >
          <el-table-column prop="stem" label="题干" min-width="320" show-overflow-tooltip />
          <el-table-column label="题库" width="120">
            <template #default="{ row }">
              <el-tag :type="bankTypeTag(row.bankType)" effect="plain">{{ bankTypeLabel(row) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="subject" label="课程" width="150" />
          <el-table-column prop="chapter" label="章节" width="160" show-overflow-tooltip />
          <el-table-column prop="type" label="题型" width="120">
            <template #default="{ row }">{{ typeLabel(row.type) }}</template>
          </el-table-column>
          <el-table-column prop="difficulty" label="难度" width="100">
            <template #default="{ row }">
              <el-tag :type="difficultyTag(row.difficulty)" effect="plain">{{ difficultyLabel(row.difficulty) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="score" label="分值" width="90" />
          <el-table-column label="操作" width="180">
            <template #default="{ row }">
              <el-button size="small" :disabled="row.editable === false" @click="openEdit(row)">编辑</el-button>
              <el-button size="small" type="danger" :disabled="row.editable === false" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <EmptyState
          v-else
          title="当前筛选没有题目"
          description="可以切换课程、章节、题型或难度筛选，也可以新增题目补充当前分类。"
        />

        <div v-if="total > 0" class="mt-4 flex justify-end">
          <el-pagination
            layout="total, prev, pager, next, sizes"
            :total="total"
            v-model:current-page="query.page"
            v-model:page-size="query.size"
            @current-change="load"
            @size-change="load"
          />
        </div>
      </section>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑题目' : '新增题目'" width="760px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="92px">
        <el-alert class="mb-4" :title="questionBankTip" type="info" show-icon :closable="false" />
        <el-form-item label="题干" prop="stem">
          <el-input v-model="form.stem" type="textarea" :rows="3" />
        </el-form-item>
        <div class="grid gap-3 md:grid-cols-3">
          <el-form-item label="题型" prop="type">
            <el-select v-model="form.type" class="w-full" @change="handleTypeChange">
              <el-option v-for="item in questionTypes" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="课程" prop="subject">
            <el-input v-model="form.subject" />
          </el-form-item>
          <el-form-item label="分值" prop="score">
            <el-input-number v-model="form.score" :min="0.5" :step="0.5" class="w-full" />
          </el-form-item>
        </div>
        <div class="grid gap-3 md:grid-cols-2">
          <el-form-item label="章节">
            <el-input v-model="form.chapter" />
          </el-form-item>
          <el-form-item label="难度">
            <el-select v-model="form.difficulty" class="w-full">
              <el-option label="简单" value="EASY" />
              <el-option label="中等" value="MEDIUM" />
              <el-option label="困难" value="HARD" />
            </el-select>
          </el-form-item>
        </div>

        <el-form-item v-if="needsOptions" label="选项">
          <div class="w-full space-y-2">
            <div v-for="(option, index) in form.options" :key="index" class="grid grid-cols-[72px_1fr_88px_64px] items-center gap-2">
              <el-input v-model="option.label" aria-label="选项标识" />
              <el-input v-model="option.content" aria-label="选项内容" />
              <el-checkbox v-model="option.correct">正确</el-checkbox>
              <el-button :icon="Delete" circle aria-label="删除选项" @click="form.options.splice(index, 1)" />
            </div>
            <el-button :icon="Plus" @click="addOption">添加选项</el-button>
          </div>
        </el-form-item>

        <el-form-item v-else label="答案 JSON">
          <div class="w-full">
            <el-input
              v-model="form.answerJson"
              type="textarea"
              :rows="6"
              resize="vertical"
              placeholder='例如 ["TCP"]，简答题可填写较长的参考答案要点'
            />
            <div class="mt-1 text-xs text-slate-500">
              填空题使用 JSON 数组保存可接受答案；简答题可保存完整参考答案，较长内容会自动换行显示。
            </div>
          </div>
        </el-form-item>

        <el-form-item label="解析">
          <el-input v-model="form.analysis" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="标签 JSON">
          <el-input v-model="form.tagsJson" type="textarea" :rows="2" resize="vertical" placeholder='例如 ["计算机网络","传输层"]' />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="importVisible" title="JSON 导入" width="680px">
      <el-input v-model="importText" type="textarea" :rows="12" placeholder='[{"stem":"题干","type":"SINGLE","subject":"计算机网络","chapter":"传输层","score":5,"difficulty":"EASY","options":[...]}]' />
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doImport">导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Delete, Plus, Refresh, Upload } from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createQuestionApi,
  deleteQuestionApi,
  importQuestionsApi,
  questionCategoriesApi,
  questionsPageApi,
  updateQuestionApi,
  type QuestionPayload
} from '../../api/questions'
import EmptyState from '../../components/EmptyState.vue'
import { useAuthStore } from '../../stores/auth'
import type { Question, QuestionBankType, QuestionSubjectCategory, QuestionType } from '../../types/api'

const questionTypes: Array<{ label: string; value: QuestionType }> = [
  { label: '单选题', value: 'SINGLE' },
  { label: '多选题', value: 'MULTIPLE' },
  { label: '判断题', value: 'JUDGE' },
  { label: '填空题', value: 'FILL_BLANK' },
  { label: '简答题', value: 'SHORT_ANSWER' }
]

const typeFilters: Array<{ label: string; value: '' | QuestionType }> = [
  { label: '全部题型', value: '' },
  ...questionTypes
]

const auth = useAuthStore()
const loading = ref(false)
const saving = ref(false)
const rows = ref<Question[]>([])
const categories = ref<QuestionSubjectCategory[]>([])
const expandedSubjects = ref<string[]>([])
const total = ref(0)
const dialogVisible = ref(false)
const importVisible = ref(false)
const importText = ref('')
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()
const query = reactive({ page: 1, size: 20, keyword: '', type: '', subject: '', chapter: '', difficulty: '', bankType: '' })

const form = reactive<QuestionPayload>(defaultForm())
const needsOptions = computed(() => ['SINGLE', 'MULTIPLE', 'JUDGE'].includes(form.type))
const totalCategoryCount = computed(() => categories.value.reduce((sum, item) => sum + item.count, 0))
const activeTitle = computed(() => {
  if (query.subject && query.chapter) return `${query.subject} / ${query.chapter}`
  if (query.subject) return query.subject
  return '全部课程'
})
const questionBankTip = computed(() => {
  if (editingId.value) return '系统公共题库仅管理员可编辑；教师只能编辑自己的私有题目。'
  return auth.hasRole('ADMIN') ? '管理员新增题目默认进入系统公共题库。' : '教师新增题目默认进入自己的私有题库。'
})
const rules: FormRules = {
  stem: [{ required: true, message: '请输入题干', trigger: 'blur' }],
  type: [{ required: true, message: '请选择题型', trigger: 'change' }],
  subject: [{ required: true, message: '请输入课程', trigger: 'blur' }],
  score: [{ required: true, message: '请输入分值', trigger: 'change' }]
}

function defaultForm(): QuestionPayload {
  return {
    stem: '',
    type: 'SINGLE',
    subject: query.subject || '计算机网络',
    chapter: query.chapter || '',
    difficulty: 'MEDIUM',
    score: 5,
    analysis: '',
    answerJson: '',
    tagsJson: '[]',
    options: [
      { label: 'A', content: '', sortOrder: 1, correct: true },
      { label: 'B', content: '', sortOrder: 2, correct: false }
    ]
  }
}

function resetForm(data?: Question) {
  Object.assign(form, data ? JSON.parse(JSON.stringify(data)) : defaultForm())
}

function typeLabel(type: QuestionType) {
  return questionTypes.find(item => item.value === type)?.label || type
}

function difficultyLabel(difficulty: string) {
  const map: Record<string, string> = { EASY: '简单', MEDIUM: '中等', HARD: '困难' }
  return map[difficulty] || difficulty
}

function difficultyTag(difficulty: string) {
  if (difficulty === 'EASY') return 'success'
  if (difficulty === 'HARD') return 'danger'
  return 'warning'
}

function bankTypeLabel(value: Question | QuestionBankType | string) {
  const bankType = typeof value === 'string' ? value : value.bankType
  if (bankType === 'PRIVATE') return auth.hasRole('ADMIN') ? '教师私有' : '我的私有'
  return '系统公共'
}

function bankTypeTag(value?: QuestionBankType | string) {
  return value === 'PRIVATE' ? 'warning' : 'success'
}

function handleTypeChange() {
  if (form.type === 'JUDGE') {
    form.options = [
      { label: 'true', content: '正确', sortOrder: 1, correct: true },
      { label: 'false', content: '错误', sortOrder: 2, correct: false }
    ]
  }
}

function addOption() {
  const label = String.fromCharCode(65 + form.options.length)
  form.options.push({ label, content: '', sortOrder: form.options.length + 1, correct: false })
}

async function loadCategories() {
  categories.value = await questionCategoriesApi(query.bankType)
  if (expandedSubjects.value.length === 0) {
    expandedSubjects.value = categories.value.slice(0, 3).map(item => item.subject)
  }
}

async function load() {
  loading.value = true
  try {
    const page = await questionsPageApi(query)
    rows.value = page.records
    total.value = page.total
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function ensureExpanded(subject: string) {
  if (!expandedSubjects.value.includes(subject)) {
    expandedSubjects.value = [...expandedSubjects.value, subject]
  }
}

function selectAll() {
  query.subject = ''
  query.chapter = ''
  search()
}

function selectSubject(subject: string) {
  query.subject = subject
  query.chapter = ''
  ensureExpanded(subject)
  search()
}

function selectChapter(subject: string, chapter: string) {
  query.subject = subject
  query.chapter = chapter
  ensureExpanded(subject)
  search()
}

function selectType(type: '' | QuestionType) {
  query.type = type
  search()
}

function clearSubject() {
  query.subject = ''
  query.chapter = ''
  search()
}

function clearChapter() {
  query.chapter = ''
  search()
}

async function clearBankType() {
  query.bankType = ''
  await handleBankTypeChange()
}

async function handleBankTypeChange() {
  query.subject = ''
  query.chapter = ''
  query.page = 1
  expandedSubjects.value = []
  await Promise.all([loadCategories(), load()])
}

function resetFilters() {
  query.keyword = ''
  query.type = ''
  query.subject = ''
  query.chapter = ''
  query.difficulty = ''
  query.bankType = ''
  handleBankTypeChange()
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row: Question) {
  if (row.editable === false) {
    ElMessage.warning('系统公共题库仅管理员可编辑，教师只能编辑自己的私有题目')
    return
  }
  editingId.value = row.id
  resetForm(row)
  dialogVisible.value = true
}

async function save() {
  await formRef.value?.validate()
  saving.value = true
  try {
    if (editingId.value) await updateQuestionApi(editingId.value, form)
    else await createQuestionApi(form)
    ElMessage.success('题目已保存')
    dialogVisible.value = false
    await Promise.all([loadCategories(), load()])
  } finally {
    saving.value = false
  }
}

async function remove(row: Question) {
  if (row.editable === false) {
    ElMessage.warning('系统公共题库仅管理员可删除，教师只能删除自己的私有题目')
    return
  }
  await ElMessageBox.confirm('确认删除该题目？', '删除题目', { type: 'warning' })
  await deleteQuestionApi(row.id)
  ElMessage.success('题目已删除')
  await Promise.all([loadCategories(), load()])
}

async function doImport() {
  const parsed = JSON.parse(importText.value) as QuestionPayload[]
  saving.value = true
  try {
    await importQuestionsApi(parsed)
    ElMessage.success('导入完成')
    importVisible.value = false
    await Promise.all([loadCategories(), load()])
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadCategories(), load()])
})
</script>

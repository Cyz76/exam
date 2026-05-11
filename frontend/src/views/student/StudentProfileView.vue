<template>
  <div class="student-profile min-h-[calc(100vh-64px)] overflow-x-hidden">
    <section class="w-full px-4 py-6 sm:px-6 lg:px-8 xl:px-10">
      <div class="profile-hero overflow-hidden rounded-md border border-white/70 bg-white/80 shadow-sm backdrop-blur">
        <div class="relative grid gap-6 p-6 lg:grid-cols-[minmax(0,1fr)_420px] lg:p-8">
          <div class="absolute inset-0 bg-[linear-gradient(110deg,rgba(13,148,136,.18),rgba(59,130,246,.10),rgba(255,255,255,.35))]" />
          <div class="relative flex flex-col gap-6 sm:flex-row sm:items-center">
            <div class="group relative h-32 w-32 shrink-0">
              <el-avatar :size="128" :src="auth.avatarUrl || undefined" class="avatar-shell">
                <span class="text-4xl font-semibold">{{ initials }}</span>
              </el-avatar>
              <button
                class="absolute inset-x-3 bottom-3 rounded-md bg-slate-950/75 px-3 py-1.5 text-xs font-medium text-white opacity-0 backdrop-blur transition group-hover:opacity-100"
                type="button"
                @click="avatarInput?.click()"
              >
                更换头像
              </button>
              <input ref="avatarInput" class="hidden" type="file" accept="image/*" @change="handleAvatarChange" />
            </div>

            <div class="min-w-0">
              <div class="flex flex-wrap items-center gap-2">
                <el-tag type="success" effect="plain">学生账号</el-tag>
                <el-tag v-if="auth.user?.status === 1" type="primary" effect="plain">正常使用</el-tag>
                <el-tag v-else type="danger" effect="plain">已停用</el-tag>
              </div>
              <h1 class="mt-4 truncate text-3xl font-semibold text-slate-950">{{ form.nickname || auth.user?.nickname || auth.user?.username }}</h1>
              <p class="mt-2 text-sm text-slate-600">@{{ auth.user?.username }} · 在线考试学生端个人中心</p>
              <div class="mt-5 flex flex-wrap gap-2">
                <el-button type="primary" :icon="Camera" @click="avatarInput?.click()">上传头像</el-button>
                <el-button :disabled="!auth.avatarUrl" @click="auth.removeAvatar()">移除头像</el-button>
                <el-button :icon="RefreshLeft" @click="resetForm">恢复资料</el-button>
              </div>
            </div>
          </div>

          <div class="relative grid gap-3 sm:grid-cols-2">
            <div v-for="item in profileStats" :key="item.label" class="rounded-md border border-white/70 bg-white/75 p-4 shadow-sm">
              <div class="flex items-center justify-between gap-3">
                <div>
                  <div class="text-sm text-slate-500">{{ item.label }}</div>
                  <div class="mt-2 text-2xl font-semibold" :class="item.valueClass">{{ item.value }}</div>
                </div>
                <div class="flex h-10 w-10 items-center justify-center rounded-md" :class="item.iconClass">
                  <component :is="item.icon" class="h-5 w-5" />
                </div>
              </div>
              <div class="mt-2 truncate text-xs text-slate-500">{{ item.note }}</div>
            </div>
          </div>
        </div>
      </div>

      <section class="mt-6 grid gap-4 lg:grid-cols-[minmax(0,1fr)_380px]">
        <div class="min-w-0 rounded-md border border-slate-200 bg-white p-6 shadow-sm">
          <div class="mb-6 flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
            <div>
              <h2 class="text-xl font-semibold text-slate-900">基础资料</h2>
              <p class="mt-1 text-sm text-slate-500">完善昵称、邮箱和手机号，方便教师核对考试与成绩信息。</p>
            </div>
            <el-tag effect="plain">资料完整度 {{ profileCompletion }}%</el-tag>
          </div>

          <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
            <div class="grid gap-4 md:grid-cols-2">
              <el-form-item label="登录账号">
                <el-input :model-value="auth.user?.username" disabled />
              </el-form-item>
              <el-form-item label="账号角色">
                <el-input :model-value="roleText" disabled />
              </el-form-item>
              <el-form-item label="昵称" prop="nickname">
                <el-input v-model="form.nickname" maxlength="64" show-word-limit placeholder="请输入昵称" />
              </el-form-item>
              <el-form-item label="邮箱" prop="email">
                <el-input v-model="form.email" clearable placeholder="例如 student@example.com" />
              </el-form-item>
              <el-form-item label="手机号" prop="phone">
                <el-input v-model="form.phone" clearable maxlength="20" placeholder="请输入手机号" />
              </el-form-item>
              <el-form-item label="注册时间">
                <el-input :model-value="formatDate(auth.user?.createdAt)" disabled />
              </el-form-item>
            </div>

            <div class="mt-2 flex flex-wrap justify-end gap-2">
              <el-button @click="resetForm">取消修改</el-button>
              <el-button type="primary" :loading="saving" @click="saveProfile">保存资料</el-button>
            </div>
          </el-form>
        </div>

        <aside class="space-y-4">
          <div class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
            <h3 class="text-base font-semibold text-slate-900">资料完善情况</h3>
            <div class="mt-4 space-y-3">
              <div v-for="item in completionItems" :key="item.label" class="flex items-center justify-between gap-3 rounded-md bg-slate-50 px-3 py-2">
                <span class="text-sm text-slate-600">{{ item.label }}</span>
                <el-tag :type="item.done ? 'success' : 'info'" effect="plain">{{ item.done ? '已完成' : '可完善' }}</el-tag>
              </div>
            </div>
          </div>

          <div class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
            <h3 class="text-base font-semibold text-slate-900">学习概览</h3>
            <el-skeleton v-if="loadingScores" :rows="4" animated />
            <div v-else class="mt-4 space-y-3">
              <div class="flex items-center justify-between rounded-md bg-blue-50 px-3 py-3">
                <span class="text-sm text-blue-700">考试记录</span>
                <strong class="text-blue-900">{{ scores.length }}</strong>
              </div>
              <div class="flex items-center justify-between rounded-md bg-emerald-50 px-3 py-3">
                <span class="text-sm text-emerald-700">通过次数</span>
                <strong class="text-emerald-900">{{ passedCount }}</strong>
              </div>
              <div class="flex items-center justify-between rounded-md bg-amber-50 px-3 py-3">
                <span class="text-sm text-amber-700">平均成绩</span>
                <strong class="text-amber-900">{{ averageScore }}</strong>
              </div>
            </div>
          </div>

          <div class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
            <h3 class="text-base font-semibold text-slate-900">账号安全建议</h3>
            <div class="mt-3 space-y-2 text-sm leading-6 text-slate-600">
              <p>1. 考试前确认个人信息与班级名单一致，避免成绩归档错误。</p>
              <p>2. 不要将账号密码借给他人使用，考试记录会绑定当前账号。</p>
              <p>3. 头像为本机浏览器保存，可随时更换或移除。</p>
            </div>
          </div>
        </aside>
      </section>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { Camera, Collection, Finished, Medal, RefreshLeft, UserFilled } from '@element-plus/icons-vue'
import { myScoresApi } from '../../api/scores'
import { updateUserApi } from '../../api/users'
import { useAuthStore } from '../../stores/auth'
import type { Score } from '../../types/api'

const auth = useAuthStore()
const formRef = ref<FormInstance>()
const avatarInput = ref<HTMLInputElement>()
const saving = ref(false)
const loadingScores = ref(false)
const scores = ref<Score[]>([])

const form = reactive({
  nickname: '',
  email: '',
  phone: ''
})

const rules: FormRules = {
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { max: 64, message: '昵称不能超过 64 个字符', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
  ],
  phone: [
    { pattern: /^$|^[0-9+\-\s]{6,20}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ]
}

const initials = computed(() => {
  const name = form.nickname || auth.user?.nickname || auth.user?.username || 'S'
  return name.slice(0, 1).toUpperCase()
})

const roleText = computed(() => auth.roles.map(role => roleLabel(role)).join('、') || '学生')
const passedCount = computed(() => scores.value.filter(item => item.passed).length)
const averageScore = computed(() => {
  if (!scores.value.length) return '-'
  const total = scores.value.reduce((sum, item) => sum + Number(item.totalScore || 0), 0)
  return Number((total / scores.value.length).toFixed(1))
})

const completionItems = computed(() => [
  { label: '昵称', done: Boolean(form.nickname.trim()) },
  { label: '邮箱', done: Boolean(form.email.trim()) },
  { label: '手机号', done: Boolean(form.phone.trim()) },
  { label: '学生头像', done: Boolean(auth.avatarUrl) }
])

const profileCompletion = computed(() => {
  const finished = completionItems.value.filter(item => item.done).length
  return Math.round((finished / completionItems.value.length) * 100)
})

const profileStats = computed(() => [
  {
    label: '资料完整度',
    value: `${profileCompletion.value}%`,
    note: '完善后更便于考试身份确认',
    icon: UserFilled,
    iconClass: 'bg-teal-50 text-teal-700',
    valueClass: 'text-teal-700'
  },
  {
    label: '考试记录',
    value: scores.value.length,
    note: '我的成绩中已归档的考试',
    icon: Collection,
    iconClass: 'bg-blue-50 text-blue-700',
    valueClass: 'text-blue-700'
  },
  {
    label: '通过次数',
    value: passedCount.value,
    note: '按成绩是否达到及格线统计',
    icon: Finished,
    iconClass: 'bg-emerald-50 text-emerald-700',
    valueClass: 'text-emerald-700'
  },
  {
    label: '平均成绩',
    value: averageScore.value,
    note: '根据已完成考试计算',
    icon: Medal,
    iconClass: 'bg-amber-50 text-amber-700',
    valueClass: 'text-amber-700'
  }
])

function resetForm() {
  form.nickname = auth.user?.nickname || ''
  form.email = auth.user?.email || ''
  form.phone = auth.user?.phone || ''
}

async function saveProfile() {
  if (!auth.user || !formRef.value) return
  await formRef.value.validate()
  saving.value = true
  try {
    const updated = await updateUserApi(auth.user.id, {
      nickname: form.nickname.trim(),
      email: form.email.trim() || undefined,
      phone: form.phone.trim() || undefined
    })
    auth.setUser(updated)
    resetForm()
    ElMessage.success('个人资料已保存')
  } finally {
    saving.value = false
  }
}

function handleAvatarChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    input.value = ''
    return
  }
  if (file.size > 1024 * 1024) {
    ElMessage.warning('头像图片建议小于 1MB')
    input.value = ''
    return
  }

  const reader = new FileReader()
  reader.onload = () => {
    auth.setAvatar(String(reader.result || ''))
    ElMessage.success('头像已更新')
    input.value = ''
  }
  reader.readAsDataURL(file)
}

async function loadScores() {
  loadingScores.value = true
  try {
    scores.value = await myScoresApi()
  } finally {
    loadingScores.value = false
  }
}

function roleLabel(role: string) {
  const map: Record<string, string> = {
    STUDENT: '学生',
    TEACHER: '教师',
    ADMIN: '管理员'
  }
  return map[role] || role
}

function formatDate(value?: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : '-'
}

onMounted(() => {
  resetForm()
  loadScores()
})
</script>

<style scoped>
.student-profile {
  background:
    radial-gradient(circle at 8% 0%, rgba(20, 184, 166, 0.13), transparent 34%),
    radial-gradient(circle at 100% 0%, rgba(59, 130, 246, 0.13), transparent 34%),
    #f1f5f9;
}

.profile-hero {
  min-height: 260px;
}

.avatar-shell {
  border: 4px solid rgba(255, 255, 255, 0.86);
  box-shadow: 0 20px 42px rgba(15, 23, 42, 0.16);
}
</style>

<template>
  <main class="login-page">
    <div class="login-shade"></div>

    <header class="login-header">
      <div>
        <div class="text-2xl font-semibold tracking-normal text-white">在线考试系统</div>
        <div class="mt-1 text-sm text-white/72">Education Exam Console</div>
      </div>
      <router-link class="login-register-link" to="/register">注册学生账号</router-link>
    </header>

    <section class="login-stage">
      <aside class="login-side-panel" aria-label="系统概览" aria-hidden="true">
        <div class="inline-flex items-center gap-2 rounded-md border border-white/18 bg-white/12 px-3 py-2 text-sm text-white/82 backdrop-blur-md">
          <Collection class="h-4 w-4" />
          教学考试工作台
        </div>
        <h1 class="mt-6 max-w-xl text-5xl font-semibold leading-tight text-white">更清晰地组织考试、答题与阅卷。</h1>
        <p class="mt-5 max-w-lg text-base leading-7 text-white/78">
          面向教师、学生和管理员的统一入口，支持题库、考试、批阅、成绩分析的完整流程。
        </p>
        <div class="mt-8 grid max-w-xl grid-cols-3 gap-3">
          <div v-for="item in highlights" :key="item.label" class="rounded-md border border-white/18 bg-white/12 p-4 text-white backdrop-blur-md">
            <component :is="item.icon" class="h-5 w-5 text-cyan-100" />
            <div class="mt-3 text-lg font-semibold">{{ item.value }}</div>
            <div class="mt-1 text-xs text-white/70">{{ item.label }}</div>
          </div>
        </div>
      </aside>

      <section class="login-water-card" aria-label="账号登录">
        <div class="login-card-inner">
          <div class="mx-auto flex h-12 w-12 items-center justify-center rounded-md bg-white/28 text-white shadow-sm">
            <User class="h-6 w-6" />
          </div>
          <div class="mt-4 text-center">
            <h2 class="text-2xl font-semibold text-white">账号登录</h2>
            <p class="mt-2 text-sm text-white/72">选择账号身份，进入对应工作台。</p>
          </div>

          <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="login-form" @keyup.enter="submit">
            <el-form-item label="用户名" prop="username">
              <el-input v-model="form.username" autocomplete="username" size="large" :prefix-icon="User" />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input
                v-model="form.password"
                type="password"
                autocomplete="current-password"
                size="large"
                show-password
                :prefix-icon="Lock"
              />
            </el-form-item>
            <el-button type="primary" class="login-submit" size="large" :loading="loading" @click="submit">
              登录
              <ArrowRight class="ml-1 h-4 w-4" />
            </el-button>
          </el-form>

          <div class="mt-5 grid grid-cols-3 gap-2">
            <el-button class="quick-account" @click="fill('admin')">管理员</el-button>
            <el-button class="quick-account" @click="fill('teacher')">教师</el-button>
            <el-button class="quick-account" @click="fill('student')">学生</el-button>
          </div>

          <div class="mt-5 text-center text-sm text-white/70">
            没有账号？
            <router-link class="font-medium text-white underline decoration-white/40 underline-offset-4" to="/register">
              注册学生账号
            </router-link>
          </div>
        </div>
      </section>
    </section>
  </main>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ArrowRight, Checked, Collection, Lock, TrendCharts, User } from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: 'admin', password: 'Exam@123456' })

const highlights = [
  { label: '角色权限', value: 'RBAC', icon: Checked },
  { label: '成绩分析', value: 'Stats', icon: TrendCharts },
  { label: '题库管理', value: 'Bank', icon: Collection }
]

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

function fill(username: string) {
  form.username = username
  form.password = 'Exam@123456'
}

async function submit() {
  await formRef.value?.validate()
  loading.value = true
  try {
    await auth.login(form.username, form.password)
    ElMessage.success('登录成功')
    router.push(auth.hasRole('STUDENT') ? '/student/exams' : '/dashboard')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  position: relative;
  min-height: 100vh;
  overflow: hidden;
  background-image:
    linear-gradient(115deg, rgba(8, 24, 38, 0.84), rgba(17, 94, 89, 0.48), rgba(10, 20, 36, 0.62)),
    url("https://images.unsplash.com/photo-1519389950473-47ba0277781c?auto=format&fit=crop&w=2400&q=80");
  background-position: center;
  background-size: cover;
}

.login-shade {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    linear-gradient(90deg, rgba(2, 6, 23, 0.2), transparent 45%, rgba(2, 6, 23, 0.18)),
    repeating-linear-gradient(90deg, rgba(255, 255, 255, 0.035) 0 1px, transparent 1px 112px);
}

.login-header {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 2rem clamp(1.25rem, 4vw, 4rem);
}

.login-register-link {
  border: 1px solid rgba(255, 255, 255, 0.24);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.12);
  color: rgba(255, 255, 255, 0.9);
  padding: 0.625rem 1rem;
  font-size: 0.875rem;
  backdrop-filter: blur(12px);
  transition: background-color 0.25s ease, border-color 0.25s ease;
}

.login-register-link:hover {
  border-color: rgba(255, 255, 255, 0.42);
  background: rgba(255, 255, 255, 0.2);
}

.login-stage {
  position: relative;
  z-index: 1;
  display: flex;
  min-height: calc(100vh - 116px);
  align-items: center;
  justify-content: center;
  padding: 0 clamp(1.25rem, 4vw, 4rem) 4rem;
}

.login-side-panel {
  display: none;
}

.login-water-card {
  width: min(86vw, 520px);
  aspect-ratio: 1;
  border: 1px solid rgba(255, 255, 255, 0.48);
  border-radius: 50%;
  background:
    radial-gradient(circle at 30% 18%, rgba(255, 255, 255, 0.38), transparent 28%),
    linear-gradient(145deg, rgba(103, 232, 249, 0.2), rgba(255, 255, 255, 0.08) 46%, rgba(20, 184, 166, 0.1)),
    rgba(255, 255, 255, 0.045);
  box-shadow:
    0 30px 100px rgba(2, 6, 23, 0.34),
    inset 0 1px 1px rgba(255, 255, 255, 0.58),
    inset 0 -34px 80px rgba(14, 165, 233, 0.08),
    inset 22px 18px 70px rgba(255, 255, 255, 0.07);
  backdrop-filter: blur(32px) saturate(170%);
  transition: border-radius 0.55s cubic-bezier(0.2, 0.85, 0.2, 1), transform 0.35s ease, box-shadow 0.35s ease;
}

.login-water-card:hover,
.login-water-card:focus-within {
  border-radius: 28px;
  transform: translateY(-4px);
  box-shadow:
    0 36px 118px rgba(2, 6, 23, 0.4),
    inset 0 1px 1px rgba(255, 255, 255, 0.66),
    inset 0 -34px 80px rgba(14, 165, 233, 0.1),
    inset 22px 18px 70px rgba(255, 255, 255, 0.08);
}

.login-card-inner {
  display: flex;
  height: 100%;
  flex-direction: column;
  justify-content: center;
  padding: clamp(2.25rem, 5vw, 4.25rem);
}

.login-form {
  margin-top: 1.5rem;
}

.login-submit {
  width: 100%;
  border: 0;
  background: #0f766e;
  font-weight: 600;
}

.login-submit:hover {
  background: #115e59;
}

.quick-account {
  margin-left: 0 !important;
  border-color: rgba(255, 255, 255, 0.28);
  background: rgba(255, 255, 255, 0.16);
  color: rgba(255, 255, 255, 0.92);
}

.quick-account:hover {
  border-color: rgba(255, 255, 255, 0.46);
  background: rgba(255, 255, 255, 0.24);
  color: #fff;
}

:deep(.login-form .el-form-item__label) {
  color: rgba(255, 255, 255, 0.88);
  font-weight: 600;
}

:deep(.login-form .el-input__wrapper) {
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: none;
}

:deep(.login-form .el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 2px rgba(20, 184, 166, 0.36);
}

@media (max-width: 1024px) {
  .login-side-panel {
    display: none;
  }
}

@media (max-width: 640px) {
  .login-header {
    padding: 1.25rem;
  }

  .login-register-link {
    display: none;
  }

  .login-stage {
    min-height: calc(100vh - 86px);
    padding: 0 1rem 2rem;
  }

  .login-water-card {
    width: min(100%, 430px);
    min-height: 560px;
    aspect-ratio: auto;
    border-radius: 28px;
  }
}
</style>

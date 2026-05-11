<template>
  <main class="register-page">
    <div class="register-shade"></div>

    <header class="register-header">
      <router-link class="brand-link" to="/login">
        <div class="flex h-10 w-10 items-center justify-center rounded-md bg-white/16 text-white backdrop-blur-md">
          <Back class="h-5 w-5" />
        </div>
        <div>
          <div class="text-lg font-semibold text-white">在线考试系统</div>
          <div class="text-xs text-white/70">返回登录入口</div>
        </div>
      </router-link>
    </header>

    <section class="register-stage">
      <div class="register-card">
        <div class="register-card-header">
          <div class="flex h-12 w-12 items-center justify-center rounded-md bg-cyan-100/24 text-white">
            <UserFilled class="h-6 w-6" />
          </div>
          <div>
            <h1 class="text-2xl font-semibold text-white">学生账号注册</h1>
            <p class="mt-1 text-sm text-white/72">创建账号后即可参加已发布考试并查看成绩反馈。</p>
          </div>
        </div>

        <div class="mt-6 grid gap-3 sm:grid-cols-3">
          <div v-for="item in steps" :key="item.label" class="rounded-md border border-white/16 bg-white/10 p-3 text-white/86">
            <component :is="item.icon" class="h-5 w-5 text-cyan-100" />
            <div class="mt-2 text-sm font-medium">{{ item.label }}</div>
            <div class="mt-1 text-xs text-white/58">{{ item.note }}</div>
          </div>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="register-form" @keyup.enter="submit">
          <div class="grid gap-3 sm:grid-cols-2">
            <el-form-item label="用户名" prop="username">
              <el-input v-model="form.username" autocomplete="username" size="large" :prefix-icon="User" placeholder="例如 student01" />
            </el-form-item>
            <el-form-item label="昵称" prop="nickname">
              <el-input v-model="form.nickname" size="large" :prefix-icon="Postcard" placeholder="你的姓名或昵称" />
            </el-form-item>
          </div>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              autocomplete="new-password"
              size="large"
              show-password
              :prefix-icon="Lock"
              placeholder="至少 8 位"
            />
          </el-form-item>

          <el-form-item label="邮箱">
            <el-input v-model="form.email" type="email" size="large" :prefix-icon="Message" placeholder="用于接收考试通知，可选" />
          </el-form-item>

          <el-button type="primary" class="register-submit" size="large" :loading="loading" @click="submit">
            创建学生账号
            <ArrowRight class="ml-1 h-4 w-4" />
          </el-button>
        </el-form>

        <div class="mt-5 flex flex-col gap-3 text-sm text-white/72 sm:flex-row sm:items-center sm:justify-between">
          <span>已有账号？</span>
          <router-link class="login-link" to="/login">返回登录</router-link>
        </div>
      </div>
    </section>
  </main>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ArrowRight, Back, DocumentChecked, Lock, Message, Postcard, Reading, User, UserFilled } from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { registerApi } from '../../api/users'

const router = useRouter()
const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: '', nickname: '', password: '', email: '' })

const steps = [
  { label: '身份注册', note: '默认学生角色', icon: UserFilled },
  { label: '参加考试', note: '进入已发布考试', icon: Reading },
  { label: '成绩反馈', note: '查看逐题结果', icon: DocumentChecked }
]

const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 32, message: '用户名长度为 3 到 32 位', trigger: 'blur' }
  ],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  password: [{ required: true, min: 8, message: '密码至少 8 位', trigger: 'blur' }]
}

async function submit() {
  await formRef.value?.validate()
  loading.value = true
  try {
    await registerApi(form)
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-page {
  position: relative;
  min-height: 100vh;
  overflow: hidden;
  background-image:
    linear-gradient(120deg, rgba(7, 24, 42, 0.82), rgba(20, 94, 113, 0.42), rgba(2, 6, 23, 0.7)),
    url("https://images.unsplash.com/photo-1524995997946-a1c2e315a42f?auto=format&fit=crop&w=2400&q=80");
  background-position: center;
  background-size: cover;
}

.register-shade {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    radial-gradient(circle at 50% 20%, rgba(125, 211, 252, 0.18), transparent 34%),
    linear-gradient(90deg, rgba(2, 6, 23, 0.2), transparent 44%, rgba(2, 6, 23, 0.22));
}

.register-header {
  position: relative;
  z-index: 1;
  padding: 2rem clamp(1.25rem, 4vw, 4rem);
}

.brand-link {
  display: inline-flex;
  align-items: center;
  gap: 0.75rem;
}

.register-stage {
  position: relative;
  z-index: 1;
  display: flex;
  min-height: calc(100vh - 116px);
  align-items: center;
  justify-content: center;
  padding: 0 1.25rem 4rem;
}

.register-card {
  width: min(94vw, 720px);
  border: 1px solid rgba(255, 255, 255, 0.42);
  border-radius: 28px;
  background:
    radial-gradient(circle at 28% 12%, rgba(255, 255, 255, 0.28), transparent 32%),
    linear-gradient(145deg, rgba(103, 232, 249, 0.18), rgba(255, 255, 255, 0.075), rgba(20, 184, 166, 0.1)),
    rgba(255, 255, 255, 0.055);
  box-shadow:
    0 34px 110px rgba(2, 6, 23, 0.38),
    inset 0 1px 1px rgba(255, 255, 255, 0.56),
    inset 0 -28px 70px rgba(14, 165, 233, 0.08);
  backdrop-filter: blur(32px) saturate(168%);
  padding: clamp(1.5rem, 4vw, 2.75rem);
}

.register-card-header {
  display: flex;
  align-items: center;
  gap: 1rem;
}

.register-form {
  margin-top: 1.5rem;
}

.register-submit {
  width: 100%;
  border: 0;
  background: #0f766e;
  font-weight: 600;
}

.register-submit:hover {
  background: #115e59;
}

.login-link {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 1px solid rgba(255, 255, 255, 0.26);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.12);
  color: #fff;
  padding: 0.55rem 0.9rem;
}

.login-link:hover {
  background: rgba(255, 255, 255, 0.22);
}

:deep(.register-form .el-form-item__label) {
  color: rgba(255, 255, 255, 0.88);
  font-weight: 600;
}

:deep(.register-form .el-input__wrapper) {
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: none;
}

:deep(.register-form .el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 2px rgba(20, 184, 166, 0.36);
}

@media (max-width: 640px) {
  .register-header {
    padding: 1.25rem;
  }

  .register-stage {
    min-height: calc(100vh - 88px);
    padding: 0 1rem 2rem;
  }

  .register-card-header {
    align-items: flex-start;
  }
}
</style>

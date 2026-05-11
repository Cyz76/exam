<template>
  <div class="min-h-screen bg-slate-100">
    <header class="student-header">
      <div class="student-header__shell">
        <button class="brand-pill" @click="router.push('/student/exams')">
          <span class="brand-pill__icon">
            <Reading class="h-5 w-5" />
          </span>
          <span class="brand-pill__copy">
            <span class="brand-pill__title">基于SpringBoot的在线考试系统</span>
            <span class="brand-pill__subtitle">Student Exam Portal</span>
          </span>
        </button>

        <nav class="student-nav hidden md:flex">
          <button
            v-for="item in navItems"
            :key="item.key"
            class="student-nav__item"
            :class="{ 'is-active': isNavActive(item) }"
            @click="goNav(item)"
          >
            <span class="student-nav__icon">
              <component :is="item.icon" class="h-4 w-4" />
            </span>
            <span>{{ item.label }}</span>
          </button>
        </nav>

        <div class="student-header__actions">
          <span class="student-role hidden xl:inline-flex">学生端</span>
          <el-dropdown trigger="click" @command="handleCommand">
            <button class="student-user-trigger">
              <el-avatar :size="34" :src="auth.avatarUrl || undefined" class="student-user-trigger__avatar">
                {{ auth.avatarUrl ? '' : avatarText }}
              </el-avatar>
              <span class="student-user-trigger__copy">
                <span class="student-user-trigger__name">{{ auth.user?.nickname || auth.user?.username }}</span>
                <span class="student-user-trigger__meta">个人中心</span>
              </span>
              <ArrowDown class="student-user-trigger__arrow h-4 w-4" />
            </button>
            <template #dropdown>
              <el-dropdown-menu class="student-user-menu">
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="scores">我的成绩</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>

      <div class="student-header__mobile md:hidden">
        <el-scrollbar>
          <div class="student-header__mobile-nav">
            <button
              v-for="item in navItems"
              :key="item.key"
              class="student-header__mobile-item"
              :class="{ 'is-active': isNavActive(item) }"
              @click="goNav(item)"
            >
              <span class="student-nav__icon">
                <component :is="item.icon" class="h-4 w-4" />
              </span>
              <span>{{ item.label }}</span>
            </button>
          </div>
        </el-scrollbar>
      </div>
    </header>

    <main class="min-w-0 overflow-x-hidden">
      <router-view />
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick } from 'vue'
import type { Component } from 'vue'
import { ArrowDown, Finished, House, Reading, User } from '@element-plus/icons-vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

type StudentNavItem = {
  key: string
  label: string
  path: string
  hash?: string
  icon: Component
}

const navItems: StudentNavItem[] = [
  { key: 'home', label: '学生首页', path: '/student/exams', icon: House },
  { key: 'exam-list', label: '在线考试', path: '/student/exams', hash: '#exam-list', icon: Reading },
  { key: 'scores', label: '我的成绩', path: '/student/scores', icon: Finished },
  { key: 'profile', label: '个人中心', path: '/student/profile', icon: User }
]

const avatarText = computed(() => {
  const name = auth.user?.nickname || auth.user?.username || 'S'
  return name.slice(0, 1).toUpperCase()
})

async function handleCommand(command: string) {
  if (command === 'logout') {
    await auth.logout()
    router.push('/login')
    return
  }
  if (command === 'scores') {
    router.push('/student/scores')
    return
  }
  router.push('/student/profile')
}

function isNavActive(item: StudentNavItem) {
  if (item.hash) {
    return route.path === item.path && route.hash === item.hash
  }
  return route.path === item.path && !route.hash
}

async function goNav(item: StudentNavItem) {
  await router.push({ path: item.path, hash: item.hash })
  if (item.hash) {
    await nextTick()
    document.querySelector(item.hash)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}
</script>

<style scoped>
.student-header {
  position: sticky;
  top: 0;
  z-index: 30;
  border-bottom: 1px solid rgba(226, 232, 240, 0.9);
  background: rgba(255, 255, 255, 0.84);
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.05);
  backdrop-filter: blur(18px);
}

.student-header__shell {
  display: grid;
  grid-template-columns: minmax(0, 320px) minmax(0, 1fr) auto;
  align-items: center;
  gap: 20px;
  min-height: 72px;
  width: 100%;
  padding: 0 24px;
}

.brand-pill {
  display: inline-flex;
  min-width: 0;
  align-items: center;
  gap: 12px;
  justify-self: start;
  border: 1px solid rgba(226, 232, 240, 0.86);
  border-radius: 999px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.96), rgba(240, 253, 250, 0.92));
  padding: 8px 16px 8px 10px;
  text-align: left;
  transition: border-color 0.18s ease, box-shadow 0.18s ease, transform 0.18s ease;
}

.brand-pill:hover {
  border-color: rgba(45, 212, 191, 0.6);
  box-shadow: 0 12px 24px rgba(13, 148, 136, 0.12);
  transform: translateY(-1px);
}

.brand-pill__icon {
  display: inline-flex;
  width: 42px;
  height: 42px;
  flex: 0 0 auto;
  align-items: center;
  justify-content: center;
  border-radius: 14px;
  background: linear-gradient(135deg, #0f766e, #14b8a6);
  color: #fff;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.2);
}

.brand-pill__copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
}

.brand-pill__title {
  overflow: hidden;
  color: #0f172a;
  font-size: 15px;
  font-weight: 700;
  line-height: 1.2;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.brand-pill__subtitle {
  margin-top: 2px;
  color: #94a3b8;
  font-size: 12px;
  line-height: 1.2;
}

.student-nav {
  display: flex;
  min-width: 0;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.student-nav__item {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  border: 1px solid transparent;
  border-radius: 999px;
  padding: 8px 14px;
  color: #64748b;
  font-size: 14px;
  font-weight: 600;
  transition: background-color 0.18s ease, border-color 0.18s ease, color 0.18s ease, box-shadow 0.18s ease;
}

.student-nav__item:hover {
  border-color: rgba(226, 232, 240, 0.9);
  background: rgba(255, 255, 255, 0.94);
  color: #0f172a;
}

.student-nav__item.is-active {
  border-color: rgba(45, 212, 191, 0.38);
  background: rgba(240, 253, 250, 0.96);
  color: #0f766e;
  box-shadow: 0 8px 18px rgba(20, 184, 166, 0.12);
}

.student-nav__icon {
  display: inline-flex;
  width: 28px;
  height: 28px;
  align-items: center;
  justify-content: center;
  border-radius: 999px;
  background: rgba(148, 163, 184, 0.12);
}

.student-nav__item.is-active .student-nav__icon {
  background: rgba(20, 184, 166, 0.14);
}

.student-header__actions {
  display: flex;
  align-items: center;
  justify-self: end;
  gap: 12px;
}

.student-role {
  align-items: center;
  border: 1px solid rgba(45, 212, 191, 0.28);
  border-radius: 999px;
  background: rgba(240, 253, 250, 0.92);
  color: #0f766e;
  font-size: 12px;
  font-weight: 700;
  padding: 7px 12px;
}

.student-user-trigger {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  border: 1px solid rgba(226, 232, 240, 0.95);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.92);
  padding: 6px 10px 6px 8px;
  color: #334155;
  box-shadow: 0 6px 18px rgba(15, 23, 42, 0.04);
  transition: border-color 0.18s ease, box-shadow 0.18s ease, transform 0.18s ease;
}

.student-user-trigger:hover {
  border-color: rgba(45, 212, 191, 0.42);
  box-shadow: 0 14px 28px rgba(15, 23, 42, 0.08);
  transform: translateY(-1px);
}

.student-user-trigger__avatar {
  flex: 0 0 auto;
}

.student-user-trigger__copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  align-items: flex-start;
}

.student-user-trigger__name {
  max-width: 140px;
  overflow: hidden;
  color: #0f172a;
  font-size: 14px;
  font-weight: 700;
  line-height: 1.15;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.student-user-trigger__meta {
  margin-top: 2px;
  color: #94a3b8;
  font-size: 12px;
  line-height: 1.15;
}

.student-user-trigger__arrow {
  color: #94a3b8;
  flex: 0 0 auto;
}

.student-header__mobile {
  border-top: 1px solid rgba(226, 232, 240, 0.78);
  background: rgba(255, 255, 255, 0.72);
  padding: 10px 16px 12px;
}

.student-header__mobile-nav {
  display: flex;
  gap: 10px;
}

.student-header__mobile-item {
  display: inline-flex;
  flex: 0 0 auto;
  align-items: center;
  gap: 8px;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.92);
  padding: 8px 12px;
  color: #64748b;
  font-size: 13px;
  font-weight: 600;
}

.student-header__mobile-item.is-active {
  border-color: rgba(45, 212, 191, 0.38);
  background: rgba(240, 253, 250, 0.96);
  color: #0f766e;
}

@media (max-width: 1100px) {
  .student-header__shell {
    grid-template-columns: minmax(0, 1fr) auto;
  }

  .student-nav {
    justify-content: flex-start;
  }
}

@media (max-width: 767px) {
  .student-header__shell {
    min-height: 68px;
    padding: 0 16px;
  }

  .brand-pill {
    padding-right: 12px;
  }

  .brand-pill__title {
    max-width: 180px;
    font-size: 14px;
  }

  .brand-pill__subtitle,
  .student-user-trigger__meta,
  .student-user-trigger__arrow {
    display: none;
  }

  .student-user-trigger {
    padding-right: 8px;
  }

  .student-user-trigger__name {
    max-width: 72px;
    font-size: 13px;
  }
}
</style>

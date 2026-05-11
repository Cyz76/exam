<template>
  <div class="min-h-screen bg-slate-50">
    <aside class="fixed inset-y-0 left-0 z-20 hidden w-64 border-r border-slate-200 bg-white lg:block">
      <div class="flex h-16 items-center border-b border-slate-200 px-5">
        <div>
          <div class="text-lg font-semibold text-slate-900">在线考试系统</div>
          <div class="text-xs text-slate-500">Education Exam Console</div>
        </div>
      </div>
      <el-menu :default-active="route.path" router class="border-0">
        <el-menu-item v-for="item in permission.menus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
    </aside>

    <div class="min-w-0 overflow-x-hidden lg:pl-64">
      <header class="sticky top-0 z-10 flex h-16 items-center justify-between border-b border-slate-200 bg-white/95 px-4 backdrop-blur sm:px-6 lg:px-8">
        <div>
          <h1 class="text-lg font-semibold text-slate-900">{{ route.meta.title || '工作台' }}</h1>
          <p class="hidden text-xs text-slate-500 sm:block">账号角色：{{ auth.roles.join(' / ') }}</p>
        </div>
        <div class="flex items-center gap-3">
          <el-tag type="success" effect="plain">{{ auth.user?.nickname || auth.user?.username }}</el-tag>
          <el-button :icon="SwitchButton" aria-label="退出登录" @click="handleLogout">退出</el-button>
        </div>
      </header>

      <div class="border-b border-slate-200 bg-white px-4 py-2 lg:hidden">
        <el-scrollbar>
          <div class="flex gap-2">
            <el-button
              v-for="item in permission.menus"
              :key="item.path"
              :type="route.path === item.path ? 'primary' : 'default'"
              @click="router.push(item.path)"
            >
              <el-icon class="mr-1"><component :is="item.icon" /></el-icon>
              {{ item.title }}
            </el-button>
          </div>
        </el-scrollbar>
      </div>

      <main class="min-w-0 overflow-x-hidden">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { SwitchButton } from '@element-plus/icons-vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { usePermissionStore } from '../stores/permission'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const permission = usePermissionStore()

async function handleLogout() {
  await auth.logout()
  router.push('/login')
}
</script>

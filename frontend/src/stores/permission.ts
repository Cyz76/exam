import { computed } from 'vue'
import { defineStore } from 'pinia'
import {
  DataAnalysis,
  Document,
  EditPen,
  Files,
  Finished,
  House,
  Notebook,
  User
} from '@element-plus/icons-vue'
import { useAuthStore } from './auth'

export interface MenuItem {
  path: string
  title: string
  roles: string[]
  icon: unknown
}

export const menuCatalog: MenuItem[] = [
  { path: '/dashboard', title: '仪表盘', roles: ['ADMIN', 'TEACHER'], icon: House },
  { path: '/users', title: '用户管理', roles: ['ADMIN'], icon: User },
  { path: '/questions', title: '题库管理', roles: ['ADMIN', 'TEACHER'], icon: Notebook },
  { path: '/exams', title: '考试管理', roles: ['ADMIN', 'TEACHER'], icon: Files },
  { path: '/student/exams', title: '在线考试', roles: ['STUDENT'], icon: EditPen },
  { path: '/student/scores', title: '我的成绩', roles: ['STUDENT'], icon: Finished },
  { path: '/grading', title: '阅卷中心', roles: ['TEACHER'], icon: Document },
  { path: '/analytics', title: '统计分析', roles: ['ADMIN', 'TEACHER'], icon: DataAnalysis }
]

export const usePermissionStore = defineStore('permission', () => {
  const auth = useAuthStore()
  const menus = computed(() => menuCatalog.filter(item => auth.hasAnyRole(item.roles)))
  return { menus }
})

import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes: RouteRecordRaw[] = [
  { path: '/login', component: () => import('../views/auth/LoginView.vue'), meta: { public: true } },
  { path: '/register', component: () => import('../views/auth/RegisterView.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', component: () => import('../views/dashboard/DashboardView.vue'), meta: { roles: ['ADMIN', 'TEACHER'], title: '仪表盘' } },
      { path: 'users', component: () => import('../views/users/UserManagementView.vue'), meta: { roles: ['ADMIN'], title: '用户管理' } },
      { path: 'questions', component: () => import('../views/questions/QuestionBankView.vue'), meta: { roles: ['ADMIN', 'TEACHER'], title: '题库管理' } },
      { path: 'exams', component: () => import('../views/exams/ExamManagementView.vue'), meta: { roles: ['ADMIN', 'TEACHER'], title: '考试管理' } },
      { path: 'grading', component: () => import('../views/grading/GradingCenterView.vue'), meta: { roles: ['TEACHER'], title: '阅卷中心' } },
      { path: 'analytics', component: () => import('../views/analytics/AnalyticsView.vue'), meta: { roles: ['ADMIN', 'TEACHER'], title: '统计分析' } }
    ]
  },
  {
    path: '/student',
    component: () => import('../layouts/StudentLayout.vue'),
    redirect: '/student/exams',
    meta: { roles: ['STUDENT'] },
    children: [
      { path: 'exams', component: () => import('../views/student/AvailableExamsView.vue'), meta: { roles: ['STUDENT'], title: '学生首页' } },
      { path: 'scores', component: () => import('../views/scores/MyScoresView.vue'), meta: { roles: ['STUDENT'], title: '我的成绩' } },
      { path: 'profile', component: () => import('../views/student/StudentProfileView.vue'), meta: { roles: ['STUDENT'], title: '个人中心' } },
      { path: 'exam/:recordId', component: () => import('../views/student/OnlineExamView.vue'), meta: { roles: ['STUDENT'], title: '在线答题' } }
    ]
  },
  { path: '/scores', redirect: '/student/scores' },
  { path: '/exam/:recordId', redirect: to => `/student/exam/${to.params.recordId}` },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

function defaultPath(roles: string[]) {
  if (roles.includes('STUDENT')) return '/student/exams'
  return '/dashboard'
}

router.beforeEach(async (to, _from, next) => {
  const auth = useAuthStore()
  if (to.meta.public) {
    if (auth.isLoggedIn && to.path === '/login') return next(defaultPath(auth.roles))
    return next()
  }
  if (!auth.isLoggedIn) return next('/login')
  if (!auth.user) await auth.fetchMe()
  const allowed = to.meta.roles as string[] | undefined
  if (!auth.hasAnyRole(allowed)) return next(defaultPath(auth.roles))
  return next()
})

export default router

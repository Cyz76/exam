import request from '../utils/request'
import type { DashboardStats, ExamStats } from '../types/api'

export function dashboardStatsApi() {
  return request.get<unknown, DashboardStats>('/stats/dashboard')
}

export function examStatsApi(examId: number) {
  return request.get<unknown, ExamStats>(`/stats/exams/${examId}`)
}

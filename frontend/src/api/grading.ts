import request from '../utils/request'
import type { GradingTask, Score } from '../types/api'

export function gradingTasksApi() {
  return request.get<unknown, GradingTask[]>('/grading/tasks')
}

export function gradeAnswerApi(answerId: number, data: { score: number; comment?: string }) {
  return request.put<unknown, void>(`/grading/answers/${answerId}`, data)
}

export function completeRecordApi(recordId: number) {
  return request.post<unknown, Score>(`/grading/records/${recordId}/complete`)
}

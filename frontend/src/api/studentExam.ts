import request from '../utils/request'
import type { Exam, ExamRecord, Paper, Score } from '../types/api'

export function availableExamsApi() {
  return request.get<unknown, Exam[]>('/student/exams/available')
}

export function startExamApi(examId: number) {
  return request.post<unknown, ExamRecord>(`/student/exams/${examId}/start`)
}

export function paperApi(recordId: number) {
  return request.get<unknown, Paper>(`/student/records/${recordId}/paper`)
}

export function saveAnswersApi(recordId: number, answers: Array<{ questionId: number; answerJson: string }>) {
  return request.put<unknown, void>(`/student/records/${recordId}/answers`, { answers })
}

export function submitExamApi(recordId: number) {
  return request.post<unknown, Score>(`/student/records/${recordId}/submit`)
}

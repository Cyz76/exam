import request from '../utils/request'
import type { Exam, ExamQuestion, PageResult } from '../types/api'

export interface ExamPayload {
  name: string
  description?: string
  durationMinutes: number
  startTime: string
  endTime: string
  totalScore: number
  passScore: number
  paperMode: string
}

export interface ExamQuestionPayload {
  questions: Array<{ questionId: number; score: number; sortOrder: number }>
}

export interface AutoGenerateExamPayload {
  subject: string
  bankType?: string
  difficultyMode?: 'BALANCED' | 'EASY' | 'MEDIUM' | 'HARD'
  chapters?: string[]
  singleCount: number
  singleScore: number
  multipleCount: number
  multipleScore: number
  judgeCount: number
  judgeScore: number
  fillBlankCount: number
  fillBlankScore: number
  shortAnswerCount: number
  shortAnswerScore: number
}

export function examsPageApi(params: { page: number; size: number; keyword?: string; status?: string }) {
  return request.get<unknown, PageResult<Exam>>('/exams/page', { params })
}

export function createExamApi(data: ExamPayload) {
  return request.post<unknown, Exam>('/exams', data)
}

export function updateExamApi(id: number, data: ExamPayload) {
  return request.put<unknown, Exam>(`/exams/${id}`, data)
}

export function assignExamQuestionsApi(id: number, data: ExamQuestionPayload) {
  return request.post<unknown, void>(`/exams/${id}/questions`, data)
}

export function autoGenerateExamApi(id: number, data: AutoGenerateExamPayload) {
  return request.post<unknown, Exam>(`/exams/${id}/auto-generate`, data)
}

export function examQuestionsApi(id: number) {
  return request.get<unknown, ExamQuestion[]>(`/exams/${id}/questions`)
}

export function publishExamApi(id: number) {
  return request.patch<unknown, Exam>(`/exams/${id}/publish`)
}

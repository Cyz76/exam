import request from '../utils/request'
import type { PageResult, Question, QuestionSubjectCategory } from '../types/api'

export type QuestionPayload = Omit<Question, 'id' | 'createdAt'> & { id?: number }

export function questionsPageApi(params: {
  page: number
  size: number
  keyword?: string
  type?: string
  subject?: string
  chapter?: string
  difficulty?: string
  bankType?: string
}) {
  return request.get<unknown, PageResult<Question>>('/questions/page', { params })
}

export function questionCategoriesApi(bankType?: string) {
  return request.get<unknown, QuestionSubjectCategory[]>('/questions/categories', { params: { bankType } })
}

export function createQuestionApi(data: QuestionPayload) {
  return request.post<unknown, Question>('/questions', data)
}

export function updateQuestionApi(id: number, data: QuestionPayload) {
  return request.put<unknown, Question>(`/questions/${id}`, data)
}

export function deleteQuestionApi(id: number) {
  return request.delete<unknown, void>(`/questions/${id}`)
}

export function importQuestionsApi(questions: QuestionPayload[]) {
  return request.post<unknown, Question[]>('/questions/import-json', { questions })
}

import request from '../utils/request'
import type { Score, ScoreDetail } from '../types/api'

export function myScoresApi() {
  return request.get<unknown, Score[]>('/scores/my')
}

export function scoreDetailApi(recordId: number) {
  return request.get<unknown, ScoreDetail>(`/scores/${recordId}`)
}

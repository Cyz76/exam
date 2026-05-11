import request from '../utils/request'
import type { PageResult, User } from '../types/api'

export function registerApi(data: { username: string; nickname: string; password: string; email?: string; phone?: string }) {
  return request.post<unknown, User>('/users/register', data)
}

export function usersPageApi(params: { page: number; size: number; keyword?: string }) {
  return request.get<unknown, PageResult<User>>('/users/page', { params })
}

export function updateUserApi(id: number, data: { nickname: string; email?: string; phone?: string }) {
  return request.put<unknown, User>(`/users/${id}`, data)
}

export function updateUserStatusApi(id: number, status: number) {
  return request.patch<unknown, void>(`/users/${id}/status`, { status })
}

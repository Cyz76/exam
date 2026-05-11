import request from '../utils/request'
import type { LoginResponse, User } from '../types/api'

export function loginApi(data: { username: string; password: string }) {
  return request.post<unknown, LoginResponse>('/auth/login', data)
}

export function logoutApi() {
  return request.post<unknown, void>('/auth/logout')
}

export function meApi() {
  return request.get<unknown, User>('/auth/me')
}

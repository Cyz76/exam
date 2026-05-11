import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { loginApi, logoutApi, meApi } from '../api/auth'
import type { User } from '../types/api'

function readUser(): User | null {
  const raw = localStorage.getItem('exam_user')
  return raw ? JSON.parse(raw) as User : null
}

function avatarKey(userId?: number) {
  return userId ? `exam_avatar_${userId}` : ''
}

function readAvatar(userId?: number) {
  const key = avatarKey(userId)
  return key ? localStorage.getItem(key) || '' : ''
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('exam_token') || '')
  const user = ref<User | null>(readUser())
  const avatarUrl = ref(readAvatar(user.value?.id))
  const roles = computed(() => user.value?.roles || [])
  const isLoggedIn = computed(() => Boolean(token.value))

  function setUser(nextUser: User) {
    const savedAvatar = readAvatar(nextUser.id)
    user.value = { ...nextUser, avatarUrl: savedAvatar || nextUser.avatarUrl }
    avatarUrl.value = user.value.avatarUrl || ''
    localStorage.setItem('exam_user', JSON.stringify(user.value))
  }

  async function login(username: string, password: string) {
    const data = await loginApi({ username, password })
    token.value = data.token
    localStorage.setItem('exam_token', data.token)
    setUser(data.user)
  }

  async function fetchMe() {
    if (!token.value) return
    setUser(await meApi())
  }

  async function logout() {
    try {
      await logoutApi()
    } finally {
      token.value = ''
      user.value = null
      avatarUrl.value = ''
      localStorage.removeItem('exam_token')
      localStorage.removeItem('exam_user')
    }
  }

  function setAvatar(dataUrl: string) {
    if (!user.value) return
    avatarUrl.value = dataUrl
    user.value = { ...user.value, avatarUrl: dataUrl }
    localStorage.setItem(avatarKey(user.value.id), dataUrl)
    localStorage.setItem('exam_user', JSON.stringify(user.value))
  }

  function removeAvatar() {
    if (!user.value) return
    avatarUrl.value = ''
    user.value = { ...user.value, avatarUrl: '' }
    localStorage.removeItem(avatarKey(user.value.id))
    localStorage.setItem('exam_user', JSON.stringify(user.value))
  }

  function hasRole(role: string) {
    return roles.value.includes(role)
  }

  function hasAnyRole(allowed?: string[]) {
    return !allowed?.length || allowed.some(role => roles.value.includes(role))
  }

  return { token, user, avatarUrl, roles, isLoggedIn, login, fetchMe, logout, setUser, setAvatar, removeAvatar, hasRole, hasAnyRole }
})

import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { userApi } from '@/api'
import { storage } from '@/utils'
import type { User, LoginParams } from '@/types'

export const useUserStore = defineStore('user', () => {
  // State
  const token = ref<string>(storage.get('token') || '')
  const userInfo = ref<User | null>(storage.get('userInfo') || null)

  // Getters
  const isLoggedIn = computed(() => !!token.value && !!userInfo.value)
  const hasPermission = (permission: string) => {
    return computed(() => userInfo.value?.permissions.includes(permission) || false)
  }
  const hasRole = (role: string) => {
    return computed(() => userInfo.value?.roles.includes(role) || false)
  }

  // Actions
  const login = async (params: LoginParams) => {
    try {
      const res = await userApi.login(params)
      token.value = res.token
      userInfo.value = res.userInfo
      
      storage.set('token', res.token)
      storage.set('userInfo', res.userInfo)
      
      return res
    } catch (error) {
      throw error
    }
  }

  const logout = async () => {
    try {
      await userApi.logout()
    } catch (error) {
      console.error('Logout error:', error)
    } finally {
      token.value = ''
      userInfo.value = null
      storage.remove('token')
      storage.remove('userInfo')
    }
  }

  const getUserInfo = async () => {
    try {
      const res = await userApi.getUserInfo()
      userInfo.value = res
      storage.set('userInfo', res)
      return res
    } catch (error) {
      throw error
    }
  }

  const updateUserInfo = (data: Partial<User>) => {
    if (userInfo.value) {
      userInfo.value = { ...userInfo.value, ...data }
      storage.set('userInfo', userInfo.value)
    }
  }

  return {
    // State
    token,
    userInfo,
    // Getters
    isLoggedIn,
    hasPermission,
    hasRole,
    // Actions
    login,
    logout,
    getUserInfo,
    updateUserInfo
  }
})


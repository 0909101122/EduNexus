import { defineStore } from 'pinia'
import { ref } from 'vue'
import { storage } from '@/utils'

export const useAppStore = defineStore('app', () => {
  // State
  const title = ref(import.meta.env.VITE_APP_TITLE || '业务处理移动端')
  const loading = ref(false)
  const tabBarVisible = ref(true)
  const networkStatus = ref<'online' | 'offline'>('online')

  // Theme
  const theme = ref<'light' | 'dark'>(storage.get('theme') || 'light')
  
  const setTheme = (value: 'light' | 'dark') => {
    theme.value = value
    storage.set('theme', value)
    document.documentElement.setAttribute('data-theme', value)
  }

  // Loading
  const showLoading = () => {
    loading.value = true
  }

  const hideLoading = () => {
    loading.value = false
  }

  // TabBar
  const showTabBar = () => {
    tabBarVisible.value = true
  }

  const hideTabBar = () => {
    tabBarVisible.value = false
  }

  // Network status
  const setNetworkStatus = (status: 'online' | 'offline') => {
    networkStatus.value = status
  }

  // Initialize
  const init = () => {
    // Set theme
    document.documentElement.setAttribute('data-theme', theme.value)
    
    // Monitor network status
    window.addEventListener('online', () => setNetworkStatus('online'))
    window.addEventListener('offline', () => setNetworkStatus('offline'))
  }

  return {
    // State
    title,
    loading,
    tabBarVisible,
    networkStatus,
    theme,
    // Actions
    setTheme,
    showLoading,
    hideLoading,
    showTabBar,
    hideTabBar,
    setNetworkStatus,
    init
  }
})


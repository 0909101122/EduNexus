import axios, { AxiosInstance, AxiosRequestConfig, AxiosResponse, AxiosError } from 'axios'
import { showToast, showDialog } from 'vant'
import type { ApiResponse } from '@/types'

// Create axios instance
const service: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json;charset=UTF-8'
  }
})

// Request interceptor
service.interceptors.request.use(
  (config) => {
    const raw = localStorage.getItem('business_mobile_token') || localStorage.getItem('token')
    if (raw) {
      try {
        const parsed = JSON.parse(raw)
        config.headers.Authorization = `Bearer ${parsed}`
      } catch {
        config.headers.Authorization = `Bearer ${raw}`
      }
    }
    return config
  },
  (error: AxiosError) => {
    console.error('Request error:', error)
    return Promise.reject(error)
  }
)

// Response interceptor
service.interceptors.response.use(
  (response: AxiosResponse<ApiResponse>) => {
    const res = response.data
    
    // 调试日志
    console.log('API Response:', res)
    
    // Success response
    if (res.code === 200 || res.code === 0) {
      return res
    }
    
    // Handle error response
    if (res.code === 401) {
      showDialog({
        title: '提示',
        message: '登录已过期，请重新登录',
        showCancelButton: false
      }).then(() => {
        localStorage.removeItem('business_mobile_token')
        localStorage.removeItem('business_mobile_userInfo')
        localStorage.removeItem('token')
        localStorage.removeItem('userInfo')
        window.location.href = '/login'
      })
      return Promise.reject(new Error(res.message || '登录已过期'))
    }
    
    const errorMsg = res.message || '请求失败'
    showToast(errorMsg)
    return Promise.reject(new Error(errorMsg))
  },
  (error: AxiosError) => {
    console.error('Response error:', error)
    console.error('Request config:', error.config)
    console.error('Response data:', error.response?.data)
    
    // Network error
    if (!error.response) {
      const msg = error.message.includes('Network Error') 
        ? '网络连接失败，请检查网络设置或后端服务是否启动' 
        : `网络错误: ${error.message}`
      showToast(msg)
      return Promise.reject(new Error(msg))
    }
    
    // HTTP error
    const { status } = error.response
    const errorMsg = {
      400: '请求参数错误',
      401: '未授权，请重新登录',
      403: '拒绝访问',
      404: '请求资源不存在',
      500: '服务器内部错误',
      502: '网关错误',
      503: '服务不可用',
      504: '网关超时'
    }[status] || `请求失败 (${status})`
    
    showToast(errorMsg)
    return Promise.reject(new Error(errorMsg))
  }
)

// Request wrapper
export const request = <T = any>(config: AxiosRequestConfig): Promise<T> => {
  return service.request<any, ApiResponse<T>>(config).then(res => res.data)
}

// HTTP methods
export const http = {
  get: <T = any>(url: string, config?: AxiosRequestConfig): Promise<T> => {
    return request({ ...config, method: 'GET', url })
  },
  
  post: <T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> => {
    return request({ ...config, method: 'POST', url, data })
  },
  
  put: <T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> => {
    return request({ ...config, method: 'PUT', url, data })
  },
  
  delete: <T = any>(url: string, config?: AxiosRequestConfig): Promise<T> => {
    return request({ ...config, method: 'DELETE', url })
  },
  
  upload: <T = any>(url: string, formData: FormData, config?: AxiosRequestConfig): Promise<T> => {
    return request({
      ...config,
      method: 'POST',
      url,
      data: formData,
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  }
}

export default service


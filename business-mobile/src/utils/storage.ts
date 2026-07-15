/**
 * Local Storage wrapper with type safety
 */

const PREFIX = 'business_mobile_'

export const storage = {
  set<T>(key: string, value: T): void {
    try {
      const data = JSON.stringify(value)
      localStorage.setItem(PREFIX + key, data)
    } catch (error) {
      console.error('Storage set error:', error)
    }
  },

  get<T>(key: string, defaultValue?: T): T | null {
    try {
      const data = localStorage.getItem(PREFIX + key)
      if (data === null) {
        return defaultValue ?? null
      }
      return JSON.parse(data) as T
    } catch (error) {
      console.error('Storage get error:', error)
      return defaultValue ?? null
    }
  },

  remove(key: string): void {
    localStorage.removeItem(PREFIX + key)
  },

  clear(): void {
    const keys = Object.keys(localStorage)
    keys.forEach(key => {
      if (key.startsWith(PREFIX)) {
        localStorage.removeItem(key)
      }
    })
  },

  has(key: string): boolean {
    return localStorage.getItem(PREFIX + key) !== null
  }
}

// Session Storage
const SESSION_PREFIX = 'business_mobile_session_'

export const sessionStorage = {
  set<T>(key: string, value: T): void {
    try {
      const data = JSON.stringify(value)
      window.sessionStorage.setItem(SESSION_PREFIX + key, data)
    } catch (error) {
      console.error('SessionStorage set error:', error)
    }
  },

  get<T>(key: string, defaultValue?: T): T | null {
    try {
      const data = window.sessionStorage.getItem(SESSION_PREFIX + key)
      if (data === null) {
        return defaultValue ?? null
      }
      return JSON.parse(data) as T
    } catch (error) {
      console.error('SessionStorage get error:', error)
      return defaultValue ?? null
    }
  },

  remove(key: string): void {
    window.sessionStorage.removeItem(SESSION_PREFIX + key)
  },

  clear(): void {
    const keys = Object.keys(window.sessionStorage)
    keys.forEach(key => {
      if (key.startsWith(SESSION_PREFIX)) {
        window.sessionStorage.removeItem(key)
      }
    })
  },

  has(key: string): boolean {
    return window.sessionStorage.getItem(SESSION_PREFIX + key) !== null
  }
}


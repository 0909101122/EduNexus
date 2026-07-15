/**
 * Validation utilities
 */

/**
 * Validate phone number
 */
export const isPhone = (phone: string): boolean => {
  return /^1[3-9]\d{9}$/.test(phone)
}

/**
 * Validate email
 */
export const isEmail = (email: string): boolean => {
  return /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/.test(email)
}

/**
 * Validate ID card
 */
export const isIDCard = (idCard: string): boolean => {
  return /^[1-9]\d{5}(18|19|20)\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])\d{3}[\dXx]$/.test(idCard)
}

/**
 * Validate URL
 */
export const isURL = (url: string): boolean => {
  return /^(https?:\/\/)?([\da-z.-]+)\.([a-z.]{2,6})([/\w .-]*)*\/?$/.test(url)
}

/**
 * Validate number
 */
export const isNumber = (value: any): boolean => {
  return !isNaN(Number(value))
}

/**
 * Validate positive integer
 */
export const isPositiveInteger = (value: any): boolean => {
  return /^\d+$/.test(String(value)) && Number(value) > 0
}

/**
 * Validate Chinese characters
 */
export const isChinese = (value: string): boolean => {
  return /^[\u4e00-\u9fa5]+$/.test(value)
}

/**
 * Validate password strength
 */
export const validatePasswordStrength = (password: string): 'weak' | 'medium' | 'strong' => {
  let strength = 0
  
  if (password.length >= 8) strength++
  if (/[a-z]/.test(password)) strength++
  if (/[A-Z]/.test(password)) strength++
  if (/\d/.test(password)) strength++
  if (/[!@#$%^&*(),.?":{}|<>]/.test(password)) strength++
  
  if (strength <= 2) return 'weak'
  if (strength <= 4) return 'medium'
  return 'strong'
}


/**
 * 将后端返回的资源地址统一为可直接访问的 URL
 * - http/https: 原样返回
 * - /uploads/...: 补全为 `${VITE_API_BASE_URL}/uploads/...`
 * - uploads/...: 补全为 `${VITE_API_BASE_URL}/uploads/...`
 */
export function resolveAssetUrl(input?: string) {
  if (!input) return ''
  const url = String(input).trim()
  if (!url) return ''
  if (url.startsWith('http://') || url.startsWith('https://')) return url

  const base = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/+$/, '')
  if (!base) return url

  if (url.startsWith('/')) return `${base}${url}`
  if (url.startsWith('uploads/')) return `${base}/${url}`
  return url
}

/**
 * 修复富文本/HTML 内容中的图片 src（仅处理 /uploads 或 uploads 相对路径）
 */
export function fixHtmlImageSrc(html?: string) {
  if (!html) return ''
  const base = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/+$/, '')
  if (!base) return html

  return html
    .replace(/(<img[^>]+src=['"])(\/uploads\/[^'"]+)(['"][^>]*>)/gi, `$1${base}$2$3`)
    .replace(/(<img[^>]+src=['"])(uploads\/[^'"]+)(['"][^>]*>)/gi, `$1${base}/$2$3`)
}



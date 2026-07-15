<template>
  <div class="markdown-preview">
    <div class="preview-title">📋 实时预览</div>
    <div class="preview-content" v-html="renderedContent"></div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
  content: string
}>()

// 将 Markdown 图片转换为 HTML
const renderedContent = computed(() => {
  if (!props.content) return '<div style="color: #909399;">暂无内容</div>'
  
  let html = props.content
  
  // 转义 HTML 特殊字符（但保留换行）
  html = html
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
  
  // 将 Markdown 图片引用转换为 HTML <img> 标签
  html = html.replace(/!\[\]\((.*?)\)/g, (match, url) => {
    const baseURL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'
    const fullUrl = url.startsWith('http') ? url : `${baseURL}${url}`
    
    return `<img src="${fullUrl}" class="preview-image" alt="题目图片" />`
  })
  
  // 将换行符转换为 <br>
  html = html.replace(/\n/g, '<br>')
  
  return html
})
</script>

<style scoped lang="scss">
.markdown-preview {
  margin-top: 16px;
  padding: 12px;
  background: #fafafa;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
}

.preview-title {
  font-size: 13px;
  color: #606266;
  margin-bottom: 8px;
  font-weight: 500;
}

.preview-content {
  padding: 12px;
  background: white;
  border-radius: 4px;
  min-height: 60px;
  line-height: 1.6;
  color: #303133;
  
  :deep(.preview-image) {
    max-width: 100%;
    max-height: 300px;
    margin: 10px 0;
    border: 2px solid #409eff;
    border-radius: 8px;
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
    cursor: pointer;
    
    &:hover {
      box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15);
    }
  }
}
</style>


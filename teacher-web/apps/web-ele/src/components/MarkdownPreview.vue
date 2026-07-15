<script setup lang="ts">
import { computed } from 'vue';

const props = defineProps<{
  content: string;
}>();

// 将 Markdown 图片转换为 HTML
const renderedContent = computed(() => {
  if (!props.content) return '<div style="color: #909399;">暂无内容</div>';

  let html = props.content;

  // 转义 HTML 特殊字符（但保留换行）
  html = html
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;');

  // 将 Markdown 图片引用转换为 HTML <img> 标签
  html = html.replaceAll(/!\[\]\((.*?)\)/g, (match, url) => {
    const baseURL =
      import.meta.env.VITE_API_BASE_URL ||
      'http://localhost:8080';
    const fullUrl = url.startsWith('http') ? url : `${baseURL}${url}`;

    return `<img src="${fullUrl}" class="preview-image" alt="题目图片" />`;
  });

  // 将换行符转换为 <br>
  html = html.replaceAll('\n', '<br>');

  return html;
});
</script>

<template>
  <div class="markdown-preview">
    <div class="preview-title">📋 实时预览</div>
    <div class="preview-content" v-html="renderedContent"></div>
  </div>
</template>

<style scoped lang="scss">
.markdown-preview {
  padding: 12px;
  margin-top: 16px;
  background: #fafafa;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
}

.preview-title {
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 500;
  color: #606266;
}

.preview-content {
  min-height: 60px;
  padding: 12px;
  line-height: 1.6;
  color: #303133;
  background: white;
  border-radius: 4px;

  :deep(.preview-image) {
    max-width: 100%;
    max-height: 300px;
    margin: 10px 0;
    cursor: pointer;
    border: 2px solid #409eff;
    border-radius: 8px;
    box-shadow: 0 2px 12px rgb(0 0 0 / 10%);

    &:hover {
      box-shadow: 0 4px 16px rgb(0 0 0 / 15%);
    }
  }
}
</style>

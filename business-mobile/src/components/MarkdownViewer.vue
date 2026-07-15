<template>
  <div class="markdown-viewer">
    <!-- 加载中 -->
    <van-loading v-if="loading" type="spinner" />

    <!-- 错误提示 -->
    <van-notice-bar
      v-if="error"
      type="warning"
      closeable
      @close="error = null"
    >
      ❌ {{ error }}
    </van-notice-bar>

    <!-- Markdown 内容 -->
    <div v-if="!loading && markdownContent" class="markdown-content">
      <div class="content" v-html="renderedMarkdown"></div>
    </div>

    <!-- 空状态 -->
    <div v-if="!loading && !markdownContent" class="empty-state">
      <van-empty description="暂无内容" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { marked } from 'marked'
import DOMPurify from 'dompurify'

interface Props {
  markdown?: string
  loading?: boolean
  error?: string | null
}

const props = withDefaults(defineProps<Props>(), {
  markdown: '',
  loading: false,
  error: null
})

const emit = defineEmits<{
  'image-click': [url: string]
}>()

const loading = ref(props.loading)
const error = ref(props.error)
const markdownContent = ref(props.markdown)

/**
 * 渲染 Markdown 为 HTML
 * - 自动转换 Markdown 语法
 * - 图片自动包装为响应式
 * - 清理危险内容
 */
const renderedMarkdown = computed(() => {
  if (!markdownContent.value) return ''

  try {
    // 配置 marked 选项
    marked.setOptions({
      breaks: true,
      gfm: true,
    })

    // 渲染 Markdown
    let html = marked.parse(markdownContent.value) as string

    // 处理图片（添加响应式和点击事件）
    html = html.replace(
      /<img([^>]*?)src="([^"]+)"([^>]*?)>/g,
      (match, before, src, after) => {
        return `<img${before}src="${src}"${after} 
                class="markdown-image" 
                @click="handleImageClick('${src}')" 
                loading="lazy" />`
      }
    )

    // 清理 XSS
    return DOMPurify.sanitize(html, {
      ALLOWED_TAGS: ['h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'p', 'br', 'strong', 'em', 'u', 'ul', 'ol', 'li', 'blockquote', 'code', 'pre', 'table', 'thead', 'tbody', 'tr', 'th', 'td', 'img', 'a'],
      ALLOWED_ATTR: ['src', 'alt', 'title', 'href', 'class']
    })
  } catch (e) {
    error.value = 'Markdown 渲染失败'
    console.error(e)
    return ''
  }
})

/**
 * 处理图片点击
 */
const handleImageClick = (url: string) => {
  emit('image-click', url)
}
</script>

<style scoped lang="scss">
.markdown-viewer {
  width: 100%;
  padding: 16px;

  .markdown-content {
    background: var(--vscode-bg);
    border-radius: 8px;
    padding: 16px;

    .content {
      font-size: 14px;
      line-height: 1.6;
      color: var(--vscode-fg);

      // 标题样式
      h1, h2, h3, h4, h5, h6 {
        margin: 16px 0 8px 0;
        color: var(--vscode-accent);
        font-weight: 600;
      }

      h1 { font-size: 24px; }
      h2 { font-size: 20px; }
      h3 { font-size: 18px; }
      h4 { font-size: 16px; }
      h5 { font-size: 14px; }
      h6 { font-size: 12px; }

      // 段落
      p {
        margin: 8px 0;
      }

      // 代码块
      pre {
        background: var(--vscode-bg-lighter);
        border-left: 3px solid var(--vscode-accent);
        padding: 12px;
        border-radius: 4px;
        overflow-x: auto;
        margin: 8px 0;
      }

      code {
        background: var(--vscode-bg-lighter);
        padding: 2px 6px;
        border-radius: 3px;
        font-family: 'Courier New', monospace;
        font-size: 12px;
      }

      pre code {
        background: transparent;
        padding: 0;
      }

      // 列表
      ul, ol {
        margin: 8px 0 8px 20px;
      }

      li {
        margin: 4px 0;
      }

      // 引用块
      blockquote {
        border-left: 3px solid var(--vscode-accent);
        padding-left: 12px;
        margin-left: 0;
        color: var(--vscode-fg-muted);
        font-style: italic;
      }

      // 表格
      table {
        width: 100%;
        border-collapse: collapse;
        margin: 12px 0;

        th, td {
          border: 1px solid var(--vscode-border);
          padding: 8px;
          text-align: left;
        }

        th {
          background: var(--vscode-bg-lighter);
          font-weight: 600;
        }
      }

      // 图片样式
      .markdown-image {
        max-width: 100%;
        height: auto;
        border-radius: 4px;
        margin: 12px 0;
        cursor: pointer;
        transition: all 0.3s ease;

        &:hover {
          transform: scale(1.02);
          box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
        }
      }

      // 链接
      a {
        color: var(--vscode-accent);
        text-decoration: none;

        &:hover {
          text-decoration: underline;
        }
      }

      // 强调
      strong {
        font-weight: 600;
        color: var(--vscode-accent);
      }

      em {
        font-style: italic;
        color: var(--vscode-fg-muted);
      }
    }
  }

  .empty-state {
    display: flex;
    justify-content: center;
    align-items: center;
    height: 200px;
  }
}
</style>

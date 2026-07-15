<script setup lang="ts">
import { onMounted, ref, watch } from 'vue';

import Vditor from 'vditor';

import 'vditor/dist/index.css';

// Props
const props = defineProps<{
  content: string;
}>();

// Refs
const renderedHtml = ref('');

// 渲染 Markdown
const renderMarkdown = async () => {
  if (!props.content) {
    renderedHtml.value = '<p style="color: #999;">暂无内容</p>';
    return;
  }

  try {
    // 使用 Vditor 的 Markdown 渲染器
    const div = document.createElement('div');
    await Vditor.preview(div, props.content, {
      mode: 'light',
      markdown: {
        toc: false,
        mark: false,
        footnotes: false,
        autoSpace: false,
      },
      math: {
        engine: 'KaTeX',
      },
      hljs: {
        enable: true,
        style: 'github',
      },
    });

    renderedHtml.value = div.innerHTML;
  } catch (error) {
    console.error('Markdown 渲染失败:', error);
    // 渲染失败时显示原始内容
    renderedHtml.value = `<pre>${props.content}</pre>`;
  }
};

// 监听内容变化
watch(
  () => props.content,
  () => {
    renderMarkdown();
  },
  { immediate: true },
);

// 初始化
onMounted(() => {
  renderMarkdown();
});
</script>

<template>
  <div class="vditor-viewer" v-html="renderedHtml"></div>
</template>

<style lang="scss" scoped>
.vditor-viewer {
  width: 100%;
  padding: 16px;
  line-height: 1.6;
  background-color: var(--el-bg-color);
  border-radius: 4px;

  // 标题样式
  :deep(h1),
  :deep(h2),
  :deep(h3),
  :deep(h4),
  :deep(h5),
  :deep(h6) {
    margin-top: 1em;
    margin-bottom: 0.5em;
    font-weight: bold;
    line-height: 1.3;
  }

  :deep(h1) {
    font-size: 2em;
  }

  :deep(h2) {
    font-size: 1.5em;
  }

  :deep(h3) {
    font-size: 1.25em;
  }

  :deep(h4) {
    font-size: 1.1em;
  }

  // 段落样式
  :deep(p) {
    margin: 0.8em 0;
  }

  // 列表样式
  :deep(ul),
  :deep(ol) {
    padding-left: 2em;
    margin: 0.8em 0;
  }

  :deep(li) {
    margin: 0.3em 0;
  }

  // 引用样式
  :deep(blockquote) {
    padding: 0.5em 1em;
    margin: 1em 0;
    color: var(--el-text-color-secondary);
    background-color: var(--el-fill-color-light);
    border-left: 4px solid var(--el-color-primary);
  }

  // 代码样式
  :deep(code) {
    padding: 2px 6px;
    font-family: 'Courier New', Courier, monospace;
    font-size: 0.9em;
    background-color: var(--el-fill-color-light);
    border-radius: 3px;
  }

  :deep(pre) {
    padding: 1em;
    margin: 1em 0;
    overflow-x: auto;
    background-color: var(--el-fill-color-light);
    border-radius: 4px;

    code {
      padding: 0;
      background: none;
    }
  }

  // 数学公式样式
  :deep(.katex) {
    font-size: 1.1em;
    color: var(--el-text-color-primary);
  }

  :deep(.katex-display) {
    margin: 1em 0;
    text-align: center;
  }

  // 图片样式
  :deep(img) {
    max-width: 100%;
    height: auto;
    margin: 10px 0;
    cursor: pointer;
    border-radius: 4px;
    box-shadow: 0 2px 8px rgb(0 0 0 / 10%);
    transition: transform 0.2s;

    &:hover {
      transform: scale(1.02);
    }
  }

  // 表格样式
  :deep(table) {
    width: 100%;
    margin: 1em 0;
    border-collapse: collapse;
    border: 1px solid var(--el-border-color);

    th,
    td {
      padding: 8px 12px;
      text-align: left;
      border: 1px solid var(--el-border-color);
    }

    th {
      font-weight: bold;
      color: var(--el-text-color-primary);
      background-color: var(--el-fill-color-light);
    }

    tr:nth-child(even) {
      background-color: var(--el-fill-color-lighter);
    }
  }

  // 分割线样式
  :deep(hr) {
    margin: 1.5em 0;
    border: none;
    border-top: 1px solid var(--el-border-color);
  }

  // 链接样式
  :deep(a) {
    color: var(--el-color-primary);
    text-decoration: none;

    &:hover {
      text-decoration: underline;
    }
  }

  // 强调样式
  :deep(strong) {
    font-weight: bold;
    color: var(--el-text-color-primary);
  }

  :deep(em) {
    font-style: italic;
  }

  // 删除线样式
  :deep(del) {
    color: var(--el-text-color-secondary);
    text-decoration: line-through;
  }
}
</style>

<template>
  <div class="vditor-viewer-container" v-html="renderedHtml"></div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted, nextTick } from 'vue'
import Vditor from 'vditor'
import 'vditor/dist/index.css'
import katex from 'katex' // ✅ 手动导入 KaTeX
import 'katex/dist/katex.min.css' // ✅ 导入 KaTeX 样式
import { showImagePreview } from 'vant'

// ✅ 挂载 KaTeX 到全局，确保 Vditor 可以使用
;(window as any).katex = katex

const props = defineProps<{
  content: string // Markdown 内容
}>()

const renderedHtml = ref('')

// 渲染 Markdown
const renderMarkdown = async () => {
  if (!props.content) {
    renderedHtml.value = '<p style="color: #999; text-align: center; padding: 20px;">暂无内容</p>'
    return
  }

  try {
    // ✅ 使用 Vditor.preview 方法（官方推荐）
    const div = document.createElement('div')
    await Vditor.preview(div, props.content, {
      mode: 'light',
      markdown: {
        toc: false,
        mark: false,
        footnotes: false,
        autoSpace: false,
      },
      math: {
        engine: 'KaTeX', // ✅ 使用 KaTeX 渲染数学公式
      },
      hljs: {
        enable: true,
        style: 'github',
      },
      after: () => {
        // ✅ 渲染完成后的回调
        console.log('✅ Vditor 渲染完成')
        console.log('📐 检查 KaTeX 是否正确加载:', !!(window as any).katex)
      },
    })
    
    renderedHtml.value = div.innerHTML
    console.log('📝 渲染后的 HTML 长度:', div.innerHTML.length)
    console.log('📄 渲染后的 HTML 内容（前 500 字符）:', div.innerHTML.substring(0, 500))
    console.log('🔍 是否包含 .katex 类:', div.innerHTML.includes('katex'))
    console.log('🔍 是否包含 .language-math:', div.innerHTML.includes('language-math'))
    
    // ⭐ 等待 DOM 更新后再手动渲染数学公式
    // 需要等待两个 nextTick：第一个等待 Vue 更新 DOM，第二个确保 DOM 完全渲染
    await nextTick()
    await nextTick()
    
    // 使用 setTimeout 确保 DOM 完全渲染后再处理数学公式
    setTimeout(() => {
      renderMathFormulas()
      addImageClickEvents()
    }, 100)
  } catch (error) {
    console.error('❌ Markdown 渲染失败:', error)
    console.error('错误详情:', error)
    // 渲染失败时显示原始内容
    renderedHtml.value = `<pre style="white-space: pre-wrap; word-wrap: break-word;">${props.content}</pre>`
  }
}

// ✅ 手动渲染数学公式（处理 .language-math 元素 + 行内 $...$ 公式）
const renderMathFormulas = () => {
  const container = document.querySelector('.vditor-viewer-container')
  if (!container) {
    console.warn('⚠️ 未找到容器元素 .vditor-viewer-container')
    return
  }

  console.log('🔍 容器元素:', container)
  console.log('🔍 容器 HTML 长度:', container.innerHTML.length)
  console.log('🔍 容器 HTML（前 500 字符）:', container.innerHTML.substring(0, 500))

  // 1) 查找所有 .language-math 元素（代码块形式的数学公式）
  // ⚠️ 注意：Vditor 渲染的内容可能在 .vditor-reset 容器内
  const mathElements = container.querySelectorAll('.language-math')
  console.log(`🔢 找到 ${mathElements.length} 个数学公式元素`)
  
  // 如果没找到，尝试在 .vditor-reset 内查找
  if (mathElements.length === 0) {
    const vditorReset = container.querySelector('.vditor-reset')
    if (vditorReset) {
      const mathElementsInReset = vditorReset.querySelectorAll('.language-math')
      console.log(`🔢 在 .vditor-reset 内找到 ${mathElementsInReset.length} 个数学公式元素`)
      
      // 使用 vditorReset 作为容器重新查询
      mathElementsInReset.forEach((element, index) => {
        try {
          const formula = element.textContent || ''
          const isBlock = element.tagName === 'DIV' || element.parentElement?.tagName === 'PRE'
          
          console.log(`📐 渲染公式 ${index + 1}:`, formula.substring(0, 50))
          
          // 使用 KaTeX 渲染
          const html = katex.renderToString(formula, {
            displayMode: isBlock, // 块级公式居中
            throwOnError: false,
            output: 'html',
          })
          
          // 替换元素内容
          element.innerHTML = html
          element.classList.remove('language-math')
          element.classList.add('katex-rendered')
          
          console.log(`✅ 公式 ${index + 1} 渲染成功`)
        } catch (error) {
          console.error(`❌ 公式渲染失败:`, element.textContent, error)
        }
      })
      
      // 处理行内公式（在 vditorReset 容器内）
      processInlineMath(vditorReset as HTMLElement)
      return
    }
  }

  mathElements.forEach((element, index) => {
    try {
      const formula = element.textContent || ''
      const isBlock = element.tagName === 'DIV' || element.parentElement?.tagName === 'PRE'
      
      console.log(`📐 渲染公式 ${index + 1}:`, formula.substring(0, 50))
      
      // 使用 KaTeX 渲染
      const html = katex.renderToString(formula, {
        displayMode: isBlock, // 块级公式居中
        throwOnError: false,
        output: 'html',
      })
      
      // 替换元素内容
      element.innerHTML = html
      element.classList.remove('language-math')
      element.classList.add('katex-rendered')
      
      console.log(`✅ 公式 ${index + 1} 渲染成功`)
    } catch (error) {
      console.error(`❌ 公式渲染失败:`, element.textContent, error)
    }
  })

  // 2) 处理行内 $...$ 公式（例如：$34^{\\circ}10'48''$）
  processInlineMath(container as HTMLElement)
}

// 处理行内数学公式
const processInlineMath = (container: HTMLElement) => {
  // 使用 TreeWalker 遍历所有文本节点，跳过已渲染的 KaTeX 元素
  const walker = document.createTreeWalker(
    container,
    NodeFilter.SHOW_TEXT,
    {
      acceptNode: (node) => {
        // 跳过 KaTeX 已渲染的元素内的文本节点
        let parent = node.parentElement
        while (parent) {
          if (parent.classList.contains('katex') || 
              parent.classList.contains('katex-rendered') ||
              parent.classList.contains('katex-display')) {
            return NodeFilter.FILTER_REJECT
          }
          parent = parent.parentElement
        }
        return NodeFilter.FILTER_ACCEPT
      }
    }
  )

  const textNodes: Text[] = []
  // 收集所有包含 $ 的文本节点
  while (walker.nextNode()) {
    const node = walker.currentNode as Text
    if (node.nodeValue && node.nodeValue.includes('$')) {
      textNodes.push(node)
    }
  }

  console.log(`🔍 找到 ${textNodes.length} 个包含 $ 的文本节点`)

  // 处理每个包含 $ 的文本节点
  textNodes.forEach((node) => {
    const text = node.nodeValue || ''
    
    // 使用正则表达式匹配 $...$ 格式的行内公式
    // 匹配规则：
    // 1. $ 开头和结尾
    // 2. 中间内容不能包含 $ 和换行符
    // 3. 使用非贪婪匹配，避免匹配跨节点的公式
    // 4. 支持转义字符（如 \\angle）
    const inlineMathRegex = /\$([^$\n]+?)\$/g
    const matches: Array<{ formula: string; index: number; length: number }> = []
    
    let match
    while ((match = inlineMathRegex.exec(text)) !== null) {
      matches.push({
        formula: match[1],
        index: match.index,
        length: match[0].length
      })
    }
    
    // 如果没有匹配到公式，跳过
    if (matches.length === 0) return
    
    console.log(`📐 在文本节点中找到 ${matches.length} 个行内公式`)
    
    // 从后往前处理，避免索引变化问题
    const frag = document.createDocumentFragment()
    let lastIndex = 0
    
    matches.forEach((matchInfo) => {
      // 添加公式前的文本
      if (matchInfo.index > lastIndex) {
        const beforeText = text.substring(lastIndex, matchInfo.index)
        if (beforeText) {
          frag.appendChild(document.createTextNode(beforeText))
        }
      }
      
      // 处理公式
      const formula = matchInfo.formula.trim()
      if (formula) {
        const span = document.createElement('span')
        try {
          // 处理转义字符（将 \\ 转换为 \）
          // 注意：JSON 中的 \\ 在 JavaScript 字符串中是 \，所以需要处理
          const processedFormula = formula
            .replace(/\\\\/g, '\\')  // 将 \\ 转换为 \
            .replace(/\\n/g, ' ')      // 将 \n 转换为空格（虽然不应该有换行）
          
          span.innerHTML = katex.renderToString(processedFormula, {
            displayMode: false, // 行内公式
            throwOnError: false,
            output: 'html',
          })
          console.log(`✅ 渲染行内公式: ${formula.substring(0, 50)}...`)
        } catch (e) {
          console.error('❌ 行内公式渲染失败:', formula, e)
          // 渲染失败时，显示原始公式（带 $ 符号）
          span.textContent = `$${formula}$`
        }
        frag.appendChild(span)
      }
      
      lastIndex = matchInfo.index + matchInfo.length
    })
    
    // 添加最后剩余的文本
    if (lastIndex < text.length) {
      const afterText = text.substring(lastIndex)
      if (afterText) {
        frag.appendChild(document.createTextNode(afterText))
      }
    }
    
    // 如果 frag 有内容，替换原文本节点
    if (frag.childNodes.length > 0 && node.parentNode) {
      node.parentNode.replaceChild(frag, node)
    }
  })
}

// 为所有图片添加点击放大功能
const addImageClickEvents = () => {
  const container = document.querySelector('.vditor-viewer-container')
  if (!container) return

  const images = container.querySelectorAll('img')
  images.forEach((img: HTMLImageElement) => {
    // 添加点击样式
    img.style.cursor = 'pointer'
    
    // 添加点击事件
    img.onclick = (e) => {
      e.stopPropagation() // 阻止事件冒泡
      
      const src = img.src
      if (!src) return

      // 使用 Vant 的图片预览
      showImagePreview({
        images: [src],
        closeable: true,
        closeOnPopstate: true,
      })
    }

    // 添加加载错误处理
    img.onerror = () => {
      img.src = 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjIwMCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjIwMCIgZmlsbD0iI2Y1ZjVmNSIvPjx0ZXh0IHg9IjUwJSIgeT0iNTAlIiBmb250LXNpemU9IjE0IiBmaWxsPSIjOTk5IiB0ZXh0LWFuY2hvcj0ibWlkZGxlIiBkeT0iLjNlbSI+5Zu+54mH5Yqg6L295aSx6LSlPC90ZXh0Pjwvc3ZnPg=='
      img.alt = '图片加载失败'
    }
  })
}

// 监听内容变化
watch(() => props.content, () => {
  renderMarkdown()
}, { immediate: true })

// 组件挂载后立即渲染
onMounted(() => {
  renderMarkdown()
})
</script>

<style lang="scss" scoped>
.vditor-viewer-container {
  line-height: 1.8;
  word-wrap: break-word;
  padding: 0;
  
  // 覆盖 Vditor 预览样式
  :deep(.vditor-reset) {
    font-size: 14px;
    line-height: 1.8;
    padding: 0;
    color: #333;
    
    // 段落样式
    p {
      margin-bottom: 12px;
      line-height: 1.8;
    }
    
    // 图片样式
    img {
      max-width: 100%;
      height: auto;
      display: block;
      margin: 12px auto;
      border-radius: 8px;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
      cursor: pointer;
      transition: all 0.3s ease;
      
      &:hover {
        box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
        transform: scale(1.02);
      }
      
      &:active {
        transform: scale(0.98);
      }
    }
    
    // 代码块样式
    pre {
      background-color: #f5f5f5;
      padding: 12px;
      border-radius: 6px;
      overflow-x: auto;
      margin: 12px 0;
      
      code {
        font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
        font-size: 13px;
      }
    }
    
    // 行内代码样式
    code {
      background-color: #f0f0f0;
      padding: 2px 6px;
      border-radius: 3px;
      font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
      font-size: 13px;
      color: #e83e8c;
    }
    
    // 表格样式
    table {
      width: 100%;
      border-collapse: collapse;
      margin: 12px 0;
      font-size: 14px;
      
      th, td {
        border: 1px solid #e0e0e0;
        padding: 10px;
        text-align: left;
      }
      
      th {
        background-color: #f8f8f8;
        font-weight: 600;
        color: #333;
      }
      
      tr:nth-child(even) {
        background-color: #fafafa;
      }
    }
    
    // 列表样式
    ul, ol {
      padding-left: 24px;
      margin: 12px 0;
      
      li {
        margin-bottom: 8px;
        line-height: 1.6;
      }
    }
    
    // 引用块样式
    blockquote {
      border-left: 4px solid #409eff;
      padding-left: 16px;
      margin: 12px 0;
      color: #666;
      background-color: #f9f9f9;
      padding: 12px 16px;
      border-radius: 4px;
    }
    
    // 数学公式样式（KaTeX）
    .katex {
      font-size: 1.1em; // 适当放大公式字号
      margin: 4px 0;
    }
    
    .katex-display {
      margin: 16px 0;
      overflow-x: auto;
      overflow-y: hidden;
      
      .katex {
        font-size: 1.15em;
      }
    }
    
    // 标题样式
    h1, h2, h3, h4, h5, h6 {
      margin-top: 20px;
      margin-bottom: 12px;
      font-weight: 600;
      line-height: 1.4;
      color: #333;
    }
    
    h1 { font-size: 24px; }
    h2 { font-size: 20px; }
    h3 { font-size: 18px; }
    h4 { font-size: 16px; }
    h5 { font-size: 14px; }
    h6 { font-size: 13px; }
    
    // 分隔线样式
    hr {
      border: none;
      border-top: 1px solid #e0e0e0;
      margin: 20px 0;
    }
    
    // 链接样式
    a {
      color: #409eff;
      text-decoration: none;
      
      &:hover {
        text-decoration: underline;
      }
    }
    
    // 强调样式
    strong {
      font-weight: 600;
      color: #333;
    }
    
    em {
      font-style: italic;
    }
    
    // 删除线
    del {
      text-decoration: line-through;
      color: #999;
    }
  }
}

// 移动端适配
@media (max-width: 768px) {
  .vditor-viewer-container {
    :deep(.vditor-reset) {
      font-size: 14px;
      
      img {
        margin: 10px auto;
        border-radius: 6px;
      }
      
      .katex {
        font-size: 1.05em;
      }
      
      .katex-display .katex {
        font-size: 1.1em;
      }
      
      table {
        font-size: 13px;
        
        th, td {
          padding: 8px;
        }
      }
    }
  }
}
</style>

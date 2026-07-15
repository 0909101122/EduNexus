<template>
  <div class="vditor-editor-wrapper">
    <!-- 公式符号选择器按钮 -->
    <div v-if="!props.disabled" class="math-symbol-btn">
      <el-button 
        type="primary" 
        size="small" 
        @click="showSymbolPicker = true"
        :icon="Document"
      >
        ∑ 插入数学符号
      </el-button>
    </div>
    
    <!-- 编辑器容器 -->
    <div ref="vditorRef" class="vditor-container" :class="{ 'vditor-disabled': props.disabled }"></div>
    
    <!-- 公式符号选择器 -->
    <MathSymbolPicker 
      v-model="showSymbolPicker" 
      @insert="handleInsertSymbol"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, watch } from 'vue'
import Vditor from 'vditor'
import 'vditor/dist/index.css'
import { ElMessage } from 'element-plus'
import { Document } from '@element-plus/icons-vue'
import MathSymbolPicker from './MathSymbolPicker.vue'

// Props
const props = defineProps<{
  modelValue: string
  placeholder?: string
  height?: string
  disabled?: boolean
  // 上传图片的回调函数
  uploadImage?: (file: File) => Promise<string>
}>()

// Emits
const emit = defineEmits<{
  'update:modelValue': [value: string]
  'change': [value: string]
}>()

// Refs
const vditorRef = ref<HTMLDivElement>()
let vditor: Vditor | null = null
const showSymbolPicker = ref(false)

// 插入数学符号
const handleInsertSymbol = (latex: string) => {
  if (!vditor) return
  
  // 插入符号到当前光标位置
  vditor.insertValue(latex)
  
  // 聚焦编辑器
  vditor.focus()
}

// 初始化编辑器
onMounted(() => {
  if (!vditorRef.value) return

  vditor = new Vditor(vditorRef.value, {
    // 编辑器高度
    height: props.height || '400px',
    
    // 所见即所得模式（WYSIWYG）
    mode: 'wysiwyg',
    
    // 占位符
    placeholder: props.placeholder || '请输入内容，支持 Markdown 语法...',
    
    // 主题
    theme: 'classic',
    
    // 图片上传
    upload: {
      // 自定义上传函数
      handler: async (files: File[]) => {
        if (!props.uploadImage) {
          ElMessage.error('未配置图片上传功能')
          return null
        }

        const file = files[0]
        if (!file) {
          return null
        }
        
        // 文件大小限制 (10MB)
        if (file.size > 10 * 1024 * 1024) {
          ElMessage.error('图片大小不能超过 10MB')
          return null
        }

        try {
          const loading = ElMessage.info('正在上传图片...')
          const url = await props.uploadImage(file)
          loading.close()
          
          console.log('🖼️ 收到上传 URL:', url)
          
          // 直接使用 Vditor API 插入图片（而不是返回 JSON）
          if (vditor) {
            const markdown = `![${file.name}](${url})\n`
            vditor.insertValue(markdown)
            console.log('✅ 已插入图片 Markdown:', markdown)
            ElMessage.success('图片上传成功')
          }
          
          // 返回 null 阻止 Vditor 的默认处理
          return null
        } catch (error: any) {
          console.error('❌ 图片上传失败:', error)
          ElMessage.error(error.message || '图片上传失败')
          return null
        }
      },
      
      // 允许的文件类型
      accept: 'image/png, image/jpeg, image/jpg, image/gif',
      
      // 单文件上传
      multiple: false,
      
      // 文件名处理（移除特殊字符）
      filename: (name: string) => name.replace(/[^(a-zA-Z0-9\u4e00-\u9fa5\.)]/g, ''),
      
      // 字段名
      fieldName: 'file',
    },
    
    // 数学公式支持（KaTeX）
    math: {
      engine: 'KaTeX',
      inlineDigit: false,
      macros: {},
    },
    
    // 预览配置
    preview: {
      markdown: {
        toc: false,
        mark: false,
        footnotes: false,
        autoSpace: false,
      },
      math: {
        engine: 'KaTeX',
      },
    },
    
    // 计数器
    counter: {
      enable: true,
      type: 'markdown',
    },
    
    // 缓存（关闭，避免冲突）
    cache: {
      enable: false,
    },
    
    // 内容变化回调
    input: (value: string) => {
      emit('update:modelValue', value)
      emit('change', value)
    },
    
    // 初始化后回调
    after: () => {
      // 设置初始值
      if (props.modelValue && vditor) {
        vditor.setValue(props.modelValue)
      }
      
      // 禁用状态
      if (props.disabled && vditor) {
        vditor.disabled()
      }
    },
  })
})

// 监听外部值变化
watch(() => props.modelValue, (newValue) => {
  if (vditor && newValue !== vditor.getValue()) {
    vditor.setValue(newValue || '')
  }
})

// 监听 disabled 状态变化
watch(() => props.disabled, (isDisabled) => {
  if (!vditor) return
  
  if (isDisabled) {
    vditor.disabled()
    console.log('🔒 Vditor 已禁用')
  } else {
    vditor.enable()
    console.log('🔓 Vditor 已启用')
  }
})

// 销毁编辑器
onBeforeUnmount(() => {
  if (vditor) {
    vditor.destroy()
    vditor = null
  }
})

// 暴露方法
defineExpose({
  // 获取编辑器实例
  getVditor: () => vditor,
  
  // 获取值
  getValue: () => vditor?.getValue() || '',
  
  // 设置值
  setValue: (value: string) => {
    vditor?.setValue(value)
  },
  
  // 插入内容
  insertValue: (value: string) => {
    vditor?.insertValue(value)
  },
  
  // 清空
  clear: () => {
    vditor?.setValue('')
  },
  
  // 禁用
  disable: () => {
    vditor?.disabled()
  },
  
  // 启用
  enable: () => {
    vditor?.enable()
  },
})
</script>

<style lang="scss" scoped>
.vditor-editor-wrapper {
  width: 100%;
  position: relative;
  
  .math-symbol-btn {
    margin-bottom: 8px;
    display: flex;
    justify-content: flex-end;
  }
  
  .vditor-container {
    width: 100%;
    
    :deep(.vditor) {
      border: 1px solid var(--el-border-color);
      border-radius: 4px;
    }
    
    :deep(.vditor-toolbar) {
      background-color: var(--el-bg-color);
      border-bottom: 1px solid var(--el-border-color);
    }
    
    :deep(.vditor-content) {
      background-color: var(--el-bg-color);
    }
    
    // 禁用状态样式
    &.vditor-disabled {
      :deep(.vditor) {
        background-color: var(--el-fill-color-lighter);
        cursor: not-allowed;
      }
      
      :deep(.vditor-toolbar) {
        background-color: var(--el-fill-color-light);
        pointer-events: none;
        opacity: 0.6;
      }
      
      :deep(.vditor-content) {
        background-color: var(--el-fill-color-lighter);
        cursor: not-allowed;
      }
      
      :deep(.vditor-wysiwyg) {
        cursor: not-allowed;
      }
    }
    
    // 数学公式样式
    :deep(.katex) {
      font-size: 1.1em;
    }
    
    // 图片样式
    :deep(img) {
      max-width: 100%;
      border-radius: 4px;
      margin: 10px 0;
    }
    
    // 表格样式
    :deep(table) {
      border-collapse: collapse;
      width: 100%;
      margin: 10px 0;
      
      th, td {
        border: 1px solid var(--el-border-color);
        padding: 8px;
        text-align: left;
      }
      
      th {
        background-color: var(--el-fill-color-light);
        font-weight: bold;
      }
    }
  }
}
</style>


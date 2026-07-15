<template>
  <div class="image-manager">
    <!-- 上传按钮 -->
    <el-button 
      type="primary" 
      size="small" 
      @click="handleUploadClick"
      :loading="uploading"
    >
      <el-icon><Picture /></el-icon>
      插入图片
    </el-button>
    
    <!-- 隐藏的文件输入 -->
    <input
      ref="fileInput"
      type="file"
      accept="image/jpeg,image/jpg,image/png"
      style="display: none"
      @change="handleFileChange"
    />
    
    <!-- 已上传图片列表 -->
    <div v-if="images.length > 0" class="uploaded-images">
      <div class="images-title">📸 已上传图片（点击可预览，点击 ❌ 删除）</div>
      <div class="images-grid">
        <div 
          v-for="(img, index) in images" 
          :key="index"
          class="image-item"
        >
          <el-image 
            :src="getFullUrl(img.url)" 
            :preview-src-list="[getFullUrl(img.url)]"
            fit="cover"
            class="image-thumb"
          >
            <template #error>
              <div class="image-error">
                <el-icon><Picture /></el-icon>
              </div>
            </template>
          </el-image>
          <el-button 
            type="danger" 
            size="small" 
            circle 
            @click="handleDelete(index)"
            class="delete-btn"
            title="删除此图片"
          >
            <el-icon><Close /></el-icon>
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Picture, Close } from '@element-plus/icons-vue'
import { questionBankApi } from '#/api/question-bank'

const props = defineProps<{
  modelValue: string  // 题目内容或选项内容（包含 Markdown 图片引用）
}>()

const emit = defineEmits<{
  'update:modelValue': [value: string]
}>()

const fileInput = ref<HTMLInputElement>()
const uploading = ref(false)
const images = ref<Array<{ url: string, filename: string }>>([])

// 从内容中提取图片 URL
const extractImages = (content: string) => {
  if (!content) {
    images.value = []
    return
  }
  
  const regex = /!\[\]\((.*?)\)/g
  const matches = [...content.matchAll(regex)]
  images.value = matches.map((match, index) => ({
    url: match[1],
    filename: `image_${index + 1}`
  }))
}

// 监听 modelValue 变化，提取图片列表
watch(() => props.modelValue, (newValue) => {
  extractImages(newValue)
}, { immediate: true })

// 获取完整 URL
const getFullUrl = (url: string) => {
  const baseURL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'
  return url.startsWith('http') ? url : `${baseURL}${url}`
}

// 点击上传按钮
const handleUploadClick = () => {
  fileInput.value?.click()
}

// 文件选择变化
const handleFileChange = async (event: Event) => {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  
  if (!file) return
  
  // 验证文件大小
  const maxSize = 10 * 1024 * 1024  // 10MB
  if (file.size > maxSize) {
    ElMessage.error('图片大小不能超过 10MB')
    return
  }
  
  // 验证文件类型
  if (!file.type.match(/image\/(jpeg|jpg|png)/)) {
    ElMessage.error('只支持 JPG 和 PNG 格式的图片')
    return
  }
  
  uploading.value = true
  
  try {
    // 上传图片
    const formData = new FormData()
    formData.append('file', file)
    
    const result = await questionBankApi.uploadQuestionImage(formData)
    
    // 在光标位置插入 Markdown 图片引用
    const markdownImg = `![](${result.url})`
    const newContent = props.modelValue + '\n' + markdownImg
    
    emit('update:modelValue', newContent)
    
    ElMessage.success('图片上传成功')
  } catch (error) {
    console.error('上传失败:', error)
    ElMessage.error('图片上传失败')
  } finally {
    uploading.value = false
    // 重置文件输入
    if (fileInput.value) {
      fileInput.value.value = ''
    }
  }
}

// 删除图片
const handleDelete = async (index: number) => {
  const image = images.value[index]
  
  try {
    // 调用后端删除接口（物理删除文件）
    await questionBankApi.deleteQuestionImage(image.url)
    
    // 从内容中移除对应的 Markdown 引用
    const markdownImg = `![](${image.url})`
    const newContent = props.modelValue.replace(markdownImg, '').trim()
    
    emit('update:modelValue', newContent)
    
    ElMessage.success('图片删除成功')
  } catch (error) {
    console.error('删除失败:', error)
    ElMessage.error('图片删除失败')
  }
}
</script>

<style scoped lang="scss">
.image-manager {
  margin-top: 8px;
}

.uploaded-images {
  margin-top: 12px;
  padding: 12px;
  background: #f5f7fa;
  border-radius: 4px;
}

.images-title {
  font-size: 13px;
  color: #606266;
  margin-bottom: 8px;
  font-weight: 500;
}

.images-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.image-item {
  position: relative;
  width: 80px;
  height: 80px;
}

.image-thumb {
  width: 100%;
  height: 100%;
  border-radius: 4px;
  border: 2px solid #dcdfe6;
  overflow: hidden;
  cursor: pointer;
  
  &:hover {
    border-color: #409eff;
  }
}

.image-error {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  background: #f5f7fa;
  color: #909399;
  font-size: 24px;
}

.delete-btn {
  position: absolute;
  top: -8px;
  right: -8px;
  width: 20px;
  height: 20px;
  padding: 0;
  font-size: 12px;
  
  &:hover {
    transform: scale(1.1);
  }
}
</style>


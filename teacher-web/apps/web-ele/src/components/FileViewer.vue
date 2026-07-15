<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue';

import { useAppConfig } from '@vben/hooks';

import {
  FullScreen,
  Loading,
  Minus,
  Plus,
  Refresh,
} from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

const props = defineProps<{
  fileType?: string; // 文件类型：pdf/image/word
  fileUrl: string; // 文件 URL
}>();

// 获取后端 API 基础路径
const { apiURL } = useAppConfig(import.meta.env, import.meta.env.PROD);
const apiBaseUrl =
  apiURL && apiURL !== '/api'
    ? apiURL
    : 'http://localhost:8080';

const zoomLevel = ref(1);
const loading = ref(true);
const imageContainer = ref<HTMLElement>();
const imageElement = ref<HTMLImageElement>();

// 判断文件类型
const isImage = computed(() => {
  if (props.fileType === 'image') return true;
  return props.fileUrl.match(/\.(jpg|jpeg|png|gif|bmp|webp)$/i) !== null;
});

const isPdf = computed(() => {
  if (props.fileType === 'pdf') return true;
  return props.fileUrl.endsWith('.pdf');
});

// 构建完整的文件 URL
const fullFileUrl = computed(() => {
  let url = props.fileUrl;
  // 如果是相对路径（以 /uploads/ 开头），添加后端 API 基础路径
  if (url && url.startsWith('/uploads/')) {
    url = apiBaseUrl + url;
    console.log('📄 FileViewer URL 转换:', props.fileUrl, '→', url);
  }
  return url;
});

// PDF 查看器 URL（使用浏览器内置 PDF 查看器）
const pdfViewerUrl = computed(() => {
  return `${fullFileUrl.value}#view=FitH&toolbar=1`;
});

// 图片样式
const imageStyle = computed(() => ({
  transform: `scale(${zoomLevel.value})`,
  transformOrigin: 'center center',
  transition: 'transform 0.3s ease',
  cursor: zoomLevel.value > 1 ? 'move' : 'default',
}));

// 缩放控制
const zoomIn = () => {
  zoomLevel.value = Math.min(zoomLevel.value + 0.2, 5);
};

const zoomOut = () => {
  zoomLevel.value = Math.max(zoomLevel.value - 0.2, 0.3);
};

const resetZoom = () => {
  zoomLevel.value = 1;
};

// 适应屏幕
const fitToScreen = () => {
  nextTick(() => {
    if (!imageContainer.value || !imageElement.value) return;

    const containerWidth = imageContainer.value.clientWidth - 40; // 减去 padding
    const containerHeight = imageContainer.value.clientHeight - 40;
    const imageWidth = imageElement.value.naturalWidth;
    const imageHeight = imageElement.value.naturalHeight;

    const scaleX = containerWidth / imageWidth;
    const scaleY = containerHeight / imageHeight;

    zoomLevel.value = Math.min(scaleX, scaleY, 1); // 不放大，只缩小
  });
};

// 图片加载完成
const onImageLoad = () => {
  loading.value = false;
  // 自动适应屏幕
  fitToScreen();
};

// 图片加载失败
const onImageError = () => {
  loading.value = false;
  ElMessage.error('图片加载失败');
};

// PDF 加载完成
const onPdfLoad = () => {
  loading.value = false;
};

// 监听文件 URL 变化
watch(
  () => props.fileUrl,
  () => {
    loading.value = true;
    zoomLevel.value = 1;
  },
  { immediate: true },
);
</script>

<template>
  <div class="file-viewer">
    <!-- 缩放控制（顶部，仅图片） -->
    <div v-if="isImage && !loading" class="zoom-controls-top">
      <el-button-group size="small">
        <el-button @click="zoomOut" :icon="Minus" :disabled="zoomLevel <= 0.3">
          缩小
        </el-button>
        <el-button disabled class="zoom-display">
          {{ Math.round(zoomLevel * 100) }}%
        </el-button>
        <el-button @click="zoomIn" :icon="Plus" :disabled="zoomLevel >= 5">
          放大
        </el-button>
        <el-button @click="resetZoom" :icon="Refresh"> 重置 </el-button>
        <el-button @click="fitToScreen" :icon="FullScreen">
          适应屏幕
        </el-button>
      </el-button-group>
    </div>

    <!-- 图片格式 -->
    <div v-if="isImage" class="image-viewer" ref="imageContainer">
      <img
        ref="imageElement"
        :src="fullFileUrl"
        :style="imageStyle"
        alt="原始文件"
        @load="onImageLoad"
        @error="onImageError"
      />
    </div>

    <!-- PDF 格式（包括 Word 转换后的 PDF） -->
    <iframe
      v-else-if="isPdf"
      :src="pdfViewerUrl"
      class="pdf-viewer"
      frameborder="0"
      @load="onPdfLoad"
    ></iframe>

    <!-- 加载中 -->
    <div v-if="loading" class="loading-overlay">
      <el-icon class="is-loading"><Loading /></el-icon>
      <span>加载中...</span>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.file-viewer {
  position: relative;
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 100%;
  background: #f5f5f5;

  .zoom-controls-top {
    z-index: 10;
    display: flex;
    justify-content: center;
    padding: 12px;
    background: white;
    border-bottom: 1px solid #e0e0e0;

    .zoom-display {
      min-width: 80px;
      font-weight: 600;
      color: #409eff;
    }
  }

  .image-viewer {
    display: flex;
    flex: 1;
    align-items: center;
    justify-content: center;
    padding: 20px;
    overflow: auto;
    background: #f5f5f5;

    &::-webkit-scrollbar {
      width: 8px;
      height: 8px;
    }

    &::-webkit-scrollbar-thumb {
      background: #ccc;
      border-radius: 4px;

      &:hover {
        background: #999;
      }
    }

    img {
      max-width: none;
      height: auto;
      background: white;
      border-radius: 4px;
      box-shadow: 0 2px 12px rgb(0 0 0 / 15%);
    }
  }

  .pdf-viewer {
    flex: 1;
    width: 100%;
    height: 100%;
    border: none;
  }

  .loading-overlay {
    position: absolute;
    top: 50%;
    left: 50%;
    z-index: 100;
    display: flex;
    flex-direction: column;
    gap: 10px;
    align-items: center;
    font-size: 14px;
    color: #666;
    transform: translate(-50%, -50%);

    .el-icon {
      font-size: 32px;
    }
  }
}
</style>

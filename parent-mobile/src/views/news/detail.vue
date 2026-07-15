<template>
  <div class="news-detail">
    <van-nav-bar
      title="资讯详情"
      left-arrow
      fixed
      placeholder
      @click-left="$router.back()"
    />

    <div v-if="loading" class="news-detail__loading">
      <van-loading size="24px">加载中...</van-loading>
    </div>

    <div v-else-if="!news" class="news-detail__empty">
      <van-empty description="资讯不存在或已下架" />
    </div>

    <div v-else class="news-detail__content">
      <h1 class="news-title">{{ news.title }}</h1>
      <p v-if="news.subTitle" class="news-subtitle">{{ news.subTitle }}</p>
      <p class="news-meta">
        <span>{{ news.author }}</span>
        <span class="dot" />
        <span>{{ categoryLabel(news.category) }}</span>
        <span class="dot" />
        <span>{{ news.publishTime || news.createdTime }}</span>
      </p>

      <div v-if="news.coverImage" class="news-cover">
        <img :src="resolveAssetUrl(news.coverImage)" alt="封面图" />
      </div>

      <div class="news-body" v-html="news.content" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import type { ParentNewsItem } from '@/api'
import { getParentNewsDetail } from '@/api'
import { showToast } from 'vant'
import { fixHtmlImageSrc, resolveAssetUrl } from '@/utils/url'

const route = useRoute()
const news = ref<ParentNewsItem | null>(null)
const loading = ref(false)

function categoryLabel(category?: string) {
  switch (category) {
    case 'EDUCATION_POLICY':
      return '教育政策'
    case 'GROWTH_MENTAL':
      return '身心成长'
    case 'LEARNING_METHOD':
      return '学习方法'
    default:
      return category || ''
  }
}

onMounted(async () => {
  const id = route.query.id as string
  if (!id) {
    showToast('缺少资讯ID')
    return
  }
  loading.value = true
  try {
    const detail = await getParentNewsDetail(id)
    detail.coverImage = detail.coverImage ? resolveAssetUrl(detail.coverImage) : detail.coverImage
    detail.content = fixHtmlImageSrc(detail.content)
    news.value = detail
  } catch (e: any) {
    console.error('加载资讯详情失败', e)
    showToast(e?.message || '加载失败')
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.news-detail {
  padding-bottom: 16px;
}

.news-detail__content {
  padding: 16px;
}

.news-title {
  font-size: 20px;
  font-weight: 600;
  margin: 0 0 8px;
}

.news-subtitle {
  font-size: 14px;
  color: #666;
  margin: 0 0 8px;
}

.news-meta {
  font-size: 12px;
  color: #999;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
}

.dot {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: #ccc;
}

.news-cover {
  margin-bottom: 12px;
  border-radius: 8px;
  overflow: hidden;
}

.news-cover img {
  width: 100%;
  display: block;
}

.news-body {
  font-size: 14px;
  color: #333;
  line-height: 1.7;
}

.news-body :deep(img) {
  max-width: 100%;
  height: auto;
  display: block;
}

.news-detail__loading {
  padding: 40px 0;
  display: flex;
  justify-content: center;
}

.news-detail__empty {
  padding: 40px 0;
}
</style>



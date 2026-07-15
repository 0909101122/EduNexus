<template>
  <div class="news-list">
    <van-nav-bar
      title="教育资讯"
      left-arrow
      fixed
      placeholder
      @click-left="$router.back()"
    />

    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多了"
        @load="onLoad"
      >
        <div
          v-for="item in list"
          :key="item.id"
          class="news-item"
          @click="goDetail(item)"
        >
          <div class="news-item__main">
            <div class="news-item__title">
              {{ item.title }}
            </div>
            <div v-if="item.subTitle" class="news-item__subtitle">
              {{ item.subTitle }}
            </div>
            <div class="news-item__meta">
              <span>{{ item.author }}</span>
              <span class="dot" />
              <span>{{ categoryLabel(item.category) }}</span>
              <span class="dot" />
              <span>{{ item.publishTime || item.createdTime }}</span>
            </div>
          </div>
          <div v-if="item.coverImage" class="news-item__thumb">
            <img :src="resolveAssetUrl(item.coverImage)" alt="封面图" />
          </div>
        </div>
        <van-empty v-if="!loading && list.length === 0" description="暂无资讯" />
      </van-list>
    </van-pull-refresh>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { ParentNewsItem } from '@/api'
import { getParentNews, getParentNewsCarousel } from '@/api'
import { showToast } from 'vant'
import { resolveAssetUrl } from '@/utils/url'

const router = useRouter()

const list = ref<ParentNewsItem[]>([])
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)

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

async function fetchData(reset = false) {
  if (reset) {
    pageNum.value = 1
    list.value = []
    finished.value = false
  }
  loading.value = true
  try {
    // 置顶资讯：只在首次加载时插到列表顶部展示一次
    if (reset) {
      const topList = await getParentNewsCarousel(50)
      list.value = topList || []
    }

    // 普通资讯分页（不含置顶）
    const res = await getParentNews(pageNum.value, pageSize.value)
    list.value = list.value.concat(res.records || [])
    total.value = res.total || 0
    if (!res.records || res.records.length < pageSize.value) {
      finished.value = true
    } else {
      pageNum.value += 1
    }
  } catch (e: any) {
    console.error('加载资讯列表失败', e)
    showToast(e?.message || '加载失败')
    finished.value = true
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

function onLoad() {
  if (finished.value) return
  fetchData()
}

function onRefresh() {
  finished.value = false
  fetchData(true)
}

function goDetail(item: ParentNewsItem) {
  router.push({ path: '/news/detail', query: { id: item.id } })
}

onMounted(() => {
  fetchData(true)
})
</script>

<style scoped>
.news-list {
  padding-bottom: 16px;
}

.news-item {
  display: flex;
  align-items: stretch;
  padding: 12px 16px;
  border-bottom: 1px solid #f2f3f5;
  background: #ffffff;
}

.news-item__main {
  flex: 1;
  min-width: 0;
}

.news-item__title {
  font-size: 15px;
  font-weight: 500;
  color: #323233;
  margin-bottom: 4px;
}

.news-item__subtitle {
  font-size: 13px;
  color: #646566;
  margin-bottom: 4px;
}

.news-item__meta {
  font-size: 12px;
  color: #969799;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
}

.news-item__thumb {
  width: 96px;
  height: 72px;
  margin-left: 8px;
  border-radius: 8px;
  overflow: hidden;
  background: #f2f3f5;
  flex-shrink: 0;
}

.news-item__thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.dot {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: #ccc;
}
</style>



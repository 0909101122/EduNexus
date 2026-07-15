<template>
  <div class="home">
    <!-- 顶部导航 -->
    <van-nav-bar title="首页" fixed placeholder />

    <!-- 1 置顶资讯轮播 -->
    <div class="carousel-wrapper" v-if="carouselList.length">
      <van-swipe :autoplay="4000" indicator-color="#fff">
        <van-swipe-item
          v-for="item in carouselList"
          :key="item.id"
          @click="goNewsDetail(item.id)"
        >
          <div class="carousel-item">
            <van-image
              v-if="item.coverImage"
              :src="resolveAssetUrl(item.coverImage)"
              width="100%"
              height="160"
              fit="cover"
            />
            <div class="carousel-content">
              <div class="carousel-tag">置顶资讯</div>
              <div class="carousel-title">
                {{ item.title }}
              </div>
            </div>
          </div>
        </van-swipe-item>
      </van-swipe>
    </div>

    <!-- 2 孩子信息卡片 -->
    <div class="section">
      <van-cell-group inset>
        <template v-if="currentChild">
          <van-cell
            :title="currentChild.studentName"
            :label="currentChildLabel"
            center
          >
            <template #icon>
              <div class="child-avatar">
                {{ currentChild.studentName?.charAt(0) || '孩' }}
              </div>
            </template>
            <template #value>
              <van-tag plain type="primary">
                {{ currentChild.relationType === 'FATHER' ? '父亲' : '母亲' }}
              </van-tag>
            </template>
          </van-cell>
        </template>
        <template v-else>
          <van-cell center title="暂未添加孩子" label="请前往“孩子”页面添加孩子关系">
            <template #icon>
              <van-icon name="friends-o" color="#969799" size="20" />
            </template>
            <template #value>
              <van-button size="small" type="primary" round @click="goChildManage">
                去添加
              </van-button>
            </template>
          </van-cell>
        </template>
      </van-cell-group>
    </div>

    <!-- 3 今日学习概要（先用占位数据） -->
    <div class="section">
      <van-cell-group inset title="今日学习">
        <van-grid :column-num="3" :border="false">
          <van-grid-item>
            <div class="grid-item-content">
              <div class="grid-item-label">练题</div>
              <div class="grid-item-value">{{ todayStats.done }}</div>
            </div>
          </van-grid-item>
          <van-grid-item>
            <div class="grid-item-content">
              <div class="grid-item-label">正确率</div>
              <div class="grid-item-value">{{ todayStats.rate }}</div>
            </div>
          </van-grid-item>
          <van-grid-item>
            <div class="grid-item-content">
              <div class="grid-item-label">掌握度</div>
              <div class="grid-item-value">{{ todayStats.mastery }}</div>
            </div>
          </van-grid-item>
        </van-grid>
      </van-cell-group>
    </div>

    <!-- 4 教育资讯列表 -->
    <div class="section">
      <van-cell-group inset>
        <van-cell title="教育资讯" is-link @click="goNewsList" />
      </van-cell-group>
      <div v-if="newsList.length" class="news-section">
        <div
          v-for="item in newsList"
          :key="item.id"
          class="news-card"
          @click="goNewsDetail(item.id)"
        >
          <div class="news-card__main">
            <div class="news-card__title">
              {{ item.title }}
            </div>
            <div v-if="item.subTitle" class="news-card__subtitle">
              {{ item.subTitle }}
            </div>
            <div class="news-card__meta">
              <span>{{ item.author }}</span>
              <span class="dot" />
              <span>{{ categoryLabel(item.category) }}</span>
            </div>
          </div>
          <div v-if="item.coverImage" class="news-card__thumb">
            <img :src="resolveAssetUrl(item.coverImage)" alt="封面图" />
          </div>
        </div>
      </div>
      <van-empty
        v-else
        image-size="80"
        description="暂无教育资讯"
      />
    </div>

  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import type { ParentStudent } from '@/api'
import {
  getParentStudents,
  getParentNews,
  getParentNewsCarousel,
  getTodayStats,
  type ParentNewsItem
} from '@/api'
import { resolveAssetUrl } from '@/utils/url'

const router = useRouter()

// 孩子信息
const children = ref<ParentStudent[]>([])
const currentChild = computed(() => (children.value.length ? children.value[0] : null))
const currentChildLabel = computed(() => {
  if (!currentChild.value) return ''
  return `年级：${currentChild.value.grade || '未知'}`
})

// 今日学习统计
const today = ref({ done: 0, rate: '0%', mastery: '0%' })

// 使用计算属性确保响应式更新
const todayStats = computed(() => ({
  done: String(today.value.done),
  rate: today.value.rate,
  mastery: today.value.mastery
}))

// 置顶资讯轮播
const carouselList = ref<ParentNewsItem[]>([])

// 教育资讯列表（首页只取前几条）
const newsList = ref<ParentNewsItem[]>([])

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

async function loadChildren() {
  try {
    const list = await getParentStudents()
    children.value = list || []
  } catch (e: any) {
    console.error('加载孩子列表失败', e)
    showToast(e?.message || '加载孩子信息失败')
  }
}

async function loadCarousel() {
  try {
    const list = await getParentNewsCarousel(5)
    carouselList.value = list || []
  } catch (e: any) {
    console.error('加载轮播资讯失败', e)
  }
}

async function loadNewsList() {
  try {
    const res = await getParentNews(1, 5)
    newsList.value = res.records || []
  } catch (e: any) {
    console.error('加载教育资讯失败', e)
  }
}

async function loadTodayStats() {
  if (!currentChild.value?.studentId) {
    // 没有绑定孩子时，显示默认值
    today.value.done = 0
    today.value.rate = '0%'
    today.value.mastery = '0%'
    return
  }
  try {
    console.log('开始加载今日学习统计, studentId:', currentChild.value.studentId)
    const stats = await getTodayStats(currentChild.value.studentId)
    console.log('今日学习统计响应:', stats)
    
    // 处理可能的嵌套结构（如果后端返回的是 Result 包装）
    const data = (stats as any)?.data || stats
    
    // 直接修改对象属性，保持响应式
    today.value.done = data?.done ?? 0
    today.value.rate = data?.rate || '0%'
    today.value.mastery = data?.mastery || '0%'
    
    console.log('更新后的 today.value:', today.value)
  } catch (e: any) {
    console.error('加载今日学习统计失败', e)
    console.error('错误详情:', e?.response?.data || e?.message || e)
    // 失败时保持默认值
    today.value.done = 0
    today.value.rate = '0%'
    today.value.mastery = '0%'
  }
}

function goNewsDetail(id: string) {
  router.push({ path: '/news/detail', query: { id } })
}

function goNewsList() {
  router.push('/news')
}

function goChildManage() {
  router.push('/parent/home')
}

onMounted(() => {
  loadChildren().then(() => {
    // 加载完孩子列表后，再加载今日学习统计
    if (currentChild.value?.studentId) {
      loadTodayStats()
    }
  })
  loadCarousel()
  loadNewsList()
})

// 监听当前孩子变化，重新加载统计（使用 immediate: false 避免初始化时重复调用）
watch(currentChild, (newChild) => {
  if (newChild?.studentId) {
    loadTodayStats()
  } else {
    today.value.done = 0
    today.value.rate = '0%'
    today.value.mastery = '0%'
  }
}, { immediate: false })
</script>

<style scoped>
.home {
  padding-bottom: 50px;
}

.section {
  margin-top: 12px;
}

.carousel-wrapper {
  margin: 8px 12px 4px;
  border-radius: 12px;
  overflow: hidden;
}

.carousel-item {
  position: relative;
  width: 100%;
  height: 180px;
  background: #333;
  color: #fff;
}

.carousel-content {
  position: absolute;
  left: 12px;
  right: 12px;
  bottom: 12px;
}

.carousel-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
  background: rgba(0, 0, 0, 0.5);
  margin-bottom: 4px;
}

.carousel-title {
  font-size: 15px;
  font-weight: 600;
  line-height: 1.4;
  text-shadow: 0 1px 3px rgba(0, 0, 0, 0.4);
}

.child-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: #1989fa;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  margin-right: 12px;
}

.news-section {
  padding: 0 12px;
}

.news-card {
  display: flex;
  align-items: stretch;
  padding: 10px 8px;
  border-bottom: 1px solid #f2f3f5;
  background: #ffffff;
  border-radius: 8px;
  margin: 8px 0;
}

.news-card__main {
  flex: 1;
  min-width: 0;
}

.news-card__title {
  font-size: 14px;
  font-weight: 500;
  color: #323233;
  margin-bottom: 4px;
}

.news-card__subtitle {
  font-size: 12px;
  color: #646566;
  margin-bottom: 4px;
}

.news-card__meta {
  font-size: 12px;
  color: #969799;
  display: flex;
  align-items: center;
  gap: 4px;
}

.news-card__thumb {
  width: 80px;
  height: 60px;
  margin-left: 8px;
  border-radius: 6px;
  overflow: hidden;
  background: #f2f3f5;
  flex-shrink: 0;
}

.news-card__thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.grid-item-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 8px 0;
}

.grid-item-label {
  font-size: 13px;
  color: #646566;
  margin-bottom: 4px;
}

.grid-item-value {
  font-size: 18px;
  font-weight: 600;
  color: #323233;
}

.dot {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: #ccc;
}
</style>


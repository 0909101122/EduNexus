<template>
  <div class="mistakes-page">
    <!-- 顶部导航 -->
    <van-nav-bar
      title="错题本"
      left-arrow
      @click-left="onClickLeft"
      class="nav-bar"
    />

    <!-- 统计卡片 -->
    <div class="stats-section">
      <div class="stat-card">
        <div class="stat-value">{{ totalMistakes }}</div>
        <div class="stat-label">错题总数</div>
      </div>
      <div class="stat-card">
        <div class="stat-value">{{ reviewedCount }}</div>
        <div class="stat-label">已复习</div>
      </div>
      <div class="stat-card">
        <div class="stat-value">{{ masteredCount }}</div>
        <div class="stat-label">已掌握</div>
      </div>
    </div>

    <!-- 错题列表 -->
    <div class="content-area">
      <div v-if="loading" class="loading-state">
        <van-loading />
        <p>加载中...</p>
      </div>
      <div v-else-if="mistakesList.length === 0" class="empty-state">
        <van-empty description="暂无错题" />
      </div>
      <div v-else class="mistakes-list">
        <div 
          v-for="(item, index) in mistakesList" 
          :key="item.id"
          class="mistake-item"
          @click="viewDetail(item)"
        >
          <div class="mistake-header">
            <span class="mistake-number">错题 #{{ index + 1 }}</span>
            <van-tag 
              :type="item.mastered ? 'success' : (item.reviewed ? 'primary' : 'warning')" 
              size="medium"
            >
              {{ item.mastered ? '已掌握' : (item.reviewed ? '已复习' : '待复习') }}
            </van-tag>
          </div>
          
          <div class="mistake-question">
            {{ item.questionContent || '题目内容加载中...' }}
          </div>

          <div class="mistake-footer">
            <span class="mistake-date">{{ formatDate(item.lastMistakeDate) }}</span>
            <span class="mistake-count">错误 {{ item.totalMistakes || 0 }} 次</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 底部操作按钮 -->
    <div v-if="mistakesList.length > 0" class="action-buttons">
      <van-button 
        type="primary" 
        size="large" 
        block
        @click="startReview"
      >
        开始复习错题
      </van-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showLoadingToast, closeToast } from 'vant'
import { mistakeApi } from '@/api/learning'
import type { MistakeRecord, MistakeStats } from '@/types/learning'
import { useUserStore } from '@/store/modules/user'

const router = useRouter()
const userStore = useUserStore()

// 状态
const loading = ref(false)
const totalMistakes = ref(0)
const reviewedCount = ref(0)
const masteredCount = ref(0)
const mistakesList = ref<MistakeRecord[]>([])
const stats = ref<MistakeStats | null>(null)

// 获取学生ID
const studentId = computed(() => {
  return userStore.userInfo?.id || localStorage.getItem('studentId') || ''
})

// 获取错题列表
const loadMistakes = async () => {
  if (!studentId.value) {
    showToast('请先登录')
    return
  }

  try {
    loading.value = true
    const response = await mistakeApi.getMistakeRecords(studentId.value, undefined, 1, 100)
    if (response && response.records) {
      mistakesList.value = response.records
      totalMistakes.value = response.total || 0
    }
  } catch (error: any) {
    console.error('获取错题列表失败:', error)
    showToast(error.message || '获取错题列表失败')
  } finally {
    loading.value = false
  }
}

// 获取错题统计
const loadStats = async () => {
  if (!studentId.value) {
    return
  }

  try {
    const response = await mistakeApi.getMistakeStats(studentId.value)
    if (response) {
      stats.value = response
      totalMistakes.value = response.totalMistakes || 0
      reviewedCount.value = response.reviewedCount || 0
      masteredCount.value = response.masteredCount || 0
    }
  } catch (error: any) {
    console.error('获取错题统计失败:', error)
  }
}

// 初始化
onMounted(async () => {
  showLoadingToast({
    message: '加载中...',
    forbidClick: true
  })
  
  await Promise.all([
    loadStats(),
    loadMistakes()
  ])
  
  closeToast()
})

const onClickLeft = () => {
  router.back()
}

const formatDate = (date: string | Date | undefined) => {
  if (!date) return ''
  const d = typeof date === 'string' ? new Date(date) : date
  return d.toLocaleDateString('zh-CN', {
    month: 'numeric',
    day: 'numeric'
  })
}

const viewDetail = (_item: MistakeRecord) => {
  showToast('查看错题详情')
  // TODO: 跳转到错题详情页面
}

const startReview = () => {
  if (mistakesList.value.length === 0) {
    showToast('暂无错题可复习')
    return
  }
  
  // 跳转到答题页面，使用错题复习模式
  router.push({ 
    name: 'StudentAnswer', 
    query: { 
      mode: 'mistake-review',
      studentId: studentId.value
    } 
  })
}
</script>

<style lang="scss" scoped>
.mistakes-page {
  width: 100vw;
  height: 100vh;
  background: #f5f7fa;
  display: flex;
  flex-direction: column;
}

.nav-bar {
  flex-shrink: 0;
  
  :deep(.van-nav-bar) {
    background: linear-gradient(135deg, #f59e0b 0%, #ef4444 100%);
    
    .van-nav-bar__title {
      color: #fff;
      font-size: 2.5vw;
      font-weight: 600;
    }
    
    .van-icon {
      color: #fff;
      font-size: 2.5vw;
    }
  }
}

.stats-section {
  flex-shrink: 0;
  display: flex;
  gap: 2vw;
  padding: 3vh 5vw 2vh;
}

.stat-card {
  flex: 1;
  background: #fff;
  border-radius: 2vh;
  padding: 3vh 2vw;
  text-align: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);

  .stat-value {
    font-size: 4vw;
    font-weight: bold;
    color: #667eea;
    margin-bottom: 1vh;
  }

  .stat-label {
    font-size: 1.8vw;
    color: #646566;
  }
}

.content-area {
  flex: 1;
  overflow-y: auto;
  padding: 0 5vw 3vh;
}

.loading-state,
.empty-state {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2vh;

  :deep(.van-loading) {
    margin-bottom: 2vh;
  }

  p {
    font-size: 2vw;
    color: #969799;
  }

  :deep(.van-empty) {
    .van-empty__description {
      font-size: 2vw;
      color: #969799;
    }
  }
}

.mistakes-list {
  display: flex;
  flex-direction: column;
  gap: 2vh;
}

.mistake-item {
  background: #fff;
  border-radius: 2vh;
  padding: 3vh 3vw;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  cursor: pointer;
  transition: all 0.3s ease;

  &:hover {
    transform: translateY(-0.5vh);
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  }

  &:active {
    transform: scale(0.98);
  }
}

.mistake-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 2vh;

  .mistake-number {
    font-size: 2vw;
    font-weight: 600;
    color: #323233;
  }

  :deep(.van-tag) {
    font-size: 1.6vw;
    padding: 0.6vh 1.8vw;
  }
}

.mistake-question {
  font-size: 2.2vw;
  line-height: 1.6;
  color: #323233;
  margin-bottom: 2vh;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  overflow: hidden;
}

.mistake-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 1.5vh;
  border-top: 1px solid #f0f0f0;

  .mistake-date,
  .mistake-count {
    font-size: 1.8vw;
    color: #969799;
  }

  .mistake-count {
    color: #f85149;
  }
}

.action-buttons {
  flex-shrink: 0;
  padding: 2vh 5vw 3vh;
  background: #fff;
  box-shadow: 0 -2px 12px rgba(0, 0, 0, 0.08);

  :deep(.van-button) {
    height: 6vh;
    font-size: 2.2vw;
    font-weight: 600;
  }
}
</style>


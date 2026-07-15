<template>
  <div class="learning-insights">
    <van-nav-bar title="学习洞察" fixed placeholder left-arrow @click-left="goBack" />

    <div class="insights-content page-container--with-tabbar">
      <div class="card">
        <div class="card__header">
          <h3>学习数据报告（家长版）</h3>
          <van-tag type="primary">AI 生成</van-tag>
        </div>
        <div class="range-selector">
          <span>时间范围：</span>
          <van-radio-group v-model="range" direction="horizontal">
            <van-radio name="today">今日</van-radio>
            <van-radio name="week">本周</van-radio>
            <van-radio name="month">本月</van-radio>
          </van-radio-group>
        </div>
        <van-button
          type="primary"
          block
          round
          :loading="loading"
          @click="handleGenerate"
        >
          生成学习报告
        </van-button>
        <p class="tips">报告仅本人/家长可见，使用管理端配置的 AI 隐私接口生成。</p>
      </div>

      <div class="card" v-if="reportText || keyMetrics">
        <div class="card__header">
          <h3>报告正文</h3>
        </div>
        <van-skeleton v-if="loading" title :row="4" />
        <div v-else>
          <p v-if="!reportText" class="placeholder">尚未生成报告</p>
          <div v-else class="report-text">
            <VditorViewer :content="reportText" />
          </div>
        </div>
      </div>

      <div class="card" v-if="keyMetrics">
        <div class="card__header">
          <h3>关键指标</h3>
        </div>
        <div class="metrics-grid">
          <div class="metric">
            <p class="label">总答题量</p>
            <p class="value">{{ keyMetrics.totalAnswers ?? '--' }}</p>
          </div>
          <div class="metric">
            <p class="label">总体正确率</p>
            <p class="value">{{ pct(keyMetrics.correctRate) }}</p>
          </div>
          <div class="metric">
            <p class="label">活跃天数</p>
            <p class="value">{{ keyMetrics.activeDays ?? '--' }}</p>
          </div>
          <div class="metric">
            <p class="label">每日一练完成率</p>
            <p class="value">{{ pct(keyMetrics.dailyPracticeCompletionRate) }}</p>
          </div>
          <div class="metric">
            <p class="label">智能练习会话数</p>
            <p class="value">{{ keyMetrics.sessions ?? '--' }}</p>
          </div>
          <div class="metric">
            <p class="label">智能练习正确率</p>
            <p class="value">{{ pct(keyMetrics.sessionAvgCorrectRate) }}</p>
          </div>
        </div>

        <div class="weak-list" v-if="(keyMetrics.weakPoints || []).length">
          <h4>薄弱知识点（Top）</h4>
          <van-cell-group inset>
            <van-cell
              v-for="item in keyMetrics.weakPoints"
              :key="item.kpId || item.kpName"
              :title="item.kpName || '知识点'"
              :label="`掌握度 ${item.mastery ?? '--'}，练习 ${item.practiceCount ?? '--'} 次`"
            />
          </van-cell-group>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { getLearningInsightReport } from '@/api/learningInsights'
import { useUserStore } from '@/store'
import VditorViewer from '@/components/VditorViewer.vue'

const router = useRouter()
const userStore = useUserStore()

const range = ref<'today' | 'week' | 'month'>('week')
const loading = ref(false)
const reportText = ref('')
const keyMetrics = ref<Record<string, any> | null>(null)

const goBack = () => router.back()

const handleGenerate = async () => {
  if (!userStore.userInfo?.id) {
    showToast('请先登录')
    router.push('/login')
    return
  }
  loading.value = true
  try {
    const res = await getLearningInsightReport({
      studentId: userStore.userInfo.id,
      range: range.value,
      subject: userStore.userInfo.subjectCode || 'math'
    })
    if (!res.success) {
      showToast(res.message || '生成失败，请重试')
      return
    }
    reportText.value = res.reportText || ''
    keyMetrics.value = res.keyMetrics || null
  } catch (e) {
    console.error(e)
    showToast('生成失败，请重试')
  } finally {
    loading.value = false
  }
}

const pct = (v: any) => {
  if (v === null || v === undefined) return '--'
  return `${Math.round(Number(v) * 1000) / 10}%`
}

const summaryWeakPoints = computed(() => (keyMetrics.value?.weakPoints || []) as any[])
</script>

<style lang="scss" scoped>
@import '@/assets/styles/variables.scss';

.learning-insights {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  background: $bg-secondary;
  overflow: hidden;
}

.insights-content {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  padding: $spacing-lg;
}

.card {
  background: white;
  border-radius: $radius-lg;
  padding: $spacing-lg;
  margin-bottom: $spacing-xl;
  box-shadow: $shadow-md;

  .card__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: $spacing-md;

    h3 {
      margin: 0;
      font-size: $font-size-lg;
      font-weight: $font-weight-bold;
      color: $text-primary;
      display: flex;
      align-items: center;
      gap: $spacing-sm;
    }
  }

  .tips {
    margin-top: $spacing-sm;
    font-size: $font-size-sm;
    color: $text-secondary;
  }

  .placeholder {
    color: $text-hint;
    font-size: $font-size-sm;
  }
}

.range-selector {
  display: flex;
  align-items: center;
  gap: $spacing-md;
  margin: $spacing-md 0;
  color: $text-secondary;
}

.report-text {
  line-height: 1.6;
  color: $text-primary;
  font-size: $font-size-base;
}

.metrics-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
  gap: $spacing-md;
  margin-top: $spacing-md;

  .metric {
    background: $bg-secondary;
    border-radius: $radius-md;
    padding: $spacing-md;

    .label {
      color: $text-secondary;
      font-size: $font-size-sm;
      margin: 0 0 $spacing-xs;
    }

    .value {
      margin: 0;
      font-size: $font-size-xl;
      font-weight: $font-weight-bold;
      color: $text-primary;
    }
  }
}

.weak-list {
  margin-top: $spacing-lg;

  h4 {
    margin: 0 0 $spacing-sm;
    font-size: $font-size-base;
    font-weight: $font-weight-semibold;
    color: $text-primary;
  }
}

:deep(.van-nav-bar) {
  background: white;
  box-shadow: $shadow-sm;
}
</style>

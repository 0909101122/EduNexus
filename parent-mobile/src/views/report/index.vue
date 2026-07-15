<template>
  <div class="report">
    <van-nav-bar title="学习报告" fixed placeholder />
    <div class="content">
      <!-- AI学习报告按钮 -->
      <div class="ai-report-section">
        <button class="ai-report-button" @click="showAiReport" :disabled="loadingAiReport">
          <svg
            xmlns="http://www.w3.org/2000/svg"
            viewBox="0 0 24 24"
            class="btn-svg"
            width="1.5rem"
          >
            <path
              d="M5.83087 18.1693L3.00261 20.9979M7.95219 20.2906L7.24508 20.9977M3.70955 16.0479L3.00244 16.755M11.3588 6.14844L6.98115 6.14844C6.65417 6.14844 6.43834 6.20823 6.15796 6.37645L4.34408 7.46478C3.91094 7.72466 3.69438 7.8546 3.63232 8.01389C3.5783 8.15256 3.58885 8.30808 3.66112 8.43818C3.74412 8.58763 3.97626 8.68711 4.44054 8.88609L7.91447 10.3749M11.3588 6.14844C10.7176 6.79012 10.1116 7.56433 9.18973 8.74215L8.32567 9.84608C8.16879 10.0465 8.0327 10.2204 7.91447 10.3749M11.3588 6.14844C11.6532 5.85384 11.955 5.58717 12.2982 5.32221C13.0456 4.7452 14.6119 3.90719 15.5067 3.6056C16.8125 3.16545 17.3933 3.12131 18.5548 3.03303C19.5534 2.95712 20.3717 3.01164 20.6801 3.32001C20.9885 3.62839 21.043 4.44669 20.9671 5.44536C20.8788 6.60685 20.8347 7.18759 20.3945 8.49341C20.0929 9.38818 19.2549 10.9545 18.6779 11.7019C18.413 12.0451 18.1463 12.3469 17.8517 12.6413M7.91447 10.3749C7.58676 10.8033 7.39618 11.0832 7.27999 11.3693C6.93821 12.2106 6.99595 13.1615 7.43702 13.9554C7.64105 14.3226 7.98047 14.662 8.6593 15.3408C9.33813 16.0197 9.67754 16.3591 10.0448 16.5631C10.8386 17.0042 11.7895 17.0619 12.6309 16.7201C12.9169 16.6039 13.1968 16.4134 13.6252 16.0857M13.6252 16.0857L15.114 19.5596C15.313 20.0239 15.4125 20.256 15.5619 20.339C15.692 20.4113 15.8476 20.4218 15.9862 20.3678C16.1455 20.3057 16.2755 20.0892 16.5353 19.656L17.6237 17.8422C17.7919 17.5618 17.8517 17.346 17.8517 17.019L17.8517 12.6413M13.6252 16.0857C13.7798 15.9674 13.9536 15.8313 14.154 15.6745L15.258 14.8104C16.4358 13.8885 17.21 13.2825 17.8517 12.6413"
              stroke="currentColor"
              fill="none"
              stroke-width="2"
              stroke-linecap="round"
              stroke-linejoin="round"
            ></path>
          </svg>
          <span>查看AI学习报告</span>
        </button>
      </div>

      <!-- AI报告加载状态 -->
      <div v-if="loadingAiReport" class="ai-report-loader-wrapper">
        <div class="loader">
          <div class="justify-content-center jimu-primary-loading"></div>
        </div>
      </div>

      <!-- 孩子切换 + 时间维度切换 -->
      <div class="section">
        <van-cell-group inset>
          <van-cell
            v-if="currentChild"
            :title="currentChild.studentName"
            :label="`年级：${currentChild.grade || '未知'}`"
            center
          >
            <template #icon>
              <div class="child-avatar">
                {{ currentChild.studentName?.charAt(0) || '孩' }}
              </div>
            </template>
          </van-cell>
          <van-cell v-else title="暂未添加孩子" label="请前往“孩子”页面添加孩子关系">
            <template #icon>
              <van-icon name="friends-o" color="#969799" size="20" />
            </template>
          </van-cell>
        </van-cell-group>
      </div>

      <!-- 时间范围选择 -->
      <div v-if="currentChild" class="section">
        <van-cell-group inset>
          <van-cell title="时间范围">
            <template #value>
              <van-radio-group v-model="timeRange" direction="horizontal" @change="handleRangeChange">
                <van-radio name="today">今日</van-radio>
                <van-radio name="week">本周</van-radio>
                <van-radio name="month">本月</van-radio>
              </van-radio-group>
            </template>
          </van-cell>
        </van-cell-group>
      </div>

      <!-- AI学习报告内容 -->
      <div v-if="aiReportData" class="section">
        <van-cell-group inset>
          <van-cell title="AI学习报告">
            <template #icon>
              <van-tag type="primary">AI 生成</van-tag>
            </template>
          </van-cell>
        </van-cell-group>
        
        <!-- 报告正文 -->
        <div v-if="aiReportData.reportText" class="report-card">
          <div class="report-text" v-html="formatReportText(aiReportData.reportText)"></div>
        </div>
        
        <!-- 关键指标 -->
        <div v-if="aiReportData.keyMetrics" class="metrics-card">
          <div class="metrics-title">关键指标</div>
          <div class="metrics-grid">
            <div class="metric-item">
              <div class="metric-label">总答题量</div>
              <div class="metric-value">{{ aiReportData.keyMetrics.totalAnswers ?? '--' }}</div>
            </div>
            <div class="metric-item">
              <div class="metric-label">总体正确率</div>
              <div class="metric-value">{{ formatPercent(aiReportData.keyMetrics.correctRate) }}</div>
            </div>
            <div class="metric-item">
              <div class="metric-label">活跃天数</div>
              <div class="metric-value">{{ aiReportData.keyMetrics.activeDays ?? '--' }}</div>
            </div>
            <div class="metric-item">
              <div class="metric-label">每日一练完成率</div>
              <div class="metric-value">{{ formatPercent(aiReportData.keyMetrics.dailyPracticeCompletionRate) }}</div>
            </div>
            <div class="metric-item">
              <div class="metric-label">智能练习会话数</div>
              <div class="metric-value">{{ aiReportData.keyMetrics.sessions ?? '--' }}</div>
            </div>
            <div class="metric-item">
              <div class="metric-label">智能练习正确率</div>
              <div class="metric-value">{{ formatPercent(aiReportData.keyMetrics.sessionAvgCorrectRate) }}</div>
            </div>
          </div>
          
          <!-- 薄弱知识点列表 -->
          <div v-if="aiReportData.keyMetrics.weakPoints && aiReportData.keyMetrics.weakPoints.length > 0" class="weak-points-list">
            <div class="weak-points-title">薄弱知识点（Top）</div>
            <van-cell-group inset>
              <van-cell
                v-for="item in aiReportData.keyMetrics.weakPoints"
                :key="item.kpId || item.kpName"
                :title="item.kpName || '知识点'"
                :label="`掌握度 ${item.mastery ?? '--'}，练习 ${item.practiceCount ?? '--'} 次`"
              />
            </van-cell-group>
          </div>
        </div>
      </div>

      <!-- 今日学习建议 -->
      <div v-if="currentChild && suggestions.length > 0" class="section">
        <van-cell-group inset title="💡 今日学习建议">
          <div
            v-for="suggestion in suggestions"
            :key="suggestion.subjectCode"
            class="suggestion-card"
          >
            <div class="suggestion-header">
              <van-tag type="primary" plain>{{ suggestion.subject }}</van-tag>
              <span v-if="suggestion.weakKnowledgePointCount > 0" class="weak-count">
                有 {{ suggestion.weakKnowledgePointCount }} 个薄弱知识点
              </span>
            </div>
            <div class="suggestion-content">
              <div class="suggestion-item">
                <van-icon name="edit" />
                <span>建议练习 <strong>{{ suggestion.suggestedQuestionCount }}</strong> 道题</span>
              </div>
              <div class="suggestion-item">
                <van-icon name="clock-o" />
                <span>建议学习 <strong>{{ suggestion.suggestedStudyMinutes }}</strong> 分钟</span>
              </div>
            </div>
          </div>
        </van-cell-group>
      </div>

      <!-- 弱项提醒 -->
      <div v-if="currentChild && weakKnowledgeList.length > 0" class="section">
        <van-cell-group inset title="⚠️ 弱项提醒">
          <div
            v-for="item in weakKnowledgeList"
            :key="item.knowledgePointId"
            class="weak-item"
          >
            <div class="weak-item-header">
              <div class="weak-item-name">{{ item.knowledgePointName }}</div>
              <van-tag :type="getMasteryTagType(item.masteryLevel)" plain>
                {{ item.masteryLevel }}%
              </van-tag>
            </div>
            <div class="weak-item-meta">
              <span class="subject-tag">{{ item.subject }}</span>
              <span class="practice-count">已练习 {{ item.practiceCount }} 次</span>
            </div>
            <van-progress
              :percentage="item.masteryLevel"
              :color="getMasteryColor(item.masteryLevel)"
              :show-pivot="false"
              stroke-width="4"
            />
          </div>
        </van-cell-group>
      </div>

      <!-- 空状态 -->
      <van-empty
        v-if="currentChild && weakKnowledgeList.length === 0 && suggestions.length === 0"
        image-size="80"
        description="暂无学习数据"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { showToast } from 'vant'
import type { ParentStudent } from '@/api'
import {
  getParentStudents,
  getWeakKnowledge,
  getLearningSuggestions,
  generateAiReport,
  type WeakKnowledge,
  type LearningSuggestion,
  type LearningInsightResponse
} from '@/api'

// 孩子信息
const children = ref<ParentStudent[]>([])
const currentChild = computed(() => (children.value.length ? children.value[0] : null))

// 弱项提醒
const weakKnowledgeList = ref<WeakKnowledge[]>([])

// 今日学习建议
const suggestions = ref<LearningSuggestion[]>([])

// AI报告加载状态
const loadingAiReport = ref(false)

// 时间范围选择
const timeRange = ref<'today' | 'week' | 'month'>('week')

// AI报告数据
const aiReportData = ref<LearningInsightResponse | null>(null)

async function loadChildren() {
  try {
    const list = await getParentStudents()
    children.value = list || []
  } catch (e: any) {
    console.error('加载孩子列表失败', e)
    showToast(e?.message || '加载孩子信息失败')
  }
}

async function loadWeakKnowledge() {
  if (!currentChild.value?.studentId) {
    weakKnowledgeList.value = []
    return
  }
  try {
    const list = await getWeakKnowledge(currentChild.value.studentId)
    weakKnowledgeList.value = list || []
  } catch (e: any) {
    console.error('加载薄弱知识点失败', e)
    weakKnowledgeList.value = []
  }
}

async function loadSuggestions() {
  if (!currentChild.value?.studentId) {
    suggestions.value = []
    return
  }
  try {
    const list = await getLearningSuggestions(currentChild.value.studentId)
    suggestions.value = list || []
  } catch (e: any) {
    console.error('加载学习建议失败', e)
    suggestions.value = []
  }
}

function getMasteryTagType(mastery: number): 'danger' | 'warning' | 'default' {
  if (mastery < 20) return 'danger'
  if (mastery < 30) return 'warning'
  return 'default'
}

function getMasteryColor(mastery: number): string {
  if (mastery < 20) return '#ee0a24'
  if (mastery < 30) return '#ff976a'
  return '#ffd21e'
}

async function showAiReport() {
  if (loadingAiReport.value) return
  
  if (!currentChild.value?.studentId) {
    showToast('请先添加孩子')
    return
  }
  
  loadingAiReport.value = true
  aiReportData.value = null
  
  try {
    const response = await generateAiReport({
      studentId: currentChild.value.studentId,
      range: timeRange.value
    })
    
    if (response.success && response.reportText) {
      aiReportData.value = response
      showToast('报告生成成功')
    } else {
      showToast(response.message || '生成报告失败，请稍后重试')
      aiReportData.value = response // 即使失败也保存，可能有关键指标
    }
  } catch (e: any) {
    console.error('生成AI报告失败', e)
    showToast(e?.message || '生成报告失败，请稍后重试')
  } finally {
    loadingAiReport.value = false
  }
}

async function handleRangeChange() {
  // 切换时间范围时，如果已有报告数据，自动重新生成报告
  if (aiReportData.value && currentChild.value?.studentId) {
    aiReportData.value = null
    // 自动触发报告生成
    await showAiReport()
  }
}

function formatPercent(value?: number): string {
  if (value === undefined || value === null) return '--'
  return `${Math.round(value * 1000) / 10}%`
}

function formatReportText(text: string): string {
  // 简单的Markdown转HTML处理
  // 将换行转换为<br>
  let html = text.replace(/\n/g, '<br>')
  // 将**粗体**转换为<strong>
  html = html.replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
  // 将标题（# ## ###）转换为对应标签
  html = html.replace(/^### (.*?)$/gm, '<h3>$1</h3>')
  html = html.replace(/^## (.*?)$/gm, '<h2>$1</h2>')
  html = html.replace(/^# (.*?)$/gm, '<h1>$1</h1>')
  return html
}

onMounted(() => {
  loadChildren().then(() => {
    if (currentChild.value?.studentId) {
      loadWeakKnowledge()
      loadSuggestions()
    }
  })
})

// 监听当前孩子变化
watch(currentChild, (newChild) => {
  if (newChild?.studentId) {
    loadWeakKnowledge()
    loadSuggestions()
  } else {
    weakKnowledgeList.value = []
    suggestions.value = []
  }
}, { immediate: false })
</script>

<style scoped>
.report {
  padding-bottom: 50px;
  min-height: 100vh;
  background: #f7f8fa;
}

.content {
  padding: 16px;
}

.ai-report-section {
  margin-bottom: 16px;
  display: flex;
  justify-content: center;
}

.ai-report-button {
  cursor: pointer;
  border: none;
  max-width: fit-content;
  display: flex;
  justify-content: center;
  align-items: center;
  border-radius: 0.5rem;
  font-size: 14px;
  padding: 0.75rem 2.5rem;
  background-color: rgb(88, 80, 255);
  transition: all 0.2s linear;
  color: rgb(242 242 242 / 1);
  font-weight: 600;
  gap: 0.5rem;
  width: 100%;
  max-width: 100%;
}

.ai-report-button:hover:not(:disabled) {
  background-color: #4d44ff;
}

.ai-report-button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.btn-svg {
  margin-right: 0.375rem;
  flex-shrink: 0;
}

.ai-report-loader-wrapper {
  position: relative;
  min-height: 200px;
  margin-bottom: 16px;
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
}

.loader {
  position: absolute;
  top: 0;
  bottom: 0;
  left: 0;
  right: 0;
}

.jimu-primary-loading:before,
.jimu-primary-loading:after {
  position: absolute;
  top: 0;
  content: '';
}

.jimu-primary-loading:before {
  left: -19.992px;
}

.jimu-primary-loading:after {
  left: 19.992px;
  -webkit-animation-delay: 0.32s !important;
  animation-delay: 0.32s !important;
}

.jimu-primary-loading:before,
.jimu-primary-loading:after,
.jimu-primary-loading {
  background: #076fe5;
  -webkit-animation: loading-keys-app-loading 0.8s infinite ease-in-out;
  animation: loading-keys-app-loading 0.8s infinite ease-in-out;
  width: 13.6px;
  height: 32px;
}

.jimu-primary-loading {
  text-indent: -9999em;
  margin: auto;
  position: absolute;
  right: calc(50% - 6.8px);
  top: calc(50% - 16px);
  -webkit-animation-delay: 0.16s !important;
  animation-delay: 0.16s !important;
}

@-webkit-keyframes loading-keys-app-loading {
  0%,
  80%,
  100% {
    opacity: 0.75;
    box-shadow: 0 0 #076fe5;
    height: 32px;
  }
  40% {
    opacity: 1;
    box-shadow: 0 -8px #076fe5;
    height: 40px;
  }
}

@keyframes loading-keys-app-loading {
  0%,
  80%,
  100% {
    opacity: 0.75;
    box-shadow: 0 0 #076fe5;
    height: 32px;
  }
  40% {
    opacity: 1;
    box-shadow: 0 -8px #076fe5;
    height: 40px;
  }
}

.section {
  margin-top: 12px;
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

.suggestion-card {
  padding: 12px 16px;
  background: #fff;
  border-radius: 8px;
  margin-bottom: 8px;
}

.suggestion-card:last-child {
  margin-bottom: 0;
}

.suggestion-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.weak-count {
  font-size: 12px;
  color: #ff976a;
}

.suggestion-content {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.suggestion-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #323233;
}

.suggestion-item .van-icon {
  color: #1989fa;
  font-size: 16px;
}

.suggestion-item strong {
  color: #1989fa;
  font-weight: 600;
}

.weak-item {
  padding: 12px 16px;
  background: #fff;
  border-radius: 8px;
  margin-bottom: 8px;
}

.weak-item:last-child {
  margin-bottom: 0;
}

.weak-item-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.weak-item-name {
  font-size: 15px;
  font-weight: 500;
  color: #323233;
  flex: 1;
}

.weak-item-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
  font-size: 12px;
  color: #969799;
}

.subject-tag {
  padding: 2px 8px;
  background: #f2f3f5;
  border-radius: 4px;
  color: #646566;
}

.practice-count {
  color: #969799;
}

.report-card {
  padding: 16px;
  background: #fff;
  border-radius: 8px;
  margin-top: 8px;
  margin-bottom: 12px;
}

.report-text {
  font-size: 14px;
  line-height: 1.8;
  color: #323233;
  word-wrap: break-word;
}

.report-text :deep(h1),
.report-text :deep(h2),
.report-text :deep(h3) {
  margin: 16px 0 8px;
  font-weight: 600;
  color: #323233;
}

.report-text :deep(h1) {
  font-size: 18px;
}

.report-text :deep(h2) {
  font-size: 16px;
}

.report-text :deep(h3) {
  font-size: 15px;
}

.report-text :deep(strong) {
  font-weight: 600;
  color: #1989fa;
}

.metrics-card {
  padding: 16px;
  background: #fff;
  border-radius: 8px;
  margin-top: 8px;
}

.metrics-title {
  font-size: 15px;
  font-weight: 600;
  color: #323233;
  margin-bottom: 12px;
}

.metrics-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  margin-bottom: 16px;
}

.metric-item {
  padding: 12px;
  background: #f7f8fa;
  border-radius: 8px;
  text-align: center;
}

.metric-label {
  font-size: 12px;
  color: #969799;
  margin-bottom: 4px;
}

.metric-value {
  font-size: 18px;
  font-weight: 600;
  color: #323233;
}

.weak-points-list {
  margin-top: 16px;
}

.weak-points-title {
  font-size: 14px;
  font-weight: 600;
  color: #323233;
  margin-bottom: 8px;
}
</style>

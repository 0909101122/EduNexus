<template>
  <div class="section-practice-page">
    <van-nav-bar
      :title="sectionName || '章节练习'"
      left-arrow
      @click-left="router.back()"
    />

    <div class="progress-bar">
      <div class="stats">
        <span>{{ currentIndex + 1 }}/{{ total }}</span>
        <span v-if="currentQuestion?.difficultyLevel">难度: {{ currentQuestion?.difficultyLevel }}/5</span>
        <span v-if="currentQuestion?.estimatedDuration">预估用时: {{ currentQuestion?.estimatedDuration }}s</span>
      </div>
      <van-progress :percentage="progressPercent" :height="4" color="#005fb8" />
    </div>

    <div class="question-area">
      <div v-if="loading" class="loading">
        <van-loading />
        <p>加载题目中...</p>
      </div>

      <div v-else-if="currentQuestion" class="question-content">
        <QuestionRenderer
          :question="currentQuestion"
          :session-id="sectionId"
          :student-id="studentId"
          :grade="grade"
          :subject="subject"
          @next-question="handleNext"
        />
      </div>

      <div v-else class="finished">
        <van-empty description="本节练习完成" />
        <van-button type="primary" block @click="router.back()">返回章节选择</van-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import QuestionRenderer from '@/components/QuestionRenderer.vue'
import { fetchSectionQuestions, type SectionQuestion } from '@/api/chapter'
import { useUserStore } from '@/store'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const sectionId = (route.query.sectionId as string) || ''
const sectionName = (route.query.sectionName as string) || ''
const subject = (route.query.subject as string) || 'math'
const grade = (route.query.grade as string) || userStore.userInfo?.grade || ''
const studentId = userStore.userInfo?.id || ''

const loading = ref(false)
const questions = ref<SectionQuestion[]>([])
const currentIndex = ref(0)

const currentQuestion = computed(() => questions.value[currentIndex.value] || null)
const total = computed(() => questions.value.length)
const progressPercent = computed(() => (total.value ? Math.round(((currentIndex.value + 1) / total.value) * 100) : 0))

const loadQuestions = async () => {
  if (!sectionId) {
    showToast('缺少 sectionId')
    router.back()
    return
  }
  try {
    loading.value = true
    const resp = await fetchSectionQuestions(sectionId)
    if (!resp || resp.totalQuestions === 0 || !resp.questions?.length) {
      showToast('该节暂时没有可练习的题目')
      router.back()
      return
    }
    questions.value = resp.questions
    currentIndex.value = 0
  } catch (error: any) {
    console.error('加载节题目失败', error)
    showToast(error?.message || '加载题目失败')
    router.back()
  } finally {
    loading.value = false
  }
}

const handleNext = () => {
  if (currentIndex.value < questions.value.length - 1) {
    currentIndex.value += 1
  } else {
    // 完成
    questions.value = []
  }
}

onMounted(() => {
  loadQuestions()
})
</script>

<style scoped lang="scss">
.section-practice-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #f5f5f5;

  .progress-bar {
    padding: 12px 16px;
    background: #fff;
    border-bottom: 1px solid #e0e0e0;

    .stats {
      display: flex;
      justify-content: space-between;
      font-size: 12px;
      color: #666;
      margin-bottom: 8px;

      span {
        flex: 1;
      }
    }
  }

  .question-area {
    flex: 1;
    overflow-y: auto;
    background: #fff;
    padding: 16px;

    .loading {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 12px;
      margin-top: 40px;
      color: #666;
    }

    .question-content {
      display: flex;
      flex-direction: column;
      gap: 16px;

      .actions {
        display: flex;
        gap: 8px;
        justify-content: flex-end;
      }
    }

    .finished {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 16px;
      margin-top: 40px;
    }
  }
}
</style>


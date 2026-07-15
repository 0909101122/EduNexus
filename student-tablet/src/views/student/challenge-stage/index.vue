<template>
  <div class="challenge-stage-page">
    <van-nav-bar
      :title="stageTitle || '闯关答题'"
      left-arrow
      fixed
      placeholder
      @click-left="handleBack"
    />

    <div v-if="loading" class="loading-wrapper">
      <van-loading type="spinner" size="24px">加载题目中...</van-loading>
    </div>

    <div v-else-if="questions.length === 0" class="empty-wrapper">
      <van-empty description="暂无题目" />
    </div>

    <div v-else class="exam-section" ref="examScrollRef">
      <div class="exam-scroll">
        <div class="exam-header sticky">
          <div class="stage-info">
            <span class="stage-title">{{ stageTitle }}</span>
            <span class="stage-type" :class="stageTypeClass">{{ stageTypeLabel }}</span>
          </div>
          <div class="progress">
            <span>已答 {{ answeredCount }}/{{ questions.length }}</span>
            <span>第 {{ currentQuestionIndex + 1 }} 题</span>
          </div>
          <van-button size="small" type="primary" plain @click="handleBack" class="back-btn">返回</van-button>
        </div>

        <div v-if="currentQuestion" class="question-wrapper">
          <SimulationQuestionCard
            v-model="currentAnswer"
            :question="currentQuestion"
          />
          <div v-if="currentJudgeMessage" class="judge-banner" :class="correctness[currentQuestion.questionId] ? 'ok' : 'fail'">
            {{ currentJudgeMessage }}
            <template v-if="currentQuestion.answerAnalysis">
              <br />
              解析：{{ currentQuestion.answerAnalysis }}
            </template>
          </div>
        </div>

        <div class="exam-actions">
          <van-button type="default" :disabled="currentQuestionIndex === 0" @click="goPrev">
            上一题
          </van-button>
          <van-button type="primary" @click="goNext">
            {{ currentQuestionIndex === questions.length - 1 ? '保存当前' : '保存并下一题' }}
          </van-button>
        </div>

        <div class="question-grid">
          <div
            v-for="(question, idx) in questions"
            :key="question.questionId"
            :class="[
              'grid-item',
              { active: idx === currentQuestionIndex, answered: isAnswered(question.questionId) },
              { correct: correctness[question.questionId] === true, wrong: correctness[question.questionId] === false }
            ]"
            @click="jumpTo(idx); scrollToTop()"
          >
            {{ idx + 1 }}
          </div>
        </div>

        <div class="submit-bar">
          <van-button
            type="danger"
            block
            size="large"
            :loading="submitting"
            @click="confirmSubmit"
          >
            提交关卡
          </van-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import SimulationQuestionCard from '@/components/SimulationQuestionCard.vue'
import { type SimulationQuestion } from '@/api/simulation'
import { submitChallengeStage } from '@/api/challenge'
import { useUserStore } from '@/store'

interface LocalAnswerState {
  answer: string
  answerDuration: number
}

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const loading = ref(false)
const submitting = ref(false)
const examScrollRef = ref<HTMLElement | null>(null)
const correctness = reactive<Record<string, boolean | null>>({})
const judged = reactive<Record<string, boolean>>({})
const currentJudgeMessage = computed(() => {
  const q = currentQuestion.value
  if (!q) return ''
  const status = correctness[q.questionId]
  if (status === true) return '回答正确'
  if (status === false) return '回答错误'
  return ''
})

const stageId = ref('')
const stageTitle = ref('')
const stageType = ref<'NORMAL' | 'ELITE' | 'BOSS'>('NORMAL')
const studentId = ref('')
const questions = ref<SimulationQuestion[]>([])
const answers = reactive<Record<string, LocalAnswerState>>({})
const currentQuestionIndex = ref(0)
const questionStartTimestamp = ref<number>(0)

const currentQuestion = computed(() => questions.value[currentQuestionIndex.value] || null)

const currentAnswer = computed({
  get: () => currentQuestion.value ? ensureAnswer(currentQuestion.value.questionId).answer : '',
  set: value => {
    if (!currentQuestion.value) return
    ensureAnswer(currentQuestion.value.questionId).answer = value
    // 即时判题
    judgeCurrentQuestion()
  }
})

const answeredCount = computed(() =>
  questions.value.filter(q => !!answers[q.questionId]?.answer).length
)

const stageTypeLabel = computed(() => {
  if (stageType.value === 'BOSS') return 'Boss 关卡'
  if (stageType.value === 'ELITE') return '精英关'
  return '普通关'
})

const stageTypeClass = computed(() => {
  if (stageType.value === 'BOSS') return 'boss'
  if (stageType.value === 'ELITE') return 'elite'
  return 'normal'
})

onMounted(async () => {
  await loadChallengeQuestions()
})

onBeforeUnmount(() => {
  // 清理
})

async function loadChallengeQuestions() {
  try {
    loading.value = true
    
    // 从路由参数获取 stageId
    const routeStageId = route.query.stageId as string | undefined
    if (!routeStageId) {
      showToast('关卡ID不存在')
      router.push('/student/challenge-map')
      return
    }
    stageId.value = routeStageId
    
    // 从 sessionStorage 读取题目数据
    const stored = sessionStorage.getItem('challenge-stage-data')
    if (!stored) {
      showToast('未找到关卡数据，请重新开始挑战')
      router.push('/student/challenge-map')
      return
    }
    
    const challengeData = JSON.parse(stored)
    stageTitle.value = challengeData.stageTitle || '闯关答题'
    stageType.value = challengeData.stageType || 'NORMAL'
    questions.value = challengeData.questions || []
    
    if (questions.value.length === 0) {
      showToast('该关卡暂无题目')
      router.push('/student/challenge-map')
      return
    }
    
    // 初始化学生ID
    const routeStudentId = route.query.studentId as string | undefined
    if (userStore.userInfo?.id) {
      studentId.value = userStore.userInfo.id
    } else if (routeStudentId) {
      studentId.value = routeStudentId
    } else {
      showToast('请先登录')
      router.push('/login')
      return
    }
    
    // 初始化答题状态
    Object.keys(answers).forEach(key => delete answers[key])
    currentQuestionIndex.value = 0
    questionStartTimestamp.value = Date.now()
  } catch (error: any) {
    console.error('loadChallengeQuestions error', error)
    showToast(error?.message || '加载关卡题目失败')
    router.push('/student/challenge-map')
  } finally {
    loading.value = false
  }
}

function ensureAnswer(questionId: string): LocalAnswerState {
  if (!answers[questionId]) {
    answers[questionId] = {
      answer: '',
      answerDuration: 0
    }
  }
  return answers[questionId]
}

function markQuestionDuration() {
  if (!currentQuestion.value || !questionStartTimestamp.value) {
    return
  }
  const elapsed = Math.max(
    1,
    Math.round((Date.now() - questionStartTimestamp.value) / 1000)
  )
  ensureAnswer(currentQuestion.value.questionId).answerDuration += elapsed
  questionStartTimestamp.value = Date.now()
}

function goPrev() {
  if (currentQuestionIndex.value === 0) return
  markQuestionDuration()
  currentQuestionIndex.value -= 1
}

function goNext() {
  judgeCurrentQuestion()
  if (currentQuestionIndex.value >= questions.value.length - 1) {
    markQuestionDuration()
    showToast('已是最后一题，别忘了提交关卡')
    return
  }
  markQuestionDuration()
  currentQuestionIndex.value += 1
}

function jumpTo(index: number) {
  if (index === currentQuestionIndex.value) return
  judgeCurrentQuestion()
  markQuestionDuration()
  currentQuestionIndex.value = index
}

function isAnswered(questionId: string) {
  return !!answers[questionId]?.answer
}

function judgeCurrentQuestion() {
  if (!currentQuestion.value) return
  const q = currentQuestion.value
  const ans = answers[q.questionId]?.answer || ''
  if (!('correctAnswer' in q) || !q.correctAnswer) return
  const options = parseOptions(q)
  const isChoice = (q.questionType || '').includes('选') || (q.questionType || '').toUpperCase().includes('CHOICE')
  const normalize = (value: string) =>
    (value || '')
      .replace(/<[^>]*>/g, '') // 去掉 HTML
      .replace(/\s+/g, '') // 去空白
      .replace(/，/g, ',') // 逗号统一
      .toUpperCase()
      .trim()

  const mapToken = (token: string) => {
    const norm = normalize(token)
    if (!isChoice || options.length === 0) return norm
    // 支持 A/B/C/D 或 1/2/3/4 索引映射到选项内容
    const indexFromLetter = norm.length === 1 && norm >= 'A' && norm <= 'Z' ? norm.charCodeAt(0) - 'A'.charCodeAt(0) : -1
    const indexFromDigit = /^[0-9]+$/.test(norm) ? parseInt(norm, 10) - 1 : -1
    const idx = indexFromLetter >= 0 ? indexFromLetter : indexFromDigit
    if (idx >= 0 && idx < options.length) {
      return normalize(options[idx])
    }
    return norm
  }

  const normalizedAnsTokens = normalize(ans || '')
    .split(',')
    .filter(Boolean)
    .map(t => mapToken(t))

  const correctTokens = String(q.correctAnswer || '')
    .split(/[,;|]/)
    .map((i: string) => mapToken(i))
    .filter((c: string) => c.length > 0)

  const ok =
    normalizedAnsTokens.length > 0 &&
    normalizedAnsTokens.length === correctTokens.length &&
    normalizedAnsTokens.every(t => correctTokens.includes(t))
  if (normalizedAnsTokens.length > 0) {
    correctness[q.questionId] = ok
    judged[q.questionId] = true
    showToast(ok ? '回答正确' : '回答错误')
  }
}

function parseOptions(question: SimulationQuestion) {
  if (!question.options) return []
  try {
    const parsed = JSON.parse(question.options)
    if (Array.isArray(parsed)) {
      return parsed.map(item => (typeof item === 'string' ? item : JSON.stringify(item)))
    }
  } catch {
    // ignore
  }
  return question.options.split('|').map(item => item.trim())
}

async function confirmSubmit() {
  try {
    await showConfirmDialog({
      title: '提交确认',
      message: '提交后无法继续作答，是否确认提交？',
      confirmButtonText: '确认提交',
      cancelButtonText: '继续作答'
    })
    await submitStage()
  } catch {
    // 用户取消
  }
}

async function submitStage() {
  if (!stageId.value) {
    showToast('关卡ID不存在')
    return
  }
  
  submitting.value = true
  markQuestionDuration()
  
  try {
    // 计算用时
    const timeCostSec = questions.value.reduce((total, q) => {
      return total + (answers[q.questionId]?.answerDuration || 0)
    }, 0)
    
    // 构建答案列表
    const answerList = questions.value.map(question => ({
      questionId: question.questionId,
      answer: answers[question.questionId]?.answer || '',
      answerDuration: answers[question.questionId]?.answerDuration || 0
    }))
    
    // 直接调用闯关提交接口，后端会自动判题并计算得分
    await submitChallengeStage(stageId.value, {
      studentId: studentId.value,
      answers: answerList,
      timeCostSec: timeCostSec,
      mode: stageType.value === 'ELITE' ? 'ELITE' : 'NORMAL'
    })
    
    // 清除 sessionStorage
    sessionStorage.removeItem('challenge-stage-data')
    
    // 显示结果并返回闯关地图
    showToast('恭喜通关！奖励已到账！')
    setTimeout(() => {
      // 使用 replace 避免在历史栈中保留答题页面，防止后退时在地图和答题之间来回跳转
      router.replace('/student/challenge-map')
    }, 1500)
  } catch (error: any) {
    console.error('submitStage error', error)
    showToast(error?.message || '提交关卡失败')
  } finally {
    submitting.value = false
  }
}

function handleBack() {
  router.push('/student/challenge-map')
}

function scrollToTop() {
  if (examScrollRef.value) {
    examScrollRef.value.scrollTop = 0
  }
}
</script>

<style scoped lang="scss">
.challenge-stage-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f7f8fa;
  overflow: hidden;
}

.loading-wrapper,
.empty-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  flex: 1;
}

.exam-section {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding-top: 8px;
}

.exam-scroll {
  flex: 1;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding-bottom: 24px;
}

.exam-header {
  background: #fff;
  padding: 12px 16px;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  border-bottom: 1px solid #ebedf0;

  .stage-info {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 4px;

    .stage-title {
      font-size: 16px;
      font-weight: 600;
      color: #323233;
    }

    .stage-type {
      font-size: 12px;
      padding: 2px 8px;
      border-radius: 4px;
      display: inline-block;
      width: fit-content;

      &.boss {
        background: #ff6b6b;
        color: #fff;
      }

      &.elite {
        background: #ffa500;
        color: #fff;
      }

      &.normal {
        background: #95a5a6;
        color: #fff;
      }
    }
  }

  .progress {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: 4px;
    font-size: 12px;
    color: #969799;
  }

  .back-btn {
    margin-left: auto;
  }
}

.question-wrapper {
  background: #fff;
  margin: 8px 16px;
  padding: 16px;
  border-radius: 8px;
}

.judge-banner {
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 6px;
  font-size: 14px;
  line-height: 1.5;

  &.ok {
    background: #ecfdf3;
    color: #166534;
    border: 1px solid #bbf7d0;
  }

  &.fail {
    background: #fef2f2;
    color: #b91c1c;
    border: 1px solid #fecdd3;
  }
}

.exam-actions {
  display: flex;
  gap: 12px;
  padding: 16px;
  background: #fff;
  margin: 8px 16px;
  border-radius: 8px;
}

.question-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 8px;
  padding: 16px;
  background: #fff;
  margin: 8px 16px;
  border-radius: 8px;
}

.grid-item {
  aspect-ratio: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f7f8fa;
  border: 1px solid #ebedf0;
  border-radius: 4px;
  font-size: 14px;
  color: #323233;
  cursor: pointer;
  transition: all 0.2s;

  &.active {
    background: #1989fa;
    color: #fff;
    border-color: #1989fa;
  }

  &.answered {
    background: #07c160;
    color: #fff;
    border-color: #07c160;
  }

  &.correct {
    background: #16a34a;
    color: #fff;
    border-color: #16a34a;
  }

  &.wrong {
    background: #ef4444;
    color: #fff;
    border-color: #ef4444;
  }
}

.submit-bar {
  padding: 16px;
  background: #fff;
  margin-top: 8px;
}
</style>


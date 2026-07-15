<template>
  <div class="simulation-page">
    <van-nav-bar
      title="全真模拟模式"
      left-arrow
      fixed
      placeholder
      @click-left="handleBack"
    />

    <div v-if="viewState === 'setup'" class="setup-section">
      <van-cell-group inset>
        <van-cell title="学科" :value="subjectDisplay" />
        <van-cell title="年级" :value="studentGrade" />
        <van-cell title="学期" :value="studentSemesterLabel" />
        <van-cell title="教材版本" :value="textbookEditionLabel" />
        <van-cell title="考试模式">
          <template #value>
            <van-radio-group v-model="selectedMode" direction="horizontal">
              <van-radio name="midterm-simulation">期中模拟</van-radio>
              <van-radio name="final-simulation">期末模拟</van-radio>
            </van-radio-group>
          </template>
        </van-cell>
        <van-cell title="题量" value="20 题 · 难度 2~5 (4:3:2:1)" />
        <van-cell title="限时时长" value="60 分钟（支持后台配置）" />
      </van-cell-group>

      <div class="setup-actions">
        <van-button
          type="primary"
          block
          size="large"
          :loading="loading"
          @click="startSimulation"
        >
          开始模拟考试
        </van-button>
        <van-button
          v-if="canResume"
          block
          plain
          size="large"
          :loading="resumeLoading"
          @click="resumeLastSession"
        >
          继续上次考试
        </van-button>
      </div>
    </div>

    <div v-else-if="viewState === 'exam'" class="exam-section" ref="examScrollRef">
      <div class="exam-scroll">
        <div class="exam-header sticky">
          <div class="timer">
            <span>剩余时间</span>
            <strong :class="{ danger: remainingSeconds <= 300 }">{{ formatTime(remainingSeconds) }}</strong>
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
            :class="['grid-item', { active: idx === currentQuestionIndex, answered: isAnswered(question.questionId) }]"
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
            提交试卷
          </van-button>
        </div>
      </div>
    </div>

    <div v-else class="result-section">
      <div class="score-panel">
        <div class="score">{{ submitResult?.totalScore ?? 0 }}</div>
        <div class="score-label">本次得分</div>
        <div class="score-extra">
          <span>答对 {{ submitResult?.correctCount ?? 0 }}/{{ submitResult?.totalQuestions ?? 0 }}</span>
          <span>用时 {{ formatDuration(submitResult?.durationSeconds || 0) }}</span>
        </div>
      </div>

      <van-cell-group inset>
        <van-cell title="模式" :value="modeLabel" />
        <van-cell title="提交时间" :value="completedAtLabel" />
      </van-cell-group>

      <div class="accuracy-card" v-if="accuracyList.length">
        <h3>难度段正确率</h3>
        <div class="accuracy-list">
          <div v-for="item in accuracyList" :key="item.level" class="accuracy-item">
            <span>难度 {{ item.level }}</span>
            <strong>{{ (item.value * 100).toFixed(0) }}%</strong>
          </div>
        </div>
      </div>

      <div class="weak-point-card" v-if="weakPoints.length">
        <h3>薄弱知识点 TOP{{ weakPoints.length }}</h3>
        <div v-for="item in weakPoints" :key="item.knowledgePoint" class="weak-point-item">
          <div class="title">{{ item.knowledgePoint }}</div>
          <div class="desc">
            <span>正确率 {{ (item.accuracy * 100).toFixed(0) }}%</span>
            <span>共 {{ item.totalCount }} 题</span>
          </div>
          <div class="bar">
            <div class="bar-inner" :style="{ width: `${item.accuracy * 100}%` }"></div>
          </div>
        </div>
      </div>

      <div class="result-actions">
        <van-button type="primary" block size="large" @click="restart">
          再次模拟（{{ modeLabel }}）
        </van-button>
        <van-button block plain size="large" @click="handleBack">
          返回学生首页
        </van-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Dialog, showConfirmDialog, showToast } from 'vant'
import SimulationQuestionCard from '@/components/SimulationQuestionCard.vue'
import {
  generateSimulationPaper,
  getSimulationStatus,
  submitSimulation,
  getSimulationWeakPoints,
  type SimulationMode,
  type SimulationQuestion,
  type SimulationSubmitResponse,
  type SimulationWeakPoint
} from '@/api/simulation'
import { useUserStore } from '@/store'

type ViewState = 'setup' | 'exam' | 'result'

interface LocalAnswerState {
  answer: string
  answerDuration: number
}

const examScrollRef = ref<HTMLElement | null>(null)
const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const viewState = ref<ViewState>('setup')
const loading = ref(false)
const resumeLoading = ref(false)
const submitting = ref(false)
const selectedMode = ref<SimulationMode>('midterm-simulation')
const studentId = ref('')
const studentGrade = ref('三年级')
const studentSubject = ref<'math' | 'chinese' | 'english'>('math')
const studentSemester = ref<'上册' | '下册'>('上册')
const textbookEdition = ref('人教版')
const sessionId = ref('')
const questions = ref<SimulationQuestion[]>([])
const answers = reactive<Record<string, LocalAnswerState>>({})
const currentQuestionIndex = ref(0)
const questionStartTimestamp = ref<number>(0)
const remainingSeconds = ref(3600)
const countdownTimer = ref<number>()
const submitResult = ref<SimulationSubmitResponse | null>(null)
const weakPoints = ref<SimulationWeakPoint[]>([])
const completedAtLabel = ref('')

const SUBJECT_MAP: Record<string, string> = {
  math: '数学',
  chinese: '语文',
  english: '英语'
}
const SEMESTER_OPTIONS: Array<'上册' | '下册'> = ['上册', '下册']
const DEFAULT_EDITION = '人教版'

const STORAGE_KEY = computed(
  () => `simulation-active-session:${studentId.value || 'unknown'}:${studentSubject.value}`
)

const subjectDisplay = computed(() => SUBJECT_MAP[studentSubject.value] || '数学')
const studentSemesterLabel = computed(() => studentSemester.value || '上册')
const textbookEditionLabel = computed(() => textbookEdition.value || DEFAULT_EDITION)

const currentQuestion = computed(() => questions.value[currentQuestionIndex.value] || null)

const currentAnswer = computed({
  get: () => currentQuestion.value ? ensureAnswer(currentQuestion.value.questionId).answer : '',
  set: value => {
    if (!currentQuestion.value) return
    ensureAnswer(currentQuestion.value.questionId).answer = value
  }
})

const answeredCount = computed(() =>
  questions.value.filter(q => !!answers[q.questionId]?.answer).length
)

const canResume = computed(() => !!localStorage.getItem(STORAGE_KEY.value))

const modeLabel = computed(() =>
  selectedMode.value === 'midterm-simulation' ? '期中模拟' : '期末模拟'
)

const accuracyList = computed(() => {
  if (!submitResult.value?.accuracyByDifficulty) {
    return []
  }
  return Object.entries(submitResult.value.accuracyByDifficulty)
    .map(([level, value]) => ({ level, value }))
    .sort((a, b) => Number(a.level) - Number(b.level))
})

onMounted(async () => {
  initStudentContext()
  await tryResumeAutomatically()
})

onBeforeUnmount(() => {
  stopCountdown()
})

function initStudentContext() {
  const routeStudentId = route.query.studentId as string | undefined
  const storedId = localStorage.getItem('studentId')
  if (userStore.userInfo?.id) {
    studentId.value = userStore.userInfo.id
  } else if (routeStudentId) {
    studentId.value = routeStudentId
    localStorage.setItem('studentId', routeStudentId)
  } else if (storedId) {
    studentId.value = storedId
  } else {
    studentId.value = `student-${Date.now()}`
    localStorage.setItem('studentId', studentId.value)
  }

  studentGrade.value =
    (route.query.grade as string) ||
    userStore.userInfo?.grade ||
    '三年级'

  const subjectParam = (route.query.subject as string) || userStore.userInfo?.subjectCode || 'math'
  if (['math', 'chinese', 'english'].includes(subjectParam)) {
    studentSubject.value = subjectParam as 'math' | 'chinese' | 'english'
  } else {
    studentSubject.value = 'math'
  }

  const routeSemester = route.query.semester as string | undefined
  const storedSemester = localStorage.getItem('studentSemester') as ('上册' | '下册') | null
  const userSemester = userStore.userInfo?.semester
  const normalizedSemester =
    (routeSemester && SEMESTER_OPTIONS.includes(routeSemester as '上册' | '下册'))
      ? (routeSemester as '上册' | '下册')
      : (userSemester && SEMESTER_OPTIONS.includes(userSemester as '上册' | '下册'))
          ? (userSemester as '上册' | '下册')
          : storedSemester || '上册'
  studentSemester.value = normalizedSemester
  localStorage.setItem('studentSemester', studentSemester.value)

  const routeEdition = route.query.edition as string | undefined
  const storedEdition = localStorage.getItem('studentTextbook')
  const userEdition = userStore.userInfo?.textbook
  textbookEdition.value = routeEdition || userEdition || storedEdition || DEFAULT_EDITION
  localStorage.setItem('studentTextbook', textbookEdition.value)
}

async function tryResumeAutomatically() {
  if (!canResume.value) {
    return
  }
  try {
    await Dialog.confirm({
      message: '检测到上次模拟考试尚未完成，是否继续？',
      confirmButtonText: '继续考试',
      cancelButtonText: '放弃'
    })
    resumeLoading.value = true
    const stored = localStorage.getItem(STORAGE_KEY.value)
    if (stored) {
      const parsed = JSON.parse(stored)
      await resumeSession(parsed.sessionId)
    }
  } catch {
    localStorage.removeItem(STORAGE_KEY.value)
  } finally {
    resumeLoading.value = false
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

function startCountdown(seconds?: number) {
  stopCountdown()
  if (typeof seconds === 'number') {
    remainingSeconds.value = seconds
  }
  countdownTimer.value = window.setInterval(() => {
    if (remainingSeconds.value <= 0) {
      stopCountdown()
      handleTimeout()
      return
    }
    remainingSeconds.value -= 1
  }, 1000)
}

function stopCountdown() {
  if (countdownTimer.value) {
    clearInterval(countdownTimer.value)
    countdownTimer.value = undefined
  }
}

function storeActiveSession() {
  if (!sessionId.value) return
  localStorage.setItem(
    STORAGE_KEY.value,
    JSON.stringify({
      sessionId: sessionId.value,
      mode: selectedMode.value,
      subject: studentSubject.value
    })
  )
}

async function startSimulation() {
  loading.value = true
  try {
    const response = await generateSimulationPaper({
      studentId: studentId.value,
      grade: studentGrade.value,
      subject: studentSubject.value,
      semester: studentSemester.value,
      edition: textbookEdition.value,
      mode: selectedMode.value
    })
    sessionId.value = response.sessionId
    questions.value = response.questions || []
    remainingSeconds.value = response.limitDurationSeconds || 3600
    Object.keys(answers).forEach(key => delete answers[key])
    currentQuestionIndex.value = 0
    questionStartTimestamp.value = Date.now()
    viewState.value = 'exam'
    startCountdown(remainingSeconds.value)
    storeActiveSession()
    completedAtLabel.value = ''
  } catch (error: any) {
    console.error('startSimulation error', error)
    showToast(error?.message || '生成试卷失败')
  } finally {
    loading.value = false
  }
}

async function resumeLastSession() {
  const stored = localStorage.getItem(STORAGE_KEY.value)
  if (!stored) {
    showToast('未找到正在进行的模拟考试')
    return
  }
  try {
    resumeLoading.value = true
    const parsed = JSON.parse(stored)
    await resumeSession(parsed.sessionId)
  } catch (error: any) {
    console.error('resume error', error)
    showToast(error?.message || '恢复考试失败')
    localStorage.removeItem(STORAGE_KEY.value)
  } finally {
    resumeLoading.value = false
  }
}

async function resumeSession(id: string) {
  const status = await getSimulationStatus(id)
  if (status.completed) {
    showToast('上次考试已结束，请重新开始')
    localStorage.removeItem(STORAGE_KEY.value)
    return
  }
  sessionId.value = status.sessionId
  questions.value = status.questions || []
  currentQuestionIndex.value = Math.min(
    status.answeredCount || 0,
    Math.max(status.totalQuestions - 1, 0)
  )
  remainingSeconds.value = status.remainingSeconds || 0
  Object.keys(answers).forEach(key => delete answers[key])
  ;(status.answers || []).forEach(item => {
    answers[item.questionId] = {
      answer: item.selectedAnswer || '',
      answerDuration: item.answerDuration || 0
    }
  })
  viewState.value = 'exam'
  questionStartTimestamp.value = Date.now()
  startCountdown(remainingSeconds.value)
  storeActiveSession()
}

function goPrev() {
  if (currentQuestionIndex.value === 0) return
  markQuestionDuration()
  currentQuestionIndex.value -= 1
}

function goNext() {
  if (currentQuestionIndex.value >= questions.value.length - 1) {
    markQuestionDuration()
    showToast('已是最后一题，别忘了提交试卷')
    return
  }
  markQuestionDuration()
  currentQuestionIndex.value += 1
}

function jumpTo(index: number) {
  if (index === currentQuestionIndex.value) return
  markQuestionDuration()
  currentQuestionIndex.value = index
}

function isAnswered(questionId: string) {
  return !!answers[questionId]?.answer
}

async function confirmSubmit() {
  try {
    await showConfirmDialog({
      title: '提交确认',
      message: '提交后无法继续作答，是否确认交卷？',
      confirmButtonText: '确认提交',
      cancelButtonText: '继续作答'
    })
    await submitExam()
  } catch {
    // 用户取消
  }
}

async function submitExam() {
  if (!sessionId.value) {
    showToast('尚未生成试卷')
    return
  }
  submitting.value = true
  markQuestionDuration()
  try {
    // 使用模拟考试提交逻辑
    const payload = {
      sessionId: sessionId.value,
      studentId: studentId.value,
      remainingSeconds: remainingSeconds.value,
      answers: questions.value.map(question => ({
        questionId: question.questionId,
        answer: answers[question.questionId]?.answer || '',
        answerDuration: answers[question.questionId]?.answerDuration || 0
      }))
    }
    const result = await submitSimulation(payload)
    submitResult.value = result
    completedAtLabel.value = new Date().toLocaleString()
    viewState.value = 'result'
    stopCountdown()
    localStorage.removeItem(STORAGE_KEY.value)
    await loadWeakPoints()
  } catch (error: any) {
    console.error('submitExam error', error)
    showToast(error?.message || '提交失败，请重试')
  } finally {
    submitting.value = false
  }
}


async function loadWeakPoints() {
  try {
    weakPoints.value = await getSimulationWeakPoints({
      studentId: studentId.value,
      subject: studentSubject.value,
      mode: selectedMode.value,
      limit: 3
    })
  } catch (error) {
    console.warn('loadWeakPoints error', error)
    weakPoints.value = []
  }
}

function handleTimeout() {
  showToast('已超时，正在自动交卷')
  submitExam()
}

function restart() {
  submitResult.value = null
  weakPoints.value = []
  viewState.value = 'setup'
}

function handleBack() {
  stopCountdown()
  viewState.value = 'setup'
  router.push('/student/home')
}

function scrollToTop() {
  if (examScrollRef.value) {
    examScrollRef.value.scrollTop = 0
  }
}

function formatTime(seconds: number) {
  const mins = Math.floor(seconds / 60)
  const secs = seconds % 60
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`
}

function formatDuration(seconds: number) {
  const mins = Math.floor(seconds / 60)
  const secs = seconds % 60
  if (mins === 0) return `${secs} 秒`
  return `${mins} 分 ${secs} 秒`
}
</script>

<style scoped lang="scss">
.simulation-page {
  min-height: 100vh;
  background: #f7f8fa;
  padding-bottom: 24px;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
}

.setup-section {
  padding: 16px;

  .setup-actions {
    margin-top: 24px;
    display: flex;
    flex-direction: column;
    gap: 12px;
  }
}

.exam-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px;
  height: calc(100vh - 50px);
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;

  .exam-scroll {
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding-bottom: 16px;
  }

  .exam-header {
    display: flex;
    justify-content: space-between;
    background: #fff;
    padding: 12px;
    border-radius: 12px;

    .timer {
      display: flex;
      flex-direction: column;
      font-size: 13px;
      color: #666;

      strong {
        font-size: 20px;
        color: #111;
      }

      .danger {
        color: #d93026;
      }
    }

    .progress {
      display: flex;
      flex-direction: column;
      text-align: right;
      font-size: 13px;
      color: #666;
    }
  }

  .question-wrapper {
    background: #fff;
    border-radius: 12px;
    padding: 8px 12px 16px;
  }

  .exam-actions {
    display: flex;
    gap: 12px;
  }

  .question-grid {
    display: grid;
    grid-template-columns: repeat(5, 1fr);
    gap: 8px;

    .grid-item {
      background: #fff;
      border-radius: 8px;
      padding: 12px 0;
      text-align: center;
      border: 1px solid #fff;
      font-size: 14px;
      cursor: pointer;

      &.active {
        border-color: #409eff;
      }

      &.answered {
        background: #e0f2fe;
      }
    }
  }

  .submit-bar {
    margin-top: 12px;
  }
}

.result-section {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  height: calc(100vh - 50px);
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;

  .score-panel {
    background: linear-gradient(135deg, #2563eb, #1d4ed8);
    border-radius: 16px;
    padding: 24px;
    color: #fff;
    text-align: center;

    .score {
      font-size: 48px;
      font-weight: 600;
    }

    .score-label {
      margin-top: 8px;
      font-size: 14px;
      opacity: 0.9;
    }

    .score-extra {
      margin-top: 12px;
      font-size: 13px;
      display: flex;
      justify-content: space-around;
    }
  }

  .accuracy-card,
  .weak-point-card {
    background: #fff;
    border-radius: 12px;
    padding: 16px;

    h3 {
      margin: 0 0 12px;
      font-size: 16px;
    }
  }

  .accuracy-list {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;

    .accuracy-item {
      flex: 1 1 45%;
      background: #f5f5f5;
      border-radius: 8px;
      padding: 12px;
      display: flex;
      justify-content: space-between;
      align-items: center;
    }
  }

  .weak-point-item {
    display: flex;
    flex-direction: column;
    gap: 6px;
    padding: 12px 0;
    border-bottom: 1px solid #f5f5f5;

    &:last-child {
      border-bottom: none;
    }

    .title {
      font-weight: 500;
    }

    .desc {
      font-size: 12px;
      color: #888;
      display: flex;
      gap: 12px;
    }

    .bar {
      background: #f0f0f0;
      border-radius: 999px;
      height: 6px;
      overflow: hidden;

      .bar-inner {
        height: 100%;
        background: #2563eb;
      }
    }
  }

  .result-actions {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }
}
</style>



<template>
  <div class="daily-practice-practice">
    <van-nav-bar title="每日一练作答" left-arrow @click-left="router.back()" />

    <div class="content">
      <van-skeleton v-if="loading" title :row="6" />

      <van-empty v-else-if="!task || task.questions.length === 0" description="今日任务暂无题目" />

      <template v-else>
        <div class="quiz-header header-default">每日一练 {{ currentIndex + 1 }}/{{ task.questions.length || 0 }}</div>

        <div class="header">
          <div class="header__left">
            <div class="header__title">{{ task.taskDate }}</div>
            <div class="header__sub">进度：{{ currentIndex + 1 }}/{{ task.questions.length }}</div>
          </div>
          <van-tag type="primary">每日一练</van-tag>
        </div>

        <div class="progress-track" aria-hidden="true">
          <div class="progress-bar" :style="{ width: progressPercent + '%' }"></div>
        </div>

        <div v-if="currentQuestion" class="question-card">
          <div class="question-card__meta">
            <van-tag type="success">难度 {{ currentQuestion.difficultyLevel ?? '-' }}</van-tag>
            <van-tag plain type="primary">{{ displayQuestionType(currentQuestion.questionType) }}</van-tag>
          </div>

          <VditorViewer :content="currentQuestion.questionContent || ''" />

          <!-- 选择题：保持 A/B/C/D 选择交互（按前端选择值判题） -->
          <div v-if="isChoiceType(currentQuestion.questionType)" class="options">
            <van-radio-group v-model="answer" direction="vertical">
              <van-radio
                v-for="(opt, idx) in parseOptions(currentQuestion.options || '')"
                :key="idx"
                :name="letterByIndex(idx)"
              >
                <VditorViewer :content="opt" />
              </van-radio>
            </van-radio-group>
          </div>

          <!-- 判断题：保持 正确/错误 选择交互 -->
          <div v-else-if="isJudgeType(currentQuestion.questionType)" class="options">
            <van-radio-group v-model="answer" direction="horizontal">
              <van-radio name="正确">正确</van-radio>
              <van-radio name="错误">错误</van-radio>
            </van-radio-group>
          </div>

          <div v-else class="answer-box">
            <van-field v-model="answer" placeholder="请输入答案" />
            <div v-if="currentQuestion.answerUnit" class="unit">单位：{{ currentQuestion.answerUnit }}</div>
          </div>

          <div class="actions">
            <van-button type="primary" block :disabled="!answer || autoSubmitting" @click="submitCurrent">提交</van-button>
          </div>
        </div>

        <van-divider />

        <van-button
          v-if="isFinished"
          type="success"
          block
          :loading="submitting"
          @click="submitTask"
        >
          提交每日一练
        </van-button>
      </template>
    </div>

    <!-- 判题结果弹层：对齐推荐模式体验（正误 + 解析 + 点击继续才下一题） -->
    <van-popup v-model:show="showJudgePopup" position="bottom" closeable>
      <div class="judge-popup">
        <div v-if="judgeFeedback" :class="['judge-card', judgeFeedback.correct ? 'correct' : 'wrong']">
          <div class="judge-icon">{{ judgeFeedback.correct ? '✓' : '✗' }}</div>
          <div class="judge-title">{{ judgeFeedback.correct ? '回答正确！' : '回答错误' }}</div>
        </div>

        <div v-if="judgeFeedback?.analysis" class="judge-analysis">
          <div class="judge-analysis__title">本题解析：</div>
          <VditorViewer :content="judgeFeedback.analysis" />
        </div>

        <van-button type="primary" block @click="continueNext">继续下一题</van-button>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import VditorViewer from '@/components/VditorViewer.vue'
import { getDailyPracticeTaskByDate } from '@/api/dailyPractice'
import { getStudentQuestionById, type StudentQuestion } from '@/api/studentQuestion'
import request from '@/utils/request'
import { useUserStore } from '@/store'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const submitting = ref(false)

const subject = computed(() => (router.currentRoute.value.query.subject as string) || '数学')
const date = computed(() => (router.currentRoute.value.query.date as string) || '')

const task = ref<any | null>(null)
const questionsDetail = ref<StudentQuestion[]>([])
const currentIndex = ref(0)
const answer = ref('')
const startTime = ref<number>(Date.now())
const autoSubmitting = ref(false)
const lastSubmittedIndex = ref<number>(-1)
const showJudgePopup = ref(false)
const judgeFeedback = ref<null | { correct: boolean; analysis?: string }>(null)
const pendingAdvance = ref(false)

const currentQuestion = computed(() => questionsDetail.value[currentIndex.value] || null)
const isFinished = computed(() => task.value && currentIndex.value >= task.value.questions.length - 1 && answers.value.length === task.value.questions.length)

const answers = ref<
  Array<{ questionId: string; answer?: string; correct: boolean; timeCost?: number }>
>([])

const totalQuestions = computed(() => (task.value && Array.isArray(task.value.questions) ? task.value.questions.length : 0))
const progressPercent = computed(() => {
  const total = totalQuestions.value || 1
  const done = answers.value.length
  return Math.min(100, Math.round((done / total) * 100))
})

const displayQuestionType = (t?: string) => {
  // PG 里可能是 SINGLE_CHOICE / MULTI_CHOICE / TRUE_FALSE 等，也可能是中文
  if (!t) return '题目'
  if (t === '选择题' || t === '判断题') return t
  if (t.includes('CHOICE')) return '选择题'
  if (t.includes('JUDGE') || t.includes('TRUE') || t.includes('FALSE')) return '判断题'
  return t
}

const isChoiceType = (t?: string) => {
  if (!t) return false
  return t === '选择题' || t.includes('CHOICE')
}

const isJudgeType = (t?: string) => {
  if (!t) return false
  return t === '判断题' || t.includes('JUDGE') || t.includes('TRUE') || t.includes('FALSE')
}

const normalize = (v: string) => (v || '').trim().replace(/\s+/g, '')

const judgeLocal = (q: StudentQuestion, studentAnswer: string) => {
  // 简单本地判定：仅用于每日一练统计，后续可替换为后端判题/AI判题
  const correct = normalize(q.correctAnswer || '')
  if (!correct) return false
  // 选择题通常是 A/B/C/D；判断题可能是 正确/错误 或 true/false
  const ans = normalize(studentAnswer)
  if (isJudgeType(q.questionType)) {
    const mapped = ans === '正确' ? 'true' : ans === '错误' ? 'false' : ans
    return mapped.toLowerCase() === correct.toLowerCase() || ans === correct
  }
  return ans.toLowerCase() === correct.toLowerCase()
}

const parseOptions = (optionsStr: string): string[] => {
  if (!optionsStr) return []
  try {
    return JSON.parse(optionsStr)
  } catch {
    return optionsStr.split('|').map((s) => s.trim())
  }
}

const letterByIndex = (idx: number) => String.fromCharCode(65 + idx)

const load = async () => {
  const studentId = userStore.userInfo?.id
  const grade = userStore.userInfo?.grade
  const term = userStore.userInfo?.semester as any
  const textbookVersion = userStore.userInfo?.textbook

  if (!studentId) {
    showToast('请先登录')
    router.push('/login')
    return
  }

  // 检查用户信息是否完整
  if (!grade || !textbookVersion) {
    showToast({
      message: '请先在设置中完善年级和教材版本信息',
      type: 'fail'
    })
    router.push('/settings')
    return
  }

  if (!date.value) {
    showToast('缺少日期参数')
    router.back()
    return
  }

  loading.value = true
  try {
    task.value = await getDailyPracticeTaskByDate({
      studentId,
      subject: subject.value,
      date: date.value,
      grade,
      term,
      textbookVersion
    })

    // 进入练习页时尝试将任务标记为 DOING，保持状态一致（幂等）
    try {
      const started = await request.post(`/api/daily-practice/tasks/${task.value.id}/start`)
      if (started) {
        task.value = started
        console.log('已将任务标记为 DOING:', task.value.id, task.value.status)
      }
    } catch (e) {
      console.warn('标记任务为 DOING 失败（可忽略）', e)
    }

    // 如果后端在并发下刚刚更新题单，可能本次返回为空快照，做一次短延迟重试以提高命中率
    if (task.value && Array.isArray(task.value.questions) && task.value.questions.length === 0
        && task.value.status === 'PENDING') {
      console.log('daily 模式收到的任务中没有题目，短延迟重试一次加载任务', task.value);
      await new Promise((resolve) => setTimeout(resolve, 400));
      try {
        const fresh = await getDailyPracticeTaskByDate({
          studentId,
          subject: subject.value,
          date: date.value,
          grade,
          term,
          textbookVersion
        });
        // 如果重试后拿到题目，则覆盖
        if (fresh && Array.isArray(fresh.questions) && fresh.questions.length > 0) {
          task.value = fresh;
          console.log('daily 模式重试成功，拿到题目', fresh.questions.length);
        } else {
          console.log('daily 模式重试未命中题目（仍为空）', fresh);
        }
      } catch (e) {
        console.warn('重试获取每日一练任务失败', e);
      }
    }

    // 拉取题目详情（PG）
    const ids = (task.value?.questions || []).map((q: any) => q.questionId)
    questionsDetail.value = []
    for (const id of ids) {
      // eslint-disable-next-line no-await-in-loop
      const q = await getStudentQuestionById(id)
      questionsDetail.value.push(q)
    }
    currentIndex.value = 0
    answers.value = []
    answer.value = ''
    startTime.value = Date.now()
  } finally {
    loading.value = false
  }
}

const submitCurrent = () => {
  if (!task.value || !currentQuestion.value) return
  if (!answer.value) return
  if (autoSubmitting.value) return
  if (lastSubmittedIndex.value === currentIndex.value) return

  autoSubmitting.value = true
  const timeCost = Math.max(0, Math.round((Date.now() - startTime.value) / 1000))
  const q = currentQuestion.value
  const correct = judgeLocal(q, answer.value)

  answers.value.push({
    questionId: q.id,
    answer: answer.value,
    correct,
    timeCost
  })

  judgeFeedback.value = { correct, analysis: q.answerAnalysis || '' }
  lastSubmittedIndex.value = currentIndex.value
  pendingAdvance.value = true
  showJudgePopup.value = true
  autoSubmitting.value = false
}

const continueNext = () => {
  showJudgePopup.value = false
  judgeFeedback.value = null
  if (!task.value) return

  // 下一题
  if (currentIndex.value < task.value.questions.length - 1) {
    currentIndex.value++
    answer.value = ''
    startTime.value = Date.now()
    pendingAdvance.value = false
    return
  }

  pendingAdvance.value = false
  showToast('已完成本次题目，请提交每日一练')
}

// ✅ 选择题/判断题：选择后自动判题（不改变选择交互，只是把“提交”从按钮改为自动触发）
watch(
  () => answer.value,
  (val) => {
    const q = currentQuestion.value
    if (!q) return
    if (!val) return
    if (pendingAdvance.value) return
    if (!isChoiceType(q.questionType) && !isJudgeType(q.questionType)) return
    // 自动提交
    submitCurrent()
  }
)

const submitTask = async () => {
  if (!task.value) return
  submitting.value = true
  try {
    const correctCount = answers.value.filter((a) => a.correct).length
    const totalTimeSec = answers.value.reduce((sum, a) => sum + (a.timeCost || 0), 0)

    await request.post(`/api/daily-practice/tasks/${task.value.id}/submit`, {
      correctCount,
      totalQuestions: answers.value.length,
      totalTimeSec,
      detail: answers.value
    })

    showToast('提交成功')
    router.replace('/student/daily-practice')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  load()
})
</script>

<style scoped>
.daily-practice-practice {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f5f5f5;
}

.content {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px;
  border-radius: 12px;
  background: #fff;
  margin-bottom: 12px;
}

.header__title {
  font-weight: 600;
}

.header__sub {
  color: #64748b;
  font-size: 12px;
  margin-top: 4px;
}

.question-card {
  padding: 12px;
  border-radius: 12px;
  background: #fff;
}

.question-card__meta {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
}

.options {
  margin-top: 12px;
}

.answer-box {
  margin-top: 12px;
}

.unit {
  margin-top: 6px;
  font-size: 12px;
  color: #64748b;
}

.actions {
  margin-top: 12px;
}

.judge-popup {
  padding: 20px 16px 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.judge-card {
  padding: 16px;
  border-radius: 12px;
  text-align: center;
}

.judge-card.correct {
  background: #ecfdf3;
  border: 2px solid #16a34a;
}

.judge-card.wrong {
  background: #fef2f2;
  border: 2px solid #dc2626;
}

.judge-icon {
  font-size: 40px;
  font-weight: 700;
  margin-bottom: 8px;
}

.judge-title {
  font-size: 16px;
  font-weight: 600;
}

.judge-analysis__title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 8px;
}

.quiz-header {
  font-size: 16px;
  font-weight: 600;
  padding: 12px;
  background: #fff;
  border-bottom: 1px solid #f0f0f0;
  margin-bottom: 8px;
}

.progress-track {
  height: 8px;
  background: #f1f5f9;
  border-radius: 6px;
  margin: 8px 12px;
  overflow: hidden;
}
.progress-bar {
  height: 100%;
  background: linear-gradient(90deg,#2563eb,#60a5fa);
  width: 0%;
  transition: width 300ms ease;
}
</style>



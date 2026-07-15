<template>
  <div class="answer-page">
    <!-- 顶部进度条 -->
    <van-nav-bar :title="isMistakeReviewMode ? '错题复习' : '智能练习'" left-arrow @click-left="handleBack" />
    
    <div class="progress-bar">
      <div class="stats">
        <span>{{ currentQuestionIndex + 1 }}/{{ totalQuestions }}</span>
        <span v-if="currentQuestion">难度: {{ currentQuestion.difficultyLevel }}/5</span>
        <span v-if="currentQuestion?.estimatedDuration">
          预估用时: {{ currentQuestion.estimatedDuration }}s
        </span>
      </div>
      <van-progress
        :percentage="progressPercent"
        :height="4"
        color="#007AFF"
      />
    </div>

    <!-- 题目渲染区域 -->
    <div class="question-area">
      <div v-if="loading" class="loading">
        <van-loading />
        <p>加载题目中...</p>
      </div>

      <div v-else-if="currentQuestion" class="question-content">
        <QuestionRenderer
          :session-id="sessionId"
          :student-id="studentId"
          :question="currentQuestion"
          :grade="studentGrade"
          :subject="studentSubject"
          @next-question="handleNextQuestion"
        />
      </div>

      <div v-else class="finished">
        <van-empty description="已完成所有题目" />
        <van-button type="primary" @click="handleFinish">查看成绩</van-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Toast } from 'vant'
import QuestionRenderer from '@/components/QuestionRenderer.vue'
import type { RecommendedQuestion, JudgeResult } from '@/api/practice'
import { startPractice, getNextQuestion, endPractice } from '@/api/practice'
import { mistakeApi } from '@/api/learning'
import { useUserStore } from '@/store'

const router = useRouter()
const userStore = useUserStore()

// 状态
const sessionId = ref('')
const studentId = ref('')
const studentGrade = ref('')
const studentSubject = ref('')
const loading = ref(false)
const currentQuestion = ref<RecommendedQuestion | null>(null)
const currentQuestionIndex = ref(0)
const totalQuestions = ref(0)
const correctCount = ref(0)
const isMistakeReviewMode = ref(false)
const mistakeReviewList = ref<any[]>([])
const currentMistakeIndex = ref(0)

// 计算进度
const progressPercent = computed(() => {
  return totalQuestions.value ? Math.round((currentQuestionIndex.value / totalQuestions.value) * 100) : 0
})

// 初始化练习
const initPractice = async () => {
  try {
    loading.value = true

    // ⭐ 修复：获取学生ID（优先级：登录用户ID > 路由参数 > localStorage > 生成临时ID）
    const queryStudent = router.currentRoute.value.query.studentId as string
    const loggedInStudentId = userStore.userInfo?.id
    
    if (loggedInStudentId) {
      // 优先使用登录后的真实用户ID
      studentId.value = loggedInStudentId
      console.log('✅ 使用登录用户ID:', loggedInStudentId)
    } else if (queryStudent) {
      // 其次使用路由参数
      studentId.value = queryStudent
      localStorage.setItem('studentId', queryStudent)
      console.log('✅ 使用路由参数ID:', queryStudent)
    } else {
      // 最后使用 localStorage 或生成临时ID
      const storedId = localStorage.getItem('studentId')
      if (storedId) {
        studentId.value = storedId
        console.log('✅ 使用本地存储ID:', storedId)
      } else {
        studentId.value = 'student-' + Date.now()
        console.warn('⚠️ 未找到用户ID，生成临时ID:', studentId.value)
      }
    }

    // 检测是否为错题复习模式
    const mode = router.currentRoute.value.query.mode as string
    isMistakeReviewMode.value = mode === 'mistake-review'

    // 获取年级和科目（优先级：路由参数 > 用户信息 > 默认值）
    const queryGrade = router.currentRoute.value.query.grade as string
    const querySubject = router.currentRoute.value.query.subject as string
    studentGrade.value = queryGrade || userStore.userInfo?.grade || '三年级'
    studentSubject.value = querySubject || '数学'

    // ⭐ 调试日志
    console.log("📝 初始化参数: studentId=%s, grade=%s, subject=%s, mode=%s", 
      studentId.value, studentGrade.value, studentSubject.value, mode)

    // 错题复习模式：加载错题列表
    if (isMistakeReviewMode.value) {
      await loadMistakeReviewList()
      if (mistakeReviewList.value.length === 0) {
        Toast.fail('暂无错题可复习')
        router.back()
        return
      }
      totalQuestions.value = mistakeReviewList.value.length
      await loadNextMistakeQuestion()
    } else {
      // 普通练习模式：开始练习会话
      const session = await startPractice({
        studentId: studentId.value,
        grade: studentGrade.value,
        subject: studentSubject.value
      })

      sessionId.value = session.id || session.sessionId || ''
      totalQuestions.value = session.totalQuestions || 0

      // 获取第一题
      await loadNextQuestion()
    }
  } catch (error) {
    Toast.fail('初始化练习失败')
    console.error('Init practice error:', error)
  } finally {
    loading.value = false
  }
}

// 加载错题复习列表
const loadMistakeReviewList = async () => {
  try {
    const list = await mistakeApi.getMistakeReviewList(
      studentId.value,
      studentSubject.value,
      50 // 最多加载50道错题
    )
    mistakeReviewList.value = list || []
    console.log('📚 错题复习列表:', mistakeReviewList.value.length, '道')
  } catch (error: any) {
    console.error('加载错题复习列表失败:', error)
    Toast.fail(error.message || '加载错题列表失败')
  }
}

// 加载下一道错题
const loadNextMistakeQuestion = async () => {
  if (currentMistakeIndex.value >= mistakeReviewList.value.length) {
    currentQuestion.value = null
    return
  }

  const mistake = mistakeReviewList.value[currentMistakeIndex.value]
  if (!mistake || !mistake.questionId) {
    currentQuestion.value = null
    return
  }

  try {
    loading.value = true
    // 通过练习会话获取题目详情（使用错题ID）
    // 注意：这里需要后端支持通过 questionId 获取题目详情
    // 暂时使用推荐服务，它会自动优先推荐错题
    const session = await startPractice({
      studentId: studentId.value,
      grade: studentGrade.value,
      subject: studentSubject.value
    })
    sessionId.value = session.id || session.sessionId || ''

    // 获取题目（推荐服务会自动优先推荐错题）
    const question = await getNextQuestion(sessionId.value)
    if (question) {
      currentQuestion.value = question
      currentQuestionIndex.value++
    } else {
      currentQuestion.value = null
    }
  } catch (error) {
    console.error('加载错题失败:', error)
    Toast.fail('加载题目失败')
    currentQuestion.value = null
  } finally {
    loading.value = false
  }
}

// 加载下一题
const loadNextQuestion = async () => {
  try {
    loading.value = true
    // ⭐ 添加调试日志
    console.log("📝 加载下一题: sessionId=%s, studentGrade=%s, studentSubject=%s", 
      sessionId.value, studentGrade.value, studentSubject.value)
    
    const question = await getNextQuestion(sessionId.value)

    if (question) {
      currentQuestion.value = question
      currentQuestionIndex.value++
    } else {
      // 没有更多题目
      currentQuestion.value = null
    }
  } catch (error) {
    Toast.fail('加载题目失败')
    console.error('Load question error:', error)
  } finally {
    loading.value = false
  }
}

// 处理答题完成后的下一题
const handleNextQuestion = async (result: JudgeResult) => {
  // 更新正确计数
  if (result.isCorrect) {
    correctCount.value++
  }

  // 错题复习模式：更新错题复习结果
  if (isMistakeReviewMode.value && currentQuestion.value) {
    const mistake = mistakeReviewList.value[currentMistakeIndex.value - 1] // 当前题目对应的错题
    if (mistake && mistake.id) {
      try {
        // 计算答题时长（秒）
        const answerDuration = result.answerDuration || 0
        await mistakeApi.updateMistakeReview(
          mistake.id,
          result.isCorrect || false,
          answerDuration
        )
        console.log('✅ 错题复习结果已更新:', mistake.id, result.isCorrect, answerDuration, '秒')
      } catch (error: any) {
        console.error('更新错题复习结果失败:', error)
        // 不阻止流程继续
      }
    }
    await loadNextMistakeQuestion()
  } else {
    // 普通模式：加载下一题
    await loadNextQuestion()
  }
}

// 返回
const handleBack = () => {
  router.back()
}

// 完成练习
const handleFinish = async () => {
  try {
    const report = await endPractice(sessionId.value)
    
    // 保存成绩
    sessionStorage.setItem('practiceReport', JSON.stringify(report))
    
    // 跳转到成绩页
    router.push('/student/statistics')
  } catch (error) {
    Toast.fail('结束练习失败')
    console.error('End practice error:', error)
  }
}

// 生命周期
onMounted(() => {
  initPractice()
})
</script>

<style scoped lang="scss">
.answer-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #f5f5f5;

  .progress-bar {
    padding: 12px 16px;
    background: white;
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
    background: white;

    .loading {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      height: 100%;
      gap: 12px;

      p {
        color: #666;
        margin: 0;
      }
    }

    .question-content {
      padding: 16px;
    }

    .finished {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      height: 100%;
      gap: 24px;

      :deep(.van-empty) {
        margin-bottom: 0;
      }

      :deep(.van-button) {
        width: 200px;
      }
    }
  }
}
</style>


<template>
  <div class="question-renderer">
    <!-- 题型：判断题 -->
    <div v-if="questionType === '判断题'" class="question-judge">
      <VditorViewer :content="questionContent" />
      <div class="q-options">
        <van-button
          v-for="(option, idx) in ['正确', '错误']"
          :key="idx"
          :type="selectedAnswer === option ? 'primary' : 'default'"
          @click="selectedAnswer = option"
          class="option-btn"
        >
          {{ option }}
        </van-button>
      </div>
    </div>

    <!-- 题型：选择题 -->
    <div v-else-if="questionType === '选择题'" class="question-choice">
      <VditorViewer :content="questionContent" />
      <div class="q-options">
        <van-radio-group v-model="selectedAnswer" direction="vertical">
          <van-radio
            v-for="(option, idx) in parseOptions(options)"
            :key="idx"
            :name="letterByIndex(idx)"
            class="option-radio"
          >
            <VditorViewer :content="option" />
          </van-radio>
        </van-radio-group>
      </div>
    </div>

    <!-- 题型：数值题（计算题、应用题） -->
    <div v-else-if="isNumericType" class="question-numeric">
      <VditorViewer :content="questionContent" />
      <div class="q-input-group">
        <van-field
          v-model.number="selectedAnswer"
          type="number"
          placeholder="请输入数字答案"
          class="numeric-input"
        />
        <span v-if="answerUnit" class="unit-display">{{ answerUnit }}</span>
      </div>
    </div>

    <!-- 题型：填空题 - 支持 4 种类型 -->
    <div v-else-if="questionType === '填空题'" class="question-fill">
      <VditorViewer :content="questionContent" />
      
      <!-- 简单填空（1个输入框） -->
      <div v-if="fillBlankType === 'SIMPLE_BLANK'" class="q-input-group">
        <van-field
          v-model="selectedAnswer"
          placeholder="请输入答案"
          class="text-input"
        />
      </div>
      
      <!-- 单位填空（数字框 + 单位选择） -->
      <div v-else-if="fillBlankType === 'UNIT_BLANK'" class="q-unit-blank">
        <van-field
          v-model.number="numericValue"
          type="number"
          placeholder="请输入数字"
          class="numeric-input"
        />
        <select v-model="selectedUnit" class="unit-select">
          <option value="">选择单位</option>
          <option v-for="opt in unitOptions" :key="opt.value" :value="opt.value">
            {{ opt.text }}
          </option>
        </select>
      </div>
      
      <!-- 多部分填空（对话框，显示原题目空位提示） -->
      <div v-else-if="fillBlankType === 'MULTI_BLANK'" class="q-multi-blank">
        <van-button
          type="primary"
          size="large"
          @click="showMultiDialog = true"
          class="fill-btn"
        >
          {{ multiAnswersFilled ? '✓ 已填完' : '点击填空' }}
        </van-button>
      </div>
      
      <!-- 混合填空（对话框，数字 + 单位组合） -->
      <div v-else-if="fillBlankType === 'MIXED_BLANK'" class="q-mixed-blank">
        <van-button
          type="primary"
          size="large"
          @click="showMixedDialog = true"
          class="fill-btn"
        >
          {{ mixedAnswersFilled ? '✓ 已填完' : '点击填空' }}
        </van-button>
      </div>
      
      <!-- 多部分填空对话框 -->
      <van-dialog
        v-model:show="showMultiDialog"
        title="请按顺序填空"
        confirm-button-text="提交"
        cancel-button-text="取消"
        @confirm="confirmMultiBlank"
      >
        <div class="multi-blank-form">
          <div v-for="(hint, idx) in multiBlankHints" :key="idx" class="blank-item">
            <label class="hint-label">{{ hint.hint }}</label>
            <van-field
              v-model="multiAnswers[idx]"
              type="text"
              :placeholder="`第${idx + 1}空`"
              class="blank-input"
            />
          </div>
        </div>
      </van-dialog>
      
      <!-- 混合填空对话框 -->
      <van-dialog
        v-model:show="showMixedDialog"
        title="请按顺序填空"
        confirm-button-text="提交"
        cancel-button-text="取消"
        @confirm="confirmMixedBlank"
      >
        <div class="mixed-blank-form">
          <div v-for="(part, idx) in mixedBlankParts" :key="idx" class="blank-item">
            <label class="hint-label">{{ part.label }}</label>
            <div v-if="part.type === 'number'" class="input-group">
              <van-field
                v-model.number="mixedAnswers[idx].value"
                type="number"
                :placeholder="`请输入数字`"
                class="blank-input"
              />
            </div>
            <div v-else-if="part.type === 'unit'" class="input-group">
              <select v-model="mixedAnswers[idx].unit" class="unit-select">
                <option value="">选择单位</option>
                <option v-for="opt in getUnitOptionsForIndex(idx)" :key="opt.value" :value="opt.value">
                  {{ opt.text }}
                </option>
              </select>
            </div>
          </div>
        </div>
      </van-dialog>
    </div>

    <!-- 题型：解答题、简答题 -->
    <div v-else-if="isTextType" class="question-text">
      <VditorViewer :content="questionContent" />
      <van-field
        v-model="selectedAnswer"
        type="textarea"
        placeholder="请详细作答..."
        rows="5"
        class="text-textarea"
      />
    </div>

    <!-- 提交按钮 -->
    <div class="q-action">
      <van-button
        type="primary"
        size="large"
        :loading="submitting"
        @click="handleSubmit"
        class="submit-btn"
      >
        {{ submitting ? '判卷中...' : '提交答案' }}
      </van-button>
    </div>

    <!-- 判卷结果展示（快速判卷） -->
    <van-popup v-model:show="showJudgeResult" position="bottom" closeable>
      <div class="judge-result-popup">
        <div v-if="judgeResult" :class="['result-card', judgeResult.isCorrect ? 'correct' : 'wrong']">
          <div class="result-icon">
            {{ judgeResult.isCorrect ? '✓' : '✗' }}
          </div>
          <div class="result-text">
            <p class="result-status">
              {{ judgeResult.isCorrect ? '回答正确！' : '回答错误' }}
            </p>
            <p v-if="judgeResult.reason" class="result-reason">
              {{ judgeResult.reason }}
            </p>
            <p v-if="judgeResult.suggestion" class="result-suggestion">
              💡 {{ judgeResult.suggestion }}
            </p>
            <div v-if="judgeResult.answerAnalysis" class="result-analysis">
              <p class="analysis-title">本题解析：</p>
              <VditorViewer :content="judgeResult.answerAnalysis" />
            </div>
          </div>
        </div>
        <van-button type="primary" size="large" @click="handleNextQuestion" class="next-btn">
          继续下一题
        </van-button>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { Toast } from 'vant'
import type { RecommendedQuestion, JudgeResult } from '@/api/practice'
import { submitAndGetNext } from '@/api/practice'
import VditorViewer from './VditorViewer.vue'

interface Props {
  sessionId: string
  studentId: string
  question: RecommendedQuestion
  grade?: string
  subject?: string
}

interface Emits {
  (e: 'next-question', result: JudgeResult): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

const selectedAnswer = ref<any>('')
const submitting = ref(false)
const showJudgeResult = ref(false)
const judgeResult = ref<JudgeResult | null>(null)
const startTime = ref(Date.now())

// 填空题专用状态
const fillBlankType = ref<string>('SIMPLE_BLANK')
const numericValue = ref<number | undefined>(undefined)
const selectedUnit = ref<string>('')
const multiAnswers = ref<string[]>([])
const multiBlankHints = ref<any[]>([])
const mixedAnswers = ref<any[]>([])
const mixedBlankParts = ref<any[]>([])
const unitOptions = ref<any[]>([])
const showMultiDialog = ref(false)
const showMixedDialog = ref(false)

// 题型判断
const questionType = computed(() => props.question?.questionType || '')
const options = computed(() => props.question?.options || '')
const questionContent = computed(() => props.question?.questionContent || '')
const answerUnit = computed(() => props.question?.answerUnit || '')
const fillBlankMeta = computed(() => {
  const meta = (props.question as any)?.fillBlankMeta
  try {
    return meta ? JSON.parse(meta) : {}
  } catch {
    return {}
  }
})

const isNumericType = computed(() => 
  ['计算题', '应用题'].includes(questionType.value)
)

const isTextType = computed(() => 
  ['解答题', '简答题'].includes(questionType.value)
)

// 多部分填空是否已填完
const multiAnswersFilled = computed(() =>
  multiAnswers.value.every(a => a && a.trim() !== '')
)

// 混合填空是否已填完
const mixedAnswersFilled = computed(() =>
  mixedAnswers.value.every(a => 
    (a.type === 'number' && a.value !== null && a.value !== '') ||
    (a.type === 'unit' && a.unit !== '')
  )
)

// 初始化填空题数据
watch(() => props.question, (newQuestion) => {
  if (newQuestion?.questionType === '填空题') {
    const meta = fillBlankMeta.value
    fillBlankType.value = (newQuestion as any)?.fillBlankType || 'SIMPLE_BLANK'
    
    // 根据填空题类型初始化数据
    if (fillBlankType.value === 'SIMPLE_BLANK') {
      selectedAnswer.value = ''
    } else if (fillBlankType.value === 'UNIT_BLANK') {
      numericValue.value = undefined
      selectedUnit.value = ''
      // 解析 answerUnit
      if (answerUnit.value) {
        unitOptions.value = answerUnit.value.split(/[,，]/).map(u => ({
          text: u.trim(),
          value: u.trim()
        }))
      }
    } else if (fillBlankType.value === 'MULTI_BLANK') {
      // 解析多部分填空的提示
      if (meta.parts) {
        multiBlankHints.value = meta.parts
        multiAnswers.value = new Array(meta.count).fill('')
      }
    } else if (fillBlankType.value === 'MIXED_BLANK') {
      // 解析混合填空的部分
      if (meta.parts) {
        mixedBlankParts.value = meta.parts
        mixedAnswers.value = meta.parts.map((p: any) => ({
          type: p.type,
          value: null,
          unit: ''
        }))
      }
    }
  }
}, { deep: true })

// 获取指定索引的单位选项
const getUnitOptionsForIndex = (idx: number) => {
  const part = mixedBlankParts.value[idx]
  if (part?.unitOptions) {
    return part.unitOptions.map((u: string) => ({
      text: u,
      value: u
    }))
  }
  return []
}

// 确认多部分填空
const confirmMultiBlank = () => {
  if (!multiAnswersFilled.value) {
    Toast.show('请完成所有填空')
    return
  }
  selectedAnswer.value = multiAnswers.value.join('，')
  showMultiDialog.value = false
}

// 确认混合填空
const confirmMixedBlank = () => {
  if (!mixedAnswersFilled.value) {
    Toast.show('请完成所有填空')
    return
  }
  selectedAnswer.value = mixedAnswers.value
    .map(a => a.type === 'unit' ? a.unit : a.value)
    .join('，')
  showMixedDialog.value = false
}

// 解析选项（JSON 格式）
const parseOptions = (optionsStr: string): string[] => {
  if (!optionsStr) return []
  try {
    return JSON.parse(optionsStr)
  } catch {
    return optionsStr.split('|').map(s => s.trim())
  }
}

// 根据索引返回选项字母（0->A, 1->B...）
const letterByIndex = (idx: number) => String.fromCharCode(65 + idx)

// 提交答案
const handleSubmit = async () => {
  // 验证答案
  if (questionType.value === '填空题') {
    if (fillBlankType.value === 'SIMPLE_BLANK' && !selectedAnswer.value) {
      Toast.show('请输入答案')
      return
    } else if (fillBlankType.value === 'UNIT_BLANK' && (!numericValue.value && numericValue.value !== 0 || !selectedUnit.value)) {
      Toast.show('请输入数字和单位')
      return
    } else if (fillBlankType.value === 'MULTI_BLANK' && !multiAnswersFilled.value) {
      Toast.show('请完成所有填空')
      return
    } else if (fillBlankType.value === 'MIXED_BLANK' && !mixedAnswersFilled.value) {
      Toast.show('请完成所有填空')
      return
    }
    
    // 合成单位填空的答案
    if (fillBlankType.value === 'UNIT_BLANK') {
      selectedAnswer.value = `${numericValue.value}${selectedUnit.value}`
    }
  } else if (!selectedAnswer.value) {
    Toast.show('请输入答案')
    return
  }

  submitting.value = true
  const answerDuration = Math.round((Date.now() - startTime.value) / 1000)

  try {
    // ⭐ 添加调试日志
    console.log("📝 提交答案参数: sessionId=%s, studentId=%s, grade=%s, subject=%s", 
      props.sessionId, props.studentId, props.grade, props.subject)
    
    const result = await submitAndGetNext({
      sessionId: props.sessionId,
      studentId: props.studentId,
      questionId: props.question.questionId || props.question.id || '',
      studentAnswer: String(selectedAnswer.value),
      answerDuration,
      grade: props.grade,
      subject: props.subject
    })

    judgeResult.value = result

    // 快速判卷完成时显示结果
    if (result.judged) {
      showJudgeResult.value = true
    } else {
      // 异步判卷中，显示提示
      Toast.loading({
        message: '答案已提交，正在判卷中...',
        forbidClick: true,
        duration: 2000
      })
      
      // 等待 2 秒后自动跳转到下一题
      setTimeout(() => {
        handleNextQuestion()
      }, 2000)
    }
  } catch (error) {
    Toast.show({
      message: '提交失败，请重试',
      type: 'fail'
    })
    console.error('Submit error:', error)
  } finally {
    submitting.value = false
  }
}

// 进入下一题
const handleNextQuestion = () => {
  showJudgeResult.value = false
  selectedAnswer.value = ''
  startTime.value = Date.now()
  
  if (judgeResult.value) {
    emit('next-question', judgeResult.value)
  }
}
</script>

<style scoped lang="scss">
.question-renderer {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;

  .q-options {
    display: flex;
    flex-direction: column;
    gap: 8px;

    .option-btn {
      width: 100%;
      height: 48px;
      border-radius: 8px;
    }

    .option-radio {
      padding: 12px;
      border-radius: 8px;
      border: 1px solid #e0e0e0;
      margin-bottom: 8px;

      &:hover {
        background: #f5f5f5;
      }
    }
  }

  .q-input-group {
    display: flex;
    gap: 8px;
    align-items: center;

    .numeric-input,
    .text-input {
      flex: 1;
    }

    .unit-display {
      font-size: 16px;
      font-weight: 500;
      color: #666;
      min-width: 40px;
      text-align: center;
    }
  }

  .text-textarea {
    width: 100%;
    border-radius: 8px;
    border: 1px solid #e0e0e0;
  }

  .q-action {
    display: flex;
    gap: 12px;
    padding-top: 8px;

    .submit-btn {
      width: 100%;
      height: 48px;
    }
  }

  .question-fill {
    display: flex;
    flex-direction: column;
    gap: 12px;

    .q-input-group {
      display: flex;
      flex-direction: column;
      gap: 8px;

      .text-input {
        width: 100%;
      }

      .unit-display {
        font-size: 14px;
        color: #999;
        padding: 0 12px;
      }
    }

    // 单位填空
    .q-unit-blank {
      display: flex;
      flex-direction: column;
      gap: 8px;

      .numeric-input {
        width: 100%;
      }

      .unit-select {
        width: 100%;
        padding: 8px 12px;
        border: 1px solid #e0e0e0;
        border-radius: 4px;
        font-size: 14px;
        background: #fff;
        color: #333;
        cursor: pointer;

        &:focus {
          border-color: #1989fa;
          outline: none;
        }
      }
    }

    // 多部分填空
    .q-multi-blank,
    .q-mixed-blank {
      .fill-btn {
        width: 100%;
        height: 48px;
      }
    }

    // 多部分填空对话框
    .multi-blank-form {
      padding: 16px 0;
      max-height: 60vh;
      overflow-y: auto;

      .blank-item {
        display: flex;
        flex-direction: column;
        gap: 8px;
        margin-bottom: 16px;

        .hint-label {
          font-size: 14px;
          font-weight: 500;
          color: #333;
          line-height: 1.4;
        }

        .blank-input {
          width: 100%;
        }
      }
    }

    // 混合填空对话框
    .mixed-blank-form {
      padding: 16px 0;
      max-height: 60vh;
      overflow-y: auto;

      .blank-item {
        display: flex;
        flex-direction: column;
        gap: 8px;
        margin-bottom: 16px;

        .hint-label {
          font-size: 14px;
          font-weight: 500;
          color: #333;
        }

        .input-group {
          display: flex;
          flex-direction: column;
          gap: 8px;

          .blank-input {
            width: 100%;
          }

          .unit-select {
            width: 100%;
            padding: 8px 12px;
            border: 1px solid #e0e0e0;
            border-radius: 4px;
            font-size: 14px;
            background: #fff;
            color: #333;
            cursor: pointer;

            &:focus {
              border-color: #1989fa;
              outline: none;
            }
          }
        }
      }
    }
  }
}

.judge-result-popup {
  padding: 24px 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;

  .result-card {
    padding: 20px;
    border-radius: 12px;
    text-align: center;
    display: flex;
    flex-direction: column;
    gap: 12px;

    &.correct {
      background: #e8f5e9;
      border: 2px solid #4caf50;
    }

    &.wrong {
      background: #ffebee;
      border: 2px solid #f44336;
    }

    .result-icon {
      font-size: 48px;
      font-weight: bold;
      color: inherit;
    }

    .result-status {
      font-size: 18px;
      font-weight: 500;
      margin: 0;
    }

    .result-reason {
      font-size: 14px;
      color: #666;
      margin: 0;
    }

    .result-suggestion {
      font-size: 13px;
      color: #666;
      background: rgba(0, 0, 0, 0.05);
      padding: 8px;
      border-radius: 6px;
      margin: 0;
    }
    .result-analysis {
      margin-top: 8px;
      text-align: left;

      .analysis-title {
        font-size: 14px;
        font-weight: 500;
        margin: 0 0 4px 0;
        color: #333;
      }
    }
  }

  .next-btn {
    width: 100%;
    height: 48px;
  }
}
</style>

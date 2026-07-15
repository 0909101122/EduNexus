<template>
  <div class="simulation-question-card">
    <VditorViewer :content="question.questionContent || ''" />

    <div class="question-body">
      <!-- 判断题 -->
      <div v-if="isJudge" class="judge-options">
        <van-button
          v-for="option in judgeOptions"
          :key="option"
          class="judge-btn"
          :type="currentValue === option ? 'primary' : 'default'"
          @click="currentValue = option"
        >
          {{ option }}
        </van-button>
      </div>

      <!-- 选择题 -->
      <div v-else-if="isChoice" class="choice-options">
        <van-radio-group v-model="currentValue" direction="vertical">
          <van-radio v-for="(option, idx) in parsedOptions" :key="idx" :name="option">
            <VditorViewer :content="option" />
          </van-radio>
        </van-radio-group>
      </div>

      <!-- 数值题 -->
      <div v-else-if="isNumeric" class="numeric-input">
        <van-field
          v-model="currentValue"
          type="number"
          placeholder="请输入答案"
          input-align="left"
        />
        <span v-if="question.answerUnit" class="answer-unit">{{ question.answerUnit }}</span>
      </div>

      <!-- 填空题 -->
      <div v-else-if="isFill" class="fill-input">
        <van-field
          v-model="currentValue"
          placeholder="请输入答案，多个空位可用顿号隔开"
          input-align="left"
        />
      </div>

      <!-- 其他题型 -->
      <div v-else class="default-input">
        <van-field
          v-model="currentValue"
          type="textarea"
          placeholder="请作答..."
          rows="5"
          autosize
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import VditorViewer from './VditorViewer.vue'
import type { SimulationQuestion } from '@/api/simulation'

const judgeOptions = ['正确', '错误']

const normalizeType = (raw?: string) => {
  if (!raw) return ''
  const t = raw.trim().toUpperCase()
  if (t === 'SINGLE_CHOICE' || t === 'CHOICE') return '选择题'
  if (t === 'TRUE_FALSE' || t === 'JUDGE' || t === 'BOOLEAN') return '判断题'
  if (t === 'FILL_IN_BLANK' || t === 'FILL_BLANK') return '填空题'
  if (t === 'CALCULATION' || t === 'APPLICATION' || t === 'NUMERIC') return '计算题'
  if (t === 'SHORT_ANSWER' || t === 'EXPLANATION' || t === 'SOLVING' || t === 'TEXT') return '解答题'
  return raw
}

const props = defineProps<{
  question: SimulationQuestion
  modelValue?: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
}>()

const currentValue = computed({
  get: () => props.modelValue ?? '',
  set: value => emit('update:modelValue', value?.toString() ?? '')
})

const displayType = computed(() => normalizeType(props.question?.questionType))

const isJudge = computed(() => displayType.value === '判断题')
const isChoice = computed(() => displayType.value === '选择题')
const isNumeric = computed(() =>
  ['计算题', '应用题', '数值题'].includes(displayType.value)
)
const isFill = computed(() => displayType.value === '填空题')

const parsedOptions = computed(() => {
  if (!props.question?.options) {
    return []
  }
  try {
    const parsed = JSON.parse(props.question.options)
    if (Array.isArray(parsed)) {
      return parsed
    }
    return []
  } catch {
    return props.question.options.split('|').map(item => item.trim())
  }
})
</script>

<style scoped lang="scss">
.simulation-question-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 12px;

  .question-meta {
    display: flex;
    gap: 12px;
    font-size: 12px;
    color: #666;

    .supplement-tag {
      color: #d97706;
    }
  }

  .question-body {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .judge-options {
    display: flex;
    gap: 12px;

    .judge-btn {
      flex: 1;
    }
  }

  .choice-options {
    :deep(.van-radio) {
      padding: 8px 12px;
      border: 1px solid #f0f0f0;
      border-radius: 8px;
      margin-bottom: 8px;
    }
  }

  .numeric-input {
    display: flex;
    align-items: center;
    gap: 8px;

    .answer-unit {
      min-width: 40px;
      font-size: 14px;
      color: #999;
    }
  }
}
</style>



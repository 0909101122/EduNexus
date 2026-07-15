<template>
  <div class="practice-container">
    <!-- 开始练习界面 -->
    <el-card v-if="!sessionId" class="start-card">
      <template #header>
        <div class="card-header">
          <span>开始练习</span>
        </div>
      </template>
      
      <el-form :model="startForm" label-width="100px">
        <el-form-item label="学生ID">
          <el-input v-model="startForm.studentId" placeholder="请输入学生ID" />
        </el-form-item>
        
        <el-form-item label="年级">
          <el-select v-model="startForm.grade" placeholder="请选择年级" clearable>
            <el-option label="一年级" value="一年级" />
            <el-option label="二年级" value="二年级" />
            <el-option label="三年级" value="三年级" />
            <el-option label="四年级" value="四年级" />
            <el-option label="五年级" value="五年级" />
            <el-option label="六年级" value="六年级" />
          </el-select>
        </el-form-item>
        
        <el-form-item label="学科">
          <el-select v-model="startForm.subject" placeholder="请选择学科" clearable>
            <el-option label="数学" value="数学" />
            <el-option label="语文" value="语文" />
            <el-option label="英语" value="英语" />
          </el-select>
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="handleStartPractice" :loading="loading">
            开始练习
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 答题界面 -->
    <div v-else-if="currentQuestion && !showReport" class="question-container">
      <!-- 进度信息 -->
      <el-card class="progress-card">
        <div class="progress-info">
          <el-tag type="info">会话ID: {{ sessionId }}</el-tag>
          <el-tag type="success">已答: {{ sessionStats.totalQuestions }} 题</el-tag>
          <el-tag type="warning">正确: {{ sessionStats.correctCount }} 题</el-tag>
          <el-tag>正确率: {{ sessionStats.correctRate }}%</el-tag>
        </div>
      </el-card>

      <!-- 题目卡片 -->
      <el-card class="question-card">
        <template #header>
          <div class="question-header">
            <span>题目 {{ sessionStats.totalQuestions + 1 }}</span>
            <el-tag v-if="currentQuestion.knowledgePoint" type="primary">
              知识点: {{ currentQuestion.knowledgePoint }}
            </el-tag>
            <el-tag type="info">难度: {{ currentQuestion.difficultyLevel }}</el-tag>
            <el-tag type="warning">
              {{ formatTime(elapsedTime) }} / 预计{{ currentQuestion.estimatedDuration }}秒
            </el-tag>
          </div>
        </template>

        <!-- 题目内容 -->
        <div class="question-content">
          <h3>{{ currentQuestion.questionType }}</h3>
          <div class="question-text" v-html="currentQuestion.questionContent"></div>

          <!-- 选项（如果是选择题或判断题） -->
          <div v-if="currentQuestion.options" class="question-options">
            <el-radio-group v-model="studentAnswer">
              <el-radio
                v-for="(option, index) in parseOptions(currentQuestion.options)"
                :key="index"
                :label="option"
                :value="option"
              >
                {{ option }}
              </el-radio>
            </el-radio-group>
          </div>

          <!-- 填空题/简答题 -->
          <div v-else class="question-input">
            <el-input
              v-model="studentAnswer"
              type="textarea"
              :rows="4"
              placeholder="请输入答案"
            />
          </div>
        </div>

        <!-- 操作按钮 -->
        <div class="question-actions">
          <el-button @click="handleShowAnswer">显示答案</el-button>
          <el-button type="success" @click="handleSubmitCorrect" :loading="submitting">
            答对了 ✓
          </el-button>
          <el-button type="danger" @click="handleSubmitWrong" :loading="submitting">
            答错了 ✗
          </el-button>
          <el-button @click="handleEndPractice" :loading="ending">
            结束练习
          </el-button>
        </div>
      </el-card>

      <!-- 推荐理由（如果有） -->
      <el-alert
        v-if="currentQuestion.recommendReason"
        :title="'推荐理由: ' + currentQuestion.recommendReason"
        type="info"
        :closable="false"
      />
    </div>

    <!-- 没有更多题目 -->
    <el-card v-else-if="!currentQuestion && !showReport" class="no-question-card">
      <el-empty description="暂时没有合适的题目推荐">
        <el-button type="primary" @click="handleEndPractice">查看练习报告</el-button>
      </el-empty>
    </el-card>

    <!-- 练习报告 -->
    <el-card v-if="showReport" class="report-card">
      <template #header>
        <div class="card-header">
          <span>练习报告</span>
        </div>
      </template>

      <el-descriptions :column="2" border>
        <el-descriptions-item label="总题数">
          {{ report.totalQuestions }}
        </el-descriptions-item>
        <el-descriptions-item label="正确数">
          {{ report.correctCount }}
        </el-descriptions-item>
        <el-descriptions-item label="正确率">
          <el-tag :type="report.correctRate >= 80 ? 'success' : report.correctRate >= 60 ? 'warning' : 'danger'">
            {{ report.correctRate }}%
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="总用时">
          {{ formatTime(report.totalDuration) }}
        </el-descriptions-item>
        <el-descriptions-item label="平均用时">
          {{ formatTime(report.avgDuration) }}
        </el-descriptions-item>
      </el-descriptions>

      <div style="margin-top: 20px; text-align: center">
        <el-button type="primary" @click="handleRestart">再练一次</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import * as PracticeApi from '#/api/practice';

// ========== 状态管理 ==========
const loading = ref(false);
const submitting = ref(false);
const ending = ref(false);

// 会话信息
const sessionId = ref('');
const sessionStats = ref({
  totalQuestions: 0,
  correctCount: 0,
  correctRate: 0,
});

// 开始练习表单
const startForm = ref({
  studentId: 'student-test-001',
  grade: '二年级',
  subject: '数学',
});

// 当前题目
const currentQuestion = ref<PracticeApi.PracticeApi.RecommendedQuestion | null>(null);
const studentAnswer = ref('');

// 计时器
const elapsedTime = ref(0);
const timerInterval = ref<number | null>(null);

// 练习报告
const showReport = ref(false);
const report = ref<PracticeApi.PracticeApi.PracticeReport>({
  sessionId: '',
  totalQuestions: 0,
  correctCount: 0,
  correctRate: 0,
  totalDuration: 0,
  avgDuration: 0,
});

// ========== 计算属性 ==========


// ========== 方法 ==========

/**
 * 开始练习
 */
async function handleStartPractice() {
  if (!startForm.value.studentId) {
    ElMessage.error('请输入学生ID');
    return;
  }

  loading.value = true;
  try {
    const res = await PracticeApi.startPractice(startForm.value);
    sessionId.value = res.sessionId;
    ElMessage.success('练习会话已开始');
    
    // 获取第一题
    await getNextQuestion();
  } catch (error: any) {
    ElMessage.error(error.message || '开始练习失败');
  } finally {
    loading.value = false;
  }
}

/**
 * 获取下一题
 */
async function getNextQuestion() {
  try {
    const question = await PracticeApi.getNextQuestion(sessionId.value);
    if (question) {
      currentQuestion.value = question;
      studentAnswer.value = '';
      startTimer();
    } else {
      currentQuestion.value = null;
      ElMessage.info('暂时没有更多题目推荐');
    }
  } catch (error: any) {
    ElMessage.error(error.message || '获取题目失败');
  }
}

/**
 * 提交答案（答对）
 */
async function handleSubmitCorrect() {
  await submitAnswer(true);
}

/**
 * 提交答案（答错）
 */
async function handleSubmitWrong() {
  await submitAnswer(false);
}

/**
 * 提交答案
 */
async function submitAnswer(isCorrect: boolean) {
  if (!currentQuestion.value) return;

  submitting.value = true;
  try {
    await PracticeApi.submitAnswer({
      sessionId: sessionId.value,
      questionId: currentQuestion.value.questionId,
      studentAnswer: studentAnswer.value,
      isCorrect,
      answerDuration: elapsedTime.value,
    });

    // 更新统计
    sessionStats.value.totalQuestions += 1;
    if (isCorrect) {
      sessionStats.value.correctCount += 1;
    }
    sessionStats.value.correctRate = sessionStats.value.totalQuestions > 0
      ? Math.round((sessionStats.value.correctCount / sessionStats.value.totalQuestions) * 100)
      : 0;

    ElMessage.success(isCorrect ? '答对了！✓' : '答错了，继续加油 ✗');

    // 停止计时
    stopTimer();

    // 获取下一题
    await getNextQuestion();
  } catch (error: any) {
    ElMessage.error(error.message || '提交答案失败');
  } finally {
    submitting.value = false;
  }
}

/**
 * 显示答案（调试用）
 */
function handleShowAnswer() {
  ElMessageBox.alert('答案查看功能暂未实现（需要后端返回正确答案）', '提示');
}

/**
 * 结束练习
 */
async function handleEndPractice() {
  try {
    await ElMessageBox.confirm('确定要结束练习吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    });
  } catch {
    return;
  }

  ending.value = true;
  try {
    const res = await PracticeApi.endPractice(sessionId.value);
    report.value = res;
    showReport.value = true;
    stopTimer();
    ElMessage.success('练习已结束');
  } catch (error: any) {
    ElMessage.error(error.message || '结束练习失败');
  } finally {
    ending.value = false;
  }
}

/**
 * 重新开始
 */
function handleRestart() {
  sessionId.value = '';
  currentQuestion.value = null;
  showReport.value = false;
  sessionStats.value = {
    totalQuestions: 0,
    correctCount: 0,
    correctRate: 0,
  };
}

/**
 * 解析选项
 */
function parseOptions(options: string): string[] {
  try {
    return JSON.parse(options);
  } catch {
    return options.split('\n').filter(o => o.trim());
  }
}

/**
 * 格式化时间（秒 -> mm:ss）
 */
function formatTime(seconds: number): string {
  const mins = Math.floor(seconds / 60);
  const secs = seconds % 60;
  return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
}

/**
 * 开始计时
 */
function startTimer() {
  elapsedTime.value = 0;
  timerInterval.value = window.setInterval(() => {
    elapsedTime.value += 1;
  }, 1000);
}

/**
 * 停止计时
 */
function stopTimer() {
  if (timerInterval.value) {
    clearInterval(timerInterval.value);
    timerInterval.value = null;
  }
}

// ========== 生命周期 ==========
onBeforeUnmount(() => {
  stopTimer();
});
</script>

<style scoped lang="scss">
.practice-container {
  padding: 20px;
  max-width: 1000px;
  margin: 0 auto;
}

.start-card,
.question-card,
.report-card,
.no-question-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 18px;
  font-weight: bold;
}

.progress-card {
  margin-bottom: 20px;
}

.progress-info {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.question-header {
  display: flex;
  gap: 12px;
  align-items: center;
  flex-wrap: wrap;
}

.question-content {
  margin-bottom: 20px;

  h3 {
    color: #409eff;
    margin-bottom: 12px;
  }

  .question-text {
    font-size: 16px;
    line-height: 1.6;
    margin-bottom: 20px;
    white-space: pre-wrap;
  }

  .question-options {
    .el-radio {
      display: block;
      margin-bottom: 12px;
      line-height: 1.8;
    }
  }

  .question-input {
    margin-top: 16px;
  }
}

.question-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
  margin-top: 24px;
}
</style>


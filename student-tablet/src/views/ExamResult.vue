<template>
  <div class="exam-result-view">
    <div class="result-header">
      <h2>考试结果</h2>
      <div class="exam-type">{{ getExamTypeName(examType) }}</div>
    </div>

    <div class="result-content">
      <div class="score-circle">
        <div class="score-number">{{ score }}</div>
        <div class="score-label">分</div>
      </div>

      <div class="result-stats">
        <div class="stat-item">
          <div class="stat-value">{{ correctCount }}</div>
          <div class="stat-label">正确题数</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ totalQuestions }}</div>
          <div class="stat-label">总题数</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ Math.round((correctCount / totalQuestions) * 100) }}%</div>
          <div class="stat-label">正确率</div>
        </div>
      </div>

      <div class="result-actions">
        <button class="action-btn primary" @click="reviewExam">查看解析</button>
        <button class="action-btn secondary" @click="backToExams">返回考试列表</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router';
import { onMounted, ref } from 'vue';

const route = useRoute();
const router = useRouter();

// 从路由参数获取考试结果
const examType = ref('');
const score = ref(0);
const correctCount = ref(0);
const totalQuestions = ref(0);

onMounted(() => {
  const query = route.query;
  examType.value = query.type || '';
  score.value = parseInt(query.score) || 0;
  correctCount.value = parseInt(query.correctCount) || 0;
  totalQuestions.value = parseInt(query.totalQuestions) || 0;
});

const getExamTypeName = (type) => {
  const nameMap = {
    weekly: '周考',
    monthly: '月考',
    midterm: '期中模拟',
    final: '期末冲刺'
  };
  return nameMap[type] || '全真模拟';
};

const reviewExam = () => {
  // 跳转到错题复习页面
  router.push('/review');
};

const backToExams = () => {
  // 返回考试列表
  router.push('/exams');
};
</script>

<style scoped>
.exam-result-view {
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 20px;
  display: flex;
  flex-direction: column;
}

.result-header {
  text-align: center;
  color: white;
  margin-bottom: 40px;
}

.result-header h2 {
  margin: 0 0 10px 0;
  font-size: 24px;
}

.exam-type {
  font-size: 16px;
  opacity: 0.9;
}

.result-content {
  background: white;
  border-radius: 20px;
  padding: 40px 30px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.2);
  display: flex;
  flex-direction: column;
  align-items: center;
  flex: 1;
}

.score-circle {
  width: 150px;
  height: 150px;
  border-radius: 50%;
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  margin-bottom: 40px;
  box-shadow: 0 8px 25px rgba(79, 172, 254, 0.3);
}

.score-number {
  font-size: 48px;
  font-weight: bold;
  color: white;
  margin-bottom: 5px;
}

.score-label {
  font-size: 18px;
  color: white;
  opacity: 0.9;
}

.result-stats {
  display: flex;
  gap: 40px;
  margin-bottom: 50px;
}

.stat-item {
  text-align: center;
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
  color: #333;
  margin-bottom: 5px;
}

.stat-label {
  font-size: 14px;
  color: #666;
}

.result-actions {
  display: flex;
  gap: 20px;
  width: 100%;
  max-width: 300px;
}

.action-btn {
  flex: 1;
  padding: 15px;
  border: none;
  border-radius: 10px;
  font-size: 16px;
  font-weight: bold;
  cursor: pointer;
  transition: all 0.3s ease;
}

.action-btn.primary {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.action-btn.primary:hover {
  transform: translateY(-2px);
  box-shadow: 0 5px 15px rgba(102, 126, 234, 0.4);
}

.action-btn.secondary {
  background: #f5f5f5;
  color: #666;
}

.action-btn.secondary:hover {
  background: #e8e8e8;
}
</style>

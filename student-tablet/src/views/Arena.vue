<template>
  <div class="arena-wrapper">
    <div class="arena-left">
      <div class="rank-card">
        <i class="fas fa-trophy" style="font-size: 60px; color: #f1c40f; margin-bottom: 20px;"></i>
        <div style="font-size: 24px; font-weight: bold; margin-bottom: 10px;">1V1 竞技场</div>
        <p style="opacity: 0.7; margin-bottom: 30px;">当前段位：黄金 III</p>
        <button class="match-btn" @click="startArenaMatch"><i class="fas fa-fist-raised"></i> 匹配对手</button>
      </div>
    </div>
    <div class="arena-right">
      <div class="match-history">
        <h3>比赛记录</h3>
        <div class="table-container">
          <table class="match-table">
            <thead>
              <tr>
                <th>时间</th>
                <th>对手</th>
                <th>结果</th>
                <th>积分变化</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="match in matchHistory" :key="match.id">
                <td>{{ formatTime(match.time) }}</td>
                <td>{{ match.opponent }}</td>
                <td :class="match.result === 'win' ? 'win' : 'lose'">
                  {{ match.result === 'win' ? '胜利' : '失败' }}
                </td>
                <td :class="match.scoreChange > 0 ? 'positive' : 'negative'">
                  {{ match.scoreChange > 0 ? '+' : '' }}{{ match.scoreChange }}
                </td>
              </tr>
              <tr v-if="matchHistory.length === 0">
                <td colspan="4" class="no-data">暂无比赛记录</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';

const router = useRouter();

// 模拟比赛记录数据（后续替换为真实API数据）
const matchHistory = ref([
  {
    id: 1,
    time: '2025-01-07 14:30:00',
    opponent: '小明同学',
    result: 'win',
    scoreChange: 25
  },
  {
    id: 2,
    time: '2025-01-07 14:15:00',
    opponent: '小红同学',
    result: 'lose',
    scoreChange: -15
  },
  {
    id: 3,
    time: '2025-01-07 13:45:00',
    opponent: '小刚同学',
    result: 'win',
    scoreChange: 30
  }
]);

// 格式化时间显示
const formatTime = (timeStr) => {
  const date = new Date(timeStr);
  const now = new Date();
  const diff = now - date;
  const minutes = Math.floor(diff / 60000);

  if (minutes < 60) {
    return `${minutes}分钟前`;
  } else if (minutes < 1440) {
    return `${Math.floor(minutes / 60)}小时前`;
  } else {
    return `${Math.floor(minutes / 1440)}天前`;
  }
};

// 竞技PK - 匹配对手
const startArenaMatch = () => {
  router.push('/quiz/arena');
};
</script>

<style scoped>
.arena-wrapper {
  display: flex;
  height: 100%;
  gap: 20px;
  padding: 20px;
}

.arena-left {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.rank-card {
  flex: 1;
  background: linear-gradient(135deg, #2d3436, #000);
  border-radius: 30px;
  color: white;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.3);
}

.rank-card::after {
  content: '';
  position: absolute;
  width: 200%;
  height: 200%;
  background: conic-gradient(from 0deg, transparent 0%, #ffeaa7 10%, transparent 20%);
  animation: spin 4s linear infinite;
  opacity: 0.2;
}

@keyframes spin {
  100% { transform: rotate(360deg); }
}

.match-btn {
  padding: 15px 40px;
  border-radius: 30px;
  background: #e74c3c;
  color: white;
  border: none;
  font-weight: bold;
  font-size: 18px;
  cursor: pointer;
  z-index: 2;
  box-shadow: 0 10px 20px rgba(231, 76, 60, 0.4);
  transition: transform 0.2s, box-shadow 0.2s;
}

.match-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 25px rgba(231, 76, 60, 0.5);
}

.match-btn:active {
  transform: translateY(0);
  box-shadow: 0 8px 15px rgba(231, 76, 60, 0.4);
}

.arena-right {
  flex: 1;
  background: white;
  border-radius: 30px;
  padding: 30px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.1);
}

.match-history h3 {
  margin: 0 0 20px 0;
  color: #2c3e50;
  font-size: 24px;
  font-weight: bold;
}

.table-container {
  overflow-y: auto;
  max-height: calc(100% - 60px);
}

.match-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 14px;
}

.match-table th,
.match-table td {
  padding: 12px 8px;
  text-align: left;
  border-bottom: 1px solid #ecf0f1;
}

.match-table th {
  background: #f8f9fa;
  font-weight: 600;
  color: #2c3e50;
  position: sticky;
  top: 0;
}

.match-table tbody tr:hover {
  background: #f8f9fa;
}

.win {
  color: #27ae60;
  font-weight: bold;
}

.lose {
  color: #e74c3c;
  font-weight: bold;
}

.positive {
  color: #27ae60;
  font-weight: bold;
}

.negative {
  color: #e74c3c;
  font-weight: bold;
}

.no-data {
  text-align: center;
  color: #95a5a6;
  padding: 40px 20px;
  font-style: italic;
}
</style>

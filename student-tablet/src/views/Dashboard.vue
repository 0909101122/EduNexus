<template>
  <div class="dashboard-root">

    <!-- AI Hero Section -->
    <div class="ai-hero">
      <div class="ai-content">
        <div class="ai-badge"><i class="fas fa-magic"></i> AI 2.1 引擎已就绪</div>
        <h2 style="font-size: 28px; margin: 10px 0;">你好，{{ userStore.name }}！ <br> AI 建议立刻攻克 "三角函数"</h2>
        <p style="opacity: 0.9; margin-bottom: 20px;">根据遗忘曲线，这 3 个知识点即将模糊。预计耗时 15 分钟。</p>
        <button class="ai-btn" @click="startSmartTraining">开始智能特训 <i class="fas fa-arrow-right"></i></button>
      </div>
      <i class="fas fa-robot hero-icon"></i>
    </div>

    <!-- Bottom Grid -->
    <div class="dash-grid">
      <!-- 左侧：日历 -->
      <div class="glass-card calendar-wrapper">
        <div class="cal-header">
          <h3 style="font-size: 18px; margin:0;"><i class="fas fa-calendar-alt" style="color:var(--primary)"></i> 每日一练热力图</h3>
          <div class="legend">
            <span style="color:var(--success)">● 已做</span>
            <span style="color:var(--danger)">● 未做</span>
          </div>
        </div>

        <div class="cal-grid">
          <div v-for="(status, index) in calendarData" :key="index" class="cal-day"
               :class="{ done: status===1, miss: status===2, today: status===3, future: status===0 }"
               @click="status === 3 ? startDailyPractice() : null">

             <!-- 🟢 修复点：无论什么状态，永远显示日期 -->
             <span class="day-number">{{ index + 1 }}</span>

             <!-- 状态图标：作为装饰叠加显示 -->
             <i v-if="status===1" class="fas fa-check status-icon"></i>
             <i v-else-if="status===2" class="fas fa-times status-icon"></i>
             <span v-else-if="status===3" class="today-tag clickable">Today</span>

          </div>
        </div>
      </div>

      <!-- 右侧：数据卡片 -->
      <div class="stats-col">
        <div class="glass-card stat-item">
           <div class="stat-icon yellow"><i class="fas fa-bolt"></i></div>
           <div><div class="stat-val">12 天</div><div class="stat-label">连续打卡</div></div>
        </div>
        <div class="glass-card stat-item">
           <div class="stat-icon red"><i class="fas fa-chart-line"></i></div>
           <div><div class="stat-val">+15%</div><div class="stat-label">本周提升</div></div>
        </div>
      </div>
    </div>

  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue';
import { useRouter } from 'vue-router';
import { useUserStore } from '@/store';
import { getDailyPracticeCalendar } from '@/api/dailyPractice';
import dayjs from 'dayjs';

const router = useRouter();
const userStore = useUserStore();

const calendarData = ref([]);
const currentMonth = ref(dayjs().format('YYYY-MM'));
const todayStr = ref(dayjs().format('YYYY-MM-DD'));

const loadCalendarData = async () => {
  try {
    const studentId = userStore.userInfo?.id;
    if (!studentId) return;
    const res = await getDailyPracticeCalendar({
      studentId,
      subject: '数学',
      month: currentMonth.value,
      grade: userStore.userInfo?.grade,
      term: userStore.userInfo?.semester,
      textbookVersion: userStore.userInfo?.textbook
    });
    // build array for days in month (1-based)
    const daysInMonth = dayjs(currentMonth.value).daysInMonth();
    const arr = [];
    for (let i = 1; i <= daysInMonth; i++) {
      const date = dayjs(`${currentMonth.value}-${String(i).padStart(2, '0')}`).format('YYYY-MM-DD');
      const day = res.days.find(d => d.date === date);
      const today = todayStr.value;
      if (date === today) {
        arr.push(3); // today
      } else if (day && day.hasSubmission) {
        arr.push(1); // done
      } else if (day && day.status === 'MAKEUP_PENDING') {
        arr.push(2); // miss / makeup
      } else if (dayjs(date).isAfter(dayjs(today))) {
        arr.push(0); // future
      } else {
        arr.push(2); // not done
      }
    }
    calendarData.value = arr;
  } catch (e) {
    console.error('加载仪表盘日历失败', e);
  }
};

// 每分钟刷新 today 与在本月视图时自动刷新日历
let calendarInterval = null;
onMounted(() => {
  loadCalendarData();
  calendarInterval = setInterval(() => {
    const now = dayjs().format('YYYY-MM-DD');
    if (now !== todayStr.value) {
      todayStr.value = now;
    }
    // 如果当前月份为本月则刷新数据，避免频繁跨月刷新
    if (currentMonth.value === dayjs().format('YYYY-MM')) {
      loadCalendarData();
    }
  }, 60 * 1000);
});
onUnmounted(() => {
  if (calendarInterval) clearInterval(calendarInterval);
});

// 智能推荐 - 跳转到答题界面
const startSmartTraining = () => {
  router.push('/quiz/smart');
};

// 每日一练 - 点击Today跳转
const startDailyPractice = () => {
  router.push('/quiz/daily');
};
</script>

<style scoped>
/* 根容器 */
.dashboard-root {
  display: flex;
  flex-direction: column;
  height: 100%;
  gap: 25px;
}

/* AI Hero */
.ai-hero {
  flex-shrink: 0;
  background: linear-gradient(120deg, #6c5ce7, #a29bfe);
  color: white; border-radius: 30px; padding: 30px;
  display: flex; align-items: center; justify-content: space-between;
  position: relative; overflow: hidden;
  box-shadow: 0 15px 30px rgba(108, 92, 231, 0.4);
  min-height: 220px;
}
.hero-icon { font-size: 150px; opacity: 0.2; }
.ai-badge { background: rgba(255,255,255,0.2); font-size: 12px; padding: 4px 10px; border-radius: 20px; width: fit-content; }
.ai-btn { background: white; color: var(--primary); padding: 12px 30px; border-radius: 20px; font-weight: bold; border: none; cursor: pointer; margin-top: 10px; }

/* Grid 布局 */
.dash-grid {
  flex: 1;
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 25px;
  min-height: 0;
}

/* 日历样式修复 */
.calendar-wrapper { display: flex; flex-direction: column; height: 100%; }
.cal-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 15px; }
.legend span { margin-left: 8px; font-size: 12px; }

.cal-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 8px;
  flex: 1;
}

.cal-day {
  background: white; border-radius: 12px;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  border: 2px solid transparent;
  position: relative; /* 为绝对定位做准备 */
}

/* 🟢 数字样式：稍微大一点，颜色清晰 */
.day-number {
  font-size: 14px;
  font-weight: 500;
  z-index: 1;
}

/* 🟢 图标样式：放在数字下方 */
.status-icon {
  font-size: 10px;
  margin-top: 4px;
}

.today-tag { font-size: 8px; font-weight: bold; margin-top: 2px; }

/* 状态配色 */
.cal-day.done { background: #e6fffa; border-color: #38b2ac; color: #38b2ac; }
.cal-day.miss { background: #fff5f5; border-color: #fc8181; color: #fc8181; }
.cal-day.today { border-color: var(--primary); color: var(--primary); font-weight: bold; }
.cal-day.future { background: #f7fafc; color: #cbd5e0; }

/* 右侧统计 */
.stats-col { display: flex; flex-direction: column; gap: 20px; height: 100%; }
.stat-item { flex: 1; display: flex; align-items: center; gap: 15px; }
.stat-icon { width: 50px; height: 50px; border-radius: 12px; display:flex; align-items:center; justify-content:center; font-size: 24px; }
.stat-icon.yellow { background: #ffeaa7; color: #d35400; }
.stat-icon.red { background: #fab1a0; color: #c0392b; }
.stat-val { font-weight: bold; font-size: 20px; }
.stat-label { font-size: 12px; color: var(--text-light); }
</style>

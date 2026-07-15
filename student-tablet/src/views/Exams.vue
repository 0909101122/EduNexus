<template>
  <div class="exam-view">
    <h3 style="margin-bottom: 20px; font-size: 20px;">选择考试类型</h3>

    <!-- 🟢 核心：scroll-area 开启横向滚动 -->
    <div class="exam-scroll-area no-scrollbar">

       <!-- 1. 周考卡片 -->
       <div class="exam-ticket">
          <div class="ticket-header ticket-week">
             <div class="ticket-deco"></div>
             <div style="z-index: 2;">
                <div class="ticket-tag">WEEKLY TEST</div>
                <h2 class="ticket-title">本周周考</h2>
             </div>
             <i class="fas fa-calendar-week ticket-icon"></i>
          </div>
          <div class="ticket-body">
             <div style="flex: 1;">
                <p class="ticket-info">考察范围：集合 ~ 函数概念</p>
                <p class="ticket-info">题量：20 题</p>
             </div>
             <button class="exam-btn btn-week" @click="startExam('weekly')">生成试卷</button>
          </div>
       </div>

       <!-- 2. 月考卡片 -->
       <div class="exam-ticket">
          <div class="ticket-header ticket-month">
             <div class="ticket-deco"></div>
             <div style="z-index: 2;">
                <div class="ticket-tag">MONTHLY EXAM</div>
                <h2 class="ticket-title">九月月考</h2>
             </div>
             <i class="fas fa-layer-group ticket-icon"></i>
          </div>
          <div class="ticket-body">
             <div style="flex: 1;">
                <p class="ticket-info">难度系数：★★☆</p>
                <p class="ticket-info">时间：90 分钟</p>
             </div>
             <button class="exam-btn btn-month" @click="startExam('monthly')">开始考试</button>
          </div>
       </div>

       <!-- 3. 期中模拟 -->
       <div class="exam-ticket">
          <div class="ticket-header ticket-mid">
             <div class="ticket-deco"></div>
             <div style="z-index: 2;">
                <div class="ticket-tag">MID-TERM</div>
                <h2 class="ticket-title">期中模拟</h2>
             </div>
             <i class="fas fa-balance-scale ticket-icon"></i>
          </div>
          <div class="ticket-body">
             <div style="flex: 1;">
                <p class="ticket-info">包含：前半学期所有考点</p>
                <p class="ticket-info">全真评分系统</p>
             </div>
             <button class="exam-btn btn-mid" @click="startExam('midterm')">进入考场</button>
          </div>
       </div>

       <!-- 4. 期末冲刺 -->
       <div class="exam-ticket">
          <div class="ticket-header ticket-final">
             <div class="ticket-deco"></div>
             <div style="z-index: 2;">
                <div class="ticket-tag">FINAL EXAM</div>
                <h2 class="ticket-title">期末冲刺</h2>
             </div>
             <i class="fas fa-flag-checkered ticket-icon"></i>
          </div>
          <div class="ticket-body">
             <div style="flex: 1;">
                <p class="ticket-info">难度：★★★★</p>
                <p class="ticket-info">压轴题强化</p>
             </div>
             <button class="exam-btn btn-final" @click="startExam('final')">立即挑战</button>
          </div>
       </div>

       <!-- 🟢 占位符：确保最后一张卡片右边有空隙 -->
       <div style="width: 20px; flex-shrink: 0;"></div>

    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router';
import { showToast } from 'vant';
import { useUserStore } from '@/store/modules/user';

const router = useRouter();
const userStore = useUserStore();

// 全真模拟 - 根据考试类型跳转到exam模式
const startExam = (examType) => {
  console.log('开始考试:', examType);

  // 获取用户信息
  const userInfo = userStore.userInfo;
  if (!userInfo?.textbook) {
    showToast('请先在设置中选择教材版本');
    router.push('/settings');
    return;
  }

  router.push({
    path: '/quiz/exam',
    query: {
      type: examType, // 'weekly', 'monthly', 'midterm', 'final'
      subject: userInfo.subject || '数学', // 从用户信息获取学科
      edition: userInfo.textbook // 从用户信息获取教材版本
    }
  });
};
</script>

<style scoped>
.exam-view {
  display: flex;
  flex-direction: column;
  height: 100%;
  width: 100%; /* 确保容器不被压缩 */
  overflow: hidden; /* 防止双重滚动条 */
}

/* 🟢 滚动容器核心样式 */
.exam-scroll-area {
  display: flex;
  gap: 30px;

  /* 允许横向溢出滚动 */
  overflow-x: auto;
  overflow-y: hidden;

  /* 留出阴影的空间 */
  padding: 20px 5px 40px 5px;

  /* 确保宽度占满 */
  width: 100%;
}

/* 🟢 卡片核心样式 */
.exam-ticket {
  /* 绝对禁止压缩！这是出现滑动条的关键 */
  flex-shrink: 0;

  /* 固定宽度 */
  width: 350px;

  height: 450px;
  background: white;
  border-radius: 30px;
  position: relative;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  transition: 0.3s;
  box-shadow: 0 15px 35px rgba(0,0,0,0.05);
  border: 1px solid rgba(0,0,0,0.05);
}

.exam-ticket:hover {
  transform: translateY(-10px);
  box-shadow: 0 25px 50px rgba(0,0,0,0.1);
}

/* 以下样式保持美观，无逻辑变动 */
.ticket-header { height: 180px; position: relative; color: white; padding: 30px; display: flex; flex-direction: column; justify-content: space-between; }
.ticket-body { flex: 1; padding: 30px; display: flex; flex-direction: column; }
.ticket-deco { position: absolute; top: 0; right: 0; width: 100%; height: 100%; opacity: 0.2; background-image: radial-gradient(circle, white 2px, transparent 2.5px); background-size: 20px 20px; z-index: 0; }
.ticket-tag { font-size: 12px; opacity: 0.8; letter-spacing: 1px; }
.ticket-title { font-size: 28px; margin-top: 5px; }
.ticket-icon { z-index: 2; font-size: 30px; }
.ticket-info { color: var(--text-light); font-size: 14px; margin-bottom: 5px; }

.ticket-week { background: linear-gradient(135deg, #00b894, #55efc4); }
.ticket-month { background: linear-gradient(135deg, #0984e3, #74b9ff); }
.ticket-mid { background: linear-gradient(135deg, #6c5ce7, #a29bfe); }
.ticket-final { background: linear-gradient(135deg, #d63031, #ff7675); }

.exam-btn { width: 100%; padding: 12px; border-radius: 12px; font-weight: bold; cursor: pointer; font-size: 16px; background: white; transition: 0.2s; }
.btn-week { color: #00b894; border: 1px solid #00b894; }
.btn-week:hover { background: #e6fffa; }
.btn-month { color: #0984e3; border: 1px solid #0984e3; }
.btn-month:hover { background: #e3f2fd; }
.btn-mid { background: linear-gradient(135deg, #6c5ce7, #a29bfe); color: white; border: none; }
.btn-mid:hover { opacity: 0.9; transform: scale(1.02); }
.btn-final { background: linear-gradient(135deg, #d63031, #ff7675); color: white; border: none; }
.btn-final:hover { opacity: 0.9; transform: scale(1.02); }
</style>

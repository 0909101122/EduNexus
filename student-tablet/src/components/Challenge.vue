<template>
  <div class="challenge-container">
    <div class="game-viewport">
      <!-- 1. 顶部 HUD -->
      <div class="hud-layer">
        <div class="top-bar">
          <div class="user-card">
            <div class="avatar">🐱</div>
            <div class="user-text">
              <h4>{{ displayName }}</h4>
              <span>等级 5</span>
            </div>
          </div>
          <div class="star-counter">
            ⭐ {{ totalStars }}/60
          </div>
        </div>
      </div>

      <!-- 2. 地图滚动容器 -->
      <div
        class="scroll-wrapper"
        ref="scrollWrapperRef"
        @mousedown="startDrag"
        @mousemove="onDrag"
        @mouseup="stopDrag"
        @mouseleave="stopDrag"
      >
        <div class="map-world" :style="{ width: mapWidth + 'px' }">
          <!-- 背景粒子层 -->
          <div
            v-for="(p, i) in particles"
            :key="`p-${i}`"
            class="particle"
            :style="p.style"
          ></div>

          <!-- 装饰物层 -->
          <div
            v-for="(d, i) in decorations"
            :key="`d-${i}`"
            class="decoration-item"
            :style="{ left: d.x + 'px', top: d.y + 'px', fontSize: d.size + 'px' }"
          >
            {{ d.icon }}
          </div>

          <!-- SVG 路径层 -->
          <svg class="svg-container">
            <path class="path-glow" :d="pathString" />
            <path class="path-dashed" :d="pathString" />
          </svg>

          <!-- 关卡节点容器 -->
          <div
            v-for="(level, index) in levels"
            :key="level.id"
            class="level-group"
            :class="[level.type, level.status]"
            :style="{ left: level.x + 'px', top: level.y + 'px' }"
            @click.stop="handleLevelClick(level)"
          >
            <div class="island-base"></div>
            <div class="level-btn">{{ level.levelNumber }}</div>

            <div v-if="level.status !== 'locked' && level.stars > 0" class="level-stars">
              {{ '⭐'.repeat(level.stars) }}
            </div>

            <div v-if="level.status === 'current'" class="player-marker" ref="playerMarkerRef">
              🐱
            </div>
          </div>
        </div>
      </div>

      <!-- 3. 弹窗层 -->
      <transition name="fade">
        <div v-if="modal.visible" class="modal-overlay" @click.self="closeModal">
          <div class="modal-card">
            <div class="modal-header">
              <span class="modal-icon">{{ modal.data.type === 'boss' ? '👹' : modal.data.type === 'elite' ? '⚔️' : '📜' }}</span>
              <h2>{{ modal.data.title }}</h2>
            </div>
            <div class="modal-body">
              <p class="modal-desc">{{ modal.data.desc }}</p>
              <button class="btn-start" @click="startChallenge">开始挑战</button>
            </div>
          </div>
          <div class="click-outside-hint">点击空白处返回地图</div>
        </div>
      </transition>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue';
import { useRouter } from 'vue-router';
import { useUserStore } from '@/store';
import request from '@/utils/request';
import { showToast } from 'vant';

const config = {
  totalLevels: 15,
  spacingX: 140,
  waveAmp: 80,
  paddingX: 150,
  paddingY: 0
};

const levels = ref([]);
const decorations = ref([]);
const particles = ref([]);
const mapWidth = ref(0);
const scrollWrapperRef = ref(null);
const modal = ref({ visible: false, data: {} });
const router = useRouter();
const userStore = useUserStore();
const displayName = computed(() => {
  return userStore.userInfo?.nickname || userStore.userInfo?.name || '玩家';
});

const totalStars = computed(() => levels.value.reduce((sum, lvl) => sum + (lvl.stars || 0), 0));

const pathString = computed(() => {
  if (levels.value.length < 2) return '';
  let d = `M ${levels.value[0].x} ${levels.value[0].y}`;
  for (let i = 0; i < levels.value.length - 1; i++) {
    const p1 = levels.value[i];
    const p2 = levels.value[i+1];
    const cp1x = p1.x + (p2.x - p1.x) / 2;
    const cp2x = p1.x + (p2.x - p1.x) / 2;
    d += ` C ${cp1x} ${p1.y}, ${cp2x} ${p2.y}, ${p2.x} ${p2.y}`;
  }
  return d;
});

onMounted(() => {
  (async () => {
    try {
      await fetchStages();
    } catch (e) {
      // 如果拉取失败，退回到本地生成的数据
      console.warn('fetchStages failed, fallback to initMapData', e);
      initMapData();
    } finally {
      nextTick(() => scrollToCurrentLevel());
    }
  })();
});

function initMapData() {
  mapWidth.value = config.paddingX * 2 + (config.totalLevels - 1) * config.spacingX;
  
  // 提示：如果你发现波浪在垂直方向没居中，可以调大这个数值，或者动态获取容器高度的一半
  const centerY = 300; 

  const tempLevels = [];
  for (let i = 0; i < config.totalLevels; i++) {
    const isBoss = (i + 1) % 5 === 0;
    const x = config.paddingX + i * config.spacingX;
    const y = centerY + Math.sin(i * 0.7) * config.waveAmp;

    tempLevels.push({
      id: i + 1,
      levelNumber: i + 1, // 添加关卡序号
      x, y,
      title: isBoss ? `BOSS 挑战 ${Math.ceil((i+1)/5)}` : `关卡 ${i+1}`,
      desc: `这是第 ${i+1} 关的详细介绍...`,
      type: isBoss ? 'boss' : 'base', // 使用base而不是normal保持一致性
      stars: i < 3 ? 3 : (i < 5 ? 2 : 0),
      status: 'unlocked' // 所有关卡都可以直接解锁
    });

    if (Math.random() > 0.3) generateDecoration(x, y);
  }
  levels.value = tempLevels;
  generateParticles(15);
}

function generateDecoration(nodeX, nodeY) {
  const decors = ['🌲', '🌳', '🍄', '🌱', '🪨', '🌺'];
  const offsetX = (Math.random() - 0.5) * 80;
  const offsetY = (Math.random() > 0.5 ? 1 : -1) * (50 + Math.random() * 30);
  decorations.value.push({
    x: nodeX + offsetX,
    y: nodeY + offsetY,
    size: 16 + Math.random() * 16,
    icon: decors[Math.floor(Math.random() * decors.length)]
  });
}

function generateParticles(count) {
  const tempParticles = [];
  for (let i = 0; i < count; i++) {
    const size = 4 + Math.random() * 12;
    tempParticles.push({
      style: {
        width: `${size}px`, height: `${size}px`,
        left: `${Math.random() * mapWidth.value}px`, top: `${Math.random() * 100}%`,
        animationDuration: `${10 + Math.random() * 20}s`, animationDelay: `${Math.random() * 5}s`
      }
    });
  }
  particles.value = tempParticles;
}

// 从后端按章节顺序拉取知识点并映射为关卡（若后端无此接口，会抛错）
async function fetchStages() {
  if (!userStore.userInfo?.id) {
    throw new Error('未登录');
  }

  const params = {
    grade: userStore.userInfo.grade,
    edition: userStore.userInfo.textbook || userStore.userInfo.edition,
    semester: userStore.userInfo.semester,
    studentId: userStore.userInfo.id,
    limit: 64
  };

  const res = await request.get('/api/chapter/ordered-knowledge-points', { params });
  console.log('fetchStages response raw:', res);

  // Robust parsing for different response shapes
  let list = [];
  if (Array.isArray(res)) {
    list = res;
  } else if (res && Array.isArray(res.data)) {
    list = res.data;
  } else if (res && res.data && Array.isArray(res.data.data)) {
    list = res.data.data;
  } else if (res && Array.isArray(res.data?.data)) {
    list = res.data.data;
  } else if (res && res.code === 0 && Array.isArray(res.data)) {
    list = res.data;
  } else if (res && res.code === 0 && Array.isArray(res.data?.data)) {
    list = res.data.data;
  } else {
    // try nested unwrap
    list = res || [];
  }

  if (!Array.isArray(list) || list.length === 0) {
    showToast('未获取到关卡数据，已回退到本地示例');
    throw new Error('后端未返回知识点列表');
  }

  // map to levels with positions
  const mapped = list.map((kp, i) => {
    const x = config.paddingX + i * config.spacingX;
    const centerY = 300;
    const y = centerY + Math.sin(i * 0.7) * config.waveAmp;
    return {
      id: kp.kpId || kp.id || `kp-${i+1}`,
      levelNumber: i + 1, // 添加关卡序号，从1开始
      x,
      y,
      title: kp.name || kp.title || '未命名知识点',
      desc: kp.description || kp.overview || '暂无介绍',
      type: (kp.prereqs && kp.prereqs.length) ? 'elite' : 'base',
      stars: (kp.inherentDifficulty || kp.difficulty || 0) >= 4 || (kp.importance || 0) >= 5 ? 3 : ((kp.inherentDifficulty || kp.difficulty || 0) === 3 || (kp.importance || 0) === 4 ? 2 : 1),
      status: 'unlocked' // 所有关卡都可以直接解锁，不设置先后顺序
    };
  });

  levels.value = mapped;
  // recalc width
  mapWidth.value = config.paddingX * 2 + Math.max(0, (levels.value.length - 1) * config.spacingX);
}

function scrollToCurrentLevel() {
  const currentLevel = levels.value.find(l => l.status === 'current');
  if (currentLevel && scrollWrapperRef.value) {
    scrollWrapperRef.value.scrollLeft = currentLevel.x - scrollWrapperRef.value.offsetWidth / 2;
  }
}

function handleLevelClick(level) {
  modal.value.data = level;
  modal.value.visible = true;
}
function closeModal() { modal.value.visible = false; }
function startChallenge() { 
  // 跳转到闯关答题页，携带关卡 id
  const lvl = modal.value?.data?.id;
  if (!lvl) {
    alert('关卡信息缺失');
    return;
  }
  router.push({ path: '/quiz/adventure', query: { level: String(lvl) }});
  closeModal();
}

let isDown = false;
let startX = 0;
let scrollLeft = 0;

function startDrag(e) {
  isDown = true;
  startX = e.pageX - scrollWrapperRef.value.offsetLeft;
  scrollLeft = scrollWrapperRef.value.scrollLeft;
  scrollWrapperRef.value.style.cursor = 'grabbing';
}
function stopDrag() { isDown = false; if(scrollWrapperRef.value) scrollWrapperRef.value.style.cursor = 'grab'; }
function onDrag(e) {
  if (!isDown) return;
  e.preventDefault();
  const x = e.pageX - scrollWrapperRef.value.offsetLeft;
  const walk = (x - startX) * 1.5;
  scrollWrapperRef.value.scrollLeft = scrollLeft - walk;
}
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Fredoka+One&family=Nunito:wght@400;700&display=swap');

/* --- 核心修改：让组件填满父容器 --- */
.challenge-container {
  width: 100%;
  height: 100%; /* 填满父级（红色框） */
  padding: 0;
  margin: 0;
  display: flex;
  justify-content: center;
  align-items: center;
  background: transparent;
}

.game-viewport {
  --bg-top: #4facfe;
  --bg-bottom: #00f2fe;
  --modal-overlay: rgba(26, 32, 44, 0.6);

  width: 100%;
  height: 100%; /* 填满 challenge-container */
  position: relative;
  background: linear-gradient(180deg, var(--bg-top) 0%, var(--bg-bottom) 100%);
  border-radius: 20px; /* 圆角 */
  overflow: hidden;
  box-shadow: 0 10px 30px rgba(0,0,0,0.08);
  font-family: 'Nunito', sans-serif;
  user-select: none;
}

/* 保持原有样式不变 */
.hud-layer { position: absolute; inset: 0; pointer-events: none; z-index: 50; padding: 20px; }
.top-bar { display: flex; justify-content: space-between; }
.user-card { background: rgba(255, 255, 255, 0.9); padding: 8px 20px 8px 8px; border-radius: 40px; display: flex; align-items: center; gap: 10px; box-shadow: 0 4px 6px rgba(0,0,0,0.1); pointer-events: auto; }
.avatar { width: 44px; height: 44px; background: #ffdfba; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 22px; border: 3px solid #fff; }
.user-text h4 { margin: 0; color: #2d3436; font-family: 'Fredoka One', cursive; }
.user-text span { font-size: 11px; color: #636e72; font-weight: 700; }
.star-counter { background: rgba(0,0,0,0.25); backdrop-filter: blur(4px); color: #fff; padding: 8px 16px; border-radius: 20px; font-weight: 800; font-size: 16px; }
.scroll-wrapper { width: 100%; height: 100%; overflow-x: auto; overflow-y: hidden; cursor: grab; position: relative; scrollbar-width: none; }
.scroll-wrapper::-webkit-scrollbar { display: none; }
.map-world { height: 100%; position: relative; }
.particle { position: absolute; background: rgba(255,255,255,0.4); border-radius: 50%; pointer-events: none; animation: floatUp linear infinite; }
@keyframes floatUp { from { transform: translateY(0); opacity: 0; } 50% { opacity: 0.8; } to { transform: translateY(-100px); opacity: 0; } }
.decoration-item { position: absolute; z-index: 1; pointer-events: none; filter: drop-shadow(0 5px 5px rgba(0,0,0,0.2)); transition: transform 0.3s; }
.svg-container { position: absolute; top: 0; left: 0; width: 100%; height: 100%; z-index: 2; pointer-events: none; }
.path-glow { fill: none; stroke: rgba(255,255,255,0.3); stroke-width: 16; stroke-linecap: round; filter: blur(4px); }
.path-dashed { fill: none; stroke: #fff; stroke-width: 5; stroke-linecap: round; stroke-dasharray: 12 16; animation: dashLoop 40s linear infinite; }
@keyframes dashLoop { to { stroke-dashoffset: -1000; } }
.level-group { position: absolute; width: 70px; height: 70px; z-index: 3; transform: translate(-50%, -50%); cursor: pointer; transition: transform 0.2s cubic-bezier(0.34, 1.56, 0.64, 1); }
.level-group:hover { transform: translate(-50%, -60%) scale(1.1); z-index: 10; }
.island-base { position: absolute; bottom: 0; left: 10%; width: 80%; height: 40%; background: #8e44ad; border-radius: 50%; box-shadow: 0 10px 20px rgba(0,0,0,0.3); }
.level-group.locked .island-base { background: #636e72; }
.level-btn { position: absolute; top: 0; left: 0; width: 100%; height: 80%; background: radial-gradient(circle at 30% 30%, #48dbfb, #0abde3); border-radius: 50%; border: 3px solid #fff; display: flex; justify-content: center; align-items: center; color: white; font-family: 'Fredoka One', cursive; font-size: 24px; text-shadow: 0 2px 0 rgba(0,0,0,0.2); box-shadow: inset 0 -5px 0 rgba(0,0,0,0.1); }
.level-group.boss { width: 90px; height: 90px; }
.level-group.boss .level-btn { background: radial-gradient(circle at 30% 30%, #ff9f43, #ee5253); border-color: #feca57; }
.level-group.locked { filter: grayscale(1); }
.level-group.locked .level-btn { background: #b2bec3; color: #dfe6e9; }
.player-marker { position: absolute; top: -50px; left: 50%; transform: translateX(-50%); font-size: 32px; filter: drop-shadow(0 5px 10px rgba(0,0,0,0.3)); animation: bounce 1s infinite alternate; z-index: 20; }
@keyframes bounce { from { top: -50px; } to { top: -65px; } }
.level-stars { position: absolute; top: -18px; width: 100%; text-align: center; font-size: 12px; color: #feca57; text-shadow: 0 2px 2px rgba(0,0,0,0.4); }
.modal-overlay { position: absolute; inset: 0; background: var(--modal-overlay); backdrop-filter: blur(8px); z-index: 100; display: flex; justify-content: center; align-items: center; }
.modal-card { width: 360px; background: #fff; border-radius: 30px; box-shadow: 0 20px 60px rgba(0,0,0,0.4); overflow: hidden; text-align: center; }
.modal-header { background: linear-gradient(135deg, #6c5ce7, #a29bfe); padding: 25px; color: white; }
.modal-icon { font-size: 45px; display: block; margin-bottom: 10px; }
.modal-header h2 { margin: 0; font-family: 'Fredoka One', cursive; font-size: 22px; }
.modal-body { padding: 25px; }
.modal-desc { color: #636e72; line-height: 1.6; margin-bottom: 20px; }
.btn-start { background: #0984e3; color: white; border: none; padding: 12px 40px; font-size: 16px; border-radius: 50px; font-weight: bold; cursor: pointer; box-shadow: 0 8px 15px rgba(9, 132, 227, 0.4); transition: transform 0.2s; }
.btn-start:hover { transform: scale(1.05); background: #00cec9; }
.click-outside-hint { position: absolute; bottom: 10%; color: rgba(255,255,255,0.7); font-size: 12px; pointer-events: none; }
.fade-enter-active, .fade-leave-active { transition: opacity 0.3s ease; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
</style>
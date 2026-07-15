<template>
  <div class="sync-layout">
    <!-- Sidebar -->
    <div class="sync-sidebar no-scrollbar">
      <h3 style="margin-bottom: 20px; font-size: 18px;">{{ userGradeAndEdition }}</h3>
      <div v-if="loading" class="loading-placeholder">
        <div class="loading-spinner"></div>
        <span>加载章节中...</span>
      </div>
      <div v-else-if="chapters.length === 0" class="empty-placeholder">
        <i class="fas fa-book-open" style="font-size: 48px; color: #ccc; margin-bottom: 16px;"></i>
        <span>暂无可用章节</span>
      </div>
      <div v-else>
        <details v-for="chapter in chapters" :key="chapter.id" :open="chapter.orderIndex === 1">
          <summary>{{ chapter.name }}</summary>
          <div v-for="section in chapter.sections" :key="section.id"
               class="section-item"
               :class="{ active: currentSection?.id === section.id, disabled: !section.hasQuestions }"
               @click="section.hasQuestions ? selectSection(section) : null">
            {{ section.name }}
          </div>
        </details>
      </div>
    </div>

    <!-- Dashboard -->
    <div class="section-dashboard">
      <div v-if="currentSection" class="section-header">
        <div style="display: flex; justify-content: space-between;">
          <h2 style="font-size: 28px;">{{ currentSectionTitle }}</h2>
          <div style="color: #f1c40f;"><i class="fas fa-star"></i><i class="fas fa-star"></i><i class="fas fa-star-half-alt"></i></div>
        </div>
        <div class="section-meta">
          <span><i class="fas fa-clock"></i> 预计 20 分钟</span>
        </div>
      </div>
      <div v-else class="section-placeholder">
        <i class="fas fa-book-open" style="font-size: 64px; color: #ccc; margin-bottom: 20px;"></i>
        <h3>请选择一个章节开始练习</h3>
        <p style="color: #666;">点击左侧的章节小节即可开始练习</p>
      </div>
      <div class="section-content-grid">
         <div class="video-card">
            <img src="https://images.unsplash.com/photo-1635070041078-e363dbe005cb?ixlib=rb-1.2.1&auto=format&fit=crop&w=800&q=80">
            <i class="fas fa-play-circle" style="font-size: 50px; z-index: 2;"></i>
         </div>
         <div class="knowledge-card">
            <h4>知识点地图</h4>
            <div style="display:flex; gap:10px; flex-wrap:wrap; margin-top:10px;">
               <span class="tag"># 确定性</span> <span class="tag"># 互异性</span> <span class="tag highlight">重点：Venn图</span>
            </div>
         </div>
      </div>
      <button class="start-practice-btn" @click="startChapterPractice">开始本节练习 <i class="fas fa-arrow-right"></i></button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { useUserStore } from '@/store';
import { fetchChapterTree } from '@/api/chapter';

const router = useRouter();
const userStore = useUserStore();

const chapters = ref([]);
const currentSection = ref(null);
const loading = ref(false);


// 计算用户年级和教材版本显示
const userGradeAndEdition = computed(() => {
  const grade = userStore.userInfo?.grade || '未知年级';
  const editionCode = userStore.userInfo?.textbook || '未知版本';
  const editionText = editionCode || '未知版本';
  return `${grade} (${editionText})`;
});

// 当前节标题
const currentSectionTitle = computed(() => {
  return currentSection.value ? currentSection.value.name : '请选择章节';
});

// 加载章节树
const loadChapters = async () => {
  try {
    loading.value = true;
    const params = {
      subject: '数学', // 默认数学，可后续扩展
      grade: userStore.userInfo?.grade,
      semester: userStore.userInfo?.semester,
      edition: userStore.userInfo?.textbook
    };

    const data = await fetchChapterTree(params);
    chapters.value = data || [];

    // 如果有章节，默认选中第一个有题的节
    if (chapters.value.length > 0) {
      for (const chapter of chapters.value) {
        const availableSection = chapter.sections.find(s => s.hasQuestions);
        if (availableSection) {
          currentSection.value = availableSection;
          break;
        }
      }
    }
  } catch (error) {
    console.error('加载章节失败:', error);
    chapters.value = [];
  } finally {
    loading.value = false;
  }
};

// 选择节（只设置当前选中节，不跳转）
const selectSection = (section) => {
  currentSection.value = section;
};

// （已移除章节题量显示逻辑） 

// 同步章节 - 开始本节练习
const startChapterPractice = () => {
  if (!currentSection.value) {
    alert('请先选择一个章节');
    return;
  }
  router.push({
    path: '/quiz/chapter',
    query: {
      sectionId: currentSection.value.id,
      sectionName: currentSection.value.name,
      chapterName: chapters.value.find(c => c.sections?.some(s => s.id === currentSection.value.id))?.name || ''
    }
  });
};

onMounted(() => {
  loadChapters();
});
</script>

<style scoped>
/* 复制 HTML V5 中 View 2 的样式 */
.sync-layout { display: flex; gap: 25px; height: 100%; }
.sync-sidebar { width: 300px; display: flex; flex-direction: column; overflow-y: auto; padding-right: 5px; }
details { margin-bottom: 12px; background: white; border-radius: 16px; overflow: hidden; box-shadow: 0 2px 5px rgba(0,0,0,0.02); }
summary { padding: 15px; cursor: pointer; font-weight: bold; list-style: none; display: flex; justify-content: space-between; }
.section-item { padding: 12px 15px 12px 25px; font-size: 14px; color: var(--text-light); cursor: pointer; border-left: 3px solid transparent; transition: 0.2s; }
.section-item:hover { background: #fafafa; }
.section-item.active { border-left-color: var(--primary); background: rgba(108, 92, 231, 0.05); color: var(--primary); font-weight: bold; }

.section-dashboard { flex: 1; background: white; border-radius: 30px; padding: 40px; display: flex; flex-direction: column; }
.section-header { margin-bottom: 30px; border-bottom: 1px solid #eee; padding-bottom: 20px; }
.section-meta { display: flex; gap: 20px; margin-top: 10px; color: var(--text-light); font-size: 13px; }
.section-content-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 25px; flex: 1; }
.video-card { background: black; border-radius: 20px; position: relative; overflow: hidden; display: flex; align-items: center; justify-content: center; color: white; cursor: pointer; }
.video-card img { position: absolute; width: 100%; height: 100%; object-fit: cover; opacity: 0.6; }
.knowledge-card { background: #f8f9fa; border-radius: 20px; padding: 20px; }
.tag { background: white; padding: 6px 12px; border-radius: 8px; font-size: 12px; border: 1px solid #eee; }
.tag.highlight { background: #e6fffa; color: #00b894; border-color: #b2f5ea; }
.start-practice-btn { margin-top: auto; width: 100%; background: var(--primary); color: white; padding: 18px; border-radius: 20px; font-size: 18px; font-weight: bold; border: none; cursor: pointer; }

/* 新增样式 */
.loading-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px;
  color: #666;
}

.loading-spinner {
  width: 32px;
  height: 32px;
  border: 3px solid #f3f3f3;
  border-top: 3px solid var(--primary);
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin-bottom: 16px;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

.empty-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px;
  color: #666;
}

.section-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  text-align: center;
  color: #666;
}

.section-placeholder h3 {
  margin: 20px 0 10px 0;
  font-size: 24px;
  color: #333;
}

.section-item.disabled {
  opacity: 0.5;
  cursor: not-allowed;
  background: #f5f5f5 !important;
}
</style>

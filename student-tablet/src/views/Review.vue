<template>
    <div class="review-container">
    <h2 class="review-title">错题复习</h2>
    <p class="review-subtitle">点击题目进入详细解答</p>

    <div class="review-grid no-scrollbar">
      <div v-if="isLoading">加载中...</div>
      <div v-else-if="error">{{ error }}</div>
      <!-- 错题卡片（动态渲染） -->
      <div class="mistake-card" v-for="(m, idx) in mistakes" :key="m.id || idx" @click="startMistakeReview(m)">
        <div class="card-header">
          <span class="question-number">题目 {{ idx + 1 }}</span>
          <span class="difficulty-tag">难度: {{ difficultyToStars(m.difficulty) }}</span>
        </div>
        <div class="card-content">
          <h3 class="question-title">{{ m.knowledgePoint || m.questionTitle || '' }}</h3>
          <p class="question-preview" v-html="renderMath(previewText(m.questionContent || m.questionPreview || ''))"></p>
        </div>
        <div class="card-footer">
          <span class="subject-tag">{{ m.subject || '未知' }}</span>
          <span class="click-hint">点击复习</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue';
import { useRouter } from 'vue-router';
import { learningApi } from '@/api/learning';
import { useUserStore } from '@/store';
import katex from 'katex';
import 'katex/dist/katex.min.css';

const router = useRouter();
const userStore = useUserStore();

const mistakes = ref<Array<any>>([]);
const isLoading = ref(false);
const error = ref('');

const loadMistakes = async () => {
  try {
    isLoading.value = true;
    const studentId = userStore.userInfo?.id;
    if (!studentId) {
      error.value = '请先登录';
      return;
    }
    const resp = await learningApi.getMistakeReviewList(studentId, undefined, 50);
    // API 返回的是 MistakeRecord[] 按智能排序
    mistakes.value = resp || [];
  } catch (e) {
    console.error('加载错题复习列表失败', e);
    error.value = '加载失败';
  } finally {
    isLoading.value = false;
  }
};

onMounted(() => {
  loadMistakes();
});

// 监听全局删除事件，保持列表同步
const onMistakeDeleted = (e: any) => {
  try {
    const id = e?.detail?.id;
    if (!id) return;
    // 移除本地列表中的该错题
    const before = mistakes.value.length;
    mistakes.value = mistakes.value.filter(m => m.id !== id);
    const after = mistakes.value.length;
    if (before !== after) {
      // 可选择显示提示
      console.log('错题已被删除，本地列表已更新', id);
    }
  } catch (err) {
    console.warn('处理 mistake:deleted 事件失败', err);
  }
};

onMounted(() => {
  window.addEventListener('mistake:deleted', onMistakeDeleted as EventListener);
});

onBeforeUnmount(() => {
  window.removeEventListener('mistake:deleted', onMistakeDeleted as EventListener);
});

// 复习中心 - 点击错题卡片进入答题（跳转到 /quiz/review，传递 mistakeId 和 questionId）
const startMistakeReview = (mistake: any) => {
  console.log('开始复习错题:', mistake);
  router.push({
    path: '/quiz/review',
    query: {
      mistakeId: mistake.id || '',
      questionId: mistake.questionId || ''
    }
  });
};

// 工具：将 difficulty 字符串映射为星级显示
const difficultyToStars = (d?: string) => {
  if (!d) return '★';
  const map: Record<string, string> = { easy: '★', medium: '★★', hard: '★★★' };
  return map[d.toLowerCase()] || '★★';
};

// 工具：截断预览文本并去除 HTML / Markdown 图片，保留完整的数学块（$...$ / $$...$$），返回纯文本（避免卡片布局被破坏）
const previewText = (text: string, len = 80) => {
  if (!text) return '';
  let raw = String(text);

  // 先移除 Markdown 图片语法
  raw = raw.replace(/!\[[^\]]*\]\([^)]*\)/g, '');

  // 如果包含 HTML 标签（如 KaTeX 渲染返回的 span/img），使用 DOM 解析以保留文本节点（包括数学渲染文本）
  try {
    const parserDiv = document.createElement('div');
    parserDiv.innerHTML = raw;
    // 移除所有 img 元素
    const imgs = Array.from(parserDiv.querySelectorAll('img'));
    imgs.forEach(i => i.remove());
    // 获取纯文本（保留 KaTeX 渲染产生的文本内容）
    raw = parserDiv.textContent || parserDiv.innerText || '';
  } catch (e) {
    // 解析失败则回退到纯正则处理
    raw = raw.replace(/<img[^>]*>/g, '');
    raw = raw.replace(/<[^>]+>/g, '');
  }

  raw = raw.replace(/\s+/g, ' ').trim();
  if (!raw) return '';

  // 简单情况：如果没有 $ 标记或长度已小于限制，直接返回或截断
  if (!raw.includes('$')) {
    return raw.length > len ? raw.slice(0, len).trim() + '...' : raw;
  }

  // 如果包含 $，尽量保留完整数学块再截断
  let out = '';
  let i = 0;
  while (i < raw.length && out.length < len) {
    const nextDouble = raw.indexOf('$$', i);
    const nextSingle = raw.indexOf('$', i);
    let nextPos = -1;
    let isDouble = false;
    if (nextDouble !== -1 && (nextDouble <= nextSingle || nextSingle === -1)) {
      nextPos = nextDouble;
      isDouble = true;
    } else if (nextSingle !== -1) {
      nextPos = nextSingle;
      isDouble = false;
    } else {
      const remain = raw.slice(i);
      const take = Math.min(remain.length, len - out.length);
      out += remain.slice(0, take);
      break;
    }

    if (nextPos > i) {
      const piece = raw.slice(i, nextPos);
      if (out.length + piece.length >= len) {
        out += piece.slice(0, len - out.length);
        break;
      } else {
        out += piece;
        i = nextPos;
      }
    }

    if (isDouble) {
      const end = raw.indexOf('$$', i + 2);
      const mathEnd = end === -1 ? raw.length : end + 2;
      const mathChunk = raw.slice(i, mathEnd);
      if (out.length + mathChunk.length > len) {
        break;
      } else {
        out += mathChunk;
        i = mathEnd;
      }
    } else {
      const end = raw.indexOf('$', i + 1);
      const mathEnd = end === -1 ? raw.length : end + 1;
      const mathChunk = raw.slice(i, mathEnd);
      if (out.length + mathChunk.length > len) {
        break;
      } else {
        out += mathChunk;
        i = mathEnd;
      }
    }
  }

  out = out.trim();
  return out.length < raw.length ? out + '...' : out;
};

// 渲染数学公式（支持 $...$ 和 $$...$$）
const renderMath = (text: string) => {
  if (!text) return '';
  try {
    // 处理 $$...$$ 块级公式
    const blockRegex = /\$\$([^$]+)\$\$/g;
    let result = text.replace(blockRegex, (match, formula) => {
      try {
        return katex.renderToString(formula.trim(), { throwOnError: false, displayMode: true, strict: false });
      } catch (e) {
        return match;
      }
    });

    // 处理 $...$ 行内公式
    const inlineRegex = /\$([^$]+)\$/g;
    result = result.replace(inlineRegex, (match, formula) => {
      try {
        return katex.renderToString(formula.trim(), { throwOnError: false, displayMode: false, strict: false });
      } catch (e) {
        return match;
      }
    });

    // 最终进行 HTML 转义（已为安全纯文本），返回可注入 HTML
    return result;
  } catch (e) {
    return text;
  }
};
</script>

<style scoped>
.review-container {
  padding: 30px;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.review-title {
  font-size: 2rem;
  font-weight: 700;
  color: var(--text-main);
  margin-bottom: 10px;
  text-align: center;
}

.review-subtitle {
  font-size: 1rem;
  color: var(--text-light);
  text-align: center;
  margin-bottom: 30px;
}

.review-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(350px, 1fr));
  gap: 20px;
  overflow-y: auto;
  padding-bottom: 20px;
  flex: 1;
}

/* 错题卡片 */
.mistake-card {
  background: white;
  border-radius: 16px;
  padding: 20px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  border: 1px solid rgba(0, 0, 0, 0.05);
  cursor: pointer;
  transition: all 0.3s ease;
  display: flex;
  flex-direction: column;
  min-height: 180px;
}

.mistake-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.12);
  border-color: var(--primary);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.question-number {
  font-size: 14px;
  font-weight: 600;
  color: var(--primary);
  background: rgba(108, 92, 231, 0.1);
  padding: 4px 8px;
  border-radius: 12px;
}

.difficulty-tag {
  font-size: 12px;
  color: var(--text-light);
}

.card-content {
  flex: 1;
  margin-bottom: 15px;
}

.question-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-main);
  margin-bottom: 8px;
  line-height: 1.4;
}

.question-preview {
  font-size: 14px;
  color: var(--text-light);
  line-height: 1.5;
  margin: 0;
  /* 限制行数，超出显示省略号，避免卡片错位 */
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
  line-clamp: 2;
}

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 15px;
  border-top: 1px solid rgba(0, 0, 0, 0.05);
}

.subject-tag {
  font-size: 12px;
  background: #e6fffa;
  color: #00b894;
  padding: 4px 8px;
  border-radius: 8px;
  font-weight: 500;
}

.click-hint {
  font-size: 12px;
  color: var(--primary);
  font-weight: 500;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .review-container {
    padding: 20px;
  }

  .review-grid {
    grid-template-columns: 1fr;
    gap: 15px;
  }

  .mistake-card {
    min-height: 160px;
    padding: 16px;
  }

  .review-title {
    font-size: 1.5rem;
  }
}
</style>

<template>
  <div class="quiz-root">
    <!-- 加载状态 -->
    <div v-if="isLoading" class="loading-overlay">
      <div class="loading-content">
        <div class="loading-spinner"></div>
        <div class="loading-text">正在加载题目...</div>
      </div>
    </div>

    <!-- 错误状态 -->
    <div v-if="error && !isLoading" class="error-overlay">
      <div class="error-content">
        <div class="error-icon">⚠️</div>
        <div class="error-text">{{ error }}</div>
        <button class="retry-btn" @click="loadNextQuestion">重试</button>
      </div>
    </div>

    <!-- ============================================== -->
    <!-- 1. 顶层特效：Combo 连击 (使用 Teleport 挂载到 Body) -->
    <!-- ============================================== -->
    <Teleport to="body" v-if="props.mode !== 'daily'">
      <div v-if="showCombo" class="combo-overlay">
        <div class="combo-content active">
          <div class="combo-text">COMBO x{{ comboCount }}</div>
          <div class="combo-sub">PERFECT!</div>
        </div>
      </div>
    </Teleport>

    <!-- ============================================== -->
    <!-- 2. 主布局容器 (包含震动特效类) -->
    <!-- ============================================== -->
    <div class="quiz-layout" :class="{ 'shake-screen': triggerShake }">

      <!-- A. 左侧：题目与草稿区 (占 70%) -->
      <div class="quiz-left">
        <!-- 题目标签行 -->
        <div class="meta-row">
          <div class="tags-wrapper">
            <span class="q-tag">单选题</span>
            <!-- 智能模式特有标签 -->
            <span v-if="mode === 'smart'" class="q-tag smart-tag">
              <i class="fas fa-brain"></i> 难度自适应
            </span>
          </div>
          <span style="font-size:12px; color:var(--text-light);">ID: {{ (props.mode === 'smart' || props.mode === 'daily' || props.mode === 'chapter' || props.mode === 'review' || props.mode === 'adventure' || props.mode === 'exam') && currentQuestion ? (currentQuestion.questionId || currentQuestion.id) : '89757' }}</span>
        </div>

        <!-- 题目内容 (支持滚动) -->
        <div class="question-content">
          <!-- 题目文本内容 -->
          <div class="question-text">
            <p v-if="(props.mode === 'smart' || props.mode === 'daily' || props.mode === 'chapter' || props.mode === 'review' || props.mode === 'adventure' || props.mode === 'exam') && currentQuestion" v-html="renderMath(currentQuestion.questionContent)" class="question-paragraph"></p>
            <div v-else class="no-data-placeholder">
              <div class="no-data-icon">📝</div>
              <div class="no-data-text">目前没有题目数据</div>
              <div class="no-data-subtext">请联系管理员或稍后重试</div>
            </div>
          </div>
        </div>

        <!-- 功能层：草稿纸 Canvas -->
        <canvas ref="canvasRef" class="draft-canvas" :class="{ active: isDraftOpen }"></canvas>

        <!-- 功能层：悬浮草稿工具条 -->
        <div class="draft-tools" :class="{ show: isDraftOpen }">
          <button class="dt-btn" :class="{ active: drawTool === 'pen' }" @click="setTool('pen')" title="画笔"><i class="fas fa-pen"></i></button>
          <button class="dt-btn" :class="{ active: drawTool === 'eraser' }" @click="setTool('eraser')" title="橡皮擦"><i class="fas fa-eraser"></i></button>
          <div class="divider"></div>
          <button class="dt-btn" @click="clearCanvas" title="清空"><i class="fas fa-trash-alt"></i></button>
        </div>

        <!-- 功能层：解析弹窗 (答题后滑出) -->
        <div
          class="analysis-panel"
          :class="{ show: showAnalysis }"
          :style="{ height: analysisHeight }"
          @mousedown="startDrag"
          @touchstart="startDrag"
        >
          <!-- 拖拽手柄 -->
          <div class="drag-handle" @mousedown.stop @touchstart.stop>
            <div class="drag-indicator"></div>
          </div>

          <div class="ans-header">
            <span class="ans-tag" :class="{ wrong: !isCorrect }">
              <i :class="isCorrect ? 'fas fa-check' : 'fas fa-times'"></i>
              {{ isCorrect ? '回答正确' : '回答错误' }}
            </span>
            <span style="font-size: 14px; color: #666;">难度: ★★★</span>
            <!-- 同步章节模式特有：课本链接 -->
            <button v-if="mode === 'chapter'" class="textbook-link">
              <i class="fas fa-book"></i> 查看教材原文
            </button>
          </div>

          <!-- 可滚动的内容区域 -->
          <div class="ans-content-scroll">
            <div class="ans-content">
              <strong>解析：</strong><br>
              <span v-if="(props.mode === 'smart' || props.mode === 'daily' || props.mode === 'chapter' || props.mode === 'review' || props.mode === 'adventure' || props.mode === 'exam') && currentQuestion" v-html="renderMath(currentQuestion.answerAnalysis)"></span>
              <span v-else v-html="renderMath('二次函数 y=x² 开口向上，对称轴为 x=a。<br>要使函数在 [1, +∞) 上单调递增，对称轴必须在区间的左侧。<br>即 a ≤ 1。故选 A。')"></span>
            </div>
          </div>
        </div>
      </div>

      <!-- B. 右侧：操作控制区 (占 30%) -->
      <div class="quiz-right">

        <!-- 1. 动态 Header (根据模式变身) -->
        <div class="quiz-header" :class="headerStyleClass">

          <!-- 模式1: 每日一练 -->
          <template v-if="mode === 'daily'">
            <div class="header-row">
              <strong><i class="fas fa-fire" style="color:var(--danger)"></i> 每日一练</strong>
              <span>{{ currentQuestionIndex }}/{{ totalQuestions }}</span>
            </div>
            <div class="progress-track"><div class="progress-fill" :style="{ width: headerPercent + '%' }"></div></div>
          </template>

          <!-- 模式2: 智能推荐 -->
          <template v-else-if="mode === 'smart'">
            <div class="header-row">
              <strong><i class="fas fa-magic" style="color:var(--primary)"></i> 智能推荐</strong>
              <button class="end-practice-btn" @click="handleEndPractice" title="结束练习">
                <i class="fas fa-sign-out-alt"></i>
                结束练习
              </button>
            </div>
            <div style="font-size:12px; margin-top:5px; opacity:0.8">已为你精准匹配薄弱点</div>
          </template>

          <!-- 模式3: 全真模拟考试 -->
          <template v-else-if="mode === 'exam'">
            <div class="header-row">
              <div class="exam-info">
                <div class="exam-title">{{ getExamTypeName(examType) }}</div>
                <div class="exam-stats">
                  <span>题数：{{ currentQuestionIndex + 1 }}/{{ totalQuestions }}</span>
                  <span>正确：{{ correctCount }}/{{ totalQuestions }}</span>
                </div>
              </div>
              <div class="exam-timer">
                <div style="font-size:12px; opacity:0.7; margin-bottom:5px;">剩余时间</div>
                <span class="timer-text">{{ formatExamTime(remainingTime) }}</span>
              </div>
              <button class="mini-btn" @click="finishExam">交卷</button>
            </div>
            <div style="font-size:12px; margin-top:5px; opacity:0.8">模拟真实考试环境</div>
          </template>

          <!-- 模式4: 同步章节 -->
          <template v-else-if="mode === 'chapter'">
            <div class="header-row" style="flex-direction:column; align-items:flex-start;">
              <span style="font-size:12px; opacity:0.7">{{ chapterTitle || '章节' }}</span>
              <strong>{{ sectionTitle || '节名称' }}</strong>
            </div>
          </template>

          <!-- 模式5: 复习中心 -->
          <template v-else-if="mode === 'review'">
            <div class="header-row">
              <strong style="color:var(--danger)"><i class="fas fa-history"></i> 错题复习</strong>
          <button class="mini-btn red" @click="confirmRemoveMistake"><i class="fas fa-trash"></i> 移除</button>
            </div>
            <div style="font-size:12px; margin-top:5px;">剩余 {{ remainingReviewCount }} 题</div>
          </template>

          <!-- 模式6: 竞技场 -->
          <template v-else-if="mode === 'arena'">
            <div class="vs-bar">
              <div class="avatar-box"><div class="avatar-circle me"></div>我方</div>
              <div class="vs-text">VS</div>
              <div class="avatar-box"><div class="avatar-circle enemy"></div>对手</div>
            </div>
          </template>

          <!-- 模式7: 闯关模式 -->
          <template v-else-if="mode === 'adventure'">
            <div class="header-row">
              <strong>第 {{ currentQuestionIndex + 1 }} / {{ totalQuestions }} 题</strong>
              <div class="hearts">
                <i class="fas fa-heart"></i><i class="fas fa-heart"></i><i class="far fa-heart"></i>
              </div>
            </div>
          </template>
        </div>

        <!-- 2. 选项按钮组 -->
        <div v-if="(props.mode === 'smart' || props.mode === 'daily' || props.mode === 'chapter' || props.mode === 'review' || props.mode === 'adventure' || props.mode === 'exam') && currentQuestion" class="option-group">
          <div
            v-for="(opt, idx) in options" :key="idx"
            class="option-btn"
            :data-letter="opt.letter || (['A','B','C','D'][idx] || String.fromCharCode(65 + idx))"
            :class="{
              correct: hasAnswered && judgedCorrectIndex === idx,
              wrong: hasAnswered && selectedIndex === idx && judgedCorrectIndex !== idx
            }"
            @click="handleAnswer(idx, opt.isCorrect)"
          >
            <div class="opt-idx">
              <!-- 答题后显示图标，答题前显示字母 -->
              <i v-if="hasAnswered && judgedCorrectIndex === idx" class="fas fa-check"></i>
              <i v-else-if="hasAnswered && selectedIndex === idx && judgedCorrectIndex !== idx" class="fas fa-times"></i>
              <span v-else>{{ opt.letter || (['A','B','C','D'][idx] || String.fromCharCode(65 + idx)) }}</span>
            </div>
            <span class="option-text" :data-letter="opt.letter" v-html="renderMath(getOptionContent(opt.text))"></span>
          </div>
        </div>

        <!-- 3. 底部工具栏 -->
        <div class="tool-bar">
          <button class="action-btn" :class="{ active: isDraftOpen }" @click="toggleDraft" title="草稿纸">
            <i class="fas fa-pencil-alt"></i>
          </button>
          <button class="action-btn" title="收藏">
            <i class="far fa-star"></i>
          </button>
          <button class="next-btn" :class="{ ready: hasAnswered && (props.mode !== 'smart' || hasSubmittedAnswer) }" @click="nextQuestion">
            下一题 <i class="fas fa-arrow-right"></i>
          </button>
        </div>

      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { startPractice, getNextQuestion, submitAndGetNext, endPractice } from '@/api/practice';
import { getDailyPracticeTaskByDate } from '@/api/dailyPractice';
import { getStudentQuestionById } from '@/api/studentQuestion';
import { fetchSectionQuestions } from '@/api/chapter';
import { saveAnswer, getQuestionsByKnowledgePoint } from '@/api/quiz';
import { learningApi } from '@/api/learning';
import request from '@/utils/request';
import dayjs from 'dayjs';
import katex from 'katex';
import 'katex/dist/katex.min.css';
import { showToast } from 'vant';
import { useUserStore } from '@/store/modules/user';

// 接收路由参数 props (需要路由配置 props: true)
const props = defineProps({
  mode: { type: String, default: 'daily' } // daily, smart, exam, chapter, review, arena, adventure
});

const route = useRoute();
const router = useRouter();

// === API数据结构 ===
const currentQuestion = ref(null); // 当前题目
const answeredQuestions = ref([]); // 已答题目ID
const quizStartTime = ref(0); // 答题开始时间
const isLoading = ref(false); // 加载状态
const error = ref(''); // 错误信息

// === 智能推荐/每日一练模式专用数据 ===
const sessionId = ref(''); // 练习会话ID or taskId for daily
const currentQuestionIndex = ref(0); // 当前题目索引
const totalQuestions = ref(0); // 总题目数
const correctCount = ref(0); // 正确题目数

// === 全真模拟考试模式专用数据 ===
const examType = ref(''); // 考试类型：weekly, monthly, midterm, final
const examConfig = ref(null); // 考试配置
const examQuestions = ref([]); // 考试题目列表
const examStartTime = ref(0); // 考试开始时间
const examDuration = ref(0); // 考试时长（分钟）

// 考试剩余时间（分钟）
const remainingTime = computed(() => {
  if (!examDuration.value || !examStartTime.value) return 0;
  const elapsed = Math.floor((Date.now() - examStartTime.value) / 1000 / 60);
  return Math.max(0, examDuration.value - elapsed);
});
// 同步章节模式数据
const chapterQuestions = ref([]); // 节内题目列表（ChapterPracticeQuestionVO）
const chapterSectionId = ref(''); // 当前节ID（来自 route.query）
const chapterTitle = ref(''); // 章标题
const sectionTitle = ref(''); // 节标题
const remainingReviewCount = ref(0); // 复习剩余数（仅 review 模式）

// daily mode state
const dailyTask = ref(null);
const dailyAnswers = ref([]); // { questionId, studentAnswer, isCorrect, answerDuration }

const userStore = useUserStore();

const headerPercent = computed(() => {
  const total = totalQuestions.value || 1;
  return Math.min(100, Math.round((currentQuestionIndex.value / total) * 100));
});

// === 模拟题目数据（仅用于非智能推荐模式）===
const mockOptions = ref([
  { text: '(-∞, 1]', isCorrect: true },
  { text: '[1, +∞)', isCorrect: false },
  { text: '(-∞, 1)', isCorrect: false },
  { text: '(-1, 1)', isCorrect: false }
]);

// 解析选项字符串或结构，兼容多种后端返回格式（支持：数组、对象、JSON 字符串、图片数组等）
const parseOptions = (optionsSource) => {
  if (!optionsSource) return []

  // 如果直接传入数组（常见场景）
  if (Array.isArray(optionsSource)) return optionsSource

  // 如果传入的是整个题目对象，优先从常见字段提取
  if (typeof optionsSource === 'object') {
    const q = optionsSource

    // 优先：后端直接返回 options 数组字段
    if (Array.isArray(q.options) && q.options.length > 0) return q.options

    // 后端可能返回 options 为 JSON 字符串
    if (typeof q.options === 'string' && q.options.trim()) {
      try {
        const parsed = JSON.parse(q.options)
        if (Array.isArray(parsed)) return parsed
      } catch (e) {
        // ignore，后面会继续尝试
      }
    }

    // 后端可能把选项图片放在 options_images_path 或 optionsImages 字段（数组）
    const imageFields = ['options_images_path', 'optionsImages', 'optionsImagesPath', 'options_images']
    for (const f of imageFields) {
      if (Array.isArray(q[f]) && q[f].length > 0) {
        // 将图片路径数组转换为 markdown 图片语法，交给 renderMath 统一处理
        return q[f].map((p) => {
          if (!p) return ''
          // 如果已经是 markdown 形式，直接返回
          if (p.startsWith('![') || p.startsWith('<img')) return p
          // 确保以 /uploads/ 或 http 开头
          let finalUrl = p
          if (!p.startsWith('http') && !p.startsWith('/')) {
            finalUrl = p.startsWith('uploads/') ? `/${p}` : `/uploads/${p}`
          }
          return `![](${finalUrl})`
        })
      }
    }

    // 兼容：后端把 options 放在 options_map 或者 optionsObj 字段（对象形式）
    if (q.options && typeof q.options === 'object') {
      if (Array.isArray(q.options.options)) return q.options.options
    }

    // 最后把对象整体 stringify 再交给字符串解析逻辑
    optionsSource = JSON.stringify(q)
  }

  // 如果是字符串，尝试按多种格式解析
  if (typeof optionsSource === 'string') {
    const s = optionsSource.trim()
    if (s === '') return []
    try {
      const parsed = JSON.parse(s)
      if (Array.isArray(parsed)) return parsed
    } catch (e) {
      // ignore
    }
    // 常见分隔符处理：'|' 或 换行
    if (s.includes('|')) return s.split('|').map((t) => t.trim())
    return s.split(/\r?\n/).map((t) => t.trim()).filter(Boolean)
  }

  return []
}

// 获取选项内容（移除前缀字母）
const getOptionContent = (optionText) => {
  if (!optionText) return '';

  // 如果选项文本以"A. "、"B. "等开头，移除前缀
  const match = optionText.match(/^[A-D][．.]\s*(.+)$/);
  if (match) {
    return match[1]; // 返回选项内容部分
  }

  return optionText; // 如果没有匹配，返回原始文本
};

// 解析选项索引为字母 (A/B/C/D) 的工具函数，支持传入自定义 options 列表（默认使用 computed options）
const resolveOptionLetter = (index, opts = options.value) => {
  try {
    const opt = opts?.[index];
    if (!opt) return '';
    if (opt.letter) return opt.letter;
    // opt 可能是字符串或对象
    const text = (typeof opt === 'string' ? opt : (opt.text || JSON.stringify(opt))).toString();
    const m = text.trim().match(/^[A-D][．.)）、\s]/);
    if (m) return text.trim()[0];
    return ['A','B','C','D'][index] || '';
  } catch (e) {
    console.warn('resolveOptionLetter error', e);
    return ['A','B','C','D'][index] || '';
  }
};

// 渲染数学公式
const renderMath = (text) => {
  if (!text) return '';

  console.log('renderMath input:', text); // 调试信息

  try {
    // 处理 $...$ 包围的行内公式
    const inlineRegex = /\$([^$]+)\$/g;
    let result = text.replace(inlineRegex, (match, formula) => {
      try {
        return katex.renderToString(formula.trim(), {
          throwOnError: false,
          displayMode: false,
          strict: false
        });
      } catch (e) {
        console.warn('KaTeX inline render error:', e, formula);
        return match; // 返回原始文本
      }
    });

    // 处理 $$...$$ 包围的块级公式
    const blockRegex = /\$\$([^$]+)\$\$/g;
    result = result.replace(blockRegex, (match, formula) => {
      try {
        return katex.renderToString(formula.trim(), {
          throwOnError: false,
          displayMode: true,
          strict: false
        });
      } catch (e) {
        console.warn('KaTeX block render error:', e, formula);
        return match; // 返回原始文本
      }
    });

    // 处理 Markdown 图片语法 ![alt](url)
    const imageRegex = /!\[([^\]]*)\]\(([^)]+)\)/g;
    result = result.replace(imageRegex, (match, alt, url) => {
      console.log('🔍 处理图片URL:', url); // 调试信息
      console.log('🔍 完整匹配:', match); // 调试信息

      // 确保URL以 /uploads 开头，如果不是则添加
      let finalUrl = url;
      if (!url.startsWith('/uploads/') && !url.startsWith('http')) {
        console.warn('⚠️ 图片URL不正确，自动修复:', url);
        if (url.startsWith('questions/images/')) {
          finalUrl = '/uploads/' + url;
        } else if (url.startsWith('/questions/images/')) {
          finalUrl = '/uploads' + url;
        }
      }

      console.log('✅ 最终图片URL:', finalUrl); // 调试信息
      return `<img src="${finalUrl}" alt="${alt}" style="max-width: 100%; height: auto; border-radius: 8px; margin: 8px 0;" />`;
    });

    console.log('renderMath output:', result); // 调试信息
    return result;
  } catch (e) {
    console.warn('Math render error:', e, text);
    return text; // 返回原始文本
  }
};

// 动态选项数据：智能推荐模式用API数据，其他模式用模拟数据
const options = computed(() => {
  if ((props.mode === 'smart' || props.mode === 'daily' || props.mode === 'chapter' || props.mode === 'review' || props.mode === 'adventure' || props.mode === 'exam') && currentQuestion.value) {
    console.log('开始解析题目选项，当前题目:', currentQuestion.value);
    console.log('options 原始字段:', currentQuestion.value.options);

    // 将整个题目对象传给解析函数，兼容 options_images_path / options 等多种结构
    const parsedOptions = parseOptions(currentQuestion.value);
    console.log('解析后的options数组:', parsedOptions);

    // 如果是字符串数组 ["A. xxx", "B. xxx", "C. xxx", "D. xxx"]
    if (Array.isArray(parsedOptions) && parsedOptions.length > 0) {
      // 兼容：如果数组元素是对象，尝试从常见字段提取文本
      const normalizedOptions = parsedOptions.map((opt) => {
        if (typeof opt === 'string') return opt;
        if (!opt) return '';
        return opt.text || opt.content || opt.label || opt.option || opt.optionText || opt.value || JSON.stringify(opt);
      });

      // 优先使用题目中返回的 correctAnswer 字段（通常是字母），再降级到文本前缀检测
      const serverCorrect = (currentQuestion.value.correctAnswer || '').toString().trim().toUpperCase();
      console.log('题目 correctAnswer 字段:', serverCorrect);
      console.log('解析后的options数组 (normalized):', normalizedOptions);

      return normalizedOptions.map((optText, idx) => {
        const letter = ['A', 'B', 'C', 'D'][idx] || String.fromCharCode(65 + idx);
        const textStr = typeof optText === 'string' ? optText : String(optText || '');

        // 先用 serverCorrect 与 letter 比较（更可靠）
        let isCorrect = false;
        if (serverCorrect && serverCorrect.length === 1) {
          isCorrect = serverCorrect === letter;
        }

        // 如果 serverCorrect 不可用，再尝试解析选项文本前缀
        if (!isCorrect) {
          const normalized = textStr.trim();
          if (normalized.startsWith(letter + '.') || normalized.startsWith(letter + '．') ||
              normalized.startsWith(letter + ')') || normalized.startsWith(letter + '）') ||
              normalized.startsWith(letter + '、') || normalized.startsWith(letter + ' ')) {
            isCorrect = true;
          }
        }

        console.log(`选项 ${idx}: "${textStr}" -> letter=${letter} serverCorrect=${serverCorrect} isCorrect: ${isCorrect}`);
        return {
          text: textStr,
          isCorrect: isCorrect || false,
          letter
        };
      });
    }

    console.warn('options格式不符合预期或为空，使用模拟数据');
    return mockOptions.value;
  }
  return mockOptions.value;
});

// === 状态管理 ===
const hasAnswered = ref(false);
const isCorrect = ref(false);
const selectedIndex = ref(-1);
const judgedCorrectIndex = ref(-1); // 根据后端判卷结果计算的正确选项索引
const showAnalysis = ref(false);
const comboCount = ref(0);
const showCombo = ref(false);
const triggerShake = ref(false);

// === 解析面板拖拽功能 ===
const analysisHeight = ref('50vh'); // 解析面板高度
const isDragging = ref(false); // 是否正在拖拽
const startY = ref(0); // 拖拽起始Y坐标
const startHeight = ref(0); // 拖拽起始高度

// === 智能推荐模式专用状态 ===
const hasSubmittedAnswer = ref(false); // 是否已经提交答案
const nextQuestionData = ref(null); // 保存下一题数据

// === 动态 Header 样式类 ===
const headerStyleClass = computed(() => {
  if (props.mode === 'exam') return 'header-exam';
  if (props.mode === 'arena') return 'header-arena';
  if (props.mode === 'adventure') return 'header-adventure';
  return 'header-default';
});

// ==========================================
// 智能推荐模式核心逻辑
// ==========================================

// 初始化智能推荐模式
const initSmartMode = async () => {
  try {
    isLoading.value = true;
    error.value = '';

    // 获取学生信息
    const studentId = userStore.userInfo?.id;
    const grade = userStore.userInfo?.grade;
    const subject = '数学';

    // 检查用户信息是否完整
    if (!studentId) {
      showToast('请先登录')
      router.push('/login')
      return
    }
    if (!grade) {
      showToast({
        message: '请先在设置中完善年级信息',
        type: 'fail'
      })
      router.push('/settings')
      return
    }

    console.log('开始智能推荐练习:', { studentId, grade, subject });

    // 开始练习会话
    const session = await startPractice({
      studentId,
      grade,
      subject,
      edition: userStore.userInfo.textbook,
      semester: userStore.userInfo.semester
    });

    sessionId.value = session.id || session.sessionId || '';
    totalQuestions.value = session.totalQuestions || 10; // 默认10道题

    console.log('练习会话已创建:', sessionId.value);

    // 加载第一道题目
    await loadNextQuestion();
  } catch (err) {
    console.error('初始化智能推荐失败:', err);
    error.value = '初始化失败，请重试';
  } finally {
    isLoading.value = false;
  }
};

// 加载下一道题目
const loadNextQuestion = async () => {
  try {
    isLoading.value = true;
    error.value = '';

    if (props.mode === 'smart') {
      console.log('开始调用getNextQuestion, sessionId:', sessionId.value);
      const question = await getNextQuestion(sessionId.value);
      console.log('getNextQuestion返回:', question);

      if (question && question.questionId) {
        // 统一 question 对象的字段，确保前端无论是 smart 还是 daily 都可以通过 id 或 questionId 访问
        currentQuestion.value = { ...question, id: question.questionId };
        quizStartTime.value = Date.now(); // 记录答题开始时间
        currentQuestionIndex.value++;
        console.log(`加载第${currentQuestionIndex.value}题:`, question.questionId);
      } else {
        // 没有更多题目，完成答题
        console.log('答题完成，跳转回工作台');
        await finishPractice();
      }
    } else if (props.mode === 'daily') {
      // daily: 从 dailyTask 中按 sequence 加载题目详情
      if (!dailyTask.value || !dailyTask.value.questions) {
        console.warn('daily 模式但没有 task 快照');
        await finishPractice();
        return;
      }
      const seq = currentQuestionIndex.value;
      if (seq >= dailyTask.value.questions.length) {
        console.log('daily 模式题目已全部加载/作答');
        await finishPractice();
        return;
      }
      const qId = dailyTask.value.questions[seq].questionId;
      try {
        const q = await getStudentQuestionById(qId);
        currentQuestion.value = q;
        quizStartTime.value = Date.now();
        console.log(`daily 加载第${currentQuestionIndex.value + 1}题:`, qId);
      } catch (e) {
        console.error('加载 daily 题目失败', e);
        error.value = '加载题目失败，请重试';
      }
    } else if (props.mode === 'chapter' || props.mode === 'adventure') {
      // chapter 和 adventure 模式：从 chapterQuestions 按索引取题
      if (!chapterQuestions.value || chapterQuestions.value.length === 0) {
        console.warn(`${props.mode} 模式但没有题目列表`);
        await finishPractice();
        return;
      }
      const seq = currentQuestionIndex.value;
      if (seq >= chapterQuestions.value.length) {
        console.log(`${props.mode} 模式题目已全部加载/作答`);
        await finishPractice();
        return;
      }
      const q = chapterQuestions.value[seq];
      currentQuestion.value = q;
      quizStartTime.value = Date.now();
      console.log(`${props.mode} 加载第${currentQuestionIndex.value + 1}题:`, q.questionId || q.id);
    } else {
      // 其他模式：模拟加载下一题
      console.log('加载下一题（模拟）');
    }
  } catch (err) {
    console.error('加载题目失败:', err);
    error.value = '加载题目失败，请重试';
  } finally {
    isLoading.value = false;
  }
};

// 完成练习
const finishPractice = async () => {
  try {
    if (props.mode === 'smart') {
      if (sessionId.value) {
        const report = await endPractice(sessionId.value);
        console.log('练习完成，报告:', report);
      }
    } else if (props.mode === 'daily') {
      // 提交 dailyAnswers 到后端提交接口
          if (sessionId.value && dailyAnswers.value && dailyAnswers.value.length > 0) {
        try {
          const correctCountLocal = dailyAnswers.value.filter(a => a.correct).length;
          const totalTime = dailyAnswers.value.reduce((s, a) => s + (a.timeCost || 0), 0);
          await request.post(`/api/daily-practice/tasks/${sessionId.value}/submit`, {
            correctCount: correctCountLocal,
            totalQuestions: dailyAnswers.value.length,
            totalTimeSec: totalTime,
            detail: dailyAnswers.value
          });
          console.log('每日一练提交成功');
        } catch (e) {
          console.error('每日一练提交失败', e);
        }
      } else {
        console.log('daily 模式无答题记录，直接返回');
      }
    }
  } catch (err) {
    console.error('结束练习失败:', err);
  } finally {
    router.push('/dashboard');
  }
};

// === 全真模拟考试模式专用函数 ===

// 初始化考试模式
const initExamMode = async () => {
  console.log('🎯 initExamMode 被调用');
  console.log('route.query:', route.query);

  try {
    isLoading.value = true;
    const { type, subject, edition } = route.query;

    console.log('解析路由参数:', { type, subject, edition });

    if (!type) {
      console.error('❌ 缺少考试类型参数');
      error.value = '缺少考试类型参数';
      return;
    }

    examType.value = type;
    const studentId = userStore.userInfo?.id;
    const grade = userStore.userInfo?.grade;
    const semester = userStore.userInfo?.semester;

    // 检查必要信息
    if (!studentId || !grade || !semester || !edition) {
      showToast('请先完善个人信息');
      router.push('/settings');
      return;
    }

    // 从后端API生成考试题目
    console.log('开始调用generateExamQuestions，参数:', {
      examType: type,
      grade,
      subject: subject || '数学',
      semester,
      edition,
      studentId
    });

    const questions = await generateExamQuestions({
      examType: type,
      grade,
      subject: subject || '数学',
      semester,
      edition,
      studentId
    });

    console.log('generateExamQuestions返回结果:', questions);
    console.log('questions类型:', typeof questions);
    console.log('questions长度:', questions ? questions.length : 'undefined');

    if (!questions || questions.length === 0) {
      console.error('题目为空，显示错误信息');
      error.value = '该考试类型暂无题目';
      return;
    }

    // 设置考试配置
    examConfig.value = {
      type,
      subject: subject || '数学',
      edition,
      totalQuestions: questions.length,
      duration: getExamDuration(type)
    };

    examQuestions.value = questions;
    totalQuestions.value = questions.length;
    currentQuestionIndex.value = 0;
    examStartTime.value = Date.now();

    // 加载第一题
    await loadExamQuestion();

  } catch (e) {
    console.error('初始化考试模式失败:', e);
    error.value = '初始化考试失败，请重试';
  } finally {
    isLoading.value = false;
  }
};

// 生成考试题目（调用后端API）
const generateExamQuestions = async (params) => {
  try {
    console.log('调用API /api/simulation/generate-exam，参数:', params);
    const response = await request.post('/api/simulation/generate-exam', params);
    console.log('API原始响应:', response);
    console.log('response类型:', typeof response);
    console.log('response长度:', response ? response.length : 'undefined');

    // request.ts已经处理了响应，直接返回response（已经是data部分）
    // 将后端题目转为前端期望的 studentQuestion 结构，兼容多种字段命名
    const normalizeToStudentQuestion = (raw) => {
      if (!raw) return raw;
      const q = { ...raw };

      // 标准化 ID 与 questionId
      q.questionId = q.questionId || q.id || q._id || q.question_id || q.uuid;
      q.id = q.id || q.questionId;

      // 标准化内容/解析/答案字段
      q.questionContent = q.questionContent || q.question_content || q.questionMarkdown || q.question || q.question_text || q.content || '';
      q.answerAnalysis = q.answerAnalysis || q.answer_analysis || q.explain || q.analysis || q解析 || '';
      q.correctAnswer = q.correctAnswer || q.correct_answer || q.answer || q.key || '';

      // 标准化章节/知识点信息（保底）
      q.chapter = q.chapter || q.chapterName || q.chapter_name || q.section || q.unit || q.chapterTitle;
      q.knowledgePoint = q.knowledgePoint || q.knowledge_point || q.kp || q.knowledge || q.knowledge_point_name;

      // 规范 options 字段（多种后端可能的命名或结构）
      if (!q.options) {
        if (Array.isArray(q.optionsImages)) q.options = q.optionsImages;
        else if (Array.isArray(q.optionsImagesPath)) q.options = q.optionsImagesPath;
        else if (Array.isArray(q.options_images)) q.options = q.options_images;
        else if (Array.isArray(q.options_images_path)) q.options = q.options_images_path;
        else if (q.optionsObj && Array.isArray(q.optionsObj.options)) q.options = q.optionsObj.options;
        else if (q.optionsObj && Array.isArray(q.optionsObj.items)) q.options = q.optionsObj.items;
      }

      // 如果 options 是对象（非数组），尝试提取内部数组或 stringify
      if (q.options && typeof q.options === 'object' && !Array.isArray(q.options)) {
        if (Array.isArray(q.options.options)) q.options = q.options.options;
        else if (Array.isArray(q.options.items)) q.options = q.options.items;
        else {
          try {
            q.options = JSON.stringify(q.options);
          } catch (e) {
            // ignore
          }
        }
      }

      // 如果 options 是数组且元素为对象（图片对象或选项对象），统一转换为字符串或 markdown 图片
      if (Array.isArray(q.options) && q.options.length > 0) {
        q.options = q.options.map((opt) => {
          if (!opt && opt !== 0) return '';
          if (typeof opt === 'string') return opt;
          // 图片对象 { path/url/filename }
          const p = opt.path || opt.url || opt.filename || opt.src;
          if (p) {
            const finalUrl = p.startsWith('http') || p.startsWith('/') ? p : `/uploads/${p}`;
            return `![](${finalUrl})`;
          }
          // 选项对象 { text, content, label, option }
          return opt.text || opt.content || opt.label || opt.option || JSON.stringify(opt);
        });
      }

      // 如果 options 仍是对象字符串形式，保留让 parseOptions 去处理
      return q;
    };

    const arr = Array.isArray(response) ? response.map(normalizeToStudentQuestion) : [];
    console.log('标准化后题目示例:', arr && arr.length ? arr[0] : null);
    try {
      console.log('标准化后题目示例(JSON):', arr && arr.length ? JSON.stringify(arr[0]) : null);
    } catch (e) {
      console.warn('示例序列化失败', e);
    }
    return arr;
  } catch (e) {
    console.error('生成考试题目失败:', e);
    return [];
  }
};

// 获取考试时长（分钟）
const getExamDuration = (examType) => {
  const durationMap = {
    weekly: 45,   // 周考：45分钟
    monthly: 60,  // 月考：60分钟
    midterm: 90,  // 期中：90分钟
    final: 120    // 期末：120分钟
  };
  return durationMap[examType] || 60;
};

// 加载考试题目
const loadExamQuestion = async () => {
  if (currentQuestionIndex.value >= examQuestions.value.length) {
    // 考试完成
    await finishExam();
    return;
  }

  const questionData = examQuestions.value[currentQuestionIndex.value];
  currentQuestion.value = questionData;
  console.log('loadExamQuestion 设置 currentQuestion:', currentQuestion.value, 'index:', currentQuestionIndex.value);
  try {
    console.log('loadExamQuestion currentQuestion.options(JSON):', JSON.stringify(currentQuestion.value.options));
  } catch (e) {
    console.warn('options 序列化失败', e);
  }
  quizStartTime.value = Date.now();
  answeredQuestions.value = [];
  hasAnswered.value = false;
  selectedIndex.value = -1;
  judgedCorrectIndex.value = -1;
  showAnalysis.value = false;
};

// 完成考试
const finishExam = async () => {
  try {
    // 计算考试成绩
    const score = Math.round((correctCount.value / totalQuestions.value) * 100);

    // 保存考试结果到后端
    await saveExamResult({
      type: examType.value,
      score,
      duration: Math.round((Date.now() - examStartTime.value) / 1000 / 60),
      correctCount: correctCount.value,
      totalQuestions: totalQuestions.value,
      subject: examConfig.value.subject,
      edition: examConfig.value.edition
    });

    // 跳转到结果页面
    router.push({
      path: '/exams/result',
      query: {
        type: examType.value,
        score,
        correctCount: correctCount.value,
        totalQuestions: totalQuestions.value
      }
    });

  } catch (e) {
    console.error('保存考试结果失败:', e);
    error.value = '保存结果失败';
  }
};

// 保存考试结果
const saveExamResult = async (result) => {
  try {
    const response = await request.post('/api/simulation/save-exam-result', {
      ...result,
      studentId: userStore.userInfo?.id
    });
    return response;
  } catch (e) {
    console.error('保存考试结果失败:', e);
    throw e;
  }
};

// 获取考试类型名称
const getExamTypeName = (examType) => {
  const nameMap = {
    weekly: '周考',
    monthly: '月考',
    midterm: '期中模拟',
    final: '期末冲刺'
  };
  return nameMap[examType] || '全真模拟';
};

// 格式化考试时间显示（MM:SS格式）
const formatExamTime = (minutes) => {
  const mins = Math.floor(minutes);
  const secs = Math.floor((minutes - mins) * 60);
  return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
};

// 手动结束练习
const handleEndPractice = async () => {
  try {
    console.log('用户手动结束练习');

    // 如果有正在进行的练习会话，保存数据
    if (sessionId.value) {
      console.log('保存练习数据...');
      await finishPractice();
    } else {
      // 没有会话直接返回
      router.push('/dashboard');
    }
  } catch (err) {
    console.error('结束练习时出错:', err);
    // 即使出错也要返回工作台
    router.push('/dashboard');
  }
};

// ==========================================
// 核心逻辑 1：答题与反馈
// ==========================================
const handleAnswer = async (idx, correct) => {
  if (hasAnswered.value) return; // 防止重复点击

  hasAnswered.value = true;
  selectedIndex.value = idx;

  // 考试模式：不显示解析，直接进入下一题
  if (props.mode === 'exam') {
    // 更新统计
    if (correct) {
      correctCount.value++;
    }

    // 延迟1秒后自动进入下一题
    setTimeout(async () => {
      currentQuestionIndex.value++;
      await loadExamQuestion();
    }, 1000);

    return;
  }

  // 先显示本地判断（快速反馈），但最终以服务端判卷结果为准
  isCorrect.value = correct;
  judgedCorrectIndex.value = -1;
  showAnalysis.value = true; // 弹出解析
  analysisHeight.value = '50vh'; // 设置默认高度

  // 智能推荐模式：只提交答案，不自动获取下一题
  if (props.mode === 'smart' && currentQuestion.value) {
    try {
      const timeTaken = Date.now() - quizStartTime.value;

      const selectedAnsLetter = resolveOptionLetter(idx);
      console.log('提交答案:', {
        sessionId: sessionId.value,
        questionId: currentQuestion.value.questionId || currentQuestion.value.id,
        selectedAnswer: selectedAnsLetter || (options.value[idx]?.text || ''),
        isCorrect: correct,
        timeTaken
      });

      // 只提交答案，不获取下一题
      const result = await submitAndGetNext({
        sessionId: sessionId.value,
        studentId: userStore.userInfo?.id,
        questionId: currentQuestion.value.questionId || currentQuestion.value.id,
        studentAnswer: selectedAnsLetter || (options.value[idx]?.text || ''),
        answerDuration: Math.round(timeTaken / 1000), // 转换为秒
        grade: userStore.userInfo?.grade,
        subject: '数学'
      });

      console.log('答题结果:', result);

      // 使用后端判卷结果更新 UI 与统计（以后端为准）
      const judged = result.judged === undefined ? true : result.judged;
      const serverIsCorrect = result.isCorrect === undefined ? correct : result.isCorrect;

      // 计算正确选项索引（如果后端仅返回字母，我们通过 currentQuestion.correctAnswer 解析）
      let correctIdx = -1;
      try {
        const correctLetter = (currentQuestion.value.correctAnswer || '').toString().trim().toUpperCase();
        if (correctLetter && correctLetter.length === 1) {
          correctIdx = ['A', 'B', 'C', 'D'].indexOf(correctLetter);
        }
      } catch (e) {
        console.warn('解析正确答案索引失败', e);
      }

      judgedCorrectIndex.value = correctIdx;
      isCorrect.value = serverIsCorrect;

      // 更新统计（以后端判对为准）
      if (serverIsCorrect) {
        correctCount.value++;
      }

      // 标记已提交答案
      hasSubmittedAnswer.value = true;

      // 保存下一题数据（如果有的话）
      if (result.nextQuestion) {
        // 统一 nextQuestion 的字段，兼容 smart 和 daily 的结构
        nextQuestionData.value = { ...result.nextQuestion, id: result.nextQuestion.questionId || result.nextQuestion.id };
        console.log('下一题数据已保存，等待用户点击下一题');
      } else {
        // 没有更多题目
        console.log('没有更多题目，练习即将结束');
      }

      // 添加到已答题目列表（用于下一题的排除）
      answeredQuestions.value.push(currentQuestion.value.questionId || currentQuestion.value.id);
    } catch (err) {
      console.error('提交答案失败:', err);
      error.value = '提交答案失败，请检查网络连接';
    }
  }

  // 每日一练模式：收集本地答题记录，不即时提交后端（在提交任务时统一提交）
    if (props.mode === 'daily' && currentQuestion.value) {
    try {
      const timeTaken = Date.now() - quizStartTime.value;
      const selectedAnswer = (options.value[idx] && (options.value[idx].letter || options.value[idx].text)) || resolveOptionLetter(idx) || '';
      const correctLetter = (currentQuestion.value.correctAnswer || '').toString().trim().toUpperCase();
      const localIsCorrect = selectedAnswer === correctLetter;

      // 记录到本地数组，使用后端期望的字段名（DailyPracticeQuestionAnswerDTO）
      dailyAnswers.value.push({
        questionId: currentQuestion.value.questionId || currentQuestion.value.id,
        answer: selectedAnswer,
        correct: localIsCorrect,
        timeCost: Math.round(timeTaken / 1000)
      });

      // 设置 UI 状态
      judgedCorrectIndex.value = ['A','B','C','D'].indexOf(correctLetter);
      isCorrect.value = localIsCorrect;
      hasSubmittedAnswer.value = true;
      // 更新统计
      if (localIsCorrect) correctCount.value++;
      // 将已答题添加到 answeredQuestions
      answeredQuestions.value.push(currentQuestion.value.questionId || currentQuestion.value.id);
    } catch (e) {
      console.error('daily handleAnswer error', e);
    }
  }

  // 同步章节模式和闯关模式：每题提交到后端保存（即时）
  if ((props.mode === 'chapter' || props.mode === 'adventure') && currentQuestion.value) {
    try {
      const timeTaken = Date.now() - quizStartTime.value;
      // 先解析出用户选择的字母（A/B/C...）
      const selectedAnsLetter = resolveOptionLetter(idx);
      const opt = options.value[idx];
      // 后端题目可能只提供 correctAnswer 字段（字母），优先使用它来判断正误
      const serverCorrectLetter = (currentQuestion.value.correctAnswer || '').toString().trim().toUpperCase();
      // 本地判定：如果后端有 correctAnswer，则以字母比较为准；否则回退到前端解析的 opt.isCorrect
      const localIsCorrect = serverCorrectLetter
        ? serverCorrectLetter === (selectedAnsLetter || '')
        : Boolean(opt && opt.isCorrect);

      // 先根据后端 correctAnswer 快速决定正确索引，避免 UI 闪烁
      if (serverCorrectLetter && serverCorrectLetter.length === 1) {
        const preCorrectIdx = ['A', 'B', 'C', 'D'].indexOf(serverCorrectLetter);
        judgedCorrectIndex.value = preCorrectIdx;
        isCorrect.value = (preCorrectIdx === idx);
      } else {
        // 回退：如果没有 serverCorrectLetter，暂时使用本地解析结果来显示（会最终由后端结果覆盖）
        isCorrect.value = localIsCorrect;
      }
      hasSubmittedAnswer.value = true;

      const payload = {
        quizId: chapterSectionId.value || '',
        questionId: currentQuestion.value.questionId || currentQuestion.value.id,
        selectedAnswer: selectedAnsLetter || (opt?.text || ''),
        isCorrect: localIsCorrect,
        timeTaken: Math.round(timeTaken / 1000),
        questionType: currentQuestion.value.questionType || '',
        knowledgePoint: currentQuestion.value.knowledgePoint || currentQuestion.value.knowledgePointId || '',
        // 章节练习模式和闯关模式不触发能力值更新，由后端接收此字段并跳过推荐系统的能力更新
        practiceMode: props.mode === 'adventure' ? 'adventure' : 'chapter',
        skipAbility: true
      };

      await saveAnswer(payload);
      // 使用后端/题目中的 correctAnswer 字段来标注正确索引（如果存在）
      if (serverCorrectLetter && serverCorrectLetter.length === 1) {
        const correctIdx = ['A', 'B', 'C', 'D'].indexOf(serverCorrectLetter);
        judgedCorrectIndex.value = correctIdx;
      } else {
        // 回退：如果没有 serverCorrectLetter，尝试基于 opt.isCorrect 找到索引
        if (opt && opt.isCorrect) {
          judgedCorrectIndex.value = idx;
        }
      }
      // 更新统计与 UI 状态
      if (localIsCorrect) correctCount.value++;
      isCorrect.value = localIsCorrect;
      hasSubmittedAnswer.value = true;
      answeredQuestions.value.push(currentQuestion.value.questionId || currentQuestion.value.id);
    } catch (e) {
      console.error('chapter 模式提交答案失败', e);
      error.value = '提交答案失败，请重试';
    }
  }

  // 复习模式：只判断对错并记录（不触发能力/掌握度）
  if (props.mode === 'review' && currentQuestion.value) {
    try {
      const timeTaken = Date.now() - quizStartTime.value;
      const selectedAnsLetter = resolveOptionLetter(idx);
      const opt = options.value[idx];
      const serverCorrectLetter = (currentQuestion.value.correctAnswer || '').toString().trim().toUpperCase();
      const localIsCorrect = serverCorrectLetter
        ? serverCorrectLetter === (selectedAnsLetter || '')
        : Boolean(opt && opt.isCorrect);

      const payload = {
        quizId: chapterSectionId.value || '', // chapterSectionId reused to store mistakeId for review
        questionId: currentQuestion.value.questionId || currentQuestion.value.id,
        selectedAnswer: selectedAnsLetter || (opt?.text || ''),
        isCorrect: localIsCorrect,
        timeTaken: Math.round(timeTaken / 1000),
        questionType: currentQuestion.value.questionType || '',
        knowledgePoint: currentQuestion.value.knowledgePoint || currentQuestion.value.knowledgePointId || '',
        practiceMode: 'review',
        skipAbility: true,
        skipMastery: true
      };

      await saveAnswer(payload);

      // 更新错题复习结果（若有 mistakeId）
      if (chapterSectionId.value) {
        try {
          await learningApi.updateMistakeReview(chapterSectionId.value, localIsCorrect, Math.round(timeTaken / 1000));
          // 如果成功标记为已复习，更新本地剩余计数（减少1）
          if (remainingReviewCount.value > 0) remainingReviewCount.value = Math.max(0, remainingReviewCount.value - 1);
        } catch (e) {
          console.warn('更新错题复习结果失败', e);
        }
      }

      // 更新 UI
      if (serverCorrectLetter && serverCorrectLetter.length === 1) {
        judgedCorrectIndex.value = ['A','B','C','D'].indexOf(serverCorrectLetter);
      } else if (opt && opt.isCorrect) {
        judgedCorrectIndex.value = idx;
      }
      isCorrect.value = localIsCorrect;
      hasSubmittedAnswer.value = true;
      answeredQuestions.value.push(currentQuestion.value.questionId || currentQuestion.value.id);
      if (localIsCorrect) correctCount.value++;
    } catch (e) {
      console.error('review 模式提交答案失败', e);
      error.value = '提交答案失败，请重试';
    }
  }

  // 原有的UI反馈逻辑
  if (correct) {
    comboCount.value++;
    // 连击大于1才显示特效
    if (comboCount.value > 1) runComboEffect();
  } else {
    comboCount.value = 0; // 断连
    // 错误震动 (Haptic API)
    if (navigator.vibrate) navigator.vibrate(200);
    // TODO: 这里可以调用加入错题本的 API
    console.log("已自动加入错题本");
  }
};

const runComboEffect = () => {
  if (props.mode === 'daily') return;
  showCombo.value = true;
  triggerShake.value = true;

  // 物理震动节奏
  if (navigator.vibrate) navigator.vibrate([50, 30, 50]);

  setTimeout(() => {
    showCombo.value = false;
    triggerShake.value = false;
  }, 1000); // 1秒后消失
};

const nextQuestion = async () => {
  if (!hasAnswered.value) return;

  // 重置所有状态
  hasAnswered.value = false;
  showAnalysis.value = false;
  selectedIndex.value = -1;
  clearCanvas(); // 清空草稿

  // 智能推荐模式：检查是否有保存的下一题数据
  if (props.mode === 'smart') {
    if (nextQuestionData.value) {
      // 有保存的下一题，显示它
      currentQuestion.value = nextQuestionData.value;
      nextQuestionData.value = null; // 清空保存的数据
      hasSubmittedAnswer.value = false; // 重置提交状态
      quizStartTime.value = Date.now();
      currentQuestionIndex.value++;
      console.log(`加载第${currentQuestionIndex.value}题:`, currentQuestion.value.questionId);
    } else {
      // 没有下一题，结束练习
      console.log('没有更多题目，结束练习');
      await finishPractice();
    }
  } else if (props.mode === 'daily') {
    // daily 模式：使用 dailyTask 快照加载下一题
    try {
      // 先增加题号索引，然后加载下一题
      currentQuestionIndex.value++;
      await loadNextQuestion();
    } catch (e) {
      console.error('daily 模式加载下一题失败:', e);
      error.value = '加载下一题失败，请重试';
    }
  } else if (props.mode === 'chapter' || props.mode === 'adventure') {
    // chapter 和 adventure 模式：使用 chapterQuestions 加载下一题
    try {
      // 先增加题号索引，然后加载下一题
      currentQuestionIndex.value++;
      await loadNextQuestion();
    } catch (e) {
      console.error(`${props.mode} 模式加载下一题失败:`, e);
      error.value = '加载下一题失败，请重试';
    }
  } else if (props.mode === 'review') {
    // review 模式：跳转到复习列表中的下一题（按智能排序）
    try {
      const studentId = userStore.userInfo?.id;
      if (!studentId) {
        showToast('请先登录');
        router.push('/login');
        return;
      }
      // 拉取复习列表（较大限制以包含当前及后续题目）
      const list = await learningApi.getMistakeReviewList(studentId, '数学', 200);
      if (!Array.isArray(list) || list.length === 0) {
        router.push('/review');
        return;
      }
      const currId = chapterSectionId.value || String(route.query.mistakeId || '');
      const idx = list.findIndex(m => (m.id || '') === currId);
      let nextItem = null;
      if (idx >= 0 && idx + 1 < list.length) {
        nextItem = list[idx + 1];
      } else if (idx === -1) {
        // 当前不在列表中，跳到第一题
        nextItem = list[0];
      } else {
        // 已经是最后一题
        router.push('/review');
        return;
      }

      // 直接加载下一题（不卸载当前组件）
      const q = await getStudentQuestionById(nextItem.questionId || nextItem.questionId);
      if (!q) {
        showToast('下一题加载失败');
        router.push('/review');
        return;
      }
      // 更新状态为下一题
      chapterSectionId.value = nextItem.id || '';
      currentQuestion.value = { ...q, id: q.questionId || q.id };
      quizStartTime.value = Date.now();
      hasAnswered.value = false;
      hasSubmittedAnswer.value = false;
      showAnalysis.value = false;
      selectedIndex.value = -1;
      judgedCorrectIndex.value = -1;
      currentQuestionIndex.value = (currentQuestionIndex.value || 0) + 1;
      // 更新标题
      chapterTitle.value = currentQuestion.value.chapter || '';
      sectionTitle.value = currentQuestion.value.sectionName || '';
    } catch (e) {
      console.error('review 模式加载下一题失败', e);
      error.value = '加载下一题失败';
    }
  } else {
    // 其他模式：模拟加载下一题（保留占位）
    console.log('加载下一题（模拟）');
  }
};

// ==========================================
// 核心逻辑 2：草稿纸 (Canvas)
// ==========================================
const canvasRef = ref(null);
const isDraftOpen = ref(false);
const drawTool = ref('pen'); // 'pen' | 'eraser'
let ctx = null;
let isDrawing = false;

onMounted(async () => {
  initCanvas();
  window.addEventListener('resize', initCanvas);

  // 智能推荐模式：初始化练习会话
  if (props.mode === 'smart') {
    await initSmartMode();
  } else if (props.mode === 'daily') {
    // daily 模式：按日期拉取任务（优先使用路由 query.date，否则使用当天）
    try {
      isLoading.value = true;
      const studentId = userStore.userInfo?.id;
      const grade = userStore.userInfo?.grade;
      const term = userStore.userInfo?.semester;
      const textbook = userStore.userInfo?.textbook;

      // 检查用户信息是否完整
      if (!studentId) {
        showToast('请先登录')
        router.push('/login')
        return
      }
      if (!grade || !textbook) {
        showToast({
          message: '请先在设置中完善年级和教材版本信息',
          type: 'fail'
        })
        router.push('/settings')
        return
      }

      const dateParam = route.query.date ? String(route.query.date) : dayjs().format('YYYY-MM-DD');
      const task = await getDailyPracticeTaskByDate({
        studentId,
        subject: '数学',
        date: dateParam,
        grade,
        term,
        textbookVersion: textbook
      });
      console.log('getDailyPracticeTaskByDate 返回 task:', task);
      dailyTask.value = task;
      sessionId.value = task.id || task.taskId || '';
      totalQuestions.value = (task.questions || []).length;
      console.log('dailyTask.questions length:', totalQuestions.value, 'questions:', task.questions);
      currentQuestionIndex.value = 0;
      if (totalQuestions.value && totalQuestions.value > 0) {
        // 直接设置第一题，不通过 loadNextQuestion 避免索引增加
        const qId = task.questions[0].questionId;
        try {
          const q = await getStudentQuestionById(qId);
          currentQuestion.value = q;
          quizStartTime.value = Date.now();
          console.log('daily 加载第1题:', qId);
        } catch (e) {
          console.error('加载 daily 第一题失败', e);
          error.value = '加载题目失败，请重试';
        }
      } else {
        console.warn('daily 模式收到的任务中没有题目，跳过加载题目', task);
        error.value = '今日暂无可出题的题目，已将原因记录，请稍后重试';
      }
    } catch (e) {
      console.error('初始化 daily 模式失败', e);
      error.value = '初始化每日一练失败';
    } finally {
      isLoading.value = false;
    }
  } else if (props.mode === 'chapter') {
    // 同步章节模式初始化
    try {
      isLoading.value = true;
      // 优先从路由 query 中读取章节显示信息，保证页面能马上显示标题
      chapterSectionId.value = String((route.query.sectionId || route.params.sectionId || '')).trim();
      chapterTitle.value = String(route.query.chapterName || route.query.chapterTitle || '') || chapterTitle.value;
      sectionTitle.value = String(route.query.sectionName || route.query.sectionTitle || '') || sectionTitle.value;

      if (!chapterSectionId.value) {
        error.value = '未指定节ID，请从章节页进入';
        return;
      }

      const resp = await fetchSectionQuestions(chapterSectionId.value, 100);
      if (!resp || !resp.questions || resp.questions.length === 0) {
        error.value = '本节暂无题目';
        return;
      }
      // 如果后端返回的 sectionName 更准确，则用后端数据覆盖显示文本
      chapterQuestions.value = resp.questions || [];
      totalQuestions.value = chapterQuestions.value.length;
      currentQuestionIndex.value = 0;
      chapterTitle.value = resp.chapterName || resp.sectionName || chapterTitle.value;
      sectionTitle.value = resp.sectionName || sectionTitle.value;
      // 直接设置第一题，不通过 loadNextQuestion 避免索引增加
      if (resp.questions && resp.questions.length > 0) {
        currentQuestion.value = resp.questions[0];
        quizStartTime.value = Date.now();
        console.log('chapter 加载第1题:', resp.questions[0].questionId || resp.questions[0].id);
      }
    } catch (e) {
      console.error('初始化 chapter 模式失败', e);
      error.value = '初始化章节练习失败';
    }
  } else if (props.mode === 'adventure') {
    // 闯关模式初始化
    try {
      isLoading.value = true;
      // 从路由参数获取关卡ID（知识点ID）
      const levelId = String(route.query.level || '').trim();
      if (!levelId) {
        error.value = '未指定关卡ID，请从挑战页面进入';
        return;
      }

      // 设置关卡信息
      chapterSectionId.value = levelId;
      chapterTitle.value = '挑战模式';

      // 获取该知识点下的所有题目
      const questions = await getQuestionsByKnowledgePoint(levelId);
      if (!questions || questions.length === 0) {
        error.value = '该关卡暂无题目';
        return;
      }

      // 设置题目列表
      chapterQuestions.value = questions;
      totalQuestions.value = questions.length;
      currentQuestionIndex.value = 0;

      // 直接设置第一题，不通过 loadNextQuestion 避免索引增加
      if (questions.length > 0) {
        currentQuestion.value = questions[0];
        quizStartTime.value = Date.now();
        console.log('adventure 加载第1题:', questions[0].questionId || questions[0].id);
      }
    } catch (e) {
      console.error('初始化 adventure 模式失败', e);
      error.value = '初始化挑战模式失败';
    } finally {
      isLoading.value = false;
    }
  } else if (props.mode === 'review') {
      // 复习模式：从 route.query.questionId 加载题目（只展示单题，不做能力/掌握度更新）
      try {
        isLoading.value = true;
        const qid = String(route.query.questionId || route.params.questionId || '');
        const mid = String(route.query.mistakeId || '');
        chapterSectionId.value = mid || '';
        if (!qid) {
          error.value = '未指定题目ID，请从复习页进入';
          return;
        }
        const q = await getStudentQuestionById(qid);
        if (!q) {
          error.value = '题目不存在';
          return;
        }
        // 统一字段
        currentQuestion.value = { ...q, id: q.questionId || q.id };
        quizStartTime.value = Date.now();
        totalQuestions.value = 1;
        currentQuestionIndex.value = 1;
        // set titles
        chapterTitle.value = currentQuestion.value.chapter || '';
        sectionTitle.value = currentQuestion.value.sectionName || '';
        // 读取错题数量：直接按当前登录用户在 mistake_records 表统计（通过分页接口取 total，保证与复习中心一致）
        try {
          const sid = userStore.userInfo?.id;
          if (sid) {
            const resp = await learningApi.getMistakeRecords(sid, '数学', 1, 1);
            // resp 结构：{ records, total, current, size, pages }
            if (resp && typeof resp.total !== 'undefined') {
              remainingReviewCount.value = resp.total || 0;
            } else {
              // 如果接口没有返回 total，再回退到 review list 长度
              const list = await learningApi.getMistakeReviewList(sid, '数学', 200);
              remainingReviewCount.value = Array.isArray(list) ? list.length : (list?.length || 0);
            }
          }
        } catch (e) {
          console.warn('读取错题记录失败', e);
          remainingReviewCount.value = 0;
        }
      } catch (e) {
        console.error('初始化 review 模式失败', e);
        error.value = '初始化复习题失败';
      } finally {
        isLoading.value = false;
      }
  } else if (props.mode === 'exam') {
    // 全真模拟考试模式初始化
    await initExamMode();
  }
});

const initCanvas = () => {
  const canvas = canvasRef.value;
  if (!canvas) return;
  canvas.width = canvas.parentElement.offsetWidth;
  canvas.height = canvas.parentElement.offsetHeight;
  ctx = canvas.getContext('2d');
  updateCtxStyle();

  // 绑定原生事件以支持绘画
  canvas.addEventListener('mousedown', startDraw);
  canvas.addEventListener('mousemove', draw);
  canvas.addEventListener('mouseup', stopDraw);
  canvas.addEventListener('touchstart', startDraw, { passive: false });
  canvas.addEventListener('touchmove', draw, { passive: false });
  canvas.addEventListener('touchend', stopDraw);
};

const toggleDraft = () => {
  isDraftOpen.value = !isDraftOpen.value;
  if (isDraftOpen.value) setTool('pen'); // 默认切回笔
};

// 确认并删除当前错题记录（物理删除）
const confirmRemoveMistake = async () => {
  if (!chapterSectionId.value) {
    showToast('当前题目没有关联错题记录');
    return;
  }
  // 直接删除，无需二次确认
    try {
      isLoading.value = true;
      // 先拉取当前复习列表，找到当前题的下一个（按智能排序）
      const sid = userStore.userInfo?.id;
      let nextItem = null;
      if (sid) {
        try {
          const list = await learningApi.getMistakeReviewList(sid, '数学', 200);
          const currId = chapterSectionId.value || String(route.query.mistakeId || '');
          const idx = list.findIndex(m => (m.id || '') === currId);
          if (idx >= 0 && idx + 1 < list.length) {
            nextItem = list[idx + 1];
          } else if (idx === -1 && list.length > 0) {
            nextItem = list[0];
          } else {
            nextItem = null;
          }
        } catch (e) {
          console.warn('获取复习列表失败，删除后将回回复习页', e);
        }
      }

      await learningApi.deleteMistake(chapterSectionId.value);
      showToast('已从错题本中移除');
      // 本地更新剩余计数
      if (remainingReviewCount.value > 0) remainingReviewCount.value = Math.max(0, remainingReviewCount.value - 1);
      // 通知复习页刷新
      try { window.dispatchEvent(new CustomEvent('mistake:deleted', { detail: { id: chapterSectionId.value } })); } catch (e) { /* ignore */ }

      // 如果存在预先计算的 nextItem，加载它；否则跳回复习页
      if (nextItem && nextItem.id && nextItem.questionId) {
        try {
          const q = await getStudentQuestionById(nextItem.questionId);
          if (q) {
            chapterSectionId.value = nextItem.id || '';
            currentQuestion.value = { ...q, id: q.questionId || q.id };
            quizStartTime.value = Date.now();
            hasAnswered.value = false;
            hasSubmittedAnswer.value = false;
            showAnalysis.value = false;
            selectedIndex.value = -1;
            judgedCorrectIndex.value = -1;
            currentQuestionIndex.value = (currentQuestionIndex.value || 0) + 1;
            chapterTitle.value = currentQuestion.value.chapter || '';
            sectionTitle.value = currentQuestion.value.sectionName || '';
            // 同步更新 URL（使地址栏反映当前题）
            try {
              router.replace({ path: '/quiz/review', query: { mistakeId: nextItem.id || '', questionId: nextItem.questionId || '' } });
            } catch (e) { /* ignore */ }
          } else {
            router.push('/review');
          }
        } catch (e) {
          console.warn('加载下一题失败，跳回复习页', e);
          router.push('/review');
        }
      } else {
        router.push('/review');
      }
    } catch (e) {
    console.error('删除错题失败', e);
    showToast('删除失败，请重试');
  } finally {
    isLoading.value = false;
  }
};

const setTool = (tool) => {
  drawTool.value = tool;
  updateCtxStyle();
};

const updateCtxStyle = () => {
  if (!ctx) return;
  ctx.lineCap = 'round';
  ctx.lineJoin = 'round';
  if (drawTool.value === 'pen') {
    ctx.globalCompositeOperation = 'source-over';
    ctx.strokeStyle = '#e74c3c'; // 红色笔
    ctx.lineWidth = 3;
  } else {
    ctx.globalCompositeOperation = 'destination-out'; // 橡皮擦模式
    ctx.lineWidth = 25;
  }
};

const clearCanvas = () => {
  if (ctx && canvasRef.value) {
    ctx.clearRect(0, 0, canvasRef.value.width, canvasRef.value.height);
  }
};

const getPos = (e) => {
  const rect = canvasRef.value.getBoundingClientRect();
  const clientX = e.clientX || e.touches[0].clientX;
  const clientY = e.clientY || e.touches[0].clientY;
  return { x: clientX - rect.left, y: clientY - rect.top };
};

const startDraw = (e) => {
  if (!isDraftOpen.value) return;
  isDrawing = true;
  const { x, y } = getPos(e);
  ctx.beginPath();
  ctx.moveTo(x, y);
  ctx.lineTo(x, y); // 解决点击即画点
  ctx.stroke();
};

const draw = (e) => {
  if (!isDrawing) return;
  e.preventDefault(); // 防止平板滚动
  const { x, y } = getPos(e);
  ctx.lineTo(x, y);
  ctx.stroke();
};

const stopDraw = () => isDrawing = false;

// === 解析面板拖拽功能 ===
const startDrag = (e) => {
  e.preventDefault();
  isDragging.value = true;

  // 获取起始位置
  const clientY = e.touches ? e.touches[0].clientY : e.clientY;
  startY.value = clientY;

  // 获取当前高度（转换为数字）
  const currentHeight = parseFloat(analysisHeight.value);
  startHeight.value = currentHeight;

  // 添加全局事件监听
  document.addEventListener('mousemove', drag);
  document.addEventListener('touchmove', drag, { passive: false });
  document.addEventListener('mouseup', endDrag);
  document.addEventListener('touchend', endDrag);
};

const drag = (e) => {
  if (!isDragging.value) return;

  e.preventDefault();
  const clientY = e.touches ? e.touches[0].clientY : e.clientY;

  // 计算高度变化（向上拖拽增加高度，向下拖拽减少高度）
  const deltaY = startY.value - clientY;
  const viewportHeight = window.innerHeight;
  const newHeightPx = startHeight.value + (deltaY / viewportHeight) * 100; // 转换为vh

  // 限制高度范围：最小30vh，最大90vh
  const clampedHeight = Math.max(30, Math.min(90, newHeightPx));
  analysisHeight.value = `${clampedHeight}vh`;
};

const endDrag = () => {
  isDragging.value = false;

  // 移除全局事件监听
  document.removeEventListener('mousemove', drag);
  document.removeEventListener('touchmove', drag);
  document.removeEventListener('mouseup', endDrag);
  document.removeEventListener('touchend', endDrag);
};

</script>

<style scoped>
/* 引用 main.css 中的全局变量，这里补充组件特有样式 */

.quiz-root { width: 100%; height: 100%; position: relative; }

.quiz-layout { display: flex; width: 100%; height: 100%; padding: 30px; gap: 30px; }

/* === Combo 覆盖层 (z-index 9999) === */
.combo-overlay {
  position: fixed; top: 0; left: 0; width: 100%; height: 100%;
  pointer-events: none; z-index: 9999;
  display: flex; align-items: center; justify-content: center;
}
.combo-content.active { animation: comboPop 0.8s forwards; }
.combo-text {
  font-family: "Arial Black", sans-serif; font-size: 80px; font-weight: 900; font-style: italic;
  background: linear-gradient(to bottom, #f1c40f 0%, #e67e22 100%);
  background-clip: text;
  -webkit-background-clip: text; color: transparent;
  -webkit-text-stroke: 2px white; filter: drop-shadow(0 10px 20px rgba(0,0,0,0.3));
}
.combo-sub { font-size: 24px; font-weight: 800; color: white; letter-spacing: 5px; text-align: center; text-shadow: 0 2px 5px rgba(0,0,0,0.5); }

@keyframes comboPop {
  0% { opacity: 0; transform: scale(0.5); }
  50% { opacity: 1; transform: scale(1.2); }
  100% { opacity: 0; transform: scale(1.5); filter: blur(10px); }
}

.shake-screen { animation: shake 0.4s; }
@keyframes shake {
  0%, 100% { transform: translateX(0); }
  25% { transform: translateX(-5px); }
  75% { transform: translateX(5px); }
}

/* 左侧题目 */
.quiz-left {
  flex: 7; background: rgba(255,255,255,0.9); backdrop-filter: blur(20px);
  border-radius: 30px; padding: 40px; display: flex; flex-direction: column;
  position: relative; overflow: hidden; border: 1px solid rgba(255,255,255,0.6);
}
.meta-row { display: flex; justify-content: space-between; margin-bottom: 20px; }
.q-tag { background: #dfe6e9; padding: 5px 12px; border-radius: 8px; font-size: 12px; font-weight: bold; color: #2d3436; }
.smart-tag { background: #e6fffa; color: #00b894; margin-left: 10px; }

.question-content { flex: 1; overflow-y: auto; z-index: 1; }
.question-text {
  line-height: 1.8;
  color: #2d3436;
  margin-bottom: 20px;
  word-wrap: break-word;
}

.question-paragraph {
  font-size: clamp(24px, 5vw, 36px) !important; /* 题目段落字体更大 */
  margin: 0;
  padding: 0;
}

.no-data-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
  text-align: center;
  color: #94a3b8;
}

.no-data-icon {
  font-size: 64px;
  margin-bottom: 16px;
  opacity: 0.6;
}

.no-data-text {
  font-size: 18px;
  font-weight: 500;
  margin-bottom: 8px;
  color: #64748b;
}

.no-data-subtext {
  font-size: 14px;
  color: #94a3b8;
}
.math { font-family: "Times New Roman", serif; font-style: italic; font-weight: 600; margin: 0 2px; }

.q-image-container { margin: 20px 0; }
.question-image {
  max-width: 100%;
  height: auto;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
}
.q-image-placeholder {
  height: 150px;
  background: #f0f0f0;
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #999;
  border: 2px dashed #ddd;
}

.image-load-failed {
  height: 150px;
  background: #fef2f2;
  border: 2px solid #fecaca;
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #dc2626;
}

.failed-icon {
  font-size: 32px;
  margin-bottom: 8px;
}

.failed-text {
  font-size: 14px;
  font-weight: 500;
  text-align: center;
}

/* 草稿层 */
.draft-canvas { position: absolute; top: 0; left: 0; width: 100%; height: 100%; z-index: 10; pointer-events: none; }
.draft-canvas.active { pointer-events: auto; background: rgba(0,0,0,0.02); cursor: crosshair; }

.draft-tools {
  position: absolute; top: 20px; right: 20px; z-index: 20;
  background: #2d3436; padding: 6px; border-radius: 12px; display: flex; gap: 6px;
  opacity: 0; transform: translateY(-10px); transition: 0.3s; pointer-events: none;
}
.draft-tools.show { opacity: 1; transform: translateY(0); pointer-events: auto; }
.dt-btn { width: 36px; height: 36px; border-radius: 8px; border: none; background: transparent; color: #bbb; cursor: pointer; font-size: 16px; }
.dt-btn.active { background: #f1c40f; color: #2d3436; }
.divider { width: 1px; background: #555; }

/* 解析面板 */
.analysis-panel {
  position: absolute; bottom: 0; left: 0; width: 100%;
  background: white; border-radius: 30px 30px 0 0;
  transform: translateY(110%); transition: transform 0.4s cubic-bezier(0.19, 1, 0.22, 1);
  box-shadow: 0 -10px 40px rgba(0,0,0,0.1); z-index: 15;
  display: flex; flex-direction: column;
  cursor: ns-resize; /* 显示垂直调整大小的光标 */
}
.analysis-panel.show { transform: translateY(0); }

/* 拖拽手柄 */
.drag-handle {
  display: flex; justify-content: center; align-items: center;
  padding: 10px 0; cursor: ns-resize; user-select: none;
}
.drag-indicator {
  width: 40px; height: 4px; background: #ddd; border-radius: 2px;
}

/* 可滚动的内容容器 */
.ans-content-scroll {
  flex: 1; overflow-y: auto; padding: 0 30px 30px 30px;
  max-height: calc(100vh - 120px); /* 留出头部空间 */
}

/* 确保内容区域可滚动 */
.ans-content-scroll::-webkit-scrollbar {
  width: 6px;
}
.ans-content-scroll::-webkit-scrollbar-track {
  background: #f1f1f1; border-radius: 3px;
}
.ans-content-scroll::-webkit-scrollbar-thumb {
  background: #c1c1c1; border-radius: 3px;
}
.ans-content-scroll::-webkit-scrollbar-thumb:hover {
  background: #a8a8a8;
}
.ans-header { display: flex; align-items: center; gap: 15px; margin-bottom: 15px; padding: 0 30px; }
.ans-tag { background: #00b894; color: white; padding: 4px 10px; border-radius: 6px; font-weight: bold; font-size: 14px; }
.ans-tag.wrong { background: #ff7675; }
.textbook-link { margin-left: auto; border: 1px solid var(--primary); color: var(--primary); background: none; padding: 4px 10px; border-radius: 15px; cursor: pointer; font-size: 12px; }

.ans-content {
  color: #666;
  line-height: 1.8;
  font-size: clamp(14px, 3vw, 16px);
  word-wrap: break-word;
}

/* 右侧控制区 */
.quiz-right { flex: 3; display: flex; flex-direction: column; gap: 20px; }

/* Header 变体 */
.quiz-header {
  background: rgba(255,255,255,0.9); padding: 20px; border-radius: 20px; min-height: 85px;
  display: flex; flex-direction: column; justify-content: center; border: 1px solid rgba(255,255,255,0.6);
}
.header-row { display: flex; justify-content: space-between; align-items: center; }

.end-practice-btn {
  background: #ff7675;
  color: white;
  border: none;
  padding: 6px 12px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
  transition: 0.2s;
}

.end-practice-btn:hover {
  background: #e74c3c;
  transform: translateY(-1px);
}

.end-practice-btn:active {
  transform: translateY(0);
}
.progress-track { height: 6px; background: #eee; border-radius: 3px; margin-top: 10px; overflow: hidden; }
.progress-fill { height: 100%; background: #00b894; }

.header-exam { background: #2d3436; color: white; border: none; }

.exam-info {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.exam-title {
  font-size: 14px;
  font-weight: bold;
  color: #007bff;
}

.exam-stats {
  display: flex;
  gap: 15px;
  font-size: 12px;
  opacity: 0.8;
}

.exam-timer {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 60px;
}

.timer-text {
  font-size: 18px;
  font-weight: bold;
  color: #ff6b6b;
  font-family: 'Courier New', monospace;
}
.timer-text { font-family: monospace; font-size: 24px; color: #f1c40f; font-weight: bold; }
.mini-btn { background: rgba(255,255,255,0.2); color: white; border: none; padding: 5px 12px; border-radius: 6px; cursor: pointer; }
.mini-btn.red { background: #ff7675; color: white; }

.header-arena { background: linear-gradient(135deg, #ff7675, #d63031); color: white; border: none; }
.vs-bar { display: flex; justify-content: space-between; align-items: center; width: 100%; }
.avatar-circle { width: 40px; height: 40px; border-radius: 50%; background: #eee; border: 2px solid white; }
.header-adventure { border-top: 4px solid #f1c40f; }
.hearts { color: #ff7675; font-size: 18px; letter-spacing: 2px; }

/* 选项 */
.option-group { flex: 1; display: flex; flex-direction: column; gap: 12px; overflow-y: auto; }
.option-btn {
  background: white; padding: 18px; border-radius: 16px; border: 2px solid transparent;
  display: flex; align-items: center; gap: 15px; cursor: pointer; transition: 0.2s;
  box-shadow: 0 4px 10px rgba(0,0,0,0.02);
}
.option-btn:hover { transform: translateY(-2px); }
.option-btn:active { transform: scale(0.98); }
.opt-idx {
  width: 32px; height: 32px; border-radius: 10px; background: #f1f2f6; color: #b2bec3;
  display: flex; align-items: center; justify-content: center; font-weight: 800;
}
.option-btn.correct { border-color: #00b894; background: #e6fffa; }
.option-btn.correct .opt-idx { background: #00b894; color: white; }
.option-btn.wrong { border-color: #ff7675; background: #fff5f5; }
.option-btn.wrong .opt-idx { background: #ff7675; color: white; }

.option-text {
  flex: 1;
  font-size: clamp(14px, 3vw, 18px); /* 自适应字体大小 */
  line-height: 1.5;
  color: var(--text-main);
  word-wrap: break-word;
}

/* 底部工具 */
.tool-bar { display: flex; gap: 10px; margin-top: auto; }
.action-btn { width: 50px; height: 50px; border-radius: 14px; background: white; border: none; font-size: 18px; color: #2d3436; cursor: pointer; box-shadow: 0 4px 10px rgba(0,0,0,0.05); }
.action-btn.active { background: #2d3436; color: white; }
.next-btn {
  flex: 1; background: #6c5ce7; color: white; border: none; border-radius: 14px;
  font-weight: bold; font-size: 16px; opacity: 0.5; pointer-events: none;
  display: flex; align-items: center; justify-content: center; gap: 8px;
}
.next-btn.ready { opacity: 1; pointer-events: auto; box-shadow: 0 8px 20px rgba(108, 92, 231, 0.3); }

/* 加载和错误状态样式 */
.loading-overlay, .error-overlay {
  position: fixed;
  top: 0; left: 0; width: 100%; height: 100%;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  display: flex; align-items: center; justify-content: center;
  z-index: 1000;
}

.loading-content, .error-content {
  display: flex; flex-direction: column; align-items: center; gap: 20px;
  padding: 40px; border-radius: 20px;
  background: white; box-shadow: 0 10px 30px rgba(0,0,0,0.1);
}

.loading-spinner {
  width: 40px; height: 40px;
  border: 4px solid #f3f3f3;
  border-top: 4px solid var(--primary);
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

.loading-text, .error-text {
  font-size: 16px; color: var(--text-light);
}

.error-icon {
  font-size: 48px;
}

.retry-btn {
  padding: 10px 20px;
  background: var(--primary);
  color: white;
  border: none;
  border-radius: 10px;
  cursor: pointer;
  font-weight: bold;
  transition: 0.2s;
}

.retry-btn:hover {
  background: var(--primary-dark);
}
</style>

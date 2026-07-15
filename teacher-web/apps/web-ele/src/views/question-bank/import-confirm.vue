<script setup lang="ts">
import type { ChapterVO } from '#/api/chapter';
import type {
  ImportRecordInfo,
  KnowledgePointTypePair,
  TempQuestionVO,
} from '#/api/import-confirm';
import type {
  KnowledgePointQuestionTypeVO,
  KnowledgePointVO,
} from '#/api/knowledge-point';

import { computed, onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import {
  ArrowLeft,
  ArrowUp,
  Check,
  Delete,
  Plus,
} from '@element-plus/icons-vue';
import { ElMessage, ElMessageBox } from 'element-plus';

import { getChaptersByKnowledgePoint } from '#/api/chapter';
import {
  batchUpdateMeta,
  confirmAndSave,
  getImportConfirmData,
  updateTempQuestion,
} from '#/api/import-confirm';
import { knowledgePointApi } from '#/api/knowledge-point';
import { questionBankApi } from '#/api/question-bank';
import FileViewer from '#/components/FileViewer.vue';
import ImageManager from '#/components/ImageManager.vue';
import MathSymbolPicker from '#/components/MathSymbolPicker.vue';
import VditorEditor from '#/components/VditorEditor.vue';
import VditorViewer from '#/components/VditorViewer.vue';

const route = useRoute();
const router = useRouter();

// 数据
const importRecord = ref<ImportRecordInfo>();
const allQuestions = ref<TempQuestionVO[]>([]);
const loading = ref(true);
const saving = ref(false);

const knowledgePointFilter = reactive({
  grade: '',
  subjectType: '',
  semester: '',
  edition: '',
});

const availableKnowledgePoints = ref<KnowledgePointVO[]>([]);
const knowledgePointLoading = ref(false);
const questionTypesMap = reactive<
  Record<string, KnowledgePointQuestionTypeVO[]>
>({});
const chapterCache = reactive<Record<string, ChapterVO[]>>({});
const batchMetaForm = reactive<{
  knowledgePointId: string;
  questionTypeId: string;
}>({
  knowledgePointId: '',
  questionTypeId: '',
});

const batchMetaLoading = ref(false);
const batchMetaCollapsed = ref(false); // 批量配置区域折叠状态，默认展开

const symbolPickerVisible = ref(false);

const gradeOptions = [
  '一年级',
  '二年级',
  '三年级',
  '四年级',
  '五年级',
  '六年级',
  '初一',
  '初二',
  '初三',
  '高一',
  '高二',
  '高三',
];
const subjectOptions = [
  '数学',
  '语文',
  '英语',
  '物理',
  '化学',
  '生物',
  '历史',
  '地理',
  '政治',
];
const semesterOptions = ['上册', '下册'];
const editionOptions = [
  '人教版',
  '苏教版',
  '北师大版',
  '沪教版',
  '浙教版',
  '冀教版',
  '鲁教版',
  '湘教版',
  '粤教版',
  '华师大版',
];

// 分页
const currentPage = ref(1);
const pageSize = 10;
const jumpPage = ref(1);

// 计算属性
const totalPages = computed(() =>
  Math.ceil(allQuestions.value.length / pageSize),
);

const currentQuestions = computed(() => {
  const start = (currentPage.value - 1) * pageSize;
  const end = start + pageSize;
  return allQuestions.value.slice(start, end);
});

const confirmedCount = computed(
  () => allQuestions.value.filter((q) => q.status === 'CONFIRMED').length,
);

const pendingCount = computed(
  () => allQuestions.value.filter((q) => q.status === 'PENDING').length,
);

const deletedCount = computed(
  () => allQuestions.value.filter((q) => q.status === 'DELETED').length,
);

const isReadOnly = computed(() => importRecord.value?.status === 'CONFIRMED');

const statusType = computed(() => {
  switch (importRecord.value?.status) {
    case 'CONFIRMED': {
      return 'success';
    }
    case 'FAILED': {
      return 'danger';
    }
    case 'PARSED': {
      return 'warning';
    }
    default: {
      return 'info';
    }
  }
});

const statusText = computed(() => {
  switch (importRecord.value?.status) {
    case 'CONFIRMED': {
      return '已确认';
    }
    case 'FAILED': {
      return '失败';
    }
    case 'PARSED': {
      return '待确认';
    }
    default: {
      return '未知';
    }
  }
});

const resetQuestionTypeCache = () => {
  Object.keys(questionTypesMap).forEach((key) => {
    delete questionTypesMap[key];
  });
};

const loadKnowledgePoints = async () => {
  if (!knowledgePointFilter.grade || !knowledgePointFilter.subjectType) {
    availableKnowledgePoints.value = [];
    return;
  }
  knowledgePointLoading.value = true;
  try {
    const params = {
      grade: knowledgePointFilter.grade,
      subjectType: knowledgePointFilter.subjectType,
      semester: knowledgePointFilter.semester || undefined,
      edition: knowledgePointFilter.edition || undefined,
    };
    const list = await knowledgePointApi.getList(params);
    availableKnowledgePoints.value = list || [];
  } catch (error) {
    console.error('加载知识点列表失败', error);
    availableKnowledgePoints.value = [];
  } finally {
    knowledgePointLoading.value = false;
  }
};

const handleKnowledgePointFilterChange = () => {
  resetQuestionTypeCache();
  Object.keys(chapterCache).forEach((key) => {
    delete chapterCache[key];
  });
  loadKnowledgePoints();
};

const loadQuestionTypes = async (knowledgePointId: string) => {
  if (!knowledgePointId) {
    return [];
  }
  if (!questionTypesMap[knowledgePointId]) {
    const list = await knowledgePointApi.getQuestionTypes(knowledgePointId);
    questionTypesMap[knowledgePointId] = list || [];
  }
  return questionTypesMap[knowledgePointId];
};

const pickBestChapter = (
  chapters: ChapterVO[],
  grade?: string,
  subjectType?: string,
  semester?: string,
) => {
  if (!chapters || chapters.length === 0) {
    return undefined;
  }
  const primary = chapters.find(
    (chapter) =>
      (!grade || chapter.grade === grade) &&
      (!subjectType || chapter.subjectType === subjectType) &&
      (!semester || !chapter.semester || chapter.semester === semester),
  );
  if (primary) {
    return primary;
  }
  const secondary = chapters.find(
    (chapter) =>
      (!grade || chapter.grade === grade) &&
      (!subjectType || chapter.subjectType === subjectType),
  );
  return secondary || chapters[0];
};

const autoFillFromKnowledgePoint = async (
  question: TempQuestionVO,
  knowledgePointId: string,
) => {
  if (!knowledgePointId) {
    question.edition = '';
    question.unit = '';
    question.chapter = '';
    return;
  }
  if (!chapterCache[knowledgePointId]) {
    try {
      const chapters = await getChaptersByKnowledgePoint(knowledgePointId);
      chapterCache[knowledgePointId] = chapters || [];
    } catch (error) {
      console.error('获取知识点所属章节失败', error);
      chapterCache[knowledgePointId] = [];
    }
  }
  const chapters = chapterCache[knowledgePointId];
  if (!chapters || chapters.length === 0) {
    return;
  }
  const best = pickBestChapter(
    chapters,
    question.grade,
    question.subjectType,
    question.semester,
  );
  if (best) {
    if (!question.semester && best.semester) {
      question.semester = best.semester;
    }
    if (best.edition) {
      question.edition = best.edition;
    }
    if (best.chapterName) {
      question.unit = best.chapterName;
    }
    if (best.name) {
      question.chapter = best.name;
    }
  }
};

const handleKnowledgePointChange = async (
  question: TempQuestionVO,
  index: number,
  knowledgePointId: string,
) => {
  if (!question.knowledgePointTypes) {
    question.knowledgePointTypes = [];
  }
  const pair = question.knowledgePointTypes[index];
  if (!pair) {
    return;
  }
  pair.questionTypeId = '';
  pair.questionTypeName = '';
  const kp = availableKnowledgePoints.value.find(
    (item) => item.id === knowledgePointId,
  );
  pair.knowledgePointName = kp?.name || '';
  // 同步题目层面的知识点名称，避免保存后显示为"未分类"
  if (pair.knowledgePointName) {
    question.knowledgePoint = pair.knowledgePointName;
  }
  await loadQuestionTypes(knowledgePointId);
  await autoFillFromKnowledgePoint(question, knowledgePointId);
};

const handleQuestionTypeChange = (
  question: TempQuestionVO,
  index: number,
  questionTypeId: string,
) => {
  if (!question.knowledgePointTypes) {
    return;
  }
  const pair = question.knowledgePointTypes[index];
  if (!pair) {
    return;
  }
  const list = questionTypesMap[pair.knowledgePointId] || [];
  const matched = list.find((item) => item.id === questionTypeId);
  pair.questionTypeName = matched?.displayName || '';
};

const applyBatchMetaToQuestions = async (targets: TempQuestionVO[]) => {
  const kp = availableKnowledgePoints.value.find(
    (item) => item.id === batchMetaForm.knowledgePointId,
  );
  const types = questionTypesMap[batchMetaForm.knowledgePointId] || [];
  const qt = types.find((item) => item.id === batchMetaForm.questionTypeId);

  for (const q of targets) {
    if (!q.knowledgePointTypes) {
      q.knowledgePointTypes = [];
    }

    const displayKpName = kp?.editionId
      ? `${kp.name} - ${kp.editionId}`
      : kp?.name || '';
    q.knowledgePoint = displayKpName;

    const newPair: KnowledgePointTypePair = {
      knowledgePointId: batchMetaForm.knowledgePointId,
      questionTypeId: batchMetaForm.questionTypeId,
      knowledgePointName: kp?.name || '',
      questionTypeName: qt?.displayName || '',
    };
    q.knowledgePointTypes = [newPair];

    // 批量设置后，同步自动填充教材版本 / 单元 / 章节等信息
    await autoFillFromKnowledgePoint(q, batchMetaForm.knowledgePointId);
  }
};

const onBatchKnowledgePointChange = async (knowledgePointId: string) => {
  batchMetaForm.questionTypeId = '';
  if (knowledgePointId) {
    await loadQuestionTypes(knowledgePointId);
  }
};

const handleBatchApplyAll = async () => {
  if (!importRecord.value) return;
  if (!batchMetaForm.knowledgePointId || !batchMetaForm.questionTypeId) {
    ElMessage.warning('请先选择统一知识点和对应题型后再应用');
    return;
  }
  try {
    batchMetaLoading.value = true;
    const kp = availableKnowledgePoints.value.find(
      (item) => item.id === batchMetaForm.knowledgePointId,
    );
    await batchUpdateMeta(importRecord.value.id, {
      questionTypeId: batchMetaForm.questionTypeId,
      questionTypeName: (
        questionTypesMap[batchMetaForm.knowledgePointId] || []
      ).find((qt) => qt.id === batchMetaForm.questionTypeId)?.displayName,
      knowledgePointIds: [batchMetaForm.knowledgePointId],
      knowledgePointNames: [kp?.name || ''],
    });

    // 本地同步更新所有题目
    await applyBatchMetaToQuestions(allQuestions.value);
    ElMessage.success('已将题型/知识点应用到全部题目');
  } catch (error: any) {
    console.error('批量应用到全部题目失败', error);
    ElMessage.error(`批量应用失败: ${error.message || '未知错误'}`);
  } finally {
    batchMetaLoading.value = false;
  }
};

const handleBatchApplyCurrentPage = async () => {
  if (!importRecord.value) return;
  if (!batchMetaForm.knowledgePointId || !batchMetaForm.questionTypeId) {
    ElMessage.warning('请先选择统一知识点和对应题型后再应用');
    return;
  }
  const targets = currentQuestions.value;
  if (!targets || targets.length === 0) {
    ElMessage.warning('当前页暂无题目');
    return;
  }
  try {
    batchMetaLoading.value = true;
    const ids = targets.map((q) => q.id);
    const kp = availableKnowledgePoints.value.find(
      (item) => item.id === batchMetaForm.knowledgePointId,
    );
    await batchUpdateMeta(importRecord.value.id, {
      tempQuestionIds: ids,
      questionTypeId: batchMetaForm.questionTypeId,
      questionTypeName: (
        questionTypesMap[batchMetaForm.knowledgePointId] || []
      ).find((qt) => qt.id === batchMetaForm.questionTypeId)?.displayName,
      knowledgePointIds: [batchMetaForm.knowledgePointId],
      knowledgePointNames: [kp?.name || ''],
    });

    await applyBatchMetaToQuestions(targets);
    ElMessage.success('已将题型/知识点应用到当前页题目');
  } catch (error: any) {
    console.error('批量应用到当前页题目失败', error);
    ElMessage.error(`批量应用失败: ${error.message || '未知错误'}`);
  } finally {
    batchMetaLoading.value = false;
  }
};

watch(
  () => knowledgePointFilter.edition,
  () => {
    if (knowledgePointFilter.grade && knowledgePointFilter.subjectType) {
      handleKnowledgePointFilterChange();
    }
  },
);

// 方法
const loadData = async () => {
  try {
    loading.value = true;
    const idParam = route.params.recordId;
    const recordId =
      typeof idParam === 'string' && idParam.trim() !== ''
        ? Number.parseInt(idParam, 10)
        : Number.NaN;

    if (!recordId || Number.isNaN(recordId)) {
      ElMessage.error('导入记录ID无效，请从导入列表重新进入该页面');
      router.push('/question-bank/import');
      return;
    }

    console.log('🔍 开始加载导入确认数据, recordId:', recordId);

    const data = await getImportConfirmData(recordId);

    console.log('✅ 获取到数据:', data);
    console.log('📋 导入记录:', data.importRecord);
    console.log('📝 题目数量:', data.questions?.length);
    console.log('📷 原始文件 URL:', data.importRecord?.originalFileUrl);
    console.log('📄 文件类型:', data.importRecord?.fileType);

    if (!data.importRecord) {
      throw new Error('未获取到导入记录信息');
    }

    if (!data.questions) {
      throw new Error('未获取到题目列表');
    }

    importRecord.value = data.importRecord;
    knowledgePointFilter.grade = data.importRecord?.grade || '';
    knowledgePointFilter.subjectType = data.importRecord?.subjectType || '';
    knowledgePointFilter.semester = data.importRecord?.semester || '';
    // ⭐ 如果导入记录中有教材版本，使用它；否则不限制，确保 AI 推荐的知识点能被加载
    knowledgePointFilter.edition = data.importRecord?.edition || '';
    await loadKnowledgePoints();

    // 确保每道题目的图片路径数组被正确初始化
    allQuestions.value = data.questions.map((q) => ({
      ...q,
      options: q.options || [],
      optionsImagesPath:
        q.optionsImagesPath || (q.options ? q.options.map(() => '') : []),
      knowledgePointTypes: q.knowledgePointTypes || [],
    }));

    // ⭐ 为所有已存在的知识点-题型组合预加载题型列表
    const knowledgePointIds = new Set<string>();
    allQuestions.value.forEach((q) => {
      if (q.knowledgePointTypes && q.knowledgePointTypes.length > 0) {
        q.knowledgePointTypes.forEach((pair) => {
          if (pair.knowledgePointId) {
            knowledgePointIds.add(pair.knowledgePointId);
          }
        });
      }
    });

    // 并行加载所有需要的题型列表
    await Promise.all(
      [...knowledgePointIds].map((kpId) => loadQuestionTypes(kpId)),
    );

    console.log('✅ 数据加载成功, 题目总数:', allQuestions.value.length);
    console.log('✅ 已预加载题型列表, 知识点数量:', knowledgePointIds.size);

    if (importRecord.value.status === 'CONFIRMED') {
      ElMessage.info('此导入记录已确认，仅可查看，不可修改');
    }
  } catch (error: any) {
    console.error('❌ 加载失败:', error);
    ElMessage.error(`加载失败: ${error.message || '未知错误'}`);
  } finally {
    loading.value = false;
  }
};

const goBack = () => {
  router.push('/question-bank/import');
};

const prevPage = () => {
  if (currentPage.value > 1) {
    currentPage.value--;
  }
};

const nextPage = () => {
  if (currentPage.value < totalPages.value) {
    currentPage.value++;
  }
};

const jumpToPage = () => {
  if (jumpPage.value >= 1 && jumpPage.value <= totalPages.value) {
    currentPage.value = jumpPage.value;
  }
};

const addOption = (question: TempQuestionVO) => {
  question.options.push('');
  if (!question.optionsImagesPath) {
    question.optionsImagesPath = [];
  }
  question.optionsImagesPath.push('');
};

const deleteOption = (question: TempQuestionVO, index: number) => {
  if (question.options.length <= 2) {
    ElMessage.warning('至少保留 2 个选项');
    return;
  }
  question.options.splice(index, 1);
  question.optionsImagesPath?.splice(index, 1);
};

const addKnowledgePointType = (question: TempQuestionVO) => {
  if (!question.knowledgePointTypes) {
    question.knowledgePointTypes = [];
  }
  question.knowledgePointTypes.push({
    knowledgePointId: '',
    questionTypeId: '',
    knowledgePointName: '',
    questionTypeName: '',
  });
};

const removeKnowledgePointType = (question: TempQuestionVO, index: number) => {
  if (!question.knowledgePointTypes) {
    return;
  }
  question.knowledgePointTypes.splice(index, 1);
};

const markAsConfirmed = (question: TempQuestionVO) => {
  question.status = 'CONFIRMED';
  ElMessage.success('已标记为确认');
};

const markAsDeleted = (question: TempQuestionVO) => {
  question.status = 'DELETED';
  ElMessage.warning('已标记为删除');
};

const restoreQuestion = (question: TempQuestionVO) => {
  question.status = 'PENDING';
  ElMessage.success('已恢复');
};

const insertSymbolIntoOption = (
  question: TempQuestionVO,
  optIndex: number,
  symbol: string,
) => {
  if (question.options[optIndex]) {
    question.options[optIndex] += symbol;
  } else {
    question.options[optIndex] = symbol;
  }
};

// 处理选项粘贴事件（支持粘贴图片）
const handleOptionPaste = async (
  event: ClipboardEvent,
  question: TempQuestionVO,
  optIndex: number,
) => {
  const items = event.clipboardData?.items;
  if (!items) return;

  // 检查是否有图片
  const imageItems: DataTransferItem[] = [];
  for (const item of items) {
    if (item && item.type.startsWith('image/')) {
      imageItems.push(item);
    }
  }

  // 如果没有图片，允许正常粘贴文本
  if (imageItems.length === 0) return;

  // 阻止默认粘贴行为（避免粘贴图片的二进制数据）
  event.preventDefault();

  console.log(
    `📋 检测到粘贴 ${imageItems.length} 张图片到选项 ${String.fromCharCode(65 + optIndex)}`,
  );

  // 上传所有图片
  for (const item of imageItems) {
    const file = item.getAsFile();
    if (!file) continue;

    // 验证文件大小
    const maxSize = 10 * 1024 * 1024; // 10MB
    if (file.size > maxSize) {
      ElMessage.error(
        `图片大小不能超过 10MB（当前：${(file.size / 1024 / 1024).toFixed(2)}MB）`,
      );
      continue;
    }

    // 验证文件类型
    if (!/image\/(jpeg|jpg|png|gif)/.test(file.type)) {
      ElMessage.error(
        `只支持 JPG、PNG 和 GIF 格式的图片（当前：${file.type}）`,
      );
      continue;
    }

    // 显示上传提示
    const loadingMsg = ElMessage.info({
      message: '正在上传图片...',
      duration: 0, // 不自动关闭
    });

    try {
      // 上传图片
      const formData = new FormData();
      formData.append('file', file);

      const result = await questionBankApi.uploadQuestionImage(formData);

      // 关闭加载提示
      loadingMsg.close();

      // 构建 Markdown 图片引用
      const markdown = `![](${result.url})`;

      // 获取当前输入框的值和光标位置
      // Element Plus 的 el-input 会传递原生事件，event.target 就是 input 元素
      const target =
        (event.target as HTMLInputElement | HTMLTextAreaElement) ||
        (event.currentTarget as HTMLInputElement | HTMLTextAreaElement);

      if (!target) {
        console.warn('无法获取输入框元素');
        return;
      }

      const start = target.selectionStart ?? 0;
      const end = target.selectionEnd ?? start;

      // 在光标位置插入 Markdown
      const currentValue = question.options[optIndex] || '';
      const newValue =
        currentValue.slice(0, Math.max(0, start)) +
        markdown +
        currentValue.slice(Math.max(0, end));
      question.options[optIndex] = newValue;

      console.log(`✅ 图片已插入到选项 ${String.fromCharCode(65 + optIndex)}`);

      // 显示成功提示
      ElMessage.success('图片上传成功');

      // 恢复光标位置（在插入的 Markdown 之后）
      // 使用 setTimeout 确保 DOM 已更新
      setTimeout(() => {
        const newCursorPos = start + markdown.length;
        if (target.setSelectionRange) {
          target.setSelectionRange(newCursorPos, newCursorPos);
          target.focus();
        }
      }, 0);
    } catch (error: any) {
      loadingMsg.close();
      console.error('❌ 图片上传失败:', error);
      ElMessage.error(`图片上传失败: ${error.message || '未知错误'}`);
    }
  }
};

const handleUploadImage = async (
  file: File,
  _questionId?: string,
  _type?: 'analysis' | 'question',
) => {
  try {
    // 验证文件大小
    const maxSize = 10 * 1024 * 1024; // 10MB
    if (file.size > maxSize) {
      throw new Error(
        `图片大小不能超过 10MB（当前：${(file.size / 1024 / 1024).toFixed(2)}MB）`,
      );
    }

    // 验证文件类型
    if (!/image\/(jpeg|jpg|png|gif)/.test(file.type)) {
      throw new Error(`不支持的图片格式：${file.type}`);
    }

    // 上传图片
    const formData = new FormData();
    formData.append('file', file);
    const result = await questionBankApi.uploadQuestionImage(formData);

    console.log('🖼️ 图片上传成功，URL:', result.url);

    // 直接返回相对路径（Vite 会自动代理到后端）
    return result.url;
  } catch (error: any) {
    console.error('❌ 图片上传失败:', error);
    ElMessage.error(`图片上传失败: ${error.message || '未知错误'}`);
    throw error;
  }
};

const saveDraft = async () => {
  try {
    console.log(`📝 开始保存 ${allQuestions.value.length} 道题目的草稿`);
    // 保存所有修改到临时表
    let savedCount = 0;
    for (const question of allQuestions.value) {
      console.log(`  保存题目 ${question.id}, 状态: ${question.status}`);
      await updateTempQuestion(importRecord.value!.id, question.id, question);
      savedCount++;
    }
    console.log(`✅ 草稿保存完成，共保存 ${savedCount} 道题目`);
    ElMessage.success('草稿保存成功');
  } catch (error: any) {
    console.error('❌ 草稿保存失败:', error);
    ElMessage.error(`保存失败: ${error.message || '未知错误'}`);
    throw error; // 重新抛出错误，让上层知道保存失败了
  }
};

const confirmAll = async () => {
  try {
    // 自动将所有待确认的题目标记为确认
    const pendingQuestions = allQuestions.value.filter(
      (q) => q.status === 'PENDING',
    );
    if (pendingQuestions.length > 0) {
      await ElMessageBox.confirm(
        `检测到 ${pendingQuestions.length} 道待确认题目，将自动标记为确认并保存。确认保存 ${confirmedCount.value + pendingQuestions.length} 道题目到正式题库？删除 ${deletedCount.value} 道题目？`,
        '确认操作',
        {
          confirmButtonText: '确认',
          cancelButtonText: '取消',
          type: 'warning',
        },
      );

      // 自动标记所有待确认题目为已确认
      console.log(
        '🔄 自动标记待确认题目为已确认，数量:',
        pendingQuestions.length,
      );
      pendingQuestions.forEach((q) => {
        console.log(`  - 题目 ${q.id}: PENDING → CONFIRMED`);
        q.status = 'CONFIRMED';
      });
    } else {
      await ElMessageBox.confirm(
        `确认保存 ${confirmedCount.value} 道题目到正式题库？删除 ${deletedCount.value} 道题目？`,
        '确认操作',
        {
          confirmButtonText: '确认',
          cancelButtonText: '取消',
          type: 'warning',
        },
      );
    }

    saving.value = true;

    // 先保存所有修改（包括刚才自动标记的状态）
    console.log('💾 开始保存草稿，题目总数:', allQuestions.value.length);
    console.log(
      '   其中 CONFIRMED:',
      allQuestions.value.filter((q) => q.status === 'CONFIRMED').length,
    );
    console.log(
      '   其中 DELETED:',
      allQuestions.value.filter((q) => q.status === 'DELETED').length,
    );
    console.log(
      '   其中 PENDING:',
      allQuestions.value.filter((q) => q.status === 'PENDING').length,
    );

    await saveDraft();
    console.log('✅ 草稿保存完成');

    // 批量确认并保存
    console.log('📤 开始批量确认并保存到正式题库');
    const result = await confirmAndSave(importRecord.value!.id);
    console.log('✅ 保存完成:', result);

    ElMessage.success(
      `成功保存 ${result.savedCount} 道题目，删除 ${result.deletedCount} 道题目`,
    );

    // 重新加载数据，页面会自动变为只读模式
    await loadData();
  } catch (error: any) {
    console.error('❌ 确认保存失败:', error);
    if (error !== 'cancel') {
      ElMessage.error(`保存失败: ${error.message || '未知错误'}`);
    }
  } finally {
    saving.value = false;
  }
};

onMounted(() => {
  loadData();
});
</script>

<template>
  <div class="import-confirm-page">
    <!-- 顶部标题栏 -->
    <div class="page-header">
      <el-button :icon="ArrowLeft" @click="goBack">返回列表</el-button>
      <div class="header-info">
        <h2>{{ importRecord?.fileName }}</h2>
        <el-tag :type="statusType">{{ statusText }}</el-tag>
      </div>
      <div class="header-stats">
        <span>总数: {{ importRecord?.totalQuestions || 0 }}</span>
        <span>已确认: {{ confirmedCount }}</span>
        <span>待确认: {{ pendingCount }}</span>
        <span>已删除: {{ deletedCount }}</span>
      </div>
    </div>

    <!-- 主内容区 - 左右分屏 -->
    <div class="main-content">
      <!-- 左侧：原始文件 -->
      <div class="left-panel">
        <div class="panel-title">📷 原始文件</div>
        <FileViewer
          v-if="importRecord?.originalFileUrl"
          :file-url="importRecord.originalFileUrl"
          :file-type="importRecord.fileType"
        />
        <el-empty v-else description="暂无原始文件" />
      </div>

      <!-- 右侧：题目列表 -->
      <div class="right-panel">
        <div class="panel-title">
          📝 题目列表（第 {{ currentPage }}/{{ totalPages }} 页）
        </div>

        <!-- 批量配置题型/知识点 -->
        <div class="batch-meta-card" v-if="!isReadOnly">
          <el-card shadow="never">
            <template #header>
              <div
                class="batch-meta-header"
                @click="batchMetaCollapsed = !batchMetaCollapsed"
                style="cursor: pointer"
              >
                <div class="batch-meta-title">
                  <el-icon
                    :style="{
                      transform: batchMetaCollapsed
                        ? 'rotate(0deg)'
                        : 'rotate(180deg)',
                      transition: 'transform 0.3s',
                    }"
                  >
                    <ArrowUp />
                  </el-icon>
                  <span>批量配置题型 / 知识点</span>
                </div>
                <span class="batch-meta-tip"
                  >适用于整套卷子题型、知识点统一或部分题目同属一个专题</span
                >
              </div>
            </template>
            <el-form
              v-show="!batchMetaCollapsed"
              :inline="true"
              label-width="80px"
              class="batch-meta-form"
            >
              <el-form-item label="统一知识点">
                <el-select
                  v-model="batchMetaForm.knowledgePointId"
                  placeholder="请选择知识点"
                  clearable
                  filterable
                  style="width: 260px"
                  @change="(val: string) => onBatchKnowledgePointChange(val)"
                >
                  <el-option
                    v-for="kp in availableKnowledgePoints"
                    :key="kp.id"
                    :label="
                      kp.editionId ? `${kp.name} - ${kp.editionId}` : kp.name
                    "
                    :value="kp.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="统一题型">
                <el-select
                  v-model="batchMetaForm.questionTypeId"
                  placeholder="请选择题型"
                  clearable
                  filterable
                  style="width: 220px"
                >
                  <el-option
                    v-for="qt in questionTypesMap[
                      batchMetaForm.knowledgePointId
                    ] || []"
                    :key="qt.id"
                    :label="qt.displayName"
                    :value="qt.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item>
                <el-button
                  type="primary"
                  :loading="batchMetaLoading"
                  @click="handleBatchApplyAll"
                >
                  应用到全部题目
                </el-button>
                <el-button
                  type="success"
                  :loading="batchMetaLoading"
                  @click="handleBatchApplyCurrentPage"
                  style="margin-left: 8px"
                >
                  应用到当前页题目
                </el-button>
              </el-form-item>
            </el-form>
          </el-card>
        </div>

        <div class="kp-filter-bar">
          <div class="kp-filter-summary">
            <el-tag size="small" type="warning">
              年级：{{ knowledgePointFilter.grade || '未指定' }}
            </el-tag>
            <el-tag size="small" type="success" style="margin-left: 8px">
              学科：{{ knowledgePointFilter.subjectType || '未指定' }}
            </el-tag>
            <el-tag size="small" type="info" style="margin-left: 8px">
              学期：{{ knowledgePointFilter.semester || '全部' }}
            </el-tag>
          </div>
          <el-form inline size="small" class="kp-filter-form">
            <el-form-item label="教材版本">
              <el-select
                v-model="knowledgePointFilter.edition"
                placeholder="全部版本"
                clearable
              >
                <el-option
                  v-for="edition in editionOptions"
                  :key="edition"
                  :label="edition"
                  :value="edition"
                />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button
                size="small"
                type="primary"
                @click="handleKnowledgePointFilterChange"
              >
                重新加载知识点
              </el-button>
            </el-form-item>
          </el-form>
        </div>

        <!-- 题目编辑区域 -->
        <div v-if="currentQuestions.length > 0" class="questions-container">
          <div
            v-for="(question, index) in currentQuestions"
            :key="question.id"
            class="question-card"
          >
            <div class="question-header">
              <span class="question-number"
                >题目 {{ (currentPage - 1) * pageSize + index + 1 }}</span
              >
              <el-tag
                :type="
                  question.status === 'CONFIRMED'
                    ? 'success'
                    : question.status === 'DELETED'
                      ? 'danger'
                      : 'info'
                "
              >
                {{
                  question.status === 'CONFIRMED'
                    ? '已确认'
                    : question.status === 'DELETED'
                      ? '已删除'
                      : '待确认'
                }}
              </el-tag>
            </div>

            <!-- 题目基础属性 -->
            <div class="form-section">
              <label>题目属性：</label>
              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="年级">
                    <el-select
                      v-model="question.grade"
                      placeholder="请选择年级"
                      style="width: 100%"
                    >
                      <el-option
                        v-for="item in gradeOptions"
                        :key="item"
                        :label="item"
                        :value="item"
                      />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="学科">
                    <el-select
                      v-model="question.subjectType"
                      placeholder="请选择学科"
                      style="width: 100%"
                    >
                      <el-option
                        v-for="item in subjectOptions"
                        :key="item"
                        :label="item"
                        :value="item"
                      />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="学期">
                    <el-select
                      v-model="question.semester"
                      placeholder="请选择学期"
                      clearable
                      style="width: 100%"
                    >
                      <el-option
                        v-for="item in semesterOptions"
                        :key="item"
                        :label="item"
                        :value="item"
                      />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20" style="margin-top: 10px">
                <el-col :span="8">
                  <el-form-item label="教材版本">
                    <el-input
                      v-model="question.edition"
                      placeholder="请输入教材版本"
                    />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="单元">
                    <el-input
                      v-model="question.unit"
                      placeholder="请输入单元"
                    />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="章节">
                    <el-input
                      v-model="question.chapter"
                      placeholder="请输入章节"
                    />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <!-- 知识点-题型组合 -->
            <div class="form-section">
              <label>知识点-题型组合：</label>
              <el-table
                :data="question.knowledgePointTypes"
                border
                style="width: 100%; margin-bottom: 10px"
                max-height="240"
              >
                <el-table-column label="知识点" min-width="240">
                  <template #default="{ row, $index }">
                    <el-select
                      v-model="row.knowledgePointId"
                      placeholder="请选择知识点"
                      clearable
                      filterable
                      style="width: 100%"
                      :disabled="isReadOnly"
                      :loading="knowledgePointLoading"
                      @change="
                        (val: string) =>
                          handleKnowledgePointChange(question, $index, val)
                      "
                    >
                      <el-option
                        v-for="kp in availableKnowledgePoints"
                        :key="kp.id"
                        :label="`${kp.name}${kp.editionId ? ` - ${kp.editionId}` : ''}`"
                        :value="kp.id"
                      />
                    </el-select>
                    <!-- 如果选项列表中没有匹配项，显示后端返回的名称 -->
                    <div
                      v-if="
                        row.knowledgePointId &&
                        !availableKnowledgePoints.find(
                          (kp) => kp.id === row.knowledgePointId,
                        ) &&
                        row.knowledgePointName
                      "
                      style="margin-top: 4px; font-size: 12px; color: #909399"
                    >
                      <el-tag size="small" type="info">
                        AI推荐: {{ row.knowledgePointName }}
                      </el-tag>
                    </div>
                  </template>
                </el-table-column>
                <el-table-column label="题型" min-width="220">
                  <template #default="{ row, $index }">
                    <el-select
                      v-model="row.questionTypeId"
                      placeholder="请选择题型"
                      clearable
                      filterable
                      style="width: 100%"
                      :disabled="isReadOnly || !row.knowledgePointId"
                      @change="
                        (val: string) =>
                          handleQuestionTypeChange(question, $index, val)
                      "
                    >
                      <el-option
                        v-for="qt in questionTypesMap[row.knowledgePointId] ||
                        []"
                        :key="qt.id"
                        :label="qt.displayName"
                        :value="qt.id"
                      />
                    </el-select>
                    <!-- 如果选项列表中没有匹配项，显示后端返回的名称 -->
                    <div
                      v-if="
                        row.questionTypeId &&
                        row.knowledgePointId &&
                        (!questionTypesMap[row.knowledgePointId] ||
                          !questionTypesMap[row.knowledgePointId]?.find(
                            (qt) => qt.id === row.questionTypeId,
                          )) &&
                        row.questionTypeName
                      "
                      style="margin-top: 4px; font-size: 12px; color: #909399"
                    >
                      <el-tag size="small" type="info">
                        AI推荐: {{ row.questionTypeName }}
                      </el-tag>
                    </div>
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="80" align="center">
                  <template #default="{ $index }">
                    <el-button
                      v-if="!isReadOnly"
                      type="danger"
                      size="small"
                      :icon="Delete"
                      circle
                      @click="removeKnowledgePointType(question, $index)"
                    />
                  </template>
                </el-table-column>
              </el-table>
              <el-button
                v-if="!isReadOnly"
                type="primary"
                :icon="Plus"
                size="small"
                @click="addKnowledgePointType(question)"
              >
                添加知识点-题型
              </el-button>
              <div
                class="form-tip"
                style="margin-top: 8px; font-size: 12px; color: #909399"
              >
                💡
                提示：一道题目可以关联多个知识点（支持不同教材版本），保存时会自动写入题目-知识点-题型关联表。
              </div>
            </div>

            <!-- 题目内容 -->
            <div class="form-section">
              <label>题目内容：</label>
              <VditorEditor
                v-model="question.questionContent"
                :disabled="isReadOnly"
                :upload-image="
                  (file: File) =>
                    handleUploadImage(file, question.id, 'question')
                "
              />
            </div>

            <!-- 选项 -->
            <div class="form-section">
              <label>选项：</label>
              <div
                v-for="(option, optIndex) in question.options"
                :key="optIndex"
                class="option-item"
              >
                <span class="option-label"
                  >{{ String.fromCharCode(65 + optIndex) }}.</span
                >
                <el-input
                  v-model="question.options[optIndex]"
                  :disabled="isReadOnly"
                  placeholder="请输入选项内容"
                  @blur="() => {}"
                  @paste="
                    (e: ClipboardEvent) =>
                      handleOptionPaste(e, question, optIndex)
                  "
                />
                <div class="option-preview">
                  <VditorViewer :content="option" />
                </div>
                <ImageManager
                  v-if="
                    !isReadOnly &&
                    question.optionsImagesPath &&
                    question.optionsImagesPath[optIndex] !== undefined
                  "
                  v-model="question.optionsImagesPath[optIndex]!"
                  :max-count="1"
                />
                <MathSymbolPicker
                  v-if="!isReadOnly"
                  v-model="symbolPickerVisible"
                  @insert="
                    (symbol: string) =>
                      insertSymbolIntoOption(question, optIndex, symbol)
                  "
                />
                <el-button
                  v-if="!isReadOnly && question.options.length > 2"
                  type="danger"
                  :icon="Delete"
                  @click="deleteOption(question, optIndex)"
                >
                  删除
                </el-button>
              </div>
              <el-button
                v-if="!isReadOnly"
                type="primary"
                :icon="Plus"
                @click="addOption(question)"
              >
                添加选项
              </el-button>
            </div>

            <!-- 正确答案 -->
            <div class="form-section">
              <label>正确答案：</label>
              <el-select
                v-model="question.correctAnswer"
                :disabled="isReadOnly"
                placeholder="请选择正确答案"
              >
                <el-option
                  v-for="(_, optIndex) in question.options"
                  :key="optIndex"
                  :label="String.fromCharCode(65 + optIndex)"
                  :value="String.fromCharCode(65 + optIndex)"
                />
              </el-select>
            </div>

            <!-- 答案解析 -->
            <div class="form-section">
              <label>答案解析：</label>
              <VditorEditor
                v-model="question.answerAnalysis"
                :disabled="isReadOnly"
                :upload-image="
                  (file: File) =>
                    handleUploadImage(file, question.id, 'analysis')
                "
              />
            </div>

            <!-- 操作按钮 -->
            <div v-if="!isReadOnly" class="question-actions">
              <el-button
                v-if="question.status !== 'DELETED'"
                type="danger"
                :icon="Delete"
                @click="markAsDeleted(question)"
              >
                删除此题
              </el-button>
              <el-button
                v-if="question.status === 'DELETED'"
                type="warning"
                @click="restoreQuestion(question)"
              >
                恢复此题
              </el-button>
              <el-button
                v-if="question.status !== 'CONFIRMED'"
                type="success"
                :icon="Check"
                @click="markAsConfirmed(question)"
              >
                标记为确认
              </el-button>
            </div>
          </div>
        </div>

        <el-empty v-else description="暂无题目" />

        <!-- 分页导航 -->
        <div class="pagination-bar">
          <el-button :disabled="currentPage <= 1" @click="prevPage">
            上一页
          </el-button>
          <span>第 {{ currentPage }} / {{ totalPages }} 页</span>
          <el-button :disabled="currentPage >= totalPages" @click="nextPage">
            下一页
          </el-button>
          <el-input-number
            v-model="jumpPage"
            :min="1"
            :max="Math.max(1, totalPages)"
            style="width: 120px; margin-left: 10px"
          />
          <el-button @click="jumpToPage">跳转</el-button>
        </div>
      </div>
    </div>

    <!-- 底部操作栏 -->
    <div class="footer-actions">
      <div class="stats-summary">
        <span>已确认: {{ confirmedCount }}</span>
        <span>待确认: {{ pendingCount }}</span>
        <span>已删除: {{ deletedCount }}</span>
      </div>
      <div class="action-buttons">
        <el-button v-if="!isReadOnly" @click="saveDraft">保存草稿</el-button>
        <el-button
          v-if="!isReadOnly"
          type="primary"
          :loading="saving"
          @click="confirmAll"
        >
          确认全部并保存
        </el-button>
        <el-button v-if="isReadOnly" type="primary" @click="goBack">
          返回列表
        </el-button>
      </div>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.import-confirm-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #f5f5f5;

  .page-header {
    display: flex;
    gap: 20px;
    align-items: center;
    padding: 15px 20px;
    background: white;
    border-bottom: 1px solid #e0e0e0;

    .header-info {
      display: flex;
      flex: 1;
      gap: 15px;
      align-items: center;

      h2 {
        margin: 0;
        font-size: 18px;
        font-weight: 600;
      }
    }

    .header-stats {
      display: flex;
      gap: 20px;
      font-size: 14px;
      color: #666;
    }
  }

  .main-content {
    display: flex;
    flex: 1;
    gap: 10px;
    padding: 10px;
    overflow: hidden;

    .left-panel,
    .right-panel {
      display: flex;
      flex-direction: column;
      overflow: hidden;
      background: white;
      border-radius: 8px;
    }

    .left-panel {
      width: 40%;
      min-width: 450px;
    }

    .right-panel {
      width: 60%;
      min-width: 550px;

      .batch-meta-card {
        padding: 10px 20px 0;

        .batch-meta-header {
          display: flex;
          align-items: center;
          justify-content: space-between;
          font-size: 14px;
          user-select: none;

          .batch-meta-title {
            display: flex;
            gap: 8px;
            align-items: center;
            font-weight: 600;
          }

          .batch-meta-tip {
            font-size: 12px;
            color: #909399;
          }
        }

        .batch-meta-form {
          .el-form-item {
            margin-right: 16px;
            margin-bottom: 8px;
          }
        }
      }

      .kp-filter-bar {
        display: flex;
        flex-direction: column;
        gap: 6px;
        padding: 15px 20px 0;

        .kp-filter-summary {
          display: flex;
          flex-wrap: wrap;
          gap: 6px;
        }
      }
    }

    .panel-title {
      padding: 15px 20px;
      font-size: 16px;
      font-weight: 600;
      border-bottom: 1px solid #e0e0e0;
    }

    .questions-container {
      flex: 1;
      padding: 20px;
      overflow-y: auto;

      .question-card {
        padding: 20px;
        margin-bottom: 20px;
        background: #f9f9f9;
        border-radius: 8px;

        .question-header {
          display: flex;
          align-items: center;
          justify-content: space-between;
          margin-bottom: 15px;

          .question-number {
            font-size: 16px;
            font-weight: 600;
          }
        }

        .form-section {
          margin-bottom: 20px;

          label {
            display: block;
            margin-bottom: 8px;
            font-weight: 600;
            color: #333;
          }

          .option-item {
            display: flex;
            gap: 10px;
            align-items: flex-start;
            padding: 15px;
            margin-bottom: 15px;
            background: white;
            border-radius: 6px;

            .option-label {
              min-width: 30px;
              padding-top: 8px;
              font-size: 16px;
              font-weight: 600;
              color: #333;
            }

            .el-input {
              flex: 1;
            }

            .option-preview {
              flex: 1;
              min-height: 40px;
              padding: 8px 12px;
              background: #fafafa;
              border: 1px solid #e0e0e0;
              border-radius: 4px;
            }
          }
        }

        .question-actions {
          display: flex;
          gap: 10px;
          justify-content: flex-end;
          padding-top: 15px;
          border-top: 1px solid #e0e0e0;
        }
      }
    }

    .pagination-bar {
      display: flex;
      gap: 15px;
      align-items: center;
      justify-content: center;
      padding: 15px 20px;
      border-top: 1px solid #e0e0e0;
    }
  }

  .footer-actions {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 15px 20px;
    background: white;
    border-top: 1px solid #e0e0e0;

    .stats-summary {
      display: flex;
      gap: 20px;
      font-size: 14px;
      color: #666;
    }

    .action-buttons {
      display: flex;
      gap: 10px;
    }
  }
}
</style>

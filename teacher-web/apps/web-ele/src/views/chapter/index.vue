<script setup lang="ts">
import type {
  ChapterCreateDTO,
  ChapterUpdateDTO,
  ChapterVO,
  SectionCreateDTO,
  SectionUpdateDTO,
} from '#/api/chapter';

import { onMounted, reactive, ref } from 'vue';

import {
  Connection,
  Delete,
  Edit,
  Plus,
  Refresh,
  Search,
} from '@element-plus/icons-vue';
import { ElMessage, ElMessageBox } from 'element-plus';

import {
  addKnowledgePointsToChapter,
  batchCreateSections,
  createChapter,
  deleteChapter,
  getAvailableKnowledgePoints,
  getChapterById,
  getChapterList,
  removeKnowledgePointFromChapter,
  updateChapter,
  updateSection,
} from '#/api/chapter';

type Nullable<T> = null | T;

const searchForm = reactive({
  grade: '',
  subjectType: '',
  semester: '',
  edition: '',
  keyword: '',
});

const chapterList = ref<ChapterVO[]>([]);
const loading = ref(false);
const chapterDetailMap = reactive<Record<string, ChapterVO>>({});

const dialogVisible = ref(false);
const dialogTitle = ref('新增章节');
const isEdit = ref(false);
const formRef = ref();
const submitting = ref(false);

const form = reactive<ChapterCreateDTO & { id?: string }>({
  chapterName: '',
  grade: '',
  subjectType: '',
  semester: '',
  edition: '',
  chapterNumber: '',
  overview: '',
  sortOrder: undefined,
  isEnabled: true,
  startDate: null,
  endDate: null,
});

const chapterNumberValue = ref<null | number>(null);

const handleChapterNumberChange = (value: null | number) => {
  form.chapterNumber = value !== null && value > 0 ? `第${value}章` : '';
};

const formRules = {
  chapterName: [{ required: true, message: '请输入章名称', trigger: 'blur' }],
  grade: [{ required: true, message: '请选择年级', trigger: 'change' }],
  subjectType: [{ required: true, message: '请选择学科', trigger: 'change' }],
  semester: [{ required: true, message: '请选择学期', trigger: 'change' }],
};

const knowledgePointDialogVisible = ref(false);
const currentNode = ref<Nullable<ChapterVO>>(null);
const availableKnowledgePoints = ref<any[]>([]);
const kpLoading = ref(false);
const kpSearchKeyword = ref('');
const selectedKnowledgePointIds = ref<string[]>([]);
const kpSubmitting = ref(false);

const sectionDraftMap = reactive<Record<string, SectionCreateDTO[]>>({});
const sectionSubmittingMap = reactive<Record<string, boolean>>({});

const sectionEditDialogVisible = ref(false);
const sectionEditFormRef = ref();
const sectionEditSubmitting = ref(false);
const sectionEditTargetId = ref<null | string>(null);
const sectionEditParentId = ref<null | string>(null);
const sectionEditForm = reactive<SectionUpdateDTO>({
  sectionName: '',
  sectionNumber: '',
  overview: '',
  isEnabled: true,
  parentId: '',
  startDate: null,
  endDate: null,
});

const sectionEditRules = {
  sectionName: [{ required: true, message: '请输入节名称', trigger: 'blur' }],
};

const createEmptySectionDraft = (): SectionCreateDTO => ({
  sectionName: '',
  sectionNumber: '',
  overview: '',
  isEnabled: true,
  knowledgePointIds: [],
  startDate: null,
  endDate: null,
});

const ensureSectionDrafts = (chapterId: string) => {
  if (!sectionDraftMap[chapterId] || sectionDraftMap[chapterId].length === 0) {
    sectionDraftMap[chapterId] = [createEmptySectionDraft()];
  }
  return sectionDraftMap[chapterId];
};

const getSectionDrafts = (chapterId: string) => ensureSectionDrafts(chapterId);

const addSectionDraft = (chapterId: string) => {
  ensureSectionDrafts(chapterId).push(createEmptySectionDraft());
};

const removeSectionDraft = (chapterId: string, index: number) => {
  const drafts = ensureSectionDrafts(chapterId);
  if (drafts.length === 1) {
    drafts[0] = createEmptySectionDraft();
    return;
  }
  drafts.splice(index, 1);
};

const isSectionSubmitting = (chapterId: string) =>
  sectionSubmittingMap[chapterId] === true;

const getSectionOrderValue = (sectionNumber?: null | string) => {
  const digits = sectionNumber?.replace(/\D/g, '');
  return digits ? Number.parseInt(digits, 10) : Number.MAX_SAFE_INTEGER;
};

const sortSections = (sections: ChapterVO[] = []) => {
  return [...sections].sort((a, b) => {
    const aOrder = getSectionOrderValue(a.sectionNumber);
    const bOrder = getSectionOrderValue(b.sectionNumber);
    if (aOrder === bOrder) {
      return (a.name || '').localeCompare(b.name || '');
    }
    return aOrder - bOrder;
  });
};

const getSortedSections = (chapter: ChapterVO) => {
  const detail = chapterDetailMap[chapter.id];
  const source = detail?.children || chapter.children || [];
  return sortSections(source);
};

const refreshChapterDetail = async (chapterId: string) => {
  const detail = (await fetchChapterDetail(chapterId)) as ChapterVO;
  chapterDetailMap[chapterId] = {
    ...detail,
    children: sortSections(detail.children || []),
  };
};

const handleExpandChange = async (
  row: ChapterVO,
  expandedRows: ChapterVO[],
) => {
  const expanded = expandedRows.some((item) => item.id === row.id);
  if (expanded) {
    try {
      await refreshChapterDetail(row.id);
    } catch (error: any) {
      ElMessage.error(error.message || '加载节列表失败');
    }
  }
};

const loadChapterList = async () => {
  loading.value = true;
  try {
    const res = await getChapterList(searchForm);
    chapterList.value = (res as any)?.data || res || [];
  } catch (error: any) {
    ElMessage.error(error.message || '加载失败');
  } finally {
    loading.value = false;
  }
};

const handleSearch = () => {
  loadChapterList();
};

const handleReset = () => {
  Object.assign(searchForm, {
    grade: '',
    subjectType: '',
    semester: '',
    edition: '',
    keyword: '',
  });
  loadChapterList();
};

const handleAdd = () => {
  isEdit.value = false;
  dialogTitle.value = '新增章节';
  resetForm();
  dialogVisible.value = true;
};

const extractNumber = (str: null | string | undefined): null | number => {
  if (!str) return null;
  const digits = str.replaceAll(/\D/g, '');
  return digits ? Number.parseInt(digits, 10) : null;
};

const handleEdit = (row: ChapterVO) => {
  isEdit.value = true;
  dialogTitle.value = '编辑章节';
  Object.assign(form, {
    id: row.id,
    chapterName: row.chapterName || '',
    grade: row.grade,
    subjectType: row.subjectType,
    semester: row.semester,
    edition: row.edition || '',
    chapterNumber: row.chapterNumber || '',
    overview: row.overview || '',
    sortOrder: row.sortOrder,
    isEnabled: row.isEnabled !== false,
    startDate: row.startDate || null,
    endDate: row.endDate || null,
  });
  chapterNumberValue.value = extractNumber(row.chapterNumber);
  dialogVisible.value = true;
};

const handleDelete = async (row: ChapterVO) => {
  try {
    await ElMessageBox.confirm(`确定要删除"${row.name}"吗？`, '提示', {
      type: 'warning',
    });
    await deleteChapter(row.id);
    ElMessage.success('删除成功');
    delete chapterDetailMap[row.id];
    await loadChapterList();
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '删除失败');
    }
  }
};

const handleSubmit = async () => {
  if (!formRef.value) return;
  await formRef.value.validate(async (valid: boolean) => {
    if (!valid) return;

    form.chapterNumber =
      chapterNumberValue.value !== null && chapterNumberValue.value > 0
        ? `第${chapterNumberValue.value}章`
        : '';

    submitting.value = true;
    try {
      if (isEdit.value && form.id) {
        await updateChapter(form.id, form as ChapterUpdateDTO);
        ElMessage.success('更新成功');
      } else {
        await createChapter(form as ChapterCreateDTO);
        ElMessage.success('新增成功');
      }
      dialogVisible.value = false;
      await loadChapterList();
    } catch (error: any) {
      ElMessage.error(error.message || '操作失败');
    } finally {
      submitting.value = false;
    }
  });
};

const resetForm = () => {
  Object.assign(form, {
    id: undefined,
    chapterName: '',
    grade: '',
    subjectType: '',
    semester: '',
    edition: '',
    chapterNumber: '',
    overview: '',
    sortOrder: undefined,
    isEnabled: true,
    startDate: null,
    endDate: null,
  });
  chapterNumberValue.value = null;
  formRef.value?.resetFields();
};

const handleDialogClose = () => {
  resetForm();
};

const fetchChapterDetail = async (id: string) => {
  const res = await getChapterById(id);
  return (res as any)?.data || res;
};

const handleManageKnowledgePoints = async (row: ChapterVO) => {
  currentNode.value = null;
  knowledgePointDialogVisible.value = true;
  selectedKnowledgePointIds.value = [];
  try {
    const detail = (await fetchChapterDetail(row.id)) as ChapterVO;
    currentNode.value = detail;
    chapterDetailMap[row.id] = {
      ...detail,
      children: sortSections(detail.children || []),
    };
    await loadAvailableKnowledgePoints();
  } catch (error: any) {
    ElMessage.error(error.message || '加载章节详情失败');
    knowledgePointDialogVisible.value = false;
  }
};

const loadAvailableKnowledgePoints = async () => {
  if (!currentNode.value) return;
  kpLoading.value = true;
  try {
    const res = await getAvailableKnowledgePoints(currentNode.value.id);
    let list = (res as any)?.data || res || [];
    if (kpSearchKeyword.value) {
      list = list.filter(
        (kp: any) =>
          kp.name?.includes(kpSearchKeyword.value) ||
          kp.description?.includes(kpSearchKeyword.value),
      );
    }
    const linkedIds = new Set(
      (currentNode.value.knowledgePoints || []).map((kp: any) => kp.id),
    );
    availableKnowledgePoints.value = list.filter(
      (kp: any) => !linkedIds.has(kp.id),
    );
  } catch (error: any) {
    ElMessage.error(error.message || '加载知识点列表失败');
  } finally {
    kpLoading.value = false;
  }
};

const handleKnowledgePointSelectionChange = (selection: any[]) => {
  selectedKnowledgePointIds.value = selection.map((item) => item.id);
};

const handleAddKnowledgePoints = async () => {
  const node = currentNode.value;
  if (!node || selectedKnowledgePointIds.value.length === 0) return;
  kpSubmitting.value = true;
  try {
    await addKnowledgePointsToChapter(node.id, selectedKnowledgePointIds.value);
    ElMessage.success(
      `成功添加 ${selectedKnowledgePointIds.value.length} 个知识点`,
    );
    selectedKnowledgePointIds.value = [];
    const detail = (await fetchChapterDetail(node.id)) as ChapterVO;
    currentNode.value = detail;
    chapterDetailMap[node.id] = {
      ...detail,
      children: sortSections(detail.children || []),
    };
    await loadAvailableKnowledgePoints();
    await loadChapterList();
  } catch (error: any) {
    ElMessage.error(error.message || '添加失败');
  } finally {
    kpSubmitting.value = false;
  }
};

const handleRemoveKnowledgePoint = async (knowledgePointId: string) => {
  const node = currentNode.value;
  if (!node) return;
  try {
    await ElMessageBox.confirm('确定要移除这个知识点吗？', '提示', {
      type: 'warning',
    });
    await removeKnowledgePointFromChapter(node.id, knowledgePointId);
    ElMessage.success('移除成功');
    const detail = (await fetchChapterDetail(node.id)) as ChapterVO;
    currentNode.value = detail;
    chapterDetailMap[node.id] = {
      ...detail,
      children: sortSections(detail.children || []),
    };
    await loadAvailableKnowledgePoints();
    await loadChapterList();
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '移除失败');
    }
  }
};

const submitSectionDrafts = async (chapterId: string) => {
  const drafts = ensureSectionDrafts(chapterId);
  const payload = drafts
    .filter((draft) => draft.sectionName && draft.sectionName.trim().length > 0)
    .map((draft) => ({
      sectionName: draft.sectionName.trim(),
      sectionNumber: draft.sectionNumber,
      overview: draft.overview,
      isEnabled: draft.isEnabled,
      knowledgePointIds: draft.knowledgePointIds || [],
      startDate: draft.startDate,
      endDate: draft.endDate,
    }));

  if (payload.length === 0) {
    ElMessage.warning('请至少填写一个节名称');
    return;
  }

  sectionSubmittingMap[chapterId] = true;
  try {
    await batchCreateSections(chapterId, payload);
    ElMessage.success('批量新增节成功');
    sectionDraftMap[chapterId] = [createEmptySectionDraft()];
    await refreshChapterDetail(chapterId);
    await loadChapterList();
  } catch (error: any) {
    ElMessage.error(error.message || '新增节失败');
  } finally {
    sectionSubmittingMap[chapterId] = false;
  }
};

const handleEditSection = (section: ChapterVO, parent: ChapterVO) => {
  sectionEditTargetId.value = section.id;
  sectionEditParentId.value = parent.id;
  Object.assign(sectionEditForm, {
    sectionName: section.sectionName || '',
    sectionNumber: section.sectionNumber || '',
    overview: section.overview || '',
    isEnabled: section.isEnabled !== false,
    parentId: parent.id,
    startDate: section.startDate || null,
    endDate: section.endDate || null,
  });
  sectionEditDialogVisible.value = true;
};

const submitEditSection = async () => {
  if (!sectionEditFormRef.value) return;
  await sectionEditFormRef.value.validate(async (valid: boolean) => {
    if (!valid || !sectionEditTargetId.value) return;
    sectionEditSubmitting.value = true;
    try {
      await updateSection(sectionEditTargetId.value, sectionEditForm);
      ElMessage.success('更新节成功');
      sectionEditDialogVisible.value = false;
      if (sectionEditParentId.value) {
        await refreshChapterDetail(sectionEditParentId.value);
      }
      await loadChapterList();
    } catch (error: any) {
      ElMessage.error(error.message || '更新节失败');
    } finally {
      sectionEditSubmitting.value = false;
    }
  });
};

const handleDeleteSection = async (chapterId: string, section: ChapterVO) => {
  try {
    await ElMessageBox.confirm(`确定要删除节"${section.name}"吗？`, '提示', {
      type: 'warning',
    });
    await deleteChapter(section.id);
    ElMessage.success('删除节成功');
    await refreshChapterDetail(chapterId);
    await loadChapterList();
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '删除节失败');
    }
  }
};

onMounted(() => {
  loadChapterList();
});
</script>

<template>
  <div class="chapter-container">
    <!-- 搜索栏 -->
    <el-card class="search-card" shadow="never">
      <el-form :model="searchForm" inline>
        <el-form-item label="年级">
          <el-select
            v-model="searchForm.grade"
            placeholder="请选择"
            clearable
            style="width: 150px"
          >
            <el-option label="一年级" value="一年级" />
            <el-option label="二年级" value="二年级" />
            <el-option label="三年级" value="三年级" />
            <el-option label="四年级" value="四年级" />
            <el-option label="五年级" value="五年级" />
            <el-option label="六年级" value="六年级" />
            <el-option label="初一" value="初一" />
            <el-option label="初二" value="初二" />
            <el-option label="初三" value="初三" />
            <el-option label="高一" value="高一" />
            <el-option label="高二" value="高二" />
            <el-option label="高三" value="高三" />
          </el-select>
        </el-form-item>

        <el-form-item label="学科">
          <el-select
            v-model="searchForm.subjectType"
            placeholder="请选择"
            clearable
            style="width: 150px"
          >
            <el-option label="数学" value="数学" />
            <el-option label="语文" value="语文" />
            <el-option label="英语" value="英语" />
            <el-option label="物理" value="物理" />
            <el-option label="化学" value="化学" />
          </el-select>
        </el-form-item>

        <el-form-item label="学期">
          <el-select
            v-model="searchForm.semester"
            placeholder="请选择"
            clearable
            style="width: 120px"
          >
            <el-option label="上册" value="上册" />
            <el-option label="下册" value="下册" />
          </el-select>
        </el-form-item>

        <el-form-item label="教材版本">
          <el-select
            v-model="searchForm.edition"
            placeholder="请选择"
            clearable
            filterable
            allow-create
            style="width: 150px"
          >
            <el-option label="人教版" value="人教版" />
            <el-option label="苏教版" value="苏教版" />
            <el-option label="北师大版" value="北师大版" />
            <el-option label="浙教版" value="浙教版" />
            <el-option label="沪教版" value="沪教版" />
          </el-select>
        </el-form-item>

        <el-form-item label="关键词">
          <el-input
            v-model="searchForm.keyword"
            placeholder="搜索章节名称或概述"
            clearable
            style="width: 200px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">
            搜索
          </el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 操作按钮 -->
    <el-card class="toolbar-card" shadow="never">
      <el-button type="primary" :icon="Plus" @click="handleAdd">
        新建章节
      </el-button>
    </el-card>

    <!-- 章节列表 -->
    <el-card class="table-card" shadow="never">
      <el-table
        :data="chapterList"
        v-loading="loading"
        border
        stripe
        @expand-change="handleExpandChange"
      >
        <el-table-column type="expand">
          <template #default="{ row: chapterRow }">
            <div class="section-expand">
              <el-card shadow="never" class="section-card section-list-card">
                <template #header>
                  <div class="section-card-header">
                    <span>节列表</span>
                    <span class="count-label"
                      >共 {{ getSortedSections(chapterRow).length }} 个</span
                    >
                  </div>
                </template>

                <el-empty
                  v-if="getSortedSections(chapterRow).length === 0"
                  description="暂无节"
                  :image-size="80"
                />

                <el-table
                  v-else
                  :data="getSortedSections(chapterRow)"
                  border
                  stripe
                  class="section-inner-table"
                >
                  <el-table-column prop="name" label="显示名称" min-width="180">
                    <template #default="{ row: sectionRow }">
                      <div class="section-name-cell">
                        <el-tag
                          type="success"
                          size="small"
                          effect="plain"
                          round
                          class="section-chip"
                        >
                          节
                        </el-tag>
                        <span class="section-name">{{
                          sectionRow.name || sectionRow.sectionName
                        }}</span>
                      </div>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="sectionNumber"
                    label="节序号"
                    width="120"
                  />
                  <el-table-column
                    prop="knowledgePointCount"
                    label="知识点"
                    width="100"
                    align="center"
                  >
                    <template #default="{ row: sectionRow }">
                      <el-tag>{{ sectionRow.knowledgePointCount || 0 }}</el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column
                    prop="overview"
                    label="概述"
                    min-width="200"
                    show-overflow-tooltip
                  />
                  <el-table-column label="操作" width="240" fixed="right">
                    <template #default="{ row: sectionRow }">
                      <el-button
                        type="primary"
                        link
                        :icon="Edit"
                        @click="handleEditSection(sectionRow, chapterRow)"
                      >
                        编辑
                      </el-button>
                      <el-button
                        type="success"
                        link
                        :icon="Connection"
                        @click="handleManageKnowledgePoints(sectionRow)"
                      >
                        知识点
                      </el-button>
                      <el-button
                        type="danger"
                        link
                        :icon="Delete"
                        @click="handleDeleteSection(chapterRow.id, sectionRow)"
                      >
                        删除
                      </el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </el-card>

              <el-card shadow="never" class="section-card section-create-card">
                <template #header>
                  <div class="section-card-header">
                    <span>新增节</span>
                    <el-button
                      type="primary"
                      text
                      @click="addSectionDraft(chapterRow.id)"
                    >
                      新增一行
                    </el-button>
                  </div>
                </template>
                <div class="section-draft-list">
                  <div
                    class="section-draft-row"
                    v-for="(draft, index) in getSectionDrafts(chapterRow.id)"
                    :key="`${chapterRow.id}-${index}`"
                  >
                    <el-input
                      v-model="draft.sectionName"
                      placeholder="节名称"
                      class="draft-item"
                    />
                    <el-input
                      v-model="draft.sectionNumber"
                      placeholder="节编号（如 第1节）"
                      class="draft-item"
                    />
                    <el-input
                      v-model="draft.overview"
                      placeholder="概述"
                      class="draft-item"
                    />
                    <el-date-picker
                      v-model="draft.startDate"
                      type="date"
                      value-format="YYYY-MM-DD"
                      placeholder="开始日期"
                      class="draft-item date"
                      style="width: 100%"
                    />
                    <el-date-picker
                      v-model="draft.endDate"
                      type="date"
                      value-format="YYYY-MM-DD"
                      placeholder="结束日期"
                      class="draft-item date"
                      style="width: 100%"
                    />
                    <el-switch
                      v-model="draft.isEnabled"
                      active-text="启用"
                      inactive-text="停用"
                    />
                    <el-button
                      type="danger"
                      text
                      @click="removeSectionDraft(chapterRow.id, index)"
                    >
                      移除
                    </el-button>
                  </div>
                </div>
                <div class="draft-actions">
                  <el-button
                    type="success"
                    :loading="isSectionSubmitting(chapterRow.id)"
                    @click="submitSectionDrafts(chapterRow.id)"
                  >
                    保存节
                  </el-button>
                </div>
              </el-card>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="name" label="显示名称" min-width="200">
          <template #default="{ row }">
            <div class="chapter-name-cell">
              <el-tag
                type="primary"
                size="small"
                effect="dark"
                round
                class="chapter-chip"
              >
                章
              </el-tag>
              <span class="chapter-name">{{
                row.name || row.chapterName
              }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="chapterNumber" label="章序号" width="120" />
        <el-table-column prop="grade" label="年级" width="100" />
        <el-table-column prop="subjectType" label="学科" width="100" />
        <el-table-column prop="semester" label="学期" width="80" />
        <el-table-column prop="edition" label="教材版本" width="120" />
        <el-table-column label="节数量" width="110" align="center">
          <template #default="{ row }">
            <el-tag type="info">{{ getSortedSections(row).length }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column
          prop="overview"
          label="概述"
          min-width="220"
          show-overflow-tooltip
        />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button
              type="primary"
              link
              :icon="Edit"
              @click="handleEdit(row)"
            >
              编辑章
            </el-button>
            <el-button
              type="success"
              link
              :icon="Connection"
              @click="handleManageKnowledgePoints(row)"
            >
              管理知识点
            </el-button>
            <el-button
              type="danger"
              link
              :icon="Delete"
              @click="handleDelete(row)"
            >
              删除章
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新增/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="800px"
      :close-on-click-modal="false"
      @close="handleDialogClose"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="formRules"
        label-width="120px"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="章名称" prop="chapterName">
              <el-input
                v-model="form.chapterName"
                placeholder="请输入章名称（必填）"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="章序号">
              <el-input-number
                v-model="chapterNumberValue"
                :min="1"
                :max="99"
                placeholder="请输入章节号"
                style="width: 100%"
                @change="handleChapterNumberChange"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="年级" prop="grade">
              <el-select
                v-model="form.grade"
                placeholder="请选择"
                style="width: 100%"
              >
                <el-option label="一年级" value="一年级" />
                <el-option label="二年级" value="二年级" />
                <el-option label="三年级" value="三年级" />
                <el-option label="四年级" value="四年级" />
                <el-option label="五年级" value="五年级" />
                <el-option label="六年级" value="六年级" />
                <el-option label="初一" value="初一" />
                <el-option label="初二" value="初二" />
                <el-option label="初三" value="初三" />
                <el-option label="高一" value="高一" />
                <el-option label="高二" value="高二" />
                <el-option label="高三" value="高三" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学科" prop="subjectType">
              <el-select
                v-model="form.subjectType"
                placeholder="请选择"
                style="width: 100%"
              >
                <el-option label="数学" value="数学" />
                <el-option label="语文" value="语文" />
                <el-option label="英语" value="英语" />
                <el-option label="物理" value="物理" />
                <el-option label="化学" value="化学" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="学期" prop="semester">
              <el-select
                v-model="form.semester"
                placeholder="请选择"
                style="width: 100%"
              >
                <el-option label="上册" value="上册" />
                <el-option label="下册" value="下册" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="教材版本">
              <el-select
                v-model="form.edition"
                placeholder="请选择教材版本"
                clearable
                style="width: 100%"
              >
                <el-option label="人教版" value="人教版" />
                <el-option label="苏教版" value="苏教版" />
                <el-option label="北师大版" value="北师大版" />
                <el-option label="外研版" value="外研版" />
                <el-option label="沪教版" value="沪教版" />
                <el-option label="冀教版" value="冀教版" />
                <el-option label="鲁教版" value="鲁教版" />
                <el-option label="浙教版" value="浙教版" />
                <el-option label="湘教版" value="湘教版" />
                <el-option label="华师大版" value="华师大版" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="排序">
              <el-input-number
                v-model="form.sortOrder"
                :min="1"
                :max="999"
                placeholder="序号越小越靠前"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否启用">
              <el-switch
                v-model="form.isEnabled"
                active-text="启用"
                inactive-text="停用"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="开始日期">
              <el-date-picker
                v-model="form.startDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="请选择教学开始日期"
                style="width: 100%"
              />
              <div class="form-item-tip">节未填写时将继承章的开始日期</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束日期">
              <el-date-picker
                v-model="form.endDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="请选择教学结束日期"
                style="width: 100%"
              />
              <div class="form-item-tip">结束日期用于计算可用学习天数</div>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="章节概述">
          <el-input
            v-model="form.overview"
            type="textarea"
            :rows="4"
            placeholder="请输入章节概述"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">
          确定
        </el-button>
      </template>
    </el-dialog>

    <!-- 管理知识点对话框 -->
    <el-dialog
      v-model="knowledgePointDialogVisible"
      title="管理知识点"
      width="1000px"
      :close-on-click-modal="false"
    >
      <div v-if="currentNode">
        <el-alert
          :title="`当前章节：${currentNode.name}（${currentNode.grade} ${currentNode.subjectType} ${currentNode.semester}）`"
          type="info"
          :closable="false"
          style="margin-bottom: 20px"
        />

        <!-- 搜索栏 -->
        <el-form :inline="true" style="margin-bottom: 20px">
          <el-form-item label="关键词">
            <el-input
              v-model="kpSearchKeyword"
              placeholder="搜索知识点"
              clearable
              style="width: 200px"
              @keyup.enter="loadAvailableKnowledgePoints"
            />
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              :icon="Search"
              @click="loadAvailableKnowledgePoints"
            >
              搜索
            </el-button>
            <el-button
              :icon="Refresh"
              @click="
                kpSearchKeyword = '';
                loadAvailableKnowledgePoints();
              "
            >
              重置
            </el-button>
          </el-form-item>
        </el-form>

        <!-- 知识点列表 -->
        <el-table
          :data="availableKnowledgePoints"
          v-loading="kpLoading"
          border
          stripe
          @selection-change="handleKnowledgePointSelectionChange"
        >
          <el-table-column type="selection" width="55" />
          <el-table-column prop="name" label="知识点名称" min-width="200" />
          <el-table-column prop="subjectType" label="学科" width="100" />
          <el-table-column prop="gradeRange" label="年级范围" width="150" />
          <el-table-column
            prop="description"
            label="描述"
            min-width="200"
            show-overflow-tooltip
          />
        </el-table>

        <!-- 已关联的知识点 -->
        <el-divider>已关联的知识点</el-divider>
        <el-table :data="currentNode.knowledgePoints || []" border stripe>
          <el-table-column prop="name" label="知识点名称" min-width="200" />
          <el-table-column prop="subjectType" label="学科" width="100" />
          <el-table-column label="操作" width="120">
            <template #default="{ row }">
              <el-button
                type="danger"
                link
                :icon="Delete"
                @click="handleRemoveKnowledgePoint(row.id)"
              >
                移除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <template #footer>
        <el-button @click="knowledgePointDialogVisible = false">关闭</el-button>
        <el-button
          type="primary"
          :disabled="selectedKnowledgePointIds.length === 0"
          @click="handleAddKnowledgePoints"
          :loading="kpSubmitting"
        >
          添加选中知识点（{{ selectedKnowledgePointIds.length }}）
        </el-button>
      </template>
    </el-dialog>

    <!-- 编辑节 -->
    <el-dialog
      v-model="sectionEditDialogVisible"
      title="编辑节"
      width="520px"
      :close-on-click-modal="false"
    >
      <el-form
        ref="sectionEditFormRef"
        :model="sectionEditForm"
        :rules="sectionEditRules"
        label-width="100px"
      >
        <el-form-item label="节名称" prop="sectionName">
          <el-input
            v-model="sectionEditForm.sectionName"
            placeholder="请输入节名称"
          />
        </el-form-item>
        <el-form-item label="节编号">
          <el-input
            v-model="sectionEditForm.sectionNumber"
            placeholder="如 第1节"
          />
        </el-form-item>
        <el-form-item label="是否启用">
          <el-switch v-model="sectionEditForm.isEnabled" />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="开始日期">
              <el-date-picker
                v-model="sectionEditForm.startDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="留空则继承章的开始日期"
                style="width: 100%"
              />
              <div class="form-item-tip">不填写时会继承所属章的开始日期</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束日期">
              <el-date-picker
                v-model="sectionEditForm.endDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="留空则继承章的结束日期"
                style="width: 100%"
              />
              <div class="form-item-tip">结束日期建议不早于开始日期</div>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="概述">
          <el-input
            v-model="sectionEditForm.overview"
            type="textarea"
            :rows="3"
            placeholder="请输入节概述"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="sectionEditDialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="sectionEditSubmitting"
          @click="submitEditSection"
        >
          保存
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style lang="scss" scoped>
.chapter-container {
  padding: 20px;

  .search-card {
    margin-bottom: 20px;
  }

  .toolbar-card {
    margin-bottom: 20px;
  }

  .table-card {
    margin-bottom: 20px;
  }

  .section-expand {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .section-card {
    margin-bottom: 0;
    overflow: hidden;
    border: 1px solid var(--el-border-color-light);
    border-radius: 10px;
  }

  .section-list-card {
    background: var(--el-color-primary-light-9, #ecf5ff);
  }

  .section-create-card {
    background: var(--el-color-success-light-9, #f0f9eb);
  }

  .section-card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .count-label {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  .section-draft-list {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .section-inner-table {
    margin-top: 12px;
  }

  .section-draft-row {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
    align-items: center;
  }

  .section-draft-row .draft-item {
    flex: 1;
    min-width: 160px;
  }

  .section-draft-row .draft-item.date {
    max-width: 200px;
  }

  .draft-actions {
    margin-top: 16px;
    text-align: right;
  }

  .chapter-name-cell,
  .section-name-cell {
    display: flex;
    gap: 8px;
    align-items: center;
    font-weight: 500;
  }

  .chapter-name {
    color: var(--el-text-color-primary);
  }

  .section-name {
    color: var(--el-text-color-regular);
  }

  .chapter-chip,
  .section-chip {
    font-weight: 600;
    letter-spacing: 1px;
  }

  .form-item-tip {
    margin-top: 4px;
    font-size: 12px;
    line-height: 1.4;
    color: var(--el-text-color-secondary);
  }
}
</style>

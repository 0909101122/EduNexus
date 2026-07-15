<script setup lang="ts">
import type { TeacherClassInfo } from '#/api/core/class';
import type { SubjectVO } from '#/api/core/subject';
import type { TeacherVO } from '#/api/core/teacher';

import { computed, ref, watch } from 'vue';

import { ElMessage } from 'element-plus';

import { addTeachersToClassApi } from '#/api/core/class';
import { getAllSubjectsApi } from '#/api/core/subject';
import { getTeachersBySchoolIdApi } from '#/api/core/teacher';

interface Props {
  visible: boolean;
  classId: string;
  schoolId: string;
}

const props = defineProps<Props>();
const emit = defineEmits<{
  success: [];
  'update:visible': [value: boolean];
}>();

// 年级选项
const gradeOptions = [
  { label: '一年级', value: '一年级' },
  { label: '二年级', value: '二年级' },
  { label: '三年级', value: '三年级' },
  { label: '四年级', value: '四年级' },
  { label: '五年级', value: '五年级' },
  { label: '六年级', value: '六年级' },
  { label: '七年级', value: '七年级' },
  { label: '八年级', value: '八年级' },
  { label: '九年级', value: '九年级' },
];

// 角色选项
const roleOptions = [
  { label: '班主任', value: 'head_teacher' },
  { label: '任课教师', value: 'subject_teacher' },
];

// 数据
const loading = ref(false);
const teachers = ref<TeacherVO[]>([]);
const subjects = ref<SubjectVO[]>([]);
const selectedTeachers = ref<string[]>([]);
const teacherForms = ref<Record<string, TeacherClassInfo>>({});

const dialogVisible = computed({
  get: () => props.visible,
  set: (value) => emit('update:visible', value),
});

// 监听对话框打开，加载数据
watch(
  () => props.visible,
  async (val) => {
    if (val && props.schoolId) {
      await loadData();
    }
  },
  { immediate: true },
);

async function loadData() {
  try {
    loading.value = true;
    const [teachersRes, subjectsRes] = await Promise.all([
      getTeachersBySchoolIdApi(props.schoolId),
      getAllSubjectsApi(),
    ]);
    teachers.value = teachersRes || [];
    subjects.value = subjectsRes || [];

    console.log('加载的教师数据:', teachers.value);
    console.log('加载的科目数据:', subjects.value);
  } catch (error) {
    console.error('加载数据失败:', error);
    ElMessage.error('加载数据失败');
  } finally {
    loading.value = false;
  }
}

// 教师选择变化
function handleSelectionChange(selection: TeacherVO[]) {
  selectedTeachers.value = selection.map((t) => t.id);

  // 为新选中的教师初始化表单
  selection.forEach((teacher) => {
    if (!teacherForms.value[teacher.id]) {
      teacherForms.value[teacher.id] = {
        teacherId: teacher.id,
        subjectId: teacher.subjectIds?.[0] || '',
        grade: '',
        role: 'subject_teacher',
      };
    }
  });
}

// 提交
async function handleSubmit() {
  // 验证表单
  const teachersData: TeacherClassInfo[] = [];
  for (const teacherId of selectedTeachers.value) {
    const form = teacherForms.value[teacherId];
    if (!form.subjectId) {
      ElMessage.warning('请为所有教师选择任教科目');
      return;
    }
    if (!form.grade) {
      ElMessage.warning('请为所有教师选择年级');
      return;
    }
    teachersData.push(form);
  }

  if (teachersData.length === 0) {
    ElMessage.warning('请至少选择一位教师');
    return;
  }

  try {
    loading.value = true;
    await addTeachersToClassApi({
      classId: props.classId,
      teachers: teachersData,
    });
    ElMessage.success('添加教师成功');
    emit('success');
    dialogVisible.value = false;
  } catch (error: any) {
    console.error('添加教师失败:', error);
    ElMessage.error(error.message || '添加教师失败');
  } finally {
    loading.value = false;
  }
}

// 取消
function handleCancel() {
  dialogVisible.value = false;
}
</script>

<template>
  <el-dialog
    v-model="dialogVisible"
    title="添加教师"
    width="900px"
    :close-on-click-modal="false"
  >
    <div v-loading="loading">
      <!-- 教师列表 -->
      <el-table
        :data="teachers"
        style="width: 100%"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column prop="name" label="教师姓名" width="120" />
        <el-table-column prop="phone" label="联系电话" width="130" />
        <el-table-column label="教授科目" width="200">
          <template #default="{ row }">
            {{ row.subjectNames?.join('、') || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="年级" width="150">
          <template #default="{ row }">
            <el-select
              v-if="selectedTeachers.includes(row.id)"
              v-model="teacherForms[row.id].grade"
              placeholder="选择年级"
              size="small"
            >
              <el-option
                v-for="item in gradeOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="任教科目" width="150">
          <template #default="{ row }">
            <el-select
              v-if="selectedTeachers.includes(row.id)"
              v-model="teacherForms[row.id].subjectId"
              placeholder="选择科目"
              size="small"
            >
              <el-option
                v-for="item in row.subjects || []"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="140">
          <template #default="{ row }">
            <el-select
              v-if="selectedTeachers.includes(row.id)"
              v-model="teacherForms[row.id].role"
              placeholder="选择角色"
              size="small"
            >
              <el-option
                v-for="item in roleOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <template #footer>
      <el-button @click="handleCancel">取消</el-button>
      <el-button type="primary" :loading="loading" @click="handleSubmit">
        确定
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.el-select {
  width: 100%;
}
</style>

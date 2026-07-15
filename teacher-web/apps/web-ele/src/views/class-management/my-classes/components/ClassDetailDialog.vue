<script setup lang="ts">
import type { ClassTeacherVO } from '#/api/core/class';

import { computed, ref, watch } from 'vue';

import { ElMessage, ElMessageBox } from 'element-plus';

import { getClassByIdApi, getClassTeachersApi } from '#/api/core/class';
import AddTeacherDialog from '#/components/AddTeacherDialog.vue';

interface Student {
  id: string;
  realName: string;
  username: string;
  gender?: string;
  phone?: string;
}

interface Props {
  visible: boolean;
  classId: string;
}

interface Emits {
  (e: 'update:visible', value: boolean): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();

const loading = ref(false);
const classData = ref<any | null>(null);
const activeTab = ref('teachers');

// 教师和学生列表
const teacherList = ref<ClassTeacherVO[]>([]);
const studentList = ref<Student[]>([]);

// 添加教师对话框
const addTeacherDialogVisible = ref(false);
const schoolId = ref('0b908eea-f9de-4d5d-950c-f1c127a82d27'); // TODO: 从登录信息或班级信息中获取

const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val),
});

// 监听visible变化,加载班级详情
watch(
  () => props.visible,
  async (val) => {
    if (val && props.classId) {
      await loadClassDetail();
    }
  },
  { immediate: true },
);

// 加载班级详情
const loadClassDetail = async () => {
  loading.value = true;
  try {
    // 并行加载班级信息和教师列表
    const [classInfo, teachers] = await Promise.all([
      getClassByIdApi(props.classId),
      getClassTeachersApi(props.classId),
    ]);

    classData.value = classInfo;
    teacherList.value = teachers;

    // TODO: 加载学生列表
    studentList.value = [];
  } catch (error) {
    ElMessage.error('加载班级详情失败');
    console.error(error);
  } finally {
    loading.value = false;
  }
};

// 添加教师
const handleAddTeacher = () => {
  addTeacherDialogVisible.value = true;
};

// 添加教师成功
const handleAddTeacherSuccess = () => {
  ElMessage.success('添加教师成功');
  loadClassDetail();
};

// 移除教师
const handleRemoveTeacher = (teacher: ClassTeacherVO) => {
  ElMessageBox.confirm(
    `确定要将教师"${teacher.teacherName}"从班级中移除吗？`,
    '移除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    },
  )
    .then(() => {
      ElMessage.success('移除成功');
      // TODO: 调用移除API
      loadClassDetail();
    })
    .catch(() => {
      // 取消
    });
};

// 添加学生
const handleAddStudent = () => {
  ElMessage.info('添加学生功能开发中...');
  // TODO: 打开学生选择对话框
};

// 批量导入学生
const handleImportStudents = () => {
  ElMessage.info('批量导入功能开发中...');
  // TODO: 打开批量导入对话框
};

// 移除学生
const handleRemoveStudent = (student: Student) => {
  ElMessageBox.confirm(
    `确定要将学生"${student.realName}"从班级中移除吗？`,
    '移除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    },
  )
    .then(() => {
      ElMessage.success('移除成功');
      // TODO: 调用移除API
      loadClassDetail();
    })
    .catch(() => {
      // 取消
    });
};

// 关闭对话框
const handleClose = () => {
  dialogVisible.value = false;
};
</script>

<template>
  <el-dialog
    v-model="dialogVisible"
    :title="`班级管理 - ${classData?.className || ''}`"
    width="900px"
    @close="handleClose"
  >
    <div v-loading="loading" class="class-detail-container">
      <!-- 班级基本信息 -->
      <el-card class="info-card" shadow="never">
        <template #header>
          <div class="card-header">
            <span class="title">班级信息</span>
          </div>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="班级名称">
            {{ classData?.className }}
          </el-descriptions-item>
          <el-descriptions-item label="班主任">
            {{ classData?.headTeacherName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="学年">
            {{ classData?.schoolYear || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">
            {{ classData?.createdDate }}
          </el-descriptions-item>
          <el-descriptions-item label="班级描述" :span="2">
            {{ classData?.description || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 成员统计 -->
      <el-row :gutter="16" style="margin-top: 16px">
        <el-col :span="12">
          <el-card class="stat-card" shadow="hover">
            <div class="stat-content">
              <div class="stat-icon teacher">
                <i class="lucide:user-check"></i>
              </div>
              <div class="stat-info">
                <div class="stat-label">老师人数</div>
                <div class="stat-value">{{ classData?.teacherCount || 0 }}</div>
              </div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="12">
          <el-card class="stat-card" shadow="hover">
            <div class="stat-content">
              <div class="stat-icon student">
                <i class="lucide:users"></i>
              </div>
              <div class="stat-info">
                <div class="stat-label">学生人数</div>
                <div class="stat-value">{{ classData?.studentCount || 0 }}</div>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!-- Tab标签页 -->
      <el-tabs v-model="activeTab" style="margin-top: 16px">
        <!-- 老师列表 -->
        <el-tab-pane label="任课教师" name="teachers">
          <div class="tab-toolbar">
            <el-button type="primary" size="small" @click="handleAddTeacher">
              <i class="lucide:plus" style="margin-right: 4px"></i>
              添加教师
            </el-button>
          </div>
          <el-table
            :data="teacherList"
            border
            stripe
            style="width: 100%; margin-top: 12px"
          >
            <el-table-column prop="teacherName" label="姓名" min-width="120" />
            <el-table-column prop="username" label="账号" min-width="120" />
            <el-table-column
              prop="subjectName"
              label="任教科目"
              min-width="120"
            />
            <el-table-column prop="grade" label="年级" min-width="100" />
            <el-table-column label="角色" min-width="100">
              <template #default="{ row }">
                {{ row.role === 'head_teacher' ? '班主任' : '任课教师' }}
              </template>
            </el-table-column>
            <el-table-column prop="phone" label="联系电话" min-width="130" />
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <el-button
                  type="danger"
                  link
                  size="small"
                  @click="handleRemoveTeacher(row)"
                >
                  移除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 学生列表 -->
        <el-tab-pane label="学生名单" name="students">
          <div class="tab-toolbar">
            <el-button type="primary" size="small" @click="handleAddStudent">
              <i class="lucide:plus" style="margin-right: 4px"></i>
              添加学生
            </el-button>
            <el-button size="small" @click="handleImportStudents">
              <i class="lucide:upload" style="margin-right: 4px"></i>
              批量导入
            </el-button>
          </div>
          <el-table
            :data="studentList"
            border
            stripe
            style="width: 100%; margin-top: 12px"
          >
            <el-table-column prop="realName" label="姓名" min-width="120" />
            <el-table-column prop="username" label="学号" min-width="120" />
            <el-table-column prop="gender" label="性别" width="80">
              <template #default="{ row }">
                {{
                  row.gender === 'MALE'
                    ? '男'
                    : row.gender === 'FEMALE'
                      ? '女'
                      : '-'
                }}
              </template>
            </el-table-column>
            <el-table-column prop="phone" label="联系电话" min-width="130" />
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <el-button
                  type="danger"
                  link
                  size="small"
                  @click="handleRemoveStudent(row)"
                >
                  移除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <template #footer>
      <el-button @click="handleClose">关闭</el-button>
    </template>

    <!-- 添加教师弹窗 -->
    <AddTeacherDialog
      v-model:visible="addTeacherDialogVisible"
      :class-id="props.classId"
      :school-id="schoolId"
      @success="handleAddTeacherSuccess"
    />
  </el-dialog>
</template>

<style scoped lang="scss">
.class-detail-container {
  .info-card {
    .card-header {
      .title {
        font-size: 16px;
        font-weight: 500;
      }
    }
  }

  .stat-card {
    .stat-content {
      display: flex;
      gap: 16px;
      align-items: center;

      .stat-icon {
        display: flex;
        align-items: center;
        justify-content: center;
        width: 60px;
        height: 60px;
        font-size: 28px;
        color: #fff;
        border-radius: 12px;

        &.teacher {
          background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
        }

        &.student {
          background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
        }
      }

      .stat-info {
        flex: 1;

        .stat-label {
          margin-bottom: 4px;
          font-size: 14px;
          color: #666;
        }

        .stat-value {
          font-size: 28px;
          font-weight: 600;
          color: #333;
        }
      }
    }
  }

  .tab-toolbar {
    display: flex;
    gap: 8px;
  }
}
</style>

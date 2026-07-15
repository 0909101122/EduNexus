<script setup lang="ts">
import type { ClassVO } from '#/api/core/class';

import { onMounted, reactive, ref } from 'vue';

import { ElMessage, ElMessageBox } from 'element-plus';

import { deleteClassApi, getMyClassListApi } from '#/api/core/class';

import ClassDetailDialog from './components/ClassDetailDialog.vue';
import ClassFormDialog from './components/ClassFormDialog.vue';

defineOptions({ name: 'MyClasses' });

// 搜索关键词
const searchKeyword = ref('');

// 加载状态
const loading = ref(false);

// 班级列表
const classList = ref<ClassVO[]>([]);

// 分页信息
const pagination = reactive({
  current: 1,
  size: 10,
  total: 0,
});

// 对话框显示
const dialogVisible = ref(false);
const isEdit = ref(false);

// 班级详情对话框
const detailVisible = ref(false);
const currentClassId = ref('');

// 表单数据
const form = ref<Partial<ClassVO>>({
  name: '',
  grade: '',
  academicYear: '',
  classNumber: '', // 班级编号
  remark: '', // 备注
});

// 加载班级列表
const loadClassList = async () => {
  loading.value = true;
  try {
    const res = await getMyClassListApi({
      current: pagination.current,
      size: pagination.size,
      keyword: searchKeyword.value,
    });
    classList.value = res.records;
    pagination.total = res.total;
  } catch (error) {
    ElMessage.error('加载班级列表失败');
    console.error(error);
  } finally {
    loading.value = false;
  }
};

// 搜索
const handleSearch = () => {
  pagination.current = 1;
  loadClassList();
};

// 分页变化
const handleSizeChange = () => {
  loadClassList();
};

const handleCurrentChange = () => {
  loadClassList();
};

// 新建班级
const handleCreate = () => {
  isEdit.value = false;
  form.value = {
    name: '',
    grade: '',
    academicYear: '',
    classNumber: '', // 班级编号
    remark: '', // 备注
  };
  dialogVisible.value = true;
};

// 管理班级
const handleManage = (row: ClassVO) => {
  currentClassId.value = row.id!;
  detailVisible.value = true;
};

// 编辑班级
const handleEdit = (row: ClassVO) => {
  isEdit.value = true;
  form.value = { ...row };
  dialogVisible.value = true;
};

// 删除班级
const handleDelete = (row: ClassVO) => {
  ElMessageBox.confirm(
    `确定要删除班级"${row.name}"吗？删除后将无法恢复！`,
    '删除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    },
  )
    .then(async () => {
      try {
        await deleteClassApi(row.id!);
        ElMessage.success('删除成功');
        loadClassList();
      } catch (error) {
        ElMessage.error('删除失败');
        console.error(error);
      }
    })
    .catch(() => {
      // 取消删除
    });
};

// 表单提交成功
const handleFormSuccess = () => {
  loadClassList();
};

// 初始化
onMounted(() => {
  loadClassList();
});
</script>

<template>
  <div class="my-classes-container">
    <!-- 顶部操作栏 -->
    <div class="toolbar">
      <el-input
        v-model="searchKeyword"
        placeholder="搜索班级名称或班主任"
        clearable
        style="width: 300px; margin-right: 16px"
        @change="handleSearch"
      >
        <template #prefix>
          <i class="lucide:search"></i>
        </template>
      </el-input>
      <el-button type="primary" @click="handleCreate">
        <i class="lucide:plus" style="margin-right: 4px"></i>
        新建班级
      </el-button>
    </div>

    <!-- 班级列表 -->
    <el-table
      v-loading="loading"
      :data="classList"
      border
      stripe
      style="width: 100%; margin-top: 16px"
    >
      <el-table-column prop="name" label="班级名称" min-width="150" />
      <el-table-column prop="grade" label="年级" min-width="120" />
      <el-table-column prop="academicYear" label="学年" min-width="120" />
      <el-table-column prop="statusDesc" label="状态" min-width="100" />
      <el-table-column prop="createdDate" label="创建时间" min-width="120" />
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button
            type="primary"
            link
            size="small"
            @click="handleManage(row)"
          >
            管理
          </el-button>
          <el-button type="primary" link size="small" @click="handleEdit(row)">
            编辑
          </el-button>
          <el-button type="danger" link size="small" @click="handleDelete(row)">
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <el-pagination
      v-model:current-page="pagination.current"
      v-model:page-size="pagination.size"
      :page-sizes="[10, 20, 50, 100]"
      :total="pagination.total"
      layout="total, sizes, prev, pager, next, jumper"
      style="justify-content: flex-end; margin-top: 16px"
      @size-change="handleSizeChange"
      @current-change="handleCurrentChange"
    />

    <!-- 新建/编辑班级弹窗 -->
    <ClassFormDialog
      v-model:visible="dialogVisible"
      :is-edit="isEdit"
      :form-data="form"
      @success="handleFormSuccess"
    />

    <!-- 班级详情弹窗 -->
    <ClassDetailDialog
      v-model:visible="detailVisible"
      :class-id="currentClassId"
    />
  </div>
</template>

<style scoped lang="scss">
.my-classes-container {
  padding: 20px;

  .toolbar {
    display: flex;
    align-items: center;
  }
}
</style>

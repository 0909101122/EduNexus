<script lang="ts" setup>
import type { Dept } from '#/api/system/dept';

import { onMounted, reactive, ref } from 'vue';

import { Page } from '@vben/common-ui';

import { Plus } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

import { deptApi } from '#/api/system/dept';

const formRef = ref();
const loading = ref(false);
const deptList = ref<Dept[]>([]);
const deptTreeData = ref<Dept[]>([]);
const allDeptList = ref<Dept[]>([]); // 存储所有部门数据，用于搜索过滤
const dialogVisible = ref(false);
const dialogTitle = ref('新增部门');
const isEdit = ref(false);

const searchForm = reactive({
  deptName: '',
  deptCode: '',
});

const formData = reactive<Dept>({
  deptCode: '',
  deptName: '',
  parentId: undefined,
  deptType: 'DEPT',
  leaderName: '',
  phone: '',
  email: '',
  sortOrder: 0,
  status: 'ACTIVE',
  remark: '',
});

const rules = {
  deptCode: [{ required: true, message: '请输入部门编码', trigger: 'blur' }],
  deptName: [{ required: true, message: '请输入部门名称', trigger: 'blur' }],
};

// 递归过滤树形数据
const filterTree = (tree: Dept[], name: string, code: string): Dept[] => {
  return tree
    .filter((node) => {
      // 检查当前节点是否匹配
      const matchName =
        !name || (node.deptName && node.deptName.includes(name));
      const matchCode =
        !code || (node.deptCode && node.deptCode.includes(code));
      const matchCurrent = matchName && matchCode;

      // 递归过滤子节点
      if (node.children && node.children.length > 0) {
        node.children = filterTree(node.children, name, code);
        // 如果有子节点匹配，则保留当前节点
        return matchCurrent || node.children.length > 0;
      }

      return matchCurrent;
    })
    .map((node) => ({ ...node })); // 创建新对象避免修改原数据
};

const loadDeptTree = async () => {
  console.log('🔵 [部门管理] loadDeptTree 开始执行');
  try {
    loading.value = true;
    console.log('🔵 [部门管理] 准备调用 API');
    const res = await deptApi.getDeptTree();
    console.log('🟢 [部门管理] API 调用成功, 返回数据:', res);

    // 保存所有数据用于过滤
    allDeptList.value = res;

    // 应用搜索过滤
    const filtered = filterTree(
      JSON.parse(JSON.stringify(res)), // 深拷贝避免修改原数据
      searchForm.deptName,
      searchForm.deptCode,
    );

    deptList.value = filtered;
    deptTreeData.value = [
      {
        id: '0',
        deptName: '顶级部门',
        deptCode: 'ROOT',
        children: filtered,
      },
    ];
  } catch (error: any) {
    console.error('🔴 [部门管理] API 调用失败:', error);
    ElMessage.error(error.message || '加载失败');
  } finally {
    loading.value = false;
    console.log('🔵 [部门管理] loadDeptTree 执行完成');
  }
};

// 防抖定时器
let searchTimer: NodeJS.Timeout | null = null;

const handleSearch = () => {
  // 清除之前的定时器
  if (searchTimer) {
    clearTimeout(searchTimer);
  }
  // 设置新的定时器，500ms 后执行搜索
  searchTimer = setTimeout(() => {
    loadDeptTree();
  }, 500);
};

const handleAdd = () => {
  dialogTitle.value = '新增部门';
  isEdit.value = false;
  resetForm();
  dialogVisible.value = true;
};

const handleEdit = async (record: Dept) => {
  dialogTitle.value = '编辑部门';
  isEdit.value = true;
  try {
    const res = await deptApi.getDeptById(record.id!);
    Object.assign(formData, res);
    dialogVisible.value = true;
  } catch (error: any) {
    ElMessage.error(error.message || '加载失败');
  }
};

const handleDelete = async (id: string) => {
  try {
    await deptApi.deleteDept(id);
    ElMessage.success('删除成功');
    await loadDeptTree();
  } catch (error: any) {
    ElMessage.error(error.message || '删除失败');
  }
};

const handleSubmit = async () => {
  try {
    await formRef.value?.validate();
    if (isEdit.value) {
      await deptApi.updateDept(formData.id!, formData);
      ElMessage.success('更新成功');
    } else {
      await deptApi.createDept(formData);
      ElMessage.success('创建成功');
    }
    dialogVisible.value = false;
    await loadDeptTree();
  } catch (error: any) {
    if (error.errorFields) return;
    ElMessage.error(error.message || '操作失败');
  }
};

const resetForm = () => {
  formData.id = undefined;
  formData.deptCode = '';
  formData.deptName = '';
  formData.parentId = undefined;
  formData.deptType = 'DEPT';
  formData.leaderName = '';
  formData.phone = '';
  formData.email = '';
  formData.sortOrder = 0;
  formData.status = 'ACTIVE';
  formData.remark = '';
  formRef.value?.clearValidate();
};

onMounted(() => {
  console.log('🚀 [部门管理] 组件已挂载，准备加载数据');
  loadDeptTree();
});
</script>

<template>
  <Page description="管理组织架构的部门信息" title="部门管理">
    <div class="dept-container">
      <el-card>
        <!-- 搜索表单 -->
        <el-form :inline="true" style="margin-bottom: 16px">
          <el-form-item label="部门名称">
            <el-input
              v-model="searchForm.deptName"
              placeholder="请输入部门名称"
              clearable
              style="width: 160px"
              @input="handleSearch"
              @clear="handleSearch"
            />
          </el-form-item>
          <el-form-item label="部门编码">
            <el-input
              v-model="searchForm.deptCode"
              placeholder="请输入部门编码"
              clearable
              style="width: 160px"
              @input="handleSearch"
              @clear="handleSearch"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleAdd">
              <el-icon><Plus /></el-icon>
              新增部门
            </el-button>
          </el-form-item>
        </el-form>

        <el-table
          :data="deptList"
          row-key="id"
          border
          default-expand-all
          v-loading="loading"
          style="width: 100%"
        >
          <el-table-column prop="deptName" label="部门名称" min-width="200" />
          <el-table-column prop="deptCode" label="部门编码" width="150" />
          <el-table-column prop="deptType" label="部门类型" width="120">
            <template #default="scope">
              <el-tag
                v-if="scope.row"
                :type="scope.row.deptType === 'COMPANY' ? 'primary' : 'info'"
              >
                {{ scope.row.deptType === 'COMPANY' ? '单位' : '部门' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="leaderName" label="负责人" width="120" />
          <el-table-column prop="phone" label="联系电话" width="150" />
          <el-table-column prop="sortOrder" label="排序" width="80" />
          <el-table-column prop="status" label="状态" width="100">
            <template #default="scope">
              <el-tag
                v-if="scope.row"
                :type="scope.row.status === 'ACTIVE' ? 'success' : 'danger'"
              >
                {{ scope.row.status === 'ACTIVE' ? '正常' : '停用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="180" fixed="right">
            <template #default="scope">
              <template v-if="scope.row">
                <el-button
                  size="small"
                  type="primary"
                  link
                  @click="handleEdit(scope.row)"
                >
                  编辑
                </el-button>
                <el-popconfirm
                  title="确定要删除该部门吗？"
                  @confirm="handleDelete(scope.row.id)"
                >
                  <template #reference>
                    <el-button size="small" type="danger" link>删除</el-button>
                  </template>
                </el-popconfirm>
              </template>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <!-- 新增/编辑弹窗 -->
      <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px">
        <el-form
          ref="formRef"
          :model="formData"
          :rules="rules"
          label-width="100px"
        >
          <el-form-item label="部门编码" prop="deptCode">
            <el-input
              v-model="formData.deptCode"
              placeholder="请输入部门编码"
            />
          </el-form-item>
          <el-form-item label="部门名称" prop="deptName">
            <el-input
              v-model="formData.deptName"
              placeholder="请输入部门名称"
            />
          </el-form-item>
          <el-form-item label="上级部门" prop="parentId">
            <el-tree-select
              v-model="formData.parentId"
              :data="deptTreeData"
              :props="{ label: 'deptName', value: 'id' }"
              placeholder="请选择上级部门"
              check-strictly
              clearable
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="部门类型" prop="deptType">
            <el-select
              v-model="formData.deptType"
              placeholder="请选择部门类型"
              style="width: 100%"
            >
              <el-option label="单位" value="COMPANY" />
              <el-option label="部门" value="DEPT" />
            </el-select>
          </el-form-item>
          <el-form-item label="负责人" prop="leaderName">
            <el-input
              v-model="formData.leaderName"
              placeholder="请输入负责人姓名"
            />
          </el-form-item>
          <el-form-item label="联系电话" prop="phone">
            <el-input v-model="formData.phone" placeholder="请输入联系电话" />
          </el-form-item>
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="formData.email" placeholder="请输入邮箱" />
          </el-form-item>
          <el-form-item label="排序" prop="sortOrder">
            <el-input-number
              v-model="formData.sortOrder"
              :min="0"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-radio-group v-model="formData.status">
              <el-radio value="ACTIVE">正常</el-radio>
              <el-radio value="DISABLED">停用</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="备注" prop="remark">
            <el-input
              v-model="formData.remark"
              type="textarea"
              :rows="3"
              placeholder="请输入备注"
            />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit">确定</el-button>
        </template>
      </el-dialog>
    </div>
  </Page>
</template>

<style lang="scss" scoped>
.dept-container {
  height: 100%;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>

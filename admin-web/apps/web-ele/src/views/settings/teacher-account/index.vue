<template>
  <div>
    <el-card>
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:12px">
        <div style="display:flex; gap:12px; align-items:center">
          <h3 style="margin:0">内部账户管理</h3>
          <el-input v-model="searchQuery" placeholder="搜索用户名/显示名" clearable @clear="onSearch" @keyup.enter.native="onSearch" style="width:320px">
            <template #append>
              <el-button icon="el-icon-search" @click="onSearch" />
            </template>
          </el-input>
        </div>

        <div style="display:flex; gap:8px; align-items:center">
          <el-button plain icon="el-icon-refresh" @click="load" title="刷新" />
          <el-button type="primary" @click="openCreate">新建账号</el-button>
        </div>
      </div>

      <div class="table-wrap" style="overflow:auto">
        <el-table :data="list" border stripe v-loading="loading" style="min-width:1200px">
        <el-table-column prop="username" label="用户名" width="200" />
        <el-table-column prop="displayName" label="显示名" width="220" />
        <el-table-column label="密码" width="220">
          <template #default="scope">
            <div style="display:flex; align-items:center; gap:8px">
              <span v-if="isRevealed(scope.row.id)">{{ scope.row.password || '-' }}</span>
              <span v-else>{{ maskPassword(scope.row.password) }}</span>
              <el-button type="text" size="mini" @click="toggleReveal(scope.row.id)">
                {{ isRevealed(scope.row.id) ? '隐藏' : '显示' }}
              </el-button>
              <el-button type="text" size="mini" @click="copyPassword(scope.row.password)">复制</el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="userType" label="用户类型" width="140" />
        <el-table-column prop="createdTime" label="创建时间" width="180" />
        <el-table-column prop="updatedTime" label="更新时间" width="180" />
        <el-table-column label="状态" width="120">
          <template #default="scope">
            <el-tag :type="scope.row.enabled === 1 ? 'success' : 'info'">
              {{ scope.row.enabled === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="360">
          <template #default="scope">
            <el-space>
              <el-button size="mini" @click="openEdit(scope.row)">编辑</el-button>
              <el-button size="mini" type="warning" @click="handleReset(scope.row)">重置密码</el-button>
              <el-button size="mini" type="danger" @click="handleDelete(scope.row)">删除</el-button>
              <el-button size="mini" @click="handleToggle(scope.row)">{{ scope.row.enabled === 1 ? '禁用' : '启用' }}</el-button>
            </el-space>
          </template>
        </el-table-column>
          </el-table>
      </div>

      <div style="display:flex; justify-content:flex-end; margin-top:12px; align-items:center; gap:12px">
        <el-pagination
          background
          :current-page="page"
          :page-size="pageSize"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          :page-sizes="[10,20,50,100]"
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="480px">
      <el-form :model="form" ref="formRef" :rules="rules" label-width="100px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" autocomplete="off" />
        </el-form-item>
        <el-form-item label="显示名" prop="displayName">
          <el-input v-model="form.displayName" />
        </el-form-item>
        <el-form-item label="用户类型" prop="userType">
          <el-select v-model="form.userType" placeholder="请选择用户类型" clearable>
            <el-option label="管理员" value="ADMIN" />
            <el-option label="普通用户" value="USER" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="isCreate" label="密码" prop="password">
          <el-input v-model="form.password" type="password" autocomplete="new-password" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { teacherAccountApi, type TeacherAccount } from '#/api/system/teacher-account';
import type { FormInstance } from 'element-plus';

const list = ref<any[]>([]);
const loading = ref(false);
const page = ref(1);
const pageSize = ref(20);
const total = ref(0);
const searchQuery = ref('');

const dialogVisible = ref(false);
const dialogTitle = ref('新建账号');
const isCreate = ref(true);
const formRef = ref<FormInstance | null>(null);
const form = reactive<Partial<TeacherAccount>>({
  username: '',
  password: '',
  displayName: '',
  enabled: 1,
});

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
};

const load = async () => {
  loading.value = true;
  try {
    const resp = await teacherAccountApi.page({ current: page.value, size: pageSize.value, username: searchQuery.value });
    // 支持两种返回格式：分页对象或数组
    if (resp && (resp as any).records) {
      list.value = (resp as any).records || [];
      total.value = (resp as any).total || list.value.length;
    } else {
      list.value = resp || [];
      total.value = list.value.length;
    }

    // 标准化字段名称，兼容后端返回的 snake_case 或 camelCase
    list.value = list.value.map((r: any) => {
      return {
        ...r,
        // 密码可能存在 password 或 password_hash 或 passwordPlain
        password: r.password || r.password_plain || r.password_hash || r.pwd || '',
        userType: r.userType || r.user_type || r.type || 'USER',
        createdTime: r.createdTime || r.created_time || r.created_at || r.createTime || r.create_time,
        updatedTime: r.updatedTime || r.updated_time || r.updated_at || r.updateTime || r.update_time,
        // enabled 兼容 string/number
        enabled: typeof r.enabled === 'number' ? r.enabled : (r.enabled === '1' || r.enabled === 'true' ? 1 : 0),
      };
    });
  } finally {
    loading.value = false;
  }
};

const openCreate = () => {
  isCreate.value = true;
  dialogTitle.value = '新建账号';
  form.username = '';
  form.password = '';
  form.displayName = '';
  form.enabled = 1;
  dialogVisible.value = true;
};

const openEdit = (row: any) => {
  isCreate.value = false;
  dialogTitle.value = '编辑账号';
  form.username = row.username;
  form.displayName = row.displayName;
  form.enabled = row.enabled;
  form.password = '';
  (form as any).id = row.id;
  dialogVisible.value = true;
};

const submit = async () => {
  try {
    await (formRef.value as any)?.validate?.();
    if (isCreate.value) {
      await teacherAccountApi.create(form as TeacherAccount);
      ElMessage.success('创建成功');
    } else {
      await teacherAccountApi.update((form as any).id, form as TeacherAccount);
      ElMessage.success('更新成功');
    }
    dialogVisible.value = false;
    await load();
  } catch (e: any) {
    ElMessage.error(e?.message || '操作失败');
  }
};

const handleDelete = async (row: any) => {
  try {
    await ElMessageBox.confirm('确认删除该账号吗？', '确认', { type: 'warning' });
    await teacherAccountApi.remove(row.id);
    ElMessage.success('删除成功');
    await load();
  } catch (e) {
    // ignore
  }
};

const handleReset = async (row: any) => {
  try {
    const { value } = await ElMessageBox.prompt('请输入新密码', '重置密码', { inputType: 'password' });
    await teacherAccountApi.resetPassword(row.id, value as string);
    ElMessage.success('重置密码成功');
  } catch (e) {
    // ignore
  }
};

const handleToggle = async (row: any) => {
  await teacherAccountApi.toggle(row.id, row.enabled === 1 ? 0 : 1);
  ElMessage.success('操作成功');
  await load();
};

const onSearch = async () => {
  page.value = 1;
  await load();
};

const handlePageChange = async (p: number) => {
  page.value = p;
  await load();
};

const handleSizeChange = async (s: number) => {
  pageSize.value = s;
  page.value = 1;
  await load();
};

onMounted(() => {
  load();
});
  // 密码显示控制与复制
  const revealed = ref<Record<string, boolean>>({});
  const isRevealed = (id: string) => !!revealed.value[id];
  const toggleReveal = (id: string) => {
    revealed.value[id] = !revealed.value[id];
  };
  const copyPassword = async (pw: string) => {
    try {
      if (!pw) {
        ElMessage.warning('无密码可复制');
        return;
      }
      await navigator.clipboard.writeText(pw);
      ElMessage.success('已复制密码到剪贴板');
    } catch (e) {
      ElMessage.error('复制失败');
    }
  };
  const maskPassword = (pw: string | undefined) => {
    if (!pw) return '-';
    if (pw.length <= 4) return pw.replace(/./g, '*');
    return pw.substring(0, 2) + '****' + pw.substring(pw.length - 2);
  };
</script>

<style scoped>
.dialog-footer {
  text-align: right;
}
</style>



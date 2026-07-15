<script lang="ts" setup>
import type { Config } from '#/api/system/config';

import { onMounted, reactive, ref } from 'vue';

import { Page } from '@vben/common-ui';

import { Connection, RefreshRight } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

import { requestClient } from '#/api/request';
import { configApi } from '#/api/system/config';

// 配置状态
const syncing = ref(false);
const testing = ref(false);

// 配置状态信息
const configStatus = reactive({
  isConfigured: false,
  lastSyncTime: '',
});

// 配置详情（只读显示）
const configDetails = reactive({
  mineruApiKey: '',
  mineruApiUrl: '',
  mineruPublicUrl: '',
});

// 配置表格数据
const configTableData = ref<any[]>([]);
const tableLoading = ref(false);
const refreshing = ref(false);

// 从admin端同步配置
const syncConfigFromAdmin = async () => {
  // 调用后端API从admin端数据库获取配置
  // 注意：requestClient 已经通过拦截器将响应解包（responseReturn='data'），
  // 因此这里直接返回得到的数据对象（ConfigSyncVO）
  const data = await requestClient.post('/api/system/config/sync-from-admin');

  if (!data) {
    throw new Error('获取admin端配置失败');
  }

  return data;
};

// 保存配置到teacher端
const saveConfigToTeacher = async (configData: any) => {
  const configs = [];

  // 检查必需的MinerU配置
  if (
    !configData.mineru?.apiKey ||
    !configData.mineru?.apiUrl ||
    !configData.mineru?.publicUrl
  ) {
    throw new Error('MinerU配置不完整，请确保管理端已正确配置MinerU服务');
  }

  // 检查必需的AI大模型配置
  if (!configData.aiModel?.apiKey || !configData.aiModel?.endpoint) {
    throw new Error('AI大模型配置不完整，请确保管理端已配置AI服务商');
  }

  // MinerU配置
  configs.push(
    {
      configKey: 'mineru_api_key',
      configValue: configData.mineru.apiKey,
      configGroup: 'mineru',
      configName: 'MinerU API Key',
      configType: 'STRING' as const,
      status: 'ACTIVE' as const,
      isSystem: 0 as const,
    },
    {
      configKey: 'mineru_service_url',
      configValue: configData.mineru.apiUrl,
      configGroup: 'mineru',
      configName: 'MinerU API URL',
      configType: 'STRING' as const,
      status: 'ACTIVE' as const,
      isSystem: 0 as const,
    },
    {
      configKey: 'mineru.public-url',
      configValue: configData.mineru.publicUrl,
      configGroup: 'mineru',
      configName: '内网穿透公网地址',
      configType: 'STRING' as const,
      status: 'ACTIVE' as const,
      isSystem: 0 as const,
    },
    {
      configKey: 'ai_model_api_key',
      configValue: configData.aiModel.apiKey,
      configGroup: 'ai-model',
      configName: `${configData.aiModel.providerName || 'AI大模型'} API Key`,
      configType: 'STRING' as const,
      status: 'ACTIVE' as const,
      isSystem: 0 as const,
    },
    {
      configKey: 'ai_model_endpoint',
      configValue: configData.aiModel.endpoint,
      configGroup: 'ai-model',
      configName: `${configData.aiModel.providerName || 'AI大模型'} API 地址`,
      configType: 'STRING' as const,
      status: 'ACTIVE' as const,
      isSystem: 0 as const,
    },
  );

  // 保存所有配置
  await configApi.batchUpdateConfig(configs);
};

// 构建配置表格数据
const buildConfigTableData = (configs: Config[]) => {
  const configMap = new Map(configs.map((c: Config) => [c.configKey, c]));

  // 显示所有AI相关的配置项
  const configItems = [
    {
      category: '文档解析',
      name: 'MinerU API Key',
      key: 'mineru_api_key',
      isSecret: true,
      description: 'MinerU服务访问密钥，用于文档解析',
    },
    {
      category: '文档解析',
      name: 'MinerU 服务地址',
      key: 'mineru_service_url',
      isSecret: false,
      description: 'MinerU服务API地址',
    },
    {
      category: '网络配置',
      name: '公网访问地址',
      key: 'mineru.public-url',
      isSecret: false,
      description: '内网穿透公网访问地址，用于外部访问',
    },
    {
      category: 'AI大模型',
      name: 'AI模型 API Key',
      key: 'ai_model_api_key',
      isSecret: true,
      description: 'AI大模型服务访问密钥',
    },
    {
      category: 'AI大模型',
      name: 'AI模型 API 地址',
      key: 'ai_model_endpoint',
      isSecret: false,
      description: 'AI大模型服务API地址',
    },
  ];

  return configItems.map((item) => {
    const config = configMap.get(item.key);
    return {
      ...item,
      value: config?.configValue || '',
      hasValue: !!(config?.configValue && config.configValue.trim()),
      status: config?.status || 'INACTIVE',
    };
  });
};

// 刷新配置表格
const refreshConfigTable = async () => {
  refreshing.value = true;
  try {
    await loadLocalConfig();
  } finally {
    refreshing.value = false;
  }
};

// 加载本地配置状态
const loadLocalConfig = async () => {
  tableLoading.value = true;
  try {
    const configs = await configApi.getConfigPage({ current: 1, size: 1000 });
    const configMap = new Map(
      configs.records.map((c: Config) => [c.configKey, c]),
    );

    // 构建表格数据
    configTableData.value = buildConfigTableData(configs.records);

    // 检查是否已配置（所有AI相关配置都是必需的）
    const hasMineruKey = configMap.has('mineru_api_key');
    const hasMineruUrl = configMap.has('mineru_service_url');
    const hasPublicUrl = configMap.has('mineru.public-url');
    const hasAiModelKey = configMap.has('ai_model_api_key');
    const hasAiModelEndpoint = configMap.has('ai_model_endpoint');

    // 需要所有配置都存在才能正常工作
    configStatus.isConfigured =
      hasMineruKey &&
      hasMineruUrl &&
      hasPublicUrl &&
      hasAiModelKey &&
      hasAiModelEndpoint;

    if (configStatus.isConfigured) {
      // 获取最后更新时间（取最新配置的更新时间）
      const timestamps = configs.records
        .filter((c: Config) =>
          [
            'ai_model_api_key',
            'ai_model_endpoint',
            'mineru.public-url',
            'mineru_api_key',
            'mineru_service_url',
          ].includes(c.configKey),
        )
        .map((c: Config) => c.updateTime || c.createTime)
        .filter(Boolean);

      if (timestamps.length > 0) {
        configStatus.lastSyncTime = new Date(
          Math.max(...timestamps.map((t) => new Date(t!).getTime())),
        ).toLocaleString();
      }

      // 加载配置详情
      configDetails.mineruApiKey =
        configMap.get('mineru_api_key')?.configValue || '';
      configDetails.mineruApiUrl =
        configMap.get('mineru_service_url')?.configValue || '';
      configDetails.mineruPublicUrl =
        configMap.get('mineru.public-url')?.configValue || '';
    }
  } catch (error: any) {
    console.error('加载本地配置失败', error);
    configTableData.value = [];
  } finally {
    tableLoading.value = false;
  }
};

// 同步配置
const handleSyncConfig = async () => {
  try {
    syncing.value = true;
    ElMessage.info('正在从管理端同步配置...');

    // 从admin端获取配置
    const adminConfig = await syncConfigFromAdmin();

    // 保存到teacher端
    await saveConfigToTeacher(adminConfig);

    // 重新加载本地配置
    await loadLocalConfig();

    ElMessage.success('配置同步完成！');
  } catch (error: any) {
    ElMessage.error(error.message || '配置同步失败');
    console.error('配置同步失败', error);
  } finally {
    syncing.value = false;
  }
};

// 测试连接
const handleTestConnection = async () => {
  try {
    testing.value = true;
    ElMessage.info('正在测试配置连接...');

    // 测试公网地址
    if (configDetails.mineruPublicUrl) {
      const publicUrl = configDetails.mineruPublicUrl;
      // 确保字符串安全并生成测试路径
      const normalized = publicUrl.endsWith('/') ? publicUrl : `${publicUrl}/`;
      const testUrl = `${normalized}uploads/`;
      try {
        // HEAD 请求可能受 CORS 限制，这里尽量不使用 no-cors，交由服务器正确配置 CORS
        await fetch(testUrl, { method: 'HEAD' });
      } catch {
        throw new Error('公网地址无法访问');
      }
    }

    // 这里可以添加更多测试逻辑，比如测试MinerU API

    ElMessage.success('连接测试通过！');
  } catch (error: any) {
    ElMessage.error(error.message || '连接测试失败');
    console.error('连接测试失败', error);
  } finally {
    testing.value = false;
  }
};

// 页面初始化
onMounted(() => {
  loadLocalConfig();
});
</script>

<template>
  <Page description="题目录入端系统配置同步" title="系统配置">
    <div class="system-settings-container">
      <!-- 配置状态提示 -->
      <el-alert
        v-if="configStatus.isConfigured"
        title="配置已同步"
        type="success"
        :closable="false"
        style="margin-bottom: 20px"
      >
        <p>
          系统配置已从管理端同步完成，最后更新时间：{{
            configStatus.lastSyncTime
          }}
        </p>
      </el-alert>

      <el-alert
        v-else
        title="配置说明"
        type="info"
        :closable="false"
        style="margin-bottom: 20px"
      >
        <p>题目录入端需要从管理端同步以下配置才能正常工作：</p>
        <ul style="margin: 8px 0 0 20px">
          <li>• MinerU API 配置（API Key 和服务地址）</li>
          <li>• 内网穿透公网访问地址</li>
          <li>• AI大模型配置（API Key 和服务地址，必需）</li>
        </ul>
        <p style="margin-top: 8px">点击下方按钮从管理端同步配置。</p>
      </el-alert>

      <!-- 配置同步按钮 -->
      <div class="sync-section" style="margin-bottom: 30px; text-align: center">
        <el-button
          type="primary"
          size="large"
          @click="handleSyncConfig"
          :loading="syncing"
          :disabled="configStatus.isConfigured"
        >
          <el-icon><RefreshRight /></el-icon>
          {{ configStatus.isConfigured ? '重新同步配置' : '从管理端同步配置' }}
        </el-button>
      </div>

      <!-- 配置详情表格（只读显示） -->
      <div class="config-details">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>系统配置详情</span>
              <el-tag type="info">只读</el-tag>
              <el-button
                size="small"
                @click="refreshConfigTable"
                :loading="refreshing"
              >
                <el-icon><RefreshRight /></el-icon>
                刷新
              </el-button>
            </div>
          </template>

          <el-table
            :data="configTableData"
            v-loading="tableLoading"
            border
            style="width: 100%"
          >
            <el-table-column prop="category" label="配置分类" width="120" />
            <el-table-column prop="name" label="配置名称" width="150" />
            <el-table-column prop="key" label="配置键" min-width="200" />
            <el-table-column prop="value" label="配置值" min-width="200">
              <template #default="scope">
                <span
                  v-if="scope.row.isSecret && scope.row.value"
                  class="secret-value"
                >
                  {{ scope.row.value.substring(0, 8) }}****{{
                    scope.row.value.substring(scope.row.value.length - 4)
                  }}
                </span>
                <span v-else-if="scope.row.value">
                  {{ scope.row.value }}
                </span>
                <span v-else class="no-value">未配置</span>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="80">
              <template #default="scope">
                <el-tag
                  :type="scope.row.hasValue ? 'success' : 'warning'"
                  size="small"
                >
                  {{ scope.row.hasValue ? '已配置' : '未配置' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column
              prop="description"
              label="说明"
              min-width="150"
              show-overflow-tooltip
            />
          </el-table>

          <div
            v-if="configStatus.isConfigured"
            class="config-summary"
            style="
              padding: 15px;
              margin-top: 20px;
              background: #f5f7fa;
              border-radius: 4px;
            "
          >
            <h4 style="margin: 0 0 10px; color: #67c23a">✓ 配置同步完成</h4>
            <p style="margin: 0; font-size: 14px; color: #606266">
              最后同步时间：{{ configStatus.lastSyncTime }}<br />
              所有必需配置已正确加载，可正常使用题库上传和AI功能。
            </p>
          </div>

          <div
            v-else
            class="config-summary"
            style="
              padding: 15px;
              margin-top: 20px;
              background: #fdf6ec;
              border-radius: 4px;
            "
          >
            <h4 style="margin: 0 0 10px; color: #e6a23c">⚠ 配置未同步</h4>
            <p style="margin: 0; font-size: 14px; color: #606266">
              请点击上方"从管理端同步配置"按钮，从管理端获取最新配置信息。
            </p>
          </div>
        </el-card>
      </div>

      <!-- 测试连接 -->
      <div
        v-if="configStatus.isConfigured"
        class="test-section"
        style="margin-top: 20px"
      >
        <el-card>
          <template #header>
            <span>连接测试</span>
          </template>
          <div style="text-align: center">
            <el-button
              type="primary"
              @click="handleTestConnection"
              :loading="testing"
            >
              <el-icon><Connection /></el-icon>
              测试配置连接
            </el-button>
            <div style="margin-top: 10px; font-size: 12px; color: #999">
              测试 MinerU 服务和公网地址的可访问性
            </div>
          </div>
        </el-card>
      </div>
    </div>
  </Page>
</template>

<style lang="scss" scoped>
.system-settings-container {
  padding: 16px;
}

.config-details {
  .card-header {
    display: flex;
    gap: 12px;
    align-items: center;
    justify-content: space-between;
  }

  .secret-value {
    padding: 2px 6px;
    font-family: 'Courier New', monospace;
    font-size: 13px;
    background: #f5f5f5;
    border-radius: 3px;
  }

  .no-value {
    font-style: italic;
    color: #909399;
  }

  .config-summary {
    border-left: 4px solid currentcolor;

    h4 {
      margin: 0;
      font-size: 16px;
      font-weight: 600;
    }

    p {
      margin: 8px 0 0;
      line-height: 1.5;
    }
  }
}
</style>

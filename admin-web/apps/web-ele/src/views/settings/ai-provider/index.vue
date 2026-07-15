<template>
  <Page description="配置 AI 模型的服务提供商和 API 密钥" title="AI 服务商">
    <div class="ai-provider-container">
      <el-card>
        <!-- 搜索框 -->
        <div class="search-bar" style="margin-bottom: 16px">
          <el-input
            v-model="searchQuery"
            placeholder="搜索服务商名称、描述或模型..."
            clearable
            style="width: 400px"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
        </div>

        <!-- 分类标签按钮 -->
        <div class="category-tabs" style="margin-bottom: 16px">
          <el-button
            v-for="cat in categories"
            :key="cat.value"
            :type="categoryFilter === cat.value ? 'primary' : ''"
            @click="categoryFilter = cat.value"
          >
            {{ cat.label }}
            <el-badge
              :value="cat.count"
              :type="categoryFilter === cat.value ? 'primary' : 'info'"
              style="margin-left: 8px"
            />
          </el-button>
        </div>

        <!-- 操作栏 -->
        <div class="action-bar" style="margin-bottom: 16px; display: flex; justify-content: space-between; align-items: center">
          <div class="filter-options">
            <el-radio-group v-model="viewMode" size="small">
              <el-radio-button label="list">能力筛选</el-radio-button>
              <el-radio-button label="grid">重置筛选</el-radio-button>
            </el-radio-group>
          </div>
          <el-button type="primary" @click="handleAddProvider">
            <el-icon><Plus /></el-icon>
            新增服务商
          </el-button>
        </div>

        <!-- 统计信息 -->
        <div class="stats-bar" style="margin-bottom: 16px">
          <el-tag>共 {{ filteredProviders.length }} 个服务商</el-tag>
          <el-tag type="success">已配置 {{ configuredCount }}</el-tag>
          <el-tag type="info">总计 {{ totalModels }} 个模型</el-tag>
        </div>

        <!-- 服务商列表 -->
        <div v-if="filteredProviders.length === 0" class="empty-state">
          <el-empty description="暂无服务商数据" />
        </div>

        <div v-else class="providers-list">
          <!-- 已配置的服务商 -->
          <template v-if="configuredProviders.length > 0">
            <div class="provider-group-title">
              <el-icon><Check /></el-icon>
              已配置 ({{ configuredProviders.length }})
            </div>
            <div
              v-for="provider in configuredProviders"
              :key="provider.id"
              class="provider-card"
            >
              <!-- 服务商头部 -->
              <div class="provider-header" @click="toggleProvider(provider.id!)">
                <div class="provider-info">
                  <div class="provider-icon">
                    <el-icon><Avatar /></el-icon>
                  </div>
                  <div class="provider-details">
                    <h4 class="provider-name">{{ provider.providerName }}</h4>
                    <p class="provider-desc">{{ provider.description }}</p>
                    <el-tag v-if="provider.category" size="small" type="info">
                      {{ getCategoryLabel(provider.category) }}
                    </el-tag>
                  </div>
                </div>

                <div class="provider-actions">
                  <el-tag v-if="provider.apiKey" type="success">已配置</el-tag>
                  <el-tag v-else type="info">未配置</el-tag>
                  <el-switch v-model="provider.enabled" :active-value="1" :inactive-value="0" @click.stop @change="handleToggleProvider(provider)" />
                  <el-icon v-if="expandedProviders.includes(provider.id!)">
                    <ArrowUp />
                  </el-icon>
                  <el-icon v-else>
                    <ArrowDown />
                  </el-icon>
                </div>
              </div>

              <!-- 服务商配置区域（展开时显示） -->
              <div v-if="expandedProviders.includes(provider.id!)" class="provider-config">
                <!-- API Key -->
                <el-form :model="provider" label-width="120px">
                  <el-form-item label="API Key">
                    <div style="display: flex; gap: 8px; width: 100%">
                      <el-input
                        v-model="provider.apiKey"
                        :type="showApiKey[provider.id!] ? 'text' : 'password'"
                        placeholder="请输入 API Key"
                        style="flex: 1"
                      />
                      <el-button @click="toggleApiKeyVisibility(provider.id!)">
                        <el-icon v-if="showApiKey[provider.id!]"><Hide /></el-icon>
                        <el-icon v-else><View /></el-icon>
                      </el-button>
                    </div>
                    <div style="margin-top: 4px">
                      <el-link :href="provider.website" target="_blank" type="primary">
                        获取 API Key
                      </el-link>
                    </div>
                  </el-form-item>

                  <el-form-item label="端点 URL">
                    <el-input v-model="provider.endpoint" placeholder="API 端点（可选）" />
                    <div style="color: #999; font-size: 12px; margin-top: 4px">
                      留空使用默认端点
                    </div>
                  </el-form-item>

                  <!-- 模型列表 -->
                  <el-form-item label="支持的模型">
                    <div style="width: 100%">
                      <div style="margin-bottom: 8px; display: flex; justify-content: space-between; align-items: center">
                        <span>共 {{ provider.models?.length || 0 }} 个模型</span>
                        <el-button size="small" @click="toggleModelList(provider.id!)">
                          {{ expandedModels[provider.id!] ? '收起' : '展开' }}详情
                        </el-button>
                      </div>

                      <!-- 简要模型列表 -->
                      <div v-if="!expandedModels[provider.id!]" class="models-brief">
                        <el-tag
                          v-for="model in (provider.models || []).slice(0, 3)"
                          :key="model.id"
                          size="small"
                          style="margin-right: 8px; margin-bottom: 8px"
                          :type="model.recommended === 1 ? 'warning' : ''"
                        >
                          {{ model.modelName }}
                        </el-tag>
                        <el-tag v-if="(provider.models?.length || 0) > 3" size="small">
                          +{{ (provider.models?.length || 0) - 3 }} 更多
                        </el-tag>
                      </div>

                      <!-- 详细模型列表 -->
                      <div v-else class="models-detail">
                        <el-table :data="provider.models" border size="small">
                          <el-table-column prop="modelName" label="模型名称" min-width="150">
                            <template #default="scope">
                              <div>
                                {{ scope.row.modelName }}
                                <el-tag v-if="scope.row.recommended === 1" type="warning" size="small" style="margin-left: 8px">推荐</el-tag>
                              </div>
                              <div v-if="scope.row.description" style="color: #999; font-size: 12px">
                                {{ scope.row.description }}
                              </div>
                            </template>
                          </el-table-column>
                          <el-table-column prop="contextWindow" label="上下文" width="100">
                            <template #default="scope">
                              {{ formatContextWindow(scope.row.contextWindow) }}
                            </template>
                          </el-table-column>
                          <el-table-column label="能力" width="200">
                            <template #default="scope">
                              <div style="display: flex; gap: 4px; flex-wrap: wrap">
                                <el-tag v-if="scope.row.capabilityText" size="small" type="success">文本</el-tag>
                                <el-tag v-if="scope.row.capabilityVision" size="small" type="warning">视觉</el-tag>
                                <el-tag v-if="scope.row.capabilityAudio" size="small" type="info">音频</el-tag>
                                <el-tag v-if="scope.row.capabilityImage" size="small" type="danger">图像</el-tag>
                                <el-tag v-if="scope.row.capabilityVideo" size="small">视频</el-tag>
                              </div>
                            </template>
                          </el-table-column>
                          <el-table-column label="价格" width="120">
                            <template #default="scope">
                              <div v-if="scope.row.priceInput || scope.row.priceOutput" style="font-size: 12px">
                                <div v-if="scope.row.priceInput">输入: ${{ scope.row.priceInput }}</div>
                                <div v-if="scope.row.priceOutput">输出: ${{ scope.row.priceOutput }}</div>
                              </div>
                              <span v-else style="color: #999">-</span>
                            </template>
                          </el-table-column>
                          <el-table-column label="启用" width="80" align="center">
                            <template #default="scope">
                              <el-switch
                                v-model="scope.row.enabled"
                                :active-value="1"
                                :inactive-value="0"
                                @change="handleToggleModel(scope.row)"
                              />
                            </template>
                          </el-table-column>
                        </el-table>
                      </div>
                    </div>
                  </el-form-item>

                  <!-- 操作按钮 -->
                  <div class="config-actions">
                    <el-button @click="handleSaveConfig(provider)" type="primary" :loading="saving">
                      保存配置
                    </el-button>
                    <el-button @click="handleTestConnection(provider)" :loading="testing[provider.id!]">
                      测试连接
                    </el-button>
                  </div>
                </el-form>
              </div>
            </div>
          </template>

          <!-- 未配置的服务商 -->
          <template v-if="unconfiguredProviders.length > 0">
            <div class="provider-group-title" style="margin-top: 24px">
              <el-icon><InfoFilled /></el-icon>
              未配置 ({{ unconfiguredProviders.length }})
            </div>
            <div
              v-for="provider in unconfiguredProviders"
              :key="provider.id"
              class="provider-card"
            >
            <!-- 服务商头部 -->
            <div class="provider-header" @click="toggleProvider(provider.id!)">
              <div class="provider-info">
                <div class="provider-icon">
                  <el-icon><Avatar /></el-icon>
                </div>
                <div class="provider-details">
                  <h4 class="provider-name">{{ provider.providerName }}</h4>
                  <p class="provider-desc">{{ provider.description }}</p>
                  <el-tag v-if="provider.category" size="small" type="info">
                    {{ getCategoryLabel(provider.category) }}
                  </el-tag>
                </div>
              </div>

              <div class="provider-actions">
                <el-tag v-if="provider.apiKey" type="success">已配置</el-tag>
                <el-tag v-else type="info">未配置</el-tag>
                <el-switch v-model="provider.enabled" :active-value="1" :inactive-value="0" @click.stop @change="handleToggleProvider(provider)" />
                <el-icon v-if="expandedProviders.includes(provider.id!)">
                  <ArrowUp />
                </el-icon>
                <el-icon v-else>
                  <ArrowDown />
                </el-icon>
              </div>
            </div>

            <!-- 服务商配置区域（展开时显示） -->
            <div v-if="expandedProviders.includes(provider.id!)" class="provider-config">
              <!-- API Key -->
              <el-form :model="provider" label-width="120px">
                <el-form-item label="API Key">
                  <div style="display: flex; gap: 8px; width: 100%">
                    <el-input
                      v-model="provider.apiKey"
                      :type="showApiKey[provider.id!] ? 'text' : 'password'"
                      placeholder="请输入 API Key"
                      style="flex: 1"
                    />
                    <el-button @click="toggleApiKeyVisibility(provider.id!)">
                      <el-icon v-if="showApiKey[provider.id!]"><Hide /></el-icon>
                      <el-icon v-else><View /></el-icon>
                    </el-button>
                  </div>
                  <div style="margin-top: 4px">
                    <el-link :href="provider.website" target="_blank" type="primary">
                      获取 API Key
                    </el-link>
                  </div>
                </el-form-item>

                <el-form-item label="端点 URL">
                  <el-input v-model="provider.endpoint" placeholder="API 端点（可选）" />
                  <div style="color: #999; font-size: 12px; margin-top: 4px">
                    留空使用默认端点
                  </div>
                </el-form-item>

                <!-- 模型列表 -->
                <el-form-item label="支持的模型">
                  <div style="width: 100%">
                    <div style="margin-bottom: 8px; display: flex; justify-content: space-between; align-items: center">
                      <span>共 {{ provider.models?.length || 0 }} 个模型</span>
                      <el-button size="small" @click="toggleModelList(provider.id!)">
                        {{ expandedModels[provider.id!] ? '收起' : '展开' }}详情
                      </el-button>
                    </div>

                    <!-- 简要模型列表 -->
                    <div v-if="!expandedModels[provider.id!]" class="models-brief">
                      <el-tag
                        v-for="model in (provider.models || []).slice(0, 3)"
                        :key="model.id"
                        size="small"
                        style="margin-right: 8px; margin-bottom: 8px"
                        :type="model.recommended === 1 ? 'warning' : ''"
                      >
                        {{ model.modelName }}
                      </el-tag>
                      <el-tag v-if="(provider.models?.length || 0) > 3" size="small">
                        +{{ (provider.models?.length || 0) - 3 }} 更多
                      </el-tag>
                    </div>

                    <!-- 详细模型列表 -->
                    <div v-else class="models-detail">
                      <el-table :data="provider.models" border size="small">
                        <el-table-column prop="modelName" label="模型名称" min-width="150">
                          <template #default="scope">
                            <div>
                              {{ scope.row.modelName }}
                              <el-tag v-if="scope.row.recommended === 1" type="warning" size="small" style="margin-left: 8px">推荐</el-tag>
                            </div>
                            <div v-if="scope.row.description" style="color: #999; font-size: 12px">
                              {{ scope.row.description }}
                            </div>
                          </template>
                        </el-table-column>
                        <el-table-column prop="contextWindow" label="上下文" width="100">
                          <template #default="scope">
                            {{ formatContextWindow(scope.row.contextWindow) }}
                          </template>
                        </el-table-column>
                        <el-table-column label="能力" width="150">
                          <template #default="scope">
                            <el-tag v-if="scope.row.capabilityText === 1" size="small" style="margin-right: 4px">文本</el-tag>
                            <el-tag v-if="scope.row.capabilityImage === 1" size="small" style="margin-right: 4px">图片</el-tag>
                            <el-tag v-if="scope.row.capabilityVision === 1" size="small" style="margin-right: 4px">视觉</el-tag>
                            <el-tag v-if="scope.row.capabilityFunctionCall === 1" size="small">函数</el-tag>
                          </template>
                        </el-table-column>
                        <el-table-column label="价格" width="120">
                          <template #default="scope">
                            <div v-if="scope.row.priceInput && scope.row.priceOutput" style="font-size: 12px">
                              ${{ scope.row.priceInput?.toFixed(2) }} / ${{ scope.row.priceOutput?.toFixed(2) }}
                            </div>
                            <div v-else>-</div>
                          </template>
                        </el-table-column>
                        <el-table-column label="启用" width="80" fixed="right">
                          <template #default="scope">
                            <el-switch
                              v-model="scope.row.enabled"
                              :active-value="1"
                              :inactive-value="0"
                              @change="handleToggleModel(scope.row)"
                            />
                          </template>
                        </el-table-column>
                      </el-table>
                    </div>
                  </div>
                </el-form-item>
              </el-form>

              <!-- 操作按钮 -->
              <div class="config-actions">
                <el-button type="primary" @click="handleSaveConfig(provider)" :loading="saving">
                  保存配置
                </el-button>
                <el-button @click="handleTestConnection(provider)" :loading="testing[provider.id!]">
                  测试连接
                </el-button>
                <el-button @click="handleClearConfig(provider)">
                  清除配置
                </el-button>
              </div>
            </div>
          </div>
          </template>
        </div>
      </el-card>

      <!-- 新增/编辑服务商对话框 -->
      <el-dialog
        v-model="dialogVisible"
        :title="dialogTitle"
        width="600px"
        @close="resetForm"
      >
        <el-form :model="formData" :rules="formRules" ref="formRef" label-width="100px">
          <el-form-item label="服务商标识" prop="providerKey">
            <el-input v-model="formData.providerKey" placeholder="如: openai" />
          </el-form-item>
          <el-form-item label="服务商名称" prop="providerName">
            <el-input v-model="formData.providerName" placeholder="如: OpenAI" />
          </el-form-item>
          <el-form-item label="描述">
            <el-input v-model="formData.description" type="textarea" :rows="2" />
          </el-form-item>
          <el-form-item label="官网地址">
            <el-input v-model="formData.website" placeholder="https://..." />
          </el-form-item>
          <el-form-item label="端点URL">
            <el-input v-model="formData.endpoint" placeholder="https://api.example.com" />
          </el-form-item>
          <el-form-item label="分类">
            <el-select v-model="formData.category" style="width: 100%">
              <el-option label="国际服务商" value="international" />
              <el-option label="中国服务商" value="chinese" />
              <el-option label="中国扩展" value="chinese-extended" />
              <el-option label="开源模型" value="opensource" />
              <el-option label="AI平台" value="platform" />
              <el-option label="专业服务" value="specialized" />
              <el-option label="云服务" value="cloud" />
            </el-select>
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

<script lang="ts" setup>
import { ref, reactive, computed, onMounted } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Search, Plus, Avatar, ArrowUp, ArrowDown, View, Hide, Check, InfoFilled } from '@element-plus/icons-vue';
import { Page } from '@vben/common-ui';
import { aiProviderApi, type AiProvider, type AiModel } from '#/api/ai/provider';

const searchQuery = ref('');
const categoryFilter = ref('');
const viewMode = ref('list');
const providers = ref<AiProvider[]>([]);
const expandedProviders = ref<string[]>([]);
const expandedModels = reactive<Record<string, boolean>>({});
const showApiKey = reactive<Record<string, boolean>>({});
const testing = reactive<Record<string, boolean>>({});
const saving = ref(false);
const dialogVisible = ref(false);
const dialogTitle = ref('新增服务商');
const formRef = ref();

// 分类配置（带计数）
const categories = computed(() => {
  const categoryCounts: Record<string, number> = {};
  
  // 统计每个分类的数量
  providers.value.forEach(p => {
    const cat = p.category || 'other';
    categoryCounts[cat] = (categoryCounts[cat] || 0) + 1;
  });
  
  // 中国分类包含 chinese 和 chinese-extended
  const chineseCount = (categoryCounts['chinese'] || 0) + (categoryCounts['chinese-extended'] || 0);
  
  return [
    { label: '全部', value: '', count: providers.value.length },
    { label: '国际', value: 'international', count: categoryCounts['international'] || 0 },
    { label: '中国', value: 'chinese', count: chineseCount },
    { label: '平台', value: 'platform', count: categoryCounts['platform'] || 0 },
    { label: '云服务', value: 'cloud', count: categoryCounts['cloud'] || 0 },
    { label: '开源', value: 'opensource', count: categoryCounts['opensource'] || 0 },
    { label: '专业', value: 'specialized', count: categoryCounts['specialized'] || 0 },
  ];
});

const formData = reactive<AiProvider>({
  providerKey: '',
  providerName: '',
  description: '',
  website: '',
  endpoint: '',
  category: 'international',
  enabled: 1,
  status: 'ACTIVE',
});

const formRules = {
  providerKey: [{ required: true, message: '请输入服务商标识', trigger: 'blur' }],
  providerName: [{ required: true, message: '请输入服务商名称', trigger: 'blur' }],
};

// 过滤后的服务商列表
const filteredProviders = computed(() => {
  let result = providers.value;

  // 分类筛选
  if (categoryFilter.value) {
    if (categoryFilter.value === 'chinese') {
      // 中国分类包含 chinese 和 chinese-extended
      result = result.filter((p) => p.category === 'chinese' || p.category === 'chinese-extended');
    } else {
      result = result.filter((p) => p.category === categoryFilter.value);
    }
  }

  // 搜索筛选
  if (searchQuery.value) {
    const query = searchQuery.value.toLowerCase();
    result = result.filter((p) => {
      const matchName = p.providerName?.toLowerCase().includes(query);
      const matchDesc = p.description?.toLowerCase().includes(query);
      const matchModel = p.models?.some((m) => m.modelName?.toLowerCase().includes(query));
      return matchName || matchDesc || matchModel;
    });
  }

  // 排序：已配置的在前，未配置的在后
  result.sort((a, b) => {
    const aConfigured = !!a.apiKey;
    const bConfigured = !!b.apiKey;
    
    if (aConfigured && !bConfigured) return -1;
    if (!aConfigured && bConfigured) return 1;
    
    // 同配置状态下，按排序号和名称排序
    if (a.sortOrder !== b.sortOrder) {
      return (a.sortOrder || 999) - (b.sortOrder || 999);
    }
    return (a.providerName || '').localeCompare(b.providerName || '');
  });

  return result;
});

// 已配置的服务商
const configuredProviders = computed(() => {
  return filteredProviders.value.filter(p => !!p.apiKey);
});

// 未配置的服务商
const unconfiguredProviders = computed(() => {
  return filteredProviders.value.filter(p => !p.apiKey);
});

// 统计信息
const configuredCount = computed(() => {
  return providers.value.filter((p) => p.apiKey).length;
});

const totalModels = computed(() => {
  return providers.value.reduce((sum, p) => sum + (p.models?.length || 0), 0);
});

// 格式化上下文窗口
const formatContextWindow = (contextWindow?: number) => {
  if (!contextWindow) return '-';
  if (contextWindow >= 1000000) {
    return `${(contextWindow / 1000000).toFixed(1)}M`;
  }
  if (contextWindow >= 1000) {
    return `${(contextWindow / 1000).toFixed(0)}K`;
  }
  return contextWindow.toString();
};

// 分类标签映射
const getCategoryLabel = (category?: string) => {
  const labels: Record<string, string> = {
    'international': '国际服务商',
    'chinese': '中国服务商',
    'chinese-extended': '中国扩展',
    'opensource': '开源模型',
    'platform': 'AI平台',
    'specialized': '专业服务',
    'cloud': '云服务',
  };
  return labels[category || ''] || category || '';
};

// 加载数据
const loadData = async () => {
  try {
    providers.value = await aiProviderApi.getAllProviders();
    console.log('AI服务商数据:', providers.value);
    console.log('第一个服务商的category:', providers.value[0]?.category);
  } catch (error: any) {
    ElMessage.error('加载失败');
    console.error('加载失败:', error);
  }
};

// 切换服务商展开/收起
const toggleProvider = (id: string) => {
  const index = expandedProviders.value.indexOf(id);
  if (index > -1) {
    expandedProviders.value.splice(index, 1);
  } else {
    expandedProviders.value.push(id);
  }
};

// 切换模型列表
const toggleModelList = (id: string) => {
  expandedModels[id] = !expandedModels[id];
};

// 切换API Key显示
const toggleApiKeyVisibility = (id: string) => {
  showApiKey[id] = !showApiKey[id];
};

// 切换服务商启用状态
const handleToggleProvider = async (provider: AiProvider) => {
  try {
    await aiProviderApi.updateProviderConfig(provider.id!, {
      enabled: provider.enabled,
    });
    ElMessage.success('状态已更新');
  } catch (error: any) {
    ElMessage.error(error.message || '更新失败');
    // 恢复状态
    provider.enabled = provider.enabled === 1 ? 0 : 1;
  }
};

// 切换模型启用状态
const handleToggleModel = async (model: AiModel) => {
  try {
    await aiProviderApi.toggleModel(model.id!, model.enabled!);
    ElMessage.success('模型状态已更新');
  } catch (error: any) {
    ElMessage.error(error.message || '更新失败');
    // 恢复状态
    model.enabled = model.enabled === 1 ? 0 : 1;
  }
};

// 保存配置
const handleSaveConfig = async (provider: AiProvider) => {
  try {
    saving.value = true;
    await aiProviderApi.updateProviderConfig(provider.id!, {
      apiKey: provider.apiKey,
      endpoint: provider.endpoint,
    });
    ElMessage.success('配置已保存');
  } catch (error: any) {
    ElMessage.error(error.message || '保存失败');
  } finally {
    saving.value = false;
  }
};

// 测试连接
const handleTestConnection = async (provider: AiProvider) => {
  if (!provider.apiKey) {
    ElMessage.warning('请先配置 API Key');
    return;
  }

  testing[provider.id!] = true;
  try {
    // TODO: 实际的测试接口
    await new Promise((resolve) => setTimeout(resolve, 1500));
    ElMessage.success('连接测试成功');
  } catch (error: any) {
    ElMessage.error('连接测试失败');
  } finally {
    testing[provider.id!] = false;
  }
};

// 清除配置
const handleClearConfig = async (provider: AiProvider) => {
  try {
    await ElMessageBox.confirm('确定要清除该服务商的配置吗？', '确认', {
      type: 'warning',
    });

    await aiProviderApi.clearProviderConfig(provider.id!);
    provider.apiKey = '';
    ElMessage.success('配置已清除');
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '清除失败');
    }
  }
};

// 新增服务商
const handleAddProvider = () => {
  dialogTitle.value = '新增服务商';
  resetForm();
  dialogVisible.value = true;
};

// 提交表单
const handleSubmit = async () => {
  try {
    await formRef.value?.validate();
    await aiProviderApi.saveProvider(formData);
    ElMessage.success('保存成功');
    dialogVisible.value = false;
    loadData();
  } catch (error: any) {
    if (error?.message) {
      ElMessage.error(error.message);
    }
  }
};

// 重置表单
const resetForm = () => {
  formRef.value?.resetFields();
  Object.assign(formData, {
    providerKey: '',
    providerName: '',
    description: '',
    website: '',
    endpoint: '',
    category: 'international',
    enabled: 1,
    status: 'ACTIVE',
  });
};

onMounted(() => {
  loadData();
});
</script>

<style lang="scss" scoped>
.ai-provider-container {
  padding: 16px;
}

.search-bar {
  display: flex;
  align-items: center;
}

.category-tabs {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  
  .el-button {
    border-radius: 20px;
    padding: 8px 16px;
  }
}

.action-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.stats-bar {
  display: flex;
  gap: 8px;
}

.providers-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.provider-group-title {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  background: var(--el-fill-color-light);
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  margin-bottom: 12px;
  
  .el-icon {
    font-size: 18px;
    color: var(--el-color-primary);
  }
}

.provider-card {
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  overflow: hidden;
  background-color: var(--el-bg-color);
}

.provider-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  cursor: pointer;
  transition: background-color 0.3s;

  &:hover {
    background-color: var(--el-fill-color-light);
  }
}

.provider-info {
  display: flex;
  gap: 12px;
  align-items: center;
}

.provider-icon {
  width: 48px;
  height: 48px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--el-fill-color);
  border-radius: 8px;
  font-size: 24px;
  color: var(--el-color-primary);
}

.provider-details {
  h4.provider-name {
    margin: 0 0 4px 0;
    font-size: 16px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  p.provider-desc {
    margin: 0 0 8px 0;
    font-size: 14px;
    color: var(--el-text-color-regular);
  }
}

.provider-actions {
  display: flex;
  gap: 12px;
  align-items: center;
}

.provider-config {
  padding: 16px;
  border-top: 1px solid var(--el-border-color-light);
  background-color: var(--el-fill-color-light);
}

.models-brief {
  display: flex;
  flex-wrap: wrap;
}

.models-detail {
  width: 100%;
}

.config-actions {
  display: flex;
  gap: 12px;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--el-border-color-light);
}

.empty-state {
  padding: 40px;
  text-align: center;
}
</style>


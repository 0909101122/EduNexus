<template>
  <div class="knowledge-point-container">
    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stats-row">
      <el-col :span="6">
        <el-card shadow="hover" class="stats-card">
          <div class="stats-content">
            <div class="stats-icon primary">
              <el-icon><Star /></el-icon>
            </div>
            <div class="stats-info">
              <div class="stats-value">{{ stats.totalKnowledgePoints }}</div>
              <div class="stats-label">知识点总数</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stats-card">
          <div class="stats-content">
            <div class="stats-icon success">
              <el-icon><Connection /></el-icon>
            </div>
            <div class="stats-info">
              <div class="stats-value">{{ stats.totalDependencies }}</div>
              <div class="stats-label">依赖关系</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stats-card">
          <div class="stats-content">
            <div class="stats-icon warning">
              <el-icon><Edit /></el-icon>
            </div>
            <div class="stats-info">
              <div class="stats-value">{{ stats.totalQuestions }}</div>
              <div class="stats-label">关联题目</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stats-card">
          <div class="stats-content">
            <div class="stats-icon info">
              <el-icon><Document /></el-icon>
            </div>
            <div class="stats-info">
              <div class="stats-value">{{ stats.totalEditions }}</div>
              <div class="stats-label">教材版本</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 筛选面板 -->
    <el-card class="filter-card" shadow="never">
      <el-form :inline="true" :model="searchForm">
        <!-- ⭐ 数据源选择 -->
        <el-form-item label="数据源">
          <el-radio-group v-model="dataSource" @change="handleDataSourceChange">
            <el-radio-button value="postgres">
              <el-icon><Coin /></el-icon> PostgreSQL
            </el-radio-button>
            <el-radio-button value="neo4j">
              <el-icon><Share /></el-icon> Neo4j 图谱
            </el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="年级">
          <el-select v-model="searchForm.grade" placeholder="全部年级" clearable style="width: 150px">
            <el-option v-for="g in grades" :key="g" :label="g" :value="g" />
          </el-select>
        </el-form-item>

        <el-form-item label="学科">
          <el-select v-model="searchForm.subjectType" placeholder="全部学科" clearable style="width: 150px">
            <el-option label="数学" value="数学" />
            <el-option label="语文" value="语文" />
            <el-option label="英语" value="英语" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="dataSource === 'neo4j'" label="学期">
          <el-select v-model="searchForm.semester" placeholder="全部学期" clearable style="width: 120px">
            <el-option label="上册" value="上册" />
            <el-option label="下册" value="下册" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="dataSource === 'neo4j'" label="教材版本">
          <el-select v-model="searchForm.edition" placeholder="全部版本" clearable filterable allow-create style="width: 150px">
            <el-option label="人教版" value="人教版" />
            <el-option label="苏教版" value="苏教版" />
            <el-option label="北师大版" value="北师大版" />
            <el-option label="浙教版" value="浙教版" />
            <el-option label="沪教版" value="沪教版" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="dataSource === 'postgres'" label="层级">
          <el-select v-model="searchForm.level" placeholder="全部层级" clearable style="width: 120px">
            <el-option label="一级知识点" :value="1" />
            <el-option label="二级知识点" :value="2" />
          </el-select>
        </el-form-item>

        <el-form-item label="关键词">
          <el-input
            v-model="searchForm.keyword"
            placeholder="输入知识点名称搜索"
            clearable
            style="width: 200px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 操作按钮 -->
    <el-card class="toolbar-card" shadow="never">
      <el-space wrap>
        <!-- ⭐ 新增知识点按钮（支持两种数据源） -->
        <el-button type="primary" :icon="Plus" @click="handleAdd">新增知识点</el-button>
        <el-button v-if="dataSource === 'postgres'" type="success" @click="handleImportFromQuestions">
          <el-icon><Upload /></el-icon>
          从题库导入
        </el-button>
        <el-button
          type="danger"
          :icon="Delete"
          :disabled="selectedIds.length === 0"
          @click="handleBatchDelete"
        >
          批量删除
        </el-button>
        <!-- ⭐ Neo4j 专属：知识点去重 -->
        <el-button
          v-if="dataSource === 'neo4j'"
          type="primary"
          :icon="Connection"
          @click="handleDeduplicateNeo4j"
        >
          知识点去重
        </el-button>
        <!-- ⭐ Neo4j 专属：清空所有数据 -->
        <el-button
          v-if="dataSource === 'neo4j'"
          type="warning"
          :icon="Delete"
          @click="handleClearAllNeo4j"
        >
          清空所有数据
        </el-button>
      </el-space>
    </el-card>

    <!-- PostgreSQL 数据表格 - 树形展示 -->
    <el-card v-if="dataSource === 'postgres'" shadow="never">
      <el-table
        v-loading="loading"
        :data="treeData"
        row-key="id"
        border
        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
        :default-expand-all="false"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column label="知识点名称" min-width="250">
          <template #default="{ row }">
            <div class="knowledge-point-name">
              <el-tag
                v-if="row.level === 1"
                type="primary"
                size="small"
                effect="dark"
                class="level-tag"
              >
                一级
              </el-tag>
              <el-tag
                v-else
                type="success"
                size="small"
                effect="plain"
                class="level-tag"
              >
                二级
              </el-tag>
              <span class="name-text">{{ row.name }}</span>
              <el-tag
                v-if="row.questionCount > 0"
                type="warning"
                size="small"
                effect="plain"
                class="count-tag"
              >
                {{ row.questionCount }} 题
              </el-tag>
              <el-tag
                v-if="row.level === 1 && row.childrenCount > 0"
                type="info"
                size="small"
                effect="plain"
                class="count-tag"
              >
                {{ row.childrenCount }} 个子知识点
              </el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="code" label="编码" width="120" show-overflow-tooltip />
        <el-table-column prop="gradeRange" label="适用年级" width="150" show-overflow-tooltip />
        <el-table-column prop="subjectType" label="学科" width="100" />
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column prop="sortOrder" label="排序" width="80" align="center" />
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.isEnabled ? 'success' : 'info'" size="small">
              {{ row.isEnabled ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleEdit(row)">
              编辑
            </el-button>
            <el-button
              v-if="row.level === 1"
              link
              type="success"
              size="small"
              @click="handleAddChild(row)"
            >
              添加子项
            </el-button>
            <el-button
              link
              type="danger"
              size="small"
              @click="handleDelete(row.id)"
              :disabled="row.level === 1 && row.children && row.children.length > 0"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- ⭐ Neo4j 数据表格 - 扁平列表 + 关系展示 -->
    <el-card v-else shadow="never">
      <el-table
        v-loading="loading"
        :data="list"
        row-key="id"
        border
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column type="expand">
          <template #default="{ row }">
            <div style="padding: 20px; max-height: 600px; overflow-y: auto; overflow-x: auto; min-width: 100%;">
              <el-descriptions :column="2" border :label-style="{ width: '140px', fontWeight: 'bold' }" style="min-width: 900px;">
                <!-- 基本信息 -->
                <el-descriptions-item label="知识点名称" :span="2">
                  {{ row.name }}
                </el-descriptions-item>
                
                <!-- 教材信息 -->
                <el-descriptions-item label="教材版本">
                  <el-tag type="success" size="small">{{ row.editionId || '未指定' }}</el-tag>
                </el-descriptions-item>
                <el-descriptions-item label="学科">
                  <el-tag size="small">{{ row.subject || '未指定' }}</el-tag>
                </el-descriptions-item>
                
                <el-descriptions-item label="年级">
                  <el-tag type="warning" size="small">{{ row.grade || '未指定' }}</el-tag>
                </el-descriptions-item>
                <el-descriptions-item label="学期">
                  <el-tag type="info" size="small">{{ row.semester || '未指定' }}</el-tag>
                </el-descriptions-item>
                
                <!-- 学习属性 -->
                <el-descriptions-item label="重要性">
                  <el-rate v-model="row.importance" disabled show-score text-color="#ff9900" :max="5" />
                </el-descriptions-item>
                <el-descriptions-item label="固有难度">
                  <el-rate v-model="row.inherentDifficulty" disabled show-score text-color="#409eff" :max="5" />
                </el-descriptions-item>
                
                
                <!-- 描述和关键词 -->
                <el-descriptions-item label="描述" :span="2">
                  <div style="line-height: 1.6; color: #606266;">
                    {{ row.description || '暂无描述' }}
                  </div>
                </el-descriptions-item>
                
                <el-descriptions-item label="关键词" :span="2">
                  <el-tag 
                    v-for="(kw, idx) in parseKeywords(row.keywords)" 
                    :key="idx" 
                    size="small" 
                    effect="plain"
                    style="margin-right: 8px; margin-bottom: 5px"
                  >
                    {{ kw }}
                  </el-tag>
                  <span v-if="!row.keywords || parseKeywords(row.keywords).length === 0" style="color: #909399;">
                    暂无关键词
                  </span>
                </el-descriptions-item>
              </el-descriptions>

              <!-- ⭐ 依赖关系展示 -->
              <el-divider content-position="left">📚 前置依赖知识点</el-divider>
              <div 
                v-if="row.prerequisites && row.prerequisites.length > 0" 
                class="dependencies-scroll"
              >
                <el-tag 
                  v-for="pre in row.prerequisites" 
                  :key="pre.id" 
                  type="warning"
                  effect="plain"
                  size="small"
                  style="margin: 5px"
                >
                  {{ pre.name }}
                  <el-icon v-if="pre.strength === 'STRONG'" style="margin-left: 5px; color: #f56c6c"><Star /></el-icon>
                </el-tag>
              </div>
              <div v-else style="color: #909399; font-size: 14px; padding: 10px 0;">
                无前置依赖
              </div>

              <el-divider content-position="left">🎯 后续知识点</el-divider>
              <div 
                v-if="row.dependents && row.dependents.length > 0" 
                class="dependencies-scroll"
              >
                <el-tag 
                  v-for="dep in row.dependents" 
                  :key="dep.id" 
                  type="success"
                  effect="plain"
                  size="small"
                  style="margin: 5px"
                >
                  {{ dep.name }}
                </el-tag>
              </div>
              <div v-else style="color: #909399; font-size: 14px; padding: 10px 0;">
                暂无后续知识点
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="知识点名称" min-width="250">
          <template #default="{ row }">
            <div class="knowledge-point-name">
              <el-tag
                type="primary"
                size="small"
                effect="dark"
                class="level-tag"
              >
                图谱
              </el-tag>
              <span class="name-text">{{ row.name }}</span>
              <el-tag
                v-if="row.importance >= 4"
                type="danger"
                size="small"
                effect="plain"
                class="count-tag"
              >
                ⭐ 重点
              </el-tag>
              <el-tag
                v-if="row.prerequisites && row.prerequisites.length > 0"
                type="warning"
                size="small"
                effect="plain"
                class="count-tag"
              >
                {{ row.prerequisites.length }} 个前置
              </el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="教材版本" width="120" align="center">
          <template #default="{ row }">
            <el-tag type="success" size="small">{{ row.editionId || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="年级·学期" width="150" align="center">
          <template #default="{ row }">
            <el-tag type="warning" size="small" style="margin-right: 3px">{{ row.grade || '-' }}</el-tag>
            <el-tag type="info" size="small">{{ row.semester || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="所属章节" width="180" align="center">
          <template #default="{ row }">
            <div v-if="row.chapterNames && row.chapterNames.length > 0">
              <el-tag
                v-for="(chapterName, idx) in row.chapterNames"
                :key="idx"
                type="primary"
                size="small"
                effect="plain"
                style="margin-right: 5px; margin-bottom: 3px"
              >
                {{ chapterName }}
              </el-tag>
            </div>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column label="重要性" width="100" align="center">
          <template #default="{ row }">
            <el-rate v-model="row.importance" disabled show-score text-color="#ff9900" :max="5" />
          </template>
        </el-table-column>
        <el-table-column label="固有难度" width="100" align="center">
          <template #default="{ row }">
            <el-rate v-model="row.inherentDifficulty" disabled show-score text-color="#409eff" :max="5" />
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleEdit(row)">
              编辑
            </el-button>
            <el-button link type="success" size="small" @click="openQuestionTypeDrawer(row)">
              配置题型
            </el-button>
            <el-button link type="info" size="small" @click="handleViewGraph(row)">
              查看图谱
            </el-button>
            <el-button link type="danger" size="small" @click="handleDeleteNeo4j(row.id)">
              删除
            </el-button>
          </template>
        </el-table-column>
        
        <!-- ⭐ 空状态提示 -->
        <template #empty>
          <div style="padding: 60px 0; text-align: center">
            <el-icon :size="80" style="color: #909399; margin-bottom: 20px"><FolderOpened /></el-icon>
            <div style="font-size: 16px; color: #606266; margin-bottom: 10px">
              Neo4j 图数据库中暂无知识点数据
            </div>
            <div style="font-size: 14px; color: #909399; margin-bottom: 20px">
              您可以通过 AI 知识图谱功能导入知识点数据
            </div>
            <el-button type="primary" @click="handleGoToImport">
              前往 AI 知识图谱
            </el-button>
          </div>
        </template>
      </el-table>
    </el-card>

    <!-- 从题库导入对话框 -->
    <el-dialog
      v-model="importDialogVisible"
      title="从题库导入知识点"
      width="600px"
      :close-on-click-modal="false"
    >
      <el-form :model="importForm" label-width="120px">
        <el-alert
          title="功能说明"
          type="info"
          :closable="false"
          style="margin-bottom: 20px"
        >
          <template #default>
            <div style="line-height: 1.8">
              <p>AI 将分析题库中的题目，自动提取并归纳知识点：</p>
              <ul style="margin: 10px 0; padding-left: 20px">
                <li>提取两级知识点结构（一级分类 + 二级具体）</li>
                <li>自动去重合并相同知识点</li>
                <li>自动关联题目到对应知识点</li>
                <li>建议每次分析不超过 100 道题目</li>
              </ul>
            </div>
          </template>
        </el-alert>

        <el-form-item label="筛选年级">
          <el-select v-model="importForm.grade" placeholder="全部年级" clearable>
            <el-option v-for="g in grades" :key="g" :label="g" :value="g" />
          </el-select>
        </el-form-item>

        <el-form-item label="筛选学科">
          <el-select v-model="importForm.subjectType" placeholder="全部学科" clearable>
            <el-option label="数学" value="数学" />
            <el-option label="语文" value="语文" />
            <el-option label="英语" value="英语" />
          </el-select>
        </el-form-item>

        <el-form-item label="最多分析题数">
          <el-input-number
            v-model="importForm.maxQuestions"
            :min="1"
            :max="500"
            controls-position="right"
          />
          <span style="margin-left: 10px; color: #909399; font-size: 12px">
            建议 50-100 道，太多可能较慢
          </span>
        </el-form-item>

        <el-form-item v-if="importProgress.isImporting">
          <el-progress
            :percentage="importProgress.percentage"
            :status="importProgress.status"
          />
          <div style="margin-top: 10px; color: #606266">
            {{ importProgress.message }}
          </div>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="importDialogVisible = false" :disabled="importProgress.isImporting">
          取消
        </el-button>
        <el-button
          type="primary"
          @click="handleConfirmImport"
          :loading="importProgress.isImporting"
        >
          {{ importProgress.isImporting ? '正在导入...' : '开始导入' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 导入结果对话框 -->
    <el-dialog v-model="resultDialogVisible" title="导入结果" width="800px">
      <el-result :icon="importResult.success ? 'success' : 'error'" :title="importResult.title">
        <template #sub-title>
          <div style="font-size: 14px; color: #606266">{{ importResult.message }}</div>
        </template>
        <template #extra>
          <el-descriptions :column="2" border style="margin-top: 20px">
            <el-descriptions-item label="分析题目数">
              {{ importResult.totalQuestions }}
            </el-descriptions-item>
            <el-descriptions-item label="提取知识点">
              {{ importResult.extractedCategories + importResult.extractedLeafs }}
            </el-descriptions-item>
            <el-descriptions-item label="新增一级">
              <el-tag type="success">{{ importResult.newCategories }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="新增二级">
              <el-tag type="success">{{ importResult.newLeafs }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="已存在">
              <el-tag type="info">{{ importResult.existingCount }}</el-tag>
            </el-descriptions-item>
          </el-descriptions>

          <div style="margin-top: 20px">
            <el-button type="primary" @click="handleCloseResultDialog">确定</el-button>
          </div>
        </template>
      </el-result>
    </el-dialog>

    <!-- 新增/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="600px"
      @close="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <!-- ⭐ PostgreSQL 数据源：显示层级和父知识点 -->
        <template v-if="dataSource === 'postgres'">
        <el-form-item label="知识点层级" prop="level">
          <el-radio-group v-model="form.level" @change="handleLevelChange">
            <el-radio :value="1">一级知识点（分类）</el-radio>
            <el-radio :value="2">二级知识点（具体知识点）</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item v-if="form.level === 2" label="父知识点" prop="parentId">
          <el-select
            v-model="form.parentId"
            placeholder="请选择父知识点"
            filterable
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="parent in parentOptions"
              :key="parent.id"
              :label="`${parent.name} (${parent.subjectType})`"
              :value="parent.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="知识点编码" prop="code">
          <el-input
            v-model="form.code"
            placeholder="如: kp-area, kp-divide"
            maxlength="50"
          >
            <template #prepend>kp-</template>
          </el-input>
        </el-form-item>

        <el-form-item label="适用年级范围" prop="gradeRange">
          <el-select
            v-model="form.gradeRange"
            placeholder="请选择年级（可多选）"
            multiple
            collapse-tags
            collapse-tags-tooltip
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

          <el-form-item label="排序" prop="sortOrder">
            <el-input-number
              v-model="form.sortOrder"
              :min="0"
              :max="9999"
              controls-position="right"
            />
          </el-form-item>

          <el-form-item label="是否启用">
            <el-switch v-model="form.isEnabled" />
          </el-form-item>

          <el-form-item label="示例题目">
            <el-input
              v-model="form.exampleQuestion"
              type="textarea"
              :rows="2"
              placeholder="请输入示例题目（可选）"
              maxlength="500"
            />
          </el-form-item>
        </template>

        <!-- ⭐ 通用字段：知识点名称、学科、年级、学期、教材版本、单元、章节、描述 -->
        <el-form-item label="知识点名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入知识点名称" maxlength="100" />
        </el-form-item>

        <el-form-item :label="dataSource === 'neo4j' ? '学科' : '学科'" prop="subjectType">
          <el-select v-model="form.subjectType" placeholder="请选择学科">
            <el-option label="数学" value="数学" />
            <el-option label="语文" value="语文" />
            <el-option label="英语" value="英语" />
            <el-option label="物理" value="物理" />
            <el-option label="化学" value="化学" />
            <el-option label="生物" value="生物" />
          </el-select>
        </el-form-item>

        <el-form-item label="年级" prop="grade">
          <el-select v-model="form.grade" placeholder="请选择年级" clearable>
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

        <el-form-item label="学期" prop="semester">
          <el-select v-model="form.semester" placeholder="请选择学期" clearable>
            <el-option label="上册" value="上册" />
            <el-option label="下册" value="下册" />
          </el-select>
        </el-form-item>

        <el-form-item label="教材版本" prop="editionId">
          <el-select v-model="form.editionId" placeholder="请选择教材版本" clearable>
            <el-option label="人教版" value="人教版" />
            <el-option label="苏教版" value="苏教版" />
            <el-option label="北师大版" value="北师大版" />
            <el-option label="浙教版" value="浙教版" />
            <el-option label="沪教版" value="沪教版" />
            <el-option label="冀教版" value="冀教版" />
            <el-option label="鲁教版" value="鲁教版" />
            <el-option label="西师版" value="西师版" />
          </el-select>
        </el-form-item>

        <!-- ⭐ 注意：单元和章节不在知识点创建时录入，章节关联知识点在章节管理页面完成 -->

        <el-form-item label="描述">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            placeholder="请输入知识点描述"
            maxlength="500"
          />
        </el-form-item>

        <!-- ⭐ Neo4j 数据源：显示重要性、固有难度、平均学习时长、关键词 -->
        <template v-if="dataSource === 'neo4j'">
          <el-form-item label="重要性">
            <el-rate v-model="form.importance" :max="5" show-score />
            <span style="margin-left: 10px; color: #909399; font-size: 12px">
              （1-5，默认 3）
            </span>
        </el-form-item>

          <el-form-item label="固有难度">
            <el-rate v-model="form.inherentDifficulty" :max="5" show-score />
            <span style="margin-left: 10px; color: #909399; font-size: 12px">
              （1-5，默认 3）
            </span>
          </el-form-item>


          <el-form-item label="关键词">
            <el-input
              v-model="form.keywords"
              type="textarea"
              :rows="2"
              placeholder='请输入关键词，多个关键词用逗号分隔，如："关键词1, 关键词2"'
              maxlength="200"
            />
            <div style="margin-top: 5px; color: #909399; font-size: 12px">
              提示：多个关键词用逗号分隔，系统会自动转换为 JSON 数组格式
            </div>
        </el-form-item>
        </template>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-drawer
      v-model="questionTypeDrawerVisible"
      :title="`题型配置 - ${currentKnowledgePointName}`"
      size="600px"
      destroy-on-close
    >
      <el-alert
        title="提示"
        type="info"
        :closable="false"
        style="margin-bottom: 16px"
        description="题型用于区分同一知识点下的不同练习结构，例如概念辨析、直接求值。题目会直接挂载到题型，再由题型关联知识点。"
      />

      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px;">
        <div>
          <strong>知识点：</strong>{{ currentKnowledgePointName || '-' }}
  </div>
        <el-button type="primary" size="small" :disabled="!currentKnowledgePoint" @click="handleQuestionTypeCreate">
          新增题型
        </el-button>
      </div>

      <el-table
        v-loading="questionTypeLoading"
        :data="questionTypeList"
        border
        size="small"
        style="margin-bottom: 16px"
      >
        <el-table-column prop="displayName" label="题型名称" min-width="160" />
        <el-table-column prop="typeCode" label="编码" width="140" />
        <el-table-column label="考评" width="120" align="center">
          <template #default="{ row }">
            <el-rate v-model="row.evaluationStars" :max="3" size="small" disabled />
          </template>
        </el-table-column>
        <el-table-column prop="questionCount" label="题目数" width="100" align="center" />
        <el-table-column prop="sortOrder" label="排序" width="80" align="center" />
        <el-table-column label="操作" width="160" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleQuestionTypeEdit(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click="handleQuestionTypeDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-divider>题型表单</el-divider>

      <el-form
        ref="questionTypeFormRef"
        :model="questionTypeForm"
        :rules="questionTypeRules"
        label-width="90px"
      >
        <el-form-item label="题型名称" prop="displayName">
          <el-input v-model="questionTypeForm.displayName" placeholder="如：概念辨析" />
        </el-form-item>
        <el-form-item label="题型编码">
          <el-input
            v-model="questionTypeForm.typeCode"
            placeholder="保存后自动生成"
            disabled
          />
        </el-form-item>
        <el-form-item label="考评分" prop="evaluationStars">
          <el-rate v-model="questionTypeForm.evaluationStars" :max="3" />
        </el-form-item>
        <el-form-item label="题型描述">
          <el-input
            v-model="questionTypeForm.description"
            type="textarea"
            :rows="2"
            placeholder="简要说明题型的考察要点"
          />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="questionTypeForm.sortOrder" :min="0" :max="999" controls-position="right" />
        </el-form-item>
        <el-form-item label="是否启用">
          <el-switch v-model="questionTypeForm.enabled" />
        </el-form-item>
        <el-form-item>
          <el-button @click="handleQuestionTypeCreate">重置</el-button>
          <el-button type="primary" :loading="questionTypeSubmitting" @click="submitQuestionType">
            {{ isEditingQuestionType ? '保存修改' : '添加题型' }}
          </el-button>
        </el-form-item>
      </el-form>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox, ElLoading } from 'element-plus'
import {
  Search,
  Refresh,
  Plus,
  Delete,
  FolderOpened,
  Document,
  Edit,
  Connection,
  Upload,
  Coin,
  Share,
  Star,
} from '@element-plus/icons-vue'
import {
  knowledgePointApi,
  type KnowledgePointVO,
  type KnowledgePointImportDTO,
   type KnowledgePointQuestionTypeDTO,
  type KnowledgePointQuestionTypeVO,
} from '#/api/knowledge-point'

// 搜索表单
const searchForm = reactive({
  grade: '',
  subjectType: '',
  semester: '',
  edition: '',
  level: undefined as number | undefined,
  keyword: '',
})

// ⭐ 数据源选择（默认使用 Neo4j 图谱）
const dataSource = ref<'postgres' | 'neo4j'>('neo4j')

// 数据列表
const loading = ref(false)
const list = ref<KnowledgePointVO[]>([])
const selectedIds = ref<string[]>([])
const grades = ref<string[]>([])

// 统计数据
const stats = reactive({
  totalKnowledgePoints: 0,     // 知识点总数
  totalDependencies: 0,         // 依赖关系总数
  totalQuestions: 0,            // 关联题目总数
  totalEditions: 0,             // 教材版本数
  // PostgreSQL 兼容字段
  totalCategories: 0,
  totalLeafs: 0,
  linkedQuestions: 0,
})

// 树形数据
const treeData = computed(() => {
  return buildTree(list.value)
})

// 父知识点选项（一级知识点）
const parentOptions = computed(() => {
  return list.value.filter((item: any) => item.level === 1)
})

const currentKnowledgePointName = computed(() => currentKnowledgePoint.value?.name ?? '')

// 导入对话框
const importDialogVisible = ref(false)
const importForm = reactive<KnowledgePointImportDTO>({
  grade: '',
  subjectType: '',
  maxQuestions: 100,
})

// 导入进度
const importProgress = reactive({
  isImporting: false,
  percentage: 0,
  status: 'success' as 'success' | 'exception' | 'warning',
  message: '',
})

// 导入结果对话框
const resultDialogVisible = ref(false)
const importResult = reactive({
  success: false,
  title: '',
  message: '',
  totalQuestions: 0,
  extractedCategories: 0,
  extractedLeafs: 0,
  newCategories: 0,
  newLeafs: 0,
  existingCount: 0,
})

// 题型管理
const questionTypeDrawerVisible = ref(false)
const currentKnowledgePoint = ref<KnowledgePointVO | null>(null)
const questionTypeList = ref<KnowledgePointQuestionTypeVO[]>([])
const questionTypeLoading = ref(false)
const questionTypeFormRef = ref()
const questionTypeForm = reactive<KnowledgePointQuestionTypeDTO>({
  knowledgePointId: '',
  displayName: '',
  typeCode: '',
  description: '',
  evaluationStars: 1,
  sortOrder: 0,
  enabled: true,
})
const questionTypeRules = {
  displayName: [{ required: true, message: '请输入题型名称', trigger: 'blur' }],
  typeCode: [{ required: true, message: '请输入题型编码', trigger: 'blur' }],
  evaluationStars: [{ required: true, message: '请选择题型考评', trigger: 'change' }],
}
const isEditingQuestionType = ref(false)
const editingQuestionTypeId = ref<string | null>(null)
const questionTypeSubmitting = ref(false)

// 对话框
const dialogVisible = ref(false)
const dialogTitle = ref('')
const isEdit = ref(false)
const formRef = ref()
const form = reactive({
  id: undefined as string | undefined,
  // PostgreSQL 字段
  level: 1,
  parentId: '',
  code: '',
  gradeRange: [] as string[],
  sortOrder: 0,
  isEnabled: true,
  exampleQuestion: '',
  // 通用字段
  name: '',
  subjectType: '',
  grade: '',
  subject: '',
  semester: '',
  editionId: '',
  // ⭐ 注意：unit 和 chapter 不在知识点创建时录入，章节关联知识点在章节管理页面完成
  // unit: '',  // 已移除：章节关联在章节管理页面完成
  // chapter: '',  // 已移除：章节关联在章节管理页面完成
  description: '',
  // Neo4j 特有字段
  importance: 3,
  inherentDifficulty: 3,
  keywords: '',
})

// 表单验证规则（根据数据源动态生成）
const rules = computed(() => {
  const baseRules: any = {
    name: [{ required: true, message: '请输入知识点名称', trigger: 'blur' }],
    subjectType: [{ required: true, message: '请选择学科', trigger: 'change' }],
    grade: [{ required: true, message: '请选择年级', trigger: 'change' }],
  }
  
  // PostgreSQL 数据源特有规则
  if (dataSource.value === 'postgres') {
    baseRules.level = [{ required: true, message: '请选择知识点层级', trigger: 'change' }]
    baseRules.parentId = [
    {
      required: true,
      validator: (_rule: any, value: any, callback: any) => {
        if (form.level === 2 && !value) {
          callback(new Error('二级知识点必须选择父知识点'))
        } else {
          callback()
        }
      },
      trigger: 'change',
    },
    ]
    baseRules.code = [{ required: true, message: '请输入知识点编码', trigger: 'blur' }]
    baseRules.sortOrder = [{ required: true, message: '请输入排序', trigger: 'blur' }]
  }
  
  // Neo4j 数据源：学科字段名为 subject
  if (dataSource.value === 'neo4j') {
    baseRules.subject = [{ required: true, message: '请选择学科', trigger: 'change' }]
  }
  
  return baseRules
})

// 构建树形数据
const buildTree = (flatList: any[]) => {
  console.log('[buildTree] 开始构建树，总共 %d 条数据', flatList.length)

  const tree: any[] = []
  const map: Record<string, any> = {}

  // 先创建所有节点的映射
  flatList.forEach((item) => {
    map[item.id] = {
      ...item,
      children: [],
      childrenCount: 0,
      questionCount: countQuestionsByKnowledgePoint(item.name),
    }
  })

  const orphanedNodes: any[] = [] // 孤立的二级节点（没有找到父节点）

  // 构建树形结构
  flatList.forEach((item) => {
    const node = map[item.id]
    if (item.level === 1) {
      console.log('[buildTree] 一级知识点: id=%s, name=%s', item.id, item.name)
      tree.push(node)
    } else if (item.level === 2) {
      if (item.parentId && map[item.parentId]) {
        console.log('[buildTree] 二级知识点: id=%s, name=%s, parentId=%s', item.id, item.name, item.parentId)
        map[item.parentId].children.push(node)
        map[item.parentId].childrenCount++
      } else {
        // 父节点不存在，作为孤立节点处理
        console.warn('[buildTree] 孤立的二级知识点（父节点未找到或为空）: id=%s, name=%s, parentId=%s', item.id, item.name, item.parentId)
        orphanedNodes.push(node)
      }
    }
  })

  // 如果有孤立的二级节点，也加入树（避免数据丢失）
  if (orphanedNodes.length > 0) {
    console.warn('[buildTree] 有 %d 个孤立的二级知识点，将作为顶级节点显示', orphanedNodes.length)
    tree.push(...orphanedNodes)
  }

  console.log('[buildTree] 树构建完成，一级知识点: %d 个，孤立二级: %d 个', tree.filter((n) => n.level === 1).length, orphanedNodes.length)
  return tree
}

// 统计题目数量（临时基于文本匹配，已废弃，改用后端统计）
const countQuestionsByKnowledgePoint = (_knowledgeName: string): number => {
  // ⚠️ 已废弃：此方法不再使用，改用后端统计
  return 0
}

// 计算统计数据
const calculateStats = async () => {
  if (dataSource.value === 'neo4j') {
    // Neo4j 图谱统计
    stats.totalKnowledgePoints = list.value.length
    
    // 计算依赖关系总数（去重）
    const allDeps = new Set<string>()
    list.value.forEach((item: any) => {
      if (item.prerequisites?.length > 0) {
        item.prerequisites.forEach((dep: any) => {
          allDeps.add(`${item.id}->${dep.targetName}`)
        })
      }
    })
    stats.totalDependencies = allDeps.size
    
    // 计算教材版本数
    const editions = new Set(list.value.map((item: any) => item.editionId).filter(Boolean))
    stats.totalEditions = editions.size
    
    // ⭐ 2.1.7 修正：关联题目统计改为基于 PostgreSQL（不依赖 Neo4j 同步）
    try {
      const count = await knowledgePointApi.getTotalQuestions()
      stats.totalQuestions = count || 0
    } catch (error) {
      console.error('获取关联题目总数失败:', error)
      stats.totalQuestions = 0
    }
  } else {
    // PostgreSQL 统计
    stats.totalCategories = list.value.filter((item: any) => item.level === 1).length
    stats.totalLeafs = list.value.filter((item: any) => item.level === 2).length
    
    // ⭐ 2.1.7 修正：关联题目统计改为基于 PostgreSQL
    try {
      const count = await knowledgePointApi.getTotalQuestions()
      stats.totalQuestions = count || 0
    } catch (error) {
      console.error('获取关联题目总数失败:', error)
      stats.totalQuestions = 0
    }
    
    stats.linkedQuestions = 0
  }
}

// 加载知识点列表
const loadList = async () => {
  loading.value = true
  try {
    console.log('[loadList] 开始加载知识点列表，数据源: %s，筛选条件: %o', dataSource.value, searchForm)
    
    // ⭐ 根据数据源选择不同的API
    const result = dataSource.value === 'neo4j' 
      ? await knowledgePointApi.getListFromNeo4j(searchForm)
      : await knowledgePointApi.getList(searchForm)
    
    console.log('[loadList] 获取到 %d 条知识点数据: %o', result?.length || 0, result)
    
    // 详细检查每条数据的结构
    if (result && result.length > 0) {
      const firstItem = result[0]
      console.log('[loadList] 第一条数据的详细信息:')
      console.log('  - 全部字段: %o', firstItem)
      console.log('  - id: %o (类型: %s)', firstItem?.id, typeof firstItem?.id)
      console.log('  - level: %o (类型: %s)', firstItem?.level, typeof firstItem?.level)
      console.log('  - name: %o', firstItem?.name)
      
      // 统计有多少条数据缺少关键字段
      const missing = {
        id: result.filter((item: any) => !item.id).length,
        level: result.filter((item: any) => item.level === undefined).length,
      }
      console.log('[loadList] 缺失字段统计: %o', missing)
    }
    
    list.value = result || []
    console.log('[loadList] 列表已更新为 %d 条数据', list.value.length)
    await calculateStats()
    console.log('[loadList] 统计信息: %o', stats)
  } catch (error) {
    console.error('加载知识点列表失败:', error)
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

// 加载年级列表（根据数据源自动选择）
const loadGrades = async () => {
  try {
    console.log('[loadGrades] 从数据源加载年级列表: %s', dataSource.value)
    const result = dataSource.value === 'neo4j' 
      ? await knowledgePointApi.getGradesFromNeo4j()
      : await knowledgePointApi.getGrades()
    grades.value = result || []
    console.log('[loadGrades] 加载到 %d 个年级: %o', grades.value.length, grades.value)
  } catch (error) {
    console.error('加载年级列表失败:', error)
  }
}

// 搜索
const handleSearch = () => {
  loadList()
}

// 重置
const handleReset = () => {
  searchForm.grade = ''
  searchForm.subjectType = ''
  searchForm.semester = ''
  searchForm.edition = ''
  searchForm.level = undefined
  searchForm.keyword = ''
  loadList()
}

// ⭐ 数据源切换处理
const handleDataSourceChange = (value: 'postgres' | 'neo4j') => {
  console.log('[handleDataSourceChange] 切换数据源到: %s', value)
  ElMessage.success(`已切换到 ${value === 'neo4j' ? 'Neo4j 图数据库' : 'PostgreSQL 数据库'}`)
  
  // 重新加载年级列表和数据列表
  loadGrades()
  loadList()
}

// 选择变化
const handleSelectionChange = (selection: any[]) => {
  selectedIds.value = selection.map((item) => item.id)
}

// 层级变化
const handleLevelChange = (level: number) => {
  if (level === 1) {
    form.parentId = ''
  }
}

// 新增
const handleAdd = () => {
  isEdit.value = false
  dialogTitle.value = '新增知识点'
  resetForm()
  dialogVisible.value = true
}

// 添加子知识点
const handleAddChild = (row: any) => {
  isEdit.value = false
  dialogTitle.value = `为「${row.name}」添加子知识点`
  resetForm()
  form.level = 2
  form.parentId = row.id
  form.subjectType = row.subjectType
  dialogVisible.value = true
}

// 编辑
const handleEdit = async (row: any) => {
  isEdit.value = true
  dialogTitle.value = '编辑知识点'
  
  // 如果是 Neo4j 数据源，需要获取详细信息
  if (dataSource.value === 'neo4j') {
    try {
      const detail = await knowledgePointApi.getByIdFromNeo4j(row.id)
      Object.assign(form, {
        id: detail.id,
        name: detail.name,
        description: detail.description,
        subject: detail.subject || detail.subjectType,
        subjectType: detail.subject || detail.subjectType,
        grade: detail.grade,
        semester: detail.semester,
        editionId: detail.editionId,
        // ⭐ 注意：单元和章节不在知识点编辑时显示，章节关联知识点在章节管理页面完成
    importance: detail.importance || 3,
    inherentDifficulty: detail.inherentDifficulty || 3,
        keywords: detail.keywords || '',
      })
    } catch (error) {
      ElMessage.error('获取知识点详情失败')
      return
    }
  } else {
    // PostgreSQL 数据源
  Object.assign(form, {
    ...row,
    gradeRange: row.gradeRange ? row.gradeRange.split(',') : [],
  })
  }
  
  dialogVisible.value = true
}

// 删除
const handleDelete = async (id: string) => {
  try {
    await ElMessageBox.confirm('确定要删除该知识点吗？', '提示', {
      type: 'warning',
    })

    await knowledgePointApi.delete(id)
    ElMessage.success('删除成功')
    loadList()
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// 批量删除（支持双数据源）
const handleBatchDelete = async () => {
  try {
    await ElMessageBox.confirm(
      `确定要删除选中的 ${selectedIds.value.length} 个知识点吗？删除后将无法恢复！`,
      '提示',
      {
        type: 'warning',
      },
    )

    // ⭐ 根据数据源调用不同的删除 API
    if (dataSource.value === 'neo4j') {
      await knowledgePointApi.batchDeleteFromNeo4j(selectedIds.value)
    } else {
      await knowledgePointApi.batchDelete(selectedIds.value)
    }
    
    ElMessage.success('批量删除成功')
    selectedIds.value = []
    loadList()
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('批量删除失败')
    }
  }
}

// 提交表单
const handleSubmit = async () => {
  await formRef.value.validate()

  try {
    if (dataSource.value === 'neo4j') {
      // Neo4j 数据源
      const submitData: any = {
        name: form.name,
        description: form.description,
        subject: form.subjectType || form.subject,
        grade: form.grade,
        semester: form.semester,
        editionId: form.editionId,
        // ⭐ 注意：单元和章节不在知识点创建时录入，章节关联知识点在章节管理页面完成
        importance: form.importance || 3,
        inherentDifficulty: form.inherentDifficulty || 3,
      }
      
      // 处理关键词：如果输入的是逗号分隔的字符串，转换为 JSON 数组字符串
      if (form.keywords) {
        const keywordsArray = form.keywords.split(',').map((k: string) => k.trim()).filter((k: string) => k)
        if (keywordsArray.length > 0) {
          submitData.keywords = JSON.stringify(keywordsArray)
        }
      }
      
      if (isEdit.value && form.id !== undefined) {
        await knowledgePointApi.updateInNeo4j(form.id, submitData)
        ElMessage.success('更新成功')
      } else {
        await knowledgePointApi.addToNeo4j(submitData)
        ElMessage.success('添加成功')
      }
    } else {
      // PostgreSQL 数据源
    const submitData = {
      ...form,
      gradeRange: Array.isArray(form.gradeRange) ? form.gradeRange.join(',') : form.gradeRange,
      // ⭐ 自动同步 subject 字段（与 subjectType 保持一致）
      subject: form.subjectType || form.subject,
    }

    if (isEdit.value && form.id !== undefined) {
      await knowledgePointApi.update(form.id, submitData)
      ElMessage.success('更新成功')
    } else {
      await knowledgePointApi.add(submitData)
      ElMessage.success('添加成功')
      }
    }

    dialogVisible.value = false
    loadList()
  } catch (error: any) {
    ElMessage.error(isEdit.value ? '更新失败: ' + (error.message || '未知错误') : '添加失败: ' + (error.message || '未知错误'))
  }
}

// 重置表单
const resetForm = () => {
  form.id = undefined
  // PostgreSQL 字段
  form.level = 1
  form.parentId = ''
  form.code = ''
  form.gradeRange = []
  form.sortOrder = 0
  form.isEnabled = true
  form.exampleQuestion = ''
  // 通用字段
  form.name = ''
  form.subjectType = ''
  form.grade = ''
  form.subject = ''
  form.semester = ''
  form.editionId = ''
  // ⭐ 注意：单元和章节不在知识点创建时录入，章节关联知识点在章节管理页面完成
  form.description = ''
  // Neo4j 特有字段
  form.importance = 3
  form.inherentDifficulty = 3
  form.keywords = ''
  formRef.value?.clearValidate()
}

// 从题库导入
const handleImportFromQuestions = () => {
  importDialogVisible.value = true
  importForm.grade = ''
  importForm.subjectType = ''
  importForm.maxQuestions = 100
  importProgress.isImporting = false
  importProgress.percentage = 0
}

// 确认导入
const handleConfirmImport = async () => {
  try {
    importProgress.isImporting = true
    importProgress.percentage = 10
    importProgress.message = '正在查询题目...'

    // 模拟进度
    const progressInterval = setInterval(() => {
      if (importProgress.percentage < 80) {
        importProgress.percentage += 10
        if (importProgress.percentage === 30) {
          importProgress.message = '正在调用 AI 分析...'
        } else if (importProgress.percentage === 50) {
          importProgress.message = 'AI 正在提取知识点...'
        } else if (importProgress.percentage === 70) {
          importProgress.message = '正在保存到数据库...'
        }
      }
    }, 1000)

    const result = await knowledgePointApi.importFromQuestions(importForm)

    clearInterval(progressInterval)
    importProgress.percentage = 100
    importProgress.message = '导入完成！'
    importProgress.status = 'success'

    // 显示结果
    importResult.success = true
    importResult.title = '导入成功！'
    importResult.message = result.message
    importResult.totalQuestions = result.totalQuestions
    importResult.extractedCategories = result.extractedCategories
    importResult.extractedLeafs = result.extractedLeafs
    importResult.newCategories = result.newCategories
    importResult.newLeafs = result.newLeafs
    importResult.existingCount = result.existingCount

    setTimeout(() => {
      importDialogVisible.value = false
      resultDialogVisible.value = true
    }, 1000)
  } catch (error: any) {
    importProgress.percentage = 100
    importProgress.status = 'exception'
    importProgress.message = '导入失败'

    importResult.success = false
    importResult.title = '导入失败'
    importResult.message = error.message || '未知错误'

    ElMessage.error('导入失败: ' + (error.message || '未知错误'))
  } finally {
    importProgress.isImporting = false
  }
}

// 关闭结果对话框
const handleCloseResultDialog = () => {
  resultDialogVisible.value = false
  // 重置所有筛选条件，确保能看到新导入的知识点
  searchForm.grade = ''
  searchForm.subjectType = ''
  searchForm.semester = ''
  searchForm.edition = ''
  searchForm.level = undefined
  searchForm.keyword = ''
  loadList() // 刷新列表
}

// ========== 题型管理 ==========
const openQuestionTypeDrawer = (kp: KnowledgePointVO) => {
  currentKnowledgePoint.value = kp
  questionTypeDrawerVisible.value = true
  resetQuestionTypeForm()
  loadQuestionTypes(kp.id)
}

const loadQuestionTypes = async (knowledgePointId: string) => {
  questionTypeLoading.value = true
  try {
    const list = await knowledgePointApi.getQuestionTypes(knowledgePointId)
    questionTypeList.value = list || []
  } catch (error) {
    ElMessage.error('加载题型失败')
  } finally {
    questionTypeLoading.value = false
  }
}

const resetQuestionTypeForm = () => {
  questionTypeFormRef.value?.clearValidate()
  questionTypeForm.knowledgePointId = currentKnowledgePoint.value?.id || ''
  questionTypeForm.displayName = ''
  questionTypeForm.typeCode = ''
  questionTypeForm.description = ''
  questionTypeForm.evaluationStars = 1
  questionTypeForm.sortOrder = questionTypeList.value.length
  questionTypeForm.enabled = true
  isEditingQuestionType.value = false
  editingQuestionTypeId.value = null
}

const handleQuestionTypeCreate = () => {
  resetQuestionTypeForm()
}

const handleQuestionTypeEdit = (item: KnowledgePointQuestionTypeVO) => {
  if (!currentKnowledgePoint.value) return
  questionTypeForm.knowledgePointId = currentKnowledgePoint.value.id
  questionTypeForm.displayName = item.displayName
  questionTypeForm.typeCode = item.typeCode
  questionTypeForm.description = item.description || ''
  questionTypeForm.evaluationStars = item.evaluationStars ?? 1
  questionTypeForm.sortOrder = item.sortOrder ?? 0
  questionTypeForm.enabled = item.enabled ?? true
  isEditingQuestionType.value = true
  editingQuestionTypeId.value = item.id
  questionTypeFormRef.value?.clearValidate()
}

const submitQuestionType = async () => {
  if (!currentKnowledgePoint.value) {
    ElMessage.warning('请选择知识点')
    return
  }
  await questionTypeFormRef.value?.validate()
  questionTypeSubmitting.value = true
  try {
    const payload: KnowledgePointQuestionTypeDTO = {
      ...questionTypeForm,
      knowledgePointId: currentKnowledgePoint.value.id,
    }
    if (isEditingQuestionType.value && editingQuestionTypeId.value) {
      await knowledgePointApi.updateQuestionType(editingQuestionTypeId.value, payload)
      ElMessage.success('题型更新成功')
    } else {
      await knowledgePointApi.createQuestionType(payload)
      ElMessage.success('题型创建成功')
    }
    await loadQuestionTypes(currentKnowledgePoint.value.id)
    if (!isEditingQuestionType.value) {
      resetQuestionTypeForm()
    }
  } catch (error: any) {
    ElMessage.error(error?.message || '操作失败')
  } finally {
    questionTypeSubmitting.value = false
  }
}

const handleQuestionTypeDelete = async (item: KnowledgePointQuestionTypeVO) => {
  try {
    await ElMessageBox.confirm(`确定删除题型「${item.displayName}」吗？`, '提示', { type: 'warning' })
    await knowledgePointApi.deleteQuestionType(item.id)
    ElMessage.success('题型删除成功')
    if (currentKnowledgePoint.value) {
      loadQuestionTypes(currentKnowledgePoint.value.id)
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// ⭐ Neo4j 相关方法
const parseKeywords = (keywords: string | null | undefined): string[] => {
  if (!keywords) return []
  try {
    return JSON.parse(keywords)
  } catch {
    return []
  }
}

const handleViewGraph = (row: any) => {
  ElMessage.info(`查看知识点图谱功能开发中，知识点：${row.name}`)
  // TODO: 打开知识点图谱可视化界面
}

const handleDeleteNeo4j = async (id: string) => {
  try {
    await ElMessageBox.confirm('确定要删除该知识点吗？删除后将无法恢复！', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })
    
    await knowledgePointApi.deleteFromNeo4j(id)
    ElMessage.success('删除成功')
    loadList()
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const handleGoToImport = () => {
  // 跳转到 AI 知识图谱页面
  window.location.hash = '#/knowledge-graph'
  ElMessage.success('正在跳转到 AI 知识图谱页面...')
}

// ⭐ 清空所有 Neo4j 数据
// Neo4j 知识点去重
const handleDeduplicateNeo4j = async () => {
  try {
    await ElMessageBox.confirm(
      '将检测并删除重复知识点（按名称+学科+年级+学期+版本去重，保留第一个创建的），是否继续？',
      '知识点去重',
      {
        confirmButtonText: '开始去重',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
    
    const loading = ElLoading.service({
      lock: true,
      text: '正在检测重复知识点...',
      background: 'rgba(0, 0, 0, 0.7)',
    })
    
    try {
      const result = await knowledgePointApi.deduplicateFromNeo4j()
      loading.close()
      
      if (result.deletedCount > 0) {
        ElMessage.success(
          `去重完成！删除了 ${result.deletedCount} 个重复知识点（共 ${result.duplicateGroupCount} 个重复组）`
        )
        loadList()
      } else {
        ElMessage.info('未发现重复知识点')
      }
    } catch (error) {
      loading.close()
      ElMessage.error('去重失败')
    }
  } catch (error: any) {
    if (error !== 'cancel') {
      // 用户取消操作
    }
  }
}

const handleClearAllNeo4j = async () => {
  try {
    await ElMessageBox.confirm(
      '⚠️ 确定要清空所有 Neo4j 知识点数据吗？此操作不可恢复！',
      '危险操作',
      {
        confirmButtonText: '确定清空',
        cancelButtonText: '取消',
        type: 'error',
        confirmButtonClass: 'el-button--danger',
      },
    )
    
    const result: any = await knowledgePointApi.clearAllFromNeo4j()
    
    if (result.success) {
      ElMessage.success(`清空成功！删除了 ${result.deletedCount || 0} 个知识点`)
      loadList()
    } else {
      ElMessage.error('清空失败')
    }
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('清空失败')
    }
  }
}

// 初始化
onMounted(() => {
  loadGrades()
  loadList()
})
</script>

<style lang="scss" scoped>
.knowledge-point-container {
  padding: 20px;

  .stats-row {
    margin-bottom: 20px;
  }

  .stats-card {
    .stats-content {
      display: flex;
      align-items: center;
      gap: 16px;

      .stats-icon {
        width: 56px;
        height: 56px;
        border-radius: 12px;
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 28px;

        &.primary {
          background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
          color: white;
        }

        &.success {
          background: linear-gradient(135deg, #0ba360 0%, #3cba92 100%);
          color: white;
        }

        &.warning {
          background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
          color: white;
        }

        &.info {
          background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
          color: white;
        }
      }

      .stats-info {
        flex: 1;

        .stats-value {
          font-size: 28px;
          font-weight: bold;
          color: #303133;
          line-height: 1.2;
        }

        .stats-label {
          font-size: 14px;
          color: #909399;
          margin-top: 4px;
        }
      }
    }
  }

  .filter-card,
  .toolbar-card {
    margin-bottom: 20px;
  }

  .knowledge-point-name {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;

    .level-tag {
      flex-shrink: 0;
    }

    .name-text {
      flex: 1;
      min-width: 0;
      font-weight: 500;
    }

    .count-tag {
      flex-shrink: 0;
    }
  }

  // ⭐ 依赖关系滚动容器样式
  .dependencies-scroll {
    max-height: 150px;
    overflow-y: auto;
    overflow-x: hidden;
    padding: 10px;
    background: rgba(0, 0, 0, 0.02);
    border-radius: 4px;
    display: flex;
    flex-wrap: wrap;
    gap: 5px;

    // 滚动条样式优化
    &::-webkit-scrollbar {
      width: 6px;
      height: 6px;
    }

    &::-webkit-scrollbar-thumb {
      background-color: rgba(144, 147, 153, 0.3);
      border-radius: 3px;

      &:hover {
        background-color: rgba(144, 147, 153, 0.5);
      }
    }

    &::-webkit-scrollbar-track {
      background-color: transparent;
    }
  }
}
</style>


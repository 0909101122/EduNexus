<template>
  <div class="vditor-test-page">
    <van-nav-bar
      title="Markdown 渲染测试"
      left-arrow
      @click-left="$router.back()"
      fixed
      placeholder
    />

    <div class="test-container">
      <van-notice-bar
        left-icon="info-o"
        text="此页面用于测试 Markdown、图片和数学公式的渲染效果"
        wrapable
        :scrollable="false"
      />

      <!-- 测试用例列表 -->
      <van-collapse v-model="activeNames" accordion>
        <!-- 测试 1: 纯文本 -->
        <van-collapse-item title="测试 1: 纯文本" name="1">
          <div class="test-case">
            <div class="test-label">📝 渲染结果：</div>
            <div class="test-result">
              <VditorViewer :content="testCase1" />
            </div>
            <div class="test-label">💻 原始 Markdown：</div>
            <pre class="test-source">{{ testCase1 }}</pre>
          </div>
        </van-collapse-item>

        <!-- 测试 2: 带图片 -->
        <van-collapse-item title="测试 2: 图片显示与点击放大" name="2">
          <div class="test-case">
            <div class="test-label">📝 渲染结果：</div>
            <div class="test-result">
              <VditorViewer :content="testCase2" />
            </div>
            <van-tag type="success" size="medium">✓ 点击图片可放大查看</van-tag>
            <div class="test-label">💻 原始 Markdown：</div>
            <pre class="test-source">{{ testCase2 }}</pre>
          </div>
        </van-collapse-item>

        <!-- 测试 3: 数学公式 -->
        <van-collapse-item title="测试 3: 数学公式渲染" name="3">
          <div class="test-case">
            <div class="test-label">📝 渲染结果：</div>
            <div class="test-result">
              <VditorViewer :content="testCase3" />
            </div>
            <div class="test-label">💻 原始 Markdown：</div>
            <pre class="test-source">{{ testCase3 }}</pre>
          </div>
        </van-collapse-item>

        <!-- 测试 4: 混合内容 -->
        <van-collapse-item title="测试 4: 文字 + 图片 + 公式" name="4">
          <div class="test-case">
            <div class="test-label">📝 渲染结果：</div>
            <div class="test-result">
              <VditorViewer :content="testCase4" />
            </div>
            <div class="test-label">💻 原始 Markdown：</div>
            <pre class="test-source">{{ testCase4 }}</pre>
          </div>
        </van-collapse-item>

        <!-- 测试 5: 选择题模拟 -->
        <van-collapse-item title="测试 5: 选择题（含图片选项）" name="5">
          <div class="test-case">
            <div class="test-label">📝 题目内容：</div>
            <div class="test-result">
              <VditorViewer :content="testCase5Question" />
            </div>
            
            <div class="test-label">📋 选项：</div>
            <van-radio-group v-model="selectedOption" direction="vertical">
              <van-radio
                v-for="(option, idx) in testCase5Options"
                :key="idx"
                :name="String.fromCharCode(65 + idx)"
                class="option-radio"
              >
                <VditorViewer :content="option" />
              </van-radio>
            </van-radio-group>
            
            <van-tag v-if="selectedOption" type="primary" size="medium">
              已选择：{{ selectedOption }}
            </van-tag>
          </div>
        </van-collapse-item>

        <!-- 测试 6: 复杂公式 -->
        <van-collapse-item title="测试 6: 复杂数学公式" name="6">
          <div class="test-case">
            <div class="test-label">📝 渲染结果：</div>
            <div class="test-result">
              <VditorViewer :content="testCase6" />
            </div>
            <div class="test-label">💻 原始 Markdown：</div>
            <pre class="test-source">{{ testCase6 }}</pre>
          </div>
        </van-collapse-item>

        <!-- 测试 7: 表格 -->
        <van-collapse-item title="测试 7: 表格渲染" name="7">
          <div class="test-case">
            <div class="test-label">📝 渲染结果：</div>
            <div class="test-result">
              <VditorViewer :content="testCase7" />
            </div>
            <div class="test-label">💻 原始 Markdown：</div>
            <pre class="test-source">{{ testCase7 }}</pre>
          </div>
        </van-collapse-item>

        <!-- 测试 8: 代码块 -->
        <van-collapse-item title="测试 8: 代码高亮" name="8">
          <div class="test-case">
            <div class="test-label">📝 渲染结果：</div>
            <div class="test-result">
              <VditorViewer :content="testCase8" />
            </div>
            <div class="test-label">💻 原始 Markdown：</div>
            <pre class="test-source">{{ testCase8 }}</pre>
          </div>
        </van-collapse-item>

        <!-- 测试 9: 自定义图片 URL -->
        <van-collapse-item title="测试 9: 自定义图片 URL" name="9">
          <div class="test-case">
            <van-field
              v-model="customImageUrl"
              label="图片 URL"
              placeholder="请输入图片 URL"
              type="textarea"
              rows="2"
            />
            <van-button
              type="primary"
              size="small"
              @click="updateCustomImage"
              style="margin-top: 10px"
            >
              更新预览
            </van-button>
            
            <div class="test-label" style="margin-top: 15px">📝 渲染结果：</div>
            <div class="test-result">
              <VditorViewer :content="testCase9" />
            </div>
          </div>
        </van-collapse-item>

        <!-- 测试 10: 真实题目测试（从管理端复制） -->
        <van-collapse-item title="🎯 测试 10: 真实题目测试（带图片）" name="10">
          <div class="test-case">
            <van-notice-bar
              color="#1989fa"
              background="#ecf9ff"
              left-icon="info-o"
            >
              从管理端「题库管理」复制一道包含图片的题目内容，粘贴到下面测试
            </van-notice-bar>
            
            <van-field
              v-model="realQuestionContent"
              label="题目内容"
              placeholder="请粘贴题目的 Markdown 内容（包含 ![](图片URL) 语法）"
              type="textarea"
              rows="6"
              style="margin-top: 10px"
            />
            
            <van-field
              v-model="realQuestionOptions"
              label="选项内容"
              placeholder="请粘贴选项内容（每行一个，可包含图片）"
              type="textarea"
              rows="4"
              style="margin-top: 10px"
            />
            
            <van-button
              type="primary"
              size="small"
              @click="updateRealQuestion"
              style="margin-top: 10px"
            >
              ✨ 渲染真实题目
            </van-button>
            
            <van-button
              type="default"
              size="small"
              @click="clearRealQuestion"
              style="margin-top: 10px; margin-left: 10px"
            >
              清空
            </van-button>
            
            <!-- 渲染结果 -->
            <div v-if="realQuestionRendered" style="margin-top: 20px">
              <div class="test-label">📝 题目渲染效果：</div>
              <div class="test-result">
                <VditorViewer :content="realQuestionContent" />
              </div>
              
              <div v-if="parsedOptions.length > 0" class="test-label" style="margin-top: 15px">
                📋 选项渲染效果：
              </div>
              <van-radio-group v-if="parsedOptions.length > 0" v-model="selectedRealOption" direction="vertical">
                <van-radio
                  v-for="(option, idx) in parsedOptions"
                  :key="idx"
                  :name="String.fromCharCode(65 + idx)"
                  class="option-radio"
                >
                  <VditorViewer :content="option" />
                </van-radio>
              </van-radio-group>
              
              <van-tag v-if="selectedRealOption" type="primary" size="medium" style="margin-top: 10px">
                已选择：{{ selectedRealOption }}
              </van-tag>
            </div>
            
            <van-empty
              v-else
              description="请输入题目内容并点击「渲染真实题目」"
              image="search"
            />
          </div>
        </van-collapse-item>

        <!-- 测试 11: 真实答题 API 测试（增强版：支持筛选） -->
        <van-collapse-item title="🎮 测试 11: 真实答题 API 测试（可筛选条件）" name="11">
          <div class="test-case">
            <van-notice-bar
              color="#ff976a"
              background="#fffbe8"
              left-icon="fire-o"
            >
              选择年级、学科、知识点等条件，获取真实题目测试渲染效果
            </van-notice-bar>
            
            <!-- 筛选条件 -->
            <van-form style="margin-top: 15px">
              <van-field
                v-model="questionFilters.grade"
                is-link
                readonly
                label="年级"
                placeholder="请选择年级"
                @click="showGradePicker = true"
              />
              <van-popup v-model:show="showGradePicker" position="bottom">
                <van-picker
                  :columns="[gradeOptions]"
                  @confirm="onGradeConfirm"
                  @cancel="showGradePicker = false"
                />
              </van-popup>
              
              <van-field
                v-model="questionFilters.subject"
                is-link
                readonly
                label="学科"
                placeholder="请选择学科"
                @click="showSubjectPicker = true"
              />
              <van-popup v-model:show="showSubjectPicker" position="bottom">
                <van-picker
                  :columns="[subjectOptions]"
                  @confirm="onSubjectConfirm"
                  @cancel="showSubjectPicker = false"
                />
              </van-popup>
              
              <van-field
                v-model="questionFilters.knowledgePoint"
                is-link
                readonly
                label="知识点"
                placeholder="请选择知识点（可选）"
                @click="loadKnowledgePoints"
              />
              <van-popup v-model:show="showKnowledgePicker" position="bottom">
                <van-picker
                  v-if="knowledgePointOptions.length > 0"
                  :columns="[knowledgePointOptions]"
                  @confirm="onKnowledgeConfirm"
                  @cancel="showKnowledgePicker = false"
                />
                <div v-else style="padding: 20px; text-align: center; color: #999;">
                  暂无知识点数据
                </div>
              </van-popup>
              
              <van-field
                v-model="questionFilters.difficultyText"
                is-link
                readonly
                label="难度"
                placeholder="请选择难度（可选）"
                @click="showDifficultyPicker = true"
              />
              <van-popup v-model:show="showDifficultyPicker" position="bottom">
                <van-picker
                  :columns="difficultyOptions"
                  @confirm="onDifficultyConfirm"
                  @cancel="showDifficultyPicker = false"
                />
              </van-popup>
            </van-form>
            
            <van-button
              type="primary"
              size="large"
              :loading="fetchingQuestion"
              @click="fetchQuestionByFilters"
              block
              style="margin-top: 15px"
            >
              {{ fetchingQuestion ? '获取中...' : '🎯 获取题目' }}
            </van-button>
            
            <van-button
              v-if="realApiQuestion"
              type="default"
              size="small"
              @click="clearApiQuestion"
              style="margin-top: 10px"
            >
              清空并重新筛选
            </van-button>
            
            <!-- API 题目渲染结果 -->
            <div v-if="realApiQuestion" style="margin-top: 20px">
              <!-- 题目信息 -->
              <div style="display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 15px">
                <van-tag type="primary" size="large">
                  {{ realApiQuestion.questionType }}
                </van-tag>
                <van-tag v-if="realApiQuestion.difficultyLevel" type="warning" size="large">
                  难度: {{ realApiQuestion.difficultyLevel }}/5
                </van-tag>
                <van-tag v-if="realApiQuestion.knowledgePoint" type="success" size="large">
                  {{ realApiQuestion.knowledgePoint }}
                </van-tag>
              </div>

              <!-- 题目内容 -->
              <div class="test-label">📝 题目内容：</div>
              <div class="test-result">
                <VditorViewer :content="realApiQuestion.questionContent" />
              </div>
              
              <!-- 选项 -->
              <div v-if="realApiQuestion.options" class="test-label" style="margin-top: 15px">
                📋 选项：
              </div>
              <van-radio-group 
                v-if="realApiQuestion.options" 
                v-model="selectedApiOption" 
                direction="vertical"
                style="margin-top: 10px"
              >
                <van-radio
                  v-for="(option, idx) in parseOptions(realApiQuestion.options)"
                  :key="idx"
                  :name="String.fromCharCode(65 + idx)"
                  class="option-radio"
                >
                  <span style="font-weight: bold; margin-right: 8px">
                    {{ String.fromCharCode(65 + idx) }}.
                  </span>
                  <VditorViewer :content="option" />
                </van-radio>
              </van-radio-group>
              
              <!-- 答案解析 -->
              <div v-if="realApiQuestion.answerAnalysis" style="margin-top: 20px">
                <div class="test-label">💡 答案解析：</div>
                <div class="test-result">
                  <VditorViewer :content="realApiQuestion.answerAnalysis" />
                </div>
              </div>
            </div>
            
            <!-- 错误信息 -->
            <van-notice-bar
              v-if="fetchError"
              color="#f44"
              background="#fff2e8"
              left-icon="warning-o"
              style="margin-top: 15px"
            >
              {{ fetchError }}
            </van-notice-bar>
            
            <van-empty
              v-if="!realApiQuestion && !fetchingQuestion && !fetchError"
              description="点击上方按钮获取题目"
              image="search"
            />
          </div>
        </van-collapse-item>

        <!-- 测试 12: 查询昨日录入的题目（带图片） -->
        <van-collapse-item title="📅 测试 12: 昨日录入题目（快速测试）" name="12">
          <div class="test-case">
            <van-notice-bar
              color="#07c160"
              background="#e5f9f0"
              left-icon="clock-o"
            >
              直接查询昨天录入的带图片题目，无需登录，快速验证渲染效果
            </van-notice-bar>
            
            <!-- 操作按钮 -->
            <div style="margin-top: 15px">
              <van-button
                type="success"
                block
                :loading="fetchingYesterdayQuestion"
                @click="fetchYesterdayQuestion"
              >
                {{ fetchingYesterdayQuestion ? '加载中...' : '获取昨日题目' }}
              </van-button>
            </div>
            
            <!-- 题目展示 -->
            <div v-if="yesterdayQuestion" style="margin-top: 15px">
              <van-cell-group inset>
                <van-cell title="题目信息" />
                <van-cell title="年级" :value="yesterdayQuestion.grade" />
                <van-cell title="学科" :value="yesterdayQuestion.subjectType" />
                <van-cell title="知识点" :value="yesterdayQuestion.knowledgePoint" />
                <van-cell title="难度" :value="difficultyLevelText(yesterdayQuestion.difficultyLevel)" />
              </van-cell-group>
              
              <div class="test-result" style="margin-top: 15px">
                <div class="test-label">📝 题目内容：</div>
                <VditorViewer :content="yesterdayQuestion.questionContent" />
              </div>
              
              <div class="test-result" style="margin-top: 15px">
                <div class="test-label">📋 选项：</div>
                <van-radio-group v-model="yesterdaySelectedOption">
                  <van-cell-group inset>
                    <van-cell
                      v-for="(option, index) in yesterdayQuestion.optionsList"
                      :key="index"
                      clickable
                      @click="yesterdaySelectedOption = index"
                    >
                      <template #title>
                        <van-radio :name="index">
                          {{ String.fromCharCode(65 + index) }}. 
                        </van-radio>
                        <VditorViewer :content="option" style="display: inline-block; margin-left: 8px" />
                      </template>
                    </van-cell>
                  </van-cell-group>
                </van-radio-group>
              </div>
              
              <div class="test-result" style="margin-top: 15px">
                <div class="test-label">✅ 正确答案：{{ yesterdayQuestion.correctAnswer }}</div>
              </div>
              
              <div class="test-result" style="margin-top: 15px">
                <div class="test-label">💡 答案解析：</div>
                <VditorViewer :content="yesterdayQuestion.answerAnalysis || '暂无解析'" />
              </div>
            </div>
            
            <!-- 错误提示 -->
            <van-notice-bar
              v-if="yesterdayError"
              type="warning"
              left-icon="warning-o"
              style="margin-top: 15px"
            >
              {{ yesterdayError }}
            </van-notice-bar>
            
            <van-empty
              v-if="!yesterdayQuestion && !fetchingYesterdayQuestion && !yesterdayError"
              description="点击上方按钮获取昨日题目"
              image="search"
            />
          </div>
        </van-collapse-item>
      </van-collapse>

      <!-- 测试总结 -->
      <van-cell-group title="✅ 功能检查清单" inset style="margin-top: 20px">
        <van-cell title="纯文本渲染" :icon="checkIcon" />
        <van-cell title="图片显示（自适应宽度）" :icon="checkIcon" />
        <van-cell title="图片点击放大" :icon="checkIcon" />
        <van-cell title="行内数学公式" :icon="checkIcon" />
        <van-cell title="块级数学公式" :icon="checkIcon" />
        <van-cell title="表格渲染" :icon="checkIcon" />
        <van-cell title="代码高亮" :icon="checkIcon" />
        <van-cell title="选项中的图片" :icon="checkIcon" />
      </van-cell-group>

      <!-- 返回按钮 -->
      <div class="footer-actions">
        <van-button type="primary" block @click="$router.back()">
          返回首页
        </van-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { showToast } from 'vant'
import VditorViewer from '@/components/VditorViewer.vue'

// 折叠面板激活项（accordion 模式下应为字符串）
const activeNames = ref('1')

// 选择题选中项
const selectedOption = ref('')

// 图标
const checkIcon = 'success'

// ==================== 测试用例 ====================

// 测试 1: 纯文本
const testCase1 = `这是一段普通的文本内容。

**加粗文字** 和 *斜体文字*

- 列表项 1
- 列表项 2
- 列表项 3`

// 测试 2: 带图片（使用公开图片 URL）
const testCase2 = `请看下图，这是一张示例图片：

![示例图片](https://picsum.photos/400/300)

图片说明：点击图片可以放大查看。`

// 测试 3: 数学公式
const testCase3 = `行内公式：一元二次方程 $ax^2 + bx + c = 0$ 的解为：

$$
x = \\frac{-b \\pm \\sqrt{b^2 - 4ac}}{2a}
$$

圆的面积公式：$S = \\pi r^2$`

// 测试 4: 混合内容
const testCase4 = `## 题目：计算圆的面积

根据下图，已知圆的半径 $r = 5$ cm：

![圆形示例](https://picsum.photos/300/300)

使用面积公式：

$$
S = \\pi r^2 = \\pi \\times 5^2 = 25\\pi \\approx 78.54 \\text{ cm}^2
$$`

// 测试 5: 选择题
const testCase5Question = `求解方程 $x^2 - 5x + 6 = 0$ 的解集：`

const testCase5Options = [
  '$x = 2$ 或 $x = 3$',
  '$x = 1$ 或 $x = 6$',
  '$x = -2$ 或 $x = -3$',
  '![选项图片](https://picsum.photos/150/100) 无实数解'
]

// 测试 6: 复杂公式
const testCase6 = `### 复杂数学公式示例

**求和公式**：

$$
\\sum_{i=1}^{n} i = \\frac{n(n+1)}{2}
$$

**积分公式**：

$$
\\int_{0}^{\\infty} e^{-x^2} dx = \\frac{\\sqrt{\\pi}}{2}
$$

**矩阵表示**：

$$
\\begin{bmatrix}
a & b \\\\
c & d
\\end{bmatrix}
$$`

// 测试 7: 表格
const testCase7 = `### 成绩统计表

| 科目 | 分数 | 等级 |
|------|------|------|
| 数学 | 95   | A    |
| 语文 | 88   | B+   |
| 英语 | 92   | A-   |`

// 测试 8: 代码块
const testCase8 = `### 代码示例

\`\`\`javascript
function fibonacci(n) {
  if (n <= 1) return n
  return fibonacci(n - 1) + fibonacci(n - 2)
}

console.log(fibonacci(10)) // 55
\`\`\`

行内代码：\`const sum = a + b\``

// 测试 9: 自定义图片
const customImageUrl = ref('https://picsum.photos/400/250')
const testCase9 = ref(`自定义图片测试：

![自定义图片](${customImageUrl.value})`)

const updateCustomImage = () => {
  testCase9.value = `自定义图片测试：

![自定义图片](${customImageUrl.value})`
}

// 测试 10: 真实题目测试
const realQuestionContent = ref('')
const realQuestionOptions = ref('')
const realQuestionRendered = ref(false)
const selectedRealOption = ref('')
const parsedOptions = ref<string[]>([])

const updateRealQuestion = () => {
  if (!realQuestionContent.value.trim()) {
    showToast('请输入题目内容')
    return
  }
  
  // 解析选项（按行分割）
  if (realQuestionOptions.value.trim()) {
    parsedOptions.value = realQuestionOptions.value
      .split('\n')
      .map(opt => opt.trim())
      .filter(opt => opt.length > 0)
  } else {
    parsedOptions.value = []
  }
  
  realQuestionRendered.value = true
  selectedRealOption.value = ''
  
  console.log('📝 真实题目已渲染')
  console.log('题目内容:', realQuestionContent.value.substring(0, 100))
  console.log('选项数量:', parsedOptions.value.length)
}

const clearRealQuestion = () => {
  realQuestionContent.value = ''
  realQuestionOptions.value = ''
  realQuestionRendered.value = false
  selectedRealOption.value = ''
  parsedOptions.value = []
  console.log('🗑️ 已清空真实题目')
}

// ==================== 测试 11: 真实答题 API 测试（增强版）====================

// API 题目相关
const realApiQuestion = ref<any>(null)
const selectedApiOption = ref('')
const fetchingQuestion = ref(false)
const fetchError = ref('')

// 昨日题目相关（测试 12）
const yesterdayQuestion = ref<any>(null)
const yesterdaySelectedOption = ref(0)
const fetchingYesterdayQuestion = ref(false)
const yesterdayError = ref('')

// 筛选条件
const questionFilters = ref({
  grade: '三年级',
  subject: '数学',
  knowledgePoint: '',
  difficulty: undefined as number | undefined,
  difficultyText: ''
})

// Picker 显示状态
const showGradePicker = ref(false)
const showSubjectPicker = ref(false)
const showKnowledgePicker = ref(false)
const showDifficultyPicker = ref(false)

// 选项数据
const gradeOptions = [
  '一年级', '二年级', '三年级', '四年级', '五年级', '六年级',
  '初一', '初二', '初三', '高一', '高二', '高三'
]

const subjectOptions = ['数学', '语文', '英语', '物理', '化学']

const knowledgePointOptions = ref<string[]>([])

const difficultyOptions = [
  { text: '不限', value: undefined },
  { text: '1级（简单）', value: 1 },
  { text: '2级（较易）', value: 2 },
  { text: '3级（中等）', value: 3 },
  { text: '4级（较难）', value: 4 },
  { text: '5级（困难）', value: 5 }
]

// 解析选项（支持逗号分隔、JSON数组、纯文本）
const parseOptions = (optionsStr: string): string[] => {
  if (!optionsStr) return []
  
  try {
    // 尝试解析为 JSON 数组
    const parsed = JSON.parse(optionsStr)
    if (Array.isArray(parsed)) {
      return parsed
    }
  } catch (e) {
    // 不是 JSON，继续处理
  }
  
  // 尝试按逗号分隔
  if (optionsStr.includes(',')) {
    return optionsStr.split(',').map(opt => opt.trim()).filter(Boolean)
  }
  
  // 尝试按换行分隔
  if (optionsStr.includes('\n')) {
    return optionsStr.split('\n').map(opt => opt.trim()).filter(Boolean)
  }
  
  // 返回单个选项
  return [optionsStr]
}

// Picker 选择器处理
const onGradeConfirm = ({ selectedValues }: any) => {
  questionFilters.value.grade = selectedValues[0]
  showGradePicker.value = false
}

const onSubjectConfirm = ({ selectedValues }: any) => {
  questionFilters.value.subject = selectedValues[0]
  showSubjectPicker.value = false
  // 切换学科后清空知识点
  questionFilters.value.knowledgePoint = ''
  knowledgePointOptions.value = []
}

const onKnowledgeConfirm = ({ selectedValues }: any) => {
  questionFilters.value.knowledgePoint = selectedValues[0]
  showKnowledgePicker.value = false
}

const onDifficultyConfirm = ({ selectedOptions }: any) => {
  const option = selectedOptions[0]
  questionFilters.value.difficultyText = option.text
  questionFilters.value.difficulty = option.value
  showDifficultyPicker.value = false
}

// 加载知识点列表
const loadKnowledgePoints = async () => {
    // 如果已经加载过，直接显示（但要排除只有"不限"的情况）
  if (knowledgePointOptions.value.length > 1) {
    console.log('✅ 使用缓存的知识点列表:', knowledgePointOptions.value.length, '个')
    console.log('缓存的列表:', knowledgePointOptions.value)
    showKnowledgePicker.value = true
    return
  }
  
  // 重置列表（清除之前的"不限"）
  knowledgePointOptions.value = []
  
  try {
    console.log('🔄 开始加载知识点列表，学科:', questionFilters.value.subject)
    
    showToast({
      message: '加载知识点...',
      duration: 500
    })
    
    // 动态导入 request（带 Token）
    const { default: request } = await import('@/utils/request')
    
    const response = await request.get('/api/question-bank/knowledge-points', {
      params: {
        subjectType: questionFilters.value.subject
      }
    })
    
    console.log('📡 API 响应:', response.data)
    console.log('📡 API 数据详情:', {
      success: response.data.success,
      dataType: typeof response.data.data,
      dataIsArray: Array.isArray(response.data.data),
      dataLength: response.data.data?.length,
      firstFew: response.data.data?.slice(0, 3)
    })
    
    if (response.data.success && response.data.data && response.data.data.length > 0) {
      knowledgePointOptions.value = ['不限', ...response.data.data]
      console.log('✅ 知识点加载成功:', knowledgePointOptions.value.length, '个')
      console.log('✅ 完整列表:', knowledgePointOptions.value)
      showKnowledgePicker.value = true
    } else {
      console.warn('⚠️ 暂无知识点数据，response.data.data =', response.data.data)
      showToast('暂无知识点数据，您可以直接获取题目（不限知识点）')
      // 不设置任何选项，让用户跳过知识点选择
      knowledgePointOptions.value = []
      // 不显示 Picker
      showKnowledgePicker.value = false
    }
  } catch (error: any) {
    console.error('❌ 加载知识点失败:', error)
    
    // 检查是否是 403 认证错误
    if (error.response?.status === 403 || error.response?.status === 401) {
      showToast({
        message: '⚠️ 需要登录才能查看知识点列表\n您可以直接点击"获取题目"（不限知识点）',
        duration: 3000,
        position: 'top'
      })
    } else {
      showToast('加载知识点失败，您可以直接获取题目（不限知识点）')
    }
    
    // 失败时不显示 Picker，让用户跳过
    knowledgePointOptions.value = []
    showKnowledgePicker.value = false
  }
}

// 根据筛选条件获取题目
const fetchQuestionByFilters = async () => {
  try {
    fetchingQuestion.value = true
    fetchError.value = ''
    
    console.log('🎯 开始获取题目（根据筛选条件）...', questionFilters.value)
    
    // 动态导入 request（带 Token）
    const { default: request } = await import('@/utils/request')
    
    // 构建查询参数
    const params: any = {
      grade: questionFilters.value.grade,
      subjectType: questionFilters.value.subject,
      pageNum: 1,
      pageSize: 50  // 获取 50 道题，随机选一道
    }
    
    if (questionFilters.value.knowledgePoint && questionFilters.value.knowledgePoint !== '不限') {
      params.knowledgePoint = questionFilters.value.knowledgePoint
    }
    
    if (questionFilters.value.difficulty !== undefined) {
      params.difficultyLevel = questionFilters.value.difficulty
    }
    
    console.log('📝 请求参数:', params)
    
    // 调用题库列表 API
    const response = await request.get('/api/question-bank/list', { params })
    
    console.log('✅ API 响应:', response.data)
    
    if (!response.data.success) {
      fetchError.value = response.data.message || '获取题目失败'
      showToast(fetchError.value)
      return
    }
    
    const questions = response.data.data.list || response.data.data
    
    if (!questions || questions.length === 0) {
      fetchError.value = '暂无符合条件的题目'
      showToast({
        message: '暂无符合条件的题目，请调整筛选条件',
        duration: 2000
      })
      return
    }
    
    // 随机选择一道题
    const randomIndex = Math.floor(Math.random() * questions.length)
    const question = questions[randomIndex]
    
    console.log(`✅ 从 ${questions.length} 道题中随机选择第 ${randomIndex + 1} 道`)
    console.log('题目数据:', question)
    
    // 转换为统一格式
    realApiQuestion.value = {
      questionId: question.id,
      questionType: question.questionType,
      questionContent: question.questionContent,
      options: question.options,
      difficultyLevel: question.difficultyLevel,
      knowledgePoint: question.knowledgePoint,
      correctAnswer: question.correctAnswer,
      answerAnalysis: question.answerAnalysis
    }
    
    selectedApiOption.value = ''
    
    showToast({
      message: `题目加载成功！（${question.questionType} / 难度 ${question.difficultyLevel}）`,
      position: 'top',
      duration: 2000
    })
    
  } catch (error: any) {
    console.error('❌ 获取题目失败:', error)
    
    // 检查是否是 403 认证错误
    if (error.response?.status === 403 || error.response?.status === 401) {
      fetchError.value = '需要登录才能获取题目'
      showToast({
        message: '⚠️ 需要登录才能获取题目\n请先登录学生账号',
        duration: 3000,
        position: 'top'
      })
    } else {
      fetchError.value = error.message || '获取题目失败'
      showToast({
        message: '获取题目失败: ' + (error.message || '未知错误'),
        position: 'top'
      })
    }
  } finally {
    fetchingQuestion.value = false
  }
}

// 清空 API 题目
const clearApiQuestion = () => {
  realApiQuestion.value = null
  selectedApiOption.value = ''
  fetchError.value = ''
  console.log('🗑️ 已清空 API 题目')
}

// ==================== 测试 12: 查询昨日录入的题目 ====================

// 难度等级转文本
const difficultyLevelText = (level: number | undefined) => {
  const map: Record<number, string> = {
    1: '简单',
    2: '中等',
    3: '困难'
  }
  return level ? (map[level] || '未知') : '未设置'
}

// 获取昨天的日期范围（格式：YYYY-MM-DD）
// 如果昨天没有数据，可以修改为查询最近 7 天：const yesterday = new Date(now.getTime() - 7 * 24 * 60 * 60 * 1000)
const getYesterdayDateRange = () => {
  const now = new Date()
  const yesterday = new Date(now.getTime() - 24 * 60 * 60 * 1000)
  const year = yesterday.getFullYear()
  const month = String(yesterday.getMonth() + 1).padStart(2, '0')
  const day = String(yesterday.getDate()).padStart(2, '0')
  const dateStr = `${year}-${month}-${day}`
  
  return {
    startTime: `${dateStr} 00:00:00`,
    endTime: `${dateStr} 23:59:59`
  }
}

// 获取昨日题目
const fetchYesterdayQuestion = async () => {
  try {
    fetchingYesterdayQuestion.value = true
    yesterdayError.value = ''
    
    console.log('📅 开始获取昨日录入题目...')
    
    // 动态导入 axios（无需 Token，已放行）
    const axios = (await import('axios')).default
    
    // 获取昨天的日期范围
    const { startTime, endTime } = getYesterdayDateRange()
    console.log('🕒 查询时间范围:', startTime, '~', endTime)
    
    // 调用后端 API（已在 SecurityConfig 中放行，无需登录）
    const response = await axios.get('http://localhost:8080/api/question-bank/list', {
      params: {
        createdStartTime: startTime,
        createdEndTime: endTime,
        pageNum: 1,
        pageSize: 10  // 获取最近 10 道题
      }
    })
    
    console.log('✅ API 响应:', response.data)
    
    // 后端返回格式：{code: 0, message: '操作成功', data: {list: [...], total: 5}}
    if (response.data.code === 0 && response.data.data && response.data.data.list) {
      const questions = response.data.data.list
      
      if (questions.length === 0) {
        yesterdayError.value = '未找到昨日录入的题目，请检查是否有题目录入'
        showToast({
          message: '未找到昨日题目',
          position: 'top'
        })
        return
      }
      
      // 随机选择一道题（或选择第一道）
      const randomIndex = Math.floor(Math.random() * questions.length)
      const question = questions[randomIndex]
      
      console.log('🎲 随机选择题目:', question)
      
      // 处理选项（可能是字符串或数组）
      let optionsList = []
      if (Array.isArray(question.options)) {
        optionsList = question.options
      } else if (typeof question.options === 'string') {
        // 尝试解析 JSON
        try {
          const parsed = JSON.parse(question.options)
          optionsList = Array.isArray(parsed) ? parsed : [question.options]
        } catch {
          // 如果不是 JSON，按逗号分割
          optionsList = question.options.split(',').map((opt: string) => opt.trim())
        }
      }
      
      yesterdayQuestion.value = {
        ...question,
        optionsList
      }
      
      // 调试：打印题目内容格式
      console.log('📝 题目内容:', question.questionContent?.substring(0, 200))
      console.log('📝 选项:', optionsList)
      console.log('📝 答案解析:', question.answerAnalysis?.substring(0, 200))
      console.log('🔍 题目内容是否包含公式定界符 $:', question.questionContent?.includes('$'))
      console.log('🔍 答案解析是否包含公式定界符 $:', question.answerAnalysis?.includes('$'))
      
      showToast({
        message: `成功获取题目！共找到 ${questions.length} 道昨日题目`,
        position: 'top'
      })
    } else {
      throw new Error(response.data.message || '获取失败')
    }
  } catch (error: any) {
    console.error('❌ 获取昨日题目失败:', error)
    yesterdayError.value = error.message || '获取昨日题目失败，请稍后重试'
    showToast({
      message: '获取失败: ' + (error.message || '未知错误'),
      position: 'top'
    })
  } finally {
    fetchingYesterdayQuestion.value = false
  }
}
</script>

<style lang="scss" scoped>
.vditor-test-page {
  min-height: 100vh;
  height: 100%;
  background-color: #f7f8fa;
  padding-bottom: 80px; // 增加底部间距，避免内容被遮挡
  overflow-y: auto; // 确保可以滚动
  -webkit-overflow-scrolling: touch; // iOS 平滑滚动
}

.test-container {
  padding: 16px;
  padding-bottom: 40px; // 底部额外间距
}

.test-case {
  padding: 16px;
  background: #fff;
  border-radius: 8px;
}

.test-label {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  margin-top: 16px;
  margin-bottom: 8px;
  
  &:first-child {
    margin-top: 0;
  }
}

.test-result {
  padding: 16px;
  background: #f9f9f9;
  border-radius: 8px;
  border: 1px solid #e0e0e0;
  margin-bottom: 12px;
  max-height: 500px; // 限制最大高度
  overflow-y: auto; // 纵向滚动
  -webkit-overflow-scrolling: touch; // iOS 平滑滚动
}

.test-source {
  padding: 12px;
  background: #2d2d2d;
  color: #f8f8f2;
  border-radius: 6px;
  font-size: 12px;
  line-height: 1.6;
  overflow-x: auto; // 横向滚动
  overflow-y: auto; // 纵向滚动
  max-height: 300px; // 限制最大高度
  white-space: pre-wrap;
  word-wrap: break-word;
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  -webkit-overflow-scrolling: touch; // iOS 平滑滚动
}

.option-radio {
  margin-bottom: 12px;
  padding: 12px;
  background: #f9f9f9;
  border-radius: 8px;
  border: 1px solid #e0e0e0;
  
  &:last-child {
    margin-bottom: 0;
  }
  
  :deep(.van-radio__label) {
    flex: 1;
    margin-left: 8px;
  }
}

.footer-actions {
  margin-top: 24px;
  padding: 0 16px;
}

// Vant 组件样式覆盖
:deep(.van-collapse-item__content) {
  padding: 0;
}

:deep(.van-notice-bar) {
  margin-bottom: 16px;
}

:deep(.van-tag) {
  margin-top: 12px;
}
</style>


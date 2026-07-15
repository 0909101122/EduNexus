<script setup lang="ts">
import { computed, ref } from 'vue';

import { ElMessage } from 'element-plus';

// 符号定义
interface MathSymbol {
  display: string; // 显示的符号
  latex: string; // LaTeX 代码
  name: string; // 符号名称（用于搜索）
}

// Props
const props = defineProps<{
  modelValue: boolean;
}>();

// Emits
const emit = defineEmits<{
  insert: [latex: string];
  'update:modelValue': [value: boolean];
}>();

// 状态
const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val),
});

const activeTab = ref('operators');
const searchKeyword = ref('');

// 符号库
const symbols = {
  operators: [
    { display: '+', latex: '+', name: '加号' },
    { display: '−', latex: '-', name: '减号' },
    { display: '×', latex: String.raw`\times`, name: '乘号' },
    { display: '÷', latex: String.raw`\div`, name: '除号' },
    { display: '±', latex: String.raw`\pm`, name: '加减号' },
    { display: '∓', latex: String.raw`\mp`, name: '减加号' },
    { display: '·', latex: String.raw`\cdot`, name: '点乘' },
    { display: '√', latex: String.raw`\sqrt{}`, name: '根号' },
    { display: '∛', latex: String.raw`\sqrt[3]{}`, name: '立方根' },
    { display: 'x²', latex: 'x^2', name: '平方' },
    { display: 'x³', latex: 'x^3', name: '立方' },
    { display: 'xⁿ', latex: 'x^n', name: '幂次' },
    { display: 'x₁', latex: 'x_1', name: '下标' },
    { display: '½', latex: String.raw`\frac{1}{2}`, name: '二分之一' },
    { display: '⅓', latex: String.raw`\frac{1}{3}`, name: '三分之一' },
    { display: '¼', latex: String.raw`\frac{1}{4}`, name: '四分之一' },
    { display: 'a/b', latex: String.raw`\frac{a}{b}`, name: '分数' },
  ] as MathSymbol[],

  geometry: [
    { display: '□', latex: String.raw`\square`, name: '正方形' },
    { display: '○', latex: String.raw`\bigcirc`, name: '圆形' },
    { display: '△', latex: String.raw`\triangle`, name: '三角形' },
    { display: '◇', latex: String.raw`\diamond`, name: '菱形' },
    { display: '▭', latex: String.raw`\Box`, name: '长方形' },
    { display: '∠', latex: String.raw`\angle`, name: '角' },
    { display: '⊥', latex: String.raw`\perp`, name: '垂直' },
    { display: '∥', latex: String.raw`\parallel`, name: '平行' },
    { display: '≅', latex: String.raw`\cong`, name: '全等' },
    { display: '∼', latex: String.raw`\sim`, name: '相似' },
  ] as MathSymbol[],

  greek: [
    { display: 'α', latex: String.raw`\alpha`, name: 'alpha' },
    { display: 'β', latex: String.raw`\beta`, name: 'beta' },
    { display: 'γ', latex: String.raw`\gamma`, name: 'gamma' },
    { display: 'δ', latex: String.raw`\delta`, name: 'delta' },
    { display: 'ε', latex: String.raw`\epsilon`, name: 'epsilon' },
    { display: 'θ', latex: String.raw`\theta`, name: 'theta' },
    { display: 'λ', latex: String.raw`\lambda`, name: 'lambda' },
    { display: 'μ', latex: String.raw`\mu`, name: 'mu' },
    { display: 'π', latex: String.raw`\pi`, name: 'pi' },
    { display: 'ρ', latex: String.raw`\rho`, name: 'rho' },
    { display: 'σ', latex: String.raw`\sigma`, name: 'sigma' },
    { display: 'φ', latex: String.raw`\phi`, name: 'phi' },
    { display: 'ω', latex: String.raw`\omega`, name: 'omega' },
    { display: 'Σ', latex: String.raw`\Sigma`, name: 'Sigma大写' },
    { display: 'Δ', latex: String.raw`\Delta`, name: 'Delta大写' },
    { display: 'Ω', latex: String.raw`\Omega`, name: 'Omega大写' },
  ] as MathSymbol[],

  comparison: [
    { display: '=', latex: '=', name: '等于' },
    { display: '≠', latex: String.raw`\ne`, name: '不等于' },
    { display: '<', latex: '<', name: '小于' },
    { display: '>', latex: '>', name: '大于' },
    { display: '≤', latex: String.raw`\le`, name: '小于等于' },
    { display: '≥', latex: String.raw`\ge`, name: '大于等于' },
    { display: '≈', latex: String.raw`\approx`, name: '约等于' },
    { display: '≡', latex: String.raw`\equiv`, name: '恒等于' },
    { display: '∝', latex: String.raw`\propto`, name: '正比' },
  ] as MathSymbol[],

  others: [
    { display: '∑', latex: String.raw`\sum`, name: '求和' },
    { display: '∫', latex: String.raw`\int`, name: '积分' },
    { display: '∏', latex: String.raw`\prod`, name: '连乘' },
    { display: '∞', latex: String.raw`\infty`, name: '无穷大' },
    { display: '∅', latex: String.raw`\emptyset`, name: '空集' },
    { display: '∈', latex: String.raw`\in`, name: '属于' },
    { display: '∉', latex: String.raw`\notin`, name: '不属于' },
    { display: '⊂', latex: String.raw`\subset`, name: '子集' },
    { display: '⊃', latex: String.raw`\supset`, name: '超集' },
    { display: '∪', latex: String.raw`\cup`, name: '并集' },
    { display: '∩', latex: String.raw`\cap`, name: '交集' },
    { display: '°', latex: String.raw`^\circ`, name: '度' },
    { display: '%', latex: String.raw`\%`, name: '百分号' },
    { display: '‰', latex: String.raw`\permil`, name: '千分号' },
  ] as MathSymbol[],
};

// 搜索过滤
const filteredSymbols = computed(() => {
  if (!searchKeyword.value) {
    return symbols;
  }

  const keyword = searchKeyword.value.toLowerCase();
  const result: Record<string, MathSymbol[]> = {};

  for (const [category, symbolList] of Object.entries(symbols)) {
    result[category] = symbolList.filter(
      (symbol) =>
        symbol.name.toLowerCase().includes(keyword) ||
        symbol.latex.toLowerCase().includes(keyword) ||
        symbol.display.includes(keyword),
    );
  }

  return result;
});

// 插入符号
const insertSymbol = (symbol: MathSymbol) => {
  // 如果 latex 中包含 {}，说明需要用户填充内容
  const hasPlaceholder = symbol.latex.includes('{}');

  if (hasPlaceholder) {
    ElMessage.success(`已插入 ${symbol.name}，请在 {} 中填写内容`);
  } else {
    ElMessage.success(`已插入 ${symbol.name}`);
  }

  // 发送插入事件
  emit('insert', `$${symbol.latex}$`);

  // 关闭对话框
  visible.value = false;
};

// 暴露给父组件的方法
defineExpose({
  open: () => {
    visible.value = true;
  },
  close: () => {
    visible.value = false;
  },
});
</script>

<template>
  <el-dialog
    v-model="visible"
    title="插入数学符号"
    width="600px"
    :close-on-click-modal="false"
  >
    <!-- 搜索框 -->
    <div class="search-box">
      <el-input
        v-model="searchKeyword"
        placeholder="搜索符号或 LaTeX 代码..."
        clearable
        prefix-icon="Search"
      />
    </div>

    <!-- 符号分类 -->
    <el-tabs v-model="activeTab" type="card">
      <!-- 运算符 -->
      <el-tab-pane label="运算符" name="operators">
        <div class="symbol-grid">
          <div
            v-for="symbol in filteredSymbols.operators"
            :key="symbol.latex"
            class="symbol-item"
            @click="insertSymbol(symbol)"
          >
            <div class="symbol-display">{{ symbol.display }}</div>
            <div class="symbol-latex">{{ symbol.latex }}</div>
          </div>
        </div>
      </el-tab-pane>

      <!-- 几何符号 -->
      <el-tab-pane label="几何" name="geometry">
        <div class="symbol-grid">
          <div
            v-for="symbol in filteredSymbols.geometry"
            :key="symbol.latex"
            class="symbol-item"
            @click="insertSymbol(symbol)"
          >
            <div class="symbol-display">{{ symbol.display }}</div>
            <div class="symbol-latex">{{ symbol.latex }}</div>
          </div>
        </div>
      </el-tab-pane>

      <!-- 希腊字母 -->
      <el-tab-pane label="希腊字母" name="greek">
        <div class="symbol-grid">
          <div
            v-for="symbol in filteredSymbols.greek"
            :key="symbol.latex"
            class="symbol-item"
            @click="insertSymbol(symbol)"
          >
            <div class="symbol-display">{{ symbol.display }}</div>
            <div class="symbol-latex">{{ symbol.latex }}</div>
          </div>
        </div>
      </el-tab-pane>

      <!-- 比较符号 -->
      <el-tab-pane label="比较" name="comparison">
        <div class="symbol-grid">
          <div
            v-for="symbol in filteredSymbols.comparison"
            :key="symbol.latex"
            class="symbol-item"
            @click="insertSymbol(symbol)"
          >
            <div class="symbol-display">{{ symbol.display }}</div>
            <div class="symbol-latex">{{ symbol.latex }}</div>
          </div>
        </div>
      </el-tab-pane>

      <!-- 其他符号 -->
      <el-tab-pane label="其他" name="others">
        <div class="symbol-grid">
          <div
            v-for="symbol in filteredSymbols.others"
            :key="symbol.latex"
            class="symbol-item"
            @click="insertSymbol(symbol)"
          >
            <div class="symbol-display">{{ symbol.display }}</div>
            <div class="symbol-latex">{{ symbol.latex }}</div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <template #footer>
      <div class="dialog-footer">
        <div class="footer-tip">
          💡 提示：点击符号即可插入，也可以直接输入 LaTeX 代码（如 $\alpha$）
        </div>
        <el-button @click="visible = false">关闭</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<style lang="scss" scoped>
.search-box {
  margin-bottom: 16px;
}

.symbol-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(100px, 1fr));
  gap: 12px;
  max-height: 400px;
  padding: 16px 0;
  overflow-y: auto;
}

.symbol-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 16px 8px;
  cursor: pointer;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color);
  border-radius: 6px;
  transition: all 0.2s;

  &:hover {
    background: var(--el-color-primary-light-9);
    border-color: var(--el-color-primary);
    box-shadow: 0 4px 8px rgb(0 0 0 / 10%);
    transform: translateY(-2px);
  }

  &:active {
    transform: translateY(0);
  }

  .symbol-display {
    margin-bottom: 8px;
    font-family: 'KaTeX_Main', 'Times New Roman', serif;
    font-size: 28px;
    font-weight: bold;
    color: var(--el-text-color-primary);
  }

  .symbol-latex {
    max-width: 100%;
    padding: 2px 6px;
    overflow: hidden;
    text-overflow: ellipsis;
    font-family: 'Courier New', monospace;
    font-size: 12px;
    color: var(--el-text-color-secondary);
    white-space: nowrap;
    background: var(--el-fill-color-light);
    border-radius: 3px;
  }
}

.dialog-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;

  .footer-tip {
    flex: 1;
    padding-right: 16px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }
}

// 空状态
.el-tab-pane:empty::after {
  display: block;
  padding: 40px;
  color: var(--el-text-color-secondary);
  text-align: center;
  content: '暂无匹配的符号';
}
</style>

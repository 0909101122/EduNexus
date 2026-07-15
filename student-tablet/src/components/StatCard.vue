<!-- 统计卡片组件 - 用于首页数据展示 -->
<template>
  <div class="stat-card" :class="[`stat-card--${type}`, { 'stat-card--hover': clickable }]" @click="handleClick">
    <!-- 背景装饰 -->
    <div class="stat-card__bg" />

    <!-- 卡片内容 -->
    <div class="stat-card__content">
      <!-- 图标 -->
      <div class="stat-card__icon" v-if="icon">
        <van-icon :name="icon" />
      </div>

      <!-- 数值 -->
      <div class="stat-card__number">{{ displayNumber }}</div>

      <!-- 标签 -->
      <div class="stat-card__label">{{ label }}</div>

      <!-- 副标签 -->
      <div v-if="sublabel" class="stat-card__sublabel">{{ sublabel }}</div>

      <!-- 趋势指标 -->
      <div v-if="trend" class="stat-card__trend" :class="{ 'stat-card__trend--positive': trend > 0 }">
        <van-icon :name="trend > 0 ? 'arrow-up' : 'arrow-down'" />
        <span>{{ Math.abs(trend) }}%</span>
      </div>
    </div>

    <!-- 右侧装饰 -->
    <div class="stat-card__decoration" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { showToast } from 'vant'

interface Props {
  number?: number | string
  label: string
  sublabel?: string
  icon?: string
  type?: 'primary' | 'success' | 'warning' | 'danger' | 'info'
  clickable?: boolean
  trend?: number // 正数表示上升，负数表示下降
  animated?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  type: 'primary',
  clickable: false,
  animated: true
})

const emit = defineEmits<{
  click: []
}>()

const animateNumber = ref(0)
const displayNumber = computed(() => {
  if (typeof props.number === 'string') return props.number
  if (!props.animated) return props.number || 0
  return animateNumber.value.toLocaleString()
})

// 数字滚动动画
const animateNumberUp = () => {
  const target = typeof props.number === 'number' ? props.number : 0
  const duration = 1000
  const startTime = Date.now()
  
  const animate = () => {
    const elapsed = Date.now() - startTime
    const progress = Math.min(elapsed / duration, 1)
    
    animateNumber.value = Math.floor(target * progress)
    
    if (progress < 1) {
      requestAnimationFrame(animate)
    } else {
      animateNumber.value = target
    }
  }
  
  animate()
}

const handleClick = () => {
  if (props.clickable) {
    emit('click')
  }
}

onMounted(() => {
  if (props.animated && typeof props.number === 'number') {
    animateNumberUp()
  }
})
</script>

<style lang="scss" scoped>
@import '@/assets/styles/variables.scss';
@import '@/assets/styles/animations.scss';

.stat-card {
  position: relative;
  overflow: hidden;
  background: white;
  border-radius: $radius-lg;
  padding: $spacing-lg;
  box-shadow: $shadow-md;
  @include transition-all(300ms, $ease-in-out);

  &:hover {
    box-shadow: $shadow-lg;
    transform: translateY(-2px);
  }

  &.stat-card--hover {
    cursor: pointer;

    &:active {
      transform: scale(0.98);
    }
  }

  // 背景装饰
  &__bg {
    position: absolute;
    top: 0;
    right: 0;
    width: 120px;
    height: 120px;
    border-radius: 50%;
    opacity: 0.05;
    pointer-events: none;
  }

  // 右侧装饰
  &__decoration {
    position: absolute;
    bottom: -30px;
    right: -30px;
    width: 150px;
    height: 150px;
    border-radius: 50%;
    opacity: 0.03;
    pointer-events: none;
  }

  // 内容区
  &__content {
    position: relative;
    z-index: 1;
    display: flex;
    flex-direction: column;
    gap: $spacing-sm;
  }

  // 图标
  &__icon {
    font-size: 28px;
    width: 44px;
    height: 44px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: $radius-md;
    margin-bottom: $spacing-xs;

    .van-icon {
      display: flex;
    }
  }

  // 数值
  &__number {
    font-size: 28px;
    font-weight: $font-weight-bold;
    line-height: $line-height-tight;
    margin: $spacing-sm 0;
  }

  // 标签
  &__label {
    font-size: $font-size-base;
    color: $text-secondary;
    font-weight: $font-weight-medium;
  }

  // 副标签
  &__sublabel {
    font-size: $font-size-sm;
    color: $text-hint;
    font-weight: $font-weight-normal;
  }

  // 趋势
  &__trend {
    display: inline-flex;
    align-items: center;
    gap: $spacing-xs;
    font-size: $font-size-sm;
    font-weight: $font-weight-semibold;
    color: $danger-color;
    margin-top: $spacing-xs;

    &--positive {
      color: $success-color;
    }

    .van-icon {
      font-size: 12px;
    }
  }

  // 类型变量
  &--primary {
    --stat-color: #{$primary-color};
    --stat-bg: #{$primary-light};

    .stat-card__bg,
    .stat-card__decoration {
      background-color: var(--stat-color);
    }

    .stat-card__icon {
      background-color: var(--stat-bg);
      color: var(--stat-color);
    }

    .stat-card__number {
      color: var(--stat-color);
    }
  }

  &--success {
    --stat-color: #{$success-color};
    --stat-bg: #{$success-light};

    .stat-card__bg,
    .stat-card__decoration {
      background-color: var(--stat-color);
    }

    .stat-card__icon {
      background-color: var(--stat-bg);
      color: var(--stat-color);
    }

    .stat-card__number {
      color: var(--stat-color);
    }
  }

  &--warning {
    --stat-color: #{$warning-color};
    --stat-bg: #{$warning-light};

    .stat-card__bg,
    .stat-card__decoration {
      background-color: var(--stat-color);
    }

    .stat-card__icon {
      background-color: var(--stat-bg);
      color: var(--stat-color);
    }

    .stat-card__number {
      color: var(--stat-color);
    }
  }

  &--danger {
    --stat-color: #{$danger-color};
    --stat-bg: #{$danger-light};

    .stat-card__bg,
    .stat-card__decoration {
      background-color: var(--stat-color);
    }

    .stat-card__icon {
      background-color: var(--stat-bg);
      color: var(--stat-color);
    }

    .stat-card__number {
      color: var(--stat-color);
    }
  }

  &--info {
    --stat-color: #{$primary-dark};
    --stat-bg: #{$primary-light};

    .stat-card__bg,
    .stat-card__decoration {
      background-color: var(--stat-color);
    }

    .stat-card__icon {
      background-color: var(--stat-bg);
      color: var(--stat-color);
    }

    .stat-card__number {
      color: var(--stat-color);
    }
  }
}

// 入场动画
.stat-card {
  animation: slideInUp 500ms $ease-out forwards;
  
  @for $i from 0 through 5 {
    &:nth-child(#{$i + 1}) {
      animation-delay: #{$i * 50}ms;
    }
  }
}
</style>

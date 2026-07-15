# 前端编码规范

## 📋 目录

- [1. 命名规范](#1-命名规范)
- [2. Vue 组件规范](#2-vue-组件规范)
- [3. TypeScript 规范](#3-typescript-规范)
- [4. 样式规范](#4-样式规范)
- [5. 目录结构规范](#5-目录结构规范)
- [6. API 调用规范](#6-api-调用规范)
- [7. 状态管理规范](#7-状态管理规范)
- [8. 注释规范](#8-注释规范)
- [9. 最佳实践](#9-最佳实践)
- [10. 代码审查清单](#10-代码审查清单)

---

## 1. 命名规范

### 1.1 文件命名

#### 组件文件
- **规则**: PascalCase（大驼峰）
- **示例**: 
  - ✅ `UserProfile.vue`
  - ✅ `TaskList.vue`
  - ✅ `DataTable.vue`
  - ❌ `userProfile.vue`
  - ❌ `task-list.vue`

#### 工具/工具类文件
- **规则**: camelCase（小驼峰）
- **示例**: 
  - ✅ `formatDate.ts`
  - ✅ `validateForm.ts`
  - ✅ `httpClient.ts`
  - ❌ `FormatDate.ts`
  - ❌ `validate-form.ts`

#### 类型定义文件
- **规则**: camelCase + `.d.ts` 或 `types.ts`
- **示例**: 
  - ✅ `user.d.ts`
  - ✅ `types.ts`
  - ✅ `interfaces.ts`

#### 常量文件
- **规则**: camelCase 或 UPPER_SNAKE_CASE
- **示例**: 
  - ✅ `constants.ts`
  - ✅ `CONFIG.ts`

### 1.2 变量命名

#### 普通变量
```typescript
// ✅ 好的命名
const userName = 'John'
const isLoading = false
const hasPermission = true
const totalCount = 100

// ❌ 避免的命名
const a = 'John'
const flag = false
const temp = 100
const data = {}
```

#### 常量
```typescript
// ✅ 使用 UPPER_SNAKE_CASE
const API_BASE_URL = 'https://api.example.com'
const MAX_RETRY_COUNT = 3
const DEFAULT_PAGE_SIZE = 20

// ❌ 避免
const apiBaseUrl = 'https://api.example.com'
const maxRetryCount = 3
```

#### 布尔值
```typescript
// ✅ 使用 is/has/can/should 等前缀
const isVisible = true
const hasPermission = false
const canEdit = true
const shouldUpdate = false

// ❌ 避免
const visible = true
const permission = false
```

#### 函数/方法
```typescript
// ✅ 使用动词开头
const getUserInfo = () => {}
const validateForm = () => {}
const handleClick = () => {}
const fetchData = () => {}

// ❌ 避免
const userInfo = () => {}
const formValidation = () => {}
const click = () => {}
```

### 1.3 类型/接口命名

```typescript
// ✅ 使用 PascalCase
interface UserInfo {
  id: number
  name: string
}

type LoginParams = {
  username: string
  password: string
}

// ❌ 避免使用 I 前缀（TypeScript 不推荐）
interface IUserInfo {}  // ❌
```

---

## 2. Vue 组件规范

### 2.1 组件结构顺序

```vue
<template>
  <!-- 1. 模板内容 -->
</template>

<script setup lang="ts">
// 2. 导入
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'

// 3. Props 定义
const props = defineProps<{
  title: string
  count?: number
}>()

// 4. Emits 定义
const emit = defineEmits<{
  change: [value: string]
  update: [id: number]
}>()

// 5. Reactive 状态
const isLoading = ref(false)
const userList = ref<User[]>([])

// 6. Computed 属性
const displayTitle = computed(() => props.title.toUpperCase())

// 7. Methods
const handleClick = () => {
  emit('change', 'new value')
}

// 8. Lifecycle Hooks
onMounted(() => {
  // 初始化逻辑
})
</script>

<style lang="scss" scoped>
/* 3. 样式 */
</style>
```

### 2.2 Props 定义规范

```typescript
// ✅ 使用 TypeScript 类型定义
const props = defineProps<{
  // 必需的 prop
  id: number
  title: string
  
  // 可选的 prop
  subtitle?: string
  
  // 带默认值的 prop
  count?: number
  
  // 复杂类型
  user?: UserInfo
  list?: Array<Item>
}>()

// ✅ 使用 withDefaults 设置默认值
const props = withDefaults(
  defineProps<{
    title: string
    count?: number
    disabled?: boolean
  }>(),
  {
    count: 0,
    disabled: false,
  }
)

// ❌ 避免使用运行时声明（不推荐）
const props = defineProps({
  title: String,
  count: Number,
})
```

### 2.3 Emits 定义规范

```typescript
// ✅ 使用 TypeScript 类型定义
const emit = defineEmits<{
  // 单个参数
  change: [value: string]
  
  // 多个参数
  update: [id: number, data: UserInfo]
  
  // 无参数
  close: []
  
  // 对象参数
  submit: [payload: { name: string; age: number }]
}>()

// 使用
emit('change', 'new value')
emit('update', 123, userInfo)
emit('close')
emit('submit', { name: 'John', age: 30 })
```

### 2.4 组件命名规范

```vue
<!-- ✅ 多单词组件名 -->
<template>
  <div class="user-profile">
    <user-avatar />
    <user-info />
  </div>
</template>

<!-- ❌ 避免单个单词 -->
<template>
  <div class="profile">
    <avatar />  <!-- 太通用 -->
    <info />    <!-- 太通用 -->
  </div>
</template>
```

### 2.5 组件注册规范

```typescript
// ✅ 使用自动导入（推荐）
// vite.config.ts 配置 unplugin-vue-components
import Components from 'unplugin-vue-components/vite'

export default defineConfig({
  plugins: [
    Components({
      // 自动导入组件
    }),
  ],
})

// ✅ 手动导入时使用 PascalCase
import UserProfile from '@/components/UserProfile.vue'
import TaskList from '@/components/TaskList.vue'
```

---

## 3. TypeScript 规范

### 3.1 类型定义

```typescript
// ✅ 定义清晰的接口
interface UserInfo {
  id: number
  name: string
  email: string
  avatar?: string
  createTime: string
}

interface LoginParams {
  username: string
  password: string
  remember?: boolean
}

interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
}

// ✅ 使用 type 定义联合类型
type Status = 'pending' | 'success' | 'error'
type Theme = 'light' | 'dark'

// ✅ 使用泛型
function getData<T>(url: string): Promise<ApiResponse<T>> {
  return http.get(url)
}
```

### 3.2 类型导入导出

```typescript
// types/user.ts
export interface UserInfo {
  id: number
  name: string
}

export type UserRole = 'admin' | 'user' | 'guest'

// 使用
import type { UserInfo, UserRole } from '@/types/user'
```

### 3.3 避免 any

```typescript
// ❌ 避免使用 any
const data: any = {}
function processData(input: any): any {}

// ✅ 使用具体类型
const data: UserInfo = {}
function processData(input: LoginParams): UserInfo {}

// ✅ 实在不确定时使用 unknown
function processData(input: unknown) {
  if (typeof input === 'string') {
    // 类型收窄后使用
  }
}
```

### 3.4 可选链和空值合并

```typescript
// ✅ 使用可选链
const userName = user?.profile?.name
const firstItem = list?.[0]

// ✅ 使用空值合并
const displayName = userName ?? 'Guest'
const pageSize = params.pageSize ?? 20

// ❌ 避免
const userName = user && user.profile && user.profile.name
const displayName = userName || 'Guest'  // 空字符串会被替换
```

---

## 4. 样式规范

### 4.1 样式组织

```vue
<style lang="scss" scoped>
// 1. 变量导入
@use '@/assets/styles/variables.scss' as *;

// 2. 组件根样式
.user-profile {
  padding: $spacing-md;
  background: $bg-color;
  
  // 3. 元素样式（BEM）
  &__header {
    display: flex;
    align-items: center;
    margin-bottom: $spacing-lg;
  }
  
  &__title {
    font-size: $font-size-xl;
    font-weight: $font-weight-bold;
    color: $text-color-primary;
  }
  
  // 4. 修饰符（BEM）
  &--compact {
    padding: $spacing-sm;
  }
  
  // 5. 状态
  &.is-loading {
    opacity: 0.6;
    pointer-events: none;
  }
}
</style>
```

### 4.2 BEM 命名规范

```scss
// Block（块）
.card {}

// Element（元素）
.card__header {}
.card__body {}
.card__footer {}

// Modifier（修饰符）
.card--primary {}
.card--large {}

// 完整示例
.card {
  &__header {
    &--bordered {
      border-bottom: 1px solid #eee;
    }
  }
  
  &--primary {
    background: blue;
  }
}
```

### 4.3 样式最佳实践

```scss
// ✅ 使用变量
.button {
  padding: $spacing-md;
  color: $primary-color;
}

// ❌ 硬编码值
.button {
  padding: 12px;
  color: #005FB8;
}

// ✅ 使用嵌套（控制层级）
.nav {
  &__item {
    &:hover {
      color: $primary-color;
    }
  }
}

// ❌ 过度嵌套
.nav {
  .item {
    .link {
      .icon {
        .svg {}  // 太深了
      }
    }
  }
}
```

---

## 5. 目录结构规范

### 5.1 PC 端（admin-web）

```
src/
├── api/                    # API 接口
│   ├── user.ts
│   ├── business.ts
│   └── index.ts
├── assets/                 # 静态资源
│   ├── images/
│   └── styles/
├── components/             # 公共组件
│   ├── Button/
│   │   ├── index.vue
│   │   └── Button.test.ts
│   └── Table/
├── layouts/                # 布局组件
│   ├── default.vue
│   └── blank.vue
├── router/                 # 路由配置
│   ├── index.ts
│   └── routes.ts
├── store/                  # 状态管理
│   ├── index.ts
│   └── modules/
│       ├── user.ts
│       └── app.ts
├── types/                  # 类型定义
│   ├── global.d.ts
│   ├── user.d.ts
│   └── index.ts
├── utils/                  # 工具函数
│   ├── request.ts
│   ├── format.ts
│   └── validate.ts
├── views/                  # 页面组件
│   ├── dashboard/
│   │   ├── index.vue
│   │   └── components/
│   ├── user/
│   └── system/
├── App.vue
└── main.ts
```

### 5.2 移动端（business-mobile）

```
src/
├── api/
├── assets/
│   └── styles/
│       ├── variables.scss    # 设计系统变量
│       ├── vant-theme.scss   # Vant 主题定制
│       └── global.scss       # 全局样式
├── components/
├── router/
├── store/
├── types/
├── utils/
├── views/
├── App.vue
└── main.ts
```

---

## 6. API 调用规范

### 6.1 API 文件组织

```typescript
// api/user.ts
import { http } from '@/utils/request'
import type { UserInfo, LoginParams, LoginResult } from '@/types/user'

export const userApi = {
  /**
   * 用户登录
   */
  login(data: LoginParams) {
    return http.post<LoginResult>('/api/auth/login', data)
  },
  
  /**
   * 获取用户信息
   */
  getUserInfo(id: number) {
    return http.get<UserInfo>(`/api/user/${id}`)
  },
  
  /**
   * 更新用户信息
   */
  updateUser(id: number, data: Partial<UserInfo>) {
    return http.put<UserInfo>(`/api/user/${id}`, data)
  },
  
  /**
   * 删除用户
   */
  deleteUser(id: number) {
    return http.delete(`/api/user/${id}`)
  },
}
```

### 6.2 在组件中使用

```vue
<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { userApi } from '@/api/user'
import type { UserInfo } from '@/types/user'

const userInfo = ref<UserInfo | null>(null)
const isLoading = ref(false)
const error = ref('')

// ✅ 使用 async/await
const fetchUserInfo = async (id: number) => {
  try {
    isLoading.value = true
    error.value = ''
    
    const response = await userApi.getUserInfo(id)
    userInfo.value = response.data
  } catch (err) {
    error.value = err instanceof Error ? err.message : 'Unknown error'
    console.error('Failed to fetch user info:', err)
  } finally {
    isLoading.value = false
  }
}

onMounted(() => {
  fetchUserInfo(1)
})
</script>
```

---

## 7. 状态管理规范

### 7.1 Pinia Store 定义

```typescript
// store/modules/user.ts
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { userApi } from '@/api/user'
import type { UserInfo } from '@/types/user'

export const useUserStore = defineStore('user', () => {
  // State
  const userInfo = ref<UserInfo | null>(null)
  const token = ref<string>('')
  
  // Getters
  const isLoggedIn = computed(() => !!token.value)
  const userName = computed(() => userInfo.value?.name ?? 'Guest')
  
  // Actions
  const setToken = (newToken: string) => {
    token.value = newToken
    localStorage.setItem('token', newToken)
  }
  
  const setUserInfo = (info: UserInfo) => {
    userInfo.value = info
  }
  
  const login = async (username: string, password: string) => {
    const response = await userApi.login({ username, password })
    setToken(response.data.token)
    setUserInfo(response.data.userInfo)
  }
  
  const logout = () => {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
  }
  
  return {
    // State
    userInfo,
    token,
    
    // Getters
    isLoggedIn,
    userName,
    
    // Actions
    setToken,
    setUserInfo,
    login,
    logout,
  }
})
```

### 7.2 在组件中使用 Store

```vue
<script setup lang="ts">
import { useUserStore } from '@/store/modules/user'

const userStore = useUserStore()

// ✅ 使用 store 的状态和方法
const handleLogin = async () => {
  await userStore.login('admin', 'password')
  console.log('User:', userStore.userName)
}

// ✅ 使用 storeToRefs 保持响应性
import { storeToRefs } from 'pinia'
const { userInfo, isLoggedIn } = storeToRefs(userStore)
</script>
```

---

## 8. 注释规范

### 8.1 文件注释

```typescript
/**
 * 用户管理相关 API
 * @module api/user
 * @author 开发者姓名
 * @date 2025-10-15
 */
```

### 8.2 函数注释

```typescript
/**
 * 格式化日期
 * @param date - 日期对象或时间戳
 * @param format - 格式化模板，默认 'YYYY-MM-DD'
 * @returns 格式化后的日期字符串
 * @example
 * formatDate(new Date()) // '2025-10-15'
 * formatDate(Date.now(), 'YYYY-MM-DD HH:mm:ss')
 */
export function formatDate(
  date: Date | number,
  format = 'YYYY-MM-DD'
): string {
  // 实现
}
```

### 8.3 复杂逻辑注释

```typescript
// ✅ 解释为什么这样做
// 使用防抖避免频繁调用 API
const debouncedSearch = debounce(search, 300)

// ✅ 解释业务逻辑
// 根据业务规则：管理员可以看到所有数据，普通用户只能看到自己的数据
const visibleData = computed(() => {
  return isAdmin.value ? allData.value : userData.value
})

// ❌ 避免无意义的注释
// 设置 loading 为 true
isLoading.value = true  // 这个注释没有提供额外信息
```

---

## 9. 最佳实践

### 9.1 组件设计原则

```vue
<!-- ✅ 单一职责：每个组件只做一件事 -->
<template>
  <div class="user-card">
    <UserAvatar :src="user.avatar" />
    <UserInfo :user="user" />
  </div>
</template>

<!-- ❌ 避免：一个组件做太多事情 -->
<template>
  <div class="dashboard">
    <!-- 包含了用户信息、统计数据、图表、列表等太多内容 -->
  </div>
</template>
```

### 9.2 Props 向下，Events 向上

```vue
<!-- 父组件 -->
<template>
  <UserForm 
    :user="userData" 
    @submit="handleSubmit"
    @cancel="handleCancel"
  />
</template>

<!-- 子组件 -->
<script setup lang="ts">
const props = defineProps<{ user: UserInfo }>()
const emit = defineEmits<{
  submit: [data: UserInfo]
  cancel: []
}>()

const handleSave = () => {
  // ✅ 通过 emit 传递数据给父组件
  emit('submit', formData.value)
}
</script>
```

### 9.3 使用 Composables 复用逻辑

```typescript
// composables/useForm.ts
import { ref, computed } from 'vue'

export function useForm<T extends Record<string, any>>(
  initialValues: T
) {
  const formData = ref<T>(initialValues)
  const errors = ref<Partial<Record<keyof T, string>>>({})
  
  const isValid = computed(() => {
    return Object.keys(errors.value).length === 0
  })
  
  const validate = () => {
    // 验证逻辑
  }
  
  const reset = () => {
    formData.value = { ...initialValues }
    errors.value = {}
  }
  
  return {
    formData,
    errors,
    isValid,
    validate,
    reset,
  }
}

// 在组件中使用
const { formData, errors, isValid, validate } = useForm({
  username: '',
  email: '',
})
```

### 9.4 性能优化

```vue
<script setup lang="ts">
import { ref, computed, watchEffect } from 'vue'

// ✅ 使用 computed 缓存计算结果
const filteredList = computed(() => {
  return list.value.filter(item => item.status === 'active')
})

// ❌ 避免在模板中直接计算
// <div v-for="item in list.filter(i => i.status === 'active')">

// ✅ 使用 v-show 而不是 v-if（频繁切换时）
const isVisible = ref(false)

// ✅ 使用 key 优化列表渲染
// <div v-for="item in list" :key="item.id">

// ✅ 大列表使用虚拟滚动
import { useVirtualList } from '@vueuse/core'
const { list: virtualList, containerProps, wrapperProps } = 
  useVirtualList(largeList, { itemHeight: 50 })
</script>
```

### 9.5 错误处理

```typescript
// ✅ 统一错误处理
const fetchData = async () => {
  try {
    const response = await api.getData()
    data.value = response.data
  } catch (error) {
    if (error instanceof ApiError) {
      // 处理 API 错误
      showMessage(error.message, 'error')
    } else {
      // 处理其他错误
      console.error('Unexpected error:', error)
      showMessage('系统错误，请稍后重试', 'error')
    }
  }
}

// ✅ 使用错误边界（Vue 3.3+）
import { onErrorCaptured } from 'vue'

onErrorCaptured((err, instance, info) => {
  console.error('Component error:', err, info)
  return false  // 阻止错误继续传播
})
```

---

## 10. 代码审查清单

### 10.1 基础检查
- [ ] 代码格式化（Prettier）
- [ ] 无 ESLint 错误
- [ ] 无 TypeScript 类型错误
- [ ] 无 console.log（生产环境）
- [ ] 无硬编码的 URL、密钥等敏感信息

### 10.2 组件检查
- [ ] 组件命名符合规范（PascalCase）
- [ ] Props 有明确的类型定义
- [ ] Emits 有明确的类型定义
- [ ] 组件职责单一
- [ ] 可复用的逻辑提取为 Composables

### 10.3 性能检查
- [ ] 大列表使用虚拟滚动
- [ ] 使用 computed 缓存计算结果
- [ ] 图片使用懒加载
- [ ] 避免不必要的响应式数据

### 10.4 可访问性检查
- [ ] 图片有 alt 属性
- [ ] 表单有 label
- [ ] 按钮有明确的文本或 aria-label
- [ ] 键盘可访问

### 10.5 安全检查
- [ ] 用户输入有验证
- [ ] 避免 XSS 攻击（使用 v-text 而不是 v-html）
- [ ] 敏感数据不在客户端存储
- [ ] API 请求有认证

---

## 📚 参考资源

- [Vue 3 官方文档](https://cn.vuejs.org/)
- [TypeScript 官方文档](https://www.typescriptlang.org/)
- [Vue 风格指南](https://cn.vuejs.org/style-guide/)
- [Vant 文档](https://vant-ui.github.io/vant/)
- [Element Plus 文档](https://element-plus.org/)
- [Pinia 文档](https://pinia.vuejs.org/)

---

**文档版本**: v1.0  
**更新时间**: 2025-10-15  
**适用项目**: business-integration（所有前端应用）


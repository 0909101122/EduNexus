import { createRouter, createWebHistory, RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/store'
import { showToast } from 'vant'

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    redirect: '/home'
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', requiresAuth: false }
  },
  {
    path: '/home',
    name: 'Home',
    component: () => import('@/views/home/index.vue'),
    meta: { title: '首页', requiresAuth: true, showTabBar: true }
  },
  {
    path: '/todo',
    name: 'Todo',
    component: () => import('@/views/todo/index.vue'),
    meta: { title: '待办', requiresAuth: true, showTabBar: true }
  },
  {
    path: '/process',
    name: 'Process',
    component: () => import('@/views/process/index.vue'),
    meta: { title: '处理', requiresAuth: true, showTabBar: true }
  },
  {
    path: '/user',
    name: 'User',
    component: () => import('@/views/user/index.vue'),
    meta: { title: '我的', requiresAuth: true, showTabBar: true }
  },
  {
    path: '/business/detail/:id',
    name: 'BusinessDetail',
    component: () => import('@/views/business/detail.vue'),
    meta: { title: '业务详情', requiresAuth: true }
  },
  {
    path: '/business/handle/:id',
    name: 'BusinessHandle',
    component: () => import('@/views/business/handle.vue'),
    meta: { title: '业务处理', requiresAuth: true }
  },
  {
    path: '/user/profile',
    name: 'UserProfile',
    component: () => import('@/views/user/profile.vue'),
    meta: { title: '个人信息', requiresAuth: true }
  },
  {
    path: '/user/settings',
    name: 'UserSettings',
    component: () => import('@/views/user/settings.vue'),
    meta: { title: '设置', requiresAuth: true }
  },
  // 学生端路由
  {
    path: '/student/home',
    name: 'StudentHome',
    component: () => import('@/views/student/home.vue'),
    meta: { title: '学生首页', requiresAuth: true, userType: 'STUDENT' }
  },
  // 家长端路由
  {
    path: '/parent/home',
    name: 'ParentHome',
    component: () => import('@/views/parent/home.vue'),
    meta: { title: '家长首页', requiresAuth: true, userType: 'PARENT' }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/404.vue'),
    meta: { title: '页面不存在' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    } else {
      return { top: 0 }
    }
  }
})

// Navigation guards
router.beforeEach((to, from, next) => {
  const userStore = useUserStore()
  
  // Set page title
  document.title = (to.meta.title as string) || import.meta.env.VITE_APP_TITLE
  
  // Check authentication
  if (to.meta.requiresAuth && !userStore.isLoggedIn) {
    showToast('请先登录')
    next({ name: 'Login', query: { redirect: to.fullPath } })
    return
  }
  
  // Redirect to home if already logged in
  if (to.name === 'Login' && userStore.isLoggedIn) {
    // 根据用户类型跳转到对应首页
    const userType = userStore.userInfo?.userType
    if (userType === 'STUDENT') {
      next({ name: 'StudentHome' })
    } else if (userType === 'PARENT') {
      next({ name: 'ParentHome' })
    } else {
      next({ name: 'Home' })
    }
    return
  }
  
  // Check user type permission
  if (to.meta.userType && userStore.userInfo) {
    const requiredType = to.meta.userType as string
    const currentType = userStore.userInfo.userType
    if (requiredType !== currentType) {
      showToast('没有访问权限')
      // 跳转回对应的首页
      if (currentType === 'STUDENT') {
        next({ name: 'StudentHome' })
      } else if (currentType === 'PARENT') {
        next({ name: 'ParentHome' })
      } else {
        next({ name: 'Home' })
      }
      return
    }
  }
  
  next()
})

export default router


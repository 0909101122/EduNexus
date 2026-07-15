import { createRouter, createWebHistory } from 'vue-router'
import Dashboard from '@/views/Dashboard.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/login' },
    { path: '/login', component: () => import('@/views/Login.vue'), meta: { title: '登录' } },
    { path: '/dashboard', component: Dashboard, meta: { title: '工作台' } },
    // 临时路由：查看老界面
    { path: '/old-home', component: () => import('@/views/home/index.vue'), meta: { title: '老主页' } },
    { path: '/old-student', component: () => import('@/views/student/home.vue'), meta: { title: '老学生端' } },
    { path: '/chapter', component: () => import('@/views/Chapter.vue'), meta: { title: '同步章节' } },
    { path: '/review', component: () => import('@/views/Review.vue'), meta: { title: '复习中心' } },
    { path: '/exams', component: () => import('@/views/Exams.vue'), meta: { title: '全真模拟' } },
    { path: '/exams/result', component: () => import('@/views/ExamResult.vue'), meta: { title: '考试结果' } },
    { path: '/challenge', component: () => import('@/components/Challenge.vue'), meta: { title: '闯关模式' } },
    { path: '/arena', component: () => import('@/views/Arena.vue'), meta: { title: '竞技场' } },
    { path: '/settings', component: () => import('@/views/Settings.vue'), meta: { title: '账号设置' } },
    { path: '/profile', component: () => import('@/views/Profile.vue'), meta: { title: '形象中心' } },
    {
      path: '/quiz/:mode',
      name: 'Quiz',
      component: () => import('@/views/Quiz/index.vue'),
      props: true,
      meta: { title: '答题' }
    }
  ]
})

export default router
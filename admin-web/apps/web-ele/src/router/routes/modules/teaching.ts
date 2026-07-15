import type { RouteRecordRaw } from 'vue-router';

import { $t } from '#/locales';

const routes: RouteRecordRaw[] = [
  {
    path: '/teaching',
    name: 'Teaching',
    meta: {
      icon: 'lucide:calendar-range',
      order: 1200,
      title: $t('page.teaching.title'),
    },
    children: [
      {
        path: 'calendar-term',
        name: 'AcademicTermConfig',
        component: () => import('#/views/teaching/calendar-term/index.vue'),
        meta: {
          icon: 'lucide:calendar-days',
          title: $t('page.teaching.termConfig'),
        },
      },
      {
        path: 'daily-practice',
        name: 'DailyPracticeConfig',
        component: () => import('#/views/teaching/daily-practice/index.vue'),
        meta: {
          icon: 'lucide:target',
          title: $t('page.teaching.dailyPractice'),
        },
      },
      {
        path: 'chapter-schedule',
        name: 'ChapterSchedule',
        component: () => import('#/views/teaching/chapter-schedule/index.vue'),
        meta: {
          icon: 'lucide:calendar-check',
          title: $t('page.teaching.chapterSchedule'),
        },
      },
      {
        path: 'parent-news',
        name: 'ParentNews',
        // 使用相对路径导入，避免别名解析导致的类型声明报错
        component: () => import('../../../views/teaching/parent-news/index.vue'),
        meta: {
          icon: 'lucide:newspaper',
          // 这里直接使用中文标题，避免未配置国际化 key 时显示原始 key 文本
          title: '家长端资讯管理',
        },
      },
    ],
  },
];

export default routes;


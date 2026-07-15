import type { RouteRecordRaw } from 'vue-router';

const routes: RouteRecordRaw[] = [
  {
    path: '/practice',
    name: 'Practice',
    meta: {
      title: '智能练习',
      icon: 'lucide:brain',
      order: 600,
    },
    children: [
      {
        path: 'start',
        name: 'PracticeStart',
        component: () => import('#/views/practice/index.vue'),
        meta: {
          title: '开始练习',
          icon: 'lucide:play',
        },
      },
    ],
  },
];

export default routes;


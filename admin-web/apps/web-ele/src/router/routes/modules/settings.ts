import type { RouteRecordRaw } from 'vue-router';

import { $t } from '#/locales';

const routes: RouteRecordRaw[] = [
  {
    meta: {
      icon: 'lucide:sliders',
      order: 3000,
      title: $t('page.settings.title'),
    },
    name: 'Settings',
    path: '/settings',
    children: [
      {
        component: () => import('#/views/settings/system/index.vue'),
        meta: {
          icon: 'lucide:settings-2',
          title: $t('page.settings.system'),
        },
        name: 'SystemSettings',
        path: 'system',
      },
      {
        component: () => import('#/views/settings/teacher-account/index.vue'),
        meta: {
          icon: 'lucide:user-check',
          title: '内部账户管理',
        },
        name: 'TeacherAccountSettings',
        path: 'teacher-account',
      },
      {
        component: () => import('#/views/settings/teacher-account-stats/index.vue'),
        meta: {
          icon: 'lucide:bar-chart-3',
          title: '教师统计',
        },
        name: 'TeacherAccountStats',
        path: 'teacher-account-stats',
      },
      {
        component: () => import('#/views/settings/ai-provider/index.vue'),
        meta: {
          icon: 'lucide:bot',
          title: $t('page.settings.aiProvider'),
        },
        name: 'AiProviderSettings',
        path: 'ai-provider',
      },
    ],
  },
];

export default routes;


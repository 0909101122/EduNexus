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
          title: '系统配置',
        },
        name: 'SystemSettings',
        path: 'system',
      },
    ],
  },
];

export default routes;

import type { RouteRecordRaw } from 'vue-router';

import { BasicLayout } from '#/layouts';
import { $t } from '#/locales';

const routes: RouteRecordRaw[] = [
  {
    component: BasicLayout,
    meta: {
      icon: 'lucide:network',
      keepAlive: true,
      order: 25,
      title: $t('知识图谱'),
    },
    name: 'KnowledgeGraph',
    path: '/knowledge-graph',
    children: [
      {
        name: 'KnowledgeGraphManagement',
        path: '/knowledge-graph/management',
        component: () => import('#/views/knowledge-graph/index.vue'),
        meta: {
          affixTab: false,
          icon: 'lucide:brain-circuit',
          title: 'AI知识图谱',
        },
      },
      {
        name: 'KnowledgeGraphImportConfirm',
        path: '/knowledge-graph/import-confirm/:recordId',
        component: () => import('#/views/knowledge-graph/import-confirm.vue'),
        meta: {
          affixTab: false,
          hideInMenu: true,
          title: '知识点导入确认',
        },
      },
    ],
  },
];

export default routes;

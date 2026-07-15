import type { RouteRecordRaw } from 'vue-router';
import { $t } from '#/locales';

const routes: RouteRecordRaw[] = [
  {
    path: '/question-bank',
    name: 'QuestionBank',
    meta: {
      title: $t('page.questionBank.title'), // '题库管理'
      icon: 'lucide:book-open',
      order: 500,
    },
    children: [
      {
        path: 'list',
        name: 'QuestionBankList',
        component: () => import('#/views/question-bank/index.vue'),
        meta: {
          title: $t('page.questionBank.list'), // '题目列表'
          icon: 'lucide:list',
        },
      },
      {
        path: 'generate',
        name: 'QuestionGenerate',
        component: () => import('#/views/question-generate/index.vue'),
        meta: {
          title: 'AI 智能出题',
          icon: 'lucide:wand-2',
        },
      },
      {
        path: 'import',
        name: 'QuestionBankImport',
        component: () => import('#/views/question-import/index.vue'),
        meta: {
          title: $t('page.questionBank.import'), // '题库录入'
          icon: 'lucide:upload',
        },
      },
      {
        path: 'import-confirm/:recordId',
        name: 'ImportConfirm',
        component: () => import('#/views/question-bank/import-confirm.vue'),
        meta: {
          title: '导入确认',
          hideInMenu: true, // 不在菜单中显示
        },
      },
      {
        path: 'knowledge-point',
        name: 'KnowledgePointList',
        component: () => import('#/views/knowledge-point/index.vue'),
        meta: {
          title: $t('page.questionBank.knowledgePoint'), // '知识点列表'
          icon: 'lucide:book-marked',
        },
      },
      {
        path: 'knowledge-point/relationship-analyze',
        name: 'KnowledgePointRelationshipAnalyze',
        component: () => import('#/views/knowledge-point/relationship-analyze/index.vue'),
        meta: {
          title: '知识点AI自动链接',
          icon: 'lucide:link',
        },
      },
      {
        path: 'chapter',
        name: 'ChapterList',
        component: () => import('#/views/chapter/index.vue'),
        meta: {
          title: '章节目录',
          icon: 'lucide:folder-tree',
        },
      },
      {
        path: 'statistics',
        name: 'QuestionBankStatistics',
        component: () => import('#/views/statistics/index.vue'),
        meta: {
          title: $t('page.questionBank.statistics'), // '统计分析'
          icon: 'lucide:bar-chart-3',
        },
      },
    ],
  },
];

export default routes;


import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    redirect: '/dashboard'
  },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: () => import('@/views/dashboard/index.vue'),
    meta: {
      title: 'layout.dashboard'
    }
  },
  {
    path: '/bills',
    name: 'BillManagement',
    component: () => import('@/views/bill/index.vue'),
    meta: {
      title: 'layout.bills'
    }
  },
  {
    path: '/trash',
    name: 'Trash',
    component: () => import('@/views/trash/index.vue'),
    meta: {
      title: 'layout.trash'
    }
  },
  {
    path: '/categories',
    name: 'CategoryManagement',
    component: () => import('@/views/category/index.vue'),
    meta: {
      title: 'layout.categories'
    }
  },
  {
    path: '/rules',
    name: 'RuleManagement',
    component: () => import('@/views/rule/index.vue'),
    meta: {
      title: 'layout.rules'
    }
  },
  {
    path: '/scheduled',
    name: 'ScheduledBillManagement',
    component: () => import('@/views/scheduled/index.vue'),
    meta: {
      title: 'layout.scheduled'
    }
  },
  {
    path: '/about',
    name: 'About',
    component: () => import('@/views/about/index.vue'),
    meta: {
      title: 'layout.about'
    }
  }
]

// 未知路径兜底回仪表板（如旧书签 /yearly-summary）
routes.push({
  path: '/:pathMatch(.*)*',
  redirect: '/dashboard'
})

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router
import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/LoginView.vue'),
      meta: { requiresAuth: false }
    },
    {
      path: '/',
      component: () => import('@/layouts/MainLayout.vue'),
      meta: { requiresAuth: true },
      children: [
        {
          path: '',
          redirect: '/dnd'
        },
        {
          path: 'dnd',
          name: 'Dnd',
          component: () => import('@/views/DndView.vue'),
          meta: { requiresAuth: true, title: 'DND 跑团' }
        },
        {
          path: 'dnd/adventure/:sessionId',
          name: 'DndAdventure',
          component: () => import('@/views/DndAdventureView.vue'),
          meta: { requiresAuth: true, title: 'DND 冒险', isFullScreen: true }
        },
        {
          path: 'dnd/characters',
          name: 'DndCharacters',
          component: () => import('@/views/DndCharactersView.vue'),
          meta: { requiresAuth: true, title: '角色管理' }
        },
        {
          path: 'dnd/test-plan',
          name: 'DndTestPlan',
          component: () => import('@/views/DndTestPlanView.vue'),
          meta: { requiresAuth: true, title: 'DND 测试计划' }
        },
        {
          path: 'dnd/data-manage',
          name: 'DndDataManage',
          component: () => import('@/views/DndDataManageView.vue'),
          meta: { requiresAuth: true, title: 'DND 数据管理' }
        },
        {
          path: 'dashboard',
          name: 'Dashboard',
          component: () => import('@/views/DashboardView.vue'),
          meta: { requiresAuth: true, title: '系统概览' }
        },
        {
          path: 'processes',
          name: 'Processes',
          component: () => import('@/views/ProcessView.vue'),
          meta: { requiresAuth: true, title: '进程管理' }
        },
        {
          path: 'terminal',
          name: 'Terminal',
          component: () => import('@/views/TerminalView.vue'),
          meta: { requiresAuth: true, title: '远程终端' }
        },
        {
          path: 'mysql',
          name: 'MySql',
          component: () => import('@/views/MySqlView.vue'),
          meta: { requiresAuth: true, title: 'MySQL数据库主机' }
        },
        {
          path: 'logs',
          name: 'Logs',
          component: () => import('@/views/LogView.vue'),
          meta: { requiresAuth: true, title: '系统日志' }
        },
        {
          path: 'music',
          name: 'Music',
          component: () => import('@/views/MusicView.vue'),
          meta: { requiresAuth: true, title: '音乐播放器' }
        },
        {
          path: 'devlog',
          name: 'DevLog',
          component: () => import('@/views/DevLogView.vue'),
          meta: { requiresAuth: true, title: '开发日志' }
        },
        {
          path: 'textmenu',
          name: 'TextMenu',
          component: () => import('@/views/TextMenuView.vue'),
          meta: { requiresAuth: true, title: '文本菜单' }
        },
        {
          path: 'design-sample',
          name: 'DesignSample',
          component: () => import('@/views/DesignSampleView.vue'),
          meta: { requiresAuth: true, title: 'UI 设计样本' }
        },
        // {
        //   path: 'emotional/characters',
        //   name: 'EmotionalCharacters',
        //   component: () => import('@/views/EmotionalCharactersView.vue'),
        //   meta: { requiresAuth: true, title: '情感角色库' }
        // },
        // {
        //   path: 'emotional/chat/:characterId',
        //   name: 'EmotionalChat',
        //   component: () => import('@/views/EmotionalChatView.vue'),
        //   meta: { requiresAuth: true, title: '情感对话', isFullScreen: true }
        // }
      ]
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/'
    }
  ]
})

// 路由守卫 - 检查登录状态
router.beforeEach(async (to, from, next) => {
  const authStore = useAuthStore()

  if (to.meta.requiresAuth === false) {
    if (authStore.isLoggedIn) {
      next('/')
    } else {
      next()
    }
    return
  }

  // 需要认证的路由
  if (!authStore.isLoggedIn) {
    const verified = await authStore.tryAutoLogin()
    if (!verified) {
      next('/login')
      return
    }
  }

  next()
})

export default router

import { createRouter, createWebHashHistory } from 'vue-router'
import { ElMessage } from 'element-plus'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { public: true }
  },
  {
    path: '/',
    component: () => import('@/layout/MainLayout.vue'),
    redirect: '/home',
    children: [
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/Home.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'question-bank',
        name: 'QuestionBank',
        component: () => import('@/views/QuestionBank.vue'),
        meta: { title: '题库管理', role: 1 }
      },
      {
        path: 'students',
        name: 'StudentManage',
        component: () => import('@/views/StudentManage.vue'),
        meta: { title: '学生管理', role: 1 }
      },
      {
        path: 'class-report',
        name: 'ClassReport',
        component: () => import('@/views/ClassReport.vue'),
        meta: { title: '班级统计', role: 1 }
      },
      {
        path: 'interview',
        name: 'Interview',
        component: () => import('@/views/Interview.vue'),
        meta: { title: '开始面试', role: 2 }
      },
      {
        path: 'history',
        name: 'History',
        component: () => import('@/views/History.vue'),
        meta: { title: '我的记录', role: 2 }
      },
      {
        path: 'report/:sessionId',
        name: 'Report',
        component: () => import('@/views/Report.vue'),
        meta: { title: '评测报告' }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/home' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

// 全局路由守卫：登录校验 + 角色校验
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  const role = Number(localStorage.getItem('role'))

  if (to.meta.public) {
    next()
    return
  }
  if (!token) {
    ElMessage.warning('请先登录')
    next('/login')
    return
  }
  if (to.meta.role && to.meta.role !== role) {
    ElMessage.error('无权限访问该页面')
    next('/home')
    return
  }
  next()
})

export default router
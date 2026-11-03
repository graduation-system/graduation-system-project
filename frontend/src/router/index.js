import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  { path: '/login', component: () => import('@/views/Login.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    redirect: () => {
      const userStore = useUserStore()
      return userStore.userType === 'STUDENT' ? '/student-dashboard' : '/dashboard'
    },
    children: [
      { path: 'dashboard', component: () => import('@/views/dashboard/Index.vue'), meta: { title: '工作台', roles: ['COLLEGE_ADMIN', 'DEPT_ADMIN', 'TEACHER'] } },
      { path: 'student-dashboard', component: () => import('@/views/dashboard/StudentDashboard.vue'), meta: { title: '工作台', roles: ['STUDENT'] } },
      // 系统管理
      { path: 'system/user', component: () => import('@/views/system/UserManage.vue'), meta: { title: '用户管理', roles: ['COLLEGE_ADMIN'] } },
      { path: 'system/org', component: () => import('@/views/system/OrgManage.vue'), meta: { title: '组织架构', roles: ['COLLEGE_ADMIN'] } },
      { path: 'system/timenode', component: () => import('@/views/system/TimeNodeManage.vue'), meta: { title: '时间节点', roles: ['COLLEGE_ADMIN'] } },
      { path: 'system/operation-log', component: () => import('@/views/system/OperationLog.vue'), meta: { title: '操作日志', roles: ['COLLEGE_ADMIN'] } },
      // 资质申报
      { path: 'qualification/submit', component: () => import('@/views/qualification/QualificationSubmit.vue'), meta: { title: '导师资格申报', roles: ['TEACHER'] } },
      { path: 'qualification/my', component: () => import('@/views/qualification/MyQualification.vue'), meta: { title: '我的导师资格申报', roles: ['TEACHER'] } },
      { path: 'qualification/review', component: () => import('@/views/qualification/QualificationReview.vue'), meta: { title: '导师资格审查', roles: ['DEPT_ADMIN', 'COLLEGE_ADMIN'] } },
      { path: 'qualification/double-review', component: () => import('@/views/DoubleInnovationReview.vue'), meta: { title: '双创立项审核', roles: ['COLLEGE_ADMIN'] } },
      // 课题申报
      { path: 'topic/submit', component: () => import('@/views/topic/TopicSubmit.vue'), meta: { title: '提交课题', roles: ['TEACHER'] } },
      { path: 'topic/my', component: () => import('@/views/topic/MyTopic.vue'), meta: { title: '我的课题', roles: ['TEACHER'] } },
      { path: 'topic/review', component: () => import('@/views/topic/TopicReview.vue'), meta: { title: '课题审核', roles: ['DEPT_ADMIN', 'COLLEGE_ADMIN'] } },
      // 学生选题
      { path: 'selection/my', component: () => import('@/views/selection/StudentSelection.vue'), meta: { title: '我的结果', roles: ['STUDENT'] } },
      { path: 'selection/available', component: () => import('@/views/selection/TopicList.vue'), meta: { title: '可选课题', roles: ['STUDENT'] } },
      { path: 'selection/public', component: () => import('@/views/selection/PublicView.vue'), meta: { title: '公示查看', roles: ['STUDENT'] } },
      { path: 'selection/apply-double', component: () => import('@/views/DoubleInnovationApply.vue'), meta: { title: '申请双创立项', roles: ['STUDENT'] } },
      { path: 'selection/double-history', component: () => import('@/views/DoubleInnovationHistory.vue'), meta: { title: '申请历史', roles: ['STUDENT'] } },
      // 教师学生管理
      { path: 'selection/my-students', component: () => import('@/views/selection/MyStudents.vue'), meta: { title: '我的学生', roles: ['TEACHER'] } },
      // 导师分配
      { path: 'assignment/list', component: () => import('@/views/assignment/AssignmentList.vue'), meta: { title: '分配结果', roles: ['DEPT_ADMIN', 'COLLEGE_ADMIN'] } },
      { path: 'assignment/manual', component: () => import('@/views/assignment/ManualAssign.vue'), meta: { title: '手动分配', roles: ['DEPT_ADMIN', 'COLLEGE_ADMIN'] } },
      // 数据导出
      { path: 'export/data', component: () => import('@/views/ExportPage.vue'), meta: { title: '数据导出', roles: ['TEACHER', 'DEPT_ADMIN', 'COLLEGE_ADMIN'] } },
      // 个人中心
      { path: 'profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人中心' } },
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  if (to.meta.public) return next()
  const token = localStorage.getItem('token')
  if (!token) return next('/login')
  const userStore = useUserStore()
  if (to.meta.roles && to.meta.roles.length > 0) {
    const userTypes = to.meta.roles
    if (!userTypes.includes(userStore.userType)) {
      return next(userStore.userType === 'STUDENT' ? '/student-dashboard' : '/dashboard')
    }
  }
  next()
})

export default router

<template>
  <el-container class="layout-container">
    <!-- 侧边栏 -->
    <el-aside :width="isCollapse ? '64px' : '220px'" class="layout-aside">
      <div class="logo">
        <el-icon :size="28"><Reading /></el-icon>
        <span v-show="!isCollapse" class="logo-title">毕设管理系统</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409eff"
        :unique-opened="true"
        router
      >
        <template v-for="item in menuList" :key="item.path">
          <el-menu-item v-if="!item.children" :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <template #title>{{ item.title }}</template>
          </el-menu-item>
          <el-sub-menu v-else :index="item.path">
            <template #title>
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.title }}</span>
            </template>
            <el-menu-item
              v-for="child in item.children"
              :key="child.path"
              :index="child.path"
            >
              <el-icon><component :is="child.icon" /></el-icon>
              <template #title>{{ child.title }}</template>
            </el-menu-item>
          </el-sub-menu>
        </template>
      </el-menu>
    </el-aside>

    <el-container>
      <!-- 顶栏 -->
      <el-header class="layout-header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="isCollapse = !isCollapse">
            <Fold v-if="!isCollapse" />
            <Expand v-else />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item>{{ currentTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="32" :icon="UserFilled" />
              <span class="user-name">{{ userStore.realName }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>
                  当前身份：{{ roleLabel(userStore.userType) }}
                </el-dropdown-item>
                <template v-if="userStore.roleList.length > 1">
                  <el-dropdown-item divided disabled>切换身份</el-dropdown-item>
                  <el-dropdown-item
                    v-for="role in userStore.roleList"
                    :key="role"
                    :command="`switch-role:${role}`"
                    :disabled="role === userStore.userType"
                  >
                    {{ roleLabel(role) }}{{ role === userStore.userType ? '（当前）' : '' }}
                  </el-dropdown-item>
                </template>
                <el-dropdown-item divided command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 内容区 -->
      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getCasLogoutUrl } from '@/api/auth'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Reading, HomeFilled, Setting, UserFilled, User, DocumentChecked, Calendar, Document, List, EditPen, Upload, Plus, Files, Select, Search, Download, Fold, Expand, Memo } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const isCollapse = ref(false)

const activeMenu = computed(() => route.path)

const currentTitle = computed(() => route.meta.title || '首页')

// 菜单定义 - 按角色动态显示
const menuList = computed(() => {
  const type = userStore.userType
  const menus = []

  if (type === 'STUDENT') {
    menus.push({ path: '/student-dashboard', title: '工作台', icon: HomeFilled })
  } else {
    menus.push({ path: '/dashboard', title: '工作台', icon: HomeFilled })
  }

  if (type === 'COLLEGE_ADMIN') {
    menus.push(
      { path: '/system/user', title: '用户管理', icon: User },
      { path: '/system/org', title: '组织架构', icon: Setting },
      { path: '/system/timenode', title: '时间节点', icon: Calendar },
      { path: '/system/operation-log', title: '操作日志', icon: Memo },
      { path: '/qualification/review', title: '导师资格审查', icon: DocumentChecked },
      { path: '/qualification/double-review', title: '双创立项审核', icon: DocumentChecked },
      { path: '/topic/review', title: '课题审核', icon: Document },
      { path: '/assignment/list', title: '分配结果', icon: List },
      { path: '/assignment/manual', title: '手动分配', icon: EditPen },
      { path: '/export/data', title: '数据导出', icon: Download }
    )
  } else if (type === 'DEPT_ADMIN') {
    menus.push(
      { path: '/qualification/review', title: '导师资格审查', icon: DocumentChecked },
      { path: '/topic/review', title: '课题审核', icon: Document },
      { path: '/assignment/list', title: '分配结果', icon: List },
      { path: '/assignment/manual', title: '手动分配', icon: EditPen },
      { path: '/export/data', title: '数据导出', icon: Download }
    )
  } else if (type === 'TEACHER') {
    menus.push(
      { path: '/qualification/submit', title: '导师资格申报', icon: Upload },
      { path: '/qualification/my', title: '我的导师资格申报', icon: Document },
      { path: '/topic/submit', title: '提交课题', icon: Plus },
      { path: '/topic/my', title: '我的课题', icon: Files },
      { path: '/selection/my-students', title: '我的学生', icon: User },
      { path: '/export/data', title: '数据导出', icon: Download }
    )
  } else if (type === 'STUDENT') {
    menus.push(
      { path: '/selection/available', title: '可选课题', icon: Search },
      { path: '/selection/my', title: '我的结果', icon: List },
      { path: '/selection/public', title: '公示查看', icon: DocumentChecked },
      { path: '/selection/apply-double', title: '申请双创立项', icon: Plus },
      { path: '/selection/double-history', title: '申请历史', icon: Document }
    )
  }

  return menus
})

const roleNameMap = {
  COLLEGE_ADMIN: '学院管理员',
  DEPT_ADMIN: '系管理员',
  TEACHER: '教师',
  STUDENT: '学生',
}

function roleLabel(role) {
  return roleNameMap[role] || role
}

function roleHome(role) {
  return role === 'STUDENT' ? '/student-dashboard' : '/dashboard'
}

async function handleCommand(command) {
  if (command.startsWith('switch-role:')) {
    const role = command.substring('switch-role:'.length)
    try {
      await userStore.switchRole(role)
      ElMessage.success(`已切换为${roleLabel(role)}`)
      await router.replace(roleHome(role))
    } catch {
      // 请求拦截器已展示错误信息，保留当前登录态和页面。
    }
    return
  }
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      })
    } catch {
      return // 用户取消
    }
    const hadToken = Boolean(userStore.token)
    userStore.logout()
    let casLogoutUrl = ''
    if (hadToken) {
      try {
        casLogoutUrl = await getCasLogoutUrl()
      } catch {
        // 获取 CAS 注销地址失败，忽略，仍执行本地注销
      }
    }
    if (casLogoutUrl) {
      // 后台请求 CAS 注销接口：该接口会无条件向浏览器下发删除 TGC/SESSION 的 Cookie，
      // 从而清掉 CAS 会话。这里用 fetch(no-cors) 而不是整页跳转，既能真正注销，
      // 又不会把用户停在 CAS 的“注销成功”页上。
      try {
        await Promise.race([
          fetch(casLogoutUrl, { mode: 'no-cors', credentials: 'include', cache: 'no-store' }),
          new Promise(resolve => setTimeout(resolve, 2000)),
        ])
      } catch {
        // CAS 注销请求失败也不影响后续回到登录页
      }
    }
    // 无论是否成功注销 CAS，都回到系统登录页
    window.location.replace('/login')
  }
}
</script>

<style scoped lang="scss">
.layout-container {
  height: 100vh;
}

.layout-aside {
  background-color: #304156;
  transition: width 0.3s;
  overflow: hidden;

  .el-menu {
    border-right: none;
  }
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #fff;
  font-size: 18px;
  font-weight: 600;
  background-color: #263445;

  .logo-title {
    white-space: nowrap;
  }
}

.layout-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 60px;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  padding: 0 20px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.collapse-btn {
  cursor: pointer;
  font-size: 20px;
  color: #606266;

  &:hover {
    color: #409eff;
  }
}

.header-right {
  .user-info {
    display: flex;
    align-items: center;
    gap: 8px;
    cursor: pointer;

    .user-name {
      font-size: 14px;
      color: #606266;
    }
  }
}

.layout-main {
  background-color: #f0f2f5;
  padding: 20px;
}
</style>


const menuList = computed(() => {
  const type = userStore.userType
  // 工作台仅对管理员和教师显示，对学生不显示
  if (type === "COLLEGE_ADMIN" || type === "DEPT_ADMIN" || type === "TEACHER") {
    menus.push({ path: "/dashboard", title: "工作台", icon: HomeFilled })
  }
  const menus = []
  }
  const type = userStore.userType
  const menus = [
  ]

  if (type === 'COLLEGE_ADMIN') {
    menus.push(
      { path: '/system/user', title: '用户管理', icon: User },
      { path: '/system/org', title: '组织架构', icon: Setting },
      { path: '/system/timenode', title: '时间节点', icon: Calendar },
      { path: '/system/operation-log', title: '操作日志', icon: Memo },
      { path: '/qualification/review', title: '资质审核', icon: DocumentChecked },
      { path: '/qualification/double-review', title: '双创立项审核', icon: DocumentChecked },
      { path: '/topic/review', title: '课题审核', icon: Document },
      { path: '/assignment/list', title: '分配结果', icon: List },
      { path: '/assignment/manual', title: '手动分配', icon: EditPen },
      { path: '/export/data', title: '数据导出', icon: Download }
    )
  } else if (type === 'DEPT_ADMIN') {
    menus.push(
      { path: '/qualification/review', title: '资质审核', icon: DocumentChecked },
      { path: '/topic/review', title: '课题审核', icon: Document },
      { path: '/assignment/list', title: '分配结果', icon: List },
      { path: '/assignment/manual', title: '手动分配', icon: EditPen },
      { path: '/export/data', title: '数据导出', icon: Download }
    )
  } else if (type === 'TEACHER') {
    menus.push(
      { path: '/qualification/submit', title: '提交资质', icon: Upload },
      { path: '/qualification/my', title: '我的资质', icon: Document },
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
      { path: '/selection/apply-double', title: '申请双创立项', icon: Plus }
    )
  }

  return menus
})

async function handleCommand(command) {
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
    if (hadToken) {
      try {
        const res = await getCasLogoutUrl()
        // 如果有 CAS 注销 URL，执行单点注销
        if (res) {
          window.location.href = res
          return
        }
      } catch {
        // CAS 注销失败，仍执行本地注销
      }
    }
    router.push('/login')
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

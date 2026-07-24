<template>
  <div class="login-container">
    <div class="login-card">
      <div class="login-header">
        <el-icon :size="40" color="#409eff"><Reading /></el-icon>
        <h2>毕业设计管理系统</h2>
        <p>湖南工业大学 · 计算机与人工智能学院</p>
      </div>

      <!-- CAS 统一登录按钮 -->
      <el-form-item v-if="!hasTicket">
        <el-button type="success" :loading="casLoading" class="login-btn" @click="handleCasLogin">
          统一账号登录
        </el-button>
      </el-form-item>

      <el-divider>
        <span style="font-size: 12px; color: #909399;">或</span>
      </el-divider>

      <!-- 本地登录表单 -->
      <el-form ref="formRef" :model="loginForm" :rules="rules" size="large" @keyup.enter="handleLogin">
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            placeholder="请输入学号/工号"
            :prefix-icon="User"
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="请输入密码"
            :prefix-icon="Lock"
            show-password
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" class="login-btn" @click="handleLogin">
            登 录
          </el-button>
        </el-form-item>
      </el-form>
      <div class="login-tips">
        <el-alert title="默认密码: admin123" type="info" :closable="false" show-icon />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, Reading } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref(null)
const loading = ref(false)
const casLoading = ref(false)
const hasTicket = ref(false)

onMounted(() => {
  // 1. 处理 CAS 重定向回来的 token
  if (route.query.token) {
    hasTicket.value = true
    handleCasToken(route.query.token)
    return
  }

  // 2. 处理 CAS 错误
  const error = route.query.error
  if (error) {
    let errorMsg = 'CAS 登录失败'
    if (error === 'user_not_found') {
      const account = route.query.account
      errorMsg = `该用户未在系统中注册（账号: ${account}），请联系管理员`
    } else if (error === 'user_disabled') {
      errorMsg = '账户已被禁用'
    } else if (error === 'no_ticket') {
      errorMsg = 'CAS 未返回登录票据，请重新登录'
    } else if (error === 'cas_login_failed') {
      errorMsg = '统一账号登录失败，请重试'
    } else if (error === 'cas_validation_failed') {
      errorMsg = '统一账号票据验证失败，请重试'
    } else if (error === 'cas_unavailable') {
      errorMsg = '统一认证服务暂时不可用，请稍后重试'
    } else if (error === 'cas_response_invalid') {
      errorMsg = '统一认证服务返回异常，请联系管理员'
    }
    ElMessage.error(errorMsg)
    router.replace('/login')
    return
  }
})

async function handleCasToken(token) {
  casLoading.value = true
  try {
    // 用 token 换取用户信息
    await userStore.autoLogin(token)
    ElMessage.success('登录成功')
    router.replace('/')
  } catch (e) {
    ElMessage.error('自动登录失败，请重新登录')
  } finally {
    casLoading.value = false
  }
}

const loginForm = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入学号/工号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await userStore.login(loginForm)
    ElMessage.success('登录成功')
    router.push('/')
  } catch (e) {
    // error handled by interceptor
  } finally {
    loading.value = false
  }
}

async function handleCasLogin() {
  casLoading.value = true
  try {
    window.location.href = '/api/auth/cas/login'
  } finally {
    casLoading.value = false
  }
}
</script>

<style scoped lang="scss">
.login-container {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.login-card {
  width: 420px;
  padding: 40px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.2);
}

.login-header {
  text-align: center;
  margin-bottom: 36px;

  h2 {
    margin-top: 16px;
    font-size: 24px;
    font-weight: 600;
    color: #303133;
  }

  p {
    margin-top: 8px;
    font-size: 13px;
    color: #909399;
  }
}

.login-btn {
  width: 100%;
}

.login-tips {
  margin-top: 16px;
}
</style>

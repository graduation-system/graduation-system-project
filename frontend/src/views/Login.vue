<template>
  <div class="login-container">
    <section class="login-visual" :style="{ backgroundImage: `url(${loginBackground})` }">
      <div class="visual-content">
        <span class="visual-kicker">&#x6821;&#x56ED;&#x521B;&#x610F;&#x4E2D;&#x5FC3;</span>
        <h1>&#x8BA9;&#x521B;&#x610F;&#x843D;&#x5730;<br />&#x8BA9;&#x8BBE;&#x8BA1;&#x53D1;&#x751F;</h1>
        <p>&#x6BD5;&#x4E1A;&#x8BBE;&#x8BA1;&#x7BA1;&#x7406;&#x5DE5;&#x4F5C;&#x53F0;</p>
      </div>
      <span class="visual-caption">&#x6E56;&#x5DE5;&#x5927; &#x00B7; &#x8BA1;&#x7B97;&#x673A;&#x4E0E;&#x4EBA;&#x5DE5;&#x667A;&#x80FD;&#x5B66;&#x9662;</span>
    </section>
    <main class="login-panel">
    <div class="login-card">
      <div class="login-header">
        <el-icon :size="40" color="#409eff"><Reading /></el-icon>
        <h2>毕业设计管理系统</h2>
        <p>湖南工业大学 · 计算机与人工智能学院</p>
      </div>

      <!-- CAS 统一登录按钮 -->
      <el-form-item v-if="!hasTicket">
        <el-button type="success" :loading="casLoading" class="login-btn" @click="handleCasLogin">
          学校统一认证登录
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
        <el-alert title="手动创建账号使用创建时设定的密码（无默认密码）；批量导入账号的默认密码见用户管理中的“批量导入”说明" type="info" :closable="false" show-icon />
      </div>
    </div>
    </main>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, Reading } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import loginBackground from '@/assets/login-background.png'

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
      errorMsg = '学校统一认证登录失败，请重试'
    } else if (error === 'cas_validation_failed') {
      errorMsg = '学校统一认证票据验证失败，请重试'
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
  min-height: 100vh;
  background: #eff4f1;
}

.login-visual {
  position: relative;
  display: flex;
  flex: 1 1 56%;
  min-height: 100vh;
  align-items: flex-end;
  padding: 72px clamp(40px, 7vw, 120px);
  background-position: center;
  background-size: cover;
  overflow: hidden;
}

.login-visual::after {
  position: absolute;
  inset: 0;
  background: linear-gradient(140deg, rgba(12, 35, 49, 0.58), rgba(16, 71, 71, 0.24));
  content: '';
}

.visual-content,
.visual-caption {
  position: relative;
  z-index: 1;
}

.visual-content {
  max-width: 560px;
  color: #fff;
}

.visual-kicker,
.eyebrow {
  color: #5e9f32;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.16em;
}

.login-header h2::before {
  content: '\6bd5\4e1a\8bbe\8ba1\7ba1\7406\7cfb\7edf';
}

.visual-kicker {
  color: #d8ff5d;
}

.visual-content h1 {
  margin: 20px 0 16px;
  font-size: clamp(36px, 4.2vw, 64px);
  font-weight: 700;
  line-height: 1.12;
}

.visual-content p {
  margin: 0;
  font-size: 18px;
  color: rgba(255, 255, 255, 0.84);
}

.visual-caption {
  position: absolute;
  right: clamp(40px, 7vw, 120px);
  bottom: 32px;
  color: rgba(255, 255, 255, 0.78);
  font-size: 12px;
}

.login-panel {
  position: relative;
  display: flex;
  flex: 0 1 44%;
  min-width: 480px;
  align-items: center;
  justify-content: center;
  padding: 48px 6vw;
  background:
    linear-gradient(145deg, rgba(218, 255, 69, 0.92) 0%, rgba(232, 255, 136, 0.78) 28%, rgba(224, 245, 232, 0.94) 62%, rgba(207, 226, 239, 0.98) 100%);
  overflow: hidden;
}

.login-panel::before {
  position: absolute;
  top: -110px;
  right: -90px;
  width: 320px;
  height: 230px;
  border: 1px solid rgba(17, 26, 54, 0.12);
  border-radius: 0 0 0 100%;
  background: rgba(255, 255, 255, 0.2);
  content: '';
  pointer-events: none;
}

.login-panel::after {
  position: absolute;
  right: -80px;
  bottom: -120px;
  width: 420px;
  height: 260px;
  border: 1px solid rgba(63, 156, 244, 0.25);
  border-radius: 100% 0 0 0;
  background: rgba(207, 226, 239, 0.42);
  content: '';
  pointer-events: none;
}

.login-card {
  position: relative;
  z-index: 1;
  width: min(100%, 430px);
}

.login-header {
  display: block;
  margin-bottom: 40px;

  > :deep(.el-icon) {
    display: inline-flex;
    width: 44px;
    height: 44px;
    align-items: center;
    justify-content: center;
    border-radius: 12px;
    color: #fff;
    background: #111a36;
  }

  h2 {
    margin: 18px 0 0;
    color: #111a36;
    font-size: 30px;
    font-weight: 700;

    &::before {
      display: block;
      margin-bottom: 12px;
      color: #5e9f32;
      content: '\6bd5\4e1a\8bbe\8ba1\7ba1\7406\7cfb\7edf';
      font-size: 12px;
      font-weight: 700;
      letter-spacing: 0.16em;
    }
  }

  p {
    margin: 10px 0 0;
    font-size: 13px;
    color: #788795;
  }
}

.login-btn {
  width: 100%;
}

.login-card > :deep(.el-form-item:first-child) .login-btn {
  border-color: #62c532;
  background: #62c532;
}

.login-card > :deep(.el-form-item:last-child) .login-btn {
  border-color: #3f9cf4;
  background: #3f9cf4;
}

.login-tips {
  margin-top: 16px;
}

@media (max-width: 860px) {
  .login-container {
    display: block;
  }

  .login-visual {
    min-height: 300px;
    padding: 48px 32px;
  }

  .visual-content h1 {
    font-size: 40px;
  }

  .visual-caption {
    right: 32px;
    bottom: 20px;
  }

  .login-panel {
    min-width: 0;
    padding: 48px 24px 64px;
  }
}
</style>

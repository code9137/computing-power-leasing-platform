<!-- eslint-disable vue/multi-word-component-names -->
<template>
  <div class="login">
    <div class="login-container">
      <div class="login-header">
        <h2>用户登录</h2>
        <p>欢迎回到算力+绿色能源平台</p>
      </div>
      <el-form :model="loginForm" :rules="rules" class="login-form">
        <el-form-item prop="username" class="form-item">
          <label class="form-label required">登录地址</label>
          <el-input v-model="loginForm.username" placeholder="请输入登录地址" class="custom-input" prefix-icon="el-icon-user"/>
        </el-form-item>
        <el-form-item prop="password" class="form-item">
          <label class="form-label required">密码</label>
          <el-input v-model="loginForm.password" type="password" placeholder="请输入密码" class="custom-input" prefix-icon="el-icon-lock"/>
        </el-form-item>
        <el-form-item class="btn-center">
          <el-button type="primary" @click="login" class="login-btn">登录</el-button>
          <el-button @click="resetForm" class="reset-btn">重置</el-button>
        </el-form-item>
        <div class="register-link">
          还没有账号？<router-link to="/register">立即注册</router-link>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script>
export default {
  name: "Login",
  data() {
    return {
      loginForm: { 
        username: '', 
        password: '', 
      },
      rules: {
        username: [
          { required: true, message: '请输入登录地址', trigger: 'blur' },
          { pattern: /^0x[0-9a-fA-F]{64}$/, message: '地址格式不正确', trigger: 'blur' }
        ],
        password: [
          { required: true, message: '请输入密码', trigger: 'blur' }
        ]
      }
    }
  },
  methods: {
    login() {
      this.axios.post('/login', this.loginForm).then(res => {
        if (res.data.code === 200) {
          const payload = res.data.data || {}
          const token = payload.token || res.data.token || ''
          const userType = payload.userType || 'consumer'
          const realUsername = payload.username || this.loginForm.username
          if (!token) {
            this.$message.error("登录返回缺少 token")
            return
          }
          this.$cookies.set("username", realUsername)
          this.$cookies.set("userToken", token)
          this.$cookies.set("userType", userType)
          this.$cookies.set("isLoggedIn", "true")
          this.$message.success("登录成功")
          if (userType === 'provider') {
            this.$router.push({ path: '/supply' }).catch(() => {})
          } else if (userType === 'greenPowerProvider') {
            this.$router.push({ path: '/green-power-supply' }).catch(() => {})
          } else {
            this.$router.push({ path: '/market' }).catch(() => {})
          }
        } else {
          this.$message.error(res.data.message || "登录失败")
        }
      }).catch((error) => {
        console.error("登录请求失败", error)
        this.$message.error("网络异常，请稍后重试")
      })
    },
    resetForm() {
      this.loginForm={ 
        username:'', 
        password: '', 
      }
    }
  }
}
</script>

<style scoped>
.login {
  display: flex;
  align-items: flex-start;
  justify-content: center;
  min-height: calc(100vh - 40px);
  background: linear-gradient(180deg, #f7f9fd 0%, #eef3fb 100%);
  padding: clamp(10px, 3vh, 24px) 16px;
  box-sizing: border-box;
}

.login-container {
  background: #fff;
  padding: 32px 32px 28px;
  border-radius: 14px;
  border: 1px solid #e6ebf3;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.08);
  width: 100%;
  max-width: 680px;
  min-height: 320px;
  max-height: min(560px, calc(100vh - 120px));
  overflow-y: auto;
  box-sizing: border-box;
}

.login-header {
  text-align: center;
  margin-bottom: 20px;
}
.login-header h2 {
  font-size: clamp(28px, 3vw, 36px);
  color: #1f2937;
  margin: 0 0 6px 0;
  font-weight: 600;
}
.login-header p {
  font-size: 16px;
  color: #5b6472;
  margin: 0;
}

.login-form {
  width: 100%;
  margin: 0 auto;
}

.form-item {
  margin-bottom: 16px;
}

.form-label {
  display: block;
  margin-bottom: 8px;
  font-size: 15px;
  color: #394252;
  font-weight: 600;
}

.custom-input{
  width: 100%;
}

:deep(.el-input__inner) {
  height: 44px;
  font-size: 16px;
  line-height: 44px;
}

:deep(.el-form-item__error) {
  font-size: 13px !important;
  margin-top: 2px;
}

.required::before {
  content: '*';
  color: #f56c6c;
  margin-right: 4px;
}

.btn-center {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 8px;
}

.login-btn {
  min-width: 120px;
  height: 42px;
  font-size: 16px;
  border-radius: 8px;
}

.reset-btn {
  min-width: 120px;
  height: 42px;
  font-size: 16px;
  border-radius: 8px;
}

.register-link {
  text-align: center;
  margin-top: 14px;
  font-size: 14px;
  color: #5b6472;
}
.register-link a {
  color: #2d6cdf;
  text-decoration: none;
  margin-left: 4px;
  font-weight: 600;
}
.register-link a:hover {
  color: #1f56b2;
}

@media (max-width: 768px) {
  .login-container {
    padding: 22px 18px;
    max-height: calc(100vh - 84px);
  }
}
</style>

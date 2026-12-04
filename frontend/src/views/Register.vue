<!-- eslint-disable vue/multi-word-component-names -->
<template>
  <div class="register">
    <div class="register-container">
      <div class="register-header">
        <h2>用户注册</h2>
        <p>欢迎加入算力+绿色能源平台</p>
      </div>
      <el-form :model="registerForm" :rules="rules" class="register-form" >
        <el-form-item prop="username" class="form-item">
          <label class="form-label required">用户名</label>
          <el-input v-model="registerForm.username" placeholder="请输入用户名" class="custom-input" prefix-icon="el-icon-user"/>
        </el-form-item>
        <el-form-item prop="idCardNumber" class="form-item">
          <label class="form-label required">身份证号</label>
          <el-input v-model="registerForm.idCardNumber" placeholder="请输入身份证号" class="custom-input" prefix-icon="el-icon-info" />
        </el-form-item>
        <el-form-item prop="phoneNumber" class="form-item">
          <label class="form-label required">手机号</label>
          <el-input v-model="registerForm.phoneNumber" placeholder="请输手机号" class="custom-input" prefix-icon="el-icon-phone" />
        </el-form-item>
        <el-form-item prop="password" class="form-item">
          <label class="form-label required">密码</label>
          <el-input v-model="registerForm.password" type="password" placeholder="请输入密码" class="custom-input" prefix-icon="el-icon-lock" />
        </el-form-item>
        <el-form-item prop="confirmPassword" class="form-item">
          <label class="form-label required">确认密码</label>
          <el-input v-model="registerForm.confirmPassword" type="password" placeholder="请确认密码" class="custom-input" prefix-icon="el-icon-lock" />
        </el-form-item>
        <el-form-item class="btn-center">
          <el-button type="primary" @click="register" class="login-btn">注册</el-button>
          <el-button @click="resetForm" class="reset-btn">重置</el-button>
        </el-form-item>
        <div class="login-link">
          已有账号？<router-link to="/login">立即登录</router-link>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script>
export default {
  name: "Register",
  data() {
    return {
      registerForm: {
        username: '',
        idCardNumber: '',
        phoneNumber: '',
        password: '',
        confirmPassword:''
      },
      rules: {
        username: [
          { required: true, message: '请输入用户名', trigger: 'blur' }
        ],
         idCardNumber: [
          { required: true, message: "请输入身份证号", trigger: "blur" },
          { pattern: /(^\d{18}$)|(^\d{17}(\d|X|x)$)/, message: "身份证号格式不正确", trigger: "blur" }
        ],
         phoneNumber: [
          { required: true, message: "请输入手机号", trigger: "blur" },
          { pattern: /^1[3-9]\d{9}$/, message: "手机号格式不正确", trigger: "blur" }
        ],
        password: [
          { required: true, message: '请输入密码', trigger: 'blur' }
        ],
        confirmPassword: [
          { required: true, message: "请确认密码", trigger: "blur" },
          {
            validator: (rule, value, callback) => {
              if (value !== this.registerForm.password) {
                callback(new Error("两次输入密码不一致"));
              } else {
                callback();
              }
            },
            trigger: "blur"
          }
        ]
      }
    }
  },
  methods: {
    copyText(text) {
      const value = String(text || "").trim()
      if (!value) {
        this.$message.warning("没有可复制的内容")
        return
      }
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(value).then(() => {
          this.$message.success("地址已复制")
        }).catch(() => {
          this.fallbackCopy(value)
        })
      } else {
        this.fallbackCopy(value)
      }
    },
    fallbackCopy(value) {
      const input = document.createElement("textarea")
      input.value = value
      input.style.position = "fixed"
      input.style.left = "-9999px"
      input.style.top = "0"
      input.setAttribute("readonly", "readonly")
      document.body.appendChild(input)
      if (window.getSelection && document.createRange) {
        const range = document.createRange()
        range.selectNodeContents(input)
        const selection = window.getSelection()
        selection.removeAllRanges()
        selection.addRange(range)
      }
      input.select()
      input.setSelectionRange(0, value.length)
      try {
        const ok = document.execCommand("copy")
        if (ok) this.$message.success("地址已复制")
        else this.showManualCopyDialog(value)
      } catch (e) {
        this.showManualCopyDialog(value)
      } finally {
        document.body.removeChild(input)
      }
    },
    showManualCopyDialog(value) {
      this.$alert(
        `自动复制失败，请手动复制以下地址：\n\n${value}`,
        "手动复制",
        {
          confirmButtonText: "我已复制",
          customClass: "manual-copy-box"
        }
      )
    },
    register() {
      console.log("注册")
      this.axios.post('/register',this.registerForm).then(res=>{
        console.log(res.data.code)
        if(res.data.code == 200){
          const data = res.data.data || {}
          const address = data.user_address || "-"
          const h = this.$createElement
          this.$msgbox({
            title: "注册成功",
            message: h("div", { class: "register-success" }, [
              h("p", { class: "tip" }, "请保存你的登录地址："),
              h("div", { class: "address-box" }, [
                h("span", { class: "address-text" }, address),
                h("el-button", {
                  props: { type: "primary", size: "small" },
                  class: "copy-btn",
                  on: { click: () => this.copyText(address) }
                }, "一键复制")
              ]),
              h("p", { class: "hint" }, "后续仅支持“地址 + 密码”登录。")
            ]),
            showCancelButton: false,
            confirmButtonText: "去登录",
            customClass: "register-success-box",
            closeOnClickModal: false
          }).then(() => {
            this.$router.push({path:'/login'}).catch(err=>{
              console.log(err)
            })
          }).catch(() => {})
        } else {
          this.$message.error(res.data.message || "注册失败")
        }
      }).catch((error) => {
        console.error("注册请求失败", error)
        this.$message.error("网络异常，请稍后重试")
      })
    },
    resetForm() {
      this.registerForm={ 
        username:'', 
        idCardNumber: '',
        phoneNumber: '',
        password: '', 
        confirmPassword:''
      }
    }
  }
}
</script>

<style scoped>
.register {
  display: flex;
  align-items: flex-start;
  justify-content: center;
  min-height: calc(100vh - 40px);
  background: linear-gradient(180deg, #f7f9fd 0%, #eef3fb 100%);
  padding: clamp(10px, 3vh, 24px) 16px;
  box-sizing: border-box;
}

.register-container {
  background: #fff;
  padding: 30px 30px 26px;
  border-radius: 14px;
  border: 1px solid #e6ebf3;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.08);
  width: 100%;
  max-width: 760px;
  min-height: 420px;
  max-height: min(700px, calc(100vh - 120px));
  overflow-y: auto;
  box-sizing: border-box;
}

.register-header {
  text-align: center;
  margin-bottom: 18px;
}
.register-header h2 {
  font-size: clamp(28px, 3vw, 36px);
  color: #1f2937;
  margin: 0 0 6px 0;
  font-weight: 600;
}
.register-header p {
  font-size: 16px;
  color: #5b6472;
  margin: 0;
}

.register-form {
  width: 100%;
  margin: 0 auto;
}

.form-item {
  margin-bottom: 14px;
}

.form-label {
  display: block;
  margin-bottom: 7px;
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

.login-link {
  text-align: center;
  margin-top: 14px;
  font-size: 14px;
  color: #5b6472;
}
.login-link a {
  color: #2d6cdf;
  text-decoration: none;
  margin-left: 4px;
  font-weight: 600;
}
.login-link a:hover {
  color: #1f56b2;
}

@media (max-width: 768px) {
  .register-container {
    padding: 22px 18px;
    max-height: calc(100vh - 84px);
  }
}

</style>

<style>
.register-success-box {
  width: min(980px, 94vw) !important;
}

.register-success-box .el-message-box__title span {
  font-size: 40px;
  font-weight: 700;
}

.register-success-box .el-message-box__content {
  padding-top: 14px;
  padding-bottom: 20px;
}

.register-success {
  padding-top: 6px;
}

.register-success .tip {
  margin: 0 0 16px;
  font-size: 34px;
  color: #1f2937;
  line-height: 1.3;
}

.manual-copy-box .el-message-box__title span {
  font-size: 28px;
  font-weight: 700;
}

.manual-copy-box .el-message-box__message {
  font-size: 22px;
  line-height: 1.65;
  word-break: break-all;
  user-select: text;
}

.register-success .address-box {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  border: 1px solid #dbe6ff;
  border-radius: 12px;
  background: #f7faff;
}

.register-success .address-text {
  flex: 1;
  font-family: Menlo, Consolas, monospace;
  font-size: 30px;
  font-weight: 600;
  color: #1f3b78;
  line-height: 1.45;
  word-break: break-all;
}

.register-success .copy-btn {
  min-width: 156px !important;
  height: 52px !important;
  font-size: 24px !important;
  border-radius: 10px !important;
  padding: 0 18px !important;
}

.register-success .hint {
  margin: 16px 0 2px;
  font-size: 30px;
  color: #334155;
  line-height: 1.35;
}

.register-success-box .el-message-box__btns .el-button {
  min-width: 132px;
  height: 46px;
  font-size: 22px;
}
</style>

<template>
  <div class="app">
    <header class="header" v-if="!isDataBoardRoute">
      <div class="logo">算力+绿色能源平台</div>
      <nav class="nav">
        <router-link to="/" class="nav-item">首页</router-link>
        <template v-if="isLoggedIn && userType === 'consumer'">
          <router-link to="/market" class="nav-item"  active-class="nav-btn">算力市场</router-link>
          <router-link to="/devices" class="nav-item"  active-class="nav-btn">设备监控</router-link>
          <router-link to="/orders" class="nav-item"  active-class="nav-btn">订单管理</router-link>
          <router-link to="/green-energy" class="nav-item"  active-class="nav-btn">绿电溯源</router-link>
          <router-link to="/console" class="nav-item"  active-class="nav-btn">控制台</router-link>
        </template>
        <template v-else-if="isLoggedIn && userType === 'provider'">
          <router-link to="/supply" class="nav-item"  active-class="nav-btn">算力供应</router-link>
          <router-link to="/carbon-credit" class="nav-item"  active-class="nav-btn">碳积分管理</router-link>
          <router-link to="/green-power-market" class="nav-item">绿色电力市场</router-link>
          <router-link to="/orders" class="nav-item"  active-class="nav-btn">订单管理</router-link>
          <router-link to="/green-energy" class="nav-item"  active-class="nav-btn">绿电溯源</router-link>
        </template>
        <template v-else-if="isLoggedIn && userType === 'greenPowerProvider'">
          <router-link to="/green-power-supply" class="nav-item"  active-class="nav-btn">绿色电力供应</router-link>
        </template>
        <template v-else>
          <router-link to="/market" class="nav-item"  active-class="nav-btn">算力市场</router-link>
          <router-link to="/green-energy" class="nav-item"  active-class="nav-btn">绿电溯源</router-link>
        </template>
        <div class="nav-right" v-if="!isLoggedIn">
          <router-link to="/login" class="nav-item" active-class="nav-btn">登录</router-link>
          <router-link to="/register" class="nav-item" active-class="nav-btn">注册</router-link>
        </div>
        <div class="nav-right" v-else>
          <span class="nav-item" @click="logout">退出</span>
        </div>
      </nav>
    </header>
    <main class="main" :class="{ 'board-main': isDataBoardRoute }">
      <transition name="route-fade-slide" mode="out-in">
        <router-view :key="$route.fullPath" />
      </transition>
    </main>
    <footer class="footer" v-if="!isDataBoardRoute">
      <div class="footer-content">
        <p>© 算力+绿色能源平台 保留所有权利</p>
      </div>
    </footer>
  </div>
</template>

<script>
export default {
  name: 'App',
  data(){
    return{
      userType:'',
      isLoggedIn:false,
    }
  },
  computed: {
    isDataBoardRoute() {
      return !!(this.$route && this.$route.meta && this.$route.meta.standalone)
    }
  },
  methods:{
    syncLoginState() {
      this.userType = this.$cookies.get("userType") || ""
      this.isLoggedIn = this.$cookies.get("isLoggedIn") === "true"
    },
    logout(){
      this.$cookies.set("isLoggedIn","false")
      this.$cookies.set("userType",'')
      this.$cookies.set("userToken",'')
      this.$cookies.set("username",'')
      this.syncLoginState()
      this.$router.push({path:'/login'}).catch(err=>{
        console.log(err)
      })
    }
  },
  mounted() {
    this.syncLoginState()
  },
  watch: {
    $route() {
      this.syncLoginState()
    }
  }
}
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

.app {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background: #f3f5f9;
  zoom: 2;
}

.header {
  position: sticky;
  top: 0;
  z-index: 20;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 24px;
  min-height: 72px;
  backdrop-filter: blur(8px);
  background: rgba(255, 255, 255, 0.96);
  border-bottom: 1px solid #e6ebf3;
  color: #1f2937;
  box-shadow: 0 6px 18px rgba(15, 23, 42, 0.06);
}

.logo {
  font-size: 30px;
  font-weight: 700;
  letter-spacing: 0.2px;
  color: #1d3b72;
}

.nav {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
}

.nav-item {
  color: #3a4a61;
  text-decoration: none;
  padding: 8px 12px;
  border-radius: 999px;
  font-size: 16px;
  font-weight: 500;
  transition: all 0.2s ease;
  border: 1px solid transparent;
  cursor: pointer;
}

.nav-item:hover {
  color: #1d3b72;
  border-color: #d7e4fa;
  background: #eef4ff;
}

.nav-btn {
  color: #ffffff;
  background: #2d6cdf;
  border-color: #2d6cdf;
}

.nav-right {
  display: flex;
  gap: 8px;
  margin-left: 8px;
}

.main {
  flex: 1;
  width: min(1560px, calc(100% - 36px));
  margin: 16px auto;
  padding: 18px;
  border-radius: 16px;
  background: #ffffff;
  border: 1px solid #e6ebf3;
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.08);
  color: #1f2937;
}

.board-main {
  width: 100%;
  margin: 0;
  padding: 0;
  border: 0;
  border-radius: 0;
  background: transparent;
}

.footer {
  padding: 12px 20px 18px;
  text-align: center;
  color: #5b6472;
  background: transparent;
  font-size: 15px;
}

.route-fade-slide-enter-active,
.route-fade-slide-leave-active {
  transition: opacity 0.28s ease, transform 0.28s ease;
}

.route-fade-slide-enter,
.route-fade-slide-leave-to {
  opacity: 0;
  transform: translateY(10px);
}

@media (min-width: 1600px) {
  .main {
    width: min(1720px, calc(100% - 52px));
    padding: 22px;
  }

  .logo {
    font-size: 34px;
  }

  .nav-item {
    font-size: 17px;
    padding: 9px 14px;
  }
}

@media (max-width: 980px) {
  .app {
    zoom: 1;
  }

  .header {
    position: static;
    padding: 12px 14px;
    gap: 10px;
    flex-direction: column;
    align-items: flex-start;
  }

  .logo {
    font-size: 22px;
  }

  .nav-item {
    font-size: 14px;
  }

  .nav {
    width: 100%;
  }

  .main {
    width: calc(100% - 16px);
    margin: 8px auto;
    padding: 12px;
    zoom: 1;
  }
}

/* 低高度窗口（如 810x431）紧凑模式 */
@media (max-height: 500px) and (max-width: 900px) {
  .app {
    zoom: 1;
  }

  .header {
    position: static;
    min-height: 56px;
    padding: 8px 10px;
    gap: 6px;
  }

  .logo {
    font-size: 18px;
  }

  .nav {
    gap: 4px;
  }

  .nav-item {
    font-size: 12px;
    padding: 4px 8px;
  }

  .main {
    width: calc(100% - 10px);
    margin: 6px auto;
    padding: 8px;
    border-radius: 10px;
    zoom: 1;
  }

  .footer {
    padding: 6px 10px 10px;
    font-size: 12px;
  }
}

</style>

<template>
  <div class="home-page">
    <section class="hero">
      <div class="hero-left">
        <span class="hero-badge">算电协同 · 可信绿算</span>
        <h1>算力与绿色电力一体化运营平台</h1>
        <p>
          支持算力交易、绿证流转、设备监管与碳足迹追踪，
          让“采购-消纳-核算-确权”全流程可见、可管、可追溯。
        </p>
        <div class="hero-actions">
          <router-link to="/market" class="hero-btn primary">进入算力市场</router-link>
          <router-link to="/data-board" class="hero-btn ghost">查看数据看板</router-link>
        </div>
      </div>
      <div class="hero-right">
        <el-skeleton :rows="5" animated v-if="loading" />
        <div class="kpi-card" v-else v-for="item in heroKpis" :key="item.label">
          <div class="label"><i :class="item.icon"></i>{{ item.label }}</div>
          <div class="value">{{ item.value }}</div>
          <div class="desc">{{ item.desc }}</div>
        </div>
      </div>
    </section>

    <section class="panel quick">
      <div class="panel-head">
        <h2>实时运营快照</h2>
        <el-button type="primary" size="small" @click="loadStats">刷新</el-button>
      </div>
      <div class="quick-grid" v-if="!loading">
        <div class="quick-item" v-for="item in quickStats" :key="item.label">
          <div class="q-top">
            <span><i :class="item.icon"></i>{{ item.label }}</span>
            <strong>{{ item.value }}</strong>
          </div>
          <div class="bar-track">
            <div class="bar-fill" :style="{ width: `${item.percent}%` }"></div>
          </div>
          <div class="q-foot">{{ item.note }}</div>
        </div>
      </div>
      <el-skeleton :rows="4" animated v-else />
    </section>

    <section class="panel ecosystem">
      <div class="panel-head">
        <h2>生态角色总览</h2>
      </div>
      <div class="eco-grid">
        <article class="eco-card" v-for="item in ecoCards" :key="item.title">
          <h3><i :class="item.icon"></i>{{ item.title }}</h3>
          <p>{{ item.desc }}</p>
          <router-link :to="item.to">{{ item.link }}</router-link>
        </article>
      </div>
    </section>
  </div>
</template>

<script>
export default {
  name: "Home",
  data() {
    return {
      overview: {
        totalOrders: 0,
        totalRevenue: 0,
        averageOrder: 0,
        greenOrderPercentage: 0
      },
      ecosystem: {
        powerSupplierCount: 0,
        computeSupplierCount: 0,
        buyerCount: 0,
        totalDevices: 0,
        greenDevices: 0,
        totalGreenCerts: 0
      },
      loading: false,
      animated: {
        totalOrders: 0,
        totalRevenue: 0,
        greenRatio: 0,
        totalGreenCerts: 0,
        deviceUse: 0,
        ecoScale: 0,
        averageOrder: 0
      }
    }
  },
  computed: {
    heroKpis() {
      const greenRatio = this.ecosystem.totalDevices > 0
        ? (this.ecosystem.greenDevices * 100 / this.ecosystem.totalDevices)
        : this.overview.greenOrderPercentage
      return [
        { icon: "el-icon-s-data", label: "总订单", value: `${Math.round(this.animated.totalOrders)}`, desc: "平台历史累计" },
        { icon: "el-icon-money", label: "总收入", value: `¥${this.formatNum(this.animated.totalRevenue)}`, desc: "订单结算口径" },
        { icon: "el-icon-s-opportunity", label: "绿电占比", value: `${this.formatNum(this.animated.greenRatio || greenRatio)}%`, desc: "设备/订单综合口径" },
        { icon: "el-icon-s-claim", label: "绿证总量", value: `${Math.round(this.animated.totalGreenCerts)}`, desc: "可交易凭证库存" }
      ]
    },
    quickStats() {
      const deviceUse = this.ecosystem.totalDevices > 0
        ? Math.min(100, (this.overview.totalOrders || 0) * 100 / Math.max(this.ecosystem.totalDevices, 1))
        : 0
      const greenRatio = this.ecosystem.totalDevices > 0
        ? (this.ecosystem.greenDevices * 100 / this.ecosystem.totalDevices)
        : this.overview.greenOrderPercentage
      const ecoScale = Number(this.ecosystem.powerSupplierCount || 0) + Number(this.ecosystem.computeSupplierCount || 0) + Number(this.ecosystem.buyerCount || 0)
      return [
        {
          icon: "el-icon-cpu",
          label: "设备活跃度",
          value: `${this.formatNum(this.animated.deviceUse || deviceUse)}%`,
          percent: Number(this.formatNum(this.animated.deviceUse || deviceUse)),
          note: `设备总量 ${Number(this.ecosystem.totalDevices || 0)}`
        },
        {
          icon: "el-icon-sunny",
          label: "绿电渗透率",
          value: `${this.formatNum(this.animated.greenRatio || greenRatio)}%`,
          percent: Number(this.formatNum(this.animated.greenRatio || greenRatio)),
          note: `绿电设备 ${Number(this.ecosystem.greenDevices || 0)}`
        },
        {
          icon: "el-icon-connection",
          label: "生态规模指数",
          value: `${Math.round(this.animated.ecoScale || ecoScale)}`,
          percent: Math.min(100, (this.animated.ecoScale || ecoScale) * 8),
          note: "电力商 + 算力商 + 采购商"
        },
        {
          icon: "el-icon-data-analysis",
          label: "平均订单金额",
          value: `¥${this.formatNum(this.animated.averageOrder || this.overview.averageOrder)}`,
          percent: Math.min(100, Number(this.animated.averageOrder || this.overview.averageOrder || 0) / 20),
          note: "单位：人民币"
        }
      ]
    },
    ecoCards() {
      return [
        {
          icon: "el-icon-shopping-cart-full",
          title: "算力购买方",
          desc: "按需购买算力，查看订单、设备运行和碳减排结果。",
          to: "/orders",
          link: "订单中心"
        },
        {
          icon: "el-icon-cpu",
          title: "算力供应方",
          desc: "管理设备上架、状态启停、绿证绑定和订单结算。",
          to: "/supply",
          link: "供应运营"
        },
        {
          icon: "el-icon-sunny",
          title: "绿电供应方",
          desc: "发行绿证、维护发电资产并支撑绿色算力确权。",
          to: "/green-power-supply",
          link: "绿电管理"
        },
        {
          icon: "el-icon-monitor",
          title: "监管与展示",
          desc: "统一看板输出总收入、绿电占比与生态规模变化。",
          to: "/data-board",
          link: "数据看板"
        }
      ]
    }
  },
  mounted() {
    this.loadStats()
  },
  methods: {
    formatNum(value) {
      const n = Number(value || 0)
      return Number.isNaN(n) ? "0.00" : n.toFixed(2)
    },
    animateValue(key, to, duration = 650) {
      const from = Number(this.animated[key] || 0)
      const target = Number(to || 0)
      const start = performance.now()
      const run = (now) => {
        const p = Math.min(1, (now - start) / duration)
        this.$set(this.animated, key, from + (target - from) * (1 - Math.pow(1 - p, 3)))
        if (p < 1) requestAnimationFrame(run)
      }
      requestAnimationFrame(run)
    },
    syncAnimatedStats() {
      const greenRatio = this.ecosystem.totalDevices > 0
        ? (this.ecosystem.greenDevices * 100 / this.ecosystem.totalDevices)
        : this.overview.greenOrderPercentage
      const deviceUse = this.ecosystem.totalDevices > 0
        ? Math.min(100, (this.overview.totalOrders || 0) * 100 / Math.max(this.ecosystem.totalDevices, 1))
        : 0
      const ecoScale = Number(this.ecosystem.powerSupplierCount || 0) + Number(this.ecosystem.computeSupplierCount || 0) + Number(this.ecosystem.buyerCount || 0)
      this.animateValue("totalOrders", this.overview.totalOrders)
      this.animateValue("totalRevenue", this.overview.totalRevenue)
      this.animateValue("greenRatio", greenRatio)
      this.animateValue("totalGreenCerts", this.ecosystem.totalGreenCerts)
      this.animateValue("deviceUse", deviceUse)
      this.animateValue("ecoScale", ecoScale)
      this.animateValue("averageOrder", this.overview.averageOrder)
    },
    async loadStats() {
      const loggedIn = this.$cookies.get("isLoggedIn") === "true"
      const prefix = loggedIn ? "" : "/public"
      this.loading = true
      try {
        const [overviewRes, ecosystemRes] = await Promise.all([
          this.axios.get(`/stats${prefix}/overview`),
          this.axios.get(`/stats${prefix}/ecosystem`)
        ])
        this.overview = overviewRes.data.data || this.overview
        this.ecosystem = ecosystemRes.data.data || this.ecosystem
        this.syncAnimatedStats()
      } catch (error) {
        console.error("首页统计加载失败", error)
      } finally {
        this.loading = false
      }
    }
  }
}
</script>

<style scoped>
.home-page {
  display: grid;
  gap: 16px;
}

.hero {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 14px;
  padding: 18px;
  border-radius: 16px;
  border: 1px solid #dbe6f8;
  background:
    radial-gradient(circle at 82% 18%, rgba(45, 108, 223, 0.18), transparent 42%),
    linear-gradient(145deg, #f8fbff 0%, #eef4ff 100%);
}

.hero-left h1 {
  margin: 10px 0 10px;
  color: #12233d;
  font-size: clamp(26px, 3vw, 40px);
  line-height: 1.22;
}

.hero-left p {
  margin: 0;
  color: #4f5f76;
  font-size: 15px;
  line-height: 1.7;
}

.hero-badge {
  display: inline-block;
  padding: 5px 10px;
  border-radius: 999px;
  background: #e8f1ff;
  color: #1f56b2;
  font-size: 12px;
  font-weight: 700;
}

.hero-actions {
  display: flex;
  gap: 10px;
  margin-top: 14px;
  flex-wrap: wrap;
}

.hero-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 36px;
  padding: 0 14px;
  border-radius: 10px;
  text-decoration: none;
  font-size: 14px;
  font-weight: 600;
  transition: all .2s ease;
}

.hero-btn.primary {
  color: #fff;
  background: linear-gradient(120deg, #2d6cdf, #4f86f2);
}

.hero-btn.ghost {
  color: #2957a3;
  background: #fff;
  border: 1px solid #d5e3fa;
}

.hero-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 8px 20px rgba(45, 108, 223, 0.2);
}

.hero-right {
  display: grid;
  gap: 10px;
  grid-template-columns: repeat(2, minmax(130px, 1fr));
}

.kpi-card {
  border: 1px solid #e0e9f8;
  border-radius: 12px;
  background: #fff;
  padding: 12px;
}

.kpi-card .label {
  color: #67768e;
  font-size: 12px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.kpi-card .label i {
  width: 20px;
  height: 20px;
  border-radius: 6px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: #eaf2ff;
  color: #356ac8;
  font-size: 12px;
}

.kpi-card .value {
  margin-top: 6px;
  color: #1f56b2;
  font-size: 24px;
  font-weight: 700;
}

.kpi-card .desc {
  margin-top: 4px;
  color: #8390a4;
  font-size: 11px;
}

.panel {
  border: 1px solid #e6ebf3;
  border-radius: 14px;
  background: #fff;
  padding: 14px;
  box-shadow: 0 8px 22px rgba(15, 23, 42, 0.08);
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.panel-head h2 {
  margin: 0;
  color: #1f2937;
  font-size: 20px;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(140px, 1fr));
  gap: 10px;
}

.quick-item {
  padding: 10px;
  border-radius: 10px;
  border: 1px solid #e8edf6;
  background: #fbfcff;
}

.q-top {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  align-items: baseline;
}

.q-top span {
  color: #667085;
  font-size: 12px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.q-top span i {
  width: 18px;
  height: 18px;
  border-radius: 5px;
  background: #ecf3ff;
  color: #356ac8;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
}

.q-top strong {
  color: #1f56b2;
  font-size: 18px;
}

.bar-track {
  height: 8px;
  margin-top: 8px;
  border-radius: 999px;
  background: #e8eef8;
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #4f86f2, #2d6cdf);
}

.q-foot {
  margin-top: 7px;
  color: #8a96a8;
  font-size: 11px;
}

.eco-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(140px, 1fr));
  gap: 10px;
}

.eco-card {
  background: #f8fbff;
  border: 1px solid #e5ecf8;
  border-radius: 12px;
  padding: 12px;
  transition: transform .2s ease, box-shadow .2s ease;
}

.eco-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 22px rgba(45, 108, 223, 0.16);
}

.eco-card h3 {
  margin: 0;
  color: #1f2937;
  font-size: 17px;
  display: flex;
  align-items: center;
  gap: 7px;
}

.eco-card h3 i {
  width: 22px;
  height: 22px;
  border-radius: 6px;
  background: #eaf2ff;
  color: #2d63c2;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
}

.eco-card p {
  margin: 8px 0 10px;
  color: #5f6d82;
  font-size: 13px;
  line-height: 1.6;
  min-height: 60px;
}

.eco-card a {
  color: #225cc2;
  text-decoration: none;
  font-size: 13px;
  font-weight: 600;
}

@media (max-width: 1200px) {
  .hero {
    grid-template-columns: 1fr;
  }

  .quick-grid,
  .eco-grid {
    grid-template-columns: repeat(2, minmax(140px, 1fr));
  }
}

@media (max-width: 720px) {
  .hero-right,
  .quick-grid,
  .eco-grid {
    grid-template-columns: 1fr;
  }
}
</style>

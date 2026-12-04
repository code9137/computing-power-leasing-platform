<template>
  <div class="board-page">
    <header class="board-header">
      <div>
        <h1>算电协同数据看板</h1>
        <p>核心总览 · 趋势分析 · 角色活跃 · 设备健康 · 绿证绿电 · 碳积分</p>
      </div>
      <div class="actions">
        <el-radio-group v-model="rangeType" size="small">
          <el-radio-button label="7d">近7天</el-radio-button>
          <el-radio-button label="30d">近30天</el-radio-button>
        </el-radio-group>
        <el-button type="primary" @click="loadBoardData">刷新</el-button>
      </div>
    </header>

    <el-skeleton v-if="loading" :rows="12" animated />

    <template v-else>
      <section class="grid kpi-grid">
        <article class="card kpi-card" v-for="k in overviewCards" :key="k.label">
          <div class="kpi-label">{{ k.label }}</div>
          <div class="kpi-value">{{ k.value }}</div>
        </article>
      </section>

      <section class="grid two-col">
        <article class="card">
          <h3>趋势图（{{ rangeType === '7d' ? '近7天' : '近30天' }}）</h3>
          <div class="trend-wrap">
            <div class="trend-item">
              <h4>订单量趋势</h4>
              <p class="trend-meta">{{ trendMeta(orderTrend, '') }}</p>
              <div class="line-chart" v-if="orderTrend.length">
                <svg viewBox="0 0 580 180" preserveAspectRatio="none">
                  <polyline :points="buildPoints(orderTrend)" class="line line-order"></polyline>
                </svg>
                <div class="x-axis">
                  <span v-for="i in orderTrend" :key="`o-${i.day}`">{{ i.day.slice(5) }}</span>
                </div>
              </div>
              <el-empty v-else description="暂无数据"></el-empty>
            </div>
            <div class="trend-item">
              <h4>收入趋势</h4>
              <p class="trend-meta">{{ trendMeta(revenueTrend, '¥') }}</p>
              <div class="line-chart" v-if="revenueTrend.length">
                <svg viewBox="0 0 580 180" preserveAspectRatio="none">
                  <polyline :points="buildPoints(revenueTrend)" class="line line-revenue"></polyline>
                </svg>
                <div class="x-axis">
                  <span v-for="i in revenueTrend" :key="`r-${i.day}`">{{ i.day.slice(5) }}</span>
                </div>
              </div>
              <el-empty v-else description="暂无数据"></el-empty>
            </div>
            <div class="trend-item">
              <h4>碳积分发放趋势</h4>
              <p class="trend-meta">{{ trendMeta(carbonTrend, '') }}</p>
              <div class="line-chart" v-if="carbonTrend.length">
                <svg viewBox="0 0 580 180" preserveAspectRatio="none">
                  <polyline :points="buildPoints(carbonTrend)" class="line line-carbon"></polyline>
                </svg>
                <div class="x-axis">
                  <span v-for="i in carbonTrend" :key="`c-${i.day}`">{{ i.day.slice(5) }}</span>
                </div>
              </div>
              <el-empty v-else description="暂无数据"></el-empty>
            </div>
          </div>
        </article>

        <article class="card">
          <h3>角色分布与活跃度</h3>
          <div class="role-counts">
            <div class="metric"><span>算力供应商</span><strong>{{ roles.computeSupplierCount }}</strong></div>
            <div class="metric"><span>电力供应商</span><strong>{{ roles.powerSupplierCount }}</strong></div>
            <div class="metric"><span>普通用户</span><strong>{{ roles.buyerCount }}</strong></div>
          </div>
          <el-table :data="roleActivityRows" size="mini" border stripe>
            <el-table-column prop="role" label="角色" align="center"></el-table-column>
            <el-table-column prop="dau" label="日活 DAU" align="center"></el-table-column>
            <el-table-column prop="wau" label="周活 WAU" align="center"></el-table-column>
          </el-table>
        </article>
      </section>

      <section class="grid two-col">
        <article class="card">
          <h3>设备运营健康度</h3>
          <div class="device-status">
            <div><span>在线可租</span><strong>{{ deviceHealth.statusDistribution.idle }}</strong></div>
            <div><span>租赁中</span><strong>{{ deviceHealth.statusDistribution.running }}</strong></div>
            <div><span>维护中</span><strong>{{ deviceHealth.statusDistribution.maintenance }}</strong></div>
          </div>
          <div class="metric-list">
            <p>平均温度：<strong>{{ fmt(deviceHealth.averageTemperature) }} °C</strong></p>
            <p>故障率：<strong>{{ fmt(deviceHealth.failureRate) }}%</strong></p>
            <p>平均利用时长（30天）：<strong>{{ fmt(deviceHealth.averageUsageHours30d) }} h</strong></p>
          </div>
        </article>

        <article class="card">
          <h3>绿证与绿电专题</h3>
          <div class="metric-list">
            <p>绿证总量：<strong>{{ green.totalCerts }}</strong></p>
            <p>已售绿证：<strong>{{ green.soldCerts }}</strong></p>
            <p>剩余绿证：<strong>{{ green.remainingCerts }}</strong></p>
            <p>近30天成交量：<strong>{{ green.certTrades30d }}</strong></p>
            <p>绿电设备占比：<strong>{{ fmt(green.greenDeviceRatio) }}%</strong></p>
            <p>绿电订单占比：<strong>{{ fmt(green.greenOrderRatio) }}%</strong></p>
          </div>
        </article>
      </section>

      <section class="grid two-col">
        <article class="card">
          <h3>碳积分排行榜 Top10</h3>
          <el-table :data="carbon.top10" size="small" border stripe>
            <el-table-column label="排名" width="70" align="center">
              <template slot-scope="scope">{{ scope.$index + 1 }}</template>
            </el-table-column>
            <el-table-column prop="username" label="用户" align="center"></el-table-column>
            <el-table-column prop="points" label="累计积分" align="center"></el-table-column>
          </el-table>
        </article>

        <article class="card">
          <h3>最近发放记录流</h3>
          <el-table :data="carbon.recentAwards" size="small" border stripe>
            <el-table-column prop="username" label="用户" align="center"></el-table-column>
            <el-table-column prop="points" label="发放积分" align="center"></el-table-column>
            <el-table-column label="发放时间" align="center">
              <template slot-scope="scope">{{ formatDateTime(scope.row.awardedAt) }}</template>
            </el-table-column>
          </el-table>
        </article>
      </section>
    </template>
  </div>
</template>

<script>
export default {
  name: "DataBoard",
  data() {
    return {
      loading: false,
      rangeType: "7d",
      overview: {
        totalRevenue: 0,
        totalOrders: 0,
        onlineDevices: 0,
        greenOrderRatio: 0,
        totalCarbonIssued: 0
      },
      trends: {
        order7d: [],
        order30d: [],
        revenue7d: [],
        revenue30d: [],
        carbon7d: [],
        carbon30d: []
      },
      roles: {
        computeSupplierCount: 0,
        powerSupplierCount: 0,
        buyerCount: 0,
        activity: {
          dau: { computeSupplier: 0, powerSupplier: 0, buyer: 0 },
          wau: { computeSupplier: 0, powerSupplier: 0, buyer: 0 }
        }
      },
      deviceHealth: {
        statusDistribution: { idle: 0, running: 0, maintenance: 0 },
        averageTemperature: 0,
        failureRate: 0,
        averageUsageHours30d: 0
      },
      green: {
        totalCerts: 0,
        soldCerts: 0,
        remainingCerts: 0,
        certTrades30d: 0,
        greenDeviceRatio: 0,
        greenOrderRatio: 0
      },
      carbon: {
        top10: [],
        recentAwards: []
      }
    }
  },
  computed: {
    overviewCards() {
      return [
        { label: "总收入", value: `¥${this.fmt(this.overview.totalRevenue)}` },
        { label: "总订单", value: `${this.overview.totalOrders}` },
        { label: "在线设备数", value: `${this.overview.onlineDevices}` },
        { label: "绿电占比", value: `${this.fmt(this.overview.greenOrderRatio)}%` },
        { label: "累计碳积分发放", value: `${this.overview.totalCarbonIssued}` }
      ]
    },
    orderTrend() {
      return this.rangeType === "7d" ? this.trends.order7d : this.trends.order30d
    },
    revenueTrend() {
      return this.rangeType === "7d" ? this.trends.revenue7d : this.trends.revenue30d
    },
    carbonTrend() {
      return this.rangeType === "7d" ? this.trends.carbon7d : this.trends.carbon30d
    },
    roleActivityRows() {
      return [
        {
          role: "算力供应商",
          dau: this.roles.activity.dau.computeSupplier,
          wau: this.roles.activity.wau.computeSupplier
        },
        {
          role: "电力供应商",
          dau: this.roles.activity.dau.powerSupplier,
          wau: this.roles.activity.wau.powerSupplier
        },
        {
          role: "普通用户",
          dau: this.roles.activity.dau.buyer,
          wau: this.roles.activity.wau.buyer
        }
      ]
    }
  },
  mounted() {
    this.loadBoardData()
  },
  methods: {
    fmt(v) {
      const n = Number(v || 0)
      return Number.isNaN(n) ? "0.00" : n.toFixed(2)
    },
    formatDateTime(ts) {
      if (!ts) return "-"
      const d = new Date(Number(ts))
      if (Number.isNaN(d.getTime())) return "-"
      const y = d.getFullYear()
      const m = `${d.getMonth() + 1}`.padStart(2, "0")
      const day = `${d.getDate()}`.padStart(2, "0")
      const hh = `${d.getHours()}`.padStart(2, "0")
      const mm = `${d.getMinutes()}`.padStart(2, "0")
      const ss = `${d.getSeconds()}`.padStart(2, "0")
      return `${y}-${m}-${day} ${hh}:${mm}:${ss}`
    },
    buildPoints(rows) {
      if (!rows || !rows.length) return ""
      const values = rows.map(i => Number(i.value || 0))
      const max = Math.max(...values, 1)
      const step = rows.length === 1 ? 0 : 560 / (rows.length - 1)
      return rows.map((it, idx) => {
        const x = 10 + step * idx
        const y = 160 - (Number(it.value || 0) / max) * 140
        return `${x},${y}`
      }).join(" ")
    },
    trendMeta(rows, prefix) {
      if (!rows || !rows.length) return ""
      const values = rows.map(i => Number(i.value || 0))
      const max = Math.max(...values)
      const min = Math.min(...values)
      const latest = values[values.length - 1]
      const avg = values.reduce((s, v) => s + v, 0) / values.length
      const variance = values.reduce((s, v) => s + Math.pow(v - avg, 2), 0) / values.length
      const std = Math.sqrt(variance)
      const cv = avg <= 0 ? 0 : (std / avg) * 100
      const maxIndex = values.findIndex(v => v === max)
      const peakDay = rows[maxIndex] && rows[maxIndex].day ? rows[maxIndex].day.slice(5) : "-"
      const p = prefix || ""
      return `最近值 ${p}${latest.toFixed(2)} · 峰值日 ${peakDay} · 波动率 ${cv.toFixed(1)}% · 最大 ${p}${max.toFixed(2)} · 最小 ${p}${min.toFixed(2)}`
    },
    async loadBoardData() {
      const loggedIn = this.$cookies.get("isLoggedIn") === "true"
      const prefix = loggedIn ? "" : "/public"
      this.loading = true
      try {
        const res = await this.axios.get(`/stats${prefix}/board/full`)
        const data = (res && res.data && res.data.data) ? res.data.data : {}
        this.overview = data.overview || this.overview
        this.trends = data.trends || this.trends
        this.roles = data.roles || this.roles
        this.deviceHealth = data.deviceHealth || this.deviceHealth
        this.green = data.greenTopic || this.green
        this.carbon = data.carbon || this.carbon
        this.$message.success("看板数据已刷新")
      } catch (e) {
        console.error("加载看板失败", e)
        this.$message.error("加载看板失败")
      } finally {
        this.loading = false
      }
    }
  }
}
</script>

<style scoped>
.board-page {
  min-height: 100vh;
  padding: 16px;
  background: #f4f6fa;
}
.board-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 12px;
  padding: 14px;
  border-radius: 12px;
  background: #fff;
  border: 1px solid #e7ebf2;
}
.board-header h1 {
  margin: 0;
  font-size: 32px;
  color: #192c44;
}
.board-header p {
  margin: 6px 0 0;
  color: #607086;
  font-size: 14px;
}
.actions {
  display: flex;
  gap: 8px;
}
.grid {
  display: grid;
  gap: 10px;
  margin-bottom: 10px;
}
.kpi-grid {
  grid-template-columns: repeat(5, minmax(140px, 1fr));
}
.two-col {
  grid-template-columns: 1.6fr 1fr;
}
.three-col {
  grid-template-columns: 1fr 1fr 1.2fr;
}
.card {
  border: 1px solid #e5ebf5;
  background: #fff;
  border-radius: 12px;
  padding: 12px;
}
.card h3 {
  margin: 0 0 10px;
  font-size: 18px;
  color: #233b5a;
}
.kpi-card {
  text-align: center;
}
.kpi-label {
  color: #6b7b91;
  font-size: 13px;
}
.kpi-value {
  margin-top: 6px;
  color: #2460c3;
  font-size: 28px;
  font-weight: 700;
}
.trend-wrap {
  display: grid;
  grid-template-columns: 1fr;
  gap: 10px;
}
.trend-item h4,
.tx-list h4 {
  margin: 0 0 8px;
  font-size: 14px;
  color: #415674;
}
.trend-meta {
  margin: -2px 0 8px;
  font-size: 12px;
  color: #6f7f95;
}
.line-chart {
  background: #f9fbff;
  border: 1px solid #edf2fb;
  border-radius: 10px;
  padding: 8px;
}
.line {
  fill: none;
  stroke-width: 3;
}
.line-order { stroke: #4e8dff; }
.line-revenue { stroke: #44b983; }
.line-carbon { stroke: #f39a33; }
.x-axis {
  margin-top: 6px;
  display: grid;
  grid-auto-flow: column;
  gap: 4px;
  font-size: 11px;
  color: #8694a8;
}
.role-counts {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin-bottom: 8px;
}
.metric {
  border: 1px solid #e9eef7;
  border-radius: 10px;
  padding: 8px;
  text-align: center;
}
.metric span {
  display: block;
  font-size: 12px;
  color: #708198;
}
.metric strong {
  display: block;
  margin-top: 4px;
  font-size: 22px;
  color: #234f9a;
}
.device-status {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}
.device-status div {
  border: 1px solid #e8eef8;
  border-radius: 10px;
  padding: 8px;
  text-align: center;
}
.device-status span {
  display: block;
  font-size: 12px;
  color: #6d7d93;
}
.device-status strong {
  display: block;
  margin-top: 5px;
  font-size: 20px;
  color: #203e6b;
}
.metric-list p {
  margin: 8px 0;
  color: #4c5f7a;
  font-size: 14px;
}
.metric-list strong {
  color: #1d4f9d;
}
.tx-list ul {
  list-style: none;
  padding: 0;
  margin: 0;
  max-height: 180px;
  overflow: auto;
}
.tx-list li {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 0;
  border-bottom: 1px dashed #edf1f7;
}
.mono {
  font-family: Consolas, monospace;
  font-size: 12px;
  color: #324a6e;
  word-break: break-all;
}
@media (max-width: 1280px) {
  .kpi-grid { grid-template-columns: repeat(3, minmax(140px, 1fr)); }
  .two-col, .three-col { grid-template-columns: 1fr; }
}
</style>

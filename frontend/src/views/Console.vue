<!-- eslint-disable vue/multi-word-component-names -->
<template>
  <div class="console-page">
    <div class="console-container">
      <div class="page-header">
        <h2>用户控制台</h2>
        <p>User Console · Device Management · Order Records</p>
      </div>
      <div class="card-grid">
        <div class="info-card">
          <h3>
            <i class="el-icon-user"></i>
            用户信息
          </h3>
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="用户名">{{ userInfo.username }}</el-descriptions-item>
            <el-descriptions-item label="用户类型">
              {{ userInfo.role === 'consumer' ? '算力用户' : userInfo.role === 'provider' ? '算力供应商' : '绿电供应商' }}
            </el-descriptions-item>
          </el-descriptions>
        </div>
        <div class="info-card">
          <h3>
            <i class="el-icon-s-custom"></i>
            个人信息
          </h3>
          <div class="profile-list">
            <div class="profile-row">
              <span class="k">手机号</span>
              <span class="v">{{ profile.phoneNumber || '-' }}</span>
            </div>
            <div class="profile-row">
              <span class="k">登录地址</span>
              <span class="v mono">{{ profile.userAddress || '-' }}</span>
            </div>
            <div class="profile-row">
              <span class="k">钱包余额</span>
              <span class="v">¥{{ profile.money }}</span>
            </div>
            <div class="profile-row">
              <span class="k">碳积分</span>
              <span class="v">{{ profile.carbonPoints }}</span>
            </div>
          </div>
        </div>
        <div class="info-card">
          <h3>
            <i class="el-icon-data-analysis"></i>
            使用统计
          </h3>
          <div class="stats">
            <div class="stat-item">
              <div class="value">{{ stats.totalHours }}</div>
              <div class="label">已用算力小时</div>
            </div>
            <div class="stat-item">
              <div class="value">{{ stats.greenRatio }}</div>
              <div class="label">绿电占比</div>
            </div>
            <div class="stat-item">
              <div class="value">{{ stats.activeDevices }}</div>
              <div class="label">活跃设备</div>
            </div>
          </div>
        </div>
        <div class="info-card">
          <h3>
            <i class="el-icon-s-finance"></i>
            我的碳积分
          </h3>
          <div class="carbon-panel">
            <div class="carbon-total">{{ carbonSummary.totalPoints }}</div>
            <div class="carbon-total-label">累计积分</div>
            <div class="carbon-last">
              最近一次发放：
              <span v-if="carbonSummary.lastAwardAt">
                +{{ carbonSummary.lastAwardPoints }}（{{ formatDateTime(carbonSummary.lastAwardAt) }}）
              </span>
              <span v-else>暂无</span>
            </div>
          </div>
        </div>
      </div>
      <div class="table-card">
        <h3>
          <i class="el-icon-monitor"></i>
          我的设备
        </h3>
        <el-table stripe :data="devices" border style="width:100%" size="medium">
          <el-table-column prop="id" label="设备ID" align="center" />
          <el-table-column prop="name" label="设备名称" align="center" />
          <el-table-column prop="status" label="状态" align="center">
            <template slot-scope="scope">
              <el-tag :type="scope.row.status === 'running' ? 'success' : 'info'">
                {{ scope.row.status === 'running' ? '运行中' : '已停止' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="powerSource" label="电力来源" align="center" />
          <el-table-column prop="usage" label="使用情况" align="center" />
          <el-table-column label="操作" width="260" align="center">
            <template slot-scope="scope">
              <el-button size="small" @click="viewDevice(scope.row)">查看</el-button>
              <el-button size="small" type="primary" @click="startDevice(scope.row)" v-if="canControlDevice && scope.row.status !== 'running'">启动</el-button>
              <el-button size="small" type="danger" @click="stopDevice(scope.row)" v-if="canControlDevice && scope.row.status === 'running'">停止</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="table-card">
        <h3>
          <i class="el-icon-present"></i>
          积分兑换列表
        </h3>
        <el-table stripe :data="carbonGoods" border style="width:100%" size="medium" v-if="carbonGoods.length">
          <el-table-column prop="id" label="商品ID" align="center" />
          <el-table-column prop="name" label="商品名称" align="center" />
          <el-table-column prop="price" label="所需积分" align="center">
            <template slot-scope="scope">
              <span>{{ scope.row.price }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="count" label="库存" align="center" />
          <el-table-column label="状态" align="center">
            <template slot-scope="scope">
              <el-tag :type="scope.row.count > 0 ? 'success' : 'info'">
                {{ scope.row.count > 0 ? '可兑换' : '已售罄' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="180" align="center">
            <template slot-scope="scope">
              <el-button
                size="small"
                type="primary"
                :disabled="!canRedeemCarbon || scope.row.count <= 0 || profile.carbonPoints < scope.row.price || redeeming"
                @click="redeemGood(scope.row)"
              >
                立即兑换
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无可兑换商品"></el-empty>
      </div>
      <div class="table-card">
        <h3>
          <i class="el-icon-star-on"></i>
          收藏列表
        </h3>
        <el-table stripe :data="favorites" border style="width:100%" size="medium" v-if="favorites.length">
          <el-table-column prop="sn" label="设备SN" align="center" />
          <el-table-column prop="model" label="设备型号" align="center" />
          <el-table-column prop="powerSource" label="电力来源" align="center" />
          <el-table-column prop="price" label="价格/时" align="center" />
          <el-table-column label="操作" width="220" align="center">
            <template slot-scope="scope">
              <el-button size="small" @click="viewFavorite(scope.row)">查看</el-button>
              <el-button size="small" type="danger" @click="removeFavorite(scope.row.sn)">取消收藏</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无收藏设备"></el-empty>
      </div>
      <div class="table-card">
        <h3>
          <i class="el-icon-document"></i>
          最近订单
        </h3>
        <el-table stripe :data="orders" border style="width:100%" size="medium">
          <el-table-column prop="id" label="订单ID" align="center" />
          <el-table-column prop="device" label="设备" align="center" />
          <el-table-column prop="amount" label="金额" align="center" />
          <el-table-column prop="status" label="状态" align="center" />
          <el-table-column prop="createdAt" label="创建时间" align="center" />
          <el-table-column label="操作" width="100" align="center">
            <template slot-scope="scope">
              <el-button size="small" @click="viewOrder(scope.row.id)">查看</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: "Console",
  data() {
    return {
      userInfo: { username: "", role: "consumer" },
      devices: [],
      orders: [],
      favorites: [],
      carbonGoods: [],
      redeeming: false,
      refreshTimer: null,
      stats: {
        totalHours: 0,
        greenRatio: "0%",
        activeDevices: 0
      },
      carbonSummary: {
        totalPoints: 0,
        lastAwardPoints: 0,
        lastAwardAt: null
      },
      profile: {
        phoneNumber: "",
        userAddress: "",
        money: 0,
        carbonPoints: 0
      }
    };
  },
  async mounted() {
    if (this.$cookies.get("isLoggedIn") !== "true") {
      this.$router.push("/login");
      return;
    }
    this.userInfo = {
      username: this.$cookies.get("username") || "当前用户",
      role: this.$cookies.get("userType") || "consumer"
    };
    await this.loadConsoleData();
    this.refreshTimer = setInterval(() => {
      this.loadConsoleData();
    }, 15000);
  },
  beforeDestroy() {
    if (this.refreshTimer) {
      clearInterval(this.refreshTimer);
      this.refreshTimer = null;
    }
  },
  computed: {
    canControlDevice() {
      return this.userInfo.role !== "consumer";
    },
    canRedeemCarbon() {
      return this.userInfo.role === "consumer";
    }
  },
  methods: {
    formatDate(ts) {
      if (!ts) return "-";
      const d = new Date(Number(ts));
      if (Number.isNaN(d.getTime())) return "-";
      const y = d.getFullYear();
      const m = `${d.getMonth() + 1}`.padStart(2, "0");
      const day = `${d.getDate()}`.padStart(2, "0");
      return `${y}-${m}-${day}`;
    },
    formatDateTime(ts) {
      if (!ts) return "-";
      const d = new Date(Number(ts));
      if (Number.isNaN(d.getTime())) return "-";
      const y = d.getFullYear();
      const m = `${d.getMonth() + 1}`.padStart(2, "0");
      const day = `${d.getDate()}`.padStart(2, "0");
      const hh = `${d.getHours()}`.padStart(2, "0");
      const mm = `${d.getMinutes()}`.padStart(2, "0");
      const ss = `${d.getSeconds()}`.padStart(2, "0");
      return `${y}-${m}-${day} ${hh}:${mm}:${ss}`;
    },
    async loadConsoleData() {
      try {
        const [leaseRes, currentRes, historyRes, statsRes, userInfoRes] = await Promise.all([
          this.axios.get("/lease"),
          this.axios.get("/purchase/current"),
          this.axios.get("/purchase/history"),
          this.axios.get("/stats/overview"),
          this.axios.get("/user/info")
        ]);

        const leaseData = Array.isArray(leaseRes.data.data) ? leaseRes.data.data : [];
        const currentData = Array.isArray(currentRes.data.data) ? currentRes.data.data : [];
        const leaseMap = leaseData.reduce((acc, item) => {
          if (item && item.sn) acc[item.sn] = item;
          return acc;
        }, {});

        const sourceList = this.userInfo.role === "consumer"
          ? currentData.map(item => leaseMap[item.lease]).filter(Boolean)
          : leaseData;

        this.devices = sourceList.map((item, index) => {
          const status = String(item.onLine) === "1" ? "running" : String(item.onLine) === "2" ? "error" : "stopped";
          return {
            id: item.sn || String(index + 1),
            name: item.sn || "-",
            status,
            powerSource: Number(item.green_power || 0) > 0 ? "绿电" : "普通电力",
            usage: item.statusDetail || (status === "running" ? "运行中" : "已停止"),
            temperature: Number(item.temperature || 25)
          };
        });

        const favoriteIds = JSON.parse(localStorage.getItem("marketFavorites") || "[]");
        this.favorites = (Array.isArray(favoriteIds) ? favoriteIds : []).map((sn) => {
          const item = leaseMap[sn] || {};
          return {
            sn,
            model: item.gpu || item.cpu || "未知设备",
            powerSource: Number(item.green_power || 0) > 0 ? "绿电" : "普通电力",
            price: item.price != null ? `¥${item.price}` : "-"
          };
        });

        const historyData = Array.isArray(historyRes.data.data) ? historyRes.data.data : [];
        this.orders = historyData.map((item, index) => ({
          id: String(item.id || index + 1),
          device: item.sn || "-",
          amount: `¥${item.price || 0}`,
          status: "已完成",
          createdAt: this.formatDate(item.start_time)
        }));

        const overview = statsRes && statsRes.data ? statsRes.data.data || {} : {};
        this.stats.totalHours = Number(overview.totalHours || 0);
        this.stats.greenRatio = `${Number(overview.greenRatio || 0).toFixed(2)}%`;
        this.stats.activeDevices = Number(overview.activeDevices || this.devices.filter(d => d.status === "running").length);

        const userPayload = userInfoRes && userInfoRes.data ? (userInfoRes.data.data || {}) : {};
        this.profile.phoneNumber = userPayload.phoneNumber || "-";
        this.profile.userAddress = userPayload.user_address || "-";
        this.profile.money = Number(userPayload.money || 0);
        this.profile.carbonPoints = Number(userPayload.carbonPoints || 0);
        this.carbonSummary.totalPoints = Number(userPayload.carbonPoints || 0);
        this.carbonSummary.lastAwardPoints = Number(userPayload.lastCarbonAwardPoints || 0);
        this.carbonSummary.lastAwardAt = userPayload.lastCarbonAwardAt || null;

        await this.loadCarbonGoods();
      } catch (error) {
        console.error("加载控制台数据失败", error);
        this.$message.error("加载控制台数据失败");
      }
    },
    async loadCarbonGoods() {
      try {
        const res = await this.axios.get("/carbon/goods");
        const rows = Array.isArray(res.data.data) ? res.data.data : [];
        this.carbonGoods = rows.map(item => ({
          id: item.id || "-",
          name: item.name || "-",
          price: Number(item.price || 0),
          count: Number(item.count || 0),
          effectivity: !!item.effectivity
        })).filter(item => item.effectivity !== false);
      } catch (e) {
        console.warn("加载碳积分商品失败", e);
        this.carbonGoods = [];
      }
    },
    async redeemGood(row) {
      if (!row || !row.id) return;
      if (!this.canRedeemCarbon) {
        this.$message.warning("仅普通用户可兑换积分商品");
        return;
      }
      try {
        const { value } = await this.$prompt("请输入兑换数量", `兑换 ${row.name}`, {
          confirmButtonText: "确认兑换",
          cancelButtonText: "取消",
          inputValue: "1",
          inputPattern: /^[1-9]\d*$/,
          inputErrorMessage: "请输入大于0的整数",
          customClass: "console-redeem-prompt"
        });
        const count = Number(value || 0);
        if (!count || count <= 0) return;
        if (count > Number(row.count || 0)) {
          this.$message.error("库存不足");
          return;
        }
        const totalCost = Number(row.price || 0) * count;
        if (totalCost > Number(this.profile.carbonPoints || 0)) {
          this.$message.error(`积分不足，需 ${totalCost} 积分`);
          return;
        }
        this.redeeming = true;
        const res = await this.axios.post("/carbon/redeem", { id: row.id, count });
        if (res.data.code !== 200) {
          this.$message.error(res.data.message || "兑换失败");
          return;
        }
        const payload = res.data.data || {};
        this.profile.carbonPoints = Number(payload.remainCarbonPoints || this.profile.carbonPoints);
        this.carbonSummary.totalPoints = this.profile.carbonPoints;
        this.$message.success(`兑换成功，消耗 ${payload.totalCost || totalCost} 积分`);
        this.showChainReceipt("积分兑换上链回执", payload.chain || {});
        await this.loadConsoleData();
      } catch (e) {
        if (e === "cancel" || (e && e.message === "cancel")) return;
        console.error("兑换失败", e);
        this.$message.error("兑换失败，请稍后重试");
      } finally {
        this.redeeming = false;
      }
    },
    showChainReceipt(title, chain) {
      const h = this.$createElement;
      const txHash = chain.transactionHash || "-";
      const blockHash = chain.blockHash || "-";
      this.$msgbox({
        title,
        message: h("div", { class: "console-chain-popup" }, [
          h("div", { class: "row" }, [
            h("span", { class: "k" }, "交易哈希"),
            h("span", { class: "v mono" }, txHash)
          ]),
          h("div", { class: "row" }, [
            h("span", { class: "k" }, "区块哈希"),
            h("span", { class: "v mono" }, blockHash)
          ])
        ]),
        customClass: "console-chain-alert",
        showCancelButton: false,
        confirmButtonText: "确定"
      }).catch(() => {});
    },
    async viewDevice(row) {
      try {
        const res = await this.axios.get(`/lease/${row.id}`);
        const d = res.data.data || {};
        this.$message.info(`设备 ${row.name} | 状态: ${d.statusDetail || "-"} | 温度: ${Number(d.temperature || 0).toFixed(1)}°C`);
      } catch (error) {
        this.$message.error("查看设备失败");
      }
    },
    async startDevice(row) {
      try {
        const res = await this.axios.put(`/lease/${row.id}/status`, {
          onLine: "1",
          statusDetail: "运行中",
          temperature: Number(row.temperature || 45)
        });
        if (res.data.code === 200) {
          this.$message.success(`设备 ${row.name} 已启动`);
          this.loadConsoleData();
        } else {
          this.$message.error(res.data.message || "启动失败");
        }
      } catch (error) {
        console.error("启动设备失败", error);
        this.$message.error("启动失败");
      }
    },
    async stopDevice(row) {
      try {
        const res = await this.axios.put(`/lease/${row.id}/status`, {
          onLine: "0",
          statusDetail: "已停止",
          temperature: 25
        });
        if (res.data.code === 200) {
          this.$message.success(`设备 ${row.name} 已停止`);
          this.loadConsoleData();
        } else {
          this.$message.error(res.data.message || "停止失败");
        }
      } catch (error) {
        console.error("停止设备失败", error);
        this.$message.error("停止失败");
      }
    },
    viewOrder(id) {
      const orderId = Number(id) || id
      this.$router.push({ path: "/green-energy", query: { orderId } }).catch(() => {})
    },
    viewFavorite(row) {
      if (!row || !row.sn) return;
      this.$router.push({ path: "/market" }).catch(() => {});
      this.$message.info(`已定位收藏设备: ${row.sn}`);
    },
    removeFavorite(sn) {
      const ids = JSON.parse(localStorage.getItem("marketFavorites") || "[]");
      const next = (Array.isArray(ids) ? ids : []).filter(item => String(item) !== String(sn));
      localStorage.setItem("marketFavorites", JSON.stringify(next));
      this.favorites = this.favorites.filter(item => String(item.sn) !== String(sn));
      this.$message.success(`已取消收藏 ${sn}`);
    }
  }
};
</script>

<style scoped>
.console-page {
  width: 100%;
  padding: 28px 34px 36px;
  box-sizing: border-box;
  background: linear-gradient(180deg, #f7f9fc 0%, #f4f7ff 100%);
}
.console-container {
  max-width: 1440px;
  margin: 0 auto;
}
.page-header {
  text-align: center;
  margin-bottom: 24px;
}
.page-header h2 {
  font-size: 58px;
  font-weight: 700;
  color: #0f172a;
  letter-spacing: 1px;
  margin: 0 0 8px 0;
}
.page-header p {
  font-size: 28px;
  color: #475569;
  margin: 0;
}
.card-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(260px, 1fr));
  gap: 18px;
  margin-bottom: 20px;
}

.info-card {
  background: rgba(255, 255, 255, 0.98);
  min-height: 250px;
  border-radius: 16px;
  padding: 20px 20px 16px;
  box-shadow: 0 10px 24px rgba(33, 56, 105, 0.08);
  border: 1px solid #e6ebf5;
}
.info-card h3 {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 28px;
  color: #6658d3;
  margin: 0 0 14px 0;
  font-weight: 600;
}
:deep(.el-descriptions-item__label),
:deep(.el-descriptions-item__content) {
  font-size: 20px !important;
  line-height: 30px !important;
  padding: 7px 10px !important;
}
.stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  margin-top: 8px;
}
.stat-item {
  text-align: center;
  padding: 10px 8px !important;
  background: linear-gradient(180deg, #f5f7ff 0%, #eef3ff 100%);
  border-radius: 12px;
  min-height: 116px;
  border: 1px solid #e4ebfb;
}
.stat-item .value {
  font-size: 42px !important;
  line-height: 46px !important;
  font-weight: bold;
  color: #667eea;
}
.stat-item .label {
  font-size: 16px !important;
  color: #55627a;
  margin-top: 6px;
}
.carbon-panel {
  margin-top: 10px;
}
.carbon-total {
  font-size: 56px;
  font-weight: 700;
  color: #667eea;
  line-height: 1.1;
}
.carbon-total-label {
  margin-top: 6px;
  font-size: 18px;
  color: #55627a;
}
.carbon-last {
  margin-top: 14px;
  font-size: 16px;
  color: #334155;
  line-height: 1.5;
}
.profile-list {
  margin-top: 8px;
  border: 1px solid #e3e8f3;
  border-radius: 10px;
  overflow: hidden;
  background: #fff;
}
.profile-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 9px 12px;
  border-bottom: 1px solid #edf1f8;
}
.profile-row:last-child {
  border-bottom: none;
}
.profile-row .k {
  min-width: 110px;
  flex: 0 0 110px;
  color: #667085;
  font-size: 16px;
  line-height: 1.5;
  white-space: nowrap;
}
.profile-row .v {
  flex: 1;
  color: #1f2937;
  font-size: 18px;
  line-height: 1.5;
  word-break: break-word;
  overflow-wrap: anywhere;
}
.profile-row .mono {
  font-family: Menlo, Consolas, monospace;
  font-size: 13px;
  letter-spacing: 0.2px;
}
.table-card {
  background: rgba(255, 255, 255, 0.98);
  border-radius: 16px;
  padding: 16px 16px 12px;
  margin-bottom: 16px;
  box-shadow: 0 10px 24px rgba(33, 56, 105, 0.08);
  border: 1px solid #e6ebf5;
  min-height: 300px;
  overflow-y: auto;
}
.table-card h3 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 28px;
  color: #6658d3;
  margin: 0 0 12px 0;
  font-weight: 600;
}
::v-deep .el-table__body-wrapper {
  overflow-x: hidden !important;
}
:deep(.el-table) {
  --el-table-row-hover-bg-color: #f6f8ff;
  border-radius: 8px;
}
:deep(.el-table th) {
  background-color: #f2f6ff !important;
  color: #1f2a44;
  font-weight: 600;
  font-size: 16px !important;
  text-align: center !important;
}
:deep(.el-table td) {
  font-size: 15px !important;
  padding: 8px 0 !important;
  text-align: center !important;
}

:deep(.el-tag) {
  font-size: 14px !important;
  padding: 2px 10px !important;
  height: 30px;
}
:deep(.el-button) {
  font-size: 14px !important;
  padding: 0 14px !important;
  border-radius: 10px !important;
}
:deep(.el-button--small) {
  font-size: 13px !important;
  padding: 0 12px !important;
}

/* 统一控件规格（第三轮） */
:deep(.el-input__inner) {
  height: 38px !important;
  line-height: 38px !important;
  font-size: 14px !important;
}

.el-select-dropdown__item {
  height: 34px !important;
  line-height: 34px !important;
  font-size: 14px !important;
}

:deep(.el-table th) {
  height: 42px !important;
  font-size: 15px !important;
  padding: 6px 0 !important;
}

:deep(.el-table td) {
  height: 42px !important;
  font-size: 14px !important;
  padding: 6px 0 !important;
}

:deep(.el-button) {
  height: 34px !important;
  line-height: 32px !important;
  font-size: 14px !important;
  padding: 0 12px !important;
}

:deep(.el-button--small) {
  height: 32px !important;
  line-height: 30px !important;
  font-size: 13px !important;
  padding: 0 10px !important;
}

@media (max-width: 1400px) {
  .card-grid {
    grid-template-columns: repeat(2, minmax(280px, 1fr));
  }
}

@media (max-width: 900px) {
  .console-page {
    padding: 18px 14px 24px;
  }
  .page-header h2 {
    font-size: 42px;
  }
  .page-header p {
    font-size: 22px;
  }
  .card-grid {
    grid-template-columns: 1fr;
  }
}
</style>

<style>
.console-chain-alert {
  width: min(1080px, 94vw) !important;
}
.console-chain-alert .el-message-box__title {
  font-size: 30px;
  font-weight: 700;
}
.console-chain-alert .el-message-box__content {
  padding-top: 12px;
}
.console-chain-alert .console-chain-popup .row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid #edf1f7;
}
.console-chain-alert .console-chain-popup .row:last-child {
  border-bottom: none;
}
.console-chain-alert .console-chain-popup .k {
  min-width: 100px;
  color: #3b475d;
  font-size: 22px;
  font-weight: 600;
}
.console-chain-alert .console-chain-popup .v {
  flex: 1;
  color: #1f2937;
  font-size: 20px;
  line-height: 1.5;
  word-break: break-all;
}
.console-chain-alert .console-chain-popup .mono {
  font-family: Menlo, Consolas, monospace;
}

.console-redeem-prompt {
  width: min(980px, 92vw) !important;
}
.console-redeem-prompt .el-message-box__title span {
  font-size: 40px;
  font-weight: 700;
}
.console-redeem-prompt .el-message-box__message p {
  font-size: 30px;
  line-height: 1.45;
  color: #334155;
}
.console-redeem-prompt .el-input__inner {
  height: 56px !important;
  line-height: 56px !important;
  font-size: 28px !important;
  border-radius: 10px !important;
}
.console-redeem-prompt .el-message-box__btns .el-button {
  min-width: 140px;
  height: 48px;
  font-size: 24px;
  border-radius: 10px;
}
</style>

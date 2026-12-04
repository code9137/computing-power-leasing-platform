<!-- eslint-disable vue/multi-word-component-names -->
<template>
  <div class="market">
    <h2>算力市场</h2>
    <div class="market-filters">
      <el-input v-model="searchQuery" placeholder="搜索设备" prefix-icon="el-icon-search" class="search-input"></el-input>
      <el-select v-model="filterType" placeholder="筛选类型" class="filter-select">
        <el-option label="全部" value="all"></el-option>
        <el-option label="H800" value="H800"></el-option>
        <el-option label="H20" value="H20"></el-option>
        <el-option label="PRO 6000" value="PRO 6000"></el-option>
      </el-select>
      <el-select v-model="filterPower" placeholder="电力类型" class="filter-select">
        <el-option label="全部" value="all"></el-option>
        <el-option label="绿电" value="green"></el-option>
        <el-option label="普通电力" value="normal"></el-option>
      </el-select>
    </div>
    <div class="device-grid">
      <el-skeleton :rows="3" animated v-if="loading"></el-skeleton>
      <div v-else v-for="device in filteredDevices" :key="device.sn" class="device-card">
        <div class="device-header">
          <h3>{{ device.model }}</h3>
          <div v-if="device.greenPower" @click="seeGreenPower" style="cursor: pointer">
            <el-tag type="success" class="power-tag">绿电</el-tag>
          </div>
          <el-tag v-else type="info" class="power-tag">普通电力</el-tag>
        </div>
        <div class="device-info">
          <p><strong>显存:</strong> {{ device.memory }}</p>
          <p><strong>算力单元:</strong> {{ device.performance }}</p>
          <p><strong>原价/时:</strong> <del>{{ device.originalPrice }}</del></p>
          <p><strong>绿电折扣:</strong> {{ device.greenDiscount || '无' }}</p>
          <p><strong>当前价格/时:</strong> <span class="current-price">{{ device.currentPrice }}</span></p>
          <p><strong>设备状态:</strong>
            <el-tag :type="device.status === 'available' ? 'success' : 'danger'" class="status-tag">
              {{ device.status === 'available' ? '可使用' : '已售罄' }}
            </el-tag>
          </p>
        </div>
        <div class="device-actions">
          <el-button type="primary" @click="purchaseDevice(device.sn)" :disabled="device.status !== 'available'">立即购买</el-button>
          <el-button @click="addToFavorites(device.sn)">收藏</el-button>
          <el-button @click="viewDeviceDetails(device.sn)">详情</el-button>
        </div>
      </div>
      <div v-if="!loading && filteredDevices.length === 0">
        <el-empty description="暂无符合条件的设备"></el-empty>
      </div>
    </div>

    <el-dialog title="扫码支付" :visible.sync="payDialog.visible" width="460px">
      <div class="pay-dialog">
        <img :src="payDialog.qrUrl" alt="pay-qr" class="qr-image" />
        <p class="pay-tip">请扫码完成支付，确认后才会提交订单上链</p>
        <div class="order-info-card">
          <div class="order-info-title">订单信息</div>
          <div class="order-info-row"><span>订单类型</span><strong>{{ payDialog.orderInfo.action }}</strong></div>
          <div class="order-info-row"><span>设备SN</span><strong>{{ payDialog.orderInfo.sn }}</strong></div>
          <div class="order-info-row"><span>设备型号</span><strong>{{ payDialog.orderInfo.model }}</strong></div>
          <div class="order-info-row"><span>购买时长</span><strong>{{ payDialog.orderInfo.hours }}</strong></div>
          <div class="order-info-row"><span>应付金额</span><strong>¥{{ payDialog.orderInfo.amount }}</strong></div>
        </div>
      </div>
      <span slot="footer">
        <el-button @click="cancelPay">取消</el-button>
        <el-button type="primary" @click="confirmPay">确认支付</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: "Market",
  data() {
    return {
      searchQuery: '',
      filterType: 'all',
      filterPower: 'all',
      devices: [],
      loading: false,
      favorites: [],
      payDialog: {
        visible: false,
        orderText: '',
        orderInfo: {},
        qrUrl: '',
        request: null
      }
    }
  },
  mounted() {
    this.favorites = JSON.parse(localStorage.getItem("marketFavorites") || "[]")
    this.loadMarketData()
  },
  computed: {
    filteredDevices() {
      return this.devices.filter(device => {
        const matchesSearch = device.model.toLowerCase().includes(this.searchQuery.toLowerCase())
        const matchesFilter = this.filterType === 'all' || device.model === this.filterType
        const matchesPower = this.filterPower === 'all' ||
          (this.filterPower === 'green' && device.greenPower) ||
          (this.filterPower === 'normal' && !device.greenPower)
        return matchesSearch && matchesFilter && matchesPower
      })
    }
  },
  methods: {
    isDialogCancel(error) {
      return error === "cancel" || error === "close" || (error && (error.action === "cancel" || error.action === "close"))
    },
    async loadMarketData() {
      this.loading = true
      try {
        const res = await this.axios.get("/lease")
        const list = Array.isArray(res.data.data) ? res.data.data : []
        this.devices = list.map((item, index) => {
          const price = Number(item.price || 0)
          const discount = Number(item.green_power || 0) > 0 ? 0.95 : 1
          return {
            id: String(index + 1),
            sn: item.sn || "",
            model: item.gpu || item.cpu || "未知型号",
            memory: item.memory || "-",
            performance: item.cpu || item.gpu || "-",
            originalPrice: `¥${price.toFixed(2)}`,
            greenDiscount: discount < 1 ? "95折" : "无",
            currentPrice: `¥${(price * discount).toFixed(2)}`,
            greenPower: Number(item.green_power || 0) > 0,
            status: String(item.onLine) === "0" ? "available" : "sold_out"
          }
        })
      } catch (error) {
        console.error("加载算力市场失败", error)
        this.$message.error("加载算力市场失败")
      } finally {
        this.loading = false
      }
    },
    purchaseDevice(sn) {
      if (this.$cookies.get("isLoggedIn") !== "true") {
        this.$message.warning("请先登录后再下单")
        this.$router.push({ path: "/login" }).catch(() => {})
        return
      }
      const device = this.devices.find(d => d.sn === sn)
      if (device && device.status === 'available') {
        const price = Math.max(0, Math.round(Number(String(device.currentPrice).replace("¥", "")) || 0))
        const payload = {
          action: "purchase",
          sn,
          model: device.model,
          hours: 1,
          unitPrice: price,
          amount: price,
          createdAt: new Date().toISOString()
        }
        const text = JSON.stringify(payload, null, 2)
        this.payDialog = {
          visible: true,
          orderText: text,
          orderInfo: {
            action: "购买",
            sn,
            model: device.model,
            hours: "1小时",
            amount: price.toFixed(2)
          },
          qrUrl: `https://api.qrserver.com/v1/create-qr-code/?size=220x220&data=${encodeURIComponent(text)}`,
          request: { sn, price }
        }
      }
    },
    confirmPay() {
      const req = this.payDialog.request
      if (!req) return
      this.axios.post('/purchase', { sn: req.sn, deviceId: req.sn, price: req.price })
        .then(res => {
          if (res.data.code === 200) {
            this.$message.success('购买成功')
            const chain = res && res.data && res.data.data ? res.data.data.chain : null
            this.showChainInfo(chain, "购买上链回执")
            this.payDialog.visible = false
            this.loadMarketData()
          } else {
            this.$message.error(res.data.message || '购买失败')
          }
        })
        .catch(error => {
          console.error('购买失败', error)
          this.$message.error('购买失败，请稍后重试')
        })
    },
    cancelPay() {
      this.payDialog.visible = false
      this.$message.info("已取消支付，订单未提交")
    },
    addToFavorites(id) {
      if (!this.favorites.includes(id)) {
        this.favorites.push(id)
      }
      localStorage.setItem("marketFavorites", JSON.stringify(this.favorites))
      this.$message.success("已加入收藏")
    },
    viewDeviceDetails(sn) {
      const device = this.devices.find(d => d.sn === sn)
      if (!device) {
        this.$message.error("设备不存在")
        return
      }
      this.$alert(
        `设备: ${device.sn}\n型号: ${device.model}\n显存: ${device.memory}\n价格: ${device.currentPrice}\n状态: ${device.status === 'available' ? '可使用' : '已售罄'}`,
        "设备详情",
        { confirmButtonText: "确定" }
      ).catch((error) => {
        if (!this.isDialogCancel(error)) {
          console.error("设备详情弹窗关闭异常", error)
        }
      })
    },
    seeGreenPower() {
      this.$router.push({ path: "/green-energy" }).catch(() => {})
    },
    showChainInfo(chain, title = "上链回执") {
      if (!chain) return
      const txHash = chain.transactionHash || "-"
      const blockHash = chain.blockHash || "-"
      const html = `
        <div class="chain-receipt-popup">
          <div class="row">
            <span class="k">交易哈希</span>
            <span class="v mono">${txHash}</span>
          </div>
          <div class="row">
            <span class="k">区块哈希</span>
            <span class="v mono">${blockHash}</span>
          </div>
        </div>
      `
      this.$alert(html, title, {
        confirmButtonText: "确定",
        dangerouslyUseHTMLString: true,
        customClass: "chain-receipt-alert"
      }).catch((error) => {
        if (!this.isDialogCancel(error)) {
          console.error("链上回执弹窗关闭异常", error)
        }
      })
    }
  }
}
</script>

<style scoped>
.market {
  width: 100%;
  padding: 8px;
  box-sizing: border-box;
}

.market h2 {
  font-size: clamp(32px, 4vw, 48px);
  font-weight: 600;
  color: #0f172a;
  margin: 0 0 14px;
}

.market-filters {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
  align-items: center;
}

.search-input {
  width: 280px !important;
}

.filter-select {
  width: 200px !important;
}

:deep(.el-input__inner) {
  height: 38px !important;
  font-size: 20px !important;
}

:deep(.el-select) {
  width: 200px !important;
}

.el-select-dropdown__item {
  font-size: 18px !important;
  height: 34px !important;
  line-height: 34px !important;
}

.power-tag,
.status-tag {
  font-size: 18px !important;
  padding: 4px 8px !important;
  line-height: 1.2 !important;
  height: auto !important;
  white-space: nowrap !important;
}

.device-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(265px, 1fr));
  gap: 14px;
  width: 100%;
}

.device-card {
  width: 100%;
  min-height: 365px;
  background: #ffffff;
  padding: 16px;
  border-radius: 14px;
  border: 1px solid #e6ebf3;
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
  box-shadow: 0 8px 22px rgba(15, 23, 42, 0.08);
}

.device-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 14px 28px rgba(15, 23, 42, 0.12);
}

.device-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  padding-bottom: 10px;
  border-bottom: 1px solid #eef2f8;
}

.device-header h3 {
  color: #1f2937;
  margin: 0;
  font-size: 24px;
  font-weight: 600;
}

.device-info {
  flex: 1;
  margin-bottom: 14px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.device-info p {
  margin: 0;
  color: #475467;
  font-size: 17px;
  line-height: 1.45;
}

.device-info del {
  color: #9aa5b5;
  font-size: 15px;
}

.current-price {
  color: #2d6cdf;
  font-weight: bold;
  font-size: 28px;
}

.device-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: auto;
}

.device-actions .el-button {
  flex: 1 1 calc(33.33% - 8px);
  min-width: 82px;
  border-radius: 8px;
  padding: 8px 8px;
  font-size: 18px;
  font-weight: 500;
  white-space: nowrap;
}

.device-actions .el-button--primary {
  background: #2d6cdf;
  border-color: #2d6cdf;
  color: white;
}

.device-actions .el-button--default {
  background: #f5f7fc;
  border: 1px solid #dce4f2;
  color: #344054;
}

.pay-dialog {
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: center;
}

.qr-image {
  width: 188px;
  height: 188px;
  border-radius: 8px;
  border: 1px solid #dce4f2;
}

.pay-tip {
  color: #667085;
  font-size: 15px;
  margin: 0;
}
.order-info-card {
  width: 100%;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 10px 12px;
  background: #f8fafc;
}
.order-info-title {
  font-weight: 600;
  margin-bottom: 8px;
  color: #334155;
}
.order-info-row {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
  font-size: 13px;
  color: #475569;
}
.order-info-row:last-child {
  margin-bottom: 0;
}

@media (min-width: 1600px) {
  .device-grid {
    grid-template-columns: repeat(4, minmax(300px, 1fr));
    gap: 16px;
  }

  .device-card {
    min-height: 420px;
    padding: 20px;
  }
}

@media (min-width: 2400px) {
  .market-filters {
    gap: 14px;
  }

  .search-input {
    width: 340px !important;
  }

  .filter-select,
  :deep(.el-select) {
    width: 250px !important;
  }

  .device-grid {
    grid-template-columns: repeat(5, minmax(320px, 1fr));
    gap: 20px;
  }

  .device-card {
    min-height: 470px;
    padding: 22px;
  }
}

@media (max-width: 900px) {
  .search-input,
  .filter-select,
  :deep(.el-select) {
    width: 100% !important;
  }

  :deep(.el-input__inner),
  .el-select-dropdown__item,
  .device-info p,
  .device-actions .el-button {
    font-size: 14px !important;
  }

  .device-header h3 {
    font-size: 20px;
  }
}

/* 统一控件规格（第三轮） */
:deep(.el-input__inner) {
  height: 40px !important;
  line-height: 40px !important;
  font-size: 15px !important;
}

.el-select-dropdown__item {
  height: 34px !important;
  line-height: 34px !important;
  font-size: 14px !important;
}

:deep(.el-button) {
  height: 36px !important;
  line-height: 34px !important;
  font-size: 14px !important;
  padding: 0 12px !important;
}

:deep(.el-button--small) {
  height: 32px !important;
  line-height: 30px !important;
  font-size: 13px !important;
  padding: 0 10px !important;
}
</style>

<style>
.chain-receipt-alert {
  width: 760px;
}

.chain-receipt-alert .el-message-box__content {
  max-height: 65vh;
  overflow: auto;
}

.chain-receipt-alert .chain-receipt-popup {
  border: 1px solid #e6ebf3;
  border-radius: 10px;
  background: #fff;
}

.chain-receipt-alert .chain-receipt-popup .row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px 14px;
  border-bottom: 1px dashed #e6ebf3;
}

.chain-receipt-alert .chain-receipt-popup .row:last-child {
  border-bottom: none;
}

.chain-receipt-alert .chain-receipt-popup .k {
  min-width: 88px;
  flex: 0 0 88px;
  color: #64748b;
  font-size: 20px;
  line-height: 1.6;
}

.chain-receipt-alert .chain-receipt-popup .v {
  flex: 1;
  color: #0f172a;
  font-size: 22px;
  line-height: 1.6;
  word-break: break-all;
}

.chain-receipt-alert .chain-receipt-popup .mono {
  font-family: Menlo, Consolas, monospace;
}

.chain-receipt-alert .el-message-box__title {
  font-size: 28px;
  line-height: 1.3;
}
</style>

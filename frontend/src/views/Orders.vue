<!-- eslint-disable vue/multi-word-component-names -->
<template>
  <div class="orders-page">
    <div class="page-header">
      <h2>订单管理</h2>
      <div class="filter-box">
        <el-input v-model="searchKey" clearable placeholder="搜索订单ID/设备SN" prefix-icon="el-icon-search" />
        <el-select v-model="statusFilter" placeholder="筛选订单状态" popper-class="orders-filter-popper">
          <el-option label="全部" value="all"></el-option>
          <el-option label="进行中" value="processing"></el-option>
          <el-option label="已完成" value="completed"></el-option>
        </el-select>
        <el-select v-model="sortBy" placeholder="排序方式" popper-class="orders-filter-popper">
          <el-option label="按创建时间(新→旧)" value="time_desc"></el-option>
          <el-option label="按创建时间(旧→新)" value="time_asc"></el-option>
          <el-option label="按金额(高→低)" value="price_desc"></el-option>
          <el-option label="按金额(低→高)" value="price_asc"></el-option>
        </el-select>
      </div>
    </div>
    <div class="summary-row">
      <div class="summary-item">
        <div class="label">订单总数</div>
        <div class="value">{{ orders.length }}</div>
      </div>
      <div class="summary-item">
        <div class="label">进行中</div>
        <div class="value">{{ processingCount }}</div>
      </div>
      <div class="summary-item">
        <div class="label">已完成</div>
        <div class="value">{{ completedCount }}</div>
      </div>
      <div class="summary-item">
        <div class="label">总消费</div>
        <div class="value">¥{{ totalAmount.toFixed(2) }}</div>
      </div>
    </div>
    <div class="table-container">
      <el-table :data="pagedOrders" border stripe>
        <el-table-column prop="id" label="订单ID" width="70" align="center" />
        <el-table-column prop="device" label="设备" width="90" align="center" />
        <el-table-column prop="amount" label="金额" width="60" align="center" />
        <el-table-column prop="priceDetail" label="价格详情" min-width="125" align="center" class-name="col-price-detail" />
        <el-table-column prop="duration" label="时长" width="32" align="center" />
        <el-table-column prop="status" label="订单状态" align="center" class-name="col-status">
          <template slot-scope="scope">
            <el-tag :type="getStatusType(scope.row.status)">
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="105" align="center" />
        <el-table-column prop="greenPower" label="绿电" width="44" align="center" class-name="col-green">
          <template slot-scope="scope">
            <el-tag type="success" v-if="scope.row.greenPower">是</el-tag>
            <el-tag type="info" v-else>否</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center">
          <template slot-scope="scope">
            <div class="order-actions" :class="{ single: scope.row.status !== 'processing' }">
              <el-button class="btn-view" size="small" @click="viewOrderDetails(scope.row.id)">查看详情</el-button>
              <el-button
                v-if="scope.row.status === 'processing'"
                class="btn-renew"
                size="small"
                type="primary"
                @click="openRenewDialog(scope.row)"
              >
                续订
              </el-button>
              <el-button
                v-if="scope.row.status === 'processing'"
                class="btn-complete"
                size="small"
                type="danger"
                @click="cancelOrder(scope.row)"
              >
                确认完成
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="pagedOrders.length === 0" description="暂无订单数据"></el-empty>
      <div class="pager">
        <el-pagination
          background
          layout="total, prev, pager, next, sizes"
          :total="sortedOrders.length"
          :current-page.sync="pageNo"
          :page-size.sync="pageSize"
          :page-sizes="[5, 10, 20, 50]"
        />
      </div>
    </div>

    <el-dialog title="续订订单" :visible.sync="renewDialog.visible" width="460px">
      <el-form label-width="120px">
        <el-form-item label="设备SN">
          <span>{{ renewDialog.row ? renewDialog.row.sn : '-' }}</span>
        </el-form-item>
        <el-form-item label="当前总价">
          <span>¥{{ renewDialog.currentTotal.toFixed(2) }}</span>
        </el-form-item>
        <el-form-item label="参考单价">
          <span>¥{{ renewDialog.unitPrice.toFixed(2) }}/小时</span>
        </el-form-item>
        <el-form-item label="续订时长">
          <el-input-number v-model="renewDialog.hours" :min="1" :step="1" :precision="0" />
          <span style="margin-left:8px;">小时（最低1小时，无上限）</span>
        </el-form-item>
        <el-form-item label="续订应付">
          <span>¥{{ renewAmount.toFixed(2) }}</span>
        </el-form-item>
        <el-form-item label="续订后总价">
          <span>¥{{ (renewDialog.currentTotal + renewAmount).toFixed(2) }}</span>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="renewDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="openRenewPayDialog">去支付</el-button>
      </span>
    </el-dialog>

    <el-dialog title="扫码支付" :visible.sync="payDialog.visible" width="460px">
      <div class="pay-dialog">
        <img :src="payDialog.qrUrl" alt="renew-pay-qr" class="qr-image" />
        <p class="pay-tip">请扫码完成支付，确认后才会提交续订上链</p>
        <div class="order-info-card">
          <div class="order-info-title">订单信息</div>
          <div class="order-info-row"><span>订单类型</span><strong>{{ payDialog.orderInfo.action }}</strong></div>
          <div class="order-info-row"><span>设备SN</span><strong>{{ payDialog.orderInfo.sn }}</strong></div>
          <div class="order-info-row"><span>续订时长</span><strong>{{ payDialog.orderInfo.hours }}</strong></div>
          <div class="order-info-row"><span>单价</span><strong>¥{{ payDialog.orderInfo.unitPrice }}/小时</strong></div>
          <div class="order-info-row"><span>应付金额</span><strong>¥{{ payDialog.orderInfo.amount }}</strong></div>
        </div>
      </div>
      <span slot="footer">
        <el-button @click="cancelRenewPay">取消</el-button>
        <el-button type="primary" @click="confirmRenew">确认支付</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: "Orders",
  data() {
    return {
      statusFilter: 'all',
      searchKey: '',
      sortBy: 'time_desc',
      pageNo: 1,
      pageSize: 10,
      orders: [],
      renewDialog: {
        visible: false,
        row: null,
        hours: 1,
        unitPrice: 0,
        currentTotal: 0
      },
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
    this.loadOrders()
  },
  computed: {
    filteredOrders() {
      const key = String(this.searchKey || '').trim().toLowerCase()
      return this.orders.filter(order => {
        const statusPass = this.statusFilter === 'all' || order.status === this.statusFilter
        if (!statusPass) return false
        if (!key) return true
        return String(order.id).toLowerCase().includes(key) || String(order.sn).toLowerCase().includes(key)
      })
    },
    sortedOrders() {
      const list = [...this.filteredOrders]
      const byTime = (a, b) => Number(a.startTime || 0) - Number(b.startTime || 0)
      const byPrice = (a, b) => Number(a.rawPrice || 0) - Number(b.rawPrice || 0)
      switch (this.sortBy) {
        case 'time_asc':
          return list.sort((a, b) => byTime(a, b))
        case 'price_desc':
          return list.sort((a, b) => byPrice(b, a))
        case 'price_asc':
          return list.sort((a, b) => byPrice(a, b))
        default:
          return list.sort((a, b) => byTime(b, a))
      }
    },
    pagedOrders() {
      const start = (this.pageNo - 1) * this.pageSize
      return this.sortedOrders.slice(start, start + this.pageSize)
    },
    renewAmount() {
      const unitPrice = Number(this.renewDialog.unitPrice || 0)
      const hours = Math.max(1, Number(this.renewDialog.hours || 1))
      return Number((unitPrice * hours).toFixed(2))
    },
    processingCount() {
      return this.orders.filter(v => v.status === 'processing').length
    },
    completedCount() {
      return this.orders.filter(v => v.status === 'completed').length
    },
    totalAmount() {
      return this.orders.reduce((sum, v) => sum + Number(v.rawPrice || 0), 0)
    }
  },
  watch: {
    statusFilter() { this.pageNo = 1 },
    searchKey() { this.pageNo = 1 },
    sortBy() { this.pageNo = 1 }
  },
  methods: {
    isDialogCancel(error) {
      return error === "cancel" || error === "close" || (error && (error.action === "cancel" || error.action === "close"))
    },
    showChainInfo(chain, title = "上链回执") {
      if (!chain) return
      const blockHeight = chain.blockHeight || chain.blockNumber || "-"
      const html = `
        <div class="orders-chain-popup">
          <div class="row"><span class="k">交易哈希</span><span class="v mono">${chain.transactionHash || "-"}</span></div>
          <div class="row"><span class="k">区块高度</span><span class="v">${blockHeight}</span></div>
          <div class="row"><span class="k">区块哈希</span><span class="v mono">${chain.blockHash || "-"}</span></div>
        </div>
      `
      this.$alert(html, title, {
        confirmButtonText: "确定",
        dangerouslyUseHTMLString: true,
        customClass: "orders-chain-alert"
      }).catch((error) => {
        if (!this.isDialogCancel(error)) {
          console.error("链上回执弹窗关闭异常", error)
        }
      })
    },
    formatDate(ts) {
      if (!ts) return '-'
      const d = new Date(Number(ts))
      if (Number.isNaN(d.getTime())) return '-'
      return `${d.getFullYear()}-${`${d.getMonth() + 1}`.padStart(2, '0')}-${`${d.getDate()}`.padStart(2, '0')}`
    },
    formatDuration(start, end) {
      if (!start || !end) return '-'
      const hours = Math.max(1, Math.round((Number(end) - Number(start)) / 3600000))
      return `${hours}小时`
    },
    calcDurationHours(start, end) {
      if (!start || !end) return 1
      return Math.max(1, Math.round((Number(end) - Number(start)) / 3600000))
    },
    async loadOrders() {
      try {
        const [currentRes, historyRes, leaseRes] = await Promise.all([
          this.axios.get('/purchase/current'),
          this.axios.get('/purchase/history'),
          this.axios.get('/lease')
        ])

        const currentData = Array.isArray(currentRes.data.data) ? currentRes.data.data : []
        const historyData = Array.isArray(historyRes.data.data) ? historyRes.data.data : []
        const leaseData = Array.isArray(leaseRes.data.data) ? leaseRes.data.data : []
        const leaseMap = leaseData.reduce((acc, it) => {
          if (it && it.sn) acc[it.sn] = it
          return acc
        }, {})

        const processingOrders = currentData.map((item, index) => ({
          id: `R-${item.lease || index + 1}`,
          sn: item.lease || "-",
          device: item.lease || '-',
          amount: `¥${item.price || 0}`,
          rawPrice: Number(item.price || 0),
          startTime: Number(item.time || 0),
          endTime: Number(item.end_time || 0),
          duration: this.formatDuration(item.time, item.end_time),
          durationHours: this.calcDurationHours(item.time, item.end_time),
          unitPrice: Number(item.price || 0) / this.calcDurationHours(item.time, item.end_time),
          priceDetail: `当前总价 ¥${Number(item.price || 0).toFixed(2)}`,
          status: 'processing',
          createdAt: this.formatDate(item.time),
          greenPower: Number((leaseMap[item.lease] || {}).green_power || 0) > 0
        }))

        const processingKeys = new Set(
          processingOrders.map(o => `${o.sn}|${Number(o.startTime || 0)}|${Number(o.endTime || 0)}|${Number(o.rawPrice || 0)}`)
        )

        const completedOrders = historyData.map((item, index) => ({
          id: item.id || `H-${index + 1}`,
          sn: item.sn || "-",
          device: item.sn || '-',
          amount: `¥${item.price || 0}`,
          rawPrice: Number(item.price || 0),
          startTime: Number(item.start_time || 0),
          endTime: Number(item.end_time || 0),
          duration: this.formatDuration(item.start_time, item.end_time),
          durationHours: this.calcDurationHours(item.start_time, item.end_time),
          unitPrice: Number(item.price || 0) / this.calcDurationHours(item.start_time, item.end_time),
          priceDetail: `订单总价 ¥${Number(item.price || 0).toFixed(2)}`,
          status: 'completed',
          createdAt: this.formatDate(item.start_time),
          greenPower: Number((leaseMap[item.sn] || {}).green_power || 0) > 0
        })).filter(o => {
          const key = `${o.sn}|${Number(o.startTime || 0)}|${Number(o.endTime || 0)}|${Number(o.rawPrice || 0)}`
          return !processingKeys.has(key)
        })

        this.orders = [...processingOrders, ...completedOrders]
      } catch (error) {
        console.error('加载订单失败', error)
        this.$message.error('加载订单失败')
      }
    },
    getStatusType(status) {
      switch (status) {
        case 'processing': return 'warning'
        case 'completed': return 'success'
        default: return ''
      }
    },
    getStatusText(status) {
      switch (status) {
        case 'processing': return '进行中'
        case 'completed': return '已完成'
        default: return status
      }
    },
    viewOrderDetails(id) {
      if (String(id).startsWith("R-")) {
        this.$message.info("进行中的订单暂无溯源报告，请先完成订单")
        return
      }
      this.$router.push({ path: "/green-energy", query: { orderId: id } }).catch(() => {})
    },
    openRenewDialog(row) {
      const unitPrice = Number(row.unitPrice || 0)
      this.renewDialog = {
        visible: true,
        row,
        hours: 1,
        unitPrice: Number(unitPrice.toFixed(2)),
        currentTotal: Number(row.rawPrice || 0)
      }
    },
    openRenewPayDialog() {
      const row = this.renewDialog.row
      if (!row) return
      const hours = Math.max(1, Number(this.renewDialog.hours || 1))
      const base = Number(row.endTime || Date.now())
      const nextEnd = Math.max(base, Date.now()) + hours * 3600 * 1000
      const renewPrice = Math.max(0, Math.round(this.renewAmount))
      const payload = {
        action: "renew",
        sn: row.sn,
        hours,
        unitPrice: Number(this.renewDialog.unitPrice || 0),
        amount: renewPrice,
        currentTotal: Number(this.renewDialog.currentTotal || 0),
        nextTotal: Number(this.renewDialog.currentTotal || 0) + renewPrice,
        createdAt: new Date().toISOString()
      }
      const text = JSON.stringify(payload, null, 2)
      this.payDialog = {
        visible: true,
        orderText: text,
        orderInfo: {
          action: "续订",
          sn: row.sn,
          hours: `${hours}小时`,
          unitPrice: Number(this.renewDialog.unitPrice || 0).toFixed(2),
          amount: renewPrice.toFixed(2)
        },
        qrUrl: `https://api.qrserver.com/v1/create-qr-code/?size=220x220&data=${encodeURIComponent(text)}`,
        request: { row, hours, nextEnd, renewPrice }
      }
    },
    async confirmRenew() {
      const req = this.payDialog.request
      if (!req) return
      const { row, hours, nextEnd, renewPrice } = req
      try {
        const res = await this.axios.post('/purchase/renew', {
          sn: row.sn,
          deviceId: row.sn,
          endTime: nextEnd,
          price: renewPrice
        })
        if (res.data.code === 200) {
          this.$message.success(`订单 ${row.id} 已续订${hours}小时，续订费用 ¥${renewPrice}`)
          const chain = res && res.data && res.data.data ? res.data.data.chain : null
          this.showChainInfo(chain, "续订上链回执")
          this.payDialog.visible = false
          this.renewDialog.visible = false
          this.loadOrders()
        } else {
          this.$message.error(res.data.message || '续订失败')
        }
      } catch (error) {
        console.error('续订失败', error)
        this.$message.error('续订失败')
      }
    },
    cancelRenewPay() {
      this.payDialog.visible = false
      this.$message.info("已取消支付，续订未提交")
    },
    async cancelOrder(row) {
      try {
        await this.$confirm("确认将该订单标记为完成？该操作不会退款。", "确认完成", {
          confirmButtonText: "确认完成",
          cancelButtonText: "取消",
          type: "warning"
        })
        const res = await this.axios.post('/purchase/end', {
          sn: row.sn,
          deviceId: row.sn
        })
        if (res.data.code === 200) {
          this.$message.success(`订单 ${row.id} 已完成（不退款）`)
          this.loadOrders()
        } else {
          this.$message.error(res.data.message || '确认完成失败')
        }
      } catch (error) {
        if (!(error === "cancel" || error === "close")) {
          console.error('确认完成失败', error)
          this.$message.error('确认完成失败')
        }
      }
    }
  }
}
</script>

<style scoped>
.orders-page {
  width: 100%;
  padding: 8px;
  box-sizing: border-box;
}
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
  gap: 12px;
  flex-wrap: wrap;
}
.page-header h2 {
  font-size: clamp(32px, 4vw, 48px);
  font-weight: 600;
  color: #0f172a;
  margin: 0;
}
.filter-box {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  align-items: center;
}
:deep(.filter-box .el-select .el-input__inner) {
  font-size: 24px !important;
  height: 46px !important;
  line-height: 46px !important;
}
:deep(.el-select) {
  width: 220px !important;
}
.filter-box :deep(.el-input) {
  width: 220px !important;
}
.summary-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(120px, 1fr));
  gap: 10px;
  margin-bottom: 12px;
}
.summary-item {
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  padding: 10px 12px;
}
.summary-item .label {
  font-size: 12px;
  color: #64748b;
}
.summary-item .value {
  margin-top: 4px;
  font-size: 18px;
  color: #0f172a;
  font-weight: 600;
}
:deep(.el-input__inner) {
  height: 38px !important;
  font-size: 20px !important;
}
.el-select-dropdown__item {
  font-size: 18px !important;
  height: 34px !important;
  line-height: 34px !important;
}

.table-container {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 12px;
  padding: 12px;
  box-shadow: 0 8px 20px rgba(20, 30, 74, 0.12);
}
.pager {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}
.order-actions {
  width: 158px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}
.order-actions.single {
  width: 100px;
  grid-template-columns: 1fr;
}
.order-actions .btn-complete {
  grid-column: 1 / -1;
}
:deep(.el-table) {
  --el-table-row-hover-bg-color: #f8f9ff;
  border-radius: 8px;
}
:deep(.el-table th) {
  background-color: #f5f7fa !important;
  color: black;
  font-weight: 600;
  font-size: 20px !important;
}
:deep(.el-table td) {
  font-size: 19px !important;
  padding: 9px 0 !important;
}
:deep(.el-tag) {
  font-size: 16px !important;
  padding: 2px 8px !important;
  height: 24px;
}
/* 状态/绿电两列标签上移并垂直居中 */
:deep(td.col-status .cell),
:deep(td.col-green .cell) {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding-top: 0 !important;
  padding-bottom: 0 !important;
}
:deep(td.col-status .el-tag),
:deep(td.col-green .el-tag) {
  height: 30px !important;
  line-height: 28px !important;
  padding: 0 12px !important;
  transform: translateY(-2px);
}
:deep(.el-button) {
  font-size: 17px !important;
  padding: 6px 10px !important;
}
:deep(.el-button--small) {
  font-size: 16px !important;
  padding: 5px 8px !important;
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
  border: 1px solid #ddd;
}
.pay-tip {
  color: #666;
  font-size: 17px;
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
  .table-container {
    padding: 16px;
  }

  :deep(.el-table th) {
    font-size: 21px !important;
  }

  :deep(.el-table td) {
    font-size: 20px !important;
  }
}

@media (min-width: 2400px) {
  .orders-page {
    padding: 14px;
  }

  .table-container {
    padding: 22px;
  }

  :deep(.el-table th) {
    font-size: 24px !important;
  }

  :deep(.el-table td) {
    font-size: 23px !important;
    padding: 11px 0 !important;
  }

  :deep(.el-button) {
    font-size: 19px !important;
  }
}

@media (max-width: 900px) {
  .filter-box,
  :deep(.el-select),
  .filter-box :deep(.el-input) {
    width: 100% !important;
  }
  .summary-row {
    grid-template-columns: repeat(2, minmax(120px, 1fr));
  }

  .table-container {
    padding: 8px;
  }

  :deep(.el-table th),
  :deep(.el-table td) {
    font-size: 13px !important;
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

:deep(.el-table th) {
  height: 44px !important;
  font-size: 15px !important;
  padding: 6px 0 !important;
}

:deep(.el-table td) {
  height: 44px !important;
  font-size: 14px !important;
  padding: 6px 4px !important;
}
:deep(.el-table .col-price-detail) {
  padding-left: 2px !important;
  padding-right: 2px !important;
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
.orders-chain-alert {
  width: 760px;
}
.orders-chain-alert .el-message-box__content {
  max-height: 68vh;
  overflow: auto;
}
.orders-chain-alert .orders-chain-popup {
  border: 1px solid #e6ebf3;
  border-radius: 10px;
  background: #fff;
}
.orders-chain-alert .orders-chain-popup .row {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  padding: 12px 14px;
  border-bottom: 1px dashed #e6ebf3;
}
.orders-chain-alert .orders-chain-popup .row:last-child {
  border-bottom: none;
}
.orders-chain-alert .orders-chain-popup .k {
  min-width: 92px;
  flex: 0 0 92px;
  color: #64748b;
  font-size: 32px;
  line-height: 1.6;
}
.orders-chain-alert .orders-chain-popup .v {
  flex: 1;
  color: #0f172a;
  font-size: 36px;
  line-height: 1.6;
  word-break: break-all;
}
.orders-chain-alert .orders-chain-popup .mono {
  font-family: Menlo, Consolas, monospace;
}
.orders-chain-alert .el-message-box__title {
  font-size: 40px;
  line-height: 1.3;
}
</style>

<style>
.orders-filter-popper .el-select-dropdown__item {
  font-size: 22px !important;
  line-height: 46px !important;
  height: 46px !important;
}
</style>

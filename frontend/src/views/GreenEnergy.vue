<!-- eslint-disable vue/multi-word-component-names -->
<template>
  <div class="green-power-page">
    <div class="page-container">
      <!-- 标题 -->
      <div class="page-header">
        <h2>绿电溯源与绿色凭证</h2>
        <p>Green Power Trace · Carbon Footprint · Green Certificate</p>
      </div>

      <!-- 公共查询栏 -->
      <div class="search-bar">
        <el-form :model="queryForm" :rules="queryRules" ref="queryRef" label-width="60px" class="query-form">
          <el-form-item label="订单ID" prop="orderId">
            <div class="input-group">
              <el-input
                v-model="queryForm.orderId"
                placeholder="请输入订单ID"
                style="width:160px;"
                clearable
              />
              <el-button type="primary" style="margin-left:10px" @click="onSearch">查询</el-button>
            </div>
          </el-form-item>
        </el-form>
      </div>

      <!-- 标签页 -->
      <el-tabs v-model="activeTab" class="custom-tabs">
        <!-- 1. 绿电溯源 -->
        <el-tab-pane label="绿电溯源" name="trace">
          <div class="panel">
            <div v-if="!dataLoaded" class="empty-tip">请输入订单号并点击查询</div>
            <div v-else class="result-card">
              <el-descriptions border :column="1" size="small">
                <el-descriptions-item label="订单ID">{{ traceInfo.orderId }}</el-descriptions-item>
                <el-descriptions-item label="电力类型">{{ traceInfo.type }}</el-descriptions-item>
                <el-descriptions-item label="发电设备">{{ traceInfo.device }}</el-descriptions-item>
                <el-descriptions-item label="设备SN码">{{ traceInfo.deviceSN }}</el-descriptions-item>
                <el-descriptions-item label="绿电占比">{{ traceInfo.greenPercentage }}</el-descriptions-item>
                <el-descriptions-item label="交易哈希">{{ traceInfo.txHash || '-' }}</el-descriptions-item>
                <el-descriptions-item label="区块哈希">{{ traceInfo.blockHash || '-' }}</el-descriptions-item>
                <el-descriptions-item label="上链状态">{{ traceInfo.onChainStatus || '-' }}</el-descriptions-item>
              </el-descriptions>
            </div>
          </div>
        </el-tab-pane>

        <!-- 2. 碳足迹报告 -->
        <el-tab-pane label="碳足迹报告" name="carbon">
          <div class="panel">
            <div v-if="!dataLoaded" class="empty-tip">请输入订单号并点击查询</div>
            <div v-else class="result-card">
              <el-descriptions border :column="1" size="small">
                <el-descriptions-item label="订单ID">{{ carbonInfo.orderId }}</el-descriptions-item>
                <el-descriptions-item label="使用设备">{{ carbonInfo.device }}</el-descriptions-item>
                <el-descriptions-item label="使用时长">{{ carbonInfo.duration }}</el-descriptions-item>
                <el-descriptions-item label="碳排放量">{{ carbonInfo.emission }}</el-descriptions-item>
                <el-descriptions-item label="碳减排量">{{ carbonInfo.reduction }}</el-descriptions-item>
                <el-descriptions-item label="报告日期">{{ carbonInfo.date }}</el-descriptions-item>
              </el-descriptions>
            </div>
          </div>
        </el-tab-pane>

        <!-- 3. 绿色凭证 -->
        <el-tab-pane label="绿色凭证" name="cert">
          <div class="panel">
            <div v-if="!dataLoaded" class="empty-tip">请输入订单号并点击查询</div>
            <div v-else class="result-card">
              <el-descriptions border :column="1" size="small">
                <el-descriptions-item label="凭证ID">{{ certInfo.id }}</el-descriptions-item>
                <el-descriptions-item label="订单ID">{{ certInfo.orderId }}</el-descriptions-item>
                <el-descriptions-item label="使用设备">{{ certInfo.device }}</el-descriptions-item>
                <el-descriptions-item label="绿电使用量">{{ certInfo.greenPowerUsage }}</el-descriptions-item>
                <el-descriptions-item label="交易哈希">{{ certInfo.txHash || '-' }}</el-descriptions-item>
                <el-descriptions-item label="区块哈希">{{ certInfo.blockHash || '-' }}</el-descriptions-item>
                <el-descriptions-item label="上链状态">{{ certInfo.onChainStatus || '-' }}</el-descriptions-item>
              </el-descriptions>
              <el-button type="success" style="margin-top:18px;width:100%" @click="download">
                <i class="el-icon-download"></i> 下载凭证
              </el-button>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script>
export default {
  name: "GreenEnergyTrace",
  data() {
    return {
      activeTab: "trace",
      queryForm: { orderId: "" },
      queryRules: {
        orderId: [{ required: true, message: "请输入订单ID", trigger: "blur" }],
      },
      dataLoaded: false,
      traceInfo: {},
      carbonInfo: {},
      certInfo: {},
    };
  },
  mounted() {
    const orderId = this.$route.query.orderId
    if (orderId) {
      this.queryForm.orderId = String(orderId)
      this.onSearch()
    }
  },
  methods: {
    async onSearch() {
      this.$refs.queryRef.validate(async (valid) => {
        if (!valid) return;
        const id = Number(this.queryForm.orderId);
        if (Number.isNaN(id)) {
          this.$message.error("订单ID必须是数字")
          return
        }
        try {
          const res = await this.axios.get(`/trace/order/${id}`)
          if (res.data.code !== 200) {
            this.$message.error(res.data.message || "查询失败")
            return
          }
          const data = res.data.data || {}
          this.traceInfo = data.traceInfo || {}
          this.carbonInfo = data.carbonInfo || {}
          this.certInfo = data.certInfo || {}
          this.dataLoaded = true
          this.$message.success("数据查询成功")
        } catch (error) {
          console.error("绿电溯源查询失败", error)
          this.$message.error("查询失败")
        }
      });
    },
    async download() {
      const id = Number(this.queryForm.orderId)
      if (Number.isNaN(id)) {
        this.$message.error("订单ID不合法")
        return
      }
      try {
        const res = await this.axios.get(`/trace/order/${id}/certificate`)
        if (res.data.code !== 200) {
          this.$message.error(res.data.message || "下载失败")
          return
        }
        const payload = res.data.data || {}
        const content = JSON.stringify(payload, null, 2)
        const blob = new Blob([content], { type: "application/json;charset=utf-8" })
        const url = window.URL.createObjectURL(blob)
        const link = document.createElement("a")
        link.href = url
        link.download = `green-certificate-${id}.json`
        document.body.appendChild(link)
        link.click()
        document.body.removeChild(link)
        window.URL.revokeObjectURL(url)
        this.$message.success("凭证下载完成")
      } catch (error) {
        console.error("下载凭证失败", error)
        this.$message.error("下载失败")
      }
    },
  },
};
</script>

<style scoped>
/* 全局统一样式 - 与算力/绿电供应端完全同步 */
.green-power-page {
  display: flex;
  flex-direction: column;
  gap: 30px;
  color: #1f2937;
  min-height: 100vh;
  padding: 30px 20px;
  background: #f3f5f9;
}
.page-container {
  max-width: 1400px;
  margin: 0 auto;
  width: 100%;
}

/* 标题渐变动画 */
.page-header {
  text-align: center;
  margin-bottom: 20px;
}
.page-header h2 {
  font-size: 32px;
  font-weight: 600;
  color: #1f2937;
  animation: fadeIn 0.8s ease-out;
  margin: 0 0 8px 0;
}
.page-header p {
  font-size: 14px;
  color: #5b6472;
  margin: 0;
}

/* 查询栏样式 */
.search-bar {
  margin-bottom: 20px;
}
:deep(.query-form .el-form-item__label) {
  color: #394252 !important;
}
.input-group {
  display: flex;
  align-items: center;
}

/* 标签页统一样式 */
.custom-tabs {
  border-radius: 20px;
  padding: 10px;
  background: #fff !important;
  border: none;
}
:deep(.el-tabs__header) {
  background: #f6f8fc;
  border-radius: 12px;
  padding: 16px 6px;
  margin-bottom: 18px;
  border: 1px solid #e6ebf3;
}
:deep(.el-tabs__item) {
  color: #5b6472;
  border-radius: 7px;
  margin: 0 4px;
  height: 34px;
  line-height: 34px;
  padding: 0 14px;
  font-size: 13px;
}
:deep(#tab-trace) {
  transform: translateY(-5px);
}
:deep(#tab-carbon) {
  transform: translateY(-5px);
}
:deep(#tab-cert) {
  transform: translateY(-5px);
}
:deep(.el-tabs__item.is-active) {
  color: #1f56b2;
  background: #fff;
  font-weight: 500;
}
:deep(.el-tabs__active-bar) {
  display: none;
}

/* 内容面板 - 毛玻璃+动画 统一 */
.panel {
  padding: 20px;
  background: #ffffff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.08);
  border: 1px solid #e6ebf3;
  animation: fadeInUp 0.6s ease-out;
  min-height: 400px;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 空状态提示 */
.empty-tip {
  color: #667085;
  font-size: 14px;
}

/* 结果卡片 - 统一样式 */
.result-card {
  width: 100%;
  max-width: 500px;
  padding: 24px;
  background: #fff;
  border-radius: 12px;
  border: 1px solid #e6ebf3;
  transition: all 0.3s ease;
  color: #1f2937;
}
.result-card:hover {
  box-shadow: 0 10px 22px rgba(15, 23, 42, 0.1);
  background: #fff;
}

/* 描述列表文字颜色 */
:deep(.el-descriptions__item),
:deep(.el-descriptions__label) {
  color: #1f2937 !important;
}

/* 核心动画 */
@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}
@keyframes fadeInUp {
  from { opacity: 0; transform: translateY(30px); }
  to { opacity: 1; transform: translateY(0); }
}

/* 响应式适配 */
@media (max-width: 768px) {
  .panel { padding: 16px; }
  .page-header h2 { font-size: 24px; }
  .result-card { padding: 16px; }
}
</style>

<template>
  <div class="green-market">
    <div class="head">
      <h2>绿色电力市场</h2>
      <el-button type="primary" @click="loadGreenData">刷新</el-button>
    </div>
    <el-alert
      v-if="marketNotice"
      :title="marketNotice"
      type="info"
      :closable="false"
      show-icon
      class="compat-alert"
    />
    <el-table :data="certRows" stripe border>
      <el-table-column prop="id" label="绿证ID" align="center"></el-table-column>
      <el-table-column prop="type" label="发电类型" align="center"></el-table-column>
      <el-table-column prop="period" label="发电周期" align="center"></el-table-column>
      <el-table-column prop="power" label="发电量" align="center"></el-table-column>
      <el-table-column prop="availableCount" label="可售份额" align="center" width="120"></el-table-column>
      <el-table-column label="操作" align="center" width="240">
        <template slot-scope="scope">
          <el-input-number v-model="scope.row.amount" :min="1" :max="Math.max(1, Number(scope.row.availableCount || 1))" size="mini"></el-input-number>
          <el-button size="small" type="success" @click="buyCert(scope.row)">购买</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script>
export default {
  name: "GreenPowerMarket",
  data() {
    return {
      certRows: [],
      marketNotice: ""
    }
  },
  mounted() {
    this.loadGreenData()
  },
  methods: {
    bytes32Base64ToId(text) {
      try {
        if (!text || typeof text !== "string") return ""
        const normalized = text.trim()
        if (!normalized) return ""
        const decoded = atob(normalized)
        return decoded.replace(/\u0000/g, "").trim()
      } catch (e) {
        return ""
      }
    },
    normalizeChainIds(rawList) {
      const ids = []
      const pushId = (v) => {
        const id = String(v || "").trim()
        if (id && id !== "-" && !ids.includes(id)) ids.push(id)
      }
      rawList.forEach((item) => {
        if (item == null) return
        if (typeof item === "object" && !Array.isArray(item)) {
          pushId(item.id || item.certId)
          return
        }
        const txt = String(item).trim()
        if (!txt) return
        if (/^\d+$/.test(txt)) {
          pushId(txt)
          return
        }
        if (txt.startsWith("[") && txt.endsWith("]")) {
          try {
            const arr = JSON.parse(txt)
            if (Array.isArray(arr)) {
              arr.forEach((v) => {
                const s = String(v || "").trim()
                if (!s) return
                if (/^\d+$/.test(s)) pushId(s)
                else pushId(this.bytes32Base64ToId(s))
              })
            }
          } catch (e) {
            // ignore malformed chain payload
          }
          return
        }
        pushId(this.bytes32Base64ToId(txt))
      })
      return ids
    },
    mapDbRow(item) {
      return {
        id: String(item.id || item.certId || "-"),
        type: item.power_type || item.type || item.powerType || "未知",
        period: `${item.time_start || item.generateStartTime || "-"} ~ ${item.time_end || item.generateEndTime || "-"}`,
        power: item.power || item.generateAmount || "-",
        amount: 1
      }
    },
    showChainInfo(chain, title = "上链回执") {
      if (!chain) return
      const blockHeight = chain.blockHeight || chain.blockNumber || "-"
      const statusText = chain.statusMsg || chain.status || (chain.statusOK ? "Success" : "Unknown")
      const lower = String(statusText || "").toLowerCase()
      const isFail = chain.statusOK === false || lower.includes("revert") || lower.includes("fail") || lower.includes("error")
      const html = `
        <div class="green-chain-popup">
          <div class="row"><span class="k">交易哈希</span><span class="v mono">${chain.transactionHash || "-"}</span></div>
          <div class="row"><span class="k">区块高度</span><span class="v">${blockHeight}</span></div>
          <div class="row"><span class="k">区块哈希</span><span class="v mono">${chain.blockHash || "-"}</span></div>
          <div class="row"><span class="k">状态</span><span class="v"><span class="status-chip ${isFail ? "is-fail" : "is-success"}">${statusText}</span></span></div>
        </div>
      `
      this.$alert(html, title, {
        confirmButtonText: "确定",
        dangerouslyUseHTMLString: true,
        customClass: "green-chain-alert"
      }).catch(() => {})
    },
    async loadGreenData() {
      try {
        const res = await this.axios.get("/green/market/sellable")
        if (!res.data || res.data.code !== 200) {
          throw new Error((res.data && res.data.message) || "可售绿证查询失败")
        }
        this.marketNotice = ""
        const list = Array.isArray(res.data.data) ? res.data.data : []
        this.certRows = list.map((item) => {
          const row = this.mapDbRow(item)
          row.availableCount = Number(item.availableCount || 0)
          row.amount = Math.min(1, Math.max(1, row.availableCount || 1))
          return row
        })
        if (this.certRows.length === 0) {
          this.marketNotice = "当前暂无可售绿证"
        }
      } catch (error) {
        console.error("加载绿证失败", error)
        this.marketNotice = ""
        this.$message.error(error && error.message ? error.message : "加载绿证失败")
      }
    },
    async buyCert(row) {
      try {
        const available = Number(row.availableCount || 0)
        if (available <= 0) {
          this.$message.warning("该绿证剩余数量不足")
          return
        }
        const res = await this.axios.post(`/green/buy?id=${row.id}&amount=${row.amount}`)
        if (res.data.code === 200) {
          this.$message.success("购买成功")
          const chain = res && res.data && res.data.data ? res.data.data.chain : null
          this.showChainInfo(chain, "绿证购买上链回执")
          this.loadGreenData()
        } else {
          this.$message.error(res.data.message || "购买失败")
        }
      } catch (error) {
        console.error("购买绿证失败", error)
        this.$message.error("购买失败")
      }
    }
  }
}
</script>

<style scoped>
.green-market {
  padding: 14px;
}
.head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
  gap: 12px;
  flex-wrap: wrap;
}
.head h2 {
  font-size: clamp(30px, 3.6vw, 42px);
  color: #1f2937;
}
.compat-alert {
  margin-bottom: 12px;
}
</style>

<style>
.green-chain-alert {
  width: 980px;
}
.green-chain-alert .el-message-box__content {
  max-height: 68vh;
  overflow: auto;
}
.green-chain-alert .green-chain-popup {
  border: 1px solid #e6ebf3;
  border-radius: 10px;
  background: #fff;
}
.green-chain-alert .green-chain-popup .row {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 12px 14px;
  border-bottom: 1px dashed #e6ebf3;
}
.green-chain-alert .green-chain-popup .row:last-child {
  border-bottom: none;
}
.green-chain-alert .green-chain-popup .k {
  min-width: 96px;
  flex: 0 0 96px;
  color: #64748b;
  font-size: 28px;
  line-height: 1.6;
}
.green-chain-alert .green-chain-popup .v {
  flex: 1;
  color: #0f172a;
  font-size: 32px;
  line-height: 1.6;
  word-break: break-all;
}
.green-chain-alert .green-chain-popup .mono {
  font-family: Menlo, Consolas, monospace;
}
.green-chain-alert .status-chip {
  display: inline-block;
  border-radius: 999px;
  padding: 4px 14px;
  font-size: 26px;
  font-weight: 600;
  line-height: 1.3;
}
.green-chain-alert .status-chip.is-success {
  background: #e8f7ef;
  color: #1f8f5f;
}
.green-chain-alert .status-chip.is-fail {
  background: #ffecec;
  color: #d14343;
}
</style>

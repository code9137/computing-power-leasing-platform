<template>
  <div class="carbon-page">
    <div class="page-head">
      <h2>碳积分管理</h2>
      <el-button type="primary" :loading="loading" @click="loadGoods">刷新</el-button>
    </div>

    <el-card shadow="never" class="op-card">
      <div class="op-title">新增碳积分商品</div>
      <el-form :inline="true" :model="newGood" class="op-form">
        <el-form-item label="商品ID">
          <el-input v-model="newGood.id" placeholder="如 CC-001" />
        </el-form-item>
        <el-form-item label="商品名称">
          <el-input v-model="newGood.name" placeholder="如 低碳礼包" />
        </el-form-item>
        <el-form-item label="单价">
          <el-input-number v-model="newGood.price" :min="0" :step="1" />
        </el-form-item>
        <el-form-item label="库存">
          <el-input-number v-model="newGood.count" :min="0" :step="1" />
        </el-form-item>
        <el-form-item>
          <el-button type="success" @click="createGood">上架</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-table :data="goods" border stripe class="goods-table">
      <el-table-column prop="id" label="商品ID" width="180" />
      <el-table-column prop="name" label="商品名称" min-width="180" />
      <el-table-column prop="price" label="单价(积分)" width="140" />
      <el-table-column prop="count" label="库存" width="120" />
      <el-table-column label="操作" min-width="240">
        <template slot-scope="scope">
          <el-button size="small" type="primary" @click="openAddStock(scope.row)">补库存</el-button>
          <el-button size="small" type="danger" @click="openConsume(scope.row)">扣库存</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script>
export default {
  name: "CarbonCredit",
  data() {
    return {
      loading: false,
      goods: [],
      newGood: {
        id: "",
        name: "",
        price: 0,
        count: 0
      }
    }
  },
  mounted() {
    this.loadGoods()
  },
  methods: {
    showChainInfo(chain, title = "上链回执") {
      if (!chain) return
      const blockHeight = chain.blockHeight || chain.blockNumber || "-"
      const html = `
        <div class="carbon-chain-popup">
          <div class="row"><span class="k">交易哈希</span><span class="v mono">${chain.transactionHash || "-"}</span></div>
          <div class="row"><span class="k">区块高度</span><span class="v">${blockHeight}</span></div>
          <div class="row"><span class="k">区块哈希</span><span class="v mono">${chain.blockHash || "-"}</span></div>
        </div>
      `
      this.$alert(html, title, {
        confirmButtonText: "确定",
        dangerouslyUseHTMLString: true,
        customClass: "carbon-chain-alert"
      }).catch(() => {})
    },
    async loadGoods() {
      this.loading = true
      try {
        const res = await this.axios.get("/carbon/goods")
        if (res.data.code === 200) {
          this.goods = Array.isArray(res.data.data) ? res.data.data : []
        } else {
          this.$message.error(res.data.message || "加载失败")
        }
      } catch (e) {
        this.$message.error("加载失败")
      } finally {
        this.loading = false
      }
    },
    async createGood() {
      if (!this.newGood.id || !this.newGood.name) {
        this.$message.error("请填写商品ID和名称")
        return
      }
      try {
        const res = await this.axios.post("/carbon/goods", {
          id: this.newGood.id.trim(),
          name: this.newGood.name.trim(),
          price: Number(this.newGood.price || 0),
          count: Number(this.newGood.count || 0)
        })
        if (res.data.code === 200) {
          this.$message.success("上架成功")
          const chain = res && res.data && res.data.data ? res.data.data.chain : null
          this.showChainInfo(chain, "新增商品上链回执")
          this.newGood = { id: "", name: "", price: 0, count: 0 }
          this.loadGoods()
        } else {
          this.$message.error(res.data.message || "上架失败")
        }
      } catch (e) {
        this.$message.error("上架失败")
      }
    },
    async openAddStock(row) {
      try {
        const { value } = await this.$prompt(`请输入要增加的库存数量（${row.id}）`, "补库存", {
          inputPattern: /^[1-9]\d*$/,
          inputErrorMessage: "请输入正整数",
          confirmButtonText: "确定",
          cancelButtonText: "取消",
          customClass: "carbon-stock-prompt"
        })
        const count = Number(value)
        const res = await this.axios.put(`/carbon/goods/${encodeURIComponent(row.id)}/stock`, { count })
        if (res.data.code === 200) {
          this.$message.success("补库存成功")
          const chain = res && res.data && res.data.data ? res.data.data.chain : null
          this.showChainInfo(chain, "补库存上链回执")
          this.loadGoods()
        } else {
          this.$message.error(res.data.message || "补库存失败")
        }
      } catch (e) {
        if (!(e === "cancel" || e === "close")) this.$message.error("补库存失败")
      }
    },
    async openConsume(row) {
      try {
        const { value } = await this.$prompt(`请输入要扣减的库存数量（${row.id}）`, "扣库存", {
          inputPattern: /^[1-9]\d*$/,
          inputErrorMessage: "请输入正整数",
          confirmButtonText: "确定",
          cancelButtonText: "取消",
          customClass: "carbon-stock-prompt"
        })
        const count = Number(value)
        const res = await this.axios.delete(`/carbon/goods/${encodeURIComponent(row.id)}?count=${count}`)
        if (res.data.code === 200) {
          this.$message.success("扣库存成功")
          const chain = res && res.data && res.data.data ? res.data.data.chain : null
          this.showChainInfo(chain, "扣库存上链回执")
          this.loadGoods()
        } else {
          this.$message.error(res.data.message || "扣库存失败")
        }
      } catch (e) {
        if (!(e === "cancel" || e === "close")) this.$message.error("扣库存失败")
      }
    }
  }
}
</script>

<style scoped>
.carbon-page {
  padding: 8px;
}
.page-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.page-head h2 {
  font-size: 30px;
  color: #0f172a;
}
.op-card {
  margin-bottom: 12px;
}
.op-title {
  margin-bottom: 10px;
  color: #334155;
  font-weight: 600;
}
.goods-table {
  background: #fff;
}
</style>

<style>
.carbon-stock-prompt {
  width: 980px;
}
.carbon-stock-prompt .el-message-box__title {
  font-size: 40px;
  line-height: 1.3;
}
.carbon-stock-prompt .el-message-box__message p {
  font-size: 30px;
  line-height: 1.5;
}
.carbon-stock-prompt .el-input__inner {
  height: 64px !important;
  line-height: 64px !important;
  font-size: 30px !important;
}
.carbon-stock-prompt .el-message-box__btns .el-button {
  height: 56px !important;
  line-height: 54px !important;
  font-size: 26px !important;
  padding: 0 22px !important;
}

.carbon-chain-alert {
  width: 980px;
}
.carbon-chain-alert .el-message-box__content {
  max-height: 68vh;
  overflow: auto;
}
.carbon-chain-alert .carbon-chain-popup {
  border: 1px solid #e6ebf3;
  border-radius: 10px;
  background: #fff;
}
.carbon-chain-alert .carbon-chain-popup .row {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 12px 14px;
  border-bottom: 1px dashed #e6ebf3;
}
.carbon-chain-alert .carbon-chain-popup .row:last-child {
  border-bottom: none;
}
.carbon-chain-alert .carbon-chain-popup .k {
  min-width: 96px;
  flex: 0 0 96px;
  color: #64748b;
  font-size: 30px;
  line-height: 1.6;
}
.carbon-chain-alert .carbon-chain-popup .v {
  flex: 1;
  color: #0f172a;
  font-size: 34px;
  line-height: 1.6;
  word-break: break-all;
}
.carbon-chain-alert .carbon-chain-popup .mono {
  font-family: Menlo, Consolas, monospace;
}
</style>

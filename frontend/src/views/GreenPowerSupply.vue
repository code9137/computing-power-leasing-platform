<!-- eslint-disable vue/multi-word-component-names -->
<template>
  <div class="green-power-page">
    <div class="page-header">
      <h2>绿色电力供应端管理</h2>
    </div>
    <el-tabs v-model="activeTab" type="border-card" class="custom-tabs">
      <el-tab-pane label="绿电资产注册" name="asset-register">
        <div class="tab-content">
          <h3>绿电资产注册</h3>
          <el-form :model="assetForm" :rules="assetRules" ref="assetFormRef" label-width="180px" class="common-form">
            <el-form-item label="设备ID" prop="deviceId">
              <el-input v-model="assetForm.deviceId" placeholder="请输入设备ID"></el-input>
            </el-form-item>
            <el-form-item label="设备名称" prop="deviceName">
              <el-input v-model="assetForm.deviceName" placeholder="请输入设备名称"></el-input>
            </el-form-item>
            <el-form-item label="地理位置" prop="location">
              <el-input v-model="assetForm.location" placeholder="请输入地理位置"></el-input>
            </el-form-item>
            <el-form-item label="能源类型" prop="energyType">
              <el-select v-model="assetForm.energyType" placeholder="请选择能源类型">
                <el-option label="太阳能" value="solar"></el-option>
                <el-option label="风能" value="wind"></el-option>
                <el-option label="水能" value="hydro"></el-option>
                <el-option label="其他" value="other"></el-option>
              </el-select>
            </el-form-item>
            <el-form-item label="并网状态" prop="gridStatus">
              <el-select v-model="assetForm.gridStatus" placeholder="请选择并网状态">
                <el-option label="已并网" value="connected"></el-option>
                <el-option label="未并网" value="disconnected"></el-option>
              </el-select>
            </el-form-item>
            <el-form-item label="供电范围" prop="supplyRange">
              <el-input v-model="assetForm.supplyRange" placeholder="请输入供电范围"></el-input>
            </el-form-item>
            <el-form-item label="所属权" prop="ownership">
              <el-input v-model="assetForm.ownership" placeholder="请输入所属权"></el-input>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="registerAsset">注册资产</el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-tab-pane>

      <el-tab-pane label="能耗监控管理" name="energy-monitor">
        <div class="tab-content">
          <h3>能耗监控管理</h3>
          <div class="filter-bar">
            <el-date-picker
              v-model="dateRange"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
            ></el-date-picker>
            <el-button type="primary" @click="fetchEnergyData">查询数据</el-button>
          </div>
          <div class="table-section">
            <h4>每小时发电量</h4>
            <el-empty v-if="!energyData.length" description="暂无数据"></el-empty>
            <el-table
              v-else
              :data="energyData"
              border
              style="width:100%"
              max-height="400"
            >
              <el-table-column prop="time" label="时间" width="180" align="center"/>
              <el-table-column prop="generation" label="发电量(kWh)" width="150" align="center"/>
              <el-table-column prop="deviceId" label="设备ID" width="120" align="center"/>
              <el-table-column prop="energyType" label="能源类型" align="center"/>
            </el-table>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="绿电设备管理" name="device-management">
        <div class="tab-content">
          <h3>绿电设备管理</h3>
          <div class="action-bar">
            <el-button class="btn-center-text" type="primary" @click="addGreenDevice">添加设备</el-button>
          </div>
          <el-table stripe :data="greenDevices" border style="width:100%" max-height="480">
            <el-table-column prop="id" label="设备ID" width="80" align="center"/>
            <el-table-column prop="name" label="设备名称" width="110" align="center" show-overflow-tooltip/>
            <el-table-column prop="type" label="设备类型" width="76" align="center"/>
            <el-table-column prop="status" label="状态" width="76" align="center">
              <template slot-scope="scope">
                <el-tag :type="scope.row.status === 'running' ? 'success' : 'danger'">
                  {{ scope.row.status === 'running' ? '运行中' : '已停止' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="greenCertStatus" label="绿证状态" width="90" align="center">
              <template slot-scope="scope">
                <el-tag :type="scope.row.greenCertStatus === 'enabled' ? 'success' : 'info'">
                  {{ scope.row.greenCertStatus === 'enabled' ? '已加入' : '未加入' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="240" align="center">
              <template slot-scope="scope">
                <div class="btn-group">
                  <el-button size="small" @click="viewGreenDevice(scope.row.id)">查看</el-button>
                  <el-button class="btn-center-text" size="small" type="success" @click="issueGreenCert(scope.row)">发放绿证</el-button>
                  <el-button class="btn-center-text" size="small" type="primary" @click="toggleGreenCertStatus(scope.row.id, scope.row.greenCertStatus === 'enabled' ? 'disabled' : 'enabled')">
                    {{ scope.row.greenCertStatus === 'enabled' ? '移除绿证' : '加入绿证' }}
                  </el-button>
                  <el-button size="small" type="danger" @click="deleteGreenDevice(scope.row.id)">删除</el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="绿电消纳核算" name="green-consumption">
        <div class="tab-content">
          <h3>绿电消纳核算</h3>
          <el-form :model="consumptionForm" :rules="consumptionRules" ref="consumptionFormRef" label-width="180px" class="common-form">
            <el-form-item label="设备ID" prop="deviceId">
              <el-input v-model="consumptionForm.deviceId" placeholder="请输入设备ID"></el-input>
            </el-form-item>
            <el-form-item label="核算周期" prop="period">
              <el-select v-model="consumptionForm.period" placeholder="请选择核算周期">
                <el-option label="日" value="day"></el-option>
                <el-option label="周" value="week"></el-option>
                <el-option label="月" value="month"></el-option>
                <el-option label="年" value="year"></el-option>
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="calculateConsumption">开始核算</el-button>
            </el-form-item>
          </el-form>
          <div v-if="consumptionResult" class="result-card">
            <h4>核算结果</h4>
            <el-descriptions border :column="1">
              <el-descriptions-item label="设备ID">{{ consumptionResult.deviceId }}</el-descriptions-item>
              <el-descriptions-item label="核算周期">{{ consumptionResult.period }}</el-descriptions-item>
              <el-descriptions-item label="总发电量">{{ consumptionResult.totalGeneration }}</el-descriptions-item>
              <el-descriptions-item label="绿电占比">{{ consumptionResult.greenPercentage }}</el-descriptions-item>
              <el-descriptions-item label="碳排放达标">{{ consumptionResult.emissionCompliant ? '是' : '否' }}</el-descriptions-item>
            </el-descriptions>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="碳排放计算" name="carbon-emission">
        <div class="tab-content">
          <h3>碳排放计算</h3>
          <el-form :model="emissionForm" :rules="emissionRules" ref="emissionFormRef" label-width="180px" class="common-form">
            <el-form-item label="设备ID" prop="deviceId">
              <el-input v-model="emissionForm.deviceId" placeholder="请输入设备ID"></el-input>
            </el-form-item>
            <el-form-item label="计算周期" prop="period">
              <el-select v-model="emissionForm.period" placeholder="请选择计算周期">
                <el-option label="日" value="day"></el-option>
                <el-option label="周" value="week"></el-option>
                <el-option label="月" value="month"></el-option>
                <el-option label="年" value="year"></el-option>
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="calculateEmission">开始计算</el-button>
            </el-form-item>
          </el-form>
          <div v-if="emissionResult" class="result-card">
            <h4>计算结果</h4>
            <el-descriptions border :column="1">
              <el-descriptions-item label="设备ID">{{ emissionResult.deviceId }}</el-descriptions-item>
              <el-descriptions-item label="计算周期">{{ emissionResult.period }}</el-descriptions-item>
              <el-descriptions-item label="碳排放量">{{ emissionResult.emission }}</el-descriptions-item>
              <el-descriptions-item label="碳排放达标">{{ emissionResult.compliant ? '是' : '否' }}</el-descriptions-item>
              <el-descriptions-item label="最终状态">{{ emissionResult.status }}</el-descriptions-item>
            </el-descriptions>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script>
export default {
  name: "GreenPowerSupply",
  data() {
    return {
      activeTab: 'asset-register',
      assetForm: {
        deviceId: '', deviceName: '', location: '', energyType: '',
        gridStatus: '', supplyRange: '', ownership: ''
      },
      assetRules: {
        deviceId: [{ required: true, message: '请输入设备ID', trigger: 'blur' }],
        deviceName: [{ required: true, message: '请输入设备名称', trigger: 'blur' }],
        location: [{ required: true, message: '请输入地理位置', trigger: 'blur' }],
        energyType: [{ required: true, message: '请选择能源类型', trigger: 'change' }],
        gridStatus: [{ required: true, message: '请选择并网状态', trigger: 'change' }]
      },
      dateRange: [],
      energyData: [],
      greenDevices: [],
      certOptions: [],
      consumptionForm: { deviceId: '', period: '' },
      consumptionRules: {
        deviceId: [{ required: true, message: '请输入设备ID', trigger: 'blur' }],
        period: [{ required: true, message: '请选择核算周期', trigger: 'change' }]
      },
      consumptionResult: null,
      emissionForm: { deviceId: '', period: '' },
      emissionRules: {
        deviceId: [{ required: true, message: '请输入设备ID', trigger: 'blur' }],
        period: [{ required: true, message: '请选择计算周期', trigger: 'change' }]
      },
      emissionResult: null
    };
  },
  mounted() {
    this.loadGreenDevices();
    this.fetchEnergyData();
  },
  methods: {
    isDialogCancel(error) {
      return error === "cancel" || error === "close" || (error && (error.action === "cancel" || error.action === "close"))
    },
    showChainInfo(chain, title = "上链回执") {
      if (!chain) return;
      const blockHeight = chain.blockHeight || chain.blockNumber || "-";
      const txHash = chain.transactionHash || "-";
      const blockHash = chain.blockHash || "-";
      const statusText = chain.statusMsg || chain.status || (chain.statusOK ? "Success" : "Unknown");
      const statusClass = String(statusText).toLowerCase().includes("success") || String(chain.status) === "0x0" ? "is-success" : "is-fail";
      const html = `
        <div class="chain-receipt-popup">
          <div class="row">
            <span class="k">交易哈希</span>
            <span class="v mono">${txHash}</span>
          </div>
          <div class="row">
            <span class="k">区块高度</span>
            <span class="v">${blockHeight}</span>
          </div>
          <div class="row">
            <span class="k">区块哈希</span>
            <span class="v mono">${blockHash}</span>
          </div>
          <div class="row">
            <span class="k">状态</span>
            <span class="v"><span class="status-chip ${statusClass}">${statusText}</span></span>
          </div>
        </div>
      `;
      this.$alert(html, title, {
        confirmButtonText: "确定",
        dangerouslyUseHTMLString: true,
        customClass: "chain-receipt-alert"
      }).catch((error) => {
        if (!this.isDialogCancel(error)) {
          console.error("链上回执弹窗关闭异常", error);
        }
      });
    },
    certStatus(item) {
      const end = Number(item.time_end || 0)
      if (!end) return "stopped"
      return end > Date.now() ? "running" : "stopped"
    },
    periodToHours(period) {
      if (period === "day") return 24;
      if (period === "week") return 24 * 7;
      if (period === "month") return 24 * 30;
      if (period === "year") return 24 * 365;
      return 24;
    },
    evaluateEnergyModel(lease, period) {
      const hours = this.periodToHours(period);
      const power = Number(lease.power || 1);
      const totalGeneration = power * hours;
      const type = String(lease.type || "").toLowerCase();
      const factorMap = {
        solar: 0.08,
        wind: 0.02,
        hydro: 0.01,
        other: 0.45
      };
      const emissionFactor = factorMap[type] != null ? factorMap[type] : 0.45;
      const emission = totalGeneration * emissionFactor;
      const greenRatio = Math.max(0, Math.min(100, Math.round((1 - emissionFactor / 0.7) * 100)));
      const emissionIntensity = totalGeneration > 0 ? emission / totalGeneration : emissionFactor;
      const compliant = greenRatio >= 50 && emissionIntensity <= 0.2;
      return {
        hours,
        totalGeneration,
        greenRatio,
        emission,
        compliant
      };
    },
    async registerAsset() {
      this.$refs.assetFormRef.validate(async valid => {
        if (!valid) return;
        try {
          const now = Date.now();
          const payload = {
            id: 0,
            type: this.assetForm.energyType || "other",
            address: this.assetForm.location || "",
            power_type: this.assetForm.energyType || "other",
            power_address: `DEVICE:${this.assetForm.deviceId || "UNKNOWN"}|LOC:${this.assetForm.location || "unknown"}`,
            time_start: now,
            time_end: now + 30 * 24 * 3600 * 1000,
            power: 1000,
            generateAmount: 1000,
            sign: `${this.assetForm.ownership || "系统签发"}|DEVICE:${this.assetForm.deviceId || "UNKNOWN"}`
          };
          const res = await this.axios.post("/green/cert", payload);
          if (res.data.code === 200) {
            this.$message.success(`资产注册成功，已签发绿证 #${(res.data.data && res.data.data.certId) || "-"}`);
            const chain = res && res.data && res.data.data ? res.data.data.chain : null;
            this.showChainInfo(chain, "绿证颁发上链回执");
            this.$refs.assetFormRef.resetFields();
            this.fetchEnergyData();
            this.loadGreenDevices();
          } else {
            this.$message.error(res.data.message || "资产注册失败");
          }
        } catch (error) {
          console.error("资产注册失败", error);
          this.$message.error("资产注册失败");
        }
      });
    },
    async fetchEnergyData() {
      try {
        const res = await this.axios.get("/green/certs/detail");
        const list = Array.isArray(res.data.data) ? res.data.data : [];
        let rows = list.map((item) => ({
          time: item.time_start ? new Date(Number(item.time_start)).toLocaleString() : "-",
          generation: Number(item.power || 0).toFixed(2),
          deviceId: String(item.id || "-"),
          energyType: item.power_type || "未知"
        }));

        if (this.dateRange && this.dateRange.length === 2) {
          const start = new Date(this.dateRange[0]).getTime();
          const end = new Date(this.dateRange[1]).getTime() + 24 * 3600 * 1000 - 1;
          rows = rows.filter((item) => {
            const cert = list.find(v => String(v.id) === item.deviceId);
            const ts = Number(cert && cert.time_start ? cert.time_start : 0);
            return ts >= start && ts <= end;
          });
        }

        this.certOptions = list.map(item => ({
          id: String(item.id),
          label: `${item.id}(${item.power_type || "未知"})`
        }));
        this.energyData = rows;
        this.$message.success('数据查询成功');
      } catch (error) {
        console.error("查询绿证数据失败", error);
        this.$message.error("查询失败");
      }
    },
    async loadGreenDevices() {
      try {
        const res = await this.axios.get("/green/certs/detail");
        const list = Array.isArray(res.data.data) ? res.data.data : [];
        this.greenDevices = list.map((item, index) => {
          return {
            id: String(item.id || `CERT-${index + 1}`),
            name: `绿电设备-${item.id || index + 1}`,
            type: item.power_type || item.type || "unknown",
            status: this.certStatus(item),
            greenCertStatus: "enabled",
            power: Number(item.power || 0),
            timeStart: Number(item.time_start || 0),
            timeEnd: Number(item.time_end || 0)
          };
        });
      } catch (error) {
        console.error("加载绿电设备失败", error);
        this.$message.error("加载设备失败");
      }
    },
    async addGreenDevice() {
      try {
        const deviceInput = await this.$prompt("请输入设备ID", "添加绿电设备", {
          confirmButtonText: "确定",
          cancelButtonText: "取消",
          inputPlaceholder: "例如: WIND-01"
        });
        const deviceId = (deviceInput && deviceInput.value ? deviceInput.value : "").trim();
        if (!deviceId) {
          this.$message.error("设备ID不能为空");
          return;
        }
        const typeInput = await this.$prompt("请输入能源类型（solar/wind/hydro）", "添加绿电设备", {
          confirmButtonText: "确定",
          cancelButtonText: "取消",
          inputPlaceholder: "例如: wind"
        });
        const energyType = (typeInput && typeInput.value ? typeInput.value : "solar").trim() || "solar";
        const now = Date.now();
        const payload = {
          id: 0,
          type: energyType,
          power_type: energyType,
          power_address: `DEVICE:${deviceId}`,
          time_start: now,
          time_end: now + 30 * 24 * 3600 * 1000,
          power: 1000,
          generateAmount: 1000,
          sign: `系统签发|DEVICE:${deviceId}`
        };
        const res = await this.axios.post("/green/cert", payload);
        if (res.data.code === 200) {
          this.$message.success(`添加成功，已签发绿证 #${(res.data.data && res.data.data.certId) || "-"}`);
          const chain = res && res.data && res.data.data ? res.data.data.chain : null;
          this.showChainInfo(chain, "绿证颁发上链回执");
          this.loadGreenDevices();
        } else {
          this.$message.error(res.data.message || "添加失败");
        }
      } catch (error) {
        if (!this.isDialogCancel(error)) {
          console.error("添加设备失败", error);
          this.$message.error("添加设备失败");
        }
      }
    },
    async viewGreenDevice(id) {
      const d = this.greenDevices.find(v => String(v.id) === String(id));
      if (!d) {
        this.$message.error("设备不存在");
        return;
      }
      this.$message.info(`设备 ${id} | 类型: ${d.type} | 发电量: ${Number(d.power || 0).toFixed(2)} kWh`);
    },
    async issueGreenCert(row) {
      try {
        const powerInput = await this.$prompt("请输入本次发放电量(kWh)", "发放绿证", {
          confirmButtonText: "确定",
          cancelButtonText: "取消",
          inputPlaceholder: "例如: 1200"
        });
        const power = Number((powerInput && powerInput.value ? powerInput.value : "").trim());
        if (!power || Number.isNaN(power) || power <= 0) {
          this.$message.error("电量必须为正数");
          return;
        }
        const daysInput = await this.$prompt("请输入有效期(天)", "发放绿证", {
          confirmButtonText: "确定",
          cancelButtonText: "取消",
          inputPlaceholder: "例如: 30"
        });
        const days = Number((daysInput && daysInput.value ? daysInput.value : "30").trim());
        if (!days || Number.isNaN(days) || days <= 0) {
          this.$message.error("有效期天数必须为正数");
          return;
        }
        const now = Date.now();
        const payload = {
          id: 0,
          type: row.type || "solar",
          power_type: row.type || "solar",
          power_address: `DEVICE:${row.id}`,
          time_start: now,
          time_end: now + days * 24 * 3600 * 1000,
          power,
          generateAmount: power,
          sign: `系统签发|DEVICE:${row.id}`
        };
        const res = await this.axios.post("/green/cert", payload);
        if (res.data.code === 200) {
          this.$message.success(`发放成功，绿证 #${(res.data.data && res.data.data.certId) || "-"}`);
          const chain = res && res.data && res.data.data ? res.data.data.chain : null;
          this.showChainInfo(chain, "发放绿证上链回执");
          this.fetchEnergyData();
          this.loadGreenDevices();
        } else {
          this.$message.error(res.data.message || "发放失败");
        }
      } catch (error) {
        if (!this.isDialogCancel(error)) {
          console.error("发放绿证失败", error);
          this.$message.error("发放绿证失败");
        }
      }
    },
    async toggleGreenCertStatus(id, status) {
      try {
        if (status !== "enabled") {
          this.$message.info("绿电设备默认属于绿证体系");
          return;
        }
        const res = await this.axios.delete(`/green/cert/${id}`);
        if (res.data.code !== 200) {
          this.$message.error(res.data.message || "移除失败");
          return;
        }
        this.$message.success("已移除绿证体系");
        this.loadGreenDevices();
      } catch (error) {
        if (!this.isDialogCancel(error)) {
          console.error("更新绿证状态失败", error);
          this.$message.error("操作失败");
        }
      }
    },
    async deleteGreenDevice(id) {
      try {
        const res = await this.axios.delete(`/green/cert/${id}`);
        if (res.data.code === 200) {
          this.$message.success('删除成功');
          this.loadGreenDevices();
        } else {
          this.$message.error(res.data.message || "删除失败");
        }
      } catch (error) {
        console.error("删除设备失败", error);
        this.$message.error("删除失败");
      }
    },
    calculateConsumption() {
      this.$refs.consumptionFormRef.validate(async valid => {
        if (!valid) return;
        try {
          const lease = this.greenDevices.find(v => String(v.id) === String(this.consumptionForm.deviceId));
          if (!lease) {
            this.$message.error("设备不存在");
            return;
          }
          const model = this.evaluateEnergyModel(lease, this.consumptionForm.period);
          this.consumptionResult = {
            deviceId: this.consumptionForm.deviceId,
            period: this.consumptionForm.period,
            totalGeneration: `${model.totalGeneration.toFixed(2)} kWh`,
            greenPercentage: `${model.greenRatio}%`,
            emissionCompliant: model.compliant
          };
          this.$message.success('核算成功');
        } catch (error) {
          console.error("核算失败", error);
          this.$message.error("核算失败");
        }
      });
    },
    calculateEmission() {
      this.$refs.emissionFormRef.validate(async valid => {
        if (!valid) return;
        try {
          const lease = this.greenDevices.find(v => String(v.id) === String(this.emissionForm.deviceId));
          if (!lease) {
            this.$message.error("设备不存在");
            return;
          }
          const model = this.evaluateEnergyModel(lease, this.emissionForm.period);
          this.emissionResult = {
            deviceId: this.emissionForm.deviceId,
            period: this.emissionForm.period,
            emission: `${model.emission.toFixed(2)} kg CO₂`,
            compliant: model.compliant,
            status: model.compliant ? '达标' : '超标'
          };
          this.$message.success('计算成功');
        } catch (error) {
          console.error("计算失败", error);
          this.$message.error("计算失败");
        }
      });
    }
  }
};
</script>

<style scoped>
.green-power-page {
  width: 100%;
  padding: 18px 14px;
  box-sizing: border-box;
  background: #f3f5f9;
}

.page-header h2 {
  font-size: clamp(30px, 3.2vw, 42px);
  font-weight: 600;
  color: #1f2937;
  margin-bottom: 8px;
}

.custom-tabs {
  border-radius: 14px;
  padding: 8px;
  background: #fff;
  border: 1px solid #e6ebf3;
}

.tab-content {
  padding: 14px;
  background: #fff;
  border-radius: 12px;
  border: 1px solid #e6ebf3;
  box-shadow: 0 8px 22px rgba(15, 23, 42, 0.08);
}

.tab-content h3 {
  margin-bottom: 14px;
  color: #1f2937;
  font-size: 24px;
  font-weight: 600;
}

.result-card {
  margin-top: 12px;
  padding: 14px;
  background: #fff;
  border-radius: 10px;
  border: 1px solid #e6ebf3;
  color: #1f2937;
}

.result-card h4 {
  margin-bottom: 10px;
  color: #1f2937;
}

.btn-group {
  display: flex;
  justify-content: center;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
  width: 100%;
}

.filter-bar,
.action-bar {
  margin-bottom: 12px;
  display: flex;
  gap: 10px;
  align-items: center;
  flex-wrap: wrap;
}

:deep(.el-select) {
  width: 220px !important;
}

:deep(.el-input__inner) {
  height: 40px !important;
  font-size: 15px !important;
}

:deep(.el-tabs__item) {
  font-size: 15px !important;
  height: 40px !important;
  line-height: 40px !important;
}

:deep(.el-form-item__label) {
  font-size: 15px !important;
  color: #394252 !important;
}

:deep(.el-table th) {
  background-color: #f5f7fa !important;
  color: #22314a;
  font-weight: 600;
  font-size: 15px !important;
  text-align: center !important;
}

:deep(.el-table td) {
  font-size: 14px !important;
  padding: 6px 0 !important;
  text-align: center !important;
}

:deep(.el-button) {
  font-size: 14px !important;
  padding: 7px 12px !important;
  display: inline-flex !important;
  align-items: center !important;
  justify-content: center !important;
  text-align: center !important;
  vertical-align: middle !important;
  line-height: 1 !important;
}

:deep(.el-button--small) {
  font-size: 12px !important;
  padding: 5px 8px !important;
}

.action-bar .btn-center-text {
  height: 36px !important;
}

.btn-group .btn-center-text.el-button--small {
  height: 32px !important;
}

.action-bar :deep(.el-button) {
  height: 36px !important;
}

.btn-group :deep(.el-button--small) {
  height: 30px !important;
  min-width: 56px !important;
}

:deep(.el-tag) {
  font-size: 13px !important;
  height: 24px;
  line-height: 22px;
}

@media (max-width: 900px) {
  :deep(.el-select) {
    width: 100% !important;
  }

  .tab-content {
    padding: 10px;
  }
}
</style>

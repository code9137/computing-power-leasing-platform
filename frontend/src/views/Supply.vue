<!-- eslint-disable vue/multi-word-component-names -->
<template>
  <div class="supply">
    <h2>算力供应端管理</h2>
    <el-tabs v-model="activeTab" type="border-card">
      <el-tab-pane label="算力产品注册" name="register">
        <div class="tab-content">
          <h3>算力产品注册</h3>
          <el-form :model="productForm" :rules="productRules" label-width="180px">
            <el-form-item label="设备SN码" prop="snCode">
              <el-input v-model="productForm.snCode" placeholder="请输入设备SN码"></el-input>
            </el-form-item>
            <el-form-item label="设备型号" prop="model">
              <el-input v-model="productForm.model" placeholder="请输入设备型号"></el-input>
            </el-form-item>
            <el-form-item label="显存" prop="memory">
              <el-input v-model="productForm.memory" placeholder="请输入显存"></el-input>
            </el-form-item>
            <el-form-item label="算力单元" prop="performance">
              <el-input v-model="productForm.performance" placeholder="请输入算力单元参数"></el-input>
            </el-form-item>
            <el-form-item label="价格/时" prop="price">
              <el-input v-model="productForm.price" placeholder="请输入价格"></el-input>
            </el-form-item>
            <el-form-item label="绿电折扣" prop="greenDiscount">
              <el-input v-model="productForm.greenDiscount" placeholder="请输入绿电折扣"></el-input>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="registerProduct">注册产品</el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-tab-pane>
      <el-tab-pane label="链上确权" name="blockchain">
        <div class="tab-content">
          <h3>链上确权</h3>
          <el-form :model="blockchainForm" :rules="blockchainRules" label-width="180px">
            <el-form-item label="设备SN码" prop="snCode">
              <el-input v-model="blockchainForm.snCode" placeholder="请输入设备SN码"></el-input>
            </el-form-item>
            <el-form-item label="绿证ID" prop="greenId">
              <el-input v-model="blockchainForm.greenId" placeholder="请输入绿证ID(数字)"></el-input>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="confirmBlockchain">链上确权</el-button>
            </el-form-item>
          </el-form>
          <div v-if="blockchainResult" class="result-card">
            <h4>确权结果</h4>
            <el-descriptions :column="1" border>
              <el-descriptions-item label="设备SN码">{{ blockchainResult.snCode }}</el-descriptions-item>
              <el-descriptions-item label="绿证ID">{{ blockchainResult.greenId }}</el-descriptions-item>
              <el-descriptions-item label="确权状态">{{ blockchainResult.status }}</el-descriptions-item>
              <el-descriptions-item label="链上交易时间">{{ blockchainResult.blockHeight }}</el-descriptions-item>
            </el-descriptions>
          </div>
        </div>
      </el-tab-pane>
      <el-tab-pane label="算力规格管理" name="device">
        <div class="tab-content">
          <h3>算力设备管理</h3>
          <div class="device-actions">
            <el-button type="primary" @click="addDevice">添加设备</el-button>
          </div>
          <el-table stripe :data="devices" style="width: 100%">
            <el-table-column prop="id" label="设备ID" align="center"></el-table-column>
            <el-table-column prop="snCode" label="设备SN码" align="center"></el-table-column>
            <el-table-column prop="model" label="设备型号" align="center"></el-table-column>
            <el-table-column prop="status" label="状态" align="center">
              <template slot-scope="scope">
                <el-tag :type="scope.row.status === 'running' ? 'success' : scope.row.status === 'stopped' ? 'danger' : 'warning'">
                  {{ scope.row.status === 'running' ? '运行中' : scope.row.status === 'stopped' ? '已停止' : '异常' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="powerSource" label="电力来源" align="center"></el-table-column>
            <el-table-column label="操作" align="center" width="200">
              <template slot-scope="scope">
                <div class="btn-group">
                  <el-button size="small" @click="viewDevice(scope.row.id)">查看</el-button>
                  <el-button size="small" type="primary" @click="startDevice(scope.row)">启动</el-button>
                  <el-button size="small" type="danger" @click="stopDevice(scope.row)">停止</el-button>
                  <el-button size="small" type="warning" @click="deleteDevice(scope.row)">删除</el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
      <el-tab-pane label="算力绿色凭证管理" name="green-certificate">
        <div class="tab-content">
          <h3>算力绿色凭证管理</h3>
          <div class="certificate-actions">
            <el-button type="primary" :loading="certLoading" @click="refreshCertificates()">刷新绿电凭证</el-button>
            <span class="refresh-time" v-if="certUpdatedAt">最近刷新：{{ certUpdatedAt }}</span>
          </div>
          <div class="chain-certs-box" v-if="chainCertRows.length">
            <div class="chain-certs-title">链上持证列表（实时）</div>
            <el-tag
              v-for="item in chainCertRows"
              :key="item"
              size="small"
              class="chain-cert-tag"
            >
              {{ item }}
            </el-tag>
          </div>
          <el-table stripe :data="certificates" style="width: 100%">
            <el-table-column prop="id" label="凭证ID"></el-table-column>
            <el-table-column prop="deviceId" label="设备ID"></el-table-column>
            <el-table-column prop="deviceModel" label="设备型号"></el-table-column>
            <el-table-column prop="greenPowerPercentage" label="绿电占比"></el-table-column>
            <el-table-column prop="issueDate" label="颁发日期"></el-table-column>
            <el-table-column prop="expiryDate" label="有效期至"></el-table-column>
            <el-table-column label="操作">
              <template slot-scope="scope">
                <div class="btn-group">
                  <el-button size="small" @click="bindCertificate(scope.row.id)">绑定设备</el-button>
                  <el-button size="small" @click="viewCertificate(scope.row.id)">查看</el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
      <el-tab-pane label="订单管理" name="order">
        <div class="tab-content">
          <h3>订单管理</h3>
          <el-table stripe :data="orders" style="width: 100%">
            <el-table-column prop="id" label="订单ID"></el-table-column>
            <el-table-column prop="device" label="设备"></el-table-column>
            <el-table-column prop="amount" label="金额"></el-table-column>
            <el-table-column prop="status" label="状态"></el-table-column>
            <el-table-column prop="createdAt" label="创建时间"></el-table-column>
            <el-table-column label="操作">
              <template slot-scope="scope">
                <div class="btn-group">
                  <el-button size="small" @click="viewOrder(scope.row.id)">查看</el-button>
                  <el-button size="small" type="primary" @click="processOrder(scope.row.id)">处理</el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
      <el-tab-pane label="算力产品上架" name="shelf">
        <div class="tab-content">
          <h3>算力产品上架</h3>
          <el-table stripe :data="products" style="width: 100%">
            <el-table-column prop="id" label="产品ID"></el-table-column>
            <el-table-column prop="model" label="设备型号"></el-table-column>
            <el-table-column prop="memory" label="显存"></el-table-column>
            <el-table-column prop="price" label="价格/时"></el-table-column>
            <el-table-column prop="status" label="状态">
              <template slot-scope="scope">
                <el-tag :type="scope.row.status === 'on_shelf' ? 'success' : 'danger'">
                  {{ scope.row.status === 'on_shelf' ? '已上架' : '已下架' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作">
              <template slot-scope="scope">
                <div class="btn-group">
                  <el-button size="small" @click="shelfProduct(scope.row.id, scope.row.status === 'on_shelf' ? 'off' : 'on')">
                    {{ scope.row.status === 'on_shelf' ? '下架' : '上架' }}
                  </el-button>
                  <el-button size="small" @click="editProduct(scope.row.id)">编辑</el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
      <el-tab-pane label="订单结算统计" name="settlement">
        <div class="tab-content">
          <h3>订单结算统计</h3>
          <el-card>
            <el-tabs v-model="settlementTab">
              <el-tab-pane label="已结算订单" name="settled">
                <el-table stripe :data="settledOrders" style="width: 100%">
                  <el-table-column prop="id" label="订单ID"></el-table-column>
                  <el-table-column prop="device" label="设备"></el-table-column>
                  <el-table-column prop="amount" label="金额"></el-table-column>
                  <el-table-column prop="settledAt" label="结算时间"></el-table-column>
                </el-table>
              </el-tab-pane>
              <el-tab-pane label="未结算订单" name="unsettled">
                <el-table stripe :data="unsettledOrders" style="width: 100%">
                  <el-table-column prop="id" label="订单ID"></el-table-column>
                  <el-table-column prop="device" label="设备"></el-table-column>
                  <el-table-column prop="amount" label="金额"></el-table-column>
                  <el-table-column prop="createdAt" label="创建时间"></el-table-column>
                  <el-table-column label="操作">
                    <template slot-scope="scope">
                      <div class="btn-group">
                        <el-button size="small" type="primary" @click="settleOrder(scope.row.id)">结算</el-button>
                      </div>
                    </template>
                  </el-table-column>
                </el-table>
              </el-tab-pane>
              <el-tab-pane label="异常订单" name="abnormal">
                <el-table stripe :data="abnormalOrders" style="width: 100%">
                  <el-table-column prop="id" label="订单ID"></el-table-column>
                  <el-table-column prop="device" label="设备"></el-table-column>
                  <el-table-column prop="amount" label="金额"></el-table-column>
                  <el-table-column prop="createdAt" label="创建时间"></el-table-column>
                  <el-table-column prop="reason" label="异常原因"></el-table-column>
                </el-table>
              </el-tab-pane>
            </el-tabs>
          </el-card>
        </div>
      </el-tab-pane>
      <el-tab-pane label="数据统计" name="stats">
        <div class="tab-content">
          <h3>数据统计</h3>
          <el-card>
            <el-tabs v-model="statsTab">
              <el-tab-pane label="订单数据统计" name="order-stats">
                <div class="stats-grid">
                  <div class="stat-item">
                    <div class="stat-value">{{ totalOrders }}</div>
                    <div class="stat-label">总订单数</div>
                  </div>
                  <div class="stat-item">
                    <div class="stat-value">{{ totalRevenue }}</div>
                    <div class="stat-label">总收入</div>
                  </div>
                  <div class="stat-item">
                    <div class="stat-value">{{ averageOrder }}</div>
                    <div class="stat-label">平均订单金额</div>
                  </div>
                  <div class="stat-item">
                    <div class="stat-value">{{ greenOrderPercentage }}%</div>
                    <div class="stat-label">绿电订单占比</div>
                  </div>
                </div>
              </el-tab-pane>
              <el-tab-pane label="产品列表统计" name="product-stats">
                <el-table stripe :data="productStats" style="width: 100%">
                  <el-table-column prop="model" label="设备型号"></el-table-column>
                  <el-table-column prop="totalOrders" label="总订单数"></el-table-column>
                  <el-table-column prop="totalRevenue" label="总收入"></el-table-column>
                  <el-table-column prop="averagePrice" label="平均价格"></el-table-column>
                  <el-table-column prop="usageRate" label="使用率"></el-table-column>
                </el-table>
              </el-tab-pane>
            </el-tabs>
          </el-card>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script>
import { Message as ElMessage } from 'element-ui'

export default {
  name: "Supply",
  mounted() {
    this.loadSupplyData()
  },
  data() {
    return {
      activeTab: 'register',
      settlementTab: 'settled',
      statsTab: 'order-stats',
      productFormRef: null,
      productForm: {
        snCode: '',
        model: '',
        memory: '',
        performance: '',
        price: '',
        greenDiscount: ''
      },
      productRules: {
        snCode: [
          { required: true, message: '请输入设备SN码', trigger: 'blur' }
        ],
        model: [
          { required: true, message: '请输入设备型号', trigger: 'blur' }
        ],
        memory: [
          { required: true, message: '请输入显存', trigger: 'blur' }
        ],
        price: [
          { required: true, message: '请输入价格', trigger: 'blur' }
        ]
      },
      blockchainFormRef: null,
      blockchainForm: {
        snCode: '',
        greenId: ''
      },
      blockchainRules: {
        snCode: [
          { required: true, message: '请输入设备SN码', trigger: 'blur' }
        ],
        greenId: [
          { required: true, message: '请输入绿证ID', trigger: 'blur' }
        ]
      },
      blockchainResult: null,
      devices: [],
      certificates: [],
      chainCertRows: [],
      certLoading: false,
      certUpdatedAt: "",
      orders: [],
      products: [],
      settledOrders: [],
      unsettledOrders: [],
      abnormalOrders: [],
      totalOrders: 0,
      totalRevenue: '¥0.00',
      averageOrder: '¥0.00',
      greenOrderPercentage: 0,
      productStats: [],
      currentOrderMap: {}
    };
  },
  methods: {
    isDialogCancel(error) {
      return error === "cancel" || error === "close" || (error && (error.action === "cancel" || error.action === "close"))
    },
    formatDate(ts) {
      if (!ts) return "-";
      const d = new Date(Number(ts));
      if (Number.isNaN(d.getTime())) return "-";
      return `${d.getFullYear()}-${`${d.getMonth() + 1}`.padStart(2, "0")}-${`${d.getDate()}`.padStart(2, "0")}`;
    },
    currentCertDates() {
      const now = new Date();
      const next = new Date(now.getTime());
      next.setMonth(next.getMonth() + 1);
      const format = (d) => `${d.getFullYear()}-${`${d.getMonth() + 1}`.padStart(2, "0")}-${`${d.getDate()}`.padStart(2, "0")}`;
      return { issueDate: format(now), expiryDate: format(next) };
    },
    decodeBase64Text(raw) {
      try {
        const s = String(raw || "").trim();
        if (!s) return "";
        return atob(s).replace(/\u0000/g, "").trim();
      } catch (e) {
        return "";
      }
    },
    normalizeCertId(raw) {
      if (raw === null || raw === undefined) return "";
      const text = String(raw).trim();
      if (!text) return "";
      if (/^[0-9A-Za-z_-]{1,64}$/.test(text)) return text;

      if (text.startsWith("[") && text.endsWith("]")) {
        try {
          const arr = JSON.parse(text);
          if (Array.isArray(arr)) {
            for (const item of arr) {
              const id = this.normalizeCertId(item);
              if (id) return id;
            }
          }
        } catch (e) {
          return "";
        }
      }

      const decoded = this.decodeBase64Text(text);
      if (decoded && /^[0-9A-Za-z_-]{1,64}$/.test(decoded)) return decoded;
      return "";
    },
    extractValidCertIds(list) {
      const out = [];
      (Array.isArray(list) ? list : []).forEach((item) => {
        const id = this.normalizeCertId(item);
        if (id && !out.includes(id)) out.push(id);
      });
      return out;
    },
    deviceStatus(onLine) {
      if (String(onLine) === "1") return "running";
      if (String(onLine) === "2") return "error";
      return "stopped";
    },
    async loadSupplyData() {
      try {
        const [leaseRes, historyRes, currentRes, overviewRes, productStatsRes] = await Promise.all([
          this.axios.get("/lease"),
          this.axios.get("/purchase/history/all").catch(() => this.axios.get("/purchase/history")),
          this.axios.get("/purchase/current/all").catch(() => this.axios.get("/purchase/current")),
          this.axios.get("/stats/overview"),
          this.axios.get("/stats/products")
        ]);

        const leaseList = Array.isArray(leaseRes.data.data) ? leaseRes.data.data : [];
        const historyList = Array.isArray(historyRes.data.data) ? historyRes.data.data : [];
        const currentList = Array.isArray(currentRes.data.data) ? currentRes.data.data : [];
        const leaseMap = leaseList.reduce((acc, item) => {
          if (item && item.sn) acc[item.sn] = item;
          return acc;
        }, {});
        await this.refreshCertificates(false, leaseMap);

        this.devices = leaseList.map((item, index) => ({
          id: item.sn || String(index + 1),
          snCode: item.sn || "-",
          model: item.gpu || item.cpu || "未知型号",
          status: this.deviceStatus(item.onLine),
          powerSource: Number(item.green_power) > 0 ? "绿电" : "普通电力",
          statusDetail: item.statusDetail || "-",
          temperature: item.temperature ?? 0
        }));

        this.products = leaseList.map((item, index) => ({
          id: item.sn || String(index + 1),
          model: item.gpu || item.cpu || "未知型号",
          memory: item.memory || "-",
          price: `¥${item.price || 0}`,
          status: String(item.onLine) === "0" ? "on_shelf" : "off_shelf"
        }));

        this.currentOrderMap = {};
        this.orders = [
          ...currentList.map((item, index) => ({
            id: `R-${index + 1}`,
            device: item.lease || "-",
            sn: item.lease || "-",
            amount: `¥${item.price || 0}`,
            status: "进行中",
            createdAt: this.formatDate(item.time),
            raw: item
          })),
          ...historyList.map((item, index) => ({
            id: `H-${index + 1}`,
            device: item.sn || "-",
            sn: item.sn || "-",
            amount: `¥${item.price || 0}`,
            status: "已完成",
            createdAt: this.formatDate(item.start_time),
            raw: item
          }))
        ];
        currentList.forEach((item, index) => {
          this.currentOrderMap[`R-${index + 1}`] = item;
        });

        this.settledOrders = historyList.map((item, index) => ({
          id: `H-${index + 1}`,
          device: item.sn || "-",
          amount: `¥${item.price || 0}`,
          settledAt: this.formatDate(item.end_time || item.start_time)
        }));

        this.unsettledOrders = currentList.map((item, index) => ({
          id: `R-${index + 1}`,
          device: item.lease || "-",
          sn: item.lease || "-",
          amount: `¥${item.price || 0}`,
          createdAt: this.formatDate(item.time)
        }));

        this.abnormalOrders = [];
        const overview = overviewRes.data.data || {};
        this.totalOrders = Number(overview.totalOrders || 0);
        this.totalRevenue = `¥${Number(overview.totalRevenue || 0).toFixed(2)}`;
        this.averageOrder = `¥${Number(overview.averageOrder || 0).toFixed(2)}`;
        this.greenOrderPercentage = Number(overview.greenOrderPercentage || 0);

        const productRows = Array.isArray(productStatsRes.data.data) ? productStatsRes.data.data : [];
        this.productStats = productRows.map((p) => ({
          model: p.model || "-",
          totalOrders: Number(p.totalOrders || 0),
          totalRevenue: `¥${Number(p.totalRevenue || 0).toFixed(2)}`,
          averagePrice: `¥${Number(p.averagePrice || 0).toFixed(2)}`,
          usageRate: `${Number(p.usageRate || 0).toFixed(2)}%`
        }));
      } catch (error) {
        console.error("加载供应端数据失败", error);
        ElMessage.error("加载供应端数据失败");
      }
    },
    async refreshCertificates(showToast = true, leaseMapInput = null) {
      this.certLoading = true;
      try {
        const [certRes, certChainRes, leaseRes] = await Promise.all([
          this.axios.get("/green/certs/detail"),
          this.axios.get("/green/certs/onchain/me").catch(() => null),
          leaseMapInput ? Promise.resolve({ data: { data: Object.values(leaseMapInput) } }) : this.axios.get("/lease")
        ]);
        const certList = Array.isArray((certRes.data || {}).data) ? certRes.data.data : [];
        const leaseList = Array.isArray((leaseRes.data || {}).data) ? leaseRes.data.data : [];
        const leaseMap = (leaseMapInput || leaseList.reduce((acc, item) => {
          if (item && item.sn) acc[item.sn] = item;
          return acc;
        }, {}));
        const chainCerts = certChainRes && certChainRes.data && certChainRes.data.code === 200
          ? (Array.isArray((certChainRes.data.data || {}).certs) ? (certChainRes.data.data || {}).certs : [])
          : [];
        const chainIds = this.extractValidCertIds(chainCerts);
        this.chainCertRows = chainIds;

        // 设备状态详情中形如“已绑定绿证#2012”，据此判断证书是否已绑定到设备
        const boundCertToSn = {};
        Object.keys(leaseMap).forEach((sn) => {
          const detail = String((leaseMap[sn] || {}).statusDetail || "");
          const m = detail.match(/#([0-9A-Za-z_-]+)/);
          if (m && m[1]) {
            boundCertToSn[String(m[1])] = sn;
          }
        });

        // 本地详情与链上持证做并集，保证“已购买未绑定”也能显示出来
        const detailById = {};
        const localIds = [];
        certList.forEach((c) => {
          const cid = this.normalizeCertId(c && (c.id || c.certId));
          if (!cid) return;
          detailById[cid] = c || {};
          localIds.push(cid);
        });
        const boundIds = this.extractValidCertIds(Object.keys(boundCertToSn));
        const mergedIds = Array.from(new Set([...localIds, ...chainIds, ...boundIds]));
        const { issueDate, expiryDate } = this.currentCertDates();
        this.certificates = mergedIds.map((id) => {
          const c = detailById[id] || {};
          const boundSn = boundCertToSn[id] || "-";
          return {
            id,
            deviceId: boundSn,
            deviceModel: boundSn === "-" ? "-" : ((leaseMap[boundSn] || {}).gpu || (leaseMap[boundSn] || {}).cpu || "-"),
            greenPowerPercentage: boundSn === "-" ? "-" : "100%",
            issueDate,
            expiryDate,
            type: c.power_type || c.type || (chainIds.includes(id) ? "链上证书" : "-"),
            power: c.power || "-"
          };
        });
        const d = new Date();
        this.certUpdatedAt = `${d.getHours().toString().padStart(2, "0")}:${d.getMinutes().toString().padStart(2, "0")}:${d.getSeconds().toString().padStart(2, "0")}`;
        if (showToast) ElMessage.success("绿色凭证已刷新");
      } catch (error) {
        console.error("刷新绿色凭证失败", error);
        const backendMsg = error && error.response && error.response.data ? (error.response.data.message || "") : "";
        ElMessage.error(backendMsg || "刷新绿色凭证失败");
      } finally {
        this.certLoading = false;
      }
    },
    registerProduct() {
      const payload = {
        sn: this.productForm.snCode,
        cpu: this.productForm.performance || "",
        gpu: this.productForm.model || "",
        memory: this.productForm.memory || "",
        price: Number(this.productForm.price) || 0,
        onLine: "0",
        green_power: this.productForm.greenDiscount ? 1 : 0,
        statusDetail: "已注册待上架",
        temperature: 25
      }
      this.axios.post('/lease', payload).then(res=>{
        if(res.data.code==200){
          ElMessage.info("算力产品注册成功")
          const chain = res && res.data && res.data.data ? res.data.data.chain : null
          this.showChainInfo(chain, "设备注册上链回执")
          this.productForm = {
            snCode: '',
            model: '',
            memory: '',
            performance: '',
            price: '',
            greenDiscount: ''
          }
          this.loadSupplyData()
        } else {
          const msg = String(res.data.message || "")
          if (msg.includes("SN重复") || msg.includes("Duplicate entry") || msg.toLowerCase().includes("duplicate") || msg.toLowerCase().includes("already exist")) {
            ElMessage.error("设备SN重复，注册失败")
          } else {
            ElMessage.error(res.data.message || "算力产品注册失败")
          }
        }
      }).catch((error) => {
        console.error("算力产品注册请求失败", error)
        ElMessage.error("网络异常，请稍后重试")
      })
    },
    async confirmBlockchain() {
      const greenId = Number(this.blockchainForm.greenId)
      if (!this.blockchainForm.snCode || Number.isNaN(greenId)) {
        ElMessage.error("请填写正确的设备SN码和绿证ID")
        return
      }
      try {
        const res = await this.axios.post(`/lease/${this.blockchainForm.snCode}/bind-green`, {
          greenId: String(greenId)
        })
        if (res.data.code === 200) {
          this.blockchainResult = {
            snCode: this.blockchainForm.snCode,
            greenId,
            status: "已确权",
            blockHeight: new Date().toLocaleString()
          }
          ElMessage.success("链上确权成功")
          const chain = res && res.data && res.data.data ? res.data.data.chain : null
          this.showChainInfo(chain, "确权上链回执")
          this.loadSupplyData()
        } else {
          ElMessage.error(res.data.message || "链上确权失败")
        }
      } catch (e) {
        ElMessage.error("链上确权失败")
      }
    },
    async addDevice() {
      try {
        const snInput = await this.$prompt("请输入设备SN码", "添加设备", {
          confirmButtonText: "下一步",
          cancelButtonText: "取消",
          inputPlaceholder: "如 SN-NEW-001"
        })
        const modelInput = await this.$prompt("请输入设备型号(GPU/CPU)", "添加设备", {
          confirmButtonText: "下一步",
          cancelButtonText: "取消",
          inputPlaceholder: "如 H800"
        })
        const priceInput = await this.$prompt("请输入价格/时", "添加设备", {
          confirmButtonText: "创建",
          cancelButtonText: "取消",
          inputPlaceholder: "如 499"
        })
        const sn = (snInput && snInput.value ? snInput.value : "").trim()
        const model = (modelInput && modelInput.value ? modelInput.value : "").trim()
        const price = Number((priceInput && priceInput.value ? priceInput.value : "").trim())
        if (!sn || !model || Number.isNaN(price)) {
          ElMessage.error("输入不完整")
          return
        }
        const res = await this.axios.post("/lease", {
          sn,
          cpu: model,
          gpu: model,
          memory: "80GB",
          power: 2.5,
          temperature: 25,
          onLine: "0",
          statusDetail: "已注册待上架",
          green_power: 0,
          price
        })
        if (res.data.code === 200) {
          ElMessage.success("设备添加成功")
          const chain = res && res.data && res.data.data ? res.data.data.chain : null
          this.showChainInfo(chain, "设备添加上链回执")
          this.loadSupplyData()
        } else {
          ElMessage.error(res.data.message || "设备添加失败")
        }
      } catch (error) {
        if (!this.isDialogCancel(error)) {
          ElMessage.error("设备添加失败")
        }
      }
    },
    async viewDevice(id) {
      try {
        const row = this.devices.find(v => String(v.id) === String(id))
        if (!row) {
          ElMessage.error("设备不存在")
          return
        }
        const res = await this.axios.get(`/lease/${row.snCode}`)
        if (res.data.code !== 200) {
          ElMessage.error(res.data.message || "查询失败")
          return
        }
        const d = res.data.data || {}
        const html = `
          <div class="device-detail-popup">
            <div class="row"><span class="k">SN</span><span class="v">${d.sn || row.snCode || "-"}</span></div>
            <div class="row"><span class="k">型号</span><span class="v">${d.gpu || d.cpu || row.model || "-"}</span></div>
            <div class="row"><span class="k">状态</span><span class="v">${d.statusDetail || "-"}</span></div>
            <div class="row"><span class="k">温度</span><span class="v">${Number(d.temperature || 0).toFixed(1)}°C</span></div>
            <div class="row"><span class="k">功耗</span><span class="v">${Number(d.power || 0).toFixed(2)}kWh</span></div>
          </div>
        `
        this.$alert(html, "设备详情", {
          confirmButtonText: "确定",
          dangerouslyUseHTMLString: true,
          customClass: "device-detail-alert"
        }).catch((error) => {
          if (!this.isDialogCancel(error)) {
            console.error("设备详情弹窗关闭异常", error)
          }
        })
      } catch (e) {
        ElMessage.error("查看设备失败")
      }
    },
    startDevice(row) {
      this.axios.put(`/lease/${row.snCode}/status`, {
        onLine: "1",
        statusDetail: "运行中",
        temperature: row.temperature || 45
      }).then((res) => {
        if (res.data.code === 200) {
          ElMessage.success(`设备 ${row.model} 已启动`)
          this.loadSupplyData()
        } else {
          ElMessage.error(res.data.message || "启动失败")
        }
      }).catch(() => ElMessage.error("启动失败"))
    },
    stopDevice(row) {
      this.axios.put(`/lease/${row.snCode}/status`, {
        onLine: "0",
        statusDetail: "已停止",
        temperature: 25
      }).then((res) => {
        if (res.data.code === 200) {
          ElMessage.success(`设备 ${row.model} 已停止`)
          this.loadSupplyData()
        } else {
          ElMessage.error(res.data.message || "停止失败")
        }
      }).catch(() => ElMessage.error("停止失败"))
    },
    deleteDevice(row) {
      this.axios.delete(`/lease/${row.snCode}`).then((res) => {
        if (res.data.code === 200) {
          ElMessage.success('设备删除成功')
          this.loadSupplyData()
        } else {
          ElMessage.error(res.data.message || "删除失败")
        }
      }).catch(() => ElMessage.error("删除失败"))
    },
    async bindCertificate(id) {
      try {
        const cert = this.certificates.find(c => String(c.id) === String(id))
        if (!cert) {
          ElMessage.error("凭证不存在")
          return
        }
        const input = await this.$prompt("请输入要绑定的设备SN码", "绑定绿证", {
          confirmButtonText: "绑定",
          cancelButtonText: "取消",
          inputPlaceholder: "如 SN-A1001",
          customClass: "supply-bind-prompt"
        })
        const sn = (input && input.value ? input.value : "").trim()
        if (!sn) {
          ElMessage.error("设备SN不能为空")
          return
        }
        const res = await this.axios.post(`/lease/${sn}/bind-green`, { greenId: cert.id })
        if (res.data.code === 200) {
          ElMessage.success(`凭证 ${id} 绑定成功`)
          const chain = res && res.data && res.data.data ? res.data.data.chain : null
          this.showChainInfo(chain, "绑定上链回执")
          this.loadSupplyData()
        } else {
          ElMessage.error(res.data.message || "绑定失败")
        }
      } catch (error) {
        if (!this.isDialogCancel(error)) ElMessage.error("绑定失败")
      }
    },
    viewCertificate(id) {
      const cert = this.certificates.find(c => String(c.id) === String(id))
      if (!cert) {
        ElMessage.error("凭证不存在")
        return
      }
      this.$alert(
        `凭证ID: ${cert.id}\n类型: ${cert.type}\n发电量: ${cert.power}\n签发时间: ${cert.issueDate}\n有效期至: ${cert.expiryDate}`,
        "凭证详情",
        { confirmButtonText: "确定" }
      ).catch((error) => {
        if (!this.isDialogCancel(error)) {
          console.error("凭证详情弹窗关闭异常", error)
        }
      })
    },
    async viewOrder(id) {
      const row = this.orders.find(v => v.id === id)
      if (!row) {
        ElMessage.error("订单不存在")
        return
      }
      let txHash = "-"
      let blockHash = "-"
      try {
        if (row.raw && row.raw.id) {
          const traceRes = await this.axios.get(`/trace/order/${row.raw.id}`)
          if (traceRes.data && traceRes.data.code === 200) {
            const trace = (traceRes.data.data || {}).traceInfo || {}
            txHash = trace.txHash || "-"
            blockHash = trace.blockHash || "-"
          }
        } else if (row.sn && row.sn !== "-") {
          const leaseRes = await this.axios.get(`/lease/${row.sn}`)
          if (leaseRes.data && leaseRes.data.code === 200) {
            const lease = leaseRes.data.data || {}
            txHash = lease.last_update_hash || "-"
            blockHash = lease.hash || "-"
          }
        }
      } catch (e) {
        // best-effort for chain info; fallback to "-"
      }
      const detailHtml = `
        <div class="order-detail-popup">
          <div class="order-detail-list">
            <div class="row"><span class="k">订单ID</span><span class="v">${row.id || "-"}</span></div>
            <div class="row"><span class="k">设备</span><span class="v">${row.device || "-"}</span></div>
            <div class="row"><span class="k">金额</span><span class="v">${row.amount || "-"}</span></div>
            <div class="row"><span class="k">状态</span><span class="v">${row.status || "-"}</span></div>
            <div class="row"><span class="k">创建时间</span><span class="v">${row.createdAt || "-"}</span></div>
          </div>
          <div class="hash-box">
            <div class="row"><span class="k">交易哈希</span><span class="mono">${txHash || "-"}</span></div>
            <div class="row"><span class="k">区块哈希</span><span class="mono">${blockHash || "-"}</span></div>
          </div>
        </div>
      `
      this.$alert(detailHtml, "订单详情", {
        confirmButtonText: "确定",
        dangerouslyUseHTMLString: true,
        customClass: "order-detail-alert"
      }).catch((error) => {
        if (!this.isDialogCancel(error)) {
          console.error("订单详情弹窗关闭异常", error)
        }
      })
    },
    async processOrder(id) {
      const order = this.currentOrderMap[id]
      if (!order || !order.lease) {
        ElMessage.info("仅可处理进行中订单")
        return
      }
      try {
        const res = await this.axios.post('/purchase/end/by-sn', { deviceId: order.lease })
        if (res.data.code === 200) {
          ElMessage.success(`订单 ${id} 处理成功`)
          this.loadSupplyData()
        } else {
          ElMessage.error(res.data.message || "处理失败")
        }
      } catch (e) {
        ElMessage.error("处理失败")
      }
    },
    async shelfProduct(id, action) {
      const product = this.products.find(p => p.id === id)
      if (!product) return
      try {
        const res = await this.axios.put(`/lease/${id}/status`, {
          onLine: action === 'on' ? "0" : "2",
          statusDetail: action === 'on' ? "已上架可租" : "已下架",
          temperature: 25
        })
        if (res.data.code === 200) {
          ElMessage.success(`${action === 'on' ? '上架' : '下架'}成功`)
          this.loadSupplyData()
        } else {
          ElMessage.error(res.data.message || "操作失败")
        }
      } catch (e) {
        ElMessage.error("操作失败")
      }
    },
    async editProduct(id) {
      const product = this.products.find(p => p.id === id)
      if (!product) return
      try {
        const input = await this.$prompt("请输入新价格/时", `编辑产品 ${id}`, {
          confirmButtonText: "保存",
          cancelButtonText: "取消",
          inputPlaceholder: "如 599",
          customClass: "supply-edit-prompt"
        })
        const price = Number((input && input.value ? input.value : "").trim())
        if (Number.isNaN(price)) {
          ElMessage.error("价格格式错误")
          return
        }
        const res = await this.axios.put(`/lease/${id}`, {
          cpu: product.model,
          gpu: product.model,
          price
        })
        if (res.data.code === 200) {
          ElMessage.success("编辑成功")
          this.loadSupplyData()
        } else {
          ElMessage.error(res.data.message || "编辑失败")
        }
      } catch (error) {
        if (!this.isDialogCancel(error)) ElMessage.error("编辑失败")
      }
    },
    async settleOrder(id) {
      const row = this.unsettledOrders.find(v => v.id === id)
      if (!row || !row.sn) {
        ElMessage.error("订单不存在")
        return
      }
      try {
        const res = await this.axios.post('/purchase/end/by-sn', { deviceId: row.sn })
        if (res.data.code === 200) {
          ElMessage.success(`结算订单 ${id} 成功`)
          this.loadSupplyData()
        } else {
          ElMessage.error(res.data.message || "结算失败")
        }
      } catch (e) {
        ElMessage.error("结算失败")
      }
    },
    showChainInfo(chain, title = "上链回执") {
      if (!chain) return
      const html = `
        <div class="supply-chain-popup">
          <div class="row"><span class="k">交易哈希</span><span class="v mono">${chain.transactionHash || "-"}</span></div>
          <div class="row"><span class="k">区块哈希</span><span class="v mono">${chain.blockHash || "-"}</span></div>
        </div>
      `
      this.$alert(html, title, {
        confirmButtonText: "确定",
        dangerouslyUseHTMLString: true,
        customClass: "supply-chain-alert"
      }).catch((error) => {
        if (!this.isDialogCancel(error)) {
          console.error("链上回执弹窗关闭异常", error)
        }
      })
    }
  },
}
</script>

<style scoped>
.supply {
  width: 100%;
  padding: 8px;
  box-sizing: border-box;
}

.supply h2 {
  font-size: clamp(32px, 4vw, 48px);
  font-weight: 600;
  color: #0f172a;
  margin-bottom: 12px;
}
:deep(.el-tabs__item) {
  font-size: 20px !important;
  height: 42px !important;
  line-height: 42px !important;
  padding: 0 14px !important;
}
:deep(.el-tabs__nav-wrap) {
  margin-bottom: 6px !important;
}
.el-tabs {
  border-radius: 14px;
  padding: 8px;
}
:deep(.el-form-item__label) {
  font-size: 20px !important;
  padding-right: 10px !important;
}
:deep(.el-input__inner) {
  font-size: 20px !important;
  height: 38px !important;
}
:deep(.el-form-item:last-child) {
  display: flex;
  justify-content: center;
  text-align: center;
}
.tab-content {
  padding: 12px;
  background: #ffffff;
  border-radius: 12px;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.08);
  border: 1px solid #e6ebf3;
  animation: fadeInUp 0.6s ease-out;
}
.tab-content h3 {
  margin-bottom: 12px;
  color: #1f2937;
  font-size: 28px;
  font-weight: 600;
}
.result-card {
  margin-top: 12px;
  padding: 12px;
  background: #ffffff;
  border-radius: 10px;
  border: 1px solid #e6ebf3;
  transition: all 0.3s ease;
  color: #1f2937;
}
.result-card:hover {
  box-shadow: 0 6px 14px rgba(15, 23, 42, 0.1);
  background: #ffffff;
}
.result-card h4 {
  margin-bottom: 15px;
  color: #1f2937;
}
:deep(.el-table) {
  --el-table-row-hover-bg-color: #f8f9ff;
  border-radius: 8px;
}
:deep(.el-table th) {
  background-color: #f5f7fa !important;
  color: black;
  font-weight: 600;
  font-size: 19px !important;
  text-align: center !important;
}
:deep(.el-table td) {
  font-size: 18px !important;
  padding: 8px 0 !important;
  text-align: center !important;
}
:deep(.el-button--primary) {
  font-size: 18px !important;
}
:deep(.el-button) {
  font-size: 16px !important;
  padding: 6px 10px !important;
}
:deep(.el-button--small) {
  font-size: 15px !important;
  padding: 5px 8px !important;
}
.btn-group {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  align-items: center;
  gap: 6px;
  width: 100%;
}
:deep(.el-tag) {
  font-size: 16px !important;
  padding: 2px 8px !important;
  height: 24px;
}
.device-actions,
.certificate-actions {
  margin-bottom: 12px;
}
.refresh-time {
  margin-left: 10px;
  color: #64748b;
  font-size: 13px;
}
.cert-notice {
  margin-bottom: 10px;
}
.chain-certs-box {
  margin-bottom: 12px;
  padding: 10px;
  border: 1px dashed #d6deeb;
  border-radius: 10px;
  background: #f8fbff;
}
.chain-certs-title {
  font-size: 14px;
  color: #334155;
  margin-bottom: 8px;
}
.chain-cert-tag {
  margin: 0 8px 8px 0;
}
.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 10px;
  margin-bottom: 14px;
}
.stat-item {
  text-align: center;
  padding: 12px;
  background: #f8fafd;
  border-radius: 10px;
  border: 1px solid #e6ebf3;
  transition: all 0.3s ease;
}
.stat-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.1);
  background: #ffffff;
}
.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #2d6cdf;
}
.stat-label {
  font-size: 18px;
  color: black;
  margin-top: 6px;
}

@media (min-width: 1600px) {
  .tab-content {
    padding: 16px;
  }

  :deep(.el-table th) {
    font-size: 20px !important;
  }

  :deep(.el-table td) {
    font-size: 19px !important;
  }
}

@media (min-width: 2400px) {
  .supply {
    padding: 14px;
  }

  .tab-content {
    padding: 22px;
  }

  :deep(.el-tabs__item) {
    font-size: 24px !important;
    height: 50px !important;
    line-height: 50px !important;
  }

  :deep(.el-table th) {
    font-size: 23px !important;
  }

  :deep(.el-table td) {
    font-size: 22px !important;
    padding: 10px 0 !important;
  }
}

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}
@keyframes fadeInUp {
  from { opacity: 0; transform: translateY(30px); }
  to { opacity: 1; transform: translateY(0); }
}
@media (max-width: 1024px) {
  :deep(.el-form-item__label) {
    width: 110px !important;
  }
}
@media (max-width: 768px) {
  .tab-content { padding: 10px; }
  .btn-group {
    justify-content: flex-start;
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
  padding: 6px 0 !important;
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
:deep(.order-detail-alert) {
  width: 680px;
}
:deep(.order-detail-alert .el-message-box__content) {
  max-height: 65vh;
  overflow: auto;
}
:deep(.order-detail-popup .order-detail-list) {
  margin-bottom: 12px;
  border: 1px solid #e6ebf3;
  border-radius: 8px;
  background: #ffffff;
}
:deep(.order-detail-popup .row) {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 12px;
  border-bottom: 1px dashed #e6ebf3;
}
:deep(.order-detail-popup .row + .row) {
  margin-top: 60px;
}
:deep(.order-detail-popup .order-detail-list .row:last-child),
:deep(.order-detail-popup .hash-box .row:last-child) {
  border-bottom: none;
}
:deep(.order-detail-popup .k) {
  min-width: 72px;
  flex: 0 0 72px;
  color: #64748b;
  font-size: 12px;
  line-height: 1.6;
}
:deep(.order-detail-popup .v) {
  flex: 1;
  color: #0f172a;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.6;
  word-break: break-all;
}
:deep(.order-detail-popup .hash-box) {
  border: 1px solid #e6ebf3;
  border-radius: 8px;
  background: #f8fafc;
}
:deep(.order-detail-popup .mono) {
  flex: 1;
  font-family: Menlo, Consolas, monospace;
  font-size: 12px;
  color: #1e293b;
  line-height: 1.5;
  word-break: break-all;
}
</style>

<style>
.order-detail-alert {
  width: 720px;
}

.order-detail-alert .el-message-box__content {
  max-height: 68vh;
  overflow: auto;
}

.order-detail-alert .order-detail-list,
.order-detail-alert .hash-box {
  border: 1px solid #e6ebf3;
  border-radius: 10px;
  background: #fff;
}

.order-detail-alert .order-detail-list {
  margin-bottom: 14px;
}

.order-detail-alert .row {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 12px 14px;
  border-bottom: 1px dashed #e6ebf3;
}

.order-detail-alert .row + .row {
  margin-top: 14px;
}

.order-detail-alert .order-detail-list .row:last-child,
.order-detail-alert .hash-box .row:last-child {
  border-bottom: none;
}

.order-detail-alert .k {
  min-width: 88px;
  flex: 0 0 88px;
  color: #64748b;
  font-size: 39px;
  line-height: 1.7;
}

.order-detail-alert .v,
.order-detail-alert .mono {
  flex: 1;
  color: #0f172a;
  line-height: 1.7;
  word-break: break-all;
}

.order-detail-alert .v {
  font-size: 48px;
  font-weight: 600;
}

.order-detail-alert .mono {
  font-family: Menlo, Consolas, monospace;
  font-size: 42px;
}
.order-detail-alert .el-message-box__title {
  font-size: 54px;
  line-height: 1.3;
}

.device-detail-alert {
  width: 720px;
}

.device-detail-alert .el-message-box__content {
  max-height: 68vh;
  overflow: auto;
}

.device-detail-alert .device-detail-popup {
  border: 1px solid #e6ebf3;
  border-radius: 10px;
  background: #fff;
}

.device-detail-alert .device-detail-popup .row {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 12px 14px;
  border-bottom: 1px dashed #e6ebf3;
}

.device-detail-alert .device-detail-popup .row:last-child {
  border-bottom: none;
}

.device-detail-alert .device-detail-popup .k {
  min-width: 88px;
  flex: 0 0 88px;
  color: #64748b;
  font-size: 22px;
  line-height: 1.6;
}

.device-detail-alert .device-detail-popup .v {
  flex: 1;
  color: #0f172a;
  font-size: 24px;
  font-weight: 600;
  line-height: 1.6;
  word-break: break-all;
}

.supply-chain-alert {
  width: 760px;
}

.supply-chain-alert .el-message-box__content {
  max-height: 65vh;
  overflow: auto;
}

.supply-chain-alert .supply-chain-popup {
  border: 1px solid #e6ebf3;
  border-radius: 10px;
  background: #fff;
}

.supply-chain-alert .supply-chain-popup .row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px 14px;
  border-bottom: 1px dashed #e6ebf3;
}

.supply-chain-alert .supply-chain-popup .row:last-child {
  border-bottom: none;
}

.supply-chain-alert .supply-chain-popup .k {
  min-width: 88px;
  flex: 0 0 88px;
  color: #64748b;
  font-size: 36px;
  line-height: 1.6;
}

.supply-chain-alert .supply-chain-popup .v {
  flex: 1;
  color: #0f172a;
  font-size: 40px;
  line-height: 1.6;
  word-break: break-all;
}

.supply-chain-alert .supply-chain-popup .mono {
  font-family: Menlo, Consolas, monospace;
}

.supply-edit-prompt {
  width: 920px;
}

.supply-edit-prompt .el-message-box__title {
  font-size: 40px;
  line-height: 1.3;
}

.supply-edit-prompt .el-message-box__message p {
  font-size: 28px;
  line-height: 1.5;
}

.supply-edit-prompt .el-input__inner {
  height: 64px !important;
  line-height: 64px !important;
  font-size: 30px !important;
}

.supply-edit-prompt .el-message-box__btns .el-button {
  height: 56px !important;
  line-height: 54px !important;
  font-size: 26px !important;
  padding: 0 24px !important;
}

.supply-bind-prompt {
  width: 980px;
}

.supply-bind-prompt .el-message-box__title {
  font-size: 40px;
  line-height: 1.3;
}

.supply-bind-prompt .el-message-box__message p {
  font-size: 30px;
  line-height: 1.5;
}

.supply-bind-prompt .el-input__inner {
  height: 64px !important;
  line-height: 64px !important;
  font-size: 30px !important;
}

.supply-bind-prompt .el-message-box__btns .el-button {
  height: 56px !important;
  line-height: 54px !important;
  font-size: 26px !important;
  padding: 0 22px !important;
}
</style>

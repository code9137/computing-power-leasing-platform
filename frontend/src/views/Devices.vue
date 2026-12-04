<!-- eslint-disable vue/multi-word-component-names -->
<template>
  <div class="devices-page">
    <div class="devices-container">
      <div class="page-header">
        <h2>设备监控列表</h2>
        <p>Device Monitoring · Real-time Status · Operation Control</p>
      </div>

      <div class="market-filters">
        <el-input v-model="searchQuery" placeholder="搜索设备" prefix-icon="el-icon-search" class="search-input"></el-input>
        <el-select v-model="filterType" placeholder="设备类型" class="filter-select">
          <el-option label="全部" value="all"></el-option>
          <el-option label="H800" value="H800"></el-option>
          <el-option label="H20" value="H20"></el-option>
          <el-option label="PRO 6000" value="PRO 6000"></el-option>
        </el-select>
        <el-select v-model="filterStatus" placeholder="设备状态" class="filter-select">
          <el-option label="全部" value="all"></el-option>
          <el-option label="运行中" value="running"></el-option>
          <el-option label="已停止" value="stopped"></el-option>
          <el-option label="异常" value="error"></el-option>
        </el-select>
      </div>

      <div class="table-card">
        <el-table stripe :data="filteredDevices" border style="width:100%" max-height="500">
          <el-table-column prop="id" label="设备ID" width="80" align="center" />
          <el-table-column prop="name" label="设备名称" width="100" align="center" />
          <el-table-column prop="model" label="设备型号" width="130" align="center" />
          
          <el-table-column prop="status" label="状态" width="110" align="center">
            <template slot-scope="scope">
              <el-tag :type="getStatusType(scope.row.status)">
                {{ getStatusText(scope.row.status) }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column prop="powerSource" label="电力来源" width="120" align="center" />
          <el-table-column prop="usage" label="使用情况" width="100" align="center" />
          <el-table-column prop="temperature" label="温度" width="90" align="center" />
          <el-table-column prop="uptime" label="运行时间" width="120" align="center" />
          
          <!-- 🔥 操作列极限最小：110px -->
          <el-table-column label="操作" width="121" align="center">
            <template slot-scope="scope">
              <el-button size="small" @click="viewDeviceDetails(scope.row.id)">查看</el-button>
              <el-button size="small" type="primary" @click="startDevice(scope.row)" v-if="canControlDevice && scope.row.status !== 'running'">启动</el-button>
              <el-button size="small" type="danger" @click="stopDevice(scope.row)" v-if="canControlDevice && scope.row.status === 'running'">停止</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: "Devices",
  data() {
    return {
      searchQuery: "",
      filterType: "all",
      filterStatus: "all",
      devices: []
    };
  },
  mounted() {
    this.loadDevices()
  },
  computed: {
    canControlDevice() {
      return (this.$cookies.get("userType") || "consumer") !== "consumer"
    },
    filteredDevices() {
      return this.devices.filter(item => {
        const matchSearch =
          item.name.includes(this.searchQuery) ||
          item.id.includes(this.searchQuery) ||
          item.model.includes(this.searchQuery);
        const matchType = this.filterType === "all" || item.model === this.filterType;
        const matchStatus = this.filterStatus === "all" || item.status === this.filterStatus;
        return matchSearch && matchType && matchStatus;
      });
    }
  },
  methods: {
    isDialogCancel(error) {
      return error === "cancel" || error === "close" || (error && (error.action === "cancel" || error.action === "close"))
    },
    normalizeStatus(onLine) {
      if (String(onLine) === "1") return "running"
      if (String(onLine) === "2") return "error"
      return "stopped"
    },
    async loadDevices() {
      try {
        const userType = this.$cookies.get("userType") || "consumer"
        const [leaseRes, currentRes] = await Promise.all([
          this.axios.get("/lease"),
          this.axios.get("/purchase/current")
        ])
        const leaseList = Array.isArray(leaseRes.data.data) ? leaseRes.data.data : []
        const currentList = Array.isArray(currentRes.data.data) ? currentRes.data.data : []
        const leaseMap = leaseList.reduce((acc, item) => {
          if (item && item.sn) acc[item.sn] = item
          return acc
        }, {})

        const source = userType === "consumer"
          ? currentList.map(item => leaseMap[item.lease]).filter(Boolean)
          : leaseList

        this.devices = source.map((item, index) => {
          const status = this.normalizeStatus(item.onLine)
          return {
            id: item.sn || String(index + 1),
            name: item.sn || `设备${index + 1}`,
            model: item.gpu || item.cpu || "未知型号",
            status,
            powerSource: Number(item.green_power) > 0 ? "绿电" : "普通电力",
            usage: item.statusDetail || (status === "running" ? "租赁中" : "空闲"),
            temperature: `${Number(item.temperature || 0).toFixed(1)}°C`,
            uptime: item.last_update_hash ? "已记录" : (item.statusDetail || "-")
          }
        })
      } catch (error) {
        console.error("加载设备列表失败", error)
        this.$message.error("加载设备列表失败")
      }
    },
    getStatusType(status) {
      switch (status) {
        case 'running': return 'success'
        case 'stopped': return 'info'
        case 'error': return 'danger'
        default: return ''
      }
    },
    getStatusText(status) {
      switch (status) {
        case 'running': return '运行中'
        case 'stopped': return '已停止'
        case 'error': return '异常'
        default: return status
      }
    },
    async viewDeviceDetails(id) {
      const row = this.devices.find(v => String(v.id) === String(id))
      if (!row) {
        this.$message.error("设备不存在")
        return
      }
      let certText = "未查询到绿证信息"
      try {
        const certRes = await this.axios.get(`/green/certs/by-sn?sn=${encodeURIComponent(row.id)}`)
        if (certRes.data && certRes.data.code === 200) {
          const d = certRes.data.data || {}
          const ids = Array.isArray(d.certIds) ? d.certIds : []
          const counts = Array.isArray(d.certCounts) ? d.certCounts : []
          if (ids.length > 0) {
            certText = ids.map((idItem, index) => `${idItem} x ${counts[index] || 1}`).join("，")
          }
        }
      } catch (error) {
        console.error("查询设备绿证失败", error)
      }
      this.$alert(
        `设备ID: ${row.id}\n名称: ${row.name}\n型号: ${row.model}\n状态: ${this.getStatusText(row.status)}\n电力: ${row.powerSource}\n温度: ${row.temperature}\n绑定绿证: ${certText}`,
        "设备详情",
        { confirmButtonText: "确定" }
      ).catch((error) => {
        if (!this.isDialogCancel(error)) {
          console.error("设备详情弹窗关闭异常", error)
        }
      })
    },
    async startDevice(row) {
      try {
        const res = await this.axios.put(`/lease/${row.id}/status`, {
          onLine: "1",
          statusDetail: "运行中",
          temperature: Number(String(row.temperature || "45").replace("°C", "")) || 45
        })
        if (res.data.code === 200) {
          this.$message.success(`设备 ${row.name} 已启动`)
          this.loadDevices()
        } else {
          this.$message.error(res.data.message || "启动失败")
        }
      } catch (error) {
        console.error("启动设备失败", error)
        this.$message.error("启动失败")
      }
    },
    async stopDevice(row) {
      try {
        const res = await this.axios.put(`/lease/${row.id}/status`, {
          onLine: "0",
          statusDetail: "已停止",
          temperature: 25
        })
        if (res.data.code === 200) {
          this.$message.success(`设备 ${row.name} 已停止`)
          this.loadDevices()
        } else {
          this.$message.error(res.data.message || "停止失败")
        }
      } catch (error) {
        console.error("停止设备失败", error)
        this.$message.error("停止失败")
      }
    }
  }
};
</script>

<style scoped>
.devices-page {
  width: 100%;
  padding: 20px;
  box-sizing: border-box;
}
.page-header {
  text-align: center;
  margin-bottom: 20px;
}
.page-header h2 {
  font-size: 50px;
  font-weight: 600;
  color: #000;
  margin: 0 0 6px 0;
}
.page-header p {
  font-size: 24px;
  color: #333;
  margin: 0;
}
.market-filters {
  display: flex;
  gap: 12px;
  align-items: center;
  background: #fff;
  border-radius: 12px;
  padding: 14px 20px;
  margin-bottom: 20px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.08);
}
.search-input { width: 300px; }
.filter-select { width: 160px; }
:deep(.el-select) {
  width: 280px !important;
}
:deep(.el-input__inner) {
  height: 50px !important;
  font-size: 30px !important;
}
:deep(.el-select) .el-input__inner {
  font-size: 30px !important;
}
.el-select-dropdown__item {
  font-size: 30px !important;
  height: 50px !important;
  line-height: 50px !important;
}
.table-card {
  background: #fff;
  border-radius: 12px;
  padding: 16px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.08);
}
:deep(.el-table) {
  --el-table-row-hover-bg-color: #f8f9ff;
  border-radius: 8px;
}
:deep(.el-table th) {
  background-color: #f5f7fa !important;
  color: black;
  font-weight: 600;
  font-size: 24px !important; 
}
:deep(.el-table td) {
  font-size: 24px !important;
  padding: 12px 0 !important;
}

:deep(.el-tag) {
  font-size: 24px !important;
  padding: 2px 12px !important;
  height: 40px;
}
:deep(.el-button) {
  font-size: 24px !important;
  padding: 8px 16px !important;
}
:deep(.el-button--small) {
  font-size: 24px !important;
  padding: 6px 14px !important;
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
</style>

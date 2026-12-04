import Vue from 'vue'
import App from './App'
import router from './router'
import ElementUI from 'element-ui'
import { MessageBox } from 'element-ui'
import 'element-ui/lib/theme-chalk/index.css'
import './assets/theme-light.css'
import VueCookies from 'vue-cookies'
import axios from 'axios'
Vue.use(VueCookies)
Vue.use(ElementUI)

Vue.config.productionTip = false

const envBaseApi = (process.env.VUE_APP_BASE_API || '').trim()
// 优先统一网关：同源 /api；兼容旧部署（前端8081直出、后端8080）自动回退直连
const runtimeBaseApi = envBaseApi || (window.location.port === '8081'
  ? `${window.location.protocol}//${window.location.hostname}:8080`
  : '/api')
const apiClient = axios.create({
  baseURL: runtimeBaseApi,
  timeout: 10000
})
const ENABLE_GLOBAL_CHAIN_POPUP = false
const CHAIN_EXCLUDE_PATHS = ['/login', '/register']
const shownChainReceiptKeys = new Set()

function normalizePath(url) {
  if (!url) return ''
  try {
    if (/^https?:\/\//i.test(url)) {
      return new URL(url).pathname || ''
    }
  } catch (e) {
    // ignore and fallback
  }
  return String(url).split('?')[0]
}

function shouldIgnoreChainNotice(config) {
  const method = (config?.method || 'get').toLowerCase()
  if (method === 'get') return true
  const path = normalizePath(config?.url)
  return CHAIN_EXCLUDE_PATHS.some((p) => path.endsWith(p) || path.includes(p))
}

function pickChainMeta(responseData) {
  const root = responseData && typeof responseData === 'object' ? responseData : {}
  const candidates = [
    root.chain,
    root.data && root.data.chain,
    root.data && root.data.buyResult && root.data.buyResult.chain,
    root
  ]
  for (const c of candidates) {
    if (!c || typeof c !== 'object') continue
    const tx = c.transactionHash || c.txHash || c.tx
    const bh = c.blockHash || c.bh
    if (tx || bh) {
      return { transactionHash: tx || '-', blockHash: bh || '-' }
    }
  }
  return null
}

apiClient.interceptors.request.use((config) => {
  const token = Vue.$cookies.get('userToken')
  if (token) {
    config.headers.Authorization = token
  }
  return config
})

apiClient.interceptors.response.use((response) => {
  try {
    if (ENABLE_GLOBAL_CHAIN_POPUP && !shouldIgnoreChainNotice(response.config)) {
      const chain = pickChainMeta(response.data)
      if (chain) {
        const key = `${normalizePath(response.config?.url)}|${chain.transactionHash}|${chain.blockHash}`
        if (!shownChainReceiptKeys.has(key)) {
          shownChainReceiptKeys.add(key)
          MessageBox.alert(
            `<div style="line-height:1.8;">交易哈希：${chain.transactionHash}<br/>区块哈希：${chain.blockHash}</div>`,
            '链上回执',
            {
              dangerouslyUseHTMLString: true,
              confirmButtonText: '知道了',
              type: 'success'
            }
          ).catch(() => {})
        }
      }
    }
  } catch (e) {
    // keep response flow stable
  }
  return response
})

Vue.prototype.axios = apiClient

new Vue({
  el: '#app',
  router,
  render: h => h(App)
})

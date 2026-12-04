import Vue from 'vue'
import VueRouter from 'vue-router'

Vue.use(VueRouter)

const routes = [
  { path: '/', component: () => import('@/views/Home') },
  { path: '/home', component: () => import('@/views/Home') },
  { path: '/market', component: () => import('@/views/Market'), meta: { auth: true, roles: ['consumer'] } },
  { path: '/devices', component: () => import('@/views/Devices'), meta: { auth: true, roles: ['consumer'] } },
  { path: '/orders', component: () => import('@/views/Orders'), meta: { auth: true, roles: ['consumer', 'provider'] } },
  { path: '/green-energy', component: () => import('@/views/GreenEnergy'), meta: { auth: true, roles: ['consumer', 'provider'] } },
  { path: '/console', component: () => import('@/views/Console'), meta: { auth: true, roles: ['consumer'] } },
  { path: '/supply', component: () => import('@/views/Supply'), meta: { auth: true, roles: ['provider'] } },
  { path: '/carbon-credit', component: () => import('@/views/CarbonCredit'), meta: { auth: true, roles: ['provider'] } },
  { path: '/green-power-market', component: () => import('@/views/green-power-market'), meta: { auth: true, roles: ['provider', 'greenPowerProvider'] } },
  { path: '/green-power-supply', component: () => import('@/views/GreenPowerSupply'), meta: { auth: true, roles: ['greenPowerProvider'] } },
  { path: '/data-board', component: () => import('@/views/databoard/DataBoard'), meta: { standalone: true } },
  { path: '/login', component: () => import('@/views/Login') },
  { path: '/register', component: () => import('@/views/Register') },
  { path: '*', redirect: '/' }
]

const router = new VueRouter({
  mode: 'hash',
  routes
})

function getCookie(name) {
  const target = `${name}=`
  const all = document.cookie ? document.cookie.split('; ') : []
  const found = all.find(v => v.indexOf(target) === 0)
  return found ? decodeURIComponent(found.substring(target.length)) : ''
}

router.beforeEach((to, from, next) => {
  const loggedIn = getCookie('isLoggedIn') === 'true'
  const userType = getCookie('userType')
  const needsAuth = !!(to.meta && to.meta.auth)
  const allowRoles = (to.meta && Array.isArray(to.meta.roles)) ? to.meta.roles : []

  if (needsAuth && !loggedIn) {
    next('/login')
    return
  }

  if (allowRoles.length > 0 && !allowRoles.includes(userType)) {
    next('/home')
    return
  }

  next()
})

export default router

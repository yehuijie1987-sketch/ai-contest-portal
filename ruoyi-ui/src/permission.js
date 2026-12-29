import router from './router'
import store from './store'
import { Message } from 'element-ui'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import { getToken } from '@/utils/auth'
import { isPathMatch } from '@/utils/validate'
import { isRelogin, eventQuery } from '@/utils/request'
import { canAccessManagement } from '@/utils/permission'

NProgress.configure({ showSpinner: false })

const whiteList = ['/login', '/register', '/sso/callback', '/portal/home', '/portal/works', '/portal/works/**', '/portal/vote', '/portal/progress', '/portal/result', '/portal/podcast']

const isWhiteList = (path) => {
  return whiteList.some(pattern => isPathMatch(pattern, path))
}

const canAccess = (to) => {
  if (!canAccessManagement(to.path, store.getters.roles || [])) return false
  const requiredRoles = to.meta.roles || []
  return !requiredRoles.length || requiredRoles.some(role => (store.getters.roles || []).includes(role))
}

const forceInitialPassword = (to, next) => {
  if (!store.getters.isDefaultModifyPwd) return false
  const portalUser = (store.getters.roles || []).some(r => r === 'team' || r === 'expert')
  const path = portalUser ? '/portal/account-security' : '/user/profile'
  if (to.path === path) return false
  next({
    path,
    query: portalUser
      ? { ...eventQuery, initial: '1', redirect: to.query.redirect || (portalUser && (store.getters.roles || []).includes('expert') ? '/portal/review' : '/portal/home') }
      : { activeTab: 'resetPwd' },
    replace: true
  })
  return true
}

router.beforeEach((to, from, next) => {
  if (Object.keys(eventQuery).some(k => to.query[k] !== eventQuery[k])) {
    return next({ path: to.path, query: { ...to.query, ...eventQuery }, hash: to.hash, replace: true })
  }
  NProgress.start()
  if (getToken()) {
    to.meta.title && store.dispatch('settings/setTitle', to.meta.title)
    if (forceInitialPassword(to, next)) {
      NProgress.done()
      return
    }
    /* has token*/
    if (to.path === '/login') {
      next({ path: '/' })
      NProgress.done()
    } else if (isWhiteList(to.path)) {
      next()
    } else {
      if (store.getters.roles.length === 0 || !store.state.permission.addRoutes.length) {
        isRelogin.show = true
        // 判断当前用户是否已拉取完user_info信息
        store.dispatch('GetInfo').then(() => {
          isRelogin.show = false
          if (forceInitialPassword(to, next)) return
          store.dispatch('GenerateRoutes').then(accessRoutes => {
            // 根据roles权限生成可访问的路由表
            router.addRoutes(accessRoutes) // 动态添加可访问路由表
            next({ ...to, replace: true }) // hack方法 确保addRoutes已完成
          })
        }).catch(err => {
            store.dispatch('LogOut').then(() => {
              Message.error(err)
              next({ path: '/' })
            })
          })
      } else {
        if (canAccess(to)) {
          next()
        } else {
          next({ path: '/401', query: { ...eventQuery, noGoBack: '1' }, replace: true })
          NProgress.done()
        }
      }
    }
  } else {
    // 没有token
    if (isWhiteList(to.path)) {
      // 在免登录白名单，直接进入
      next()
    } else {
      next(`/login?redirect=${encodeURIComponent(to.fullPath)}`) // 否则全部重定向到登录页
      NProgress.done()
    }
  }
})

router.afterEach(() => {
  NProgress.done()
})

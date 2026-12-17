import request from '@/utils/request'

// 下发学校 SSO 配置与登录跳转地址
export function ssoConfig() {
  return request({ url: '/sso/config', method: 'get' })
}

// SSO 回调：用学校票据/授权码换取本系统 token
export function ssoCallback(params) {
  return request({ url: '/sso/callback', method: 'get', params })
}

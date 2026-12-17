<template>
  <div class="sso-callback">
    <div class="sso-box p-card p-panel">
      <template v-if="!error">
        <div class="sso-spinner"></div>
        <h2>正在通过学校统一身份登录…</h2>
        <p class="sso-sub">正在校验身份并进入大赛门户，请稍候</p>
      </template>
      <template v-else>
        <div class="sso-err-icon">!</div>
        <h2>登录失败</h2>
        <p class="sso-sub">{{ error }}</p>
        <router-link to="/login" class="p-btn p-btn-sm">返回登录</router-link>
      </template>
    </div>
  </div>
</template>

<script>
import { ssoCallback } from '@/api/contest/sso'
import { setToken } from '@/utils/auth'

export default {
  name: 'SsoCallback',
  data() { return { error: '' } },
  created() {
    const params = { ...this.$route.query }
    ssoCallback(params).then(res => {
      if (res.code === 200 && res.data && res.data.token) {
        setToken(res.data.token)
        this.$store.dispatch('GetInfo').then(() => {
          const roles = this.$store.getters.roles || []
          const path = roles.includes('expert') ? '/portal/review' : '/portal/home'
          this.$router.replace(path)
        }).catch(() => { this.error = '获取用户信息失败' })
      } else {
        this.error = res.msg || 'SSO 登录失败'
      }
    }).catch(e => { this.error = (e && e.msg) || 'SSO 回调处理失败，请重试' })
  }
}
</script>

<style scoped>
.sso-callback { min-height: 100vh; display: flex; align-items: center; justify-content: center; background: var(--paper); }
.sso-box { text-align: center; padding: 48px 56px; max-width: 420px; }
.sso-box h2 { font-family: var(--font-display); font-weight: 900; color: var(--text-1); font-size: 20px; margin: 18px 0 8px; }
.sso-sub { color: var(--text-2); font-size: 14px; margin: 0 0 20px; }
.sso-spinner { width: 42px; height: 42px; margin: 0 auto; border: 3px solid var(--line-2); border-top-color: var(--neon-cyan); border-radius: 50%; animation: sso-spin 0.9s linear infinite; }
@keyframes sso-spin { to { transform: rotate(360deg); } }
.sso-err-icon { width: 42px; height: 42px; margin: 0 auto; border-radius: 50%; background: var(--danger-soft); color: var(--danger); font-size: 24px; font-weight: 900; display: flex; align-items: center; justify-content: center; }
</style>

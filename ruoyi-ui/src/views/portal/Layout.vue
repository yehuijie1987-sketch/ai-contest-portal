<template>
  <div class="portal-shell">
    <header class="portal-nav">
      <div class="nav-inner">
        <router-link to="/portal/home" class="brand">
          <img src="/contest-mark.svg" class="brand-logo" alt="" />
          <span class="brand-text">{{ event.schoolName || '高校' }}<small>AI 大赛</small></span>
        </router-link>
        <nav class="nav-links">
          <router-link to="/portal/home">首页</router-link>
          <router-link to="/portal/works">作品广场</router-link>
          <router-link to="/portal/vote">大众投票</router-link>
          <router-link to="/portal/progress">赛程进度</router-link>
          <router-link to="/portal/podcast">大赛播客</router-link>
          <router-link to="/portal/result">成绩公示</router-link>
          <router-link v-if="isExpert" to="/portal/review" class="nav-expert">专家评审</router-link>
        </nav>
        <div class="nav-user">
          <template v-if="loggedIn">
            <router-link to="/portal/registration" class="nav-link-plain">赛事报名</router-link>
            <router-link to="/portal/my-works" class="nav-link-plain">我的作品</router-link>
            <router-link to="/portal/my-info" class="nav-link-plain">{{ nickName }}</router-link>
            <router-link to="/portal/submit" class="p-btn p-btn-sm">我要投稿</router-link>
            <a href="javascript:;" class="nav-exit" @click="logout">退出</a>
          </template>
          <template v-else>
            <router-link :to="'/login?redirect=' + enc($route.fullPath)" class="p-btn p-btn-sm">登录 / 参赛</router-link>
          </template>
        </div>
      </div>
    </header>
    <main class="portal-main" :class="{ landing: $route.name === 'PortalHome' }">
      <router-view />
    </main>
    <footer class="portal-footer">
      <div class="footer-inner">
        <img src="/contest-mark.svg" class="footer-logo" alt="" />
        <p>{{ event.schoolName }} · {{ event.contestName }}</p>
        <router-link to="/" class="admin-entry">管理入口</router-link>
      </div>
    </footer>
  </div>
</template>

<script>
import { getToken } from '@/utils/auth'
import { registrationInfo } from '@/api/contest/portal'
import store from '@/store'

export default {
  name: 'PortalLayout',
  data() { return { event: {} } },
  created() { registrationInfo().then(res => { this.event = res.data || {} }) },
  computed: {
    loggedIn() {
      return !!getToken()
    },
    nickName() {
      return store.getters.nickName || store.getters.name || '个人中心'
    },
    isExpert() {
      return (store.getters.roles || []).includes('expert')
    }
  },
  methods: {
    logout() {
      this.$confirm('确定退出登录吗？', '提示', { type: 'warning' }).then(() => {
        store.dispatch('LogOut').then(() => {
          this.$router.push('/portal/home')
        })
      }).catch(() => {})
    },
    enc(p) {
      return encodeURIComponent(p)
    }
  }
}
</script>

<style scoped>
.portal-shell { min-height: 100vh; display: flex; flex-direction: column; }
.portal-nav { background: rgba(255,254,251,.94); backdrop-filter: saturate(1.3) blur(10px); border-bottom: 1px solid var(--line); position: sticky; top: 0; z-index: 100; }
.nav-inner { flex-wrap: wrap; min-height: 72px; max-width: var(--shell); margin: 0 auto; display: flex; align-items: center; padding: 10px 24px; gap: 16px; }
.brand { display: flex; align-items: center; gap: 12px; text-decoration: none; }
.brand-logo { width: 42px; height: 42px; border-radius: 10px; object-fit: cover;  }
.footer-logo { width: 26px; height: 26px; border-radius: 6px; object-fit: cover; opacity: .85; }
.brand-text { font-family: var(--font-display); font-weight: 900; font-size: 20px; color: var(--text-1); line-height: 1.1; display: flex; flex-direction: column; }
.brand-text small { font-family: var(--font-arcade); font-size: 12px; font-weight: 400; letter-spacing: .18em; color: var(--neon-cyan); }
.nav-links { display: flex; gap: 16px; flex: 1; white-space: nowrap; }
.nav-links a { position: relative; color: var(--text-2); text-decoration: none; font-family: var(--font-mono); font-size: 14px; padding: 8px 0; transition: color var(--dur-fast) var(--ease); }
.nav-links a::after { content: ""; position: absolute; left: 0; bottom: 0; width: 100%; height: 2px; background: var(--neon-cyan); box-shadow: var(--glow-cyan); transform: scaleX(0); transform-origin: left; transition: transform var(--dur) var(--ease); }
.nav-links a:hover { color: var(--text-1); }
.nav-links a:hover::after, .nav-links a.router-link-active::after { transform: scaleX(1); }
.nav-links a.router-link-active { color: var(--neon-cyan); font-weight: 700; }
.nav-user { display: flex; align-items: center; gap: 18px; }
.nav-link-plain { color: var(--text-2); text-decoration: none; font-family: var(--font-mono); font-size: 14px; transition: color var(--dur-fast); }
.nav-link-plain:hover { color: var(--neon-cyan); }
.nav-exit { color: var(--text-3); font-family: var(--font-mono); font-size: 12px; text-decoration: none; }
.nav-exit:hover { color: var(--danger); }
.portal-main { flex: 1; width: 100%; max-width: var(--shell); margin: 0 auto; padding: var(--sp-7) 24px var(--sp-9); box-sizing: border-box; overflow-x: hidden; }
.portal-main.landing { padding: 0 0 48px; max-width: none; }
.portal-footer { border-top: 1px solid var(--line); background: var(--card); }
.footer-inner { max-width: var(--shell); margin: 0 auto; padding: 26px 24px; display: flex; align-items: center; gap: 14px; color: var(--text-3); font-family: var(--font-mono); font-size: 12px; }
.footer-inner p { margin: 0; flex: 1; }
.admin-entry { color: var(--text-3); text-decoration: none; border-bottom: 1px solid var(--line-2); }
.admin-entry:hover { color: var(--neon-cyan); border-color: var(--neon-cyan); }
@media (max-width: 900px) {
  .nav-inner { height: auto; justify-content: space-between; padding: 12px 16px; gap: 12px; flex-wrap: wrap; }
  .nav-user { max-width: 100%; gap: 8px; white-space: nowrap; }
  .nav-link-plain { font-size: 13px; }
  .nav-link-plain:nth-child(3) { max-width: 70px; overflow: hidden; text-overflow: ellipsis; }
  .nav-user .p-btn { padding: 8px 10px; }
  .nav-links { display: none; }
  .portal-main:not(.landing) { padding: 24px 14px; }
}
</style>
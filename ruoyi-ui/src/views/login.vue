<template>
  <div class="login">
    <el-form ref="loginForm" :model="loginForm" :rules="loginRules" class="login-form">
      <img src="/logo.png?v=ai-contest-1" class="login-logo" alt="高校 AI 创新大赛 Logo" />
      <h3 class="title">{{ siteTitle }}</h3>
      <p v-if="schoolName" class="school-name">{{ schoolName }}</p>
      <el-form-item prop="username">
        <el-input
          v-model="loginForm.username"
          type="text"
          auto-complete="off"
          placeholder="学号 / 工号 / 登录账号"
        >
          <svg-icon slot="prefix" icon-class="user" class="el-input__icon input-icon" />
        </el-input>
      </el-form-item>
      <el-form-item prop="password">
        <el-input
          v-model="loginForm.password"
          type="password"
          auto-complete="off"
          placeholder="密码"
          @keyup.enter.native="handleLogin"
        >
          <svg-icon slot="prefix" icon-class="password" class="el-input__icon input-icon" />
        </el-input>
      </el-form-item>
      <el-form-item prop="code" v-if="captchaEnabled">
        <el-input
          v-model="loginForm.code"
          auto-complete="off"
          placeholder="验证码"
          style="width: 63%"
          @keyup.enter.native="handleLogin"
        >
          <svg-icon slot="prefix" icon-class="validCode" class="el-input__icon input-icon" />
        </el-input>
        <div class="login-code">
          <img :src="codeUrl" @click="getCode" class="login-code-img"/>
        </div>
      </el-form-item>
      <el-checkbox v-model="loginForm.rememberMe" style="margin:0px 0px 25px 0px;">记住密码</el-checkbox>
      <el-form-item style="width:100%;">
        <el-button
          :loading="loading"
          size="medium"
          type="primary"
          style="width:100%;"
          @click.native.prevent="handleLogin"
        >
          <span v-if="!loading">登 录</span>
          <span v-else>登 录 中...</span>
        </el-button>
        <!-- 旧版激活链接仍可通过 activate=1 打开；新账号使用管理员导出的初始密码。 -->
        <div style="float: right;" v-if="register">
          <router-link class="link-type" :to="{ path: '/register', query: { redirect: redirect } }">立即注册</router-link>
        </div>
      </el-form-item>
      <div v-if="ssoEnabled" class="sso-entry">
        <el-divider content-position="center">或</el-divider>
        <el-button class="sso-btn" @click.native.prevent="ssoLogin">学校统一身份登录</el-button>
      </div>
    </el-form>
    <el-dialog title="激活队员账号" :visible.sync="activateVisible" append-to-body width="min(92vw,440px)" @closed="activation={key:'',password:''}">
      <p>队长已代你报名。请向管理员领取一次性激活码，设置密码后用分配的账号登录。</p>
      <el-input v-model.trim="activation.key" placeholder="一次性激活码" maxlength="32" />
      <el-input v-model="activation.password" type="password" show-password autocomplete="new-password" placeholder="设置 10 至 20 位密码" maxlength="20" style="margin-top:14px" />
      <el-button slot="footer" type="primary" @click="activate">激活账号</el-button>
    </el-dialog>
    <!--  底部  -->
    <div class="el-login-footer">
      <span>Copyright © 2026 {{ siteTitle }} All Rights Reserved.</span>
    </div>
  </div>
</template>

<script>
import request from "@/utils/request";
import { registrationInfo } from "@/api/contest/portal";
import { getCodeImg } from "@/api/login";
import { ssoConfig } from "@/api/contest/sso";
import Cookies from "js-cookie";
import { encrypt, decrypt } from '@/utils/jsencrypt'

export default {
  name: "Login",
  data() {
    return {
      codeUrl: "",
      loginForm: {
        username: "",
        password: "",
        rememberMe: false,
        code: "",
        uuid: ""
      },
      loginRules: {
        username: [
          { required: true, trigger: "blur", message: "请输入您的账号" }
        ],
        password: [
          { required: true, trigger: "blur", message: "请输入您的密码" }
        ],
        code: [{ required: true, trigger: "change", message: "请输入验证码" }]
      },
      loading: false,
      // 验证码开关
      captchaEnabled: true,
      // 注册开关
      activateVisible: this.$route.query.activate === '1',
      activation: {key:'',password:''},
      register: false,
      siteTitle: process.env.VUE_APP_TITLE,
      schoolName: "",
      // 学校 SSO
      ssoEnabled: false,
      ssoLoginUrl: "",
      redirect: undefined
    };
  },
  watch: {
    $route: {
      handler: function(route) {
        this.redirect = route.query && route.query.redirect;
      },
      immediate: true
    }
  },
  created() {
    this.getCode();
    this.getCookie();
    this.getSso();
    registrationInfo().then(res => {
      this.register = !!res.data.canRegister
      this.schoolName = res.data.schoolName || ''
    });
  },
  methods: {
    getSso() {
      ssoConfig().then(res => {
        const d = res.data || {};
        this.ssoEnabled = !!d.enabled;
        this.ssoLoginUrl = d.loginUrl || "";
      }).catch(() => {});
    },
    ssoLogin() {
      if (this.ssoLoginUrl) window.location.href = this.ssoLoginUrl;
    },
    async activate() {
      await request({url:'/portal/activate',method:'post',data:this.activation,headers:{isToken:false,repeatSubmit:false}})
      this.activateVisible=false
      this.$message.success('账号已激活，请用分配的账号和新密码登录')
    },
    getCode() {
      getCodeImg().then(res => {
        this.captchaEnabled = res.captchaEnabled === undefined ? true : res.captchaEnabled;
        if (this.captchaEnabled) {
          this.codeUrl = "data:image/gif;base64," + res.img;
          this.loginForm.uuid = res.uuid;
        }
      });
    },
    getCookie() {
      const username = Cookies.get("username");
      const password = Cookies.get("password");
      const rememberMe = Cookies.get('rememberMe')
      this.loginForm = {
        username: username === undefined ? this.loginForm.username : username,
        password: password === undefined ? this.loginForm.password : decrypt(password),
        rememberMe: rememberMe === undefined ? false : Boolean(rememberMe)
      };
    },
    handleLogin() {
      this.$refs.loginForm.validate(valid => {
        if (valid) {
          this.loading = true;
          if (this.loginForm.rememberMe) {
            Cookies.set("username", this.loginForm.username, { expires: 30 });
            Cookies.set("password", encrypt(this.loginForm.password), { expires: 30 });
            Cookies.set('rememberMe', this.loginForm.rememberMe, { expires: 30 });
          } else {
            Cookies.remove("username");
            Cookies.remove("password");
            Cookies.remove('rememberMe');
          }
          this.$store.dispatch("Login", this.loginForm).then(() => {
            return this.$store.dispatch("GetInfo");
          }).then(res => {
            const roles = this.$store.getters.roles || [];
            const defaultPath = roles.includes("expert") ? "/portal/review" : "/portal/home";
            const go = () => this.$router.push({ path: this.redirect || defaultPath }).catch(()=>{});
            if (res.isDefaultModifyPwd) {
              const portalUser = roles.includes('expert') || roles.includes('team');
              this.$router.push({
                path: portalUser ? '/portal/account-security' : '/user/profile',
                query: portalUser
                  ? { ...this.$route.query, initial: '1', redirect: this.redirect || defaultPath }
                  : { activeTab: 'resetPwd' }
              }).catch(()=>{});
            } else {
              go();
            }
          }).catch(() => {
            this.loading = false;
            if (this.captchaEnabled) {
              this.getCode();
            }
          });
        }
      });
    }
  }
};
</script>

<style scoped>
.login-logo { display: block; width: 64px; margin: 0 auto 16px; }
.school-name { margin: -8px 0 20px; text-align: center; color: var(--text-2); font-size: 14px; }
.login-code, .register-code { float: right; width: 33%; height: 42px; }
.login-code img, .register-code img { height: 100%; max-width: 100%; cursor: pointer; }
.sso-btn { width: 100%; color: var(--ink); }
</style>

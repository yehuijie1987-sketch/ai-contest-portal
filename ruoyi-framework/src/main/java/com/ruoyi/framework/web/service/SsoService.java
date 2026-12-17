package com.ruoyi.framework.web.service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.mapper.SysRoleMapper;
import com.ruoyi.system.service.ISysUserService;

/**
 * 学校统一身份认证（SSO）对接服务
 * 配置驱动，支持 CAS / OAuth2(OIDC) / mock 三种协议适配。
 * 协议与端点均通过 sys_config（contest.sso.*）配置，拿到学校资料后填参数即可。
 * 首次登录自动建号并赋「参赛队伍」角色，学号/姓名/学院从 SSO 属性映射。
 */
@Service
public class SsoService
{
    @Autowired private ISysConfigService configService;
    @Autowired private ISysUserService userService;
    @Autowired private SysRoleMapper roleMapper;
    @Autowired private SysPermissionService permissionService;
    @Autowired private TokenService tokenService;
    @Autowired private RedisCache redisCache;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private String cfg(String key, String def)
    {
        String v = configService.selectConfigByKey(key);
        return StringUtils.isNotBlank(v) ? v.trim() : def;
    }

    public boolean enabled() { return "true".equalsIgnoreCase(cfg("contest.sso.enabled", "false")); }

    /** 下发前端 SSO 配置 + 构造学校认证中心登录跳转地址 */
    public Map<String, Object> getConfig()
    {
        Map<String, Object> r = new HashMap<>();
        boolean en = enabled();
        r.put("enabled", en);
        if (!en) return r;
        String protocol = cfg("contest.sso.protocol", "cas");
        String serverUrl = cfg("contest.sso.serverUrl", "");
        String callbackUrl = cfg("contest.sso.callbackUrl", "");
        r.put("protocol", protocol);
        r.put("callbackUrl", callbackUrl);
        String state = UUID.randomUUID().toString().replace("-", "");
        redisCache.setCacheObject("contest:sso:state:" + state, "1", 5, java.util.concurrent.TimeUnit.MINUTES);
        r.put("state", state);
        String loginUrl;
        if ("oauth2".equalsIgnoreCase(protocol))
        {
            String clientId = cfg("contest.sso.clientId", "");
            String scope = cfg("contest.sso.scope", "openid profile");
            String authorizePath = cfg("contest.sso.authorizePath", "/oauth2/authorize");
            r.put("clientId", clientId);
            loginUrl = serverUrl + authorizePath + "?response_type=code&client_id=" + enc(clientId)
                    + "&redirect_uri=" + enc(callbackUrl) + "&scope=" + enc(scope) + "&state=" + state;
        }
        else if ("mock".equalsIgnoreCase(protocol))
        {
            loginUrl = callbackUrl + "?mock=1&state=" + state;
        }
        else // cas
        {
            loginUrl = serverUrl + "/login?service=" + enc(callbackUrl);
        }
        r.put("loginUrl", loginUrl);
        return r;
    }

    /**
     * SSO 回调：校验票据/授权码 → 取用户属性 → 自动建号/匹配 → 签发本系统 token
     * @param params 回调参数（cas: ticket; oauth2: code,state; mock: studentNo,realName,college）
     */
    public Map<String, Object> callback(Map<String, String> params)
    {
        if (!enabled()) throw new ServiceException("SSO 未启用");
        String protocol = cfg("contest.sso.protocol", "cas");
        Map<String, String> attrs;
        if ("mock".equalsIgnoreCase(protocol))
        {
            attrs = new HashMap<>();
            attrs.put("studentNo", params.getOrDefault("studentNo", "sso_test_001"));
            attrs.put("realName", params.getOrDefault("realName", "SSO测试用户"));
            attrs.put("college", params.getOrDefault("college", "信息学院"));
        }
        else if ("oauth2".equalsIgnoreCase(protocol))
        {
            String state = params.get("state");
            if (StringUtils.isBlank(state) || !Boolean.TRUE.equals(redisCache.hasKey("contest:sso:state:" + state)))
                throw new ServiceException("state 校验失败，请重新登录");
            redisCache.deleteObject("contest:sso:state:" + state);
            String code = params.get("code");
            if (StringUtils.isBlank(code)) throw new ServiceException("缺少授权码 code");
            attrs = oauth2Exchange(code);
        }
        else // cas
        {
            String ticket = params.get("ticket");
            if (StringUtils.isBlank(ticket)) throw new ServiceException("缺少 CAS ticket");
            attrs = casValidate(ticket);
        }

        String studentNo = attrs.get("studentNo");
        if (StringUtils.isBlank(studentNo)) throw new ServiceException("SSO 未返回学号/工号，无法登录");
        String realName = StringUtils.isNotBlank(attrs.get("realName")) ? attrs.get("realName") : studentNo;
        String college = attrs.get("college");

        SysUser user = userService.selectUserByUserName(studentNo);
        boolean isNew = false;
        if (user == null)
        {
            user = new SysUser();
            user.setUserName(studentNo);
            user.setNickName(realName);
            user.setPassword(SecurityUtils.encryptPassword(UUID.randomUUID().toString()));
            user.setStatus("0");
            user.setPwdUpdateDate(new Date());
            user.setRoleIds(new Long[]{ teamRoleId() });
            user.setCreateBy("sso");
            user.setRemark(college);
            userService.insertUser(user);
            isNew = true;
        }
        if ("1".equals(user.getStatus())) throw new ServiceException("账号已停用，请联系管理员");

        Set<String> permissions = permissionService.getMenuPermission(user);
        LoginUser loginUser = new LoginUser(user.getUserId(), user.getDeptId(), user, permissions);
        String token = tokenService.createToken(loginUser);

        Map<String, Object> r = new HashMap<>();
        r.put("token", token);
        r.put("userName", studentNo);
        r.put("realName", realName);
        r.put("isNew", isNew);
        return r;
    }

    private Long teamRoleId()
    {
        String key = cfg("contest.sso.defaultRole", "team");
        SysRole q = new SysRole();
        q.setRoleKey(key);
        List<SysRole> roles = roleMapper.selectRoleList(q);
        if (roles == null || roles.isEmpty()) throw new ServiceException("默认角色 " + key + " 不存在");
        return roles.get(0).getRoleId();
    }

    /** CAS 票据校验：GET serverUrl/serviceValidate?ticket&service，解析 XML 用户与属性 */
    private Map<String, String> casValidate(String ticket)
    {
        String serverUrl = cfg("contest.sso.serverUrl", "");
        String validatePath = cfg("contest.sso.casValidatePath", "/serviceValidate");
        String callbackUrl = cfg("contest.sso.callbackUrl", "");
        String url = serverUrl + validatePath + "?ticket=" + enc(ticket) + "&service=" + enc(callbackUrl);
        String body = httpGet(url, null);
        if (body == null || body.contains("authenticationFailure"))
            throw new ServiceException("CAS 票据校验失败");
        Map<String, String> attrs = new HashMap<>();
        Matcher um = Pattern.compile("<cas:user>\\s*([^<]+?)\\s*</cas:user>").matcher(body);
        String user = um.find() ? um.group(1).trim() : null;
        if (user == null) throw new ServiceException("CAS 未返回用户");
        attrs.put("studentNo", mapAttr(body, cfg("contest.sso.attr.studentNo", "username"), user));
        attrs.put("realName", mapAttr(body, cfg("contest.sso.attr.realName", "name"), user));
        attrs.put("college", mapAttr(body, cfg("contest.sso.attr.college", "college"), null));
        return attrs;
    }

    private String mapAttr(String xml, String attrName, String def)
    {
        Matcher m = Pattern.compile("<cas:" + Pattern.quote(attrName) + ">\\s*([^<]+?)\\s*</cas:" + Pattern.quote(attrName) + ">").matcher(xml);
        return m.find() ? m.group(1).trim() : def;
    }

    /** OAuth2 授权码换 token，再取 userinfo */
    private Map<String, String> oauth2Exchange(String code)
    {
        String serverUrl = cfg("contest.sso.serverUrl", "");
        String tokenPath = cfg("contest.sso.tokenPath", "/oauth2/token");
        String userinfoPath = cfg("contest.sso.userinfoPath", "/oauth2/userinfo");
        String clientId = cfg("contest.sso.clientId", "");
        String clientSecret = cfg("contest.sso.clientSecret", "");
        String callbackUrl = cfg("contest.sso.callbackUrl", "");
        String form = "grant_type=authorization_code&code=" + enc(code) + "&client_id=" + enc(clientId)
                + "&client_secret=" + enc(clientSecret) + "&redirect_uri=" + enc(callbackUrl);
        String tokenResp = httpPostForm(serverUrl + tokenPath, form);
        JSONObject tj = JSON.parseObject(tokenResp);
        String accessToken = tj.getString("access_token");
        if (StringUtils.isBlank(accessToken)) throw new ServiceException("OAuth2 换取 token 失败：" + tokenResp);
        String userInfo = httpGet(serverUrl + userinfoPath, accessToken);
        JSONObject uj = JSON.parseObject(userInfo);
        Map<String, String> attrs = new HashMap<>();
        attrs.put("studentNo", uj.getString(cfg("contest.sso.attr.studentNo", "username")));
        attrs.put("realName", uj.getString(cfg("contest.sso.attr.realName", "name")));
        attrs.put("college", uj.getString(cfg("contest.sso.attr.college", "college")));
        return attrs;
    }

    private String httpGet(String url, String bearer)
    {
        try
        {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15)).GET();
            if (bearer != null) b.header("Authorization", "Bearer " + bearer);
            HttpResponse<String> resp = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
            return resp.body();
        }
        catch (Exception e) { throw new ServiceException("SSO 请求失败：" + e.getMessage()); }
    }

    private String httpPostForm(String url, String form)
    {
        try
        {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form)).build();
            return http.send(req, HttpResponse.BodyHandlers.ofString()).body();
        }
        catch (Exception e) { throw new ServiceException("SSO 请求失败：" + e.getMessage()); }
    }

    private static String enc(String s) { return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8); }
}

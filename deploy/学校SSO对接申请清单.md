# 学校 SSO 对接申请清单（给学校网络中心/信息化办）

本系统已内置配置驱动的 SSO 模块（CAS / OAuth2-OIDC 双适配 + 首次登录自动建号）。
拿到学校资料后，只需在「系统管理 → 参数设置」填参数即可启用，无需改代码。

## 一、向学校申请/确认的事项

| # | 事项 | 说明 | 我方提供 |
|---|---|---|---|
| 1 | 认证协议 | CAS 还是 OAuth2/OIDC？（高校多为 CAS） | — |
| 2 | 认证中心地址 | 如 https://sso.hebau.edu.cn（CAS）或授权服务器基址 | — |
| 3 | 应用注册凭证 | 在学校认证中心注册本应用，获取 appId/clientId 与 clientSecret | 应用名称「高校 AI 创新大赛门户」 |
| 4 | 回调地址白名单 | 把本系统回调 URL 加入学校允许列表 | **https://<我方域名>/sso/callback** |
| 5 | 端点路径 | CAS：login / serviceValidate 路径；OAuth2：authorize / token / userinfo 路径 | — |
| 6 | 用户属性字段 | 返回报文里 学号/工号、姓名、学院 对应的字段名 | 需要：学号(唯一)、姓名、学院 |
| 7 | 测试账号 | 提供 1-2 个测试师生账号供联调 | — |
| 8 | 网络要求 | 是否需 HTTPS/备案域名、是否限制回调域名 | 我方将上 HTTPS |

## 二、拿到资料后填这些参数（系统管理→参数设置）

| 参数键 | 填什么 |
|---|---|
| contest.sso.enabled | true |
| contest.sso.protocol | cas 或 oauth2（按学校实际） |
| contest.sso.serverUrl | 学校认证中心基址 |
| contest.sso.clientId | 学校给的 appId/clientId |
| contest.sso.clientSecret | 学校给的密钥（OAuth2 需要） |
| contest.sso.callbackUrl | https://<我方域名>/sso/callback |
| contest.sso.casValidatePath | CAS 票据校验路径（默认 /serviceValidate） |
| contest.sso.authorizePath / tokenPath / userinfoPath | OAuth2 三个端点路径 |
| contest.sso.attr.studentNo / realName / college | 学校报文里学号/姓名/学院字段名 |
| contest.sso.defaultRole | team（首次登录自动赋「参赛队伍」角色） |

## 三、账号映射规则（已实现）

- SSO 验证通过 → 以学号为用户名查本系统账号。
- 不存在 → 自动创建（昵称=姓名，随机密码，状态正常，赋「参赛队伍」角色，学院写入备注），无需首登改密。
- 已存在 → 直接登录（保留原角色，专家/管理员账号不受影响）。
- 停用账号 → 拒绝登录。
- 登录成功签发本系统 token，后续投稿/投票/评审走原有权限体系。

## 四、联调步骤

1. 先用内置 mock 模式自测全流程（已验证：自动建号→team角色→进门户）。
2. 学校资料到位后，protocol 改 cas/oauth2，填端点与凭证，enabled=true。
3. 用学校测试账号走「学校统一身份登录」按钮 → 跳转学校认证 → 回调 → 进门户。
4. 核对自动建号的学号/姓名/学院是否正确（属性映射不对就调 attr.* 参数）。

## 五、安全说明

- OAuth2 回调带 state 防 CSRF（服务端 Redis 校验，5 分钟有效）。
- CAS 票据由服务端向学校 serviceValidate 校验，不信任前端。
- clientSecret 仅存服务端参数，不下发前端。
- /sso/config 与 /sso/callback 匿名放行，其余接口仍需 token。

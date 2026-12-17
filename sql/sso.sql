-- ============================================================
-- 学校统一身份认证（SSO）对接参数
-- 配置驱动：protocol 可选 cas / oauth2 / mock
-- 拿到学校网络中心资料后，填 serverUrl/clientId/clientSecret/callbackUrl/属性映射，
-- 并将 enabled 置 true、protocol 设为学校实际协议即可。
-- ============================================================
delete from sys_config where config_key like 'contest.sso.%';
insert into sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark) values
('SSO-启用开关',        'contest.sso.enabled',        'false',            'Y', 'admin', sysdate(), '是否启用学校统一身份登录'),
('SSO-协议',            'contest.sso.protocol',       'cas',              'Y', 'admin', sysdate(), 'cas / oauth2 / mock'),
('SSO-认证中心地址',    'contest.sso.serverUrl',      '',                 'Y', 'admin', sysdate(), '学校认证中心基址，如 https://sso.hebau.edu.cn'),
('SSO-客户端ID',        'contest.sso.clientId',       '',                 'Y', 'admin', sysdate(), 'OAuth2 clientId / CAS 服务标识'),
('SSO-客户端密钥',      'contest.sso.clientSecret',   '',                 'Y', 'admin', sysdate(), 'OAuth2 clientSecret'),
('SSO-回调地址',        'contest.sso.callbackUrl',    '',                 'Y', 'admin', sysdate(), '本系统回调完整URL，如 https://域名/sso/callback'),
('SSO-OAuth2 scope',    'contest.sso.scope',          'openid profile',   'Y', 'admin', sysdate(), 'OAuth2 授权范围'),
('SSO-OAuth2授权路径',  'contest.sso.authorizePath',  '/oauth2/authorize','Y', 'admin', sysdate(), 'OAuth2 authorize 端点路径'),
('SSO-OAuth2令牌路径',  'contest.sso.tokenPath',      '/oauth2/token',    'Y', 'admin', sysdate(), 'OAuth2 token 端点路径'),
('SSO-OAuth2用户路径',  'contest.sso.userinfoPath',   '/oauth2/userinfo', 'Y', 'admin', sysdate(), 'OAuth2 userinfo 端点路径'),
('SSO-CAS校验路径',     'contest.sso.casValidatePath','/serviceValidate', 'Y', 'admin', sysdate(), 'CAS 票据校验端点路径'),
('SSO-学号属性名',      'contest.sso.attr.studentNo', 'username',         'Y', 'admin', sysdate(), 'SSO返回中学号/工号字段名'),
('SSO-姓名属性名',      'contest.sso.attr.realName',  'name',             'Y', 'admin', sysdate(), 'SSO返回中姓名字段名'),
('SSO-学院属性名',      'contest.sso.attr.college',   'college',          'Y', 'admin', sysdate(), 'SSO返回中学院字段名'),
('SSO-默认角色',        'contest.sso.defaultRole',    'team',             'Y', 'admin', sysdate(), '首次登录自动赋予的角色key');

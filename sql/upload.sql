-- ============================================================
-- 作品文件上传配置（高并发直传架构）
-- mode=oss：前端直传阿里云OSS（STS分片断点续传），应用服务器只签发凭证，扛高并发上传
-- mode=local：服务器中转上传（/common/upload），仅用于无OSS时本地联调
-- 生产用 oss：填 bucket/accessKeyId/accessKeySecret/roleArn/cdnPrefix，mode置oss
-- ============================================================
delete from sys_config where config_key like 'contest.upload.%' or config_key like 'contest.oss.%';
insert into sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark) values
('上传-模式',          'contest.upload.mode',        'local',                    'Y', 'admin', sysdate(), 'oss=直传对象存储 / local=服务器中转'),
('OSS-地域',           'contest.oss.region',         'oss-cn-beijing',           'Y', 'admin', sysdate(), 'OSS region'),
('OSS-STS地域',        'contest.oss.stsRegion',      'cn-beijing',                'Y', 'admin', sysdate(), 'STS 服务地域（与 OSS region 不同）'),
('OSS-Bucket',         'contest.oss.bucket',         '',                         'Y', 'admin', sysdate(), 'OSS bucket 名'),
('OSS-Endpoint',       'contest.oss.endpoint',       'oss-cn-beijing.aliyuncs.com','Y','admin', sysdate(), 'OSS endpoint'),
('OSS-AccessKeyId',    'contest.oss.accessKeyId',    '',                         'Y', 'admin', sysdate(), 'RAM 用户 AccessKeyId'),
('OSS-AccessKeySecret','contest.oss.accessKeySecret','',                         'Y', 'admin', sysdate(), 'RAM 用户 AccessKeySecret'),
('OSS-RoleArn',        'contest.oss.roleArn',        '',                         'Y', 'admin', sysdate(), 'STS 角色 ARN（acs:ram::uid:role/xxx）'),
('OSS-上传目录',       'contest.oss.dir',            'contest/',                 'Y', 'admin', sysdate(), '对象 key 前缀'),
('OSS-凭证有效期秒',   'contest.oss.expireSeconds',  '3600',                     'Y', 'admin', sysdate(), 'STS 临时凭证有效期'),
('OSS-CDN前缀',        'contest.oss.cdnPrefix',      '',                         'Y', 'admin', sysdate(), '访问URL前缀（CDN域名或bucket域名）'),
('OSS-单文件上限MB',   'contest.oss.maxSizeMB',      '500',                      'Y', 'admin', sysdate(), '单文件大小上限');

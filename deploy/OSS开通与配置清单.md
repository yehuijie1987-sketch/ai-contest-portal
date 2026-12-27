# 阿里云 OSS 开通与配置清单（作品高并发直传）

## 为什么用 OSS 直传
投稿截止前的上传洪峰是带宽/IO 密集型（视频几十~几百MB）。若文件经应用服务器中转，几千并发会瞬间打满服务器带宽与磁盘 IO。
**直传架构**：应用服务器只签发上传凭证（毫秒级轻操作），文件由学生浏览器直传 OSS，大流量完全绕过应用服务器；服务器只写作品元数据。这是扛几千并发上传的根本。

## 一、要开通/配置的资源

| # | 资源 | 配置要点 |
|---|---|---|
| 1 | OSS Bucket | 地域华北2北京（与服务器同地域）；标准存储；读写权限「公共读」（作品需浏览）或私有+CDN回源 |
| 2 | RAM 用户 | 创建 RAM 用户，生成 AccessKeyId/AccessKeySecret（仅用于服务端签发 STS，勿泄露） |
| 3 | RAM 角色 | 创建角色，信任上述 RAM 用户；授权策略限定 oss:PutObject/分片上传 等到 bucket/contest/* |
| 4 | Bucket CORS | 允许来源=我方域名；允许 Methods=PUT/POST/GET；允许 Headers=*；暴露 ETag |
| 5 | CDN（可选） | 加速域名回源 OSS，作品广场浏览/视频播放走 CDN |
| 6 | 生命周期（可选） | 临时分片碎片自动清理 |

## 二、拿到后填这些参数（系统管理→参数设置）

| 参数键 | 填什么 |
|---|---|
| contest.upload.mode | oss |
| contest.oss.region | oss-cn-beijing |
| contest.oss.stsRegion | cn-beijing（STS 服务地域，与 OSS region 不同，必须分开） |
| contest.oss.bucket | 你的 bucket 名 |
| contest.oss.endpoint | oss-cn-beijing.aliyuncs.com |
| contest.oss.accessKeyId | RAM 用户 AccessKeyId |
| contest.oss.accessKeySecret | RAM 用户 AccessKeySecret |
| contest.oss.roleArn | acs:ram::<主账号UID>:role/<角色名> |
| contest.oss.dir | contest/ |
| contest.oss.expireSeconds | 3600 |
| contest.oss.cdnPrefix | https://<CDN域名> 或 https://<bucket>.oss-cn-beijing.aliyuncs.com |
| contest.oss.maxSizeMB | 500 |

## 三、上传流程（已实现）

1. 前端调 /portal/upload/sts 拿 STS 临时凭证（服务端 AssumeRole，限定 contest/* 目录最小权限，1小时有效）。
2. 前端 ali-oss SDK 用凭证 multipartUpload 分片直传（partSize 1MB、并发4、进度回调、checkpoint 断点续传存 localStorage）。
3. 上传完成得到文件 URL（cdnPrefix/key），写入作品 demoUrl/coverUrl。
4. 提交作品只写元数据（短事务），文件已在 OSS。

## 四、本地联调模式
未开通 OSS 时 contest.upload.mode=local，参赛者通过 `/portal/upload/local` 上传，接口校验投稿阶段、参赛资格和编辑权限。上传文件不再通过 `/profile/upload` 或 `/common/download/resource` 直接读取，统一经受控预览接口鉴权。

## 五、安全
- STS 凭证最小权限（仅 contest/* 上传），1小时过期。
- AccessKeySecret 仅存服务端参数，不下发前端。
- /portal/upload/sts、/policy 需登录；config 匿名（仅模式/bucket，无密钥）。
- 作品 URL 仍走 D1 协议白名单校验（http/https）。
- 当前逐次鉴权、下架即失效的受控预览覆盖本地存储。OSS 当前仍保存 `cdnPrefix/key` 直链，私有 Bucket、CDN 私有回源和短时签名读取必须在正式 OSS 环境单独实施与验收；不得将本地预览的验收结果等同于 OSS 私有化完成。

## 六、压测口径（部署后）
上传洪峰压测应模拟「N 个用户同时直传 OSS + 提交元数据」：OSS 直传带宽由 OSS 承担（弹性），应用服务器只压 /sts 签发 + 投稿元数据写入。重点测服务器侧 /sts 与投稿接口在几千并发下的表现，以及 OSS 带宽/请求配额。

# 高校 AI 创新大赛门户 — 使用与部署文档

基于 RuoYi-Vue 3.9.2（springboot3 分支，Spring Boot 3.5 + JDK17 + Vue2 + Element UI），
参考 yuncuxiao.cn 逆向分析复刻的大赛全生命周期管理系统。

[报名管理、Excel 模板和存量库升级说明](docs/报名管理/使用与升级.md)

## 功能总览

**参赛门户**（`/portal/home`，无需登录可浏览）
- 首页：赛程进度、公告、统计、人气榜
- 作品广场：搜索/赛道筛选/最新最热排序、作品详情、分享码链接
- 大众投票：排行榜、每人每作品 1 票、每日/总票数限制、可撤回
- 赛程进度、成绩公示、大赛播客（播放计数/收藏）
- 登录后可：参赛确认、动态表单投稿、我的作品、过程材料、收藏

**管理后台**（`/index`，RuoYi 原生 RBAC）
- 大赛管理：赛程 / 报名管理 / 作品（上下架、状态、评审同步）/ 投票（明细、实时榜、强制撤回）/ 播客 / 奖项配置 / 获奖公示 / 动态表单配置
- 系统管理：用户、角色、菜单、字典、参数、公告（RuoYi 原生）

## 账号与登录

| 角色 | 账号 | 初始密码 | 说明 |
|---|---|---|---|
| 超级管理员 | admin | admin123 | **上线后立即修改** |
| 学生/老师 | 自助注册或管理员批量导入 | 123456 | 首次登录强制改密（已开启） |

- 图形验证码已关闭，登录 = 账号 + 密码
- 自助注册受系统参数控制，报名方式按赛事设置
- 学生登录后默认进入门户首页；管理入口在门户页脚

## 关键参数（系统管理 → 参数设置）

| 键 | 默认 | 说明 |
|---|---|---|
| contest.vote.totalLimit | 10 | 每人整个投票期总票数 |
| contest.vote.dailyLimit | 5 | 每人每日票数 |
| contest.vote.intervalSeconds | 3 | 两次投票最小间隔（防脚本） |
| contest.review.syncUrl | 空 | 专家评审系统作品接收端点 |
| contest.review.syncKey | 空 | 同步鉴权密钥 |
| sys.user.initPassword | 123456 | 新建用户初始密码 |

## 评审系统打通

作品提交后自动 POST 到 `contest.review.syncUrl`，载荷：
```json
{ "key": "同步密钥", "works": [{ "workName": "...", "leaderNo": "组长学号",
  "teacherName": "任课老师", "track": "A", "direction": "...",
  "demoUrl": "...", "materialUrl": "...", "shareCode": "...", "projectId": 1 }] }
```
字段对齐专家评审系统导入表（作品名称/组长学号/评审老师姓名/演示地址/过程材料链接）。
**待办**：在专家评审系统（QwenWork Pages）侧增加对应接收端点，把作品写入评审池；
配置好 URL/密钥后，门户「作品管理 → 同步评审」可手动补推。

## 高并发设计（5000 人同时在线口径）

- 投票全程 Redis 原子操作（INCR/SADD/ZSET），每 2 秒批量落库，每 30 秒回写冗余计数
- 防刷：每人每作品 1 票（SET 去重）+ 每日/总上限 + 最小间隔 + IP/设备指纹记录
- 赛程列表 30 秒本地缓存；作品可投票性 1 小时 Redis 缓存
- 排行榜直接读 Redis ZSET，不查库
- Druid 连接池 50，生产 MySQL max_connections=600、buffer_pool 2G
- 前端静态资源由 Nginx 直出，建议加 CDN

## 实测验证结果（本机已通过）

| 项目 | 结果 |
|---|---|
| 后端编译 | 8 模块全部 BUILD SUCCESS（含 ruoyi-contest 业务模块） |
| 全链路用例 `test/e2e-test.mjs` | **49 通过 / 0 失败**（登录/参赛确认/投稿/重名与必填校验/广场/分享码/材料/投票/撤回/收藏/播客/公示/动态表单热配置/权限边界/数据清理） |
| 并发压测 `test/load-test.mjs` | **全部通过**：500 并发混合读 2500 请求 0 错误（p50≈114ms / p95≈373ms / p99≈498ms）；200 用户同时投票 0 丢失（Redis 计数=200，DB 落库=200）；200 并发重复投票全部拒绝 |

> 本机压测口径为 500 并发读 + 200 并发投票。**5000 人同时在线需在云服务器（4核8G+Redis）复测**，架构已按该口径设计（见上）。

复跑：
```bash
node test/e2e-test.mjs http://localhost:8080
node test/load-test.mjs http://localhost:8080
```

## 本地开发

```bash
# 依赖（macOS）：JDK17 + Maven + MySQL + Redis
# MySQL root 密码设为 123456，新库按报名管理升级说明的顺序导入 SQL
# （导入务必加 --default-character-set=utf8mb4，否则中文乱码）

# 后端 :8080
bash bin/run-local.sh
# 或：java -DLOG_PATH=./logs -jar ruoyi-admin/target/ruoyi-admin.jar

# 前端两种方式：
# 1) 开发模式（热更新）
cd ruoyi-ui && NODE_OPTIONS=--openssl-legacy-provider npm run dev
# 2) 预览已构建的 dist（静态 + /prod-api 代理到 8080）
node bin/serve-portal.mjs 8090     # 访问 http://localhost:8090
```

## 生产部署

见 `deploy/云服务器购买清单.md` 与 `deploy/deploy.sh`（Ubuntu 一键部署）。

## 目录结构

```
contest-portal/
├── ruoyi-admin/        启动入口（端口8080）
├── ruoyi-contest/      ★大赛业务模块（本次新增）
│   └── src/main/java/com/ruoyi/contest/
│       ├── domain/     12个实体
│       ├── mapper/     注解式MyBatis
│       ├── service/    赛程/作品/投票/收藏/播客/表单/评审同步
│       └── controller/ 门户公开+用户接口 / 管理端接口
├── ruoyi-ui/           Vue2前端
│   └── src/views/portal/   ★门户10页
│   └── src/views/contest/  ★管理端7页
├── sql/contest.sql     ★业务建表+初始数据+菜单
└── deploy/             一键部署+购买清单
```
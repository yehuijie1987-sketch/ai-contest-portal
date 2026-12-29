# 高校 AI 大赛作品管理系统

通用多高校参赛与评审门户，基于 RuoYi-Vue 3.9.2、Spring Boot 3、Vue 2 和 Element UI 二次开发。系统覆盖学校与赛事、团队报名、学号/工号登录、协作投稿、专家评审、大众投票、自动划奖和成绩公示。

## 主要能力

- 多学校、同校多赛事和学校/赛事级授权；
- 队长整队填报、名单导入、邀请入队和变更审核；
- 学号/工号登录、随机初始密码批量导出、首次登录强制改密；
- 团队草稿、材料协作、投稿期撤回、运营退回修改及评分快照；
- 版本化评审方案、盲评脱敏、专家分组、补交复评和定稿重开；
- 大众投票、奖项配置、自动划奖、公示和个人中心；
- 角色化首页、参赛三步引导、作品详情和本地资源受控在线预览。

## 技术结构

```text
ruoyi-admin       应用入口、通用控制器和系统配置
ruoyi-contest     大赛业务、报名、作品、评审和受控预览
ruoyi-framework   安全、拦截器和框架配置
ruoyi-system      用户、角色、菜单、参数和公告
ruoyi-ui          门户、专家工作台及管理后台
sql               初始化与增量迁移脚本
deploy            部署与存储配置说明
docs              业务使用和升级文档
```

## 构建

要求 JDK 17、Maven 3.9、Node.js 和 MySQL 8、Redis。

启动前必须通过环境变量或外部生产配置提供 `TOKEN_SECRET`、`DB_PASSWORD`。数据库默认使用 `contest_app` 最小权限账号，可通过 `DB_USERNAME` 调整；Redis 密码通过 `REDIS_PASSWORD` 注入。调试日志、devtools 和 API 文档默认关闭，仅在本机开发时按需开启。

```bash
mvn -pl ruoyi-admin -am clean package -DskipTests
cd ruoyi-ui
npm install
npm run build:prod
```

后端完整测试：

```bash
mvn -pl ruoyi-admin -am test
```

## 数据库

全新数据库按顺序执行14个脚本：

```text
ry_20261117 → quartz → contest → review → roles → sso → upload
→ tenant → registration → team → review_plan → captain → account_login
→ user_feedback_20261227
```

已有 `de760a4` 数据库只需执行 `sql/user_feedback_20261227.sql`，升级前必须备份。生产环境须稳定配置 `CREDENTIAL_ENCRYPTION_KEY`，多实例保持一致。

## 使用文档

- `README-大赛门户.md`：功能、架构和部署总说明；
- `docs/报名管理/使用与升级.md`：报名、账号和名单流程；
- `docs/评审方案/使用与升级.md`：评审配置和评分规则；
- `docs/用户反馈优化-20261227.md`：本轮优化范围、迁移与验收边界；
- `deploy/OSS开通与配置清单.md`：对象存储及安全边界。

## 受控预览边界

本地 `/profile/upload` 资源通过 `/portal/works/{projectId}/resource/{type}` 按公开状态、团队、专家和运营权限逐次校验，过程材料按材料 ID 单独授权。Nginx 和通用下载接口不再直接暴露比赛上传文件。

OSS 私有 Bucket、CDN 私有回源和短时签名读取仍需在正式 OSS 环境单独实施与验收。浏览器在线播放无法从技术上绝对禁止另存、抓包或录屏，外部平台内容也不受本站下架控制。

## 开源说明

本项目保留 RuoYi-Vue 开源许可证和相关版权声明。界面中的大赛品牌属于本项目建设方，若依框架版本不作为系统功能版本展示。

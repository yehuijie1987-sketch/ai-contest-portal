#!/usr/bin/env bash
# ============================================================
# 高校 AI 创新大赛门户 一键部署脚本（Ubuntu 22.04 / 24.04，4核8G）
# 用法：sudo bash deploy.sh
# 前提：已将 contest-portal 整个目录上传到服务器 /opt/contest-portal
# ============================================================
set -euo pipefail

APP_DIR=/opt/contest-portal
DB_NAME=contest_portal
DB_PASS="${DB_PASS:-$(openssl rand -hex 24)}"
TOKEN_SECRET="${TOKEN_SECRET:-$(openssl rand -hex 40)}"
REDIS_PASSWORD="${REDIS_PASSWORD:-$(openssl rand -hex 24)}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-$(openssl rand -hex 12)}"
SERVER_NAME="${SERVER_NAME:-_}"      # 域名，没有就用 _

echo "==> 1/7 安装基础依赖（JDK17 / MySQL / Redis / Nginx / Maven）"
export DEBIAN_FRONTEND=noninteractive
apt-get update -y
apt-get install -y openjdk-17-jdk mysql-server redis-server nginx maven curl apache2-utils

echo "==> 2/7 配置 MySQL"
systemctl enable --now mysql
mysql <<EOF
CREATE DATABASE IF NOT EXISTS ${DB_NAME} DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE USER IF NOT EXISTS 'contest_app'@'localhost' IDENTIFIED BY '${DB_PASS}';
ALTER USER 'contest_app'@'localhost' IDENTIFIED BY '${DB_PASS}';
GRANT SELECT, INSERT, UPDATE, DELETE ON ${DB_NAME}.* TO 'contest_app'@'localhost';
FLUSH PRIVILEGES;
EOF
# 高并发参数
cat > /etc/mysql/mysql.conf.d/contest.cnf <<'EOF'
[mysqld]
max_connections = 600
innodb_buffer_pool_size = 2G
innodb_flush_log_at_trx_commit = 2
sync_binlog = 0
EOF
systemctl restart mysql

echo "==> 3/7 导入数据库"
for f in ry_20261117 quartz contest review roles sso upload tenant registration team review_plan captain account_login; do
  mysql --default-character-set=utf8mb4 ${DB_NAME} < "${APP_DIR}/sql/${f}.sql"
done
ADMIN_HASH="$(printf "%s\n" "${ADMIN_PASSWORD}" | htpasswd -niBC 10 admin | cut -d: -f2)"
mysql --default-character-set=utf8mb4 "${DB_NAME}" <<EOF
UPDATE sys_user SET password='${ADMIN_HASH}' WHERE user_name='admin';
UPDATE sys_user SET status='1' WHERE user_name='ry';
EOF
id -u contest >/dev/null 2>&1 || useradd --system --home "${APP_DIR}" --shell /usr/sbin/nologin contest

echo "==> 4/7 配置 Redis"
systemctl enable --now redis-server
printf '\nrequirepass %s\n' "${REDIS_PASSWORD}" >> /etc/redis/redis.conf
systemctl restart redis-server

echo "==> 5/7 构建后端"
cd "${APP_DIR}"
# 生产数据源覆盖
cat > ruoyi-admin/src/main/resources/application-prod-druid.yml <<EOF
server:
    address: 127.0.0.1
token:
    secret: "${TOKEN_SECRET}"
springdoc:
    api-docs:
        enabled: false
    swagger-ui:
        enabled: false
spring:
    data:
        redis:
            password: "${REDIS_PASSWORD}"
    datasource:
        druid:
            master:
                url: jdbc:mysql://localhost:3306/${DB_NAME}?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&serverTimezone=GMT%2B8&allowPublicKeyRetrieval=true
                username: contest_app
                password: ${DB_PASS}
EOF
mvn -q clean package -DskipTests
cp ruoyi-admin/target/ruoyi-admin.jar /opt/contest-portal/ruoyi-admin.jar
mkdir -p "${APP_DIR}/uploadPath" "${APP_DIR}/logs"
chown -R contest:contest "${APP_DIR}/uploadPath" "${APP_DIR}/logs" "${APP_DIR}/ruoyi-admin.jar"
chown root:contest "${APP_DIR}/ruoyi-admin/src/main/resources/application-prod-druid.yml"
chmod 640 "${APP_DIR}/ruoyi-admin/src/main/resources/application-prod-druid.yml"
(umask 077; printf '%s\n' "${ADMIN_PASSWORD}" > /root/contest-admin-initial)

echo "==> 6/7 构建前端"
cd "${APP_DIR}/ruoyi-ui"
export NODE_OPTIONS=--openssl-legacy-provider
npm install --registry=https://registry.npmmirror.com
npm run build:prod
mkdir -p /var/www/contest
cp -r dist/* /var/www/contest/

echo "==> 7/7 配置 systemd + Nginx"
cat > /etc/systemd/system/contest-portal.service <<EOF
[Unit]
Description=Contest Portal (RuoYi)
After=network.target mysql.service redis-server.service

[Service]
User=contest
Group=contest
WorkingDirectory=/opt/contest-portal
ExecStart=/usr/bin/java -Xms2g -Xmx3g -jar /opt/contest-portal/ruoyi-admin.jar --spring.profiles.active=druid --spring.config.additional-location=/opt/contest-portal/ruoyi-admin/src/main/resources/application-prod-druid.yml
SuccessExitStatus=143
Restart=on-failure
RestartSec=10
LimitNOFILE=65536

[Install]
WantedBy=multi-user.target
EOF

cat > /etc/nginx/sites-available/contest <<EOF
server {
    listen 80;
    server_name ${SERVER_NAME};

    server_tokens off;
    add_header X-Content-Type-Options "nosniff" always;
    add_header X-Frame-Options "SAMEORIGIN" always;
    add_header Referrer-Policy "strict-origin-when-cross-origin" always;
    add_header Permissions-Policy "camera=(), microphone=(), geolocation=()" always;
    add_header Content-Security-Policy "default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob: https:; media-src 'self' data: blob: https:; font-src 'self' data:; connect-src 'self' https:; frame-ancestors 'self'; object-src 'none'; base-uri 'self'; form-action 'self'" always;

    # 前端静态资源
    location / {
        root /var/www/contest;
        try_files \$uri \$uri/ /index.html;
        index index.html;
    }

    # 后端 API
    location /prod-api/ {
        proxy_pass http://127.0.0.1:8080/;
        proxy_set_header Host \$http_host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_connect_timeout 30s;
        proxy_read_timeout 60s;
    }

    # 比赛上传文件只允许经后端逐次鉴权预览，禁止 Nginx 直接暴露。
    location ^~ /profile/upload/ {
        return 404;
    }
    location /profile/ {
        alias /opt/contest-portal/uploadPath/;
    }

    client_max_body_size 200m;
}
EOF
ln -sf /etc/nginx/sites-available/contest /etc/nginx/sites-enabled/contest
rm -f /etc/nginx/sites-enabled/default
nginx -t && systemctl reload nginx
systemctl daemon-reload
systemctl enable --now contest-portal

echo ""
echo "============================================================"
echo "部署完成！"
echo "  门户首页:  http://<服务器IP>/portal/home"
echo "  管理后台:  http://<服务器IP>/index"
echo "  admin 初始密码保存在 /root/contest-admin-initial，登录后请立即修改"
echo "  数据库与 JWT 凭据已随机生成并写入受限生产配置"
echo "下一步："
echo "  1. 系统管理-参数设置 配置 contest.review.syncUrl / syncKey"
echo "  2. 有域名后配置 HTTPS 和安全响应头"
echo "============================================================"
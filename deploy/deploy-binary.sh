#!/usr/bin/env bash
# ============================================================
# 高校 AI 创新大赛门户 · 预构建一键部署（Ubuntu 22.04/24.04，2核4G 起，仅用于全新专用服务器）
# 用法：sudo bash deploy-binary.sh
# 特点：使用本地预构建的 jar + 前端 dist，服务器端无需 Maven/Node 编译
# 前提：将整个部署包上传到服务器任意目录（如 /opt/contest-deploy），在本目录执行
# ============================================================
set -euo pipefail
[[ $EUID == 0 ]] || { echo "需以 root 运行"; exit 1; }

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
(cd "$SCRIPT_DIR" && sha256sum -c SHA256SUMS)
APP_DIR=/opt/contest-portal
WEB_DIR=/var/www/contest
DB_NAME=contest_portal
DB_PASS="$(openssl rand -hex 24)"
TOKEN_SECRET="$(openssl rand -hex 40)"
REDIS_PASSWORD="$(openssl rand -hex 24)"
[[ ! -e "$APP_DIR" && ! -e "$WEB_DIR" && ! -e /var/lib/mysql/mysql && ! -e /etc/nginx/nginx.conf && ! -e /etc/redis/redis.conf ]] || { echo "已有服务或数据，请使用全新主机"; exit 1; }
ADMIN_PASSWORD="${ADMIN_PASSWORD:-}"   # 不设置则自动生成随机强密码并存入 root 专用文件
CORS_ORIGINS="${CORS_ORIGINS:-}"        # 允许跨域的门户域名，如 https://contest.example.com，可逗号分隔
SERVER_NAME="${SERVER_NAME:-_}"

echo "==> 1/7 安装运行依赖（JDK17 / MySQL / Redis / Nginx）"
export DEBIAN_FRONTEND=noninteractive
apt-get update -y
apt-get install -y openjdk-17-jdk-headless mysql-server redis-server nginx curl apache2-utils

if [ -z "${ADMIN_PASSWORD}" ]; then
  ADMIN_PASSWORD="$(openssl rand -hex 10 | tr -d '\n')"
fi
ADMIN_HASH="$(printf "%s\n" "$ADMIN_PASSWORD" | htpasswd -niBC 10 admin | cut -d: -f2)"

# 专用低权限运行账号
id -u contest >/dev/null 2>&1 || useradd --system --home "${APP_DIR}" --shell /usr/sbin/nologin contest

echo "==> 2/7 配置 MySQL（单机试运行）"
systemctl enable --now mysql
mysql <<EOF
CREATE DATABASE ${DB_NAME} DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE USER 'contest_app'@'localhost' IDENTIFIED BY '${DB_PASS}';
GRANT SELECT, INSERT, UPDATE, DELETE ON ${DB_NAME}.* TO 'contest_app'@'localhost';
EOF
cat > /etc/mysql/mysql.conf.d/contest.cnf <<'EOF'
[mysqld]
max_connections = 60
innodb_buffer_pool_size = 512M
innodb_flush_log_at_trx_commit = 1
sync_binlog = 1
EOF
systemctl restart mysql

echo "==> 3/7 导入数据库（基础+定时+大赛+评审+角色，utf8mb4）"
for f in ry_20261117 quartz contest review roles sso upload tenant registration team review_plan captain account_login; do
  mysql --default-character-set=utf8mb4 "${DB_NAME}" < "${SCRIPT_DIR}/sql/${f}.sql"
done
# 设置 admin 强密码 + 停用 RuoYi 演示账号 ry
mysql --default-character-set=utf8mb4 "${DB_NAME}" <<EOF
UPDATE sys_user SET password='${ADMIN_HASH}' WHERE user_name='admin';
UPDATE sys_user SET status='1' WHERE user_name='ry';
EOF

echo "==> 4/7 配置 Redis（内网绑定）"
printf '\nrequirepass %s\nmaxmemory 192mb\nmaxmemory-policy noeviction\n' "${REDIS_PASSWORD}" >> /etc/redis/redis.conf
systemctl restart redis-server

echo "==> 5/7 部署预构建后端 + 前端"
mkdir -p "${APP_DIR}" "${WEB_DIR}" "${APP_DIR}/uploadPath" "${APP_DIR}/logs" /opt/contest-backups
cp "${SCRIPT_DIR}/ruoyi-admin.jar" "${APP_DIR}/ruoyi-admin.jar"
cp -r "${SCRIPT_DIR}/dist/." "${WEB_DIR}/"
chown -R contest:contest "${APP_DIR}/uploadPath" "${APP_DIR}/logs"
chmod 700 /opt/contest-backups
(umask 077; printf '%s\n' "$ADMIN_PASSWORD" > /root/contest-admin-initial)
install -m 640 -o root -g contest /dev/null "${APP_DIR}/application-prod-druid.yml"
cat > "${APP_DIR}/application-prod-druid.yml" <<EOF
springdoc:
    api-docs:
        enabled: false
    swagger-ui:
        enabled: false
token:
    secret: "${TOKEN_SECRET}"
server:
    address: 127.0.0.1
    tomcat:
        threads:
            max: 60
            min-spare: 5
spring:
    data:
        redis:
            password: "${REDIS_PASSWORD}"
    datasource:
        druid:
            initialSize: 2
            minIdle: 2
            maxActive: 18
            master:
                url: jdbc:mysql://localhost:3306/${DB_NAME}?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&serverTimezone=GMT%2B8&allowPublicKeyRetrieval=true
                username: contest_app
                password: ${DB_PASS}
ruoyi:
    profile: ${APP_DIR}/uploadPath
EOF

# 跨域白名单（仅生产门户域名，空则禁止跨域）
cat >> "${APP_DIR}/application-prod-druid.yml" <<EOF
contest:
    cors.allowedOrigins: ${CORS_ORIGINS}
EOF

echo "==> 6/7 配置 systemd 服务"
cat > /etc/systemd/system/contest-portal.service <<EOF
[Unit]
Description=Contest Portal (RuoYi)
After=network.target mysql.service redis-server.service

[Service]
User=contest
Group=contest
Environment=CONTEST_CORS_ORIGINS=${CORS_ORIGINS}
WorkingDirectory=${APP_DIR}
ExecStart=/usr/bin/java -Xms256m -Xmx1200m -jar ${APP_DIR}/ruoyi-admin.jar --spring.profiles.active=druid --spring.config.additional-location=${APP_DIR}/application-prod-druid.yml
SuccessExitStatus=143
Restart=on-failure
RestartSec=10
LimitNOFILE=65536

[Install]
WantedBy=multi-user.target
EOF

echo "==> 7/7 配置 Nginx（静态+API代理+SPA回退+gzip+限流）"
cat > /etc/nginx/sites-available/contest <<EOF
limit_req_zone \$binary_remote_addr zone=contest_login:10m rate=5r/m;
limit_req_zone \$binary_remote_addr zone=contest_vote:10m rate=30r/m;
limit_req_zone \$binary_remote_addr zone=contest_sts:10m rate=60r/m;

server {
    listen 127.0.0.1:80;
    server_name ${SERVER_NAME};

    server_tokens off;
    add_header X-Content-Type-Options "nosniff" always;
    add_header X-Frame-Options "SAMEORIGIN" always;
    add_header Referrer-Policy "strict-origin-when-cross-origin" always;
    add_header Permissions-Policy "camera=(), microphone=(), geolocation=()" always;
    add_header Content-Security-Policy "default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob: https:; media-src 'self' data: blob: https:; font-src 'self' data:; connect-src 'self' https:; frame-ancestors 'self'; object-src 'none'; base-uri 'self'; form-action 'self'" always;
    client_max_body_size 600m;

    gzip on;
    gzip_types text/plain text/css application/json application/javascript application/xml image/svg+xml;
    gzip_min_length 1024;

    location / {
        root ${WEB_DIR};
        try_files \$uri \$uri/ /index.html;
        index index.html;
    }
    location /static/ {
        root ${WEB_DIR};
        expires 7d;
        add_header Cache-Control "public, immutable";
    }
    location = /prod-api/login {
        limit_req zone=contest_login burst=5 nodelay;
        proxy_pass http://127.0.0.1:8080/login;
        proxy_set_header Host \$http_host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
    }
    location ^~ /prod-api/portal/user/vote/ {
        limit_req zone=contest_vote burst=20 nodelay;
        proxy_pass http://127.0.0.1:8080/portal/user/vote/;
        proxy_set_header Host \$http_host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
    }
    location = /prod-api/portal/upload/sts {
        limit_req zone=contest_sts burst=30 nodelay;
        proxy_pass http://127.0.0.1:8080/portal/upload/sts;
        proxy_set_header Host \$http_host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
    }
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
        alias ${APP_DIR}/uploadPath/;
    }
}
EOF
ln -sf /etc/nginx/sites-available/contest /etc/nginx/sites-enabled/contest
rm -f /etc/nginx/sites-enabled/default
nginx -t && systemctl reload nginx
systemctl daemon-reload
systemctl enable --now contest-portal

# 每日 02:15 备份（保留14天），使用受限凭据文件，恢复须定期演练
cat > /etc/cron.d/contest-backup <<EOF
15 2 * * * root umask 077 && mysqldump --single-transaction --set-gtid-purged=OFF --default-character-set=utf8mb4 ${DB_NAME} > /opt/contest-backups/${DB_NAME}_\$(date +\%F).sql && find /opt/contest-backups -name "${DB_NAME}_*.sql" -mtime +14 -delete
EOF
chmod 644 /etc/cron.d/contest-backup

echo ""
echo "============================================================"
curl -fsS --retry 18 --retry-delay 5 --retry-all-errors http://127.0.0.1/prod-api/portal/registration | grep -Eq '"code"[ ]*:[ ]*200'
echo "本机验证通过。对外发布前配置 HTTPS 和备案域名。"
echo "  门户首页:  http://127.0.0.1/portal/home"
echo "  管理后台:  http://127.0.0.1/index"
echo "  admin 初始密码保存在 /root/contest-admin-initial，登录后请改密"

echo "自检:"
echo "  systemctl status contest-portal"
echo "  curl -s http://127.0.0.1:8080/portal/stages | head -c 100"

echo "============================================================"

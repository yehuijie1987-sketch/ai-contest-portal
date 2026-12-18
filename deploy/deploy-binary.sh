#!/usr/bin/env bash
# ============================================================
# 高校 AI 创新大赛门户 · 预构建一键部署（Ubuntu 22.04/24.04，4核8G）
# 用法：sudo bash deploy-binary.sh
# 特点：使用本地预构建的 jar + 前端 dist，服务器端无需 Maven/Node 编译
# 前提：将整个部署包上传到服务器任意目录（如 /opt/contest-deploy），在本目录执行
# ============================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP_DIR=/opt/contest-portal
WEB_DIR=/var/www/contest
DB_NAME=contest_portal
DB_PASS="${DB_PASS:?请通过环境变量 DB_PASS 设置生产数据库密码}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-}"   # 不设置则自动生成随机强密码并仅打印一次
CORS_ORIGINS="${CORS_ORIGINS:-}"        # 允许跨域的门户域名，如 https://contest.example.com，可逗号分隔
SERVER_NAME="${SERVER_NAME:-_}"

echo "==> 1/7 安装运行依赖（JDK17 / MySQL / Redis / Nginx）"
export DEBIAN_FRONTEND=noninteractive
apt-get update -y
apt-get install -y openjdk-17-jdk-headless mysql-server redis-server nginx curl apache2-utils

if [ -z "${ADMIN_PASSWORD}" ]; then
  ADMIN_PASSWORD="$(openssl rand -base64 18 | tr -d '\n')"
fi
ADMIN_HASH="$(htpasswd -bnBC 10 "" "${ADMIN_PASSWORD}" | cut -d, -f2)"

# 专用低权限运行账号
id -u contest >/dev/null 2>&1 || useradd --system --home "${APP_DIR}" --shell /usr/sbin/nologin contest

echo "==> 2/7 配置 MySQL（高并发参数）"
systemctl enable --now mysql
mysql -e "ALTER USER 'root'@'localhost' IDENTIFIED WITH mysql_native_password BY '${DB_PASS}'; FLUSH PRIVILEGES;" || true
mysql -uroot -p"${DB_PASS}" -e "CREATE DATABASE IF NOT EXISTS ${DB_NAME} DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
cat > /etc/mysql/mysql.conf.d/contest.cnf <<'EOF'
[mysqld]
max_connections = 600
innodb_buffer_pool_size = 2G
innodb_flush_log_at_trx_commit = 2
sync_binlog = 0
EOF
systemctl restart mysql

echo "==> 3/7 导入数据库（基础+定时+大赛+评审+角色，utf8mb4）"
for f in ry_20261117 quartz contest review roles sso upload tenant registration team review_plan; do
  mysql -uroot -p"${DB_PASS}" --default-character-set=utf8mb4 "${DB_NAME}" < "${SCRIPT_DIR}/sql/${f}.sql"
done
# 设置 admin 强密码 + 停用 RuoYi 演示账号 ry
mysql -uroot -p"${DB_PASS}" --default-character-set=utf8mb4 "${DB_NAME}" <<EOF
UPDATE sys_user SET password='${ADMIN_HASH}' WHERE user_name='admin';
UPDATE sys_user SET status='1' WHERE user_name='ry';
EOF

echo "==> 4/7 配置 Redis（内网绑定）"
systemctl enable --now redis-server

echo "==> 5/7 部署预构建后端 + 前端"
mkdir -p "${APP_DIR}" "${WEB_DIR}" "${APP_DIR}/uploadPath" "${APP_DIR}/logs" /opt/contest-backups
cp "${SCRIPT_DIR}/ruoyi-admin.jar" "${APP_DIR}/ruoyi-admin.jar"
cp -r "${SCRIPT_DIR}/dist/." "${WEB_DIR}/"
chown -R contest:contest "${APP_DIR}" /opt/contest-backups
cat > "${APP_DIR}/application-prod-druid.yml" <<EOF
spring:
    datasource:
        druid:
            master:
                url: jdbc:mysql://localhost:3306/${DB_NAME}?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&serverTimezone=GMT%2B8&allowPublicKeyRetrieval=true
                username: root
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
ExecStart=/usr/bin/java -Xms2g -Xmx3g -jar ${APP_DIR}/ruoyi-admin.jar --spring.profiles.active=druid --spring.config.additional-location=${APP_DIR}/application-prod-druid.yml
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
    listen 80;
    server_name ${SERVER_NAME};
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
    location = /login {
        limit_req zone=contest_login burst=5 nodelay;
        proxy_pass http://127.0.0.1:8080/login;
        proxy_set_header Host \$http_host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
    }
    location ~ ^/prod-api/portal/user/vote/ {
        limit_req zone=contest_vote burst=20 nodelay;
        proxy_pass http://127.0.0.1:8080/;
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
cat > /root/.my.cnf <<EOF
[client]
user=root
password=${DB_PASS}
EOF
chmod 600 /root/.my.cnf
cat > /etc/cron.d/contest-backup <<EOF
15 2 * * * root mysqldump --defaults-extra-file=/root/.my.cnf --set-gtid-purged=OFF --default-character-set=utf8mb4 ${DB_NAME} > /opt/contest-backups/${DB_NAME}_\$(date +\%F).sql && find /opt/contest-backups -name "${DB_NAME}_*.sql" -mtime +14 -delete
EOF
chmod 644 /etc/cron.d/contest-backup

echo ""
echo "============================================================"
echo "部署完成！等待后端启动约 10 秒后访问："
echo "  门户首页:  http://<服务器IP>/portal/home"
echo "  管理后台:  http://<服务器IP>/index"
echo "  账号:      admin / ${ADMIN_PASSWORD}  （仅本次显示，请立即修改并妥善保存）"
echo "  数据库:    ${DB_NAME}  root / ${DB_PASS}"
echo "自检:"
echo "  systemctl status contest-portal"
echo "  curl -s http://127.0.0.1:8080/portal/stages | head -c 100"
echo "下一步: 安全组放行80/443；有域名后 certbot --nginx 上HTTPS"
echo "============================================================"

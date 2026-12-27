#!/usr/bin/env bash
# ============================================================
# 高校 AI 创新大赛门户 一键部署脚本（Ubuntu 22.04 / 24.04，4核8G）
# 用法：sudo bash deploy.sh
# 前提：已将 contest-portal 整个目录上传到服务器 /opt/contest-portal
# ============================================================
set -euo pipefail

APP_DIR=/opt/contest-portal
DB_NAME=contest_portal
DB_PASS="${DB_PASS:-Contest@2026}"   # 生产数据库密码，可用环境变量覆盖
SERVER_NAME="${SERVER_NAME:-_}"      # 域名，没有就用 _

echo "==> 1/7 安装基础依赖（JDK17 / MySQL / Redis / Nginx / Maven）"
export DEBIAN_FRONTEND=noninteractive
apt-get update -y
apt-get install -y openjdk-17-jdk mysql-server redis-server nginx maven curl

echo "==> 2/7 配置 MySQL"
systemctl enable --now mysql
mysql -e "ALTER USER 'root'@'localhost' IDENTIFIED WITH mysql_native_password BY '${DB_PASS}'; FLUSH PRIVILEGES;" || true
mysql -uroot -p"${DB_PASS}" -e "CREATE DATABASE IF NOT EXISTS ${DB_NAME} DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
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
  mysql -uroot -p"${DB_PASS}" --default-character-set=utf8mb4 ${DB_NAME} < "${APP_DIR}/sql/${f}.sql"
done

echo "==> 4/7 配置 Redis"
systemctl enable --now redis-server
# 生产建议设置密码并同步修改 application.yml，此处内网绑定默认 127.0.0.1 已安全

echo "==> 5/7 构建后端"
cd "${APP_DIR}"
# 生产数据源覆盖
cat > ruoyi-admin/src/main/resources/application-prod-druid.yml <<EOF
spring:
    datasource:
        druid:
            master:
                url: jdbc:mysql://localhost:3306/${DB_NAME}?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&serverTimezone=GMT%2B8&allowPublicKeyRetrieval=true
                username: root
                password: ${DB_PASS}
EOF
mvn -q clean package -DskipTests
cp ruoyi-admin/target/ruoyi-admin.jar /opt/contest-portal/ruoyi-admin.jar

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
User=root
WorkingDirectory=/opt/contest-portal
ExecStart=/usr/bin/java -Xms2g -Xmx3g -jar /opt/contest-portal/ruoyi-admin.jar --spring.profiles.active=druid --spring.config.additional-location=/opt/contest-portal/ruoyi-admin/src/main/resources/application-prod-druid.yml
SuccessExitStatus=143
Restart=on-failure
RestartSec=10

[Install]
WantedBy=multi-user.target
EOF

cat > /etc/nginx/sites-available/contest <<EOF
server {
    listen 80;
    server_name ${SERVER_NAME};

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
echo "  管理后台:  http://<服务器IP>/index  (admin / admin123)"
echo "  数据库:    ${DB_NAME}  root / ${DB_PASS}"
echo "下一步："
echo "  1. 立即修改 admin 默认密码"
echo "  2. 系统管理-参数设置 配置 contest.review.syncUrl / syncKey"
echo "  3. 有域名后配置 HTTPS（certbot --nginx）"
echo "============================================================"
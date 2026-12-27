#!/usr/bin/env bash
# 本地开发启动（macOS）
# 依赖：brew 的 mysql/redis + 清华镜像下载的 JDK17/Maven（见 deploy/环境说明）
set -euo pipefail
cd "$(dirname "$0")/.."

TOOLS=/var/folders/sm/wk5d2d413zs2z6crmkk3l4wh0000gn/T/qwenwork/tools
export JAVA_HOME="${JAVA_HOME:-$TOOLS/jdk-17.0.21.1+2/Contents/Home}"
export PATH="$JAVA_HOME/bin:/opt/homebrew/opt/mysql/bin:/opt/homebrew/opt/redis/bin:$PATH"
MVN="${MVN:-$TOOLS/apache-maven-3.9.16/bin/mvn}"

brew services start mysql >/dev/null 2>&1 || true
brew services start redis >/dev/null 2>&1 || true
sleep 3

# 首次建库（幂等判断）
if ! mysql -uroot -p123456 -e "use contest_portal" >/dev/null 2>&1; then
  mysql -uroot -p123456 -e "CREATE DATABASE contest_portal DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
  for f in ry_20261117 quartz contest review roles sso upload tenant registration team review_plan captain account_login user_feedback_20261227; do
    mysql -uroot -p123456 --default-character-set=utf8mb4 contest_portal < sql/${f}.sql
  done
  echo "数据库初始化完成"
fi

export CONTEST_CORS_ORIGINS="${CONTEST_CORS_ORIGINS:-http://localhost:8090,http://127.0.0.1:8090}"
echo "启动后端 http://localhost:8080 ..."
"$MVN" -q -pl ruoyi-admin -am spring-boot:run -DskipTests
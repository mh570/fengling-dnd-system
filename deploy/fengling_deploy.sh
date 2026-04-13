#!/bin/bash
# 凤铃部署脚本 - CentOS

set -e

# 配置
SERVER_IP="8.210.58.98"
SERVER_USER="root"
JAR_FILE="remote-1.0.0.jar"
APP_DIR="/opt/fengling"
BACKEND_DIR="$APP_DIR/backend"
FRONTEND_DIR="$APP_DIR/frontend"
APP_PORT=8080
NGINX_PORT=80

echo "=========================================="
echo "凤铃远程管理系统 - 阿里云部署"
echo "=========================================="

# 1. 更新系统并安装依赖
echo "[1/8] 更新系统并安装依赖..."
yum update -y
yum install -y java-17-openjdk java-17-openjdk-devel nginx mysql-server redis

# 2. 配置 Java 17
echo "[2/8] 配置 Java 17..."
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export PATH=$JAVA_HOME/bin:$PATH

# 3. 配置 MySQL
echo "[3/8] 配置 MySQL..."
systemctl enable mysqld
systemctl start mysqld

# 创建数据库
mysql -e "CREATE DATABASE IF NOT EXISTS fengling CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -e "CREATE USER IF NOT EXISTS 'fengling'@'localhost' IDENTIFIED BY 'fengling123';"
mysql -e "GRANT ALL PRIVILEGES ON fengling.* TO 'fengling'@'localhost';"
mysql -e "FLUSH PRIVILEGES;"

# 4. 创建应用目录
echo "[4/8] 创建应用目录..."
mkdir -p $BACKEND_DIR
mkdir -p $FRONTEND_DIR

# 5. 上传文件（需要手动执行 scp）
echo "[5/8] 上传文件..."
echo "请在本地执行以下命令上传文件："
echo "  scp backend/target/$JAR_FILE root@$SERVER_IP:$BACKEND_DIR/"
echo "  scp -r frontend/dist/* root@$SERVER_IP:$FRONTEND_DIR/"

# 6. 配置 application.yml
echo "[6/8] 配置 application.yml..."
cat > $BACKEND_DIR/application.yml << EOF
spring:
  application:
    name: fengling
  datasource:
    url: jdbc:mysql://localhost:3306/fengling?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: fengling
    password: fengling123
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
    properties:
      hibernate:
        format_sql: true
  data:
    redis:
      host: localhost
      port: 6379

server:
  port: $APP_PORT

# AI 配置
ai:
  default-provider: qwen
  providers:
    qwen:
      api-key: ${QWEN_API_KEY}
      base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
    deepseek:
      api-key: ${DEEPSEEK_API_KEY}
      base-url: https://api.deepseek.com
EOF

# 7. 配置 Nginx
echo "[7/8] 配置 Nginx..."
cat > /etc/nginx/conf.d/fengling.conf << EOF
server {
    listen 80;
    server_name localhost;

    # 前端静态文件
    location / {
        root $FRONTEND_DIR;
        index index.html;
        try_files \$uri \$uri/ /index.html;
    }

    # API 代理
    location /api {
        proxy_pass http://127.0.0.1:$APP_PORT;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;

        # SSE 支持
        proxy_buffering off;
        proxy_cache off;
        proxy_read_timeout 86400s;
        proxy_send_timeout 86400s;
    }

    # 资源文件
    location /resources {
        alias $BACKEND_DIR/resources;
        expires 30d;
    }
}
EOF

# 8. 启动服务
echo "[8/8] 启动服务..."

# 启动后端
cd $BACKEND_DIR
nohup java -jar $JAR_FILE --spring.config.location=file:./application.yml > app.log 2>&1 &
echo "后端启动 PID: $!"

# 重启 Nginx
nginx -t && systemctl restart nginx

echo ""
echo "=========================================="
echo "部署完成！"
echo "=========================================="
echo "后端地址: http://localhost:$APP_PORT"
echo "前端地址: http://$SERVER_IP"
echo ""
echo "查看日志: tail -f $BACKEND_DIR/app.log"
echo "重启后端: cd $BACKEND_DIR && java -jar $JAR_FILE &"

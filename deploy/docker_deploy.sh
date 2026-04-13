#!/bin/bash
# 凤铃 Docker 一键部署脚本

set -e

echo "=========================================="
echo "凤铃远程管理系统 - Docker 部署"
echo "=========================================="

# 1. 安装 Docker
echo "[1/4] 安装 Docker..."
yum install -y yum-utils
yum-config-manager --add-repo https://download.docker.com/linux/centos/docker-ce.repo
yum install -y docker-ce docker-ce-cli containerd.io docker-compose-plugin

# 2. 启动 Docker
echo "[2/4] 启动 Docker..."
systemctl enable docker
systemctl start docker

# 3. 创建 docker-compose.yml
echo "[3/4] 创建 docker-compose.yml..."
mkdir -p /opt/fengling
cat > /opt/fengling/docker-compose.yml << 'EOF'
version: '3.8'

services:
  mysql:
    image: mysql:8.0
    container_name: fengling-mysql
    restart: always
    environment:
      MYSQL_ROOT_PASSWORD: root123
      MYSQL_DATABASE: fengling
      MYSQL_USER: fengling
      MYSQL_PASSWORD: fengling123
    ports:
      - "3306:3306"
    volumes:
      - mysql_data:/var/lib/mysql
    command: --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci

  backend:
    image: openjdk:17-slim
    container_name: fengling-backend
    restart: always
    working_dir: /app
    volumes:
      - ./backend:/app
      - ./logs:/logs
    ports:
      - "8080:8080"
    command: >
      bash -c "
        apt-get update && apt-get install -y wget &&
        wget -q -O /tmp/remote-1.0.0.jar https://github.com/your-repo/remote-1.0.0.jar 2>/dev/null || true &&
        java -jar remote-1.0.0.jar --spring.datasource.url=jdbc:mysql://mysql:3306/fengling --spring.datasource.username=fengling --spring.datasource.password=fengling123
      "
    depends_on:
      - mysql

  nginx:
    image: nginx:latest
    container_name: fengling-nginx
    restart: always
    ports:
      - "80:80"
      - "443:443"
    volumes:
      - ./frontend:/usr/share/nginx/html
      - ./nginx.conf:/etc/nginx/conf.d/default.conf
    depends_on:
      - backend

volumes:
  mysql_data:
EOF

# 4. 启动服务
echo "[4/4] 启动服务..."
cd /opt/fengling

# 如果有 JAR 文件
if [ -f ./backend/remote-1.0.0.jar ]; then
    echo "使用本地 JAR 文件..."
    docker run -d --name fengling-mysql \
      -e MYSQL_ROOT_PASSWORD=root123 \
      -e MYSQL_DATABASE=fengling \
      -e MYSQL_USER=fengling \
      -e MYSQL_PASSWORD=fengling123 \
      -p 3306:3306 \
      -v mysql_data:/var/lib/mysql \
      mysql:8.0 \
      --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci

    sleep 10

    docker run -d --name fengling-backend \
      --link fengling-mysql:mysql \
      -p 8080:8080 \
      -v ./backend:/app \
      -v ./logs:/logs \
      openjdk:17-slim \
      java -jar /app/remote-1.0.0.jar --spring.datasource.url=jdbc:mysql://mysql:3306/fengling --spring.datasource.username=fengling --spring.datasource.password=fengling123
else
    echo "请先上传 JAR 文件到 /opt/fengling/backend/"
    echo "然后执行: cd /opt/fengling && docker-compose up -d"
fi

echo ""
echo "=========================================="
echo "Docker 部署完成！"
echo "=========================================="

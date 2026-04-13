#!/bin/bash
# 凤铃一键部署脚本

set -e

echo "========================================="
echo "凤铃一键部署脚本"
echo "========================================="

# 1. 配置 Java 环境
echo "[1/6] 配置 Java 环境..."
export JAVA_HOME=/opt/amazon-corretto-17.0.9.8.1-linux-x64
export PATH=$JAVA_HOME/bin:$PATH
java -version

# 2. 检查并处理 MySQL 容器
echo "[2/6] 检查 MySQL 容器..."
docker ps -a | grep fengling-mysql

# 如果容器存在但未运行，启动它
if docker ps -a | grep -q fengling-mysql; then
    if ! docker ps | grep -q fengling-mysql; then
        echo "MySQL 容器未运行，正在启动..."
        docker start fengling-mysql
        sleep 10
    fi
else
    echo "MySQL 容器不存在，正在创建..."
    docker stop fengling-mysql 2>/dev/null || true
    docker rm fengling-mysql 2>/dev/null || true
    
    mkdir -p /opt/fengling/mysql
    docker run -d --name fengling-mysql \
        -e MYSQL_ROOT_PASSWORD=root123 \
        -e MYSQL_DATABASE=fengling \
        -e MYSQL_USER=fengling \
        -e MYSQL_PASSWORD=fengling123 \
        -p 3306:3306 \
        -v /opt/fengling/mysql:/var/lib/mysql \
        mysql:8.0 --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci --default-authentication-plugin=mysql_native_password
    
    echo "等待 MySQL 初始化（30秒）..."
    sleep 30
fi

# 验证 MySQL
echo "验证 MySQL 连接..."
docker exec -it fengling-mysql mysql -uroot -proot123 -e "SELECT 'MySQL OK' AS status;"

# 3. 检查 JAR 文件
echo "[3/6] 检查 JAR 文件..."
JAR_PATH="/opt/fengling/remote-1.0.0.jar"
if [ ! -f "$JAR_PATH" ]; then
    echo "JAR 文件不存在，请先上传"
    exit 1
fi

# 4. 停止旧的后端进程
echo "[4/6] 停止旧的后端进程..."
pkill -f "remote-1.0.0.jar" 2>/dev/null || true
sleep 3

# 5. 启动后端
echo "[5/6] 启动后端服务..."
cd /opt/fengling
nohup java -jar remote-1.0.0.jar \
    --spring.datasource.url=jdbc:mysql://localhost:3306/fengling \
    --spring.datasource.username=root \
    --spring.datasource.password=root123 \
    --server.port=8080 \
    > backend.log 2>&1 &

echo "后端 PID: $!"
echo "等待启动（15秒）..."
sleep 15

# 6. 验证
echo "[6/6] 验证部署..."
if ps -ef | grep -v grep | grep -q "remote-1.0.0.jar"; then
    echo "✓ 后端进程运行中"
else
    echo "✗ 后端进程未运行，查看日志:"
    tail -50 backend.log
fi

# 检查端口
if netstat -tlnp 2>/dev/null | grep -q 8080; then
    echo "✓ 8080 端口已监听"
else
    echo "⚠ 8080 端口未监听"
fi

echo ""
echo "========================================="
echo "部署完成！"
echo "后端地址: http://8.210.58.98:8080"
echo "日志: /opt/fengling/backend.log"
echo "========================================="

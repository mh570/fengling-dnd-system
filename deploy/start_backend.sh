#!/bin/bash
# 启动凤铃后端服务

set -e

echo "========================================="
echo "启动凤铃后端服务"
echo "========================================="

# 查找 JAR 文件
JAR_PATH=""
if [ -f "/root/remote-1.0.0.jar" ]; then
    JAR_PATH="/root/remote-1.0.0.jar"
elif [ -f "/opt/fengling/remote-1.0.0.jar" ]; then
    JAR_PATH="/opt/fengling/remote-1.0.0.jar"
else
    echo "错误：找不到 remote-1.0.0.jar 文件"
    echo "请确保 JAR 文件已上传到 /root/ 或 /opt/fengling/ 目录"
    exit 1
fi

echo "找到 JAR 文件: $JAR_PATH"

# 创建目录并移动 JAR
mkdir -p /opt/fengling
if [ "$JAR_PATH" != "/opt/fengling/remote-1.0.0.jar" ]; then
    cp "$JAR_PATH" /opt/fengling/
    JAR_PATH="/opt/fengling/remote-1.0.0.jar"
fi

# 停止已存在的后端进程
pkill -f "remote-1.0.0.jar" 2>/dev/null || true
sleep 2

echo ""
echo "启动后端服务..."
nohup java -jar "$JAR_PATH" \
    --spring.datasource.url=jdbc:mysql://localhost:3306/fengling \
    --spring.datasource.username=root \
    --spring.datasource.password=root123 \
    --spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver \
    --server.port=8080 \
    > /opt/fengling/backend.log 2>&1 &

PID=$!
echo "后端进程 PID: $PID"

# 等待启动
echo ""
echo "等待后端启动..."
sleep 5

# 检查进程状态
if ps -p $PID > /dev/null; then
    echo "后端服务启动成功！"
    echo "日志位置: /opt/fengling/backend.log"
    echo ""
    echo "查看日志: tail -f /opt/fengling/backend.log"
    echo "测试接口: curl http://localhost:8080/actuator/health"
else
    echo "后端启动失败，请检查日志:"
    tail -20 /opt/fengling/backend.log
fi

echo ""
echo "========================================="

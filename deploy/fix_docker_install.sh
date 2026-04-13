#!/bin/bash
# Docker 安装修复脚本 - 使用阿里云镜像源

set -e

echo "========================================="
echo "Docker 安装修复脚本"
echo "========================================="

# 1. 清理可能损坏的 yum 缓存
echo "[1/6] 清理 yum 缓存..."
yum clean all
rm -rf /var/cache/yum

# 2. 备份并切换阿里云 CentOS 源
echo "[2/6] 配置阿里云 yum 源..."
mv /etc/yum.repos.d/CentOS-Base.repo /etc/yum.repos.d/CentOS-Base.repo.backup 2>/dev/null || true

curl -o /etc/yum.repos.d/CentOS-Base.repo http://mirrors.aliyun.com/repo/Centos-7.repo

# 3. 添加阿里云 Docker CE 源
echo "[3/6] 添加 Docker CE 源..."
yum install -y yum-utils device-mapper-persistent-data lvm2

yum-config-manager --add-repo http://mirrors.aliyun.com/docker-ce/linux/centos/docker-ce.repo

# 4. 更新 yum 缓存
echo "[4/6] 更新 yum 缓存..."
yum makecache fast

# 5. 安装 Docker CE
echo "[5/6] 安装 Docker CE..."
yum install -y docker-ce docker-ce-cli containerd.io

# 6. 启动 Docker
echo "[6/6] 启动 Docker..."
systemctl daemon-reload
systemctl enable docker
systemctl start docker

# 验证安装
echo ""
echo "========================================="
echo "验证 Docker 安装..."
docker --version
docker-compose --version 2>/dev/null || echo "docker-compose 未安装"

echo ""
echo "Docker 安装完成！"
echo "========================================="

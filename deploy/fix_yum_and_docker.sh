#!/bin/bash
# 修复 CentOS 7 yum 源并安装 Docker

set -e

echo "========================================="
echo "修复 CentOS 7 yum 源并安装 Docker"
echo "========================================="

# 1. 备份原有源
echo "[1/7] 备份原有 yum 源..."
mv /etc/yum.repos.d/CentOS-Base.repo /etc/yum.repos.d/CentOS-Base.repo.backup 2>/dev/null || true

# 2. 写入阿里云源（直接写入，不依赖 curl）
echo "[2/7] 配置阿里云 yum 源..."
cat > /etc/yum.repos.d/CentOS-Base.repo << 'EOF'
[base]
name=CentOS-$releasever - Base - mirrors.aliyun.com
failovermethod=priority
baseurl=http://mirrors.aliyun.com/centos/$releasever/os/$basearch/
gpgcheck=1
gpgkey=http://mirrors.aliyun.com/centos/RPM-GPG-KEY-CentOS-7

[updates]
name=CentOS-$releasever - Updates - mirrors.aliyun.com
failovermethod=priority
baseurl=http://mirrors.aliyun.com/centos/$releasever/updates/$basearch/
gpgcheck=1
gpgkey=http://mirrors.aliyun.com/centos/RPM-GPG-KEY-CentOS-7

[extras]
name=CentOS-$releasever - Extras - mirrors.aliyun.com
failovermethod=priority
baseurl=http://mirrors.aliyun.com/centos/$releasever/extras/$basearch/
gpgcheck=1
gpgkey=http://mirrors.aliyun.com/centos/RPM-GPG-KEY-CentOS-7

[centosplus]
name=CentOS-$releasever - Plus - mirrors.aliyun.com
failovermethod=priority
baseurl=http://mirrors.aliyun.com/centos/$releasever/centosplus/$basearch/
gpgcheck=1
gpgkey=http://mirrors.aliyun.com/centos/RPM-GPG-KEY-CentOS-7
EOF

# 3. 清理缓存
echo "[3/7] 清理 yum 缓存..."
yum clean all
rm -rf /var/cache/yum/*

# 4. 生成缓存
echo "[4/7] 生成新缓存..."
yum makecache

# 5. 安装必要依赖
echo "[5/7] 安装依赖..."
yum install -y yum-utils device-mapper-persistent-data lvm2

# 6. 添加 Docker 源并安装
echo "[6/7] 安装 Docker..."
yum-config-manager --add-repo http://mirrors.aliyun.com/docker-ce/linux/centos/docker-ce.repo
yum makecache fast
yum install -y docker-ce docker-ce-cli containerd.io

# 7. 启动 Docker
echo "[7/7] 启动 Docker..."
systemctl daemon-reload
systemctl enable docker
systemctl start docker

# 验证
echo ""
echo "========================================="
echo "验证 Docker 安装..."
docker --version

echo ""
echo "Docker 安装完成！"
echo "========================================="

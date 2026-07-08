#!/bin/bash
# Windows → Ubuntu 一键部署脚本
# 在 Windows 上运行（需要 Git Bash 或 WSL）
# 前提：已配置好 SSH 免密登录

SERVER_USER="root"
SERVER_IP="你的服务器IP"
SERVER_PATH="/opt/course-scheduling"
JAR_NAME="course-scheduling-service-1.0.0.jar"

echo "=== 部署排课服务 ==="

# 1. Maven 打包
echo "[1/3] Maven 打包..."
cd ..
mvn clean package -DskipTests -pl course-scheduling-service -am
if [ $? -ne 0 ]; then
    echo "❌ 打包失败"
    exit 1
fi

# 2. 传文件到服务器
echo "[2/3] 上传文件到服务器..."
ssh $SERVER_USER@$SERVER_IP "mkdir -p $SERVER_PATH"
scp course-scheduling-service/target/$JAR_NAME $SERVER_USER@$SERVER_IP:$SERVER_PATH/
scp deploy/application-server.yml $SERVER_USER@$SERVER_IP:$SERVER_PATH/application.yml
scp deploy/docker-compose-server.yml $SERVER_USER@$SERVER_IP:$SERVER_PATH/
scp deploy/start.sh $SERVER_USER@$SERVER_IP:$SERVER_PATH/

# 3. 重启服务
echo "[3/3] 重启服务..."
ssh $SERVER_USER@$SERVER_IP "cd $SERVER_PATH && chmod +x start.sh && ./start.sh"

echo "✅ 部署完成"
echo "查看日志: ssh $SERVER_USER@$SERVER_IP 'tail -f $SERVER_PATH/scheduling.log'"

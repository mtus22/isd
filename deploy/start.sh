#!/bin/bash
# 服务器启动脚本
# 用法: ./start.sh [dev|prod]

PROFILE=${1:-prod}
JAR_NAME="course-scheduling-service-1.0.0.jar"

echo "=== 启动排课服务 ==="
echo "Profile: $PROFILE"
echo "JAR: $JAR_NAME"

# 检查 Nacos
if ! curl -s http://127.0.0.1:8848/nacos > /dev/null 2>&1; then
    echo "⚠️  Nacos 未启动，尝试启动..."
    docker-compose -f docker-compose-server.yml up -d
    sleep 5
fi

# 启动服务
nohup java -jar $JAR_NAME \
    --spring.profiles.active=$PROFILE \
    > scheduling.log 2>&1 &

echo "服务已启动，PID: $!"
echo "查看日志: tail -f scheduling.log"

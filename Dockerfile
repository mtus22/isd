FROM eclipse-temurin:17-jdk-jammy
WORKDIR /app
# 设置时区，保证日志/校历日期正确
ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone
COPY course-scheduling-service-1.0.0.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
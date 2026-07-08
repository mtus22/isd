# 排课系统 — 二次开发指南

## 架构

```
┌──────────────────────────────────────────┐
│           产品固定代码（不可修改）           │
│  ExternalPushController                  │
│  DataSyncController                      │
│  SPI 接口定义                            │
└──────────────┬───────────────────────────┘
               │ SPI 自动发现
┌──────────────▼───────────────────────────┐
│        二次开发代码（独立 jar）            │
│                                          │
│  实现 PushChannel  — 对接任意外部系统      │
│  实现 DataSource    — 对接任意数据源       │
│  实现 DataTransform — 适配任意数据格式     │
│                                          │
│  @Component 注册，Spring 自动发现          │
└──────────────────────────────────────────┘
```

## 如何自定义推送渠道

### 1. 创建 Maven 模块

```xml
<dependencies>
    <dependency>
        <groupId>com.course.scheduling</groupId>
        <artifactId>course-scheduling-service</artifactId>
        <version>1.0.0</version>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter</artifactId>
        <version>3.2.5</version>
    </dependency>
</dependencies>
```

### 2. 实现 PushChannel

```java
package com.yourcompany.sync;

import com.course.scheduling.service.SchedulingService;
import com.course.scheduling.spi.*;
import org.springframework.stereotype.Component;

@Component
public class NankaiWechatPush implements PushChannel {

    @Override
    public String channelName() {
        return "nankai_wechat";  // 配置中引用的标识
    }

    @Override
    public PushResult push(SchedulingService.ScheduleResult data, PushConfig config) {
        // 写你的对接逻辑
        // config.getUrl() / config.getExtra() 获取配置参数
        return PushResult.ok(channelName(), "ok");
    }
}
```

### 3. 实现 DataSource

```java
@Component
public class NankaiJiaowuDataSource implements DataSource {

    @Override
    public String sourceType() {
        return "nankai_jiaowu";
    }

    @Override
    public List<Teacher> fetchTeachers(Map<String, String> params) {
        // 调用金智/正方/强智教务系统 API
        // params 包含 yml 中配置的参数
        return teachers;
    }
}
```

### 4. 实现 DataTransform（数据格式转换）

```java
@Component
public class NankaiDataTransform implements DataTransform {

    @Override
    public String school() { return "nankai"; }

    @Override
    public Teacher toTeacher(Map<String, Object> raw) {
        Teacher t = new Teacher();
        t.setName((String) raw.get("XM"));        // 姓名
        t.setDepartment((String) raw.get("YX"));   // 院系
        return t;
    }
}
```

### 5. 部署

把 jar 放到 `plugins/` 目录，配置 `application-xxx.yml`：

```bash
java -jar course-scheduling-service.jar --spring.profiles.active=nankai
```

## 目录结构

```
course-scheduling-service/
├── src/main/java/com/course/scheduling/
│   ├── spi/                  ← SPI 接口（产品代码，勿改）
│   │   ├── PushChannel.java
│   │   ├── DataSource.java
│   │   ├── DataTransform.java
│   │   ├── PushConfig.java
│   │   ├── PushResult.java
│   │   ├── PushChannelConfig.java
│   │   └── SchoolContext.java
│   ├── channel/              ← 内置推送实现（产品代码）
│   ├── datasource/           ← 内置数据源（产品代码）
│   └── controller/           ← 控制器（产品代码）
└── plugins/                  ← 放你的二次开发 jar
```

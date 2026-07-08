package com.course.scheduling.spi;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * 推送渠道配置
 * <p>
 * 从 application-{school}.yml 中读取，
 * 每个渠道可携带自定义扩展参数。
 */
@Data
public class PushConfig {

    /** 渠道标识（映射 channelName()） */
    private String type;

    /** 目标 URL（HTTP 推送用） */
    private String url;

    /** JDBC URL（数据库推送用） */
    private String jdbcUrl;

    /** 用户名 */
    private String username;

    /** 密码 */
    private String password;

    /** 扩展参数，放任意业务相关配置 */
    private Map<String, String> extra = new HashMap<>();
}

package com.course.scheduling.spi;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * 推送渠道配置（来自 yml）
 * 对应 course-scheduling.push.channels[*]
 */
@Data
public class PushChannelConfig {

    /** 渠道类型，对应 PushChannel.channelName() */
    private String type;

    /** HTTP URL */
    private String url;

    /** JDBC URL */
    private String jdbcUrl;

    /** 用户名 */
    private String username;

    /** 密码 */
    private String password;

    /** 扩展参数 */
    private Map<String, String> extra = new HashMap<>();
}

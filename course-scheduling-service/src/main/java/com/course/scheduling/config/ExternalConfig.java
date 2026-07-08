package com.course.scheduling.config;

import com.course.scheduling.spi.PushChannelConfig;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 外部集成配置
 * <p>
 * 从 application-{school}.yml 中读取 datasource 和 push 配置。
 * 产品代码，无需修改。
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "course-scheduling")
public class ExternalConfig {

    /** 学校标识 */
    private String school = "default";

    /** 数据源配置 */
    private DataSourceConfig datasource = new DataSourceConfig();

    /** 推送配置 */
    private PushConfig push = new PushConfig();

    // ========== 内部配置类 ==========

    @Data
    public static class DataSourceConfig {
        private EntitySource teacher = new EntitySource();
        private EntitySource course = new EntitySource();
        private EntitySource classroom = new EntitySource();
        private EntitySource timeslot = new EntitySource();
    }

    @Data
    public static class EntitySource {
        /** 数据源类型，对应 DataSource.sourceType() */
        private String type = "default";
        /** 数据源参数 */
        private Map<String, String> params = new HashMap<>();
    }

    @Data
    public static class PushConfig {
        /** 推送渠道列表 */
        private List<PushChannelConfig> channels = new ArrayList<>();

        /** 是否排课完成后自动推送 */
        private boolean autoPush = false;
    }
}

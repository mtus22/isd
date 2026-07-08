package com.course.scheduling.spi;

import com.course.scheduling.service.SchedulingService;

/**
 * 对外推送渠道 SPI
 * <p>
 * 二次开发：实现此接口，@Component 注册，自动被框架发现。
 * 每个实现必须唯一标识 channelName()，配置中通过该名称引用。
 * <p>
 * 示例：食堂系统对接
 * <pre>
 * &#064;Component
 * &#064;Qualifier("canteen_push")
 * public class CanteenPushChannel implements PushChannel {
 *     public String channelName() { return "canteen"; }
 *     public PushResult push(SchedulingService.ScheduleResult data, PushConfig config) { ... }
 * }
 * </pre>
 */
public interface PushChannel {

    /** 渠道标识，配置中引用，如 "db_mysql"、"nankai_wechat" */
    String channelName();

    /**
     * 推送排课结果
     * @param data   排课结果
     * @param config 该渠道的配置参数（从 yml 读取）
     * @return 推送结果
     */
    PushResult push(SchedulingService.ScheduleResult data, PushConfig config);
}

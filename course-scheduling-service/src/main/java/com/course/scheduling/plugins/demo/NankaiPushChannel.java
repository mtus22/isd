package com.course.scheduling.plugins.demo;

import com.course.scheduling.service.SchedulingService;
import com.course.scheduling.spi.PushChannel;
import com.course.scheduling.spi.PushConfig;
import com.course.scheduling.spi.PushResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 示例：推送到南开大学微信教务
 * <p>
 * 演示推送渠道的自定义实现。
 * 真实场景中会调用微信模板消息或企业微信 API。
 */
@Slf4j
@Component("nankaiPushChannel")
public class NankaiPushChannel implements PushChannel {

    @Override
    public String channelName() {
        return "nankai_wechat";
    }

    @Override
    public PushResult push(SchedulingService.ScheduleResult data, PushConfig config) {
        log.info("推送到南开微信教务, 得分={}, 记录数={}, extra={}",
                data.getScore(),
                data.getItems() != null ? data.getItems().size() : 0,
                config.getExtra());

        // 真实代码示例：
        // String appId = config.getExtra().get("appId");
        // String appSecret = config.getExtra().get("appSecret");
        // String templateId = config.getExtra().get("templateId");
        //
        // // 1. 获取 access_token
        // String token = getWechatToken(appId, appSecret);
        //
        // // 2. 构建模板消息
        // for (SchedulingService.Item item : data.getItems()) {
        //     WechatTemplateMsg msg = new WechatTemplateMsg();
        //     msg.setTouser(getStudentOpenId(item.getClassName()));
        //     msg.setTemplateId(templateId);
        //     msg.setData(Map.of(
        //         "course", item.getCourseName(),
        //         "teacher", item.getTeacherName(),
        //         "time", "周" + item.getDayOfWeek() + " 第" + item.getStartPeriod() + "-" + item.getEndPeriod() + "节",
        //         "room", item.getRoom()
        //     ));
        //     sendWechatMsg(token, msg);
        // }

        // 演示：打印到日志
        if (data.getItems() != null) {
            data.getItems().forEach(item ->
                log.info("  → {} | {} | 周{} 第{}-{}节 | {}",
                        item.getCourseName(), item.getTeacherName(),
                        item.getDayOfWeek(), item.getStartPeriod(),
                        item.getEndPeriod(), item.getRoom())
            );
        }

        log.info("南开微信推送完成");
        return PushResult.ok(channelName(), "demo_record_id");
    }
}

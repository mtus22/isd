package com.course.scheduling.controller;

import com.course.scheduling.service.SchedulingService;
import com.course.scheduling.spi.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 对外推送接口
 * <p>
 * 产品固定代码，不修改。
 * 二次开发：实现 PushChannel SPI 接口，自动扩展推送渠道。
 */
@Slf4j
@RestController
@RequestMapping("/api/external/push")
@RequiredArgsConstructor
public class ExternalPushController {

    private final SchedulingService schedulingService;
    private final SchoolContext schoolContext;

    /**
     * 推送到指定渠道
     * POST /api/external/push/{channel}
     * Body: {"config": {...}}
     */
    @PostMapping("/{channel}")
    public ApiResult push(@PathVariable String channel,
                          @RequestBody PushRequest request) {
        try {
            SchedulingService.ScheduleResult result = schedulingService.getCurrentSchedule();
            PushChannel pushChannel = schoolContext.getPushChannel(channel);
            PushConfig config = request.getConfig() != null ? request.getConfig() : new PushConfig();
            config.setType(channel);
            PushResult pr = pushChannel.push(result, config);
            return ApiResult.ok(pr);
        } catch (Exception e) {
            log.error("推送失败 [{}]: {}", channel, e.getMessage());
            return ApiResult.error("推送失败: " + e.getMessage());
        }
    }

    /**
     * 推送到所有已配置的渠道
     * POST /api/external/push/all
     */
    @PostMapping("/all")
    public ApiResult pushAll(@RequestBody(required = false) PushAllRequest request) {
        List<PushChannelConfig> channels = request != null && request.getChannels() != null
                ? request.getChannels()
                : List.of(); // 实际应从 yml 配置加载
        SchedulingService.ScheduleResult result = schedulingService.getCurrentSchedule();
        List<PushResult> results = schoolContext.pushToAll(channels, result);
        return ApiResult.ok(results);
    }

    /**
     * 获取所有可用推送渠道
     * GET /api/external/push/channels
     */
    @GetMapping("/channels")
    public ApiResult listChannels() {
        if (schoolContext.getAllPushChannels() == null) {
            return ApiResult.ok(List.of());
        }
        List<ChannelInfo> list = schoolContext.getAllPushChannels().stream()
                .map(c -> new ChannelInfo(c.channelName(), c.getClass().getSimpleName()))
                .toList();
        return ApiResult.ok(list);
    }

    // ========== 请求体 ==========

    @Data
    public static class PushRequest {
        private PushConfig config;
    }

    @Data
    public static class PushAllRequest {
        private List<PushChannelConfig> channels;
    }

    @Data
    @AllArgsConstructor
    public static class ChannelInfo {
        private String name;
        private String implClass;
    }

    // ========== 统一返回 ==========

    @Data
    @AllArgsConstructor
    public static class ApiResult {
        private boolean success;
        private Object data;
        private String error;

        public static ApiResult ok(Object data) {
            return new ApiResult(true, data, null);
        }
        public static ApiResult error(String msg) {
            return new ApiResult(false, null, msg);
        }
    }
}

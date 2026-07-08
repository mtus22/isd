package com.course.scheduling.channel;

import com.course.scheduling.service.SchedulingService;
import com.course.scheduling.spi.PushChannel;
import com.course.scheduling.spi.PushConfig;
import com.course.scheduling.spi.PushResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * 内置：通过 HTTP API 推送到外部系统
 * <p>
 * 配置示例：
 * <pre>
 * course-scheduling:
 *   push:
 *     channels:
 *       - type: http_jiaowu
 *         url: https://jiaowu.example.com/api/schedule/import
 *         extra:
 *           api-key: xxx
 * </pre>
 */
@Slf4j
@Component("httpPushChannel")
public class HttpPushChannel implements PushChannel {

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public String channelName() {
        return "http";
    }

    @Override
    public PushResult push(SchedulingService.ScheduleResult data, PushConfig config) {
        try {
            String json = mapper.writeValueAsString(data);
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(config.getUrl()))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(30));

            // 扩展参数中的 header
            if (config.getExtra() != null) {
                config.getExtra().forEach(builder::header);
            }

            builder.POST(HttpRequest.BodyPublishers.ofString(json));
            HttpResponse<String> resp = client.send(builder.build(),
                    HttpResponse.BodyHandlers.ofString());

            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                log.info("HTTP推送成功: {} -> {}", config.getUrl(), resp.statusCode());
                return PushResult.ok(channelName(), resp.body());
            } else {
                log.warn("HTTP推送异常: {} -> {}", config.getUrl(), resp.statusCode());
                return PushResult.fail(channelName(),
                        "HTTP " + resp.statusCode() + ": " + resp.body());
            }

        } catch (Exception e) {
            log.error("HTTP推送失败: {}", e.getMessage());
            return PushResult.fail(channelName(), e.getMessage());
        }
    }
}

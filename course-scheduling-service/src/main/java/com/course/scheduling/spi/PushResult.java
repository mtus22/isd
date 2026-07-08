package com.course.scheduling.spi;

import lombok.Data;

/**
 * 推送结果
 */
@Data
public class PushResult {

    private boolean success;

    private String channelName;

    /** 失败时的错误消息 */
    private String error;

    /** 推送记录 ID（由渠道自行生成） */
    private String recordId;

    public static PushResult ok(String channelName, String recordId) {
        PushResult r = new PushResult();
        r.success = true;
        r.channelName = channelName;
        r.recordId = recordId;
        return r;
    }

    public static PushResult fail(String channelName, String error) {
        PushResult r = new PushResult();
        r.success = false;
        r.channelName = channelName;
        r.error = error;
        return r;
    }
}

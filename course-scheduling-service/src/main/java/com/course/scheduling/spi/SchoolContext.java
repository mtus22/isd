package com.course.scheduling.spi;

import com.course.scheduling.entity.*;
import com.course.scheduling.service.SchedulingService;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 学校上下文 — SPI 路由中心
 * <p>
 * 框架内部使用，根据当前激活的 profile（= 学校）自动路由到对应 SPI 实现。
 * 二次开发不需要动这个类。
 */
@Slf4j
@Component
public class SchoolContext {

    @Getter
    @Value("${course-scheduling.school:default}")
    private String schoolId;

    @Autowired(required = false)
    private List<PushChannel> allPushChannels;

    public List<PushChannel> getAllPushChannels() {
        return allPushChannels;
    }

    @Autowired(required = false)
    private List<DataSource> allDataSources;

    @Autowired(required = false)
    private List<DataTransform> allTransforms;

    private final Map<String, PushChannel> pushCache = new ConcurrentHashMap<>();
    private final Map<String, DataSource> dsCache = new ConcurrentHashMap<>();
    private final Map<String, DataTransform> transformCache = new ConcurrentHashMap<>();

    /** 获取当前学校可用的推送渠道 */
    public PushChannel getPushChannel(String channelName) {
        return pushCache.computeIfAbsent(channelName, name ->
            allPushChannels.stream()
                .filter(c -> c.channelName().equals(name))
                .findFirst()
                .orElseThrow(() -> new RuntimeException(
                    "未找到推送渠道: " + name + "，当前学校: " + schoolId))
        );
    }

    /** 获取当前学校的数据源 */
    public DataSource getDataSource(String sourceType) {
        return dsCache.computeIfAbsent(sourceType, type ->
            allDataSources.stream()
                .filter(d -> d.sourceType().equals(type))
                .findFirst()
                .orElseThrow(() -> new RuntimeException(
                    "未找到数据源: " + type + "，当前学校: " + schoolId))
        );
    }

    /** 获取当前学校的数据转换器 */
    public DataTransform getDataTransform() {
        return transformCache.computeIfAbsent(schoolId, id ->
            allTransforms.stream()
                .filter(t -> t.school().equals(id))
                .findFirst()
                .orElse(null)   // 没有转换器 = 直接用原始数据
        );
    }

    // ========== 便捷方法 ==========

    /** 从配置的数据源拉取教师列表 */
    public List<Teacher> fetchTeachers(String sourceType, Map<String, String> params) {
        DataSource ds = getDataSource(sourceType);
        List<Teacher> teachers = ds.fetchTeachers(params);
        DataTransform transform = getDataTransform();
        if (transform == null || teachers != null) return teachers;
        // 如果有 transform 但 DataSource 返回了 List<Map> 的情况由具体实现处理
        return teachers;
    }

    public List<Course> fetchCourses(String sourceType, Map<String, String> params) {
        return getDataSource(sourceType).fetchCourses(params);
    }

    public List<Classroom> fetchClassrooms(String sourceType, Map<String, String> params) {
        return getDataSource(sourceType).fetchClassrooms(params);
    }

    public List<TimeSlot> fetchTimeSlots(String sourceType, Map<String, String> params) {
        return getDataSource(sourceType).fetchTimeSlots(params);
    }

    /** 向所有已配置的渠道推送排课结果 */
    public List<PushResult> pushToAll(List<PushChannelConfig> channelConfigs,
                                      SchedulingService.ScheduleResult data) {
        return channelConfigs.stream().map(cfg -> {
            try {
                PushChannel ch = getPushChannel(cfg.getType());
                PushConfig pushCfg = new PushConfig();
                pushCfg.setType(cfg.getType());
                pushCfg.setUrl(cfg.getUrl());
                pushCfg.setJdbcUrl(cfg.getJdbcUrl());
                pushCfg.setUsername(cfg.getUsername());
                pushCfg.setPassword(cfg.getPassword());
                pushCfg.setExtra(cfg.getExtra());
                return ch.push(data, pushCfg);
            } catch (Exception e) {
                log.error("推送失败 [{}] {}", cfg.getType(), e.getMessage());
                return PushResult.fail(cfg.getType(), e.getMessage());
            }
        }).toList();
    }
}

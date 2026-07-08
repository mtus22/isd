package com.course.scheduling.channel;

import com.course.scheduling.service.SchedulingService;
import com.course.scheduling.spi.PushChannel;
import com.course.scheduling.spi.PushConfig;
import com.course.scheduling.spi.PushResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.sql.*;

/**
 * 内置：推送到外部数据库
 * <p>
 * 配置示例：
 * <pre>
 * course-scheduling:
 *   push:
 *     channels:
 *       - type: db_mysql
 *         jdbcUrl: jdbc:mysql://外部IP:3306/jiaowu
 *         username: root
 *         password: xxx
 * </pre>
 */
@Slf4j
@Component("dbPushChannel")
public class DatabasePushChannel implements PushChannel {

    @Override
    public String channelName() {
        return "db_mysql";
    }

    @Override
    public PushResult push(SchedulingService.ScheduleResult data, PushConfig config) {
        String sql = "INSERT INTO schedule_result " +
                "(course_name, teacher_name, day_of_week, start_period, end_period, room, score) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(
                config.getJdbcUrl(), config.getUsername(), config.getPassword());
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (data.getItems() != null) {
                for (SchedulingService.Item item : data.getItems()) {
                    ps.setString(1, item.getCourseName());
                    ps.setString(2, item.getTeacherName());
                    ps.setInt(3, item.getDayOfWeek());
                    ps.setInt(4, item.getStartPeriod());
                    ps.setInt(5, item.getEndPeriod());
                    ps.setString(6, item.getRoom());
                    ps.setString(7, data.getScore());
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            log.info("数据库推送完成: {} 条记录", data.getItems() != null ? data.getItems().size() : 0);
            return PushResult.ok(channelName(), null);

        } catch (SQLException e) {
            log.error("数据库推送失败: {}", e.getMessage());
            return PushResult.fail(channelName(), e.getMessage());
        }
    }
}

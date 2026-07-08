package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 时间段定义（如：周一第1-2节、周三第3-4节）
 */
@Data
@Entity
@Table(name = "time_slot")
public class TimeSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 星期几：1=周一 ... 7=周日 */
    @Column(name = "day_of_week", nullable = false)
    private Integer dayOfWeek;

    /** 开始节次（1-based） */
    @Column(name = "start_period", nullable = false)
    private Integer startPeriod;

    /** 结束节次 */
    @Column(name = "end_period", nullable = false)
    private Integer endPeriod;

    /** 包含几节课 */
    @Column(name = "period_count", nullable = false)
    private Integer periodCount;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}

package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;

/**
 * 临时活动：停课 / 补课 / 借用教室
 */
@Data
@Entity
@Table(name = "temporary_activity")
public class TemporaryActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 标题 */
    @Column(nullable = false)
    private String title;

    /** 类型：停课 / 补课 / 借用教室 */
    @Column(nullable = false)
    private String type;

    /** 星期（1=周一） */
    private Integer dayOfWeek;

    /** 开始节次 */
    private Integer startPeriod;

    /** 结束节次 */
    private Integer endPeriod;

    /** 教室 */
    private String room;

    /** 说明 */
    private String description;
}

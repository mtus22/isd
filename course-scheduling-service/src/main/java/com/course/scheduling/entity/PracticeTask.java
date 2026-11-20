package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;

/**
 * 实践教学：课程设计 / 毕业设计 / 实习
 */
@Data
@Entity
@Table(name = "practice_task")
public class PracticeTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 类型：课程设计 / 毕业设计 / 实习 */
    @Column(nullable = false)
    private String type;

    /** 名称 */
    @Column(nullable = false)
    private String name;

    /** 班级 */
    private String className;

    /** 起始周次 */
    private Integer startWeek;

    /** 结束周次 */
    private Integer endWeek;

    /** 说明 */
    private String description;
}

package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 课程
 */
@Data
@Entity
@Table(name = "course")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    /** 学分数 */
    @Column(nullable = false)
    private Integer credits;

    /** 每周课时数 */
    @Column(name = "periods_per_week", nullable = false)
    private Integer periodsPerWeek;

    /** 总周数 */
    @Column(name = "total_weeks")
    private Integer totalWeeks = 18;

    /** 年级 */
    private String grade;

    /** 专业 */
    private String major;

    /** 班级 */
    @Column(name = "class_name")
    private String className;

    /** 学生人数（用于排教室） */
    @Column(name = "student_count")
    private Integer studentCount;

    /** 授课老师ID */
    @Column(name = "teacher_id")
    private Long teacherId;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}

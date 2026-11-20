package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 课程（课程字典）：只描述"教什么"，不承载排课输入。
 * 排课所需的老师/人数/教室类型/周学时/周次等均在教学班（TeachingClass）中指定。
 * 对齐南师大 T_JW_KCHJ_COURSE（纯课程字典）。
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

    /** 专业（用于推荐教师等） */
    private String major;

    /** 课程性质：必修课 / 限选课 / 任选课（对应南师大 KCLB1） */
    @Column(name = "course_nature")
    private String courseNature = "必修课";

    /** 是否体育课（体育课后不连续排课） */
    @Column(name = "is_physical")
    private Boolean isPhysical = false;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}

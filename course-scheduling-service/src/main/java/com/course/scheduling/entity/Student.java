package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;

/**
 * 学生
 */
@Data
@Entity
@Table(name = "student")
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 学号 */
    @Column(name = "student_no", nullable = false, unique = true)
    private String studentNo;

    /** 姓名 */
    @Column(nullable = false)
    private String name;

    /** 性别 */
    private String gender;

    /** 年级 */
    private String grade;

    /** 专业 */
    private String major;

    /** 院系 */
    private String department;

    /** 行政班 */
    @Column(name = "admin_class")
    private String adminClass;
}

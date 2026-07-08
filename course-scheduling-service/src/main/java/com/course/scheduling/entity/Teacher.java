package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 教师
 */
@Data
@Entity
@Table(name = "teacher")
public class Teacher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    /** 所属院系 */
    private String department;

    /** 每周最大课时 */
    @Column(name = "max_hours_per_week")
    private Integer maxHoursPerWeek = 20;

    /** 偏好时间（JSON: [{"day":1,"period":2},{"day":3,"period":4}]） */
    @Column(name = "preferred_times", columnDefinition = "TEXT")
    private String preferredTimes;

    /** 不想要的时间（JSON格式同上） */
    @Column(name = "avoid_times", columnDefinition = "TEXT")
    private String avoidTimes;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}

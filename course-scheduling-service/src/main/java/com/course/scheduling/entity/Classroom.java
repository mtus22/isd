package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 教室
 */
@Data
@Entity
@Table(name = "classroom")
public class Classroom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    /** 所在楼栋 */
    private String building;

    /** 容纳人数 */
    @Column(nullable = false)
    private Integer capacity;

    /** 教室类型：普通教室/多媒体教室/阶梯教室/机房/实验室/活动室 */
    @Column(name = "room_type")
    private String type = "普通教室";

    /** 设备（JSON数组: ["投影","音响","多媒体"]） */
    @Column(columnDefinition = "TEXT")
    private String equipment;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}

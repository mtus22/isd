package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

/**
 * 节假日（法定假日）
 * 按具体日期范围存储（对齐南师大 T_KB_HOLIDAY 的 HDATE），
 * 支持跨周、不满周的放假（如国庆 10.1-10.7）。
 * 排课时据此避开具体上课日期。
 */
@Data
@Entity
@Table(name = "holiday")
public class Holiday {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 节假日名称 */
    @Column(nullable = false)
    private String name;

    /** 开始日期 */
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    /** 结束日期 */
    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;
}

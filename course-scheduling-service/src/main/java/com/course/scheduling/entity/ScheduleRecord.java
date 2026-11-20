package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 已确认的排课结果（落库生效）
 * 一键排课生成 3 套方案（内存），用户确认某套后写入此表，成为正式课表。
 * 开课过程中的调课会同步更新 itemsJson。
 * 对齐南师大 T_JW_LESSONSCHEDULE 的"课表落库 + 锁定/调课"机制。
 */
@Data
@Entity
@Table(name = "schedule_record")
public class ScheduleRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 方案名（方案A/方案B/方案C） */
    @Column(name = "scheme_name")
    private String schemeName;

    /** 学年（如 2026） */
    @Column(name = "xn")
    private String xn;

    /** 学期（0秋 1春） */
    @Column(name = "xq")
    private String xq;

    /** 排课结果（Item 列表的 JSON，含课程/教学班/老师/教室/周次/节次） */
    @Column(name = "items_json", columnDefinition = "TEXT")
    private String itemsJson;

    /** 是否已确认生效 */
    @Column(name = "confirmed")
    private Boolean confirmed = true;

    /** 确认时间 */
    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;

    /** 最近更新时间（调课后更新） */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

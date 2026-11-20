package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;

/**
 * 排课时间设置
 * 定义排课的时间框架：学期周数、周排课天数、上午/下午/晚上节数
 */
@Data
@Entity
@Table(name = "arrangement_config")
public class ArrangementConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 学年（如 2026） */
    private String xn;

    /** 学期（1=第一学期 2=第二学期） */
    private String xq;

    /** 学期上课周数 */
    @Column(name = "weeks_per_term")
    private Integer weeksPerTerm = 18;

    /** 周排课天数 */
    @Column(name = "days_per_week")
    private Integer daysPerWeek = 5;

    /** 上午排课节数 */
    @Column(name = "morning_periods")
    private Integer morningPeriods = 4;

    /** 下午排课节数 */
    @Column(name = "afternoon_periods")
    private Integer afternoonPeriods = 4;

    /** 晚上排课节数 */
    @Column(name = "evening_periods")
    private Integer eveningPeriods = 0;

    /** 上午下午是否连排（0否 1是） */
    @Column(name = "morning_afternoon_connect")
    private String morningAfternoonConnect = "0";

    /** 开学日期（第1周周一，格式 yyyy-MM-dd，用于校历） */
    @Column(name = "term_start_date")
    private String termStartDate = "2026-02-23";

    /** 是否自动排周六（默认否，周末通常手工排） */
    @Column(name = "arrange_saturday")
    private Boolean arrangeSaturday = false;

    /** 是否自动排周日（默认否，周末通常手工排） */
    @Column(name = "arrange_sunday")
    private Boolean arrangeSunday = false;
}

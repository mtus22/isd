package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;

/**
 * 教学班：一门课的一次具体开课，是排课的基本单位。
 * 承载排课的全部输入：老师、人数、教室类型、周学时、周次等。
 * 对齐南师大 T_JW_TEACHINGTASK（教学任务）。
 */
@Data
@Entity
@Table(name = "teaching_class")
public class TeachingClass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 教学班代码 */
    @Column(name = "class_code")
    private String classCode;

    /** 教学班名称 */
    @Column(name = "class_name")
    private String className;

    /** 课程ID（外键，关联 course.id） */
    @Column(name = "course_id")
    private Long courseId;

    /** 课程名称（冗余，便于显示） */
    @Column(name = "course_name")
    private String courseName;

    /** 所属行政班 */
    @Column(name = "admin_class")
    private String adminClass;

    /** 主讲教师ID */
    @Column(name = "teacher_id")
    private Long teacherId;

    /** 辅讲教师ID */
    @Column(name = "second_teacher_id")
    private Long secondTeacherId;

    /** 选课人数 */
    @Column(name = "student_count")
    private Integer studentCount;

    /** 上期教室ID（教室延续约束用，排课前从历史课表填充） */
    @Column(name = "previous_room_id")
    private Long previousRoomId;

    /** 所需教室类型（机房/实验室/活动室，null 表示不限） */
    @Column(name = "required_room_type")
    private String requiredRoomType;

    /** 每周课时数 */
    @Column(name = "periods_per_week")
    private Integer periodsPerWeek;

    /** 总周数 */
    @Column(name = "total_weeks")
    private Integer totalWeeks = 18;

    /** 周次类型：每周 / 单周 / 双周 */
    @Column(name = "week_type")
    private String weekType = "每周";

    /** 起始周次 */
    @Column(name = "start_week")
    private Integer startWeek = 1;

    /** 结束周次 */
    @Column(name = "end_week")
    private Integer endWeek = 16;
}

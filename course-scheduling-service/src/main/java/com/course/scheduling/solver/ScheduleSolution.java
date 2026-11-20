package com.course.scheduling.solver;

import com.course.scheduling.entity.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.optaplanner.core.api.domain.constraintweight.ConstraintConfigurationProvider;
import org.optaplanner.core.api.domain.solution.PlanningEntityCollectionProperty;
import org.optaplanner.core.api.domain.solution.PlanningScore;
import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.api.domain.solution.ProblemFactCollectionProperty;
import org.optaplanner.core.api.domain.valuerange.ValueRangeProvider;
import org.optaplanner.core.api.score.buildin.hardsoft.HardSoftScore;

import java.util.List;

/**
 * OptaPlanner 排课解决方案
 * 定义了问题事实（课程、教师、教室、时间段）和规划实体（排课分配）
 */
@PlanningSolution
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleSolution {

    /** 问题事实：所有时间段 */
    @ProblemFactCollectionProperty
    @ValueRangeProvider(id = "timeSlotRange")
    private List<TimeSlot> timeSlots;

    /** 问题事实：所有课程（显式声明，保证 OptaPlanner clone 时字段完整） */
    @ProblemFactCollectionProperty
    private List<Course> courses;

    /** 问题事实：所有教学班（排课单位，显式声明保证 clone 完整） */
    @ProblemFactCollectionProperty
    private List<TeachingClass> teachingClasses;

    /** 问题事实：所有教室（值范围由 ScheduleAssignment 动态提供，按课程类型过滤） */
    @ProblemFactCollectionProperty
    private List<Classroom> classrooms;

    /** 问题事实：所有教师 */
    @ProblemFactCollectionProperty
    private List<Teacher> teachers;

    /** 规划实体：排课分配列表 */
    @PlanningEntityCollectionProperty
    private List<ScheduleAssignment> assignments;

    /** 约束权重配置 */
    @ConstraintConfigurationProvider
    private SchedulingConstraintConfig constraintConfiguration;

    /** 得分 */
    @PlanningScore
    private HardSoftScore score;
}

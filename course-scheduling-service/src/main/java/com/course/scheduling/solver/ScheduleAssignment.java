package com.course.scheduling.solver;

import com.course.scheduling.entity.Course;
import com.course.scheduling.entity.Classroom;
import com.course.scheduling.entity.Teacher;
import com.course.scheduling.entity.TimeSlot;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.lookup.PlanningId;
import org.optaplanner.core.api.domain.variable.PlanningVariable;

/**
 * 排课分配实体 —— OptaPlanner 的规划实体
 * 每门课需要分配：时间段 + 教室 + 教师
 */
@PlanningEntity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleAssignment {

    @PlanningId
    private Long id;

    /** 要排的课程（固定，不参与规划） */
    private Course course;

    /** 时间段变量 */
    @PlanningVariable(valueRangeProviderRefs = {"timeSlotRange"})
    private TimeSlot timeSlot;

    /** 教室变量 */
    @PlanningVariable(valueRangeProviderRefs = {"classroomRange"})
    private Classroom classroom;

    /** 教师变量（如果有多个老师可教这门课） */
    @PlanningVariable(valueRangeProviderRefs = {"teacherRange"}, nullable = true)
    private Teacher teacher;
}

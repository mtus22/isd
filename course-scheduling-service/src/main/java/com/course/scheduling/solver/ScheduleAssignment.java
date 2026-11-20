package com.course.scheduling.solver;

import com.course.scheduling.entity.Classroom;
import com.course.scheduling.entity.Course;
import com.course.scheduling.entity.Teacher;
import com.course.scheduling.entity.TeachingClass;
import com.course.scheduling.entity.TimeSlot;
import com.course.scheduling.service.SchedulingService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.lookup.PlanningId;
import org.optaplanner.core.api.domain.valuerange.ValueRangeProvider;
import org.optaplanner.core.api.domain.variable.PlanningVariable;

import java.util.ArrayList;
import java.util.List;

/**
 * 排课分配实体 —— OptaPlanner 的规划实体
 * 排课单位是教学班（不是课程），每个教学班需要分配：时间段 + 教室 + 教师
 */
@PlanningEntity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleAssignment {

    @PlanningId
    private Long id;

    /** 要排的教学班（固定，不参与规划） */
    private TeachingClass teachingClass;

    /** 对应课程（固定，从教学班解析，供约束与结果直接读取课程属性） */
    private Course course;

    /** 时间段变量 */
    @PlanningVariable(valueRangeProviderRefs = {"timeSlotRange"})
    private TimeSlot timeSlot;

    /** 教室变量 */
    @PlanningVariable(valueRangeProviderRefs = {"classroomRange"})
    private Classroom classroom;

    /** 主讲教师（固定，在教学班中指定，不参与规划） */
    private Teacher teacher;

    /** 辅讲教师（固定，跟随教学班，不参与规划） */
    private Teacher secondTeacher;

    /** 本时段实际上课节数（周学时奇数时末段为 1 节，默认 2 节） */
    private int periods = 2;

    /** 动态值范围：按教学班所需教室类型过滤可选教室（如上机课只提供机房） */
    @ValueRangeProvider(id = "classroomRange")
    public List<Classroom> getAvailableClassrooms() {
        if (teachingClass == null) return SchedulingService.ALL_CLASSROOMS;
        String req = teachingClass.getRequiredRoomType();
        if (req == null || req.isEmpty()) return SchedulingService.ALL_CLASSROOMS;
        List<Classroom> result = new ArrayList<>();
        for (Classroom c : SchedulingService.ALL_CLASSROOMS) {
            if (req.equals(c.getType())) result.add(c);
        }
        return result;
    }
}

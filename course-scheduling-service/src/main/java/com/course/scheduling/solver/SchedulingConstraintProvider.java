package com.course.scheduling.solver;

import org.optaplanner.core.api.score.buildin.hardsoft.HardSoftScore;
import org.optaplanner.core.api.score.stream.Constraint;
import org.optaplanner.core.api.score.stream.ConstraintFactory;
import org.optaplanner.core.api.score.stream.ConstraintProvider;
import org.optaplanner.core.api.score.stream.Joiners;

import java.time.DayOfWeek;

/**
 * 排课约束定义
 * 硬约束（必须满足） + 软约束（尽量满足）
 */
public class SchedulingConstraintProvider implements ConstraintProvider {

    @Override
    public Constraint[] defineConstraints(ConstraintFactory factory) {
        return new Constraint[]{
                // ========== 硬约束 ==========
                sameTimeSameRoomConflict(factory),   // 同一时间同一教室不能有两门课
                sameTimeSameTeacherConflict(factory), // 同一时间同一老师不能上两门课
                roomCapacity(factory),                // 教室容量必须 >= 学生数

                // ========== 软约束 ==========
                teacherPreferredTime(factory),        // 尽量满足老师偏好时间
                teacherAvoidTime(factory),            // 尽量避开老师不喜欢的时间
        };
    }

    // ==================== 硬约束 ====================

    /**
     * 约束1：同一时间同一教室只能有一门课
     */
    private Constraint sameTimeSameRoomConflict(ConstraintFactory factory) {
        return factory.forEachUniquePair(ScheduleAssignment.class,
                        Joiners.equal(ScheduleAssignment::getTimeSlot),
                        Joiners.equal(ScheduleAssignment::getClassroom))
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("教室冲突");
    }

    /**
     * 约束2：同一时间同一老师只能上一门课
     */
    private Constraint sameTimeSameTeacherConflict(ConstraintFactory factory) {
        return factory.forEachUniquePair(ScheduleAssignment.class,
                        Joiners.equal(ScheduleAssignment::getTimeSlot),
                        Joiners.equal(ScheduleAssignment::getTeacher))
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("教师冲突");
    }

    /**
     * 约束3：教室容量必须 >= 学生数
     */
    private Constraint roomCapacity(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> a.getClassroom().getCapacity() < a.getCourse().getStudentCount())
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("教室容量不足");
    }

    // ==================== 软约束 ====================

    /**
     * 约束4：尽量把课排在老师偏好的时间段
     * 教师 preferredTimes 字段存储 JSON：[{"day":1,"period":2}]
     * 简化实现：这里只做演示，实际应解析JSON做精确匹配
     */
    private Constraint teacherPreferredTime(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> a.getTeacher() != null
                        && a.getTeacher().getPreferredTimes() != null
                        && !a.getTeacher().getPreferredTimes().isEmpty())
                .reward(HardSoftScore.ONE_SOFT)
                .asConstraint("教师偏好时间");
    }

    /**
     * 约束5：尽量避开老师不喜欢的时间
     */
    private Constraint teacherAvoidTime(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> a.getTeacher() != null
                        && a.getTeacher().getAvoidTimes() != null
                        && !a.getTeacher().getAvoidTimes().isEmpty()
                        && a.getTeacher().getAvoidTimes().contains(
                                String.valueOf(a.getTimeSlot().getDayOfWeek())))
                .penalize(HardSoftScore.ONE_SOFT)
                .asConstraint("教师避开时间");
    }
}

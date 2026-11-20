package com.course.scheduling.solver;

import com.course.scheduling.service.SchedulingService;
import org.optaplanner.core.api.score.buildin.hardsoft.HardSoftScore;
import org.optaplanner.core.api.score.stream.Constraint;
import org.optaplanner.core.api.score.stream.ConstraintCollectors;
import org.optaplanner.core.api.score.stream.ConstraintFactory;
import org.optaplanner.core.api.score.stream.ConstraintProvider;
import org.optaplanner.core.api.score.stream.Joiners;

/**
 * 排课约束定义
 * 硬约束（必须满足）+ 软约束（尽量满足，权重可配置以生成多套方案）
 */
public class SchedulingConstraintProvider implements ConstraintProvider {

    @Override
    public Constraint[] defineConstraints(ConstraintFactory factory) {
        return new Constraint[]{
                // ========== 硬约束 ==========
                sameTimeSameRoomConflict(factory),
                sameTimeSameTeacherConflict(factory),
                sameTimeSameClassConflict(factory),
                roomCapacity(factory),
                roomTypeMatch(factory),
                teacherMaxHours(factory),     // 教师课时超限
                secondTeacherMaxHours(factory), // 辅讲教师课时超限

                // ========== 软约束（权重可配置） ==========
                courseSpread(factory),        // 课程均衡分布
                classSpread(factory),         // 班级课程均衡
                teacherPreferred(factory),    // 教师偏好时间
                teacherAvoid(factory),        // 教师避开时间
                classroomFit(factory),        // 教室容量匹配
                coursePriority(factory),      // 大课优先上午
                physicalNotSeries(factory),   // 体育课后不连排
                teacherLoadBalance(factory),  // 教师课时均衡
                roomUsageBalance(factory),    // 教室使用均衡
                roomContinuity(factory),      // 教室延续（沿用上期教室）
        };
    }

    // ==================== 硬约束 ====================

    private Constraint sameTimeSameRoomConflict(ConstraintFactory factory) {
        return factory.forEachUniquePair(ScheduleAssignment.class)
                .filter((a, b) -> timeClash(a, b) && a.getClassroom() != null && a.getClassroom().equals(b.getClassroom()))
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("教室冲突");
    }

    private Constraint sameTimeSameTeacherConflict(ConstraintFactory factory) {
        return factory.forEachUniquePair(ScheduleAssignment.class)
                .filter((a, b) -> timeClash(a, b) && a.getTeacher() != null && a.getTeacher().equals(b.getTeacher()))
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("教师冲突");
    }

    private Constraint sameTimeSameClassConflict(ConstraintFactory factory) {
        return factory.forEachUniquePair(ScheduleAssignment.class)
                .filter((a, b) -> timeClash(a, b)
                        && a.getTeachingClass() != null && a.getTeachingClass().getAdminClass() != null
                        && a.getTeachingClass().getAdminClass().equals(b.getTeachingClass().getAdminClass()))
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("班级冲突");
    }

    private Constraint roomCapacity(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> a.getClassroom() != null && a.getTeachingClass() != null
                        && a.getClassroom().getCapacity() < a.getTeachingClass().getStudentCount())
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("教室容量不足");
    }

    /** 教室类型匹配：教学班所需教室类型与教室类型一致（如上机课排机房、体育课排活动室） */
    private Constraint roomTypeMatch(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> {
                    if (a.getClassroom() == null || a.getTeachingClass() == null) return false;
                    String req = a.getTeachingClass().getRequiredRoomType();
                    return req != null && !req.isEmpty() && !req.equals(a.getClassroom().getType());
                })
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("教室类型匹配");
    }

    /** 教师每周课时不超过最大课时（硬约束） */
    private Constraint teacherMaxHours(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> a.getTeacher() != null && a.getTimeSlot() != null)
                .groupBy(ScheduleAssignment::getTeacher,
                        ConstraintCollectors.sum(ScheduleAssignment::getPeriods))
                .filter((teacher, total) -> teacher.getMaxHoursPerWeek() != null
                        && total > teacher.getMaxHoursPerWeek())
                .penalize(HardSoftScore.ONE_HARD, (teacher, total) -> total - teacher.getMaxHoursPerWeek())
                .asConstraint("教师课时超限");
    }

    /** 辅讲教师每周课时不超过最大课时（硬约束） */
    private Constraint secondTeacherMaxHours(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> a.getSecondTeacher() != null && a.getTimeSlot() != null)
                .groupBy(ScheduleAssignment::getSecondTeacher,
                        ConstraintCollectors.sum(ScheduleAssignment::getPeriods))
                .filter((teacher, total) -> teacher.getMaxHoursPerWeek() != null
                        && total > teacher.getMaxHoursPerWeek())
                .penalize(HardSoftScore.ONE_HARD, (teacher, total) -> total - teacher.getMaxHoursPerWeek())
                .asConstraint("辅讲教师课时超限");
    }

    // ==================== 软约束 ====================

    /** 课程均衡分布：同一门课的多个时段尽量分散在不同天 */
    private Constraint courseSpread(ConstraintFactory factory) {
        return factory.forEachUniquePair(ScheduleAssignment.class,
                        Joiners.equal(a -> a.getCourse().getId()))
                .filter((a, b) -> a.getTimeSlot() != null && b.getTimeSlot() != null
                        && a.getTimeSlot().getDayOfWeek().equals(b.getTimeSlot().getDayOfWeek()))
                .penalizeConfigurable()
                .asConstraint("课程均衡分布");
    }

    /** 班级课程均衡：同一行政班的课尽量分散到不同天（避免某天没课） */
    private Constraint classSpread(ConstraintFactory factory) {
        return factory.forEachUniquePair(ScheduleAssignment.class,
                        Joiners.equal(a -> a.getTeachingClass().getAdminClass()))
                .filter((a, b) -> a.getTeachingClass().getAdminClass() != null
                        && a.getTimeSlot() != null && b.getTimeSlot() != null
                        && a.getTimeSlot().getDayOfWeek().equals(b.getTimeSlot().getDayOfWeek()))
                .penalizeConfigurable()
                .asConstraint("班级课程均衡");
    }

    /** 教师偏好时间：尽量满足教师偏好的时段 */
    private Constraint teacherPreferred(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> a.getTeacher() != null && a.getTimeSlot() != null
                        && a.getTeacher().getPreferredTimes() != null
                        && !a.getTeacher().getPreferredTimes().isEmpty()
                        && a.getTeacher().getPreferredTimes().contains(
                                String.valueOf(a.getTimeSlot().getDayOfWeek())))
                .rewardConfigurable()
                .asConstraint("教师偏好时间");
    }

    /** 教师避开时间：尽量避开教师不喜欢的时间 */
    private Constraint teacherAvoid(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> a.getTeacher() != null && a.getTimeSlot() != null
                        && a.getTeacher().getAvoidTimes() != null
                        && !a.getTeacher().getAvoidTimes().isEmpty()
                        && a.getTeacher().getAvoidTimes().contains(
                                String.valueOf(a.getTimeSlot().getDayOfWeek())))
                .penalizeConfigurable()
                .asConstraint("教师避开时间");
    }

    /** 教室容量匹配：避免大教室上小班（容量 > 学生数 3 倍才惩罚，真实学校大教室上小班常见） */
    private Constraint classroomFit(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> a.getClassroom() != null && a.getTeachingClass() != null
                        && a.getTeachingClass().getStudentCount() > 0
                        && a.getClassroom().getCapacity() > a.getTeachingClass().getStudentCount() * 3)
                .penalizeConfigurable()
                .asConstraint("教室容量匹配");
    }

    /** 大课优先：人数多的课程优先排上午（好时段） */
    private Constraint coursePriority(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> a.getTimeSlot() != null
                        && a.getTeachingClass() != null
                        && a.getTeachingClass().getStudentCount() >= 40
                        && a.getTimeSlot().getStartPeriod() <= 4)
                .rewardConfigurable()
                .asConstraint("大课优先上午");
    }

    /** 体育课后不连排：体育课后的节次不排同班级其他课 */
    private Constraint physicalNotSeries(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> a.getCourse() != null && a.getCourse().getIsPhysical() != null && a.getCourse().getIsPhysical()
                        && a.getTimeSlot() != null)
                .join(ScheduleAssignment.class,
                        Joiners.equal(a -> a.getTeachingClass().getAdminClass()),
                        Joiners.equal(a -> a.getTimeSlot().getDayOfWeek()))
                .filter((phys, other) -> other.getTimeSlot() != null
                        && other.getTimeSlot().getStartPeriod() == phys.getTimeSlot().getStartPeriod() + 2)
                .penalizeConfigurable()
                .asConstraint("体育课后不连排");
    }

    /** 教师课时均衡：避免个别老师负荷过重（软约束，平方惩罚） */
    private Constraint teacherLoadBalance(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> a.getTeacher() != null && a.getTimeSlot() != null)
                .groupBy(ScheduleAssignment::getTeacher,
                        ConstraintCollectors.sum(ScheduleAssignment::getPeriods))
                .penalize(HardSoftScore.ONE_SOFT, (teacher, total) -> total * total)
                .asConstraint("教师课时均衡");
    }

    /** 教室使用均衡：避免个别教室排满、其他教室空置（软约束，平方惩罚） */
    private Constraint roomUsageBalance(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> a.getClassroom() != null && a.getTimeSlot() != null)
                .groupBy(ScheduleAssignment::getClassroom,
                        ConstraintCollectors.sum(ScheduleAssignment::getPeriods))
                .penalize(HardSoftScore.ONE_SOFT, (room, total) -> total * total)
                .asConstraint("教室使用均衡");
    }

    /** 教室延续：同一教学班尽量沿用上期教室（软约束） */
    private Constraint roomContinuity(ConstraintFactory factory) {
        return factory.forEach(ScheduleAssignment.class)
                .filter(a -> a.getClassroom() != null && a.getTeachingClass() != null
                        && a.getTeachingClass().getPreviousRoomId() != null
                        && a.getClassroom().getId().equals(a.getTeachingClass().getPreviousRoomId()))
                .rewardConfigurable()
                .asConstraint("教室延续");
    }

    /** 判断两个分配是否时间冲突（同日 + 节次区间重叠 + 单双周错开不冲突） */
    private static boolean timeClash(ScheduleAssignment a, ScheduleAssignment b) {
        if (a.getTimeSlot() == null || b.getTimeSlot() == null) return false;
        if (a.getTimeSlot().getDayOfWeek() != b.getTimeSlot().getDayOfWeek()) return false;
        String wa = a.getTeachingClass() == null ? null : a.getTeachingClass().getWeekType();
        String wb = b.getTeachingClass() == null ? null : b.getTeachingClass().getWeekType();
        if ("单周".equals(wa) && "双周".equals(wb)) return false;
        if ("双周".equals(wa) && "单周".equals(wb)) return false;
        int aStart = a.getTimeSlot().getStartPeriod();
        int aEnd = aStart + a.getPeriods() - 1;
        int bStart = b.getTimeSlot().getStartPeriod();
        int bEnd = bStart + b.getPeriods() - 1;
        return aStart <= bEnd && bStart <= aEnd;
    }
}

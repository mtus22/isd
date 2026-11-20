package com.course.scheduling.solver;

import lombok.Data;
import org.optaplanner.core.api.domain.constraintweight.ConstraintConfiguration;
import org.optaplanner.core.api.domain.constraintweight.ConstraintWeight;
import org.optaplanner.core.api.score.buildin.hardsoft.HardSoftScore;

/**
 * 排课约束权重配置
 * 通过调整软约束权重，可以生成多套侧重点不同的排课方案
 */
@Data
@ConstraintConfiguration
public class SchedulingConstraintConfig {

    /** 课程均衡分布：同一门课尽量分散在不同天 */
    @ConstraintWeight("课程均衡分布")
    private HardSoftScore courseSpread = HardSoftScore.ofSoft(1);

    /** 班级课程均衡：同一行政班的课尽量分散到不同天 */
    @ConstraintWeight("班级课程均衡")
    private HardSoftScore classSpread = HardSoftScore.ofSoft(2);

    /** 教师偏好时间：尽量满足教师偏好 */
    @ConstraintWeight("教师偏好时间")
    private HardSoftScore teacherPreferred = HardSoftScore.ofSoft(1);

    /** 教师避开时间：尽量避开教师不喜欢的时间 */
    @ConstraintWeight("教师避开时间")
    private HardSoftScore teacherAvoid = HardSoftScore.ofSoft(1);

    /** 教室容量匹配：教室容量与学生数匹配，避免大教室小班 */
    @ConstraintWeight("教室容量匹配")
    private HardSoftScore classroomFit = HardSoftScore.ofSoft(1);

    /** 大课优先：人数多、周学时多的课程优先排上午 */
    @ConstraintWeight("大课优先上午")
    private HardSoftScore coursePriority = HardSoftScore.ofSoft(1);

    /** 体育课不连排：体育课后的节次不排同班级其他课 */
    @ConstraintWeight("体育课后不连排")
    private HardSoftScore physicalNotSeries = HardSoftScore.ofSoft(1);

    /** 教室类型匹配：课程所需教室类型与教室类型一致（硬约束） */
    @ConstraintWeight("教室类型匹配")
    private HardSoftScore roomTypeMatch = HardSoftScore.ofHard(1);

    /** 教室延续：同一教学班尽量沿用上期教室 */
    @ConstraintWeight("教室延续")
    private HardSoftScore roomContinuity = HardSoftScore.ofSoft(1);
}

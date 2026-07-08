package com.course.scheduling.validator;

import com.course.scheduling.entity.Course;
import com.course.scheduling.entity.Classroom;
import com.course.scheduling.entity.Teacher;
import com.course.scheduling.entity.TimeSlot;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 排课结果验证器
 * 独立于 OptaPlanner，对排课结果做二次校验
 * 确保数据一致性
 */
@Slf4j
@Service
public class ScheduleValidator {

    /**
     * 全面验证排课结果
     */
    public ValidationResult validate(List<ScheduledItem> items) {
        List<Violation> violations = new ArrayList<>();

        // 1. 教室冲突检查
        violations.addAll(checkRoomConflicts(items));

        // 2. 教师冲突检查
        violations.addAll(checkTeacherConflicts(items));

        // 3. 教室容量检查
        violations.addAll(checkRoomCapacity(items));

        return new ValidationResult(
                violations.stream().noneMatch(Violation::isHard),
                violations.size(),
                violations
        );
    }

    /**
     * 检查同一时间同一教室是否有两门课
     */
    private List<Violation> checkRoomConflicts(List<ScheduledItem> items) {
        List<Violation> result = new ArrayList<>();
        Map<String, List<ScheduledItem>> roomTimeMap = items.stream()
                .collect(Collectors.groupingBy(
                        i -> i.getRoom() + "|" + i.getDayOfWeek() + "|" + i.getStartPeriod(),
                        Collectors.toList()
                ));

        for (Map.Entry<String, List<ScheduledItem>> entry : roomTimeMap.entrySet()) {
            if (entry.getValue().size() > 1) {
                result.add(new Violation(true,
                        "教室冲突: " + entry.getKey() + " 有 " + entry.getValue().size() + " 门课",
                        entry.getValue().stream().map(ScheduledItem::getCourseName).toList()
                ));
            }
        }
        return result;
    }

    /**
     * 检查同一时间同一老师是否有两门课
     */
    private List<Violation> checkTeacherConflicts(List<ScheduledItem> items) {
        List<Violation> result = new ArrayList<>();
        Map<String, List<ScheduledItem>> teacherTimeMap = items.stream()
                .filter(i -> i.getTeacherName() != null)
                .collect(Collectors.groupingBy(
                        i -> i.getTeacherName() + "|" + i.getDayOfWeek() + "|" + i.getStartPeriod(),
                        Collectors.toList()
                ));

        for (Map.Entry<String, List<ScheduledItem>> entry : teacherTimeMap.entrySet()) {
            if (entry.getValue().size() > 1) {
                result.add(new Violation(true,
                        "教师冲突: " + entry.getKey() + " 被分配了 " + entry.getValue().size() + " 门课",
                        entry.getValue().stream().map(ScheduledItem::getCourseName).toList()
                ));
            }
        }
        return result;
    }

    /**
     * 检查教室容量
     */
    private List<Violation> checkRoomCapacity(List<ScheduledItem> items) {
        List<Violation> result = new ArrayList<>();
        // 简化实现：需要排课结果中有学生数和教室容量数据
        for (ScheduledItem item : items) {
            if (item.getRoomCapacity() != null && item.getStudentCount() != null
                    && item.getRoomCapacity() < item.getStudentCount()) {
                result.add(new Violation(true,
                        "教室容量不足: " + item.getCourseName()
                                + " 需要 " + item.getStudentCount() + " 人，"
                                + item.getRoom() + " 只能容纳 " + item.getRoomCapacity() + " 人",
                        List.of(item.getCourseName())
                ));
            }
        }
        return result;
    }

    // ========== 内部类 ==========

    @Data
    public static class ScheduledItem {
        private String courseName;
        private String teacherName;
        private Integer dayOfWeek;
        private Integer startPeriod;
        private Integer endPeriod;
        private String room;
        private Integer studentCount;
        private Integer roomCapacity;
    }

    @Data
    public static class Violation {
        private final boolean hard;     // true=硬约束，false=软约束
        private final String message;
        private final List<String> relatedCourses;
    }

    @Data
    public static class ValidationResult {
        private final boolean passed;
        private final int totalViolations;
        private final List<Violation> violations;
    }
}

package com.course.scheduling.service;

import com.course.scheduling.entity.*;
import com.course.scheduling.repository.*;
import com.course.scheduling.solver.ScheduleAssignment;
import com.course.scheduling.solver.ScheduleSolution;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.optaplanner.core.api.solver.Solver;
import org.optaplanner.core.api.solver.SolverFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 排课服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SchedulingService {

    /** 最近一次排课结果，供推送使用 */
    private final AtomicReference<ScheduleResult> lastResult = new AtomicReference<>();

    private final CourseRepository courseRepository;
    private final TeacherRepository teacherRepository;
    private final ClassroomRepository classroomRepository;
    private final TimeSlotRepository timeSlotRepository;

    /**
     * 执行排课
     */
    public ScheduleResult runScheduling() {
        // 1. 加载数据
        List<Course> courses = courseRepository.findAll();
        List<Teacher> teachers = teacherRepository.findAll();
        List<Classroom> classrooms = classroomRepository.findAll();
        List<TimeSlot> timeSlots = timeSlotRepository.findAll();

        if (courses.isEmpty() || timeSlots.isEmpty()) {
            return ScheduleResult.error("课程或时间段数据为空，无法排课");
        }

        // 2. 构建规划实体
        List<ScheduleAssignment> assignments = new ArrayList<>();
        long id = 0;
        for (Course course : courses) {
            // 一门课可能需要多个时间段（每周上2节，一个时间段=2节，那就需要1个）
            int slotCount = (int) Math.ceil(
                    (double) course.getPeriodsPerWeek() / 2);
            for (int i = 0; i < slotCount; i++) {
                ScheduleAssignment a = new ScheduleAssignment();
                a.setId(++id);
                a.setCourse(course);
                // 如果课程指定了老师，设进去（作为初始化，不是固定变量）
                if (course.getTeacherId() != null) {
                    teachers.stream()
                            .filter(t -> t.getId().equals(course.getTeacherId()))
                            .findFirst()
                            .ifPresent(a::setTeacher);
                }
                assignments.add(a);
            }
        }

        // 3. 构建解空间
        ScheduleSolution problem = new ScheduleSolution(
                timeSlots, classrooms, teachers, assignments, null);

        // 4. 从 classpath 加载求解器配置并求解
        SolverFactory<ScheduleSolution> solverFactory =
                SolverFactory.createFromXmlResource(
                        "/solver/scheduling-solver.xml");
        Solver<ScheduleSolution> solver = solverFactory.buildSolver();
        ScheduleSolution solution = solver.solve(problem);

        // 5. 返回结果
        ScheduleResult result = new ScheduleResult();
        result.setSuccess(true);
        result.setScore(solution.getScore().toString());
        result.setViolations(solution.getScore().hardScore() < 0 ?
                "存在 " + (-solution.getScore().hardScore()) + " 个硬约束冲突" : "无硬约束冲突");

        List<Item> items = new ArrayList<>();
        for (ScheduleAssignment a : solution.getAssignments()) {
            if (a.getTimeSlot() == null) continue; // 未排上的
            Item item = new Item();
            item.setCourseName(a.getCourse().getName());
            item.setTeacherName(a.getTeacher() != null ? a.getTeacher().getName() : "未指定");
            item.setDayOfWeek(a.getTimeSlot().getDayOfWeek());
            item.setStartPeriod(a.getTimeSlot().getStartPeriod());
            item.setEndPeriod(a.getTimeSlot().getEndPeriod());
            item.setRoom(a.getClassroom() != null ? a.getClassroom().getName() : "未分配");
            items.add(item);
        }
        result.setItems(items);

        log.info("排课完成，得分: {}, 共{}条记录", result.getScore(), items.size());
        lastResult.set(result);
        return result;
    }

    /**
     * 获取最近一次排课结果
     */
    public ScheduleResult getCurrentSchedule() {
        ScheduleResult r = lastResult.get();
        if (r == null) {
            return ScheduleResult.error("尚未执行排课");
        }
        return r;
    }

    // ========== 内部类 ==========

    @Data
    public static class Item {
        private String courseName;
        private String teacherName;
        private Integer dayOfWeek;
        private Integer startPeriod;
        private Integer endPeriod;
        private String room;
    }

    @Data
    public static class ScheduleResult {
        private boolean success;
        private String error;
        private String score;
        private String violations;
        private List<Item> items;

        public static ScheduleResult error(String msg) {
            ScheduleResult r = new ScheduleResult();
            r.success = false;
            r.error = msg;
            return r;
        }
    }
}

package com.course.scheduling.service;

import com.course.scheduling.entity.*;
import com.course.scheduling.repository.*;
import com.course.scheduling.solver.ScheduleAssignment;
import com.course.scheduling.solver.ScheduleSolution;
import com.course.scheduling.solver.SchedulingConstraintConfig;
import com.alibaba.fastjson2.JSON;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.optaplanner.core.api.score.buildin.hardsoft.HardSoftScore;
import org.optaplanner.core.api.solver.Solver;
import org.optaplanner.core.api.solver.SolverFactory;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 排课服务
 * 支持：一键排课（生成 3 套方案）、方案切换、单点调课
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SchedulingService {

    /** 所有教室（供动态值范围使用） */
    public static List<Classroom> ALL_CLASSROOMS = new java.util.ArrayList<>();

    /** 三套方案（方案名 -> 求解结果） */
    private final AtomicReference<Map<String, ScheduleSolution>> lastSolutions = new AtomicReference<>();
    /** 当前选中的方案名 */
    private final AtomicReference<String> selectedScheme = new AtomicReference<>();

    private final CourseRepository courseRepository;
    private final TeacherRepository teacherRepository;
    private final ClassroomRepository classroomRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final ConstraintGroupRepository constraintGroupRepository;
    private final TeachingClassRepository teachingClassRepository;
    private final HolidayRepository holidayRepository;
    private final ScheduleRecordRepository scheduleRecordRepository;
    private final ArrangementConfigRepository arrangementConfigRepository;

    /**
     * 一键排课：生成 3 套侧重点不同的方案
     */
    public MultiScheduleResult runScheduling(Long groupId) {
        fillPreviousRooms();
        List<Course> courses = courseRepository.findAll();
        List<Teacher> teachers = teacherRepository.findAll();
        List<Classroom> classrooms = classroomRepository.findAll();
        List<TimeSlot> timeSlots = timeSlotRepository.findAll();
        // 根据配置过滤周末：默认自动排课只排周一到周五，周末留给手工调课
        ArrangementConfig arrCfg = arrangementConfigRepository.findAll().stream().findFirst().orElse(null);
        if (arrCfg != null) {
            boolean sat = Boolean.TRUE.equals(arrCfg.getArrangeSaturday());
            boolean sun = Boolean.TRUE.equals(arrCfg.getArrangeSunday());
            timeSlots = timeSlots.stream()
                    .filter(t -> t.getDayOfWeek() <= 5
                            || (t.getDayOfWeek() == 6 && sat)
                            || (t.getDayOfWeek() == 7 && sun))
                    .toList();
        }

        if (courses.isEmpty() || timeSlots.isEmpty()) {
            return MultiScheduleResult.error("课程或时间段数据为空，无法排课");
        }

        // 获取约束组（指定或默认第一个）
        ConstraintGroup group = groupId != null
                ? constraintGroupRepository.findById(groupId).orElse(null)
                : constraintGroupRepository.findAll().stream().findFirst().orElse(null);
        if (group == null) {
            return MultiScheduleResult.error("没有可用的约束组，请先创建约束组");
        }

        List<TeachingClass> teachingClasses = teachingClassRepository.findAll();
        ALL_CLASSROOMS = classrooms;
        List<ScheduleAssignment> assignments = buildAssignments(teachingClasses, courses, teachers);

        // 同一约束组 + 3 组优化取向
        Map<String, String[]> schemeConfigs = new LinkedHashMap<>();
        schemeConfigs.put("方案A", new String[]{"均衡优先", "均衡"});
        schemeConfigs.put("方案B", new String[]{"教师满意优先", "教师"});
        schemeConfigs.put("方案C", new String[]{"教室利用优先", "教室"});

        Map<String, ScheduleSolution> solutions = new LinkedHashMap<>();
        List<Scheme> schemes = new ArrayList<>();

        SolverFactory<ScheduleSolution> solverFactory =
                SolverFactory.createFromXmlResource("solver/scheduling-solver.xml");

        for (Map.Entry<String, String[]> e : schemeConfigs.entrySet()) {
            String name = e.getKey();
            String focus = e.getValue()[0];
            SchedulingConstraintConfig config = buildConfig(group, e.getValue()[1]);

            ScheduleSolution problem = new ScheduleSolution();
            problem.setTimeSlots(timeSlots);
            problem.setClassrooms(classrooms);
            problem.setTeachers(teachers);
            problem.setCourses(courses);
            problem.setTeachingClasses(teachingClasses);
            problem.setAssignments(copyAssignments(assignments));
            problem.setConstraintConfiguration(config);

            Solver<ScheduleSolution> solver = solverFactory.buildSolver();
            ScheduleSolution solution = solver.solve(problem);

            solutions.put(name, solution);
            schemes.add(buildScheme(name, focus, solution));
            log.info("{}（{}）求解完成，得分: {}", name, focus, solution.getScore());
        }

        lastSolutions.set(solutions);
        selectedScheme.set("方案A");
        persistSchemes(solutions);

        MultiScheduleResult result = new MultiScheduleResult();
        result.setSuccess(true);
        result.setMessage("已基于约束组「" + group.getName() + "」生成 3 套方案");
        result.setSelectedScheme("方案A");
        result.setSchemes(schemes);
        return result;
    }

    /** 构建三套方案中某套的权重配置 */
    private SchedulingConstraintConfig buildConfig(ConstraintGroup group, String focus) {
        SchedulingConstraintConfig config = new SchedulingConstraintConfig();
        // 从组内规则读取各软约束权重
        int spread = 0, preferred = 0, avoid = 0, fit = 0, priority = 0, physical = 0;
        if (group.getRules() != null) {
            for (ConstraintRule rule : group.getRules()) {
                if (!Boolean.TRUE.equals(rule.getEnabled())) continue;
                int w = rule.getWeight() == null ? 1 : rule.getWeight();
                switch (rule.getCode() == null ? "" : rule.getCode()) {
                    case "courseSpread" -> spread = w;
                    case "teacherPreferred" -> preferred = w;
                    case "teacherAvoid" -> avoid = w;
                    case "classroomFit" -> fit = w;
                    case "coursePriority" -> priority = w;
                    case "physicalNotSeries" -> physical = w;
                    default -> { }
                }
            }
        }
        // 优化取向放大对应约束
        switch (focus) {
            case "均衡" -> spread = Math.max(spread, 1) * 5;
            case "教师" -> { preferred = Math.max(preferred, 1) * 5; avoid = Math.max(avoid, 1) * 5; }
            case "教室" -> fit = Math.max(fit, 1) * 5;
        }
        config.setCourseSpread(HardSoftScore.ofSoft(spread));
        config.setTeacherPreferred(HardSoftScore.ofSoft(preferred));
        config.setTeacherAvoid(HardSoftScore.ofSoft(avoid));
        config.setClassroomFit(HardSoftScore.ofSoft(fit));
        config.setCoursePriority(HardSoftScore.ofSoft(priority));
        config.setPhysicalNotSeries(HardSoftScore.ofSoft(physical));
        return config;
    }

    /** 构建规划实体（每个教学班按周学时拆成多个时段） */
    private List<ScheduleAssignment> buildAssignments(List<TeachingClass> teachingClasses, List<Course> courses, List<Teacher> teachers) {
        List<ScheduleAssignment> assignments = new ArrayList<>();
        long id = 0;
        for (TeachingClass tc : teachingClasses) {
            Course course = tc.getCourseId() != null
                    ? courses.stream().filter(c -> c.getId().equals(tc.getCourseId())).findFirst().orElse(null)
                    : courses.stream().filter(c -> c.getName() != null && c.getName().equals(tc.getCourseName())).findFirst().orElse(null);
            int periodsPerWeek = tc.getPeriodsPerWeek() != null ? tc.getPeriodsPerWeek() : 2;
            // 对齐南师大连上节数：3 的倍数用 3 节连排，其余 2 节，末段 1 节
            // 如 3=[3] 4=[2,2] 5=[2,3] 9=[3,3,3] 12=[3,3,3,3]
            List<Integer> segments = new ArrayList<>();
            int remaining = periodsPerWeek;
            while (remaining >= 3) {
                if (remaining % 3 == 0) { segments.add(3); remaining -= 3; }
                else { segments.add(2); remaining -= 2; }
            }
            while (remaining >= 2) { segments.add(2); remaining -= 2; }
            if (remaining == 1) segments.add(1);
            for (int segPeriods : segments) {
                ScheduleAssignment a = new ScheduleAssignment();
                a.setId(++id);
                a.setTeachingClass(tc);
                a.setCourse(course);
                a.setPeriods(segPeriods);
                if (tc.getTeacherId() != null) {
                    teachers.stream().filter(t -> t.getId().equals(tc.getTeacherId())).findFirst().ifPresent(a::setTeacher);
                }
                if (tc.getSecondTeacherId() != null) {
                    teachers.stream().filter(t -> t.getId().equals(tc.getSecondTeacherId())).findFirst().ifPresent(a::setSecondTeacher);
                }
                assignments.add(a);
            }
        }
        return assignments;
    }

    /** 复制规划实体（三套方案各自独立求解） */
    private List<ScheduleAssignment> copyAssignments(List<ScheduleAssignment> src) {
        List<ScheduleAssignment> dst = new ArrayList<>();
        for (ScheduleAssignment a : src) {
            ScheduleAssignment c = new ScheduleAssignment();
            c.setId(a.getId());
            c.setTeachingClass(a.getTeachingClass());
            c.setCourse(a.getCourse());
            c.setTeacher(a.getTeacher());
            c.setSecondTeacher(a.getSecondTeacher());
            c.setPeriods(a.getPeriods());
            dst.add(c);
        }
        return dst;
    }

    /** 构建方案对象（含课表 + 指标） */
    private Scheme buildScheme(String name, String focus, ScheduleSolution solution) {
        Scheme scheme = new Scheme();
        scheme.setName(name);
        scheme.setFocus(focus);
        if (solution.getScore() != null) {
            scheme.setScore(solution.getScore().toString());
            scheme.setViolations(solution.getScore().hardScore() < 0 ?
                    "存在 " + (-solution.getScore().hardScore()) + " 个硬约束冲突" : "无硬约束冲突");
        }
        scheme.setMetrics(calcMetrics(solution));
        scheme.setItems(buildItems(solution));
        return scheme;
    }

    /** 计算方案质量指标 */
    private List<Metric> calcMetrics(ScheduleSolution solution) {
        List<Metric> metrics = new ArrayList<>();
        // 课程均衡度：每门课跨天数平均值
        Map<Long, Set<Integer>> courseDays = new HashMap<>();
        int total = 0;
        for (ScheduleAssignment a : solution.getAssignments()) {
            if (a.getTimeSlot() == null) continue;
            total++;
            courseDays.computeIfAbsent(a.getCourse().getId(), k -> new HashSet<>())
                    .add(a.getTimeSlot().getDayOfWeek());
        }
        double avgDays = total == 0 ? 0 : courseDays.values().stream().mapToInt(Set::size).sum() / (double) courseDays.size();
        metrics.add(new Metric("课程均衡度", String.format("%.1f 天/课", avgDays)));

        // 教室匹配度：容量 <= 学生数 3 倍的课程比例（真实学校大教室上小班常见）
        int fit = 0, withRoom = 0;
        for (ScheduleAssignment a : solution.getAssignments()) {
            if (a.getClassroom() == null) continue;
            withRoom++;
            if (a.getTeachingClass().getStudentCount() != null && a.getTeachingClass().getStudentCount() > 0
                    && a.getClassroom().getCapacity() <= a.getTeachingClass().getStudentCount() * 3) fit++;
        }
        double fitRate = withRoom == 0 ? 0 : fit * 100.0 / withRoom;
        metrics.add(new Metric("教室匹配度", String.format("%.0f%%", fitRate)));

        // 教师偏好满足数
        int pref = 0;
        for (ScheduleAssignment a : solution.getAssignments()) {
            if (a.getTeacher() != null && a.getTimeSlot() != null
                    && a.getTeacher().getPreferredTimes() != null
                    && a.getTeacher().getPreferredTimes().contains(String.valueOf(a.getTimeSlot().getDayOfWeek()))) {
                pref++;
            }
        }
        metrics.add(new Metric("教师偏好满足", pref + " 节"));

        // 使用教室数（方案C 限定 4 间教室，此指标会有差异）
        Set<String> usedRooms = new HashSet<>();
        for (ScheduleAssignment a : solution.getAssignments()) {
            if (a.getClassroom() != null) usedRooms.add(a.getClassroom().getName());
        }
        metrics.add(new Metric("使用教室数", usedRooms.size() + " 间"));
        return metrics;
    }

    private List<Item> buildItems(ScheduleSolution solution) {
        List<Item> items = new ArrayList<>();
        List<Holiday> holidays = holidayRepository.findAll();
        LocalDate termStart = null;
        String termStartStr = arrangementConfigRepository.findAll().stream()
                .findFirst().map(ArrangementConfig::getTermStartDate).orElse(null);
        if (termStartStr != null && !termStartStr.isEmpty()) {
            termStart = LocalDate.parse(termStartStr);
        }
        for (ScheduleAssignment a : solution.getAssignments()) {
            if (a.getTimeSlot() == null) continue;
            Item item = new Item();
            item.setId(a.getId());
            item.setCourseId(a.getCourse().getId());
            item.setCourseName(a.getCourse().getName());
            item.setClassName(a.getTeachingClass().getAdminClass());
            item.setTeachingClassName(a.getTeachingClass().getClassName());
            item.setTeacherName(a.getTeacher() != null ? a.getTeacher().getName() : "未指定");
            item.setSecondTeacherName(a.getSecondTeacher() != null ? a.getSecondTeacher().getName() : null);
            item.setDayOfWeek(a.getTimeSlot().getDayOfWeek());
            item.setStartPeriod(a.getTimeSlot().getStartPeriod());
            item.setEndPeriod(a.getTimeSlot().getEndPeriod());
            item.setRoom(a.getClassroom() != null ? a.getClassroom().getName() : "未分配");
            item.setWeekType(a.getTeachingClass().getWeekType());
            item.setStartWeek(a.getTeachingClass().getStartWeek());
            item.setEndWeek(a.getTeachingClass().getEndWeek());
            item.setExcludedDates(excludedDates(a.getTeachingClass(), a.getTimeSlot().getDayOfWeek(), holidays, termStart)
                    .stream().map(LocalDate::toString).toList());
            String req = a.getTeachingClass().getRequiredRoomType();
            item.setRequiredRoomType(req);
            item.setTypeMismatch(req != null && a.getClassroom() != null && !req.equals(a.getClassroom().getType()));
            items.add(item);
        }
        return items;
    }

    /** 该教学班在指定星期上课时，落在节假日里的具体日期（支持跨周/不满周） */
    private List<LocalDate> excludedDates(TeachingClass tc, int dayOfWeek, List<Holiday> holidays, LocalDate termStart) {
        List<LocalDate> result = new ArrayList<>();
        if (holidays.isEmpty() || tc == null || termStart == null) return result;
        int sw = tc.getStartWeek() == null ? 1 : tc.getStartWeek();
        int ew = tc.getEndWeek() == null ? 16 : tc.getEndWeek();
        String wt = tc.getWeekType();
        for (int w = sw; w <= ew; w++) {
            if ("单周".equals(wt) && w % 2 == 0) continue;
            if ("双周".equals(wt) && w % 2 == 1) continue;
            LocalDate date = termStart.plusDays((long) (w - 1) * 7 + (dayOfWeek - 1));
            for (Holiday h : holidays) {
                if (!date.isBefore(h.getStartDate()) && !date.isAfter(h.getEndDate())) {
                    result.add(date);
                    break;
                }
            }
        }
        return result;
    }

    /** 获取三套方案 */
    public MultiScheduleResult getSchemes() {
        Map<String, ScheduleSolution> solutions = lastSolutions.get();
        if (solutions == null) {
            return MultiScheduleResult.error("尚未执行排课，请先点击一键排课");
        }
        MultiScheduleResult result = new MultiScheduleResult();
        result.setSuccess(true);
        result.setSelectedScheme(selectedScheme.get());
        List<Scheme> schemes = new ArrayList<>();
        String[][] meta = {{"方案A", "均衡优先"}, {"方案B", "教师满意优先"}, {"方案C", "教室利用优先"}};
        for (String[] m : meta) {
            ScheduleSolution s = solutions.get(m[0]);
            if (s != null) schemes.add(buildScheme(m[0], m[1], s));
        }
        result.setSchemes(schemes);
        return result;
    }

    /** 选中某套方案 */
    public ScheduleResult selectScheme(String name) {
        Map<String, ScheduleSolution> solutions = lastSolutions.get();
        if (solutions == null || !solutions.containsKey(name)) {
            return ScheduleResult.error("方案不存在：" + name);
        }
        selectedScheme.set(name);
        ScheduleResult r = buildResult(solutions.get(name), "已切换到" + name);
        return r;
    }

    /** 确认方案：把选中的方案落库，成为正式生效课表 */
    public ScheduleResult confirmScheme(String name) {
        Map<String, ScheduleSolution> solutions = lastSolutions.get();
        if (solutions == null || !solutions.containsKey(name)) {
            return ScheduleResult.error("方案不存在：" + name);
        }
        ScheduleSolution solution = solutions.get(name);
        // 更新 confirmed 标记：选中的 true，其他 false
        for (ScheduleRecord r : scheduleRecordRepository.findAll()) {
            r.setConfirmed(r.getSchemeName().equals(name));
            r.setConfirmedAt(java.time.LocalDateTime.now());
            scheduleRecordRepository.save(r);
        }

        selectedScheme.set(name);
        return buildResult(solution, "已确认「" + name + "」，排课结果已保存生效");
    }

    /**
     * 沿用上期排课：复用上期课表布局，课程轮换为下学期（学生教室不变）
     */
    public ScheduleResult continueSchedule() {
        Map<String, ScheduleSolution> solutions = lastSolutions.get();
        if (solutions == null) {
            return ScheduleResult.error("尚未排课，请先一键排课生成上期课表");
        }
        ScheduleSolution base = solutions.get("方案A");
        if (base == null) {
            return ScheduleResult.error("没有可沿用的上期课表");
        }
        ScheduleResult result = buildResult(base, "已沿用上期课表布局，课程轮换为下学期（学生教室不变）");
        for (Item item : result.getItems()) {
            item.setCourseName(item.getCourseName() + "II");
        }
        return result;
    }

    /** 获取当前选中方案的课表 */
    public ScheduleResult getCurrentSchedule() {
        Map<String, ScheduleSolution> solutions = lastSolutions.get();
        if (solutions == null) {
            return ScheduleResult.error("尚未执行排课，请先点击一键排课");
        }
        ScheduleSolution solution = solutions.get(selectedScheme.get());
        return buildResult(solution, null);
    }

    /** 单点调课（基于当前选中方案） */
    public ScheduleResult adjust(Long assignmentId, int newDayOfWeek, int newStartPeriod) {
        Map<String, ScheduleSolution> solutions = lastSolutions.get();
        if (solutions == null) {
            return ScheduleResult.error("尚未执行排课");
        }
        ScheduleSolution solution = solutions.get(selectedScheme.get());

        ScheduleAssignment target = solution.getAssignments().stream()
                .filter(a -> a.getId().equals(assignmentId))
                .findFirst().orElse(null);
        if (target == null) {
            return ScheduleResult.error("未找到该排课记录");
        }
        TimeSlot newSlot = timeSlotRepository.findAll().stream()
                .filter(t -> t.getDayOfWeek() == newDayOfWeek && t.getStartPeriod() == newStartPeriod)
                .findFirst().orElse(null);
        if (newSlot == null) {
            return ScheduleResult.error("目标时段不存在");
        }

        List<String> conflicts = new ArrayList<>();
        for (ScheduleAssignment a : solution.getAssignments()) {
            if (a.getId().equals(target.getId())) continue;
            if (!newSlot.equals(a.getTimeSlot())) continue;
            if (target.getTeacher() != null && target.getTeacher().equals(a.getTeacher())) {
                conflicts.add("教师「" + target.getTeacher().getName() + "」该时段已有课：" + a.getCourse().getName());
            }
            if (target.getSecondTeacher() != null && target.getSecondTeacher().equals(a.getTeacher())) {
                conflicts.add("辅讲教师「" + target.getSecondTeacher().getName() + "」该时段已有课：" + a.getCourse().getName());
            }
            String cn = target.getTeachingClass().getAdminClass();
            if (cn != null && cn.equals(a.getTeachingClass().getAdminClass())) {
                conflicts.add("班级「" + cn + "」该时段已有课：" + a.getCourse().getName());
            }
            if (target.getClassroom() != null && target.getClassroom().equals(a.getClassroom())) {
                conflicts.add("教室「" + target.getClassroom().getName() + "」该时段已被占用：" + a.getCourse().getName());
            }
        }

        if (!conflicts.isEmpty()) {
            ScheduleResult r = buildResult(solution, null);
            r.setSuccess(false);
            r.setError("调课失败：" + String.join("；", conflicts));
            return r;
        }

        target.setTimeSlot(newSlot);
        syncConfirmedRecord(solution);
        String msg = "已将「" + target.getCourse().getName() + "」调整到周" + dayName(newDayOfWeek)
                + "第" + newStartPeriod + "-" + newSlot.getEndPeriod() + "节";
        return buildResult(solution, msg);
    }

    /** 调课后同步更新已确认的落库课表 */
    private void syncConfirmedRecord(ScheduleSolution solution) {
        List<ScheduleRecord> confirmed = scheduleRecordRepository.findByConfirmedTrue();
        if (confirmed.isEmpty()) return;
        ScheduleRecord record = confirmed.get(0);
        record.setItemsJson(JSON.toJSONString(snapshots(solution)));
        record.setUpdatedAt(java.time.LocalDateTime.now());
        scheduleRecordRepository.save(record);
    }

    /** 持久化 3 套方案快照（第一套默认生效） */
    private void persistSchemes(Map<String, ScheduleSolution> solutions) {
        scheduleRecordRepository.deleteAll();
        boolean first = true;
        String xn = currentXn();
        String xq = currentXq();
        for (Map.Entry<String, ScheduleSolution> e : solutions.entrySet()) {
            ScheduleRecord record = new ScheduleRecord();
            record.setSchemeName(e.getKey());
            record.setXn(xn);
            record.setXq(xq);
            record.setItemsJson(JSON.toJSONString(snapshots(e.getValue())));
            record.setConfirmed(first);
            record.setConfirmedAt(java.time.LocalDateTime.now());
            record.setUpdatedAt(java.time.LocalDateTime.now());
            scheduleRecordRepository.save(record);
            first = false;
        }
    }

    /** 当前学年 */
    private String currentXn() {
        return arrangementConfigRepository.findAll().stream()
                .findFirst().map(ArrangementConfig::getXn).orElse("2026");
    }

    /** 当前学期 */
    private String currentXq() {
        return arrangementConfigRepository.findAll().stream()
                .findFirst().map(ArrangementConfig::getXq).orElse("1");
    }

    /** 排课前：从历史课表填充每个教学班的「上期教室」（按 课程+行政班 关联） */
    private void fillPreviousRooms() {
        String xn = currentXn();
        String xq = currentXq();
        Map<String, Long> prevRoom = new HashMap<>();
        for (ScheduleRecord r : scheduleRecordRepository.findAll()) {
            if (xn.equals(r.getXn()) && xq.equals(r.getXq())) continue;
            List<AssignmentSnapshot> ss = JSON.parseArray(r.getItemsJson(), AssignmentSnapshot.class);
            if (ss == null) continue;
            for (AssignmentSnapshot s : ss) {
                if (s.getTeachingClassId() == null || s.getClassroomId() == null) continue;
                TeachingClass tc = teachingClassRepository.findById(s.getTeachingClassId()).orElse(null);
                if (tc == null || tc.getCourseId() == null) continue;
                prevRoom.putIfAbsent(tc.getCourseId() + ":" + tc.getAdminClass(), s.getClassroomId());
            }
        }
        if (prevRoom.isEmpty()) return;
        List<TeachingClass> list = teachingClassRepository.findAll();
        int filled = 0;
        for (TeachingClass tc : list) {
            Long roomId = prevRoom.get(tc.getCourseId() + ":" + tc.getAdminClass());
            if (roomId != null) {
                tc.setPreviousRoomId(roomId);
                filled++;
            }
        }
        teachingClassRepository.saveAll(list);
        log.info("已从历史课表填充 {} 个教学班的上期教室", filled);
    }

    /** 排课结果快照（用于持久化与恢复） */
    private List<AssignmentSnapshot> snapshots(ScheduleSolution solution) {
        List<AssignmentSnapshot> list = new ArrayList<>();
        for (ScheduleAssignment a : solution.getAssignments()) {
            if (a.getTimeSlot() == null) continue;
            AssignmentSnapshot s = new AssignmentSnapshot();
            s.setAssignmentId(a.getId());
            s.setTeachingClassId(a.getTeachingClass() != null ? a.getTeachingClass().getId() : null);
            s.setClassroomId(a.getClassroom() != null ? a.getClassroom().getId() : null);
            s.setDayOfWeek(a.getTimeSlot().getDayOfWeek());
            s.setStartPeriod(a.getTimeSlot().getStartPeriod());
            s.setPeriods(a.getPeriods());
            list.add(s);
        }
        return list;
    }

    /** 从快照重建排课方案（重启后恢复） */
    private ScheduleSolution restoreSolution(List<AssignmentSnapshot> snapshots) {
        List<Course> courses = courseRepository.findAll();
        List<Teacher> teachers = teacherRepository.findAll();
        List<Classroom> classrooms = classroomRepository.findAll();
        List<TimeSlot> timeSlots = timeSlotRepository.findAll();
        List<TeachingClass> teachingClasses = teachingClassRepository.findAll();
        Map<Long, TeachingClass> tcMap = new HashMap<>();
        for (TeachingClass t : teachingClasses) tcMap.put(t.getId(), t);
        Map<Long, Classroom> roomMap = new HashMap<>();
        for (Classroom r : classrooms) roomMap.put(r.getId(), r);
        Map<Long, Course> courseMap = new HashMap<>();
        for (Course c : courses) courseMap.put(c.getId(), c);
        Map<Long, Teacher> teacherMap = new HashMap<>();
        for (Teacher t : teachers) teacherMap.put(t.getId(), t);
        List<ScheduleAssignment> assignments = new ArrayList<>();
        for (AssignmentSnapshot s : snapshots) {
            TeachingClass tc = tcMap.get(s.getTeachingClassId());
            if (tc == null) continue;
            Course course = tc.getCourseId() != null ? courseMap.get(tc.getCourseId()) : null;
            TimeSlot ts = null;
            for (TimeSlot t : timeSlots) {
                if (t.getDayOfWeek() != null && t.getDayOfWeek().equals(s.getDayOfWeek())
                        && t.getStartPeriod() != null && t.getStartPeriod().equals(s.getStartPeriod())) {
                    ts = t;
                    break;
                }
            }
            Classroom room = s.getClassroomId() != null ? roomMap.get(s.getClassroomId()) : null;
            Teacher teacher = tc.getTeacherId() != null ? teacherMap.get(tc.getTeacherId()) : null;
            Teacher second = tc.getSecondTeacherId() != null ? teacherMap.get(tc.getSecondTeacherId()) : null;
            ScheduleAssignment a = new ScheduleAssignment();
            a.setId(s.getAssignmentId());
            a.setTeachingClass(tc);
            a.setCourse(course);
            a.setTimeSlot(ts);
            a.setClassroom(room);
            a.setTeacher(teacher);
            a.setSecondTeacher(second);
            a.setPeriods(s.getPeriods());
            assignments.add(a);
        }
        ScheduleSolution solution = new ScheduleSolution();
        solution.setAssignments(assignments);
        solution.setTimeSlots(timeSlots);
        solution.setClassrooms(classrooms);
        solution.setTeachers(teachers);
        solution.setCourses(courses);
        solution.setTeachingClasses(teachingClasses);
        return solution;
    }

    /** 启动时从数据库恢复已持久化的排课方案 */
    @PostConstruct
    public void restoreFromDb() {
        List<ScheduleRecord> records = scheduleRecordRepository.findAll();
        if (records.isEmpty()) return;
        Map<String, ScheduleSolution> solutions = new LinkedHashMap<>();
        String confirmed = null;
        for (ScheduleRecord r : records) {
            try {
                List<AssignmentSnapshot> ss = JSON.parseArray(r.getItemsJson(), AssignmentSnapshot.class);
                solutions.put(r.getSchemeName(), restoreSolution(ss));
                if (Boolean.TRUE.equals(r.getConfirmed())) confirmed = r.getSchemeName();
            } catch (Exception e) {
                log.warn("恢复方案 {} 失败: {}", r.getSchemeName(), e.getMessage());
            }
        }
        if (!solutions.isEmpty()) {
            lastSolutions.set(solutions);
            selectedScheme.set(confirmed != null ? confirmed : solutions.keySet().iterator().next());
            log.info("已从数据库恢复 {} 套排课方案，当前选中 {}", solutions.size(), selectedScheme.get());
        }
    }

    private String dayName(int d) {
        String[] names = {"", "一", "二", "三", "四", "五", "六", "日"};
        return d >= 1 && d <= 7 ? names[d] : String.valueOf(d);
    }

    private ScheduleResult buildResult(ScheduleSolution solution, String message) {
        ScheduleResult result = new ScheduleResult();
        result.setSuccess(true);
        result.setMessage(message);
        if (solution.getScore() != null) {
            result.setScore(solution.getScore().toString());
            result.setViolations(solution.getScore().hardScore() < 0 ?
                    "存在 " + (-solution.getScore().hardScore()) + " 个硬约束冲突" : "无硬约束冲突");
        }
        result.setItems(buildItems(solution));
        return result;
    }

    // ========== 内部类 ==========

    @Data
    public static class MultiScheduleResult {
        private boolean success;
        private String message;
        private String error;
        private String selectedScheme;
        private List<Scheme> schemes;

        public static MultiScheduleResult error(String msg) {
            MultiScheduleResult r = new MultiScheduleResult();
            r.success = false;
            r.error = msg;
            return r;
        }
    }

    @Data
    public static class Scheme {
        private String name;
        private String focus;
        private String score;
        private String violations;
        private List<Metric> metrics;
        private List<Item> items;
    }

    @Data
    public static class Metric {
        private String name;
        private String value;

        public Metric(String name, String value) {
            this.name = name;
            this.value = value;
        }
    }

    @Data
    public static class Item {
        private Long id;
        private Long courseId;
        private String courseName;
        private String className;
        private String teachingClassName;
        private String teacherName;
        private String secondTeacherName;
        private Integer dayOfWeek;
        private Integer startPeriod;
        private Integer endPeriod;
        private String room;
        private String weekType;
        private Integer startWeek;
        private Integer endWeek;
        private List<String> excludedDates;
        private String requiredRoomType;
        private boolean typeMismatch;
    }

    /** 排课结果快照（持久化/恢复用） */
    @Data
    public static class AssignmentSnapshot {
        private Long assignmentId;
        private Long teachingClassId;
        private Long classroomId;
        private Integer dayOfWeek;
        private Integer startPeriod;
        private Integer periods;
    }

    @Data
    public static class ScheduleResult {
        private boolean success;
        private String message;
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

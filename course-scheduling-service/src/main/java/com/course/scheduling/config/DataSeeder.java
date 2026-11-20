package com.course.scheduling.config;

import com.course.scheduling.entity.*;
import com.course.scheduling.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 测试数据生成器
 * 启动时若数据库为空，则生成一套完整的排课测试数据入库（教师/课程/教室/时间段/学生/教学班）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final TeacherRepository teacherRepository;
    private final CourseRepository courseRepository;
    private final ClassroomRepository classroomRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final StudentRepository studentRepository;
    private final TeachingClassRepository teachingClassRepository;
    private final ConstraintGroupRepository constraintGroupRepository;
    private final ArrangementConfigRepository arrangementConfigRepository;
    private final ConstraintRuleRepository constraintRuleRepository;
    private final TemporaryActivityRepository temporaryActivityRepository;
    private final PracticeTaskRepository practiceTaskRepository;
    private final HolidayRepository holidayRepository;

    @Override
    public void run(String... args) {
        if (studentRepository.count() > 0) {
            log.info("数据库已有测试数据，跳过初始化");
            return;
        }
        log.info(">>> 清空旧数据并生成测试数据...");
        teachingClassRepository.deleteAll();
        studentRepository.deleteAll();
        courseRepository.deleteAll();
        teacherRepository.deleteAll();
        classroomRepository.deleteAll();
        timeSlotRepository.deleteAll();
        constraintGroupRepository.deleteAll();
        constraintRuleRepository.deleteAll();
        arrangementConfigRepository.deleteAll();
        temporaryActivityRepository.deleteAll();
        practiceTaskRepository.deleteAll();
        holidayRepository.deleteAll();
        List<Teacher> teachers = seedTeachers();
        seedClassrooms();
        seedTimeSlots();
        seedHolidays();
        List<Course> courses = seedCourses();
        seedStudents();
        seedTeachingClasses(courses, teachers);
        seedConstraintGroups();
        seedArrangementConfig();
        log.info(">>> 测试数据生成完成");
    }

    private List<Teacher> seedTeachers() {
        List<Teacher> list = new ArrayList<>();
        // 教师偏好/避开分散，避免都挤在同一天
        list.add(t("张建国", "计算机学院", 20, "[\"1\",\"2\"]", "[\"5\"]"));
        list.add(t("李婉秋", "计算机学院", 18, "[\"3\",\"4\"]", "[\"1\"]"));
        list.add(t("王明远", "软件学院", 22, "[\"2\",\"4\"]", "[\"5\"]"));
        list.add(t("吴佳宁", "软件学院", 16, "[\"1\",\"4\"]", "[\"3\"]"));
        list.add(t("陈志强", "电子信息学院", 20, "[\"2\",\"5\"]", "[\"3\"]"));
        list.add(t("周志宏", "电子信息学院", 18, "[\"4\",\"5\"]", "[\"2\"]"));
        list.add(t("赵丽华", "数学学院", 20, "[\"1\",\"3\"]", "[\"4\"]"));
        list.add(t("刘芳菲", "外国语学院", 14, "[\"3\",\"5\"]", "[\"1\"]"));
        return teacherRepository.saveAll(list);
    }

    private Teacher t(String name, String dept, int maxHours, String preferred, String avoid) {
        Teacher t = new Teacher();
        t.setName(name);
        t.setDepartment(dept);
        t.setMaxHoursPerWeek(maxHours);
        t.setPreferredTimes(preferred);
        t.setAvoidTimes(avoid);
        return t;
    }

    private void seedClassrooms() {
        List<Classroom> list = new ArrayList<>();
        // 普通/多媒体/阶梯教室（不限类型）
        list.add(c("A101", "主教学楼", 60, "多媒体教室", "[\"投影\",\"音响\",\"多媒体\"]"));
        list.add(c("A102", "主教学楼", 60, "普通教室", "[\"投影\",\"音响\"]"));
        list.add(c("A103", "主教学楼", 50, "普通教室", "[\"投影\"]"));
        list.add(c("A201", "主教学楼", 80, "阶梯教室", "[\"投影\",\"音响\",\"多媒体\"]"));
        list.add(c("B102", "第二教学楼", 50, "普通教室", "[\"投影\"]"));
        list.add(c("B103", "第二教学楼", 45, "普通教室", "[\"投影\",\"音响\"]"));
        // 机房
        list.add(c("C301", "实验楼", 40, "机房", "[\"投影\",\"电脑\",\"多媒体\"]"));
        list.add(c("C302", "实验楼", 35, "机房", "[\"投影\",\"电脑\"]"));
        list.add(c("C303", "实验楼", 45, "机房", "[\"投影\",\"电脑\",\"多媒体\"]"));
        list.add(c("C304", "实验楼", 40, "机房", "[\"投影\",\"电脑\"]"));
        // 实验室
        list.add(c("E201", "实验楼", 40, "实验室", "[\"投影\",\"实验台\"]"));
        list.add(c("E202", "实验楼", 40, "实验室", "[\"投影\",\"实验台\",\"多媒体\"]"));
        // 活动室
        list.add(c("D101", "综合楼", 45, "活动室", "[\"投影\",\"音响\"]"));
        list.add(c("D102", "综合楼", 50, "活动室", "[\"投影\",\"音响\",\"多媒体\"]"));
        classroomRepository.saveAll(list);
    }

    private Classroom c(String name, String building, int capacity, String type, String equipment) {
        Classroom c = new Classroom();
        c.setName(name);
        c.setBuilding(building);
        c.setCapacity(capacity);
        c.setType(type);
        c.setEquipment(equipment);
        return c;
    }

    private void seedTimeSlots() {
        List<TimeSlot> list = new ArrayList<>();
        String[] days = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};
        for (int i = 0; i < days.length; i++) {
            int day = i + 1;
            list.add(ts(day, 1, 2));
            list.add(ts(day, 3, 4));
            list.add(ts(day, 5, 6));
            list.add(ts(day, 7, 8));
        }
        timeSlotRepository.saveAll(list);
    }

    private TimeSlot ts(int day, int start, int end) {
        TimeSlot t = new TimeSlot();
        t.setDayOfWeek(day);
        t.setStartPeriod(start);
        t.setEndPeriod(end);
        t.setPeriodCount(2);
        return t;
    }

    /** 课程数据：名称、学分、周学时、行政班（周学时/行政班属于教学班，见 seedTeachingClasses） */
    private static final String[][] COURSE_DATA = {
            // 课程名、学分、周学时、行政班
            {"计算机组成原理", "4", "4", "计科2101班"},
            {"数据结构与算法", "3", "3", "计科2101班"},
            {"操作系统", "3", "3", "计科2101班"},
            {"计算机网络", "3", "3", "计科2101班"},
            {"数据库原理", "3", "3", "计科2101班"},
            {"编译原理", "3", "3", "计科2101班"},
            {"软件工程导论", "2", "2", "软件2101班"},
            {"Python程序设计", "2", "2", "软件2101班"},
            {"Java程序设计", "3", "3", "软件2101班"},
            {"软件测试", "2", "2", "软件2101班"},
            {"Web开发", "3", "3", "软件2101班"},
            {"数据结构课程设计", "2", "2", "软件2101班"},
            {"数字电路", "3", "3", "电子信息2101班"},
            {"模拟电路", "3", "3", "电子信息2101班"},
            {"信号与系统", "3", "3", "电子信息2101班"},
            {"通信原理", "3", "3", "电子信息2101班"},
            {"嵌入式系统", "2", "2", "电子信息2101班"},
            {"电子工艺实训", "2", "2", "电子信息2101班"},
            {"高等数学A", "5", "4", "数学2101班"},
            {"线性代数", "3", "3", "数学2101班"},
            {"概率论", "3", "3", "数学2101班"},
            {"离散数学", "3", "3", "数学2101班"},
            {"数学分析", "4", "4", "数学2101班"},
            {"常微分方程", "3", "3", "数学2101班"},
            {"大学英语III", "2", "2", "英语2101班"},
            {"英语写作", "2", "2", "英语2101班"},
            {"英语听力", "2", "2", "英语2101班"},
            {"翻译基础", "2", "2", "英语2101班"},
            {"英语语法", "2", "2", "英语2101班"},
            {"跨文化交际", "2", "2", "英语2101班"},
            {"大学体育", "1", "2", "计科2101班"},
            {"大学体育", "1", "2", "软件2101班"},
            {"大学体育", "1", "2", "电子信息2101班"},
    };

    private List<Course> seedCourses() {
        List<Course> list = new ArrayList<>();
        for (String[] d : COURSE_DATA) {
            Course c = new Course();
            c.setName(d[0]);
            c.setCredits(Integer.parseInt(d[1]));
            c.setMajor(majorOf(d[3]));
            c.setIsPhysical(d[0].contains("体育"));
            c.setCourseNature(natureOf(d[0]));
            list.add(c);
        }
        return courseRepository.saveAll(list);
    }

    /** 根据行政班推断专业 */
    private String majorOf(String className) {
        if (className.contains("软件")) return "软件工程";
        if (className.contains("电子信息")) return "电子信息工程";
        if (className.contains("数学")) return "数学与应用数学";
        if (className.contains("英语")) return "英语";
        return "计算机科学与技术";
    }

    /** 课程性质：必修课/限选课/任选课（对应南师大 KCLB1） */
    private String natureOf(String name) {
        if (name.contains("体育")) return "必修课";
        if (name.contains("测试") || name.contains("嵌入式") || name.contains("跨文化")) return "任选课";
        if (name.contains("课程设计") || name.contains("听力") || name.contains("写作")) return "限选课";
        return "必修课";
    }

    private void seedStudents() {
        String[][] classes = {
                {"计科2101班", "计算机科学与技术", "计算机学院"},
                {"软件2101班", "软件工程", "软件学院"},
                {"电子信息2101班", "电子信息工程", "电子信息学院"},
                {"数学2101班", "数学与应用数学", "数学学院"},
                {"英语2101班", "英语", "外国语学院"},
        };
        String[] surnames = {"张", "李", "王", "赵", "陈", "刘", "周", "吴", "郑", "孙", "朱", "马", "胡", "郭", "何"};
        String[] given = {"伟", "芳", "娜", "敏", "静", "磊", "军", "洋", "勇", "艳", "杰", "涛", "明", "超", "霞"};
        List<Student> list = new ArrayList<>();
        int no = 1;
        for (String[] cls : classes) {
            for (int i = 0; i < 40; i++) {
                Student s = new Student();
                s.setStudentNo("2021" + String.format("%04d", no++));
                s.setName(surnames[(i + no) % surnames.length] + given[(i * 7) % given.length]);
                s.setGender(i % 2 == 0 ? "男" : "女");
                s.setGrade("2021级");
                s.setMajor(cls[1]);
                s.setDepartment(cls[2]);
                s.setAdminClass(cls[0]);
                list.add(s);
            }
        }
        studentRepository.saveAll(list);
    }

    private void seedTeachingClasses(List<Course> courses, List<Teacher> teachers) {
        List<TeachingClass> list = new ArrayList<>();
        Map<String, Integer> deptCount = new HashMap<>();
        int idx = 1;
        for (int i = 0; i < courses.size(); i++) {
            Course course = courses.get(i);
            String[] d = COURSE_DATA[i];
            TeachingClass tc = new TeachingClass();
            tc.setClassCode("BJ_2026_" + String.format("%02d", idx));
            tc.setClassName(course.getName() + "-1班");
            tc.setCourseId(course.getId());
            tc.setCourseName(course.getName());
            tc.setAdminClass(d[3]);
            // 主讲教师：按课程专业分配对口院系老师（老师只教自己院系的课）
            String dept = majorDept(course.getMajor());
            List<Teacher> deptTeachers = (dept == null)
                    ? teachers
                    : teachers.stream().filter(t -> dept.equals(t.getDepartment())).toList();
            if (deptTeachers.isEmpty()) deptTeachers = teachers;
            int c = deptCount.merge(dept == null ? "" : dept, 1, Integer::sum) - 1;
            Teacher teacher = deptTeachers.get(c % deptTeachers.size());
            tc.setTeacherId(teacher.getId());
            // 辅讲教师：每 4 个教学班里 1 个，均匀分配给不同老师
            if (i % 4 == 0) {
                tc.setSecondTeacherId(teachers.get((i / 4) % teachers.size()).getId());
            }
            // 选课人数：软件/电子信息 35，其余 40
            boolean small = d[3].contains("软件") || d[3].contains("电子信息");
            tc.setStudentCount(small ? 35 : 40);
            // 周学时
            tc.setPeriodsPerWeek(Integer.parseInt(d[2]));
            tc.setTotalWeeks(18);
            // 单双周/周次区间
            if (d[0].contains("实训")) {
                tc.setWeekType("每周");
                tc.setStartWeek(9);
                tc.setEndWeek(16);
            } else if (d[0].contains("课程设计") || d[0].contains("听力")) {
                tc.setWeekType("单周");
            } else if (d[0].contains("嵌入式") || d[0].contains("跨文化") || d[0].contains("测试")) {
                tc.setWeekType("双周");
            } else {
                tc.setWeekType("每周");
            }
            // 所需教室类型
            if (d[0].contains("实训") || d[0].contains("体育")) {
                tc.setRequiredRoomType("活动室");
            } else if (d[0].contains("Python") || d[0].contains("Java") || d[0].contains("数据库")
                    || d[0].contains("嵌入式") || d[0].contains("程序设计") || d[0].contains("Web")) {
                tc.setRequiredRoomType("机房");
            } else if (d[0].contains("电路") || d[0].contains("模拟")) {
                tc.setRequiredRoomType("实验室");
            }
            list.add(tc);
            idx++;
        }
        teachingClassRepository.saveAll(list);
    }

    /** 专业 → 对口院系 */
    private static String majorDept(String major) {
        if (major == null) return null;
        if (major.contains("计算机")) return "计算机学院";
        if (major.contains("软件")) return "软件学院";
        if (major.contains("电子信息")) return "电子信息学院";
        if (major.contains("数学")) return "数学学院";
        if (major.contains("英语")) return "外国语学院";
        return null;
    }

    private void seedConstraintGroups() {
        // 默认规则（硬约束4条 + 软约束6条）
        List<ConstraintRule> allRules = new ArrayList<>();
        allRules.add(rule("教师时间不冲突", "teacherConflict", "硬约束", "同一教师同一时段只能上一门课", 0));
        allRules.add(rule("教室时间不冲突", "roomConflict", "硬约束", "同一教室同一时段只能排一门课", 0));
        allRules.add(rule("班级时间不冲突", "classConflict", "硬约束", "同一教学班同一时段只能一门课", 0));
        allRules.add(rule("教室容量", "capacity", "硬约束", "教室容量 >= 选课人数", 0));
        allRules.add(rule("课程均衡分布", "courseSpread", "软约束", "同一门课分散在不同天", 1));
        allRules.add(rule("教师偏好时间", "teacherPreferred", "软约束", "满足教师偏好时段", 1));
        allRules.add(rule("教师避开时间", "teacherAvoid", "软约束", "避开教师不喜欢时段", 1));
        allRules.add(rule("教室容量匹配", "classroomFit", "软约束", "避免大教室上小班", 1));
        allRules.add(rule("大课优先上午", "coursePriority", "软约束", "人数多的课优先排上午", 1));
        allRules.add(rule("体育课后不连排", "physicalNotSeries", "软约束", "体育课后不排同班级课", 1));
        allRules.add(rule("教室延续", "roomContinuity", "软约束", "同一教学班尽量沿用上期教室", 1));
        constraintRuleRepository.saveAll(allRules);

        // 标准约束组：包含全部规则
        ConstraintGroup standard = new ConstraintGroup();
        standard.setName("标准约束组");
        standard.setDescription("包含全部约束规则");
        standard.setVersion("v1.0");
        standard.setRules(new ArrayList<>(allRules));
        constraintGroupRepository.save(standard);

        // 教师优先约束组：仅含硬约束 + 教师偏好/避开
        ConstraintGroup teacherFirst = new ConstraintGroup();
        teacherFirst.setName("教师优先约束组");
        teacherFirst.setDescription("只关注教师偏好，适合师资紧张院系");
        teacherFirst.setVersion("v1.0");
        teacherFirst.setRules(allRules.stream()
                .filter(r -> "硬约束".equals(r.getType())
                        || "teacherPreferred".equals(r.getCode())
                        || "teacherAvoid".equals(r.getCode()))
                .toList());
        constraintGroupRepository.save(teacherFirst);
    }

    private ConstraintRule rule(String name, String code, String type, String desc, int weight) {
        ConstraintRule r = new ConstraintRule();
        r.setName(name);
        r.setCode(code);
        r.setType(type);
        r.setDescription(desc);
        r.setEnabled(true);
        r.setWeight(weight);
        return r;
    }

    private void seedArrangementConfig() {
        ArrangementConfig config = new ArrangementConfig();
        config.setXn("2026");
        config.setXq("1");
        config.setWeeksPerTerm(18);
        config.setDaysPerWeek(7);
        config.setMorningPeriods(4);
        config.setAfternoonPeriods(4);
        config.setEveningPeriods(0);
        config.setMorningAfternoonConnect("0");
        config.setTermStartDate("2026-09-07");
        config.setArrangeSaturday(false);
        config.setArrangeSunday(false);
        arrangementConfigRepository.save(config);
    }

    /** 法定节假日（按日期，支持跨周/不满周，排课时避开这些日期） */
    private void seedHolidays() {
        List<Holiday> list = new ArrayList<>();
        list.add(holiday("国庆节", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 7)));
        list.add(holiday("元旦", LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 3)));
        holidayRepository.saveAll(list);
    }

    private Holiday holiday(String name, LocalDate start, LocalDate end) {
        Holiday h = new Holiday();
        h.setName(name);
        h.setStartDate(start);
        h.setEndDate(end);
        return h;
    }
}

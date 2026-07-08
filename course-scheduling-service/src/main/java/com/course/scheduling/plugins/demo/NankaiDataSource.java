package com.course.scheduling.plugins.demo;

import com.course.scheduling.entity.*;
import com.course.scheduling.spi.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 示例：南开大学教务系统数据源
 * <p>
 * 演示如何从外部 API 拉取数据。
 * 用模拟数据代替真实 API 调用，方便你直接测试全套流程。
 * <p>
 * 配置：
 * <pre>
 * course-scheduling:
 *   school: nankai
 *   datasource:
 *     teacher:
 *       type: nankai_jiaowu
 *       params:
 *         api-url: https://jw.nankai.edu.cn/api
 *         token: xxx
 * </pre>
 */
@Slf4j
@Component("nankaiDataSource")
public class NankaiDataSource implements DataSource {

    @Override
    public String sourceType() {
        return "nankai_jiaowu";
    }

    @Override
    public List<Teacher> fetchTeachers(Map<String, String> params) {
        log.info("从南开教务系统拉取教师数据, params={}", params);

        // 真实场景：调用教务 API
        // String url = params.get("api-url") + "/teacher/list";
        // HttpResponse<String> resp = httpClient.get(url, params.get("token"));
        // List<Map<String, Object>> rawList = mapper.readValue(resp.body());
        // return rawList.stream().map(transform::toTeacher).toList();

        // 演示用模拟数据
        List<Teacher> list = new ArrayList<>();
        list.add(createTeacher(1L, "张建国", "计算机学院", 20));
        list.add(createTeacher(2L, "李婉秋", "计算机学院", 18));
        list.add(createTeacher(3L, "王明远", "软件学院", 22));
        list.add(createTeacher(4L, "赵丽华", "数学学院", 16));
        list.add(createTeacher(5L, "陈志强", "电子信息学院", 20));
        list.add(createTeacher(6L, "刘芳菲", "外国语学院", 14));
        list.add(createTeacher(7L, "周志宏", "物理学院", 18));
        list.add(createTeacher(8L, "吴佳宁", "计算机学院", 16));
        log.info("拉取到 {} 名教师", list.size());
        return list;
    }

    @Override
    public List<Course> fetchCourses(Map<String, String> params) {
        log.info("从南开教务系统拉取课程数据");

        // 演示数据
        List<Course> list = new ArrayList<>();
        list.add(createCourse(1L, "计算机组成原理", 4, 4, "计科2101班", 40, 1L));
        list.add(createCourse(2L, "数据结构与算法", 3, 3, "计科2101班", 40, 2L));
        list.add(createCourse(3L, "操作系统", 3, 3, "计科2101班", 40, 1L));
        list.add(createCourse(4L, "软件工程导论", 2, 2, "软件2101班", 35, 3L));
        list.add(createCourse(5L, "高等数学A", 5, 4, "计科2101班", 40, 4L));
        list.add(createCourse(6L, "线性代数", 3, 3, "软件2101班", 35, 4L));
        list.add(createCourse(7L, "数字电路", 3, 3, "电子信息2101班", 30, 5L));
        list.add(createCourse(8L, "大学英语III", 2, 2, "计科2101班", 40, 6L));
        list.add(createCourse(9L, "大学物理B", 3, 3, "计科2101班", 40, 7L));
        list.add(createCourse(10L, "Python程序设计", 2, 2, "软件2101班", 35, 8L));
        log.info("拉取到 {} 门课程", list.size());
        return list;
    }

    @Override
    public List<Classroom> fetchClassrooms(Map<String, String> params) {
        log.info("从南开教务系统拉取教室数据");

        List<Classroom> list = new ArrayList<>();
        list.add(createClassroom(1L, "A101", "主教学楼", 60, "[\"投影\",\"音响\",\"多媒体\"]"));
        list.add(createClassroom(2L, "A102", "主教学楼", 60, "[\"投影\",\"音响\"]"));
        list.add(createClassroom(3L, "A201", "主教学楼", 80, "[\"投影\",\"音响\",\"多媒体\"]"));
        list.add(createClassroom(4L, "B101", "第二教学楼", 100, "[\"投影\",\"音响\",\"多媒体\",\"录播\"]"));
        list.add(createClassroom(5L, "B102", "第二教学楼", 50, "[\"投影\"]"));
        list.add(createClassroom(6L, "C301", "实验楼", 40, "[\"投影\",\"电脑\",\"多媒体\"]"));
        log.info("拉取到 {} 间教室", list.size());
        return list;
    }

    @Override
    public List<TimeSlot> fetchTimeSlots(Map<String, String> params) {
        log.info("从南开教务系统拉取时间段定义");

        List<TimeSlot> list = new ArrayList<>();
        String[] days = {"周一", "周二", "周三", "周四", "周五"};
        for (int i = 0; i < days.length; i++) {
            int day = i + 1;
            list.add(createTimeSlot((long) (day * 10 + 1), day, 1, 2, 2));   // 第1-2节
            list.add(createTimeSlot((long) (day * 10 + 2), day, 3, 4, 2));   // 第3-4节
            list.add(createTimeSlot((long) (day * 10 + 3), day, 5, 6, 2));   // 第5-6节
            list.add(createTimeSlot((long) (day * 10 + 4), day, 7, 8, 2));   // 第7-8节
        }
        log.info("拉取到 {} 个时间段", list.size());
        return list;
    }

    // ========== 辅助构造方法 ==========

    private Teacher createTeacher(Long id, String name, String dept, Integer maxHours) {
        Teacher t = new Teacher();
        t.setId(id);
        t.setName(name);
        t.setDepartment(dept);
        t.setMaxHoursPerWeek(maxHours);
        return t;
    }

    private Course createCourse(Long id, String name, Integer credits,
                                Integer periodsPerWeek, String className,
                                Integer studentCount, Long teacherId) {
        Course c = new Course();
        c.setId(id);
        c.setName(name);
        c.setCredits(credits);
        c.setPeriodsPerWeek(periodsPerWeek);
        c.setTotalWeeks(18);
        c.setGrade("2021级");
        c.setMajor(name.contains("计") || name.contains("Python") ? "计算机科学与技术"
                : name.contains("软件") ? "软件工程"
                : name.contains("电子") ? "电子信息工程"
                : name.contains("物理") ? "物理学"
                : name.contains("英语") ? "英语"
                : name.contains("数学") || name.contains("代数") ? "数学与应用数学"
                : "计算机科学与技术");
        c.setClassName(className);
        c.setStudentCount(studentCount);
        c.setTeacherId(teacherId);
        return c;
    }

    private Classroom createClassroom(Long id, String name, String building,
                                      Integer capacity, String equipment) {
        Classroom c = new Classroom();
        c.setId(id);
        c.setName(name);
        c.setBuilding(building);
        c.setCapacity(capacity);
        c.setEquipment(equipment);
        return c;
    }

    private TimeSlot createTimeSlot(Long id, Integer dayOfWeek,
                                    Integer start, Integer end, Integer count) {
        TimeSlot t = new TimeSlot();
        t.setId(id);
        t.setDayOfWeek(dayOfWeek);
        t.setStartPeriod(start);
        t.setEndPeriod(end);
        t.setPeriodCount(count);
        return t;
    }
}

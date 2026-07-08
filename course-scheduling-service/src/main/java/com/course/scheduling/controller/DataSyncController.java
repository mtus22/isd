package com.course.scheduling.controller;

import com.course.scheduling.entity.*;
import com.course.scheduling.repository.*;
import com.course.scheduling.spi.DataSource;
import com.course.scheduling.spi.SchoolContext;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 数据对接接口
 * <p>
 * 产品固定代码，不修改。
 * 支持两种模式：
 * 1. 被动接收 — 外部系统 POST 数据过来
 * 2. 主动拉取 — GET 请求从指定数据源拉取
 * <p>
 * 二次开发：实现 DataSource SPI 接口，自动扩展数据源。
 */
@Slf4j
@RestController
@RequestMapping("/api/data/sync")
@RequiredArgsConstructor
public class DataSyncController {

    private final TeacherRepository teacherRepository;
    private final CourseRepository courseRepository;
    private final ClassroomRepository classroomRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final SchoolContext schoolContext;

    // ==================== 被动接收（外部系统推过来） ====================

    /**
     * 接收教师数据
     * POST /api/data/sync/teacher
     */
    @PostMapping("/teacher")
    public SyncResult receiveTeachers(@RequestBody List<Teacher> teachers) {
        try {
            List<Teacher> saved = teacherRepository.saveAll(teachers);
            log.info("收到教师数据: {} 条", saved.size());
            return SyncResult.ok(saved.size() + " 条教师数据已保存");
        } catch (Exception e) {
            log.error("保存教师数据失败: {}", e.getMessage());
            return SyncResult.error("保存失败: " + e.getMessage());
        }
    }

    /**
     * 接收课程数据
     * POST /api/data/sync/course
     */
    @PostMapping("/course")
    public SyncResult receiveCourses(@RequestBody List<Course> courses) {
        try {
            List<Course> saved = courseRepository.saveAll(courses);
            log.info("收到课程数据: {} 条", saved.size());
            return SyncResult.ok(saved.size() + " 条课程数据已保存");
        } catch (Exception e) {
            log.error("保存课程数据失败: {}", e.getMessage());
            return SyncResult.error("保存失败: " + e.getMessage());
        }
    }

    /**
     * 接收教室数据
     * POST /api/data/sync/classroom
     */
    @PostMapping("/classroom")
    public SyncResult receiveClassrooms(@RequestBody List<Classroom> classrooms) {
        try {
            List<Classroom> saved = classroomRepository.saveAll(classrooms);
            log.info("收到教室数据: {} 条", saved.size());
            return SyncResult.ok(saved.size() + " 条教室数据已保存");
        } catch (Exception e) {
            log.error("保存教室数据失败: {}", e.getMessage());
            return SyncResult.error("保存失败: " + e.getMessage());
        }
    }

    /**
     * 接收时间段定义
     * POST /api/data/sync/timeslot
     */
    @PostMapping("/timeslot")
    public SyncResult receiveTimeSlots(@RequestBody List<TimeSlot> timeSlots) {
        try {
            List<TimeSlot> saved = timeSlotRepository.saveAll(timeSlots);
            log.info("收到时间段数据: {} 条", saved.size());
            return SyncResult.ok(saved.size() + " 条时间段数据已保存");
        } catch (Exception e) {
            log.error("保存时间段数据失败: {}", e.getMessage());
            return SyncResult.error("保存失败: " + e.getMessage());
        }
    }

    // ==================== 主动拉取（从外部数据源拉） ====================

    /**
     * 拉取教师数据
     * GET /api/data/sync/teacher?source=nankai_jiaowu&dept=计算机学院
     */
    @GetMapping("/teacher")
    public SyncResult fetchTeachers(@RequestParam String source,
                                    @RequestParam Map<String, String> params) {
        try {
            DataSource ds = schoolContext.getDataSource(source);
            List<Teacher> teachers = ds.fetchTeachers(params);
            if (teachers == null || teachers.isEmpty()) {
                return SyncResult.error("数据源 [" + source + "] 未返回教师数据");
            }
            List<Teacher> saved = teacherRepository.saveAll(teachers);
            return SyncResult.ok("拉取并保存 " + saved.size() + " 条教师数据");
        } catch (Exception e) {
            log.error("拉取教师数据失败: {}", e.getMessage());
            return SyncResult.error("拉取失败: " + e.getMessage());
        }
    }

    /**
     * 拉取课程数据
     * GET /api/data/sync/course?source=nankai_jiaowu
     */
    @GetMapping("/course")
    public SyncResult fetchCourses(@RequestParam String source,
                                   @RequestParam Map<String, String> params) {
        try {
            DataSource ds = schoolContext.getDataSource(source);
            List<Course> courses = ds.fetchCourses(params);
            if (courses == null || courses.isEmpty()) {
                return SyncResult.error("数据源 [" + source + "] 未返回课程数据");
            }
            List<Course> saved = courseRepository.saveAll(courses);
            return SyncResult.ok("拉取并保存 " + saved.size() + " 条课程数据");
        } catch (Exception e) {
            log.error("拉取课程数据失败: {}", e.getMessage());
            return SyncResult.error("拉取失败: " + e.getMessage());
        }
    }

    /**
     * 拉取教室数据
     * GET /api/data/sync/classroom?source=nankai_jiaowu
     */
    @GetMapping("/classroom")
    public SyncResult fetchClassrooms(@RequestParam String source,
                                      @RequestParam Map<String, String> params) {
        try {
            DataSource ds = schoolContext.getDataSource(source);
            List<Classroom> classrooms = ds.fetchClassrooms(params);
            if (classrooms == null || classrooms.isEmpty()) {
                return SyncResult.error("数据源 [" + source + "] 未返回教室数据");
            }
            List<Classroom> saved = classroomRepository.saveAll(classrooms);
            return SyncResult.ok("拉取并保存 " + saved.size() + " 条教室数据");
        } catch (Exception e) {
            log.error("拉取教室数据失败: {}", e.getMessage());
            return SyncResult.error("拉取失败: " + e.getMessage());
        }
    }

    /**
     * 拉取时间段定义
     * GET /api/data/sync/timeslot?source=nankai_jiaowu
     */
    @GetMapping("/timeslot")
    public SyncResult fetchTimeSlots(@RequestParam String source,
                                     @RequestParam Map<String, String> params) {
        try {
            DataSource ds = schoolContext.getDataSource(source);
            List<TimeSlot> slots = ds.fetchTimeSlots(params);
            if (slots == null || slots.isEmpty()) {
                return SyncResult.error("数据源 [" + source + "] 未返回时间段数据");
            }
            List<TimeSlot> saved = timeSlotRepository.saveAll(slots);
            return SyncResult.ok("拉取并保存 " + saved.size() + " 条时间段数据");
        } catch (Exception e) {
            log.error("拉取时间段数据失败: {}", e.getMessage());
            return SyncResult.error("拉取失败: " + e.getMessage());
        }
    }

    // ==================== 统一响应 ====================

    @Data
    @AllArgsConstructor
    public static class SyncResult {
        private boolean success;
        private String message;
        private String error;

        public static SyncResult ok(String msg) {
            return new SyncResult(true, msg, null);
        }
        public static SyncResult error(String msg) {
            return new SyncResult(false, null, msg);
        }
    }
}

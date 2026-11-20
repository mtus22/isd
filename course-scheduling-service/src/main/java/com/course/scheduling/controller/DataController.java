package com.course.scheduling.controller;

import com.course.scheduling.entity.*;
import com.course.scheduling.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 基础数据查询接口
 * 学生 / 教师 / 教学班 / 教室 等数据均从数据库读取
 */
@RestController
@RequestMapping("/api/data")
@RequiredArgsConstructor
public class DataController {

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final TeachingClassRepository teachingClassRepository;
    private final CourseRepository courseRepository;
    private final ClassroomRepository classroomRepository;
    private final ArrangementConfigRepository arrangementConfigRepository;
    private final TemporaryActivityRepository temporaryActivityRepository;
    private final PracticeTaskRepository practiceTaskRepository;
    private final HolidayRepository holidayRepository;
    private final ChatHistoryRepository chatHistoryRepository;

    @GetMapping("/students")
    public List<Student> students() {
        return studentRepository.findAll();
    }

    @GetMapping("/teachers")
    public List<Teacher> teachers() {
        return teacherRepository.findAll();
    }

    @GetMapping("/teaching-classes")
    public List<TeachingClass> teachingClasses() {
        return teachingClassRepository.findAll();
    }

    /** 查询某个教学班的学生名单（按行政班关联） */
    @GetMapping("/teaching-classes/{id}/students")
    public List<Student> teachingClassStudents(@PathVariable Long id) {
        TeachingClass tc = teachingClassRepository.findById(id).orElse(null);
        if (tc == null || tc.getAdminClass() == null) {
            return java.util.Collections.emptyList();
        }
        return studentRepository.findByAdminClass(tc.getAdminClass());
    }

    @GetMapping("/courses")
    public List<Course> courses() {
        return courseRepository.findAll();
    }

    @GetMapping("/classrooms")
    public List<Classroom> classrooms() {
        return classroomRepository.findAll();
    }

    @GetMapping("/holidays")
    public List<Holiday> holidays() {
        return holidayRepository.findAll();
    }

    @PostMapping("/holidays")
    public Holiday saveHoliday(@RequestBody Holiday holiday) {
        return holidayRepository.save(holiday);
    }

    @DeleteMapping("/holidays/{id}")
    public Map<String, Object> deleteHoliday(@PathVariable Long id) {
        holidayRepository.deleteById(id);
        Map<String, Object> r = new HashMap<>();
        r.put("success", true);
        return r;
    }

    /** AI 助手对话历史（按学期） */
    @GetMapping("/chat-history")
    public List<ChatHistory> chatHistory(@RequestParam String xn, @RequestParam String xq) {
        return chatHistoryRepository.findByXnAndXqOrderByIdAsc(xn, xq);
    }

    @PostMapping("/chat-history")
    public ChatHistory saveChatHistory(@RequestBody ChatHistory history) {
        return chatHistoryRepository.save(history);
    }

    /** 排课时间设置 */
    @GetMapping("/arrangement-config")
    public List<ArrangementConfig> arrangementConfig() {
        return arrangementConfigRepository.findAll();
    }

    /** 保存排课时间设置 */
    @PostMapping("/arrangement-config")
    public ArrangementConfig saveArrangementConfig(@RequestBody ArrangementConfig config) {
        return arrangementConfigRepository.save(config);
    }

    /** 数据总览统计 */
    @GetMapping("/overview")
    public Map<String, Long> overview() {
        Map<String, Long> m = new HashMap<>();
        m.put("students", studentRepository.count());
        m.put("teachers", teacherRepository.count());
        m.put("courses", courseRepository.count());
        m.put("classrooms", classroomRepository.count());
        m.put("teachingClasses", teachingClassRepository.count());
        return m;
    }

    // ==================== 临时活动（停课/补课/借用教室） ====================

    @GetMapping("/temporary-activities")
    public List<TemporaryActivity> temporaryActivities() {
        return temporaryActivityRepository.findAll();
    }

    @PostMapping("/temporary-activities")
    public TemporaryActivity saveTemporaryActivity(@RequestBody TemporaryActivity activity) {
        return temporaryActivityRepository.save(activity);
    }

    @DeleteMapping("/temporary-activities/{id}")
    public Map<String, Object> deleteTemporaryActivity(@PathVariable Long id) {
        temporaryActivityRepository.deleteById(id);
        Map<String, Object> r = new HashMap<>();
        r.put("success", true);
        return r;
    }

    // ==================== 实践教学（课程设计/毕业设计/实习） ====================

    @GetMapping("/practice-tasks")
    public List<PracticeTask> practiceTasks() {
        return practiceTaskRepository.findAll();
    }

    @PostMapping("/practice-tasks")
    public PracticeTask savePracticeTask(@RequestBody PracticeTask task) {
        return practiceTaskRepository.save(task);
    }

    @DeleteMapping("/practice-tasks/{id}")
    public Map<String, Object> deletePracticeTask(@PathVariable Long id) {
        practiceTaskRepository.deleteById(id);
        Map<String, Object> r = new HashMap<>();
        r.put("success", true);
        return r;
    }

    // ==================== 教师推荐（按专业匹配对口院系） ====================

    @GetMapping("/teacher-recommend")
    public List<Teacher> teacherRecommend(@RequestParam String major) {
        String department = majorToDepartment(major);
        if (department == null) return List.of();
        return teacherRepository.findAll().stream()
                .filter(t -> department.equals(t.getDepartment()))
                .toList();
    }

    private String majorToDepartment(String major) {
        if (major == null) return null;
        if (major.contains("计算机")) return "计算机学院";
        if (major.contains("软件")) return "软件学院";
        if (major.contains("电子信息")) return "电子信息学院";
        if (major.contains("数学")) return "数学学院";
        if (major.contains("英语") || major.contains("外语")) return "外国语学院";
        return null;
    }
}

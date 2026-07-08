package com.course.scheduling.datasource;

import com.course.scheduling.entity.*;
import com.course.scheduling.repository.*;
import com.course.scheduling.spi.DataSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 内置默认数据源 — 从本地数据库读取
 * <p>
 * 如果不配置外部数据源，使用此默认实现。
 * 也可以通过 POST /api/data/sync/{type} 手动推入数据。
 */
@Component("defaultDataSource")
@RequiredArgsConstructor
public class DefaultDataSource implements DataSource {

    private final TeacherRepository teacherRepository;
    private final CourseRepository courseRepository;
    private final ClassroomRepository classroomRepository;
    private final TimeSlotRepository timeSlotRepository;

    @Override
    public String sourceType() {
        return "default";
    }

    @Override
    public List<Teacher> fetchTeachers(Map<String, String> params) {
        return teacherRepository.findAll();
    }

    @Override
    public List<Course> fetchCourses(Map<String, String> params) {
        return courseRepository.findAll();
    }

    @Override
    public List<Classroom> fetchClassrooms(Map<String, String> params) {
        return classroomRepository.findAll();
    }

    @Override
    public List<TimeSlot> fetchTimeSlots(Map<String, String> params) {
        return timeSlotRepository.findAll();
    }
}

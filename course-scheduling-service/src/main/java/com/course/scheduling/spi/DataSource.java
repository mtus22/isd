package com.course.scheduling.spi;

import com.course.scheduling.entity.*;

import java.util.List;
import java.util.Map;

/**
 * 数据源 SPI — 提供排课所需的原始数据
 * <p>
 * 二次开发：实现此接口，@Component 注册。
 * 框架根据配置中 datasource.{entity}.type 自动路由到对应实现。
 * <p>
 * 示例：从金智教务系统拉取教师数据
 * <pre>
 * &#064;Component
 * public class JinzhiDataSource implements DataSource {
 *     public String sourceType() { return "jinzhi"; }
 *     public List&lt;Teacher&gt; fetchTeachers(Map&lt;String, String&gt; params) { ... }
 *     public List&lt;Course&gt; fetchCourses(Map&lt;String, String&gt; params) { ... }
 *     // 不支持的实体返回 null
 * }
 * </pre>
 */
public interface DataSource {

    /** 数据源标识，配置中引用，如 "jinzhi"、"nankai_jiaowu" */
    String sourceType();

    /** 拉取教师列表 */
    default List<Teacher> fetchTeachers(Map<String, String> params) { return null; }

    /** 拉取课程列表 */
    default List<Course> fetchCourses(Map<String, String> params) { return null; }

    /** 拉取教室列表 */
    default List<Classroom> fetchClassrooms(Map<String, String> params) { return null; }

    /** 拉取时间段定义 */
    default List<TimeSlot> fetchTimeSlots(Map<String, String> params) { return null; }
}

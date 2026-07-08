package com.course.scheduling.spi;

import com.course.scheduling.entity.*;

import java.util.Map;

/**
 * 数据转换 SPI — 将外部系统的原始数据转为排课实体
 * <p>
 * 不同学校的外部系统返回的数据格式不同，通过此接口适配。
 * 通常与 DataSource 配套使用：DataSource 拉取 → DataTransform 转换 → 入库。
 * <p>
 * 示例：南开教务系统返回的 JSON 字段是中文名
 * <pre>
 * &#064;Component
 * public class NankaiDataTransform implements DataTransform {
 *     public String school() { return "nankai"; }
 *     public Teacher toTeacher(Map&lt;String, Object&gt; raw) {
 *         Teacher t = new Teacher();
 *         t.setName((String) raw.get("教师姓名"));
 *         t.setDepartment((String) raw.get("所属院系"));
 *         return t;
 *     }
 * }
 * </pre>
 */
public interface DataTransform {

    /** 适配的学校标识 */
    String school();

    /** 原始数据 → Teacher */
    default Teacher toTeacher(Map<String, Object> rawData) { return null; }

    /** 原始数据 → Course */
    default Course toCourse(Map<String, Object> rawData) { return null; }

    /** 原始数据 → Classroom */
    default Classroom toClassroom(Map<String, Object> rawData) { return null; }

    /** 原始数据 → TimeSlot */
    default TimeSlot toTimeSlot(Map<String, Object> rawData) { return null; }
}

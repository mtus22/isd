package com.course.scheduling.controller;

import com.course.scheduling.service.SchedulingService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.lang.reflect.Method;
import java.util.*;

/**
 * 数据中心
 * 排课系统与存量教务系统的数据桥梁：数据拉取、排课结果推送/导出（支持字段自定义映射）
 */
@Slf4j
@RestController
@RequestMapping("/api/data-center")
@RequiredArgsConstructor
public class DataCenterController {

    private final SchedulingService schedulingService;

    /** 可导出的排课结果字段（供前端配置字段映射） */
    private static final Map<String, String> EXPORTABLE_FIELDS = new LinkedHashMap<>();
    static {
        EXPORTABLE_FIELDS.put("courseName", "课程名称");
        EXPORTABLE_FIELDS.put("className", "上课班级");
        EXPORTABLE_FIELDS.put("teacherName", "主讲教师");
        EXPORTABLE_FIELDS.put("secondTeacherName", "辅讲教师");
        EXPORTABLE_FIELDS.put("dayOfWeek", "星期");
        EXPORTABLE_FIELDS.put("startPeriod", "开始节次");
        EXPORTABLE_FIELDS.put("endPeriod", "结束节次");
        EXPORTABLE_FIELDS.put("room", "上课教室");
        EXPORTABLE_FIELDS.put("weekType", "周次类型");
        EXPORTABLE_FIELDS.put("startWeek", "开始周");
        EXPORTABLE_FIELDS.put("endWeek", "结束周");
    }

    /** 获取可导出的字段清单（含字段名与中文名） */
    @GetMapping("/schema")
    public Map<String, Object> schema() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("fields", EXPORTABLE_FIELDS);
        result.put("formats", List.of("excel", "sql", "json"));
        return result;
    }

    /**
     * 导出排课结果（支持字段自定义映射到目标系统字段）
     * Body: {
     *   "tableName": "schedule_result",
     *   "mappings": [{"source":"courseName","target":"KCMC"}, ...],
     *   "format": "excel" | "sql" | "json"
     * }
     */
    @PostMapping("/export")
    public ExportResult export(@RequestBody ExportRequest request) {
        SchedulingService.ScheduleResult schedule = schedulingService.getCurrentSchedule();
        if (!schedule.isSuccess() || schedule.getItems() == null) {
            return ExportResult.error("请先一键排课，再导出");
        }
        List<SchedulingService.Item> items = schedule.getItems();
        List<FieldMapping> mappings = request.getMappings();
        String format = request.getFormat() == null ? "excel" : request.getFormat();

        // 构建映射后的数据行
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SchedulingService.Item item : items) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (FieldMapping m : mappings) {
                Object value = getFieldValue(item, m.getSource());
                row.put(m.getTarget() == null || m.getTarget().isEmpty() ? m.getSource() : m.getTarget(), value);
            }
            rows.add(row);
        }

        String content = switch (format) {
            case "sql" -> buildSql(request.getTableName(), rows);
            case "json" -> buildJson(rows);
            default -> buildCsv(rows);
        };

        ExportResult result = new ExportResult();
        result.setSuccess(true);
        result.setFormat(format);
        result.setContent(content);
        result.setCount(rows.size());
        return result;
    }

    /** 反射取值（Item 有 getter） */
    private Object getFieldValue(SchedulingService.Item item, String field) {
        try {
            Method getter = SchedulingService.Item.class.getMethod("get" + capitalize(field));
            return getter.invoke(item);
        } catch (Exception e) {
            return "";
        }
    }

    private String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** CSV（Excel 可直接打开） */
    private String buildCsv(List<Map<String, Object>> rows) {
        if (rows.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        List<String> headers = new ArrayList<>(rows.get(0).keySet());
        sb.append(String.join(",", headers)).append("\n");
        for (Map<String, Object> row : rows) {
            List<String> values = new ArrayList<>();
            for (String h : headers) {
                Object v = row.get(h);
                values.add(v == null ? "" : String.valueOf(v).replace(",", "，"));
            }
            sb.append(String.join(",", values)).append("\n");
        }
        return sb.toString();
    }

    /** INSERT 语句 */
    private String buildSql(String tableName, List<Map<String, Object>> rows) {
        if (rows.isEmpty()) return "";
        String tbl = tableName == null || tableName.isEmpty() ? "schedule_result" : tableName;
        List<String> cols = new ArrayList<>(rows.get(0).keySet());
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> row : rows) {
            List<String> values = new ArrayList<>();
            for (String c : cols) {
                Object v = row.get(c);
                values.add("'" + (v == null ? "" : String.valueOf(v).replace("'", "''")) + "'");
            }
            sb.append("INSERT INTO ").append(tbl)
              .append(" (").append(String.join(", ", cols)).append(") VALUES (")
              .append(String.join(", ", values)).append(");\n");
        }
        return sb.toString();
    }

    /** JSON（用简单拼接，字段名即目标字段） */
    private String buildJson(List<Map<String, Object>> rows) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) sb.append(",");
            Map<String, Object> row = rows.get(i);
            sb.append("{");
            int j = 0;
            for (Map.Entry<String, Object> e : row.entrySet()) {
                if (j++ > 0) sb.append(",");
                sb.append("\"").append(e.getKey()).append("\":\"")
                  .append(e.getValue() == null ? "" : String.valueOf(e.getValue()).replace("\"", "'"))
                  .append("\"");
            }
            sb.append("}");
        }
        sb.append("]");
        return sb.toString();
    }

    // ========== 请求/响应 ==========

    @Data
    public static class ExportRequest {
        private String tableName;
        private String format;
        private List<FieldMapping> mappings;
    }

    @Data
    public static class FieldMapping {
        private String source;
        private String target;
    }

    @Data
    public static class ExportResult {
        private boolean success;
        private String error;
        private String format;
        private String content;
        private int count;

        public static ExportResult error(String msg) {
            ExportResult r = new ExportResult();
            r.success = false;
            r.error = msg;
            return r;
        }
    }
}

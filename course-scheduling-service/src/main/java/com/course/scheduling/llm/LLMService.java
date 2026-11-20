package com.course.scheduling.llm;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

/**
 * 大模型对话服务
 * 职责：解析用户自然语言 → 结构化约束
 * 不干排课的事，只管 NLP
 */
@Slf4j
@Service
public class LLMService {

    @Value("${llm.api-key}")
    private String apiKey;

    @Value("${llm.model:deepseek-chat}")
    private String model;

    @Value("${llm.base-url:https://api.deepseek.com}")
    private String baseUrl;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    /**
     * 将用户输入的自然语言解析为结构化约束
     *
     * @param userInput 用户说的话，如"计算机组成原理3学分，李老师教，他周三下午不想上课"
     * @return 结构化的约束信息
     */
    public LLMResponse parseConstraints(String userInput) {
        // function calling 用的 system prompt
        String systemPrompt = """
            你是排课系统的需求分析助手。
            你的职责是：将用户描述的排课需求，解析为结构化的约束数据。
            
            规则：
            1. 只提取用户明确提到的信息，不要编造
            2. 如果信息不完整，在ambiguity字段列出缺少的信息
            3. 输出必须是合法的JSON，格式见下面的function definition
            
            可能的约束类型：
            - course_info: 课程信息（名称、学分、课时、年级、专业、学生数）
            - teacher_info: 教师信息（姓名、院系、每周最大课时）
            - teacher_assign: 指定某老师教某门课
            - teacher_prefer: 老师偏好的上课时间
            - teacher_avoid: 老师不想要的上课时间
            - classroom_require: 教室要求（容量、设备）
            """;

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", model);
        requestBody.put("temperature", 0.1); // 低温度，保证结构化输出稳定

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        messages.add(Map.of("role", "user", "content", userInput));
        requestBody.put("messages", messages);

        // function calling 定义
        Map<String, Object> functionDef = new HashMap<>();
        functionDef.put("name", "add_scheduling_constraints");
        functionDef.put("description", "添加排课约束");
        functionDef.put("parameters", Map.of(
                "type", "object",
                "properties", Map.of(
                        "items", Map.of(
                                "type", "array",
                                "description", "约束列表",
                                "items", Map.of(
                                        "type", "object",
                                        "properties", Map.of(
                                                "type", Map.of("type", "string",
                                                        "enum", List.of("course_info", "teacher_info",
                                                                "teacher_assign", "teacher_prefer",
                                                                "teacher_avoid", "classroom_require"),
                                                        "description", "约束类型"),
                                                "data", Map.of("type", "object",
                                                        "description", "约束数据")
                                        ),
                                        "required", List.of("type", "data")
                                )
                        ),
                        "summary", Map.of("type", "string",
                                "description", "给用户的中文摘要，说明你理解了什么"),
                        "ambiguity", Map.of(
                                "type", "array",
                                "items", Map.of("type", "string"),
                                "description", "信息不完整，需要用户补充的问题列表"
                        )
                ),
                "required", List.of("items", "summary", "ambiguity")
        ));

        requestBody.put("tools", List.of(Map.of("type", "function", "function", functionDef)));
        requestBody.put("tool_choice", Map.of(
                "type", "function",
                "function", Map.of("name", "add_scheduling_constraints")
        ));

        try {
            String body = JSON.toJSONString(requestBody);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .timeout(Duration.ofSeconds(30))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            JSONObject json = JSON.parseObject(resp.body());

            // 解析 function calling 返回值
            JSONObject toolCall = json.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getJSONArray("tool_calls")
                    .getJSONObject(0);

            String arguments = toolCall.getJSONObject("function").getString("arguments");
            return JSON.parseObject(arguments, LLMResponse.class);

        } catch (Exception e) {
            log.error("调用大模型失败", e);
            return LLMResponse.error("调用大模型失败: " + e.getMessage());
        }
    }

    @Data
    public static class LLMResponse {
        private List<ConstraintItem> items;
        private String summary;
        private List<String> ambiguity;
        private boolean success = true;
        private String errorMsg;

        public static LLMResponse error(String msg) {
            LLMResponse r = new LLMResponse();
            r.success = false;
            r.errorMsg = msg;
            return r;
        }
    }

    @Data
    public static class ConstraintItem {
        private String type;
        private Map<String, Object> data;
    }

    /**
     * 解析自然语言调课意图
     * 如："把张老师周三的课调到周四"、"把数据结构调到周五3-4节"
     */
    public AdjustInstruction parseAdjust(String userInput) {
        String systemPrompt = """
            你是排课系统的调课助手。
            用户用自然语言描述调课需求，你负责解析为结构化调课指令。

            规则：
            1. 只提取用户明确提到的信息，不要编造
            2. new_day 是目标星期，数字表示：1=周一、2=周二、3=周三、4=周四、5=周五、6=周六、7=周日
            3. new_period 是目标开始节次（如第1节、第3节、第5节、第7节），用户没说具体节次就填 null
            4. course_name 和 teacher_name 用于定位要调的课，至少填一个（用户提到哪个填哪个）
            5. 输出合法 JSON，格式见 function definition
            """;

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", model);
        requestBody.put("temperature", 0.1);
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        messages.add(Map.of("role", "user", "content", userInput));
        requestBody.put("messages", messages);

        Map<String, Object> functionDef = new HashMap<>();
        functionDef.put("name", "adjust_schedule");
        functionDef.put("description", "调整课表的指令");
        functionDef.put("parameters", Map.of(
                "type", "object",
                "properties", Map.of(
                        "courseName", Map.of("type", "string", "description", "要调整的课程名称"),
                        "teacherName", Map.of("type", "string", "description", "要调整课程的教师姓名"),
                        "newDay", Map.of("type", "integer", "description", "目标星期：1=周一...7=周日"),
                        "newPeriod", Map.of("type", "integer", "description", "目标开始节次，未说明则 null"),
                        "summary", Map.of("type", "string", "description", "给用户的中文摘要，说明你理解了什么")
                ),
                "required", List.of("newDay", "summary")
        ));
        requestBody.put("tools", List.of(Map.of("type", "function", "function", functionDef)));
        requestBody.put("tool_choice", Map.of(
                "type", "function",
                "function", Map.of("name", "adjust_schedule")
        ));

        try {
            String body = JSON.toJSONString(requestBody);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .timeout(Duration.ofSeconds(30))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            JSONObject json = JSON.parseObject(resp.body());
            JSONObject toolCall = json.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getJSONArray("tool_calls")
                    .getJSONObject(0);
            String arguments = toolCall.getJSONObject("function").getString("arguments");
            return JSON.parseObject(arguments, AdjustInstruction.class);
        } catch (Exception e) {
            log.error("调用大模型失败", e);
            AdjustInstruction r = new AdjustInstruction();
            r.setError("调用大模型失败: " + e.getMessage());
            return r;
        }
    }

    @Data
    public static class AdjustInstruction {
        private String courseName;
        private String teacherName;
        private Integer newDay;
        private Integer newPeriod;
        private String summary;
        private String error;
    }

    /**
     * 评估多套排课方案的优缺点
     * @param content 方案指标文本（如 "方案A（均衡优先）：课程均衡度3.5天/课..."）
     * @return 大模型生成的分析文本
     */
    public String evaluate(String content) {
        String systemPrompt = """
            你是高校排课系统的排课专家。
            用户会提供几套排课方案的指标数据，请你分析每套方案的优缺点、适用场景，并给出选择建议。
            要求：简洁、专业、用中文，分方案说明，最后给一句总结建议。
            """;

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", model);
        requestBody.put("temperature", 0.5);
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        messages.add(Map.of("role", "user", "content", content));
        requestBody.put("messages", messages);

        try {
            String body = JSON.toJSONString(requestBody);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .timeout(Duration.ofSeconds(30))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            JSONObject json = JSON.parseObject(resp.body());
            return json.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content");
        } catch (Exception e) {
            log.error("调用大模型评估失败", e);
            return "评估失败：" + e.getMessage();
        }
    }
}

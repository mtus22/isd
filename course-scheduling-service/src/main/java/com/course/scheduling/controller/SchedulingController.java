package com.course.scheduling.controller;

import com.course.scheduling.llm.LLMService;
import com.course.scheduling.service.SchedulingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 排课系统 API
 */
@RestController
@RequestMapping("/api/scheduling")
@RequiredArgsConstructor
public class SchedulingController {

    private final LLMService llmService;
    private final SchedulingService schedulingService;

    /**
     * 大模型对话：自然语言 → 结构化约束
     * POST /api/scheduling/chat
     * Body: {"message": "计算机组成原理3学分，李老师教..."}
     */
    @PostMapping("/chat")
    public LLMService.LLMResponse chat(@RequestBody ChatRequest request) {
        return llmService.parseConstraints(request.getMessage());
    }

    /**
     * 执行排课
     * POST /api/scheduling/run
     */
    @PostMapping("/run")
    public SchedulingService.ScheduleResult run() {
        return schedulingService.runScheduling();
    }

    @lombok.Data
    public static class ChatRequest {
        private String message;
    }
}

package com.course.scheduling.controller;

import com.course.scheduling.llm.LLMService;
import com.course.scheduling.service.SchedulingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 排课系统 API
 * 核心闭环：一键排课（3 套方案）→ AI 评估 → 方案切换 → 调课
 */
@RestController
@RequestMapping("/api/scheduling")
@RequiredArgsConstructor
public class SchedulingController {

    private final LLMService llmService;
    private final SchedulingService schedulingService;

    /** 大模型对话：自然语言 → 结构化约束 */
    @PostMapping("/chat")
    public LLMService.LLMResponse chat(@RequestBody ChatRequest request) {
        return llmService.parseConstraints(request.getMessage());
    }

    /** 执行一键排课，生成 3 套方案（可指定约束组） */
    @PostMapping("/run")
    public SchedulingService.MultiScheduleResult run(@RequestBody(required = false) RunRequest request) {
        Long groupId = request != null ? request.getGroupId() : null;
        return schedulingService.runScheduling(groupId);
    }

    /** 沿用上期排课 */
    @PostMapping("/continue")
    public SchedulingService.ScheduleResult continueSchedule() {
        return schedulingService.continueSchedule();
    }

    /** 获取 3 套方案 */
    @GetMapping("/schemes")
    public SchedulingService.MultiScheduleResult schemes() {
        return schedulingService.getSchemes();
    }

    /** 选中某套方案 */
    @PostMapping("/select")
    public SchedulingService.ScheduleResult select(@RequestBody SelectRequest request) {
        return schedulingService.selectScheme(request.getName());
    }

    /** 确认方案（落库生效） */
    @PostMapping("/confirm")
    public SchedulingService.ScheduleResult confirm(@RequestBody SelectRequest request) {
        return schedulingService.confirmScheme(request.getName());
    }

    /** AI 评估三套方案 */
    @PostMapping("/evaluate")
    public EvaluateResult evaluate(@RequestBody EvaluateRequest request) {
        String evaluation = llmService.evaluate(request.getContent());
        EvaluateResult r = new EvaluateResult();
        r.setSuccess(true);
        r.setEvaluation(evaluation);
        return r;
    }

    /** 获取当前选中方案的课表 */
    @GetMapping("/schedule")
    public SchedulingService.ScheduleResult schedule() {
        return schedulingService.getCurrentSchedule();
    }

    /** 手动调课（拖拽） */
    @PostMapping("/adjust")
    public SchedulingService.ScheduleResult adjust(@RequestBody AdjustRequest request) {
        return schedulingService.adjust(
                request.getAssignmentId(), request.getNewDayOfWeek(), request.getNewStartPeriod());
    }

    /** AI 对话调课 */
    @PostMapping("/chat-adjust")
    public SchedulingService.ScheduleResult chatAdjust(@RequestBody ChatRequest request) {
        LLMService.AdjustInstruction inst = llmService.parseAdjust(request.getMessage());
        if (inst.getError() != null) {
            return SchedulingService.ScheduleResult.error(inst.getError());
        }
        SchedulingService.ScheduleResult current = schedulingService.getCurrentSchedule();
        if (!current.isSuccess() || current.getItems() == null) {
            return SchedulingService.ScheduleResult.error("请先点击一键排课");
        }
        SchedulingService.Item target = current.getItems().stream()
                .filter(i -> match(i, inst))
                .findFirst().orElse(null);
        if (target == null) {
            String who = inst.getCourseName() != null ? inst.getCourseName() : inst.getTeacherName();
            return SchedulingService.ScheduleResult.error("未在当前课表中找到「" + who + "」对应的课程");
        }
        Integer day = inst.getNewDay();
        if (day == null || day < 1 || day > 7) {
            return SchedulingService.ScheduleResult.error("未识别目标星期，请说得更明确一些，如“调到周四”");
        }
        if (inst.getNewPeriod() != null) {
            SchedulingService.ScheduleResult r = schedulingService.adjust(target.getId(), day, inst.getNewPeriod());
            return attachSummary(r, inst.getSummary());
        }
        int[] candidates = {1, 3, 5, 7};
        for (int p : candidates) {
            SchedulingService.ScheduleResult r = schedulingService.adjust(target.getId(), day, p);
            if (r.isSuccess()) {
                return attachSummary(r, inst.getSummary());
            }
        }
        return SchedulingService.ScheduleResult.error("周" + day + " 没有找到空闲时段，请换个时间");
    }

    private boolean match(SchedulingService.Item i, LLMService.AdjustInstruction inst) {
        if (inst.getCourseName() != null && i.getCourseName() != null
                && i.getCourseName().contains(inst.getCourseName())) {
            return true;
        }
        return inst.getTeacherName() != null && i.getTeacherName() != null
                && i.getTeacherName().contains(inst.getTeacherName());
    }

    private SchedulingService.ScheduleResult attachSummary(SchedulingService.ScheduleResult r, String summary) {
        if (summary != null && r.isSuccess()) {
            r.setMessage(summary + "。" + r.getMessage());
        }
        return r;
    }

    @lombok.Data
    public static class ChatRequest {
        private String message;
    }

    @lombok.Data
    public static class RunRequest {
        private Long groupId;
    }

    @lombok.Data
    public static class AdjustRequest {
        private Long assignmentId;
        private int newDayOfWeek;
        private int newStartPeriod;
    }

    @lombok.Data
    public static class SelectRequest {
        private String name;
    }

    @lombok.Data
    public static class EvaluateRequest {
        private String content;
    }

    @lombok.Data
    public static class EvaluateResult {
        private boolean success;
        private String evaluation;
    }
}

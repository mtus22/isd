package com.course.scheduling.controller;

import com.course.scheduling.entity.ConstraintGroup;
import com.course.scheduling.entity.ConstraintRule;
import com.course.scheduling.repository.ConstraintGroupRepository;
import com.course.scheduling.repository.ConstraintRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 约束规则与约束组接口
 * 规则一条条维护，约束组把规则放进去，排课时按组内规则排课
 */
@RestController
@RequestMapping("/api/constraints")
@RequiredArgsConstructor
public class ConstraintController {

    private final ConstraintGroupRepository constraintGroupRepository;
    private final ConstraintRuleRepository constraintRuleRepository;

    // ==================== 规则 CRUD ====================

    /** 规则列表 */
    @GetMapping("/rules")
    public List<ConstraintRule> rules() {
        return constraintRuleRepository.findAll();
    }

    /** 新增/更新规则 */
    @PostMapping("/rules")
    public ConstraintRule saveRule(@RequestBody ConstraintRule rule) {
        return constraintRuleRepository.save(rule);
    }

    /** 删除规则 */
    @DeleteMapping("/rules/{id}")
    public Map<String, Object> deleteRule(@PathVariable Long id) {
        constraintRuleRepository.deleteById(id);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("success", true);
        return r;
    }

    // ==================== 约束组 CRUD ====================

    /** 约束组列表 */
    @GetMapping("/groups")
    public List<ConstraintGroup> groups() {
        return constraintGroupRepository.findAll();
    }

    /** 新增/更新约束组 */
    @PostMapping("/groups")
    public ConstraintGroup saveGroup(@RequestBody ConstraintGroup group) {
        return constraintGroupRepository.save(group);
    }

    /** 删除约束组 */
    @DeleteMapping("/groups/{id}")
    public Map<String, Object> deleteGroup(@PathVariable Long id) {
        constraintGroupRepository.deleteById(id);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("success", true);
        return r;
    }

    // ==================== 约束组管理规则 ====================

    /** 给约束组添加规则 */
    @PostMapping("/groups/{id}/rules")
    public ConstraintGroup addRules(@PathVariable Long id, @RequestBody RuleIdsRequest request) {
        ConstraintGroup group = constraintGroupRepository.findById(id).orElse(null);
        if (group == null || request.getRuleIds() == null) return null;
        for (Long ruleId : request.getRuleIds()) {
            constraintRuleRepository.findById(ruleId).ifPresent(rule -> {
                if (!group.getRules().contains(rule)) {
                    group.getRules().add(rule);
                }
            });
        }
        return constraintGroupRepository.save(group);
    }

    /** 从约束组移除规则 */
    @DeleteMapping("/groups/{id}/rules/{ruleId}")
    public ConstraintGroup removeRule(@PathVariable Long id, @PathVariable Long ruleId) {
        ConstraintGroup group = constraintGroupRepository.findById(id).orElse(null);
        if (group == null) return null;
        group.getRules().removeIf(r -> r.getId().equals(ruleId));
        return constraintGroupRepository.save(group);
    }

    @lombok.Data
    public static class RuleIdsRequest {
        private List<Long> ruleIds;
    }
}

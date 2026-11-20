package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;

/**
 * 约束规则（一条条单独维护）
 * 硬约束：必须满足（如教师时间不冲突）；软约束：尽量满足（权重可调）
 */
@Data
@Entity
@Table(name = "constraint_rule")
public class ConstraintRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 规则名称 */
    @Column(nullable = false)
    private String name;

    /** 规则代码（对应排课引擎的约束实现） */
    @Column(nullable = false, unique = true)
    private String code;

    /** 类型：硬约束 / 软约束 */
    @Column(nullable = false)
    private String type;

    /** 说明 */
    private String description;

    /** 是否启用 */
    private Boolean enabled = true;

    /** 权重（软约束用，越大越优先） */
    private Integer weight = 1;
}

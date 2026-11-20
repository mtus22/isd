package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 约束组：把若干约束规则打包成一个命名集合
 * 排课时选择约束组，引擎按组内规则（开关+权重）排课
 */
@Data
@Entity
@Table(name = "constraint_group")
public class ConstraintGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 约束组名称 */
    @Column(nullable = false)
    private String name;

    /** 描述 */
    private String description;

    /** 版本 */
    private String version;

    /** 组内包含的约束规则 */
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "constraint_group_rule",
            joinColumns = @JoinColumn(name = "group_id"),
            inverseJoinColumns = @JoinColumn(name = "rule_id"))
    private List<ConstraintRule> rules = new ArrayList<>();
}

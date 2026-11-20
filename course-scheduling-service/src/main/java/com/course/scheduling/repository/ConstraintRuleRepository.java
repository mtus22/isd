package com.course.scheduling.repository;

import com.course.scheduling.entity.ConstraintRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ConstraintRuleRepository extends JpaRepository<ConstraintRule, Long> {
}

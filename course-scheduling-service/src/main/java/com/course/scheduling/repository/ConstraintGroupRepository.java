package com.course.scheduling.repository;

import com.course.scheduling.entity.ConstraintGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ConstraintGroupRepository extends JpaRepository<ConstraintGroup, Long> {
}

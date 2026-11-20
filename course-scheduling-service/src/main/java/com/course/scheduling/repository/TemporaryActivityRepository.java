package com.course.scheduling.repository;

import com.course.scheduling.entity.TemporaryActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TemporaryActivityRepository extends JpaRepository<TemporaryActivity, Long> {
}

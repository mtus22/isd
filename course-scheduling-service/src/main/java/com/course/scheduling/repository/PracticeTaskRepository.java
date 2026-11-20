package com.course.scheduling.repository;

import com.course.scheduling.entity.PracticeTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PracticeTaskRepository extends JpaRepository<PracticeTask, Long> {
}

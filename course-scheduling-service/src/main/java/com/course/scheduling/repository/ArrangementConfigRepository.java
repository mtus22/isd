package com.course.scheduling.repository;

import com.course.scheduling.entity.ArrangementConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ArrangementConfigRepository extends JpaRepository<ArrangementConfig, Long> {
}

package com.course.scheduling.repository;

import com.course.scheduling.entity.ScheduleRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ScheduleRecordRepository extends JpaRepository<ScheduleRecord, Long> {
    List<ScheduleRecord> findByConfirmedTrue();
}

package com.course.scheduling.repository;

import com.course.scheduling.entity.ChatHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatHistoryRepository extends JpaRepository<ChatHistory, Long> {
    List<ChatHistory> findByXnAndXqOrderByIdAsc(String xn, String xq);
}

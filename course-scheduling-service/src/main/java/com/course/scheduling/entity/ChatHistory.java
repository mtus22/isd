package com.course.scheduling.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * AI 排课助手对话历史
 * 按学期（xn/xq）留存，可回溯历史的排课/调课/评估处理过程。
 */
@Data
@Entity
@Table(name = "chat_history")
public class ChatHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 学年（如 2012） */
    @Column(name = "xn")
    private String xn;

    /** 学期（0秋 1春） */
    @Column(name = "xq")
    private String xq;

    /** 角色：user / ai */
    @Column(name = "role")
    private String role;

    /** 内容 */
    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    /** 创建时间 */
    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}

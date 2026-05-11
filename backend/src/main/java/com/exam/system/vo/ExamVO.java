package com.exam.system.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ExamVO {
    private Long id;
    private String name;
    private String description;
    private Integer durationMinutes;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal totalScore;
    private BigDecimal passScore;
    private String status;
    private String paperMode;
    private Long creatorId;
    private Integer questionCount;
    private LocalDateTime createdAt;
}

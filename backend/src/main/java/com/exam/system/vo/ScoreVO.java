package com.exam.system.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ScoreVO {
    private Long id;
    private Long examId;
    private String examName;
    private Long recordId;
    private Long userId;
    private String username;
    private BigDecimal objectiveScore;
    private BigDecimal subjectiveScore;
    private BigDecimal totalScore;
    private Boolean passed;
    private Integer rankNo;
    private String status;
    private LocalDateTime updatedAt;
}

package com.exam.system.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class GradingTaskVO {
    private Long answerId;
    private Long recordId;
    private Long examId;
    private String examName;
    private Long userId;
    private String username;
    private Long questionId;
    private String stem;
    private BigDecimal maxScore;
    private String answerJson;
    private String correctAnswerJson;
    private String analysis;
    private BigDecimal score;
    private String comment;
}

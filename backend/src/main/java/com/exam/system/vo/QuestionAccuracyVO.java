package com.exam.system.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class QuestionAccuracyVO {
    private Long questionId;
    private String stem;
    private BigDecimal accuracyRate;
    private long answerCount;
}

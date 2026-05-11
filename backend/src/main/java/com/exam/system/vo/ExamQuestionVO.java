package com.exam.system.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ExamQuestionVO {
    private Long questionId;
    private String stem;
    private String type;
    private String subject;
    private String chapter;
    private String difficulty;
    private BigDecimal defaultScore;
    private BigDecimal score;
    private Integer sortOrder;
}

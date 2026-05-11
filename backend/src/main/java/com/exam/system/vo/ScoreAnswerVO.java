package com.exam.system.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class ScoreAnswerVO {
    private Long questionId;
    private Integer sortOrder;
    private String stem;
    private String type;
    private String subject;
    private String chapter;
    private String difficulty;
    private BigDecimal maxScore;
    private BigDecimal score;
    private String answerJson;
    private String correctAnswerJson;
    private String analysis;
    private String gradeStatus;
    private String comment;
    private List<QuestionOptionVO> options = new ArrayList<>();
}

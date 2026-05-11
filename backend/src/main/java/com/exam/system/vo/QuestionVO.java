package com.exam.system.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class QuestionVO {
    private Long id;
    private String stem;
    private String type;
    private String subject;
    private String chapter;
    private String difficulty;
    private BigDecimal score;
    private String analysis;
    private String answerJson;
    private String tagsJson;
    private String bankType;
    private Long creatorId;
    private Boolean editable;
    private LocalDateTime createdAt;
    private List<QuestionOptionVO> options = new ArrayList<>();
}

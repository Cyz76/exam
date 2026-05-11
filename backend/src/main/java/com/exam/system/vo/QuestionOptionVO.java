package com.exam.system.vo;

import lombok.Data;

@Data
public class QuestionOptionVO {
    private Long id;
    private Long questionId;
    private String label;
    private String content;
    private Integer sortOrder;
    private Boolean correct;
}

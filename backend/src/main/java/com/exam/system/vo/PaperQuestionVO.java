package com.exam.system.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class PaperQuestionVO {
    private Long questionId;
    private String stem;
    private String type;
    private BigDecimal score;
    private Integer sortOrder;
    private List<PaperOptionVO> options = new ArrayList<>();
    private String savedAnswerJson;
}

package com.exam.system.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class QuestionRequest {
    @NotBlank(message = "题干不能为空")
    private String stem;

    @NotBlank(message = "题型不能为空")
    private String type;

    @NotBlank(message = "学科不能为空")
    private String subject;

    private String chapter;
    private String difficulty = "MEDIUM";

    @NotNull(message = "分值不能为空")
    @DecimalMin(value = "0.1", message = "分值必须大于 0")
    private BigDecimal score;

    private String analysis;
    private String answerJson;
    private String tagsJson;
    private String bankType;

    @Valid
    private List<QuestionOptionRequest> options = new ArrayList<>();
}

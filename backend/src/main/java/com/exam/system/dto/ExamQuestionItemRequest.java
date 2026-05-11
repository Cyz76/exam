package com.exam.system.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ExamQuestionItemRequest {
    @NotNull(message = "题目 ID 不能为空")
    private Long questionId;

    @NotNull(message = "分值不能为空")
    @DecimalMin(value = "0.1", message = "分值必须大于 0")
    private BigDecimal score;

    private Integer sortOrder = 0;
}

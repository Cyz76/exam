package com.exam.system.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ManualGradeRequest {
    @NotNull(message = "得分不能为空")
    @DecimalMin(value = "0", message = "得分不能小于 0")
    private BigDecimal score;
    private String comment;
}

package com.exam.system.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ExamRequest {
    @NotBlank(message = "考试名称不能为空")
    private String name;
    private String description;

    @NotNull(message = "考试时长不能为空")
    @Min(value = 1, message = "考试时长必须大于 0")
    private Integer durationMinutes;

    @NotNull(message = "开始时间不能为空")
    private LocalDateTime startTime;

    @NotNull(message = "结束时间不能为空")
    private LocalDateTime endTime;

    @DecimalMin(value = "0", message = "总分不能小于 0")
    private BigDecimal totalScore = BigDecimal.ZERO;

    @DecimalMin(value = "0", message = "及格分不能小于 0")
    private BigDecimal passScore = BigDecimal.ZERO;

    private String paperMode = "MANUAL";
}

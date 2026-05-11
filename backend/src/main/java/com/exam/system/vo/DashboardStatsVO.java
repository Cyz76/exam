package com.exam.system.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DashboardStatsVO {
    private long userCount;
    private long examCount;
    private long activeExamCount;
    private long questionCount;
    private BigDecimal averageScore;
}

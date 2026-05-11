package com.exam.system.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class ExamStatsVO {
    private Long examId;
    private String examName;
    private long participantCount;
    private BigDecimal averageScore;
    private BigDecimal passRate;
    private List<QuestionAccuracyVO> questionAccuracy = new ArrayList<>();
}

package com.exam.system.dto;

import com.exam.system.enums.PaperDifficultyMode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class ExamAutoGenerateRequest {

    @NotBlank(message = "课程不能为空")
    private String subject;

    private String bankType;

    private String difficultyMode = PaperDifficultyMode.BALANCED.name();

    private List<String> chapters = new ArrayList<>();

    @Min(value = 0, message = "单选题数量不能小于 0")
    private Integer singleCount = 0;

    @DecimalMin(value = "0", message = "单选题分值不能小于 0")
    private BigDecimal singleScore = BigDecimal.ZERO;

    @Min(value = 0, message = "多选题数量不能小于 0")
    private Integer multipleCount = 0;

    @DecimalMin(value = "0", message = "多选题分值不能小于 0")
    private BigDecimal multipleScore = BigDecimal.ZERO;

    @Min(value = 0, message = "判断题数量不能小于 0")
    private Integer judgeCount = 0;

    @DecimalMin(value = "0", message = "判断题分值不能小于 0")
    private BigDecimal judgeScore = BigDecimal.ZERO;

    @Min(value = 0, message = "填空题数量不能小于 0")
    private Integer fillBlankCount = 0;

    @DecimalMin(value = "0", message = "填空题分值不能小于 0")
    private BigDecimal fillBlankScore = BigDecimal.ZERO;

    @Min(value = 0, message = "简答题数量不能小于 0")
    private Integer shortAnswerCount = 0;

    @DecimalMin(value = "0", message = "简答题分值不能小于 0")
    private BigDecimal shortAnswerScore = BigDecimal.ZERO;

    public int totalCount() {
        return safe(singleCount)
                + safe(multipleCount)
                + safe(judgeCount)
                + safe(fillBlankCount)
                + safe(shortAnswerCount);
    }

    public BigDecimal totalScore() {
        return score(singleCount, singleScore)
                .add(score(multipleCount, multipleScore))
                .add(score(judgeCount, judgeScore))
                .add(score(fillBlankCount, fillBlankScore))
                .add(score(shortAnswerCount, shortAnswerScore));
    }

    private int safe(Integer value) {
        return value == null ? 0 : value;
    }

    private BigDecimal score(Integer count, BigDecimal score) {
        BigDecimal safeScore = score == null ? BigDecimal.ZERO : score;
        return safeScore.multiply(BigDecimal.valueOf(safe(count)));
    }
}

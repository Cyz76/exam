package com.exam.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("exam_scores")
public class ExamScore {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long examId;
    private Long recordId;
    private Long userId;
    private BigDecimal objectiveScore;
    private BigDecimal subjectiveScore;
    private BigDecimal totalScore;
    private Boolean passed;
    private Integer rankNo;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

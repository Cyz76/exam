package com.exam.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("exam_answers")
public class ExamAnswer {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long recordId;
    private Long examId;
    private Long userId;
    private Long questionId;
    private String answerJson;
    private BigDecimal score;
    private String gradeStatus;
    private String comment;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

package com.exam.system.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ExamRecordVO {
    private Long id;
    private Long examId;
    private Long userId;
    private LocalDateTime startTime;
    private LocalDateTime submitTime;
    private String status;
    private Integer durationSeconds;
}

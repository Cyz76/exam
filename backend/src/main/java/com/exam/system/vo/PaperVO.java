package com.exam.system.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class PaperVO {
    private Long examId;
    private Long recordId;
    private String examName;
    private Integer durationMinutes;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime recordStartTime;
    private String recordStatus;
    private List<PaperQuestionVO> questions = new ArrayList<>();
}

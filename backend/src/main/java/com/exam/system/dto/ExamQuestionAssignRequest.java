package com.exam.system.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class ExamQuestionAssignRequest {
    @Valid
    @NotEmpty(message = "考试题目不能为空")
    private List<ExamQuestionItemRequest> questions;
}

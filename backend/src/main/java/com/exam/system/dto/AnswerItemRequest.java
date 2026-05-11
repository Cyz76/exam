package com.exam.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AnswerItemRequest {
    @NotNull(message = "题目 ID 不能为空")
    private Long questionId;
    private String answerJson;
}

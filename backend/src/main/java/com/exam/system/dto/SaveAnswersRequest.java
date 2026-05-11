package com.exam.system.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class SaveAnswersRequest {
    @Valid
    @NotEmpty(message = "答案不能为空")
    private List<AnswerItemRequest> answers;
}

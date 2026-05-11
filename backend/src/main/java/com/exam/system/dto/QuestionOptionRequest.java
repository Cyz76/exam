package com.exam.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class QuestionOptionRequest {
    @NotBlank(message = "选项标识不能为空")
    private String label;

    @NotBlank(message = "选项内容不能为空")
    private String content;

    private Integer sortOrder = 0;
    private Boolean correct = false;
}

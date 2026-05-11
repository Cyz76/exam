package com.exam.system.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class QuestionSubjectCategoryVO {
    private String subject;
    private long count;
    private List<QuestionChapterCategoryVO> chapters = new ArrayList<>();
}

package com.exam.system.service;

import com.exam.system.common.PageResult;
import com.exam.system.dto.PageQuery;
import com.exam.system.dto.QuestionImportRequest;
import com.exam.system.dto.QuestionRequest;
import com.exam.system.vo.QuestionSubjectCategoryVO;
import com.exam.system.vo.QuestionVO;

import java.util.List;

public interface QuestionService {
    QuestionVO create(QuestionRequest request);

    QuestionVO update(Long id, QuestionRequest request);

    void delete(Long id);

    PageResult<QuestionVO> page(PageQuery query, String type, String subject, String chapter, String difficulty, String bankType);

    List<QuestionVO> importJson(QuestionImportRequest request);

    QuestionVO getById(Long id);

    List<QuestionSubjectCategoryVO> categories(String bankType);
}

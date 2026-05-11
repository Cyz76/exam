package com.exam.system.service;

import com.exam.system.common.PageResult;
import com.exam.system.dto.ExamAutoGenerateRequest;
import com.exam.system.dto.ExamQuestionAssignRequest;
import com.exam.system.dto.ExamRequest;
import com.exam.system.dto.PageQuery;
import com.exam.system.vo.ExamQuestionVO;
import com.exam.system.vo.ExamVO;

import java.util.List;

public interface ExamService {
    ExamVO create(ExamRequest request);

    ExamVO update(Long id, ExamRequest request);

    void assignQuestions(Long examId, ExamQuestionAssignRequest request);

    ExamVO autoGenerateQuestions(Long examId, ExamAutoGenerateRequest request);

    ExamVO publish(Long examId);

    PageResult<ExamVO> page(PageQuery query, String status);

    ExamVO getById(Long id);

    List<ExamQuestionVO> listQuestions(Long examId);
}

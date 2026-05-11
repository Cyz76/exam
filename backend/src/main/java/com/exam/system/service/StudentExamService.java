package com.exam.system.service;

import com.exam.system.dto.SaveAnswersRequest;
import com.exam.system.vo.ExamRecordVO;
import com.exam.system.vo.ExamVO;
import com.exam.system.vo.PaperVO;
import com.exam.system.vo.ScoreVO;

import java.util.List;

public interface StudentExamService {
    List<ExamVO> availableExams();

    ExamRecordVO start(Long examId);

    PaperVO getPaper(Long recordId);

    void saveAnswers(Long recordId, SaveAnswersRequest request);

    ScoreVO submit(Long recordId);
}

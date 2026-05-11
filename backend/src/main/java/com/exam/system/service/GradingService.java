package com.exam.system.service;

import com.exam.system.dto.ManualGradeRequest;
import com.exam.system.vo.GradingTaskVO;
import com.exam.system.vo.ScoreVO;

import java.util.List;

public interface GradingService {
    List<GradingTaskVO> tasks();

    void gradeAnswer(Long answerId, ManualGradeRequest request);

    ScoreVO completeRecord(Long recordId);
}

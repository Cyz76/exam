package com.exam.system.service;

import com.exam.system.vo.ScoreVO;
import com.exam.system.vo.ScoreDetailVO;

import java.util.List;

public interface ScoreService {
    List<ScoreVO> myScores();

    ScoreDetailVO getByRecordId(Long recordId);
}

package com.exam.system.service;

import com.exam.system.vo.DashboardStatsVO;
import com.exam.system.vo.ExamStatsVO;

public interface StatsService {
    DashboardStatsVO dashboard();

    ExamStatsVO examStats(Long examId);
}

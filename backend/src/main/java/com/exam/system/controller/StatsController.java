package com.exam.system.controller;

import com.exam.system.common.Result;
import com.exam.system.service.StatsService;
import com.exam.system.vo.DashboardStatsVO;
import com.exam.system.vo.ExamStatsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/stats")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
public class StatsController {

    private final StatsService statsService;

    @GetMapping("/dashboard")
    public Result<DashboardStatsVO> dashboard() {
        return Result.ok(statsService.dashboard());
    }

    @GetMapping("/exams/{examId}")
    public Result<ExamStatsVO> examStats(@PathVariable Long examId) {
        return Result.ok(statsService.examStats(examId));
    }
}

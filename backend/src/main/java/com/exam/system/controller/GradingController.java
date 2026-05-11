package com.exam.system.controller;

import com.exam.system.common.Result;
import com.exam.system.dto.ManualGradeRequest;
import com.exam.system.service.GradingService;
import com.exam.system.vo.GradingTaskVO;
import com.exam.system.vo.ScoreVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/grading")
@RequiredArgsConstructor
@PreAuthorize("hasRole('TEACHER')")
public class GradingController {

    private final GradingService gradingService;

    @GetMapping("/tasks")
    public Result<List<GradingTaskVO>> tasks() {
        return Result.ok(gradingService.tasks());
    }

    @PutMapping("/answers/{answerId}")
    public Result<Void> gradeAnswer(@PathVariable Long answerId, @Valid @RequestBody ManualGradeRequest request) {
        gradingService.gradeAnswer(answerId, request);
        return Result.ok();
    }

    @PostMapping("/records/{recordId}/complete")
    public Result<ScoreVO> complete(@PathVariable Long recordId) {
        return Result.ok(gradingService.completeRecord(recordId));
    }
}

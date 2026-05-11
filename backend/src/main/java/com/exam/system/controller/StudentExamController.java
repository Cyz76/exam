package com.exam.system.controller;

import com.exam.system.common.Result;
import com.exam.system.dto.SaveAnswersRequest;
import com.exam.system.service.StudentExamService;
import com.exam.system.vo.ExamRecordVO;
import com.exam.system.vo.ExamVO;
import com.exam.system.vo.PaperVO;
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
@RequestMapping("/student")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class StudentExamController {

    private final StudentExamService studentExamService;

    @GetMapping("/exams/available")
    public Result<List<ExamVO>> availableExams() {
        return Result.ok(studentExamService.availableExams());
    }

    @PostMapping("/exams/{examId}/start")
    public Result<ExamRecordVO> start(@PathVariable Long examId) {
        return Result.ok(studentExamService.start(examId));
    }

    @GetMapping("/records/{recordId}/paper")
    public Result<PaperVO> paper(@PathVariable Long recordId) {
        return Result.ok(studentExamService.getPaper(recordId));
    }

    @PutMapping("/records/{recordId}/answers")
    public Result<Void> saveAnswers(@PathVariable Long recordId, @Valid @RequestBody SaveAnswersRequest request) {
        studentExamService.saveAnswers(recordId, request);
        return Result.ok();
    }

    @PostMapping("/records/{recordId}/submit")
    public Result<ScoreVO> submit(@PathVariable Long recordId) {
        return Result.ok(studentExamService.submit(recordId));
    }
}

package com.exam.system.controller;

import com.exam.system.common.PageResult;
import com.exam.system.common.Result;
import com.exam.system.dto.ExamAutoGenerateRequest;
import com.exam.system.dto.ExamQuestionAssignRequest;
import com.exam.system.dto.ExamRequest;
import com.exam.system.dto.PageQuery;
import com.exam.system.service.ExamService;
import com.exam.system.vo.ExamQuestionVO;
import com.exam.system.vo.ExamVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/exams")
@RequiredArgsConstructor
public class ExamController {

    private final ExamService examService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<ExamVO> create(@Valid @RequestBody ExamRequest request) {
        return Result.ok(examService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<ExamVO> update(@PathVariable Long id, @Valid @RequestBody ExamRequest request) {
        return Result.ok(examService.update(id, request));
    }

    @PostMapping("/{id}/questions")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<Void> assignQuestions(@PathVariable Long id, @Valid @RequestBody ExamQuestionAssignRequest request) {
        examService.assignQuestions(id, request);
        return Result.ok();
    }

    @PostMapping("/{id}/auto-generate")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<ExamVO> autoGenerateQuestions(@PathVariable Long id, @Valid @RequestBody ExamAutoGenerateRequest request) {
        return Result.ok(examService.autoGenerateQuestions(id, request));
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<ExamVO> publish(@PathVariable Long id) {
        return Result.ok(examService.publish(id));
    }

    @GetMapping("/page")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<PageResult<ExamVO>> page(@Valid PageQuery query, @RequestParam(required = false) String status) {
        return Result.ok(examService.page(query, status));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<ExamVO> get(@PathVariable Long id) {
        return Result.ok(examService.getById(id));
    }

    @GetMapping("/{id}/questions")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<List<ExamQuestionVO>> questions(@PathVariable Long id) {
        return Result.ok(examService.listQuestions(id));
    }
}

package com.exam.system.controller;

import com.exam.system.common.PageResult;
import com.exam.system.common.Result;
import com.exam.system.dto.PageQuery;
import com.exam.system.dto.QuestionImportRequest;
import com.exam.system.dto.QuestionRequest;
import com.exam.system.service.QuestionService;
import com.exam.system.vo.QuestionSubjectCategoryVO;
import com.exam.system.vo.QuestionVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<QuestionVO> create(@Valid @RequestBody QuestionRequest request) {
        return Result.ok(questionService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<QuestionVO> update(@PathVariable Long id, @Valid @RequestBody QuestionRequest request) {
        return Result.ok(questionService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<Void> delete(@PathVariable Long id) {
        questionService.delete(id);
        return Result.ok();
    }

    @GetMapping("/page")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<PageResult<QuestionVO>> page(@Valid PageQuery query,
                                               @RequestParam(required = false) String type,
                                               @RequestParam(required = false) String subject,
                                               @RequestParam(required = false) String chapter,
                                               @RequestParam(required = false) String difficulty,
                                               @RequestParam(required = false) String bankType) {
        return Result.ok(questionService.page(query, type, subject, chapter, difficulty, bankType));
    }

    @GetMapping("/categories")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<List<QuestionSubjectCategoryVO>> categories(@RequestParam(required = false) String bankType) {
        return Result.ok(questionService.categories(bankType));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<QuestionVO> get(@PathVariable Long id) {
        return Result.ok(questionService.getById(id));
    }

    @PostMapping("/import-json")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<List<QuestionVO>> importJson(@Valid @RequestBody QuestionImportRequest request) {
        return Result.ok(questionService.importJson(request));
    }
}

package com.exam.system.controller;

import com.exam.system.common.Result;
import com.exam.system.service.ScoreService;
import com.exam.system.vo.ScoreDetailVO;
import com.exam.system.vo.ScoreVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/scores")
@RequiredArgsConstructor
public class ScoreController {

    private final ScoreService scoreService;

    @GetMapping("/my")
    public Result<List<ScoreVO>> myScores() {
        return Result.ok(scoreService.myScores());
    }

    @GetMapping("/{recordId}")
    public Result<ScoreDetailVO> getByRecord(@PathVariable Long recordId) {
        return Result.ok(scoreService.getByRecordId(recordId));
    }
}

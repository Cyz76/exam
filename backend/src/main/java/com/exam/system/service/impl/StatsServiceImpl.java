package com.exam.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.system.entity.*;
import com.exam.system.enums.ExamStatus;
import com.exam.system.mapper.*;
import com.exam.system.service.StatsService;
import com.exam.system.vo.DashboardStatsVO;
import com.exam.system.vo.ExamStatsVO;
import com.exam.system.vo.QuestionAccuracyVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private final UserMapper userMapper;
    private final ExamMapper examMapper;
    private final QuestionMapper questionMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final ExamAnswerMapper answerMapper;
    private final ExamScoreMapper scoreMapper;

    @Override
    public DashboardStatsVO dashboard() {
        LocalDateTime now = LocalDateTime.now();
        DashboardStatsVO vo = new DashboardStatsVO();
        vo.setUserCount(userMapper.selectCount(null));
        vo.setExamCount(examMapper.selectCount(null));
        vo.setQuestionCount(questionMapper.selectCount(null));
        vo.setActiveExamCount(examMapper.selectCount(new LambdaQueryWrapper<Exam>()
                .eq(Exam::getStatus, ExamStatus.PUBLISHED.name())
                .le(Exam::getStartTime, now)
                .ge(Exam::getEndTime, now)));
        List<ExamScore> scores = scoreMapper.selectList(null);
        vo.setAverageScore(avg(scores.stream().map(ExamScore::getTotalScore).toList()));
        return vo;
    }

    @Override
    public ExamStatsVO examStats(Long examId) {
        Exam exam = examMapper.selectById(examId);
        ExamStatsVO vo = new ExamStatsVO();
        vo.setExamId(examId);
        vo.setExamName(exam == null ? null : exam.getName());
        List<ExamScore> scores = scoreMapper.selectList(new LambdaQueryWrapper<ExamScore>().eq(ExamScore::getExamId, examId));
        vo.setParticipantCount(scores.size());
        vo.setAverageScore(avg(scores.stream().map(ExamScore::getTotalScore).toList()));
        long passed = scores.stream().filter(score -> Boolean.TRUE.equals(score.getPassed())).count();
        vo.setPassRate(scores.isEmpty() ? BigDecimal.ZERO : BigDecimal.valueOf(passed * 100.0 / scores.size()).setScale(2, RoundingMode.HALF_UP));
        List<QuestionAccuracyVO> questionAccuracy = examQuestionMapper.selectList(new LambdaQueryWrapper<ExamQuestion>()
                        .eq(ExamQuestion::getExamId, examId)
                        .orderByAsc(ExamQuestion::getSortOrder))
                .stream()
                .map(this::questionAccuracy)
                .toList();
        vo.setQuestionAccuracy(questionAccuracy);
        return vo;
    }

    private QuestionAccuracyVO questionAccuracy(ExamQuestion examQuestion) {
        Question question = questionMapper.selectById(examQuestion.getQuestionId());
        List<ExamAnswer> answers = answerMapper.selectList(new LambdaQueryWrapper<ExamAnswer>()
                .eq(ExamAnswer::getExamId, examQuestion.getExamId())
                .eq(ExamAnswer::getQuestionId, examQuestion.getQuestionId()));
        BigDecimal fullScore = examQuestion.getScore() == null ? BigDecimal.ZERO : examQuestion.getScore();
        BigDecimal totalScore = answers.stream()
                .map(answer -> answer.getScore() == null ? BigDecimal.ZERO : answer.getScore())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal maxTotalScore = fullScore.multiply(BigDecimal.valueOf(answers.size()));
        BigDecimal scoreRate = BigDecimal.ZERO;
        if (maxTotalScore.compareTo(BigDecimal.ZERO) > 0) {
            scoreRate = totalScore.multiply(BigDecimal.valueOf(100)).divide(maxTotalScore, 2, RoundingMode.HALF_UP);
            if (scoreRate.compareTo(BigDecimal.valueOf(100)) > 0) {
                scoreRate = BigDecimal.valueOf(100);
            }
        }
        QuestionAccuracyVO vo = new QuestionAccuracyVO();
        vo.setQuestionId(examQuestion.getQuestionId());
        vo.setStem(question == null ? null : question.getStem());
        vo.setAnswerCount(answers.size());
        vo.setAccuracyRate(scoreRate);
        return vo;
    }

    private BigDecimal avg(List<BigDecimal> values) {
        if (values.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return total.divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP);
    }
}

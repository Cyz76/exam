package com.exam.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.system.entity.*;
import com.exam.system.exception.BusinessException;
import com.exam.system.exception.ErrorCode;
import com.exam.system.mapper.ExamMapper;
import com.exam.system.mapper.ExamAnswerMapper;
import com.exam.system.mapper.ExamQuestionMapper;
import com.exam.system.mapper.ExamScoreMapper;
import com.exam.system.mapper.QuestionMapper;
import com.exam.system.mapper.QuestionOptionMapper;
import com.exam.system.mapper.UserMapper;
import com.exam.system.service.ScoreService;
import com.exam.system.utils.SecurityUtils;
import com.exam.system.vo.QuestionOptionVO;
import com.exam.system.vo.ScoreAnswerVO;
import com.exam.system.vo.ScoreDetailVO;
import com.exam.system.vo.ScoreVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ScoreServiceImpl implements ScoreService {

    private final ExamScoreMapper scoreMapper;
    private final ExamMapper examMapper;
    private final UserMapper userMapper;
    private final ExamAnswerMapper answerMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper optionMapper;

    @Override
    public List<ScoreVO> myScores() {
        Long userId = SecurityUtils.currentUserId();
        return scoreMapper.selectList(new LambdaQueryWrapper<ExamScore>()
                        .eq(ExamScore::getUserId, userId)
                        .orderByDesc(ExamScore::getUpdatedAt))
                .stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    public ScoreDetailVO getByRecordId(Long recordId) {
        ExamScore score = scoreMapper.selectOne(new LambdaQueryWrapper<ExamScore>().eq(ExamScore::getRecordId, recordId));
        if (score == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "成绩不存在");
        }
        if (!score.getUserId().equals(SecurityUtils.currentUserId()) && !SecurityUtils.hasAnyRole("ADMIN", "TEACHER")) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "不能查看他人成绩");
        }
        return toDetailVO(score);
    }

    private ScoreDetailVO toDetailVO(ExamScore score) {
        ScoreVO summary = toVO(score);
        ScoreDetailVO vo = new ScoreDetailVO();
        vo.setId(summary.getId());
        vo.setExamId(summary.getExamId());
        vo.setExamName(summary.getExamName());
        vo.setRecordId(summary.getRecordId());
        vo.setUserId(summary.getUserId());
        vo.setUsername(summary.getUsername());
        vo.setObjectiveScore(summary.getObjectiveScore());
        vo.setSubjectiveScore(summary.getSubjectiveScore());
        vo.setTotalScore(summary.getTotalScore());
        vo.setPassed(summary.getPassed());
        vo.setRankNo(summary.getRankNo());
        vo.setStatus(summary.getStatus());
        vo.setUpdatedAt(summary.getUpdatedAt());

        Map<Long, ExamAnswer> answerMap = new HashMap<>();
        answerMapper.selectList(new LambdaQueryWrapper<ExamAnswer>().eq(ExamAnswer::getRecordId, score.getRecordId()))
                .forEach(answer -> answerMap.put(answer.getQuestionId(), answer));

        List<ScoreAnswerVO> answers = examQuestionMapper.selectList(new LambdaQueryWrapper<ExamQuestion>()
                        .eq(ExamQuestion::getExamId, score.getExamId())
                        .orderByAsc(ExamQuestion::getSortOrder))
                .stream()
                .map(examQuestion -> toAnswerVO(examQuestion, answerMap.get(examQuestion.getQuestionId())))
                .sorted(Comparator.comparing(ScoreAnswerVO::getSortOrder, Comparator.nullsLast(Integer::compareTo)))
                .toList();
        vo.setAnswers(answers);
        return vo;
    }

    private ScoreAnswerVO toAnswerVO(ExamQuestion examQuestion, ExamAnswer answer) {
        Question question = questionMapper.selectById(examQuestion.getQuestionId());
        ScoreAnswerVO vo = new ScoreAnswerVO();
        vo.setQuestionId(examQuestion.getQuestionId());
        vo.setSortOrder(examQuestion.getSortOrder());
        vo.setMaxScore(examQuestion.getScore());
        vo.setScore(answer == null || answer.getScore() == null ? BigDecimal.ZERO : answer.getScore());
        vo.setAnswerJson(answer == null ? "[]" : answer.getAnswerJson());
        vo.setGradeStatus(answer == null ? null : answer.getGradeStatus());
        vo.setComment(answer == null ? null : answer.getComment());
        if (question != null) {
            vo.setStem(question.getStem());
            vo.setType(question.getType());
            vo.setSubject(question.getSubject());
            vo.setChapter(question.getChapter());
            vo.setDifficulty(question.getDifficulty());
            vo.setCorrectAnswerJson(question.getAnswerJson());
            vo.setAnalysis(question.getAnalysis());
            vo.setOptions(optionMapper.selectList(new LambdaQueryWrapper<QuestionOption>()
                            .eq(QuestionOption::getQuestionId, question.getId())
                            .orderByAsc(QuestionOption::getSortOrder))
                    .stream()
                    .map(this::toOptionVO)
                    .toList());
        }
        return vo;
    }

    private QuestionOptionVO toOptionVO(QuestionOption option) {
        QuestionOptionVO vo = new QuestionOptionVO();
        vo.setId(option.getId());
        vo.setQuestionId(option.getQuestionId());
        vo.setLabel(option.getLabel());
        vo.setContent(option.getContent());
        vo.setSortOrder(option.getSortOrder());
        vo.setCorrect(option.getCorrect());
        return vo;
    }

    private ScoreVO toVO(ExamScore score) {
        Exam exam = examMapper.selectById(score.getExamId());
        User user = userMapper.selectById(score.getUserId());
        ScoreVO vo = new ScoreVO();
        vo.setId(score.getId());
        vo.setExamId(score.getExamId());
        vo.setExamName(exam == null ? null : exam.getName());
        vo.setRecordId(score.getRecordId());
        vo.setUserId(score.getUserId());
        vo.setUsername(user == null ? null : user.getUsername());
        vo.setObjectiveScore(score.getObjectiveScore());
        vo.setSubjectiveScore(score.getSubjectiveScore());
        vo.setTotalScore(score.getTotalScore());
        vo.setPassed(score.getPassed());
        vo.setRankNo(score.getRankNo());
        vo.setStatus(score.getStatus());
        vo.setUpdatedAt(score.getUpdatedAt());
        return vo;
    }
}

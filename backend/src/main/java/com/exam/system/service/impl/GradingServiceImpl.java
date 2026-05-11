package com.exam.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.system.dto.ManualGradeRequest;
import com.exam.system.entity.*;
import com.exam.system.enums.GradeStatus;
import com.exam.system.enums.QuestionType;
import com.exam.system.enums.RecordStatus;
import com.exam.system.exception.BusinessException;
import com.exam.system.exception.ErrorCode;
import com.exam.system.mapper.*;
import com.exam.system.service.GradingService;
import com.exam.system.vo.GradingTaskVO;
import com.exam.system.vo.ScoreVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GradingServiceImpl implements GradingService {

    private final ExamAnswerMapper answerMapper;
    private final ExamRecordMapper recordMapper;
    private final ExamMapper examMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final QuestionMapper questionMapper;
    private final UserMapper userMapper;
    private final ExamScoreMapper scoreMapper;

    @Override
    @Transactional
    public List<GradingTaskVO> tasks() {
        cleanupInvalidPendingAnswers();
        completeReadySubmittedRecords();
        return answerMapper.selectList(new LambdaQueryWrapper<ExamAnswer>()
                        .eq(ExamAnswer::getGradeStatus, GradeStatus.PENDING_MANUAL.name())
                        .orderByAsc(ExamAnswer::getCreatedAt))
                .stream()
                .filter(answer -> {
                    ExamRecord record = recordMapper.selectById(answer.getRecordId());
                    return record != null && RecordStatus.SUBMITTED.name().equals(record.getStatus());
                })
                .map(this::toTaskVO)
                .toList();
    }

    private void cleanupInvalidPendingAnswers() {
        answerMapper.selectList(new LambdaQueryWrapper<ExamAnswer>()
                        .eq(ExamAnswer::getGradeStatus, GradeStatus.PENDING_MANUAL.name()))
                .forEach(answer -> {
                    ExamRecord record = recordMapper.selectById(answer.getRecordId());
                    Question question = questionMapper.selectById(answer.getQuestionId());
                    ExamQuestion examQuestion = examQuestionMapper.selectOne(new LambdaQueryWrapper<ExamQuestion>()
                            .eq(ExamQuestion::getExamId, answer.getExamId())
                            .eq(ExamQuestion::getQuestionId, answer.getQuestionId())
                            .last("LIMIT 1"));
                    if (record == null
                            || question == null
                            || examQuestion == null
                            || !QuestionType.SHORT_ANSWER.name().equals(question.getType())) {
                        answerMapper.deleteById(answer.getId());
                    }
                });
    }

    @Override
    @Transactional
    public void gradeAnswer(Long answerId, ManualGradeRequest request) {
        ExamAnswer answer = requireAnswer(answerId);
        ExamRecord record = recordMapper.selectById(answer.getRecordId());
        if (record == null || !RecordStatus.SUBMITTED.name().equals(record.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "该答卷不在待阅卷状态");
        }
        Question question = questionMapper.selectById(answer.getQuestionId());
        if (question == null || !QuestionType.SHORT_ANSWER.name().equals(question.getType())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "仅简答题支持人工阅卷");
        }
        BigDecimal maxScore = maxScore(answer.getExamId(), answer.getQuestionId());
        if (request.getScore().compareTo(maxScore) > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "得分不能超过题目分值");
        }
        answer.setScore(request.getScore());
        answer.setComment(request.getComment());
        answer.setGradeStatus(GradeStatus.FINISHED.name());
        answerMapper.updateById(answer);
        completeRecordIfReady(record);
    }

    @Override
    @Transactional
    public ScoreVO completeRecord(Long recordId) {
        ExamRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "考试记录不存在");
        }
        return completeRecordInternal(record);
    }

    private void completeRecordIfReady(ExamRecord record) {
        if (!hasPendingManual(record.getId())) {
            completeRecordInternal(record);
        }
    }

    private void completeReadySubmittedRecords() {
        recordMapper.selectList(new LambdaQueryWrapper<ExamRecord>()
                        .eq(ExamRecord::getStatus, RecordStatus.SUBMITTED.name()))
                .stream()
                .filter(record -> !hasPendingManual(record.getId()))
                .forEach(this::completeRecordInternal);
    }

    private boolean hasPendingManual(Long recordId) {
        Long pendingCount = answerMapper.selectCount(new LambdaQueryWrapper<ExamAnswer>()
                .eq(ExamAnswer::getRecordId, recordId)
                .eq(ExamAnswer::getGradeStatus, GradeStatus.PENDING_MANUAL.name()));
        return pendingCount > 0;
    }

    private ScoreVO completeRecordInternal(ExamRecord record) {
        List<ExamAnswer> answers = answerMapper.selectList(new LambdaQueryWrapper<ExamAnswer>().eq(ExamAnswer::getRecordId, record.getId()));
        boolean hasPending = answers.stream().anyMatch(answer -> GradeStatus.PENDING_MANUAL.name().equals(answer.getGradeStatus()));
        if (hasPending) {
            throw new BusinessException(ErrorCode.CONFLICT, "仍有主观题未完成阅卷");
        }
        BigDecimal objective = BigDecimal.ZERO;
        BigDecimal subjective = BigDecimal.ZERO;
        for (ExamAnswer answer : answers) {
            Question question = questionMapper.selectById(answer.getQuestionId());
            BigDecimal answerScore = answer.getScore() == null ? BigDecimal.ZERO : answer.getScore();
            if (question != null && QuestionType.SHORT_ANSWER.name().equals(question.getType())) {
                subjective = subjective.add(answerScore);
            } else {
                objective = objective.add(answerScore);
            }
        }
        Exam exam = examMapper.selectById(record.getExamId());
        BigDecimal total = objective.add(subjective);
        ExamScore score = scoreMapper.selectOne(new LambdaQueryWrapper<ExamScore>().eq(ExamScore::getRecordId, record.getId()));
        if (score == null) {
            score = new ExamScore();
            score.setExamId(record.getExamId());
            score.setRecordId(record.getId());
            score.setUserId(record.getUserId());
        }
        score.setObjectiveScore(objective);
        score.setSubjectiveScore(subjective);
        score.setTotalScore(total);
        score.setPassed(exam != null && total.compareTo(exam.getPassScore()) >= 0);
        score.setStatus(GradeStatus.FINISHED.name());
        if (score.getId() == null) {
            scoreMapper.insert(score);
        } else {
            scoreMapper.updateById(score);
        }
        record.setStatus(RecordStatus.GRADED.name());
        recordMapper.updateById(record);
        return toScoreVO(score);
    }

    private GradingTaskVO toTaskVO(ExamAnswer answer) {
        Exam exam = examMapper.selectById(answer.getExamId());
        User user = userMapper.selectById(answer.getUserId());
        Question question = questionMapper.selectById(answer.getQuestionId());
        GradingTaskVO vo = new GradingTaskVO();
        vo.setAnswerId(answer.getId());
        vo.setRecordId(answer.getRecordId());
        vo.setExamId(answer.getExamId());
        vo.setExamName(exam == null ? null : exam.getName());
        vo.setUserId(answer.getUserId());
        vo.setUsername(user == null ? null : user.getUsername());
        vo.setQuestionId(answer.getQuestionId());
        vo.setStem(question == null ? null : question.getStem());
        vo.setMaxScore(maxScore(answer.getExamId(), answer.getQuestionId()));
        vo.setAnswerJson(answer.getAnswerJson());
        vo.setCorrectAnswerJson(question == null ? null : question.getAnswerJson());
        vo.setAnalysis(question == null ? null : question.getAnalysis());
        vo.setScore(answer.getScore());
        vo.setComment(answer.getComment());
        return vo;
    }

    private BigDecimal maxScore(Long examId, Long questionId) {
        ExamQuestion examQuestion = examQuestionMapper.selectOne(new LambdaQueryWrapper<ExamQuestion>()
                .eq(ExamQuestion::getExamId, examId)
                .eq(ExamQuestion::getQuestionId, questionId));
        return examQuestion == null ? BigDecimal.ZERO : examQuestion.getScore();
    }

    private ExamAnswer requireAnswer(Long answerId) {
        ExamAnswer answer = answerMapper.selectById(answerId);
        if (answer == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "答题记录不存在");
        }
        return answer;
    }

    private ScoreVO toScoreVO(ExamScore score) {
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

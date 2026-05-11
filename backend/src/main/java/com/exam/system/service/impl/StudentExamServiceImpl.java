package com.exam.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.system.dto.AnswerItemRequest;
import com.exam.system.dto.SaveAnswersRequest;
import com.exam.system.entity.*;
import com.exam.system.enums.ExamStatus;
import com.exam.system.enums.GradeStatus;
import com.exam.system.enums.QuestionType;
import com.exam.system.enums.RecordStatus;
import com.exam.system.exception.BusinessException;
import com.exam.system.exception.ErrorCode;
import com.exam.system.mapper.*;
import com.exam.system.service.RedisService;
import com.exam.system.service.StudentExamService;
import com.exam.system.utils.JsonUtils;
import com.exam.system.utils.SecurityUtils;
import com.exam.system.vo.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StudentExamServiceImpl implements StudentExamService {

    private final ExamMapper examMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper optionMapper;
    private final ExamRecordMapper recordMapper;
    private final ExamAnswerMapper answerMapper;
    private final ExamScoreMapper scoreMapper;
    private final RedisService redisService;
    private final JsonUtils jsonUtils;

    @Override
    public List<ExamVO> availableExams() {
        LocalDateTime now = LocalDateTime.now();
        return examMapper.selectList(new LambdaQueryWrapper<Exam>()
                        .eq(Exam::getStatus, ExamStatus.PUBLISHED.name())
                        .le(Exam::getStartTime, now)
                        .ge(Exam::getEndTime, now)
                        .orderByAsc(Exam::getEndTime))
                .stream()
                .map(this::toExamVO)
                .toList();
    }

    @Override
    @Transactional
    public ExamRecordVO start(Long examId) {
        Long userId = SecurityUtils.currentUserId();
        Exam exam = requireExam(examId);
        LocalDateTime now = LocalDateTime.now();
        if (!ExamStatus.PUBLISHED.name().equals(exam.getStatus()) || now.isBefore(exam.getStartTime()) || now.isAfter(exam.getEndTime())) {
            throw new BusinessException(ErrorCode.CONFLICT, "考试不在可参加时间内");
        }
        ExamRecord existing = recordMapper.selectOne(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getExamId, examId)
                .eq(ExamRecord::getUserId, userId));
        if (existing != null) {
            return toRecordVO(existing);
        }
        ExamRecord record = new ExamRecord();
        record.setExamId(examId);
        record.setUserId(userId);
        record.setStartTime(now);
        record.setStatus(RecordStatus.IN_PROGRESS.name());
        recordMapper.insert(record);
        return toRecordVO(record);
    }

    @Override
    public PaperVO getPaper(Long recordId) {
        ExamRecord record = requireOwnedRecord(recordId);
        Exam exam = requireExam(record.getExamId());
        Map<Long, String> savedAnswers = new HashMap<>();
        answerMapper.selectList(new LambdaQueryWrapper<ExamAnswer>().eq(ExamAnswer::getRecordId, recordId))
                .forEach(answer -> savedAnswers.put(answer.getQuestionId(), answer.getAnswerJson()));
        PaperVO paper = new PaperVO();
        paper.setExamId(exam.getId());
        paper.setRecordId(record.getId());
        paper.setExamName(exam.getName());
        paper.setDurationMinutes(exam.getDurationMinutes());
        paper.setStartTime(exam.getStartTime());
        paper.setEndTime(exam.getEndTime());
        paper.setRecordStartTime(record.getStartTime());
        paper.setRecordStatus(record.getStatus());
        paper.setQuestions(loadExamQuestions(exam.getId()).stream()
                .map(examQuestion -> toPaperQuestion(examQuestion, savedAnswers.get(examQuestion.getQuestionId())))
                .toList());
        return paper;
    }

    @Override
    @Transactional
    public void saveAnswers(Long recordId, SaveAnswersRequest request) {
        ExamRecord record = requireOwnedRecord(recordId);
        if (!RecordStatus.IN_PROGRESS.name().equals(record.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "已交卷，不能继续保存答案");
        }
        for (AnswerItemRequest item : request.getAnswers()) {
            upsertAnswer(record, item.getQuestionId(), item.getAnswerJson(), BigDecimal.ZERO, GradeStatus.PENDING_MANUAL.name(), null);
        }
        redisService.set("exam:answer:draft:" + recordId, jsonUtils.toJson(request.getAnswers()), Duration.ofHours(6));
    }

    @Override
    @Transactional
    public ScoreVO submit(Long recordId) {
        ExamRecord record = requireOwnedRecord(recordId);
        if (!RecordStatus.IN_PROGRESS.name().equals(record.getStatus())) {
            ExamScore score = scoreMapper.selectOne(new LambdaQueryWrapper<ExamScore>().eq(ExamScore::getRecordId, recordId));
            if (score == null) {
                throw new BusinessException(ErrorCode.CONFLICT, "考试记录状态异常");
            }
            return toScoreVO(score);
        }
        if (!redisService.setIfAbsent("exam:submit:lock:" + recordId, "1", Duration.ofSeconds(30))) {
            throw new BusinessException(ErrorCode.CONFLICT, "正在提交，请勿重复操作");
        }

        Exam exam = requireExam(record.getExamId());
        Map<Long, ExamAnswer> answers = new HashMap<>();
        answerMapper.selectList(new LambdaQueryWrapper<ExamAnswer>().eq(ExamAnswer::getRecordId, recordId))
                .forEach(answer -> answers.put(answer.getQuestionId(), answer));
        BigDecimal objectiveScore = BigDecimal.ZERO;
        boolean pendingManual = false;
        for (ExamQuestion examQuestion : loadExamQuestions(exam.getId())) {
            Question question = questionMapper.selectById(examQuestion.getQuestionId());
            ExamAnswer savedAnswer = answers.get(examQuestion.getQuestionId());
            String answerJson = savedAnswer == null ? "[]" : savedAnswer.getAnswerJson();
            boolean subjective = QuestionType.SHORT_ANSWER.name().equals(question.getType());
            BigDecimal score = BigDecimal.ZERO;
            String gradeStatus = GradeStatus.PENDING_MANUAL.name();
            if (subjective) {
                pendingManual = true;
            } else {
                boolean correct = isCorrect(question, answerJson);
                score = correct ? examQuestion.getScore() : BigDecimal.ZERO;
                objectiveScore = objectiveScore.add(score);
                gradeStatus = GradeStatus.AUTO_GRADED.name();
            }
            upsertAnswer(record, question.getId(), answerJson, score, gradeStatus, null);
        }

        record.setSubmitTime(LocalDateTime.now());
        record.setDurationSeconds((int) ChronoUnit.SECONDS.between(record.getStartTime(), record.getSubmitTime()));
        record.setStatus(pendingManual ? RecordStatus.SUBMITTED.name() : RecordStatus.GRADED.name());
        recordMapper.updateById(record);

        ExamScore score = scoreMapper.selectOne(new LambdaQueryWrapper<ExamScore>().eq(ExamScore::getRecordId, recordId));
        if (score == null) {
            score = new ExamScore();
            score.setExamId(exam.getId());
            score.setRecordId(recordId);
            score.setUserId(record.getUserId());
        }
        score.setObjectiveScore(objectiveScore);
        score.setSubjectiveScore(BigDecimal.ZERO);
        score.setTotalScore(objectiveScore);
        score.setPassed(!pendingManual && objectiveScore.compareTo(exam.getPassScore()) >= 0);
        score.setStatus(pendingManual ? GradeStatus.PENDING_MANUAL.name() : GradeStatus.FINISHED.name());
        if (score.getId() == null) {
            scoreMapper.insert(score);
        } else {
            scoreMapper.updateById(score);
        }
        return toScoreVO(score);
    }

    private boolean isCorrect(Question question, String answerJson) {
        List<String> expected = normalize(jsonUtils.readStringList(question.getAnswerJson()));
        List<String> actual = normalize(jsonUtils.readStringList(answerJson));
        if (QuestionType.FILL_BLANK.name().equals(question.getType())) {
            return actual.stream().anyMatch(expected::contains);
        }
        return expected.equals(actual);
    }

    private List<String> normalize(List<String> values) {
        return values.stream()
                .map(value -> value == null ? "" : value.trim().toLowerCase())
                .filter(value -> !value.isBlank())
                .sorted()
                .toList();
    }

    private ExamAnswer upsertAnswer(ExamRecord record, Long questionId, String answerJson, BigDecimal score, String gradeStatus, String comment) {
        ExamAnswer answer = answerMapper.selectOne(new LambdaQueryWrapper<ExamAnswer>()
                .eq(ExamAnswer::getRecordId, record.getId())
                .eq(ExamAnswer::getQuestionId, questionId));
        if (answer == null) {
            answer = new ExamAnswer();
            answer.setRecordId(record.getId());
            answer.setExamId(record.getExamId());
            answer.setUserId(record.getUserId());
            answer.setQuestionId(questionId);
            answer.setAnswerJson(answerJson == null ? "[]" : answerJson);
            answer.setScore(score);
            answer.setGradeStatus(gradeStatus);
            answer.setComment(comment);
            answerMapper.insert(answer);
        } else {
            answer.setAnswerJson(answerJson == null ? "[]" : answerJson);
            answer.setScore(score);
            answer.setGradeStatus(gradeStatus);
            answer.setComment(comment);
            answerMapper.updateById(answer);
        }
        return answer;
    }

    private PaperQuestionVO toPaperQuestion(ExamQuestion examQuestion, String savedAnswerJson) {
        Question question = questionMapper.selectById(examQuestion.getQuestionId());
        PaperQuestionVO vo = new PaperQuestionVO();
        vo.setQuestionId(question.getId());
        vo.setStem(question.getStem());
        vo.setType(question.getType());
        vo.setScore(examQuestion.getScore());
        vo.setSortOrder(examQuestion.getSortOrder());
        vo.setSavedAnswerJson(savedAnswerJson);
        vo.setOptions(optionMapper.selectList(new LambdaQueryWrapper<QuestionOption>()
                        .eq(QuestionOption::getQuestionId, question.getId())
                        .orderByAsc(QuestionOption::getSortOrder))
                .stream()
                .map(option -> {
                    PaperOptionVO optionVO = new PaperOptionVO();
                    optionVO.setLabel(option.getLabel());
                    optionVO.setContent(option.getContent());
                    return optionVO;
                })
                .toList());
        return vo;
    }

    private ExamRecord requireOwnedRecord(Long recordId) {
        ExamRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "考试记录不存在");
        }
        if (!record.getUserId().equals(SecurityUtils.currentUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "不能访问他人的考试记录");
        }
        return record;
    }

    private Exam requireExam(Long examId) {
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "考试不存在");
        }
        return exam;
    }

    private List<ExamQuestion> loadExamQuestions(Long examId) {
        return examQuestionMapper.selectList(new LambdaQueryWrapper<ExamQuestion>()
                .eq(ExamQuestion::getExamId, examId)
                .orderByAsc(ExamQuestion::getSortOrder));
    }

    private ExamVO toExamVO(Exam exam) {
        ExamVO vo = new ExamVO();
        vo.setId(exam.getId());
        vo.setName(exam.getName());
        vo.setDescription(exam.getDescription());
        vo.setDurationMinutes(exam.getDurationMinutes());
        vo.setStartTime(exam.getStartTime());
        vo.setEndTime(exam.getEndTime());
        vo.setTotalScore(exam.getTotalScore());
        vo.setPassScore(exam.getPassScore());
        vo.setStatus(exam.getStatus());
        vo.setPaperMode(exam.getPaperMode());
        vo.setCreatorId(exam.getCreatorId());
        vo.setCreatedAt(exam.getCreatedAt());
        vo.setQuestionCount(Math.toIntExact(examQuestionMapper.selectCount(
                new LambdaQueryWrapper<ExamQuestion>().eq(ExamQuestion::getExamId, exam.getId()))));
        return vo;
    }

    private ExamRecordVO toRecordVO(ExamRecord record) {
        ExamRecordVO vo = new ExamRecordVO();
        vo.setId(record.getId());
        vo.setExamId(record.getExamId());
        vo.setUserId(record.getUserId());
        vo.setStartTime(record.getStartTime());
        vo.setSubmitTime(record.getSubmitTime());
        vo.setStatus(record.getStatus());
        vo.setDurationSeconds(record.getDurationSeconds());
        return vo;
    }

    private ScoreVO toScoreVO(ExamScore score) {
        Exam exam = examMapper.selectById(score.getExamId());
        ScoreVO vo = new ScoreVO();
        vo.setId(score.getId());
        vo.setExamId(score.getExamId());
        vo.setExamName(exam == null ? null : exam.getName());
        vo.setRecordId(score.getRecordId());
        vo.setUserId(score.getUserId());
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

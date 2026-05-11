package com.exam.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.system.common.PageResult;
import com.exam.system.dto.ExamAutoGenerateRequest;
import com.exam.system.dto.ExamQuestionAssignRequest;
import com.exam.system.dto.ExamQuestionItemRequest;
import com.exam.system.dto.ExamRequest;
import com.exam.system.dto.PageQuery;
import com.exam.system.entity.Exam;
import com.exam.system.entity.ExamQuestion;
import com.exam.system.entity.Question;
import com.exam.system.enums.ExamStatus;
import com.exam.system.enums.PaperDifficultyMode;
import com.exam.system.enums.QuestionBankType;
import com.exam.system.enums.QuestionType;
import com.exam.system.exception.BusinessException;
import com.exam.system.exception.ErrorCode;
import com.exam.system.mapper.ExamMapper;
import com.exam.system.mapper.ExamQuestionMapper;
import com.exam.system.mapper.QuestionMapper;
import com.exam.system.service.ExamService;
import com.exam.system.service.RedisService;
import com.exam.system.utils.SecurityUtils;
import com.exam.system.vo.ExamQuestionVO;
import com.exam.system.vo.ExamVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ExamServiceImpl implements ExamService {

    private final ExamMapper examMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final QuestionMapper questionMapper;
    private final RedisService redisService;

    @Override
    public ExamVO create(ExamRequest request) {
        validateTime(request);
        Exam exam = new Exam();
        fillExam(exam, request);
        exam.setStatus(ExamStatus.DRAFT.name());
        exam.setCreatorId(SecurityUtils.currentUserId());
        examMapper.insert(exam);
        return getById(exam.getId());
    }

    @Override
    public ExamVO update(Long id, ExamRequest request) {
        validateTime(request);
        Exam exam = requireExam(id);
        fillExam(exam, request);
        examMapper.updateById(exam);
        redisService.delete("exam:paper:" + id);
        return getById(id);
    }

    @Override
    @Transactional
    public void assignQuestions(Long examId, ExamQuestionAssignRequest request) {
        Exam exam = requireExam(examId);
        if (!ExamStatus.DRAFT.name().equals(exam.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "仅草稿考试可调整题目");
        }
        examQuestionMapper.delete(new LambdaQueryWrapper<ExamQuestion>().eq(ExamQuestion::getExamId, examId));
        BigDecimal total = BigDecimal.ZERO;
        int index = 1;
        for (ExamQuestionItemRequest item : request.getQuestions()) {
            Question question = questionMapper.selectById(item.getQuestionId());
            if (question == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "题目不存在: " + item.getQuestionId());
            }
            ensureCanUseQuestion(question);
            ExamQuestion examQuestion = new ExamQuestion();
            examQuestion.setExamId(examId);
            examQuestion.setQuestionId(item.getQuestionId());
            examQuestion.setScore(item.getScore());
            examQuestion.setSortOrder(item.getSortOrder() == null ? index : item.getSortOrder());
            examQuestionMapper.insert(examQuestion);
            total = total.add(item.getScore());
            index++;
        }
        exam.setPaperMode("MANUAL");
        exam.setTotalScore(total);
        if (exam.getPassScore() != null && exam.getPassScore().compareTo(total) > 0) {
            exam.setPassScore(total);
        }
        examMapper.updateById(exam);
        redisService.delete("exam:paper:" + examId);
    }

    @Override
    @Transactional
    public ExamVO autoGenerateQuestions(Long examId, ExamAutoGenerateRequest request) {
        Exam exam = requireExam(examId);
        if (!ExamStatus.DRAFT.name().equals(exam.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "仅草稿考试可自动组卷");
        }
        if (request.totalCount() <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请至少配置一种题型数量");
        }
        BigDecimal examTotalScore = exam.getTotalScore() == null ? BigDecimal.ZERO : exam.getTotalScore();
        if (examTotalScore.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请先设置有效的考试总分");
        }
        validateTypeScore(request, QuestionType.SINGLE, request.getSingleCount(), request.getSingleScore());
        validateTypeScore(request, QuestionType.MULTIPLE, request.getMultipleCount(), request.getMultipleScore());
        validateTypeScore(request, QuestionType.JUDGE, request.getJudgeCount(), request.getJudgeScore());
        validateTypeScore(request, QuestionType.FILL_BLANK, request.getFillBlankCount(), request.getFillBlankScore());
        validateTypeScore(request, QuestionType.SHORT_ANSWER, request.getShortAnswerCount(), request.getShortAnswerScore());
        PaperDifficultyMode difficultyMode = resolveDifficultyMode(request.getDifficultyMode());

        BigDecimal configuredTotalScore = request.totalScore();
        if (configuredTotalScore.compareTo(examTotalScore) != 0) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    String.format("当前组卷配置总分为 %s，与考试总分 %s 不一致，请调整各题型分值",
                            configuredTotalScore.stripTrailingZeros().toPlainString(),
                            examTotalScore.stripTrailingZeros().toPlainString())
            );
        }

        List<Question> selectedQuestions = new ArrayList<>();
        selectedQuestions.addAll(randomPickQuestions(request, QuestionType.SINGLE, request.getSingleCount(), difficultyMode));
        selectedQuestions.addAll(randomPickQuestions(request, QuestionType.MULTIPLE, request.getMultipleCount(), difficultyMode));
        selectedQuestions.addAll(randomPickQuestions(request, QuestionType.JUDGE, request.getJudgeCount(), difficultyMode));
        selectedQuestions.addAll(randomPickQuestions(request, QuestionType.FILL_BLANK, request.getFillBlankCount(), difficultyMode));
        selectedQuestions.addAll(randomPickQuestions(request, QuestionType.SHORT_ANSWER, request.getShortAnswerCount(), difficultyMode));

        if (selectedQuestions.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "未匹配到可用于组卷的题目");
        }

        examQuestionMapper.delete(new LambdaQueryWrapper<ExamQuestion>().eq(ExamQuestion::getExamId, examId));

        int sortOrder = 1;
        for (Question question : selectedQuestions) {
            ExamQuestion examQuestion = new ExamQuestion();
            examQuestion.setExamId(examId);
            examQuestion.setQuestionId(question.getId());
            examQuestion.setScore(resolveConfiguredScore(request, question.getType()));
            examQuestion.setSortOrder(sortOrder++);
            examQuestionMapper.insert(examQuestion);
        }

        exam.setPaperMode("RANDOM");
        examMapper.updateById(exam);
        redisService.delete("exam:paper:" + examId);
        return getById(examId);
    }

    @Override
    public ExamVO publish(Long examId) {
        Exam exam = requireExam(examId);
        long questionCount = examQuestionMapper.selectCount(new LambdaQueryWrapper<ExamQuestion>().eq(ExamQuestion::getExamId, examId));
        if (questionCount == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "发布前至少配置一道题目");
        }
        if (!exam.getEndTime().isAfter(exam.getStartTime())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "结束时间必须晚于开始时间");
        }
        exam.setStatus(ExamStatus.PUBLISHED.name());
        examMapper.updateById(exam);
        redisService.delete("exam:paper:" + examId);
        return getById(examId);
    }

    @Override
    public PageResult<ExamVO> page(PageQuery query, String status) {
        LambdaQueryWrapper<Exam> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            wrapper.eq(Exam::getStatus, status);
        }
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like(Exam::getName, query.getKeyword());
        }
        wrapper.orderByDesc(Exam::getCreatedAt);
        Page<Exam> page = examMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<ExamVO> records = page.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), records);
    }

    @Override
    public ExamVO getById(Long id) {
        return toVO(requireExam(id));
    }

    @Override
    public List<ExamQuestionVO> listQuestions(Long examId) {
        requireExam(examId);
        return examQuestionMapper.selectList(new LambdaQueryWrapper<ExamQuestion>()
                        .eq(ExamQuestion::getExamId, examId)
                        .orderByAsc(ExamQuestion::getSortOrder))
                .stream()
                .map(this::toExamQuestionVO)
                .toList();
    }

    private List<Question> randomPickQuestions(ExamAutoGenerateRequest request,
                                               QuestionType questionType,
                                               Integer count,
                                               PaperDifficultyMode difficultyMode) {
        int needCount = count == null ? 0 : count;
        if (needCount <= 0) {
            return List.of();
        }

        List<Question> pool = questionMapper.selectList(buildAutoGenerateWrapper(request, questionType));
        if (pool.size() < needCount) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    String.format("%s可用题目不足，需要 %d 道，当前只有 %d 道", questionTypeLabel(questionType), needCount, pool.size())
            );
        }
        return pickQuestionsByDifficulty(pool, needCount, difficultyMode);
    }

    private LambdaQueryWrapper<Question> buildAutoGenerateWrapper(ExamAutoGenerateRequest request, QuestionType questionType) {
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Question::getSubject, request.getSubject().trim());
        wrapper.eq(Question::getType, questionType.name());
        if (StringUtils.hasText(request.getBankType())) {
            wrapper.eq(Question::getBankType, normalizeBankType(request.getBankType()));
        }
        if (request.getChapters() != null) {
            List<String> chapters = request.getChapters().stream()
                    .filter(StringUtils::hasText)
                    .map(String::trim)
                    .toList();
            if (!chapters.isEmpty()) {
                wrapper.in(Question::getChapter, chapters);
            }
        }
        applyVisibleQuestionScope(wrapper);
        return wrapper.orderByAsc(Question::getCreatedAt);
    }

    private List<Question> pickQuestionsByDifficulty(List<Question> pool, int needCount, PaperDifficultyMode difficultyMode) {
        Map<String, Deque<Question>> buckets = new LinkedHashMap<>();
        buckets.put("EASY", new ArrayDeque<>());
        buckets.put("MEDIUM", new ArrayDeque<>());
        buckets.put("HARD", new ArrayDeque<>());

        for (Question question : pool) {
            buckets.get(normalizeQuestionDifficulty(question.getDifficulty())).offerLast(question);
        }
        for (Deque<Question> bucket : buckets.values()) {
            List<Question> shuffled = new ArrayList<>(bucket);
            Collections.shuffle(shuffled);
            bucket.clear();
            bucket.addAll(shuffled);
        }

        Map<String, Integer> plan = buildDifficultyPlan(needCount, difficultyMode);
        List<Question> selected = new ArrayList<>(needCount);
        for (String difficulty : List.of("EASY", "MEDIUM", "HARD")) {
            takeFromBucket(buckets.get(difficulty), plan.getOrDefault(difficulty, 0), selected);
        }

        int remaining = needCount - selected.size();
        if (remaining > 0) {
            for (String difficulty : difficultyPriority(difficultyMode)) {
                remaining -= takeFromBucket(buckets.get(difficulty), remaining, selected);
                if (remaining <= 0) {
                    break;
                }
            }
        }

        if (selected.size() < needCount) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "当前难度策略下可用题目不足，请调整题量或难度");
        }
        Collections.shuffle(selected);
        return selected;
    }

    private int takeFromBucket(Deque<Question> bucket, int count, List<Question> selected) {
        if (bucket == null || count <= 0) {
            return 0;
        }
        int taken = 0;
        while (!bucket.isEmpty() && taken < count) {
            selected.add(bucket.pollFirst());
            taken++;
        }
        return taken;
    }

    private Map<String, Integer> buildDifficultyPlan(int needCount, PaperDifficultyMode difficultyMode) {
        Map<String, Double> weights = switch (difficultyMode) {
            case EASY -> Map.of("EASY", 0.6D, "MEDIUM", 0.3D, "HARD", 0.1D);
            case MEDIUM -> Map.of("EASY", 0.2D, "MEDIUM", 0.6D, "HARD", 0.2D);
            case HARD -> Map.of("EASY", 0.1D, "MEDIUM", 0.3D, "HARD", 0.6D);
            case BALANCED -> Map.of("EASY", 0.3D, "MEDIUM", 0.4D, "HARD", 0.3D);
        };

        List<String> priority = difficultyPriority(difficultyMode);
        Map<String, Integer> plan = new LinkedHashMap<>();
        int assigned = 0;
        for (String difficulty : List.of("EASY", "MEDIUM", "HARD")) {
            int base = (int) Math.floor(needCount * weights.get(difficulty));
            plan.put(difficulty, base);
            assigned += base;
        }

        int remaining = needCount - assigned;
        if (remaining > 0) {
            List<String> ranked = new ArrayList<>(List.of("EASY", "MEDIUM", "HARD"));
            ranked.sort(
                    Comparator
                            .comparingDouble((String difficulty) -> (needCount * weights.get(difficulty)) - plan.get(difficulty))
                            .reversed()
                            .thenComparingInt(priority::indexOf)
            );
            for (int i = 0; i < remaining; i++) {
                String difficulty = ranked.get(i % ranked.size());
                plan.put(difficulty, plan.get(difficulty) + 1);
            }
        }
        return plan;
    }

    private List<String> difficultyPriority(PaperDifficultyMode difficultyMode) {
        return switch (difficultyMode) {
            case EASY -> List.of("EASY", "MEDIUM", "HARD");
            case MEDIUM -> List.of("MEDIUM", "EASY", "HARD");
            case HARD -> List.of("HARD", "MEDIUM", "EASY");
            case BALANCED -> List.of("MEDIUM", "EASY", "HARD");
        };
    }

    private PaperDifficultyMode resolveDifficultyMode(String difficultyMode) {
        if (!StringUtils.hasText(difficultyMode)) {
            return PaperDifficultyMode.BALANCED;
        }
        try {
            return PaperDifficultyMode.valueOf(difficultyMode.trim().toUpperCase());
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的组卷难度策略");
        }
    }

    private String normalizeQuestionDifficulty(String difficulty) {
        if (!StringUtils.hasText(difficulty)) {
            return "MEDIUM";
        }
        String normalized = difficulty.trim().toUpperCase();
        return switch (normalized) {
            case "EASY", "MEDIUM", "HARD" -> normalized;
            default -> "MEDIUM";
        };
    }

    private void validateTime(ExamRequest request) {
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "结束时间必须晚于开始时间");
        }
    }

    private void fillExam(Exam exam, ExamRequest request) {
        exam.setName(request.getName());
        exam.setDescription(request.getDescription());
        exam.setDurationMinutes(request.getDurationMinutes());
        exam.setStartTime(request.getStartTime());
        exam.setEndTime(request.getEndTime());
        exam.setTotalScore(request.getTotalScore());
        exam.setPassScore(request.getPassScore());
        exam.setPaperMode(StringUtils.hasText(request.getPaperMode()) ? request.getPaperMode() : "MANUAL");
    }

    private Exam requireExam(Long id) {
        Exam exam = examMapper.selectById(id);
        if (exam == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "考试不存在");
        }
        return exam;
    }

    private void ensureCanUseQuestion(Question question) {
        if (SecurityUtils.hasAnyRole("ADMIN")) {
            return;
        }
        String bankType = bankTypeOf(question);
        if (QuestionBankType.PUBLIC.name().equals(bankType)) {
            return;
        }
        if (QuestionBankType.PRIVATE.name().equals(bankType)
                && SecurityUtils.currentUserId().equals(question.getCreatorId())) {
            return;
        }
        throw new BusinessException(ErrorCode.FORBIDDEN, "无权使用该题目组卷");
    }

    private void applyVisibleQuestionScope(LambdaQueryWrapper<Question> wrapper) {
        if (SecurityUtils.hasAnyRole("ADMIN")) {
            return;
        }
        Long userId = SecurityUtils.currentUserId();
        wrapper.and(w -> w.eq(Question::getBankType, QuestionBankType.PUBLIC.name())
                .or()
                .isNull(Question::getBankType)
                .or(privateWrapper -> privateWrapper
                        .eq(Question::getBankType, QuestionBankType.PRIVATE.name())
                        .eq(Question::getCreatorId, userId)));
    }

    private String normalizeBankType(String bankType) {
        try {
            return QuestionBankType.valueOf(bankType.trim().toUpperCase()).name();
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的题库类型");
        }
    }

    private String bankTypeOf(Question question) {
        return StringUtils.hasText(question.getBankType()) ? question.getBankType() : QuestionBankType.PUBLIC.name();
    }

    private String questionTypeLabel(QuestionType questionType) {
        return switch (questionType) {
            case SINGLE -> "单选题";
            case MULTIPLE -> "多选题";
            case JUDGE -> "判断题";
            case FILL_BLANK -> "填空题";
            case SHORT_ANSWER -> "简答题";
        };
    }

    private void validateTypeScore(ExamAutoGenerateRequest request, QuestionType questionType, Integer count, BigDecimal score) {
        int safeCount = count == null ? 0 : count;
        if (safeCount <= 0) {
            return;
        }
        if (score == null || score.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, questionTypeLabel(questionType) + "分值必须大于 0");
        }
    }

    private BigDecimal resolveConfiguredScore(ExamAutoGenerateRequest request, String questionType) {
        return switch (QuestionType.valueOf(questionType)) {
            case SINGLE -> request.getSingleScore();
            case MULTIPLE -> request.getMultipleScore();
            case JUDGE -> request.getJudgeScore();
            case FILL_BLANK -> request.getFillBlankScore();
            case SHORT_ANSWER -> request.getShortAnswerScore();
        };
    }

    private ExamVO toVO(Exam exam) {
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

    private ExamQuestionVO toExamQuestionVO(ExamQuestion examQuestion) {
        Question question = questionMapper.selectById(examQuestion.getQuestionId());
        ExamQuestionVO vo = new ExamQuestionVO();
        vo.setQuestionId(examQuestion.getQuestionId());
        vo.setScore(examQuestion.getScore());
        vo.setSortOrder(examQuestion.getSortOrder());
        if (question != null) {
            vo.setStem(question.getStem());
            vo.setType(question.getType());
            vo.setSubject(question.getSubject());
            vo.setChapter(question.getChapter());
            vo.setDifficulty(question.getDifficulty());
            vo.setDefaultScore(question.getScore());
        }
        return vo;
    }
}

package com.exam.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.system.common.PageResult;
import com.exam.system.dto.PageQuery;
import com.exam.system.dto.QuestionImportRequest;
import com.exam.system.dto.QuestionOptionRequest;
import com.exam.system.dto.QuestionRequest;
import com.exam.system.entity.Question;
import com.exam.system.entity.QuestionOption;
import com.exam.system.enums.QuestionBankType;
import com.exam.system.enums.QuestionType;
import com.exam.system.exception.BusinessException;
import com.exam.system.exception.ErrorCode;
import com.exam.system.mapper.QuestionMapper;
import com.exam.system.mapper.QuestionOptionMapper;
import com.exam.system.service.QuestionService;
import com.exam.system.utils.JsonUtils;
import com.exam.system.utils.SecurityUtils;
import com.exam.system.vo.QuestionChapterCategoryVO;
import com.exam.system.vo.QuestionOptionVO;
import com.exam.system.vo.QuestionSubjectCategoryVO;
import com.exam.system.vo.QuestionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class QuestionServiceImpl implements QuestionService {

    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper optionMapper;
    private final JsonUtils jsonUtils;

    @Override
    @Transactional
    public QuestionVO create(QuestionRequest request) {
        Question question = buildQuestion(new Question(), request);
        question.setCreatorId(SecurityUtils.currentUserId());
        question.setBankType(resolveCreateBankType(request.getBankType()));
        ensureNoDuplicateQuestion(question, null);
        questionMapper.insert(question);
        saveOptions(question.getId(), request.getOptions());
        return getById(question.getId());
    }

    @Override
    @Transactional
    public QuestionVO update(Long id, QuestionRequest request) {
        Question question = questionMapper.selectById(id);
        if (question == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "题目不存在");
        }
        ensureCanManage(question);
        String originalBankType = bankTypeOf(question);
        buildQuestion(question, request);
        question.setBankType(resolveUpdateBankType(request.getBankType(), originalBankType));
        ensureNoDuplicateQuestion(question, id);
        questionMapper.updateById(question);
        optionMapper.delete(new LambdaQueryWrapper<QuestionOption>().eq(QuestionOption::getQuestionId, id));
        saveOptions(id, request.getOptions());
        return getById(id);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Question question = questionMapper.selectById(id);
        if (question == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "题目不存在");
        }
        ensureCanManage(question);
        optionMapper.delete(new LambdaQueryWrapper<QuestionOption>().eq(QuestionOption::getQuestionId, id));
        questionMapper.deleteById(id);
    }

    @Override
    public PageResult<QuestionVO> page(PageQuery query, String type, String subject, String chapter, String difficulty, String bankType) {
        LambdaQueryWrapper<Question> wrapper = visibleQuestionWrapper(bankType);
        if (StringUtils.hasText(type)) {
            wrapper.eq(Question::getType, type);
        }
        if (StringUtils.hasText(subject)) {
            wrapper.eq(Question::getSubject, subject);
        }
        if (StringUtils.hasText(chapter)) {
            wrapper.eq(Question::getChapter, chapter);
        }
        if (StringUtils.hasText(difficulty)) {
            wrapper.eq(Question::getDifficulty, difficulty);
        }
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w.like(Question::getStem, query.getKeyword())
                    .or()
                    .like(Question::getChapter, query.getKeyword())
                    .or()
                    .like(Question::getSubject, query.getKeyword()));
        }
        wrapper.orderByAsc(Question::getSubject)
                .orderByAsc(Question::getChapter)
                .orderByDesc(Question::getCreatedAt);
        Page<Question> page = questionMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<QuestionVO> records = page.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), records);
    }

    @Override
    @Transactional
    public List<QuestionVO> importJson(QuestionImportRequest request) {
        return request.getQuestions().stream().map(this::create).toList();
    }

    @Override
    public QuestionVO getById(Long id) {
        Question question = questionMapper.selectById(id);
        if (question == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "题目不存在");
        }
        ensureCanView(question);
        return toVO(question);
    }

    @Override
    public List<QuestionSubjectCategoryVO> categories(String bankType) {
        List<Question> questions = questionMapper.selectList(visibleQuestionWrapper(bankType)
                .orderByAsc(Question::getSubject)
                .orderByAsc(Question::getChapter));
        Map<String, QuestionSubjectCategoryVO> subjectMap = new LinkedHashMap<>();
        Map<String, Map<String, Long>> chapterCountMap = new LinkedHashMap<>();
        for (Question question : questions) {
            String subject = StringUtils.hasText(question.getSubject()) ? question.getSubject() : "未分类学科";
            String chapter = StringUtils.hasText(question.getChapter()) ? question.getChapter() : "未分类章节";
            QuestionSubjectCategoryVO subjectVO = subjectMap.computeIfAbsent(subject, key -> {
                QuestionSubjectCategoryVO vo = new QuestionSubjectCategoryVO();
                vo.setSubject(key);
                return vo;
            });
            subjectVO.setCount(subjectVO.getCount() + 1);
            chapterCountMap.computeIfAbsent(subject, key -> new LinkedHashMap<>())
                    .merge(chapter, 1L, Long::sum);
        }
        subjectMap.forEach((subject, subjectVO) -> {
            List<QuestionChapterCategoryVO> chapters = new ArrayList<>();
            chapterCountMap.getOrDefault(subject, Map.of()).forEach((chapter, count) ->
                    chapters.add(new QuestionChapterCategoryVO(chapter, count)));
            subjectVO.setChapters(chapters);
        });
        return new ArrayList<>(subjectMap.values());
    }

    private LambdaQueryWrapper<Question> visibleQuestionWrapper(String bankType) {
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        String normalizedBankType = normalizeBankType(bankType);
        if (StringUtils.hasText(normalizedBankType)) {
            wrapper.eq(Question::getBankType, normalizedBankType);
        }
        if (!SecurityUtils.hasAnyRole("ADMIN")) {
            Long userId = SecurityUtils.currentUserId();
            wrapper.and(w -> w.eq(Question::getBankType, QuestionBankType.PUBLIC.name())
                    .or()
                    .isNull(Question::getBankType)
                    .or(privateWrapper -> privateWrapper
                            .eq(Question::getBankType, QuestionBankType.PRIVATE.name())
                            .eq(Question::getCreatorId, userId)));
        }
        return wrapper;
    }

    private void ensureCanView(Question question) {
        if (SecurityUtils.hasAnyRole("ADMIN")) {
            return;
        }
        if (QuestionBankType.PUBLIC.name().equals(bankTypeOf(question))) {
            return;
        }
        if (QuestionBankType.PRIVATE.name().equals(bankTypeOf(question))
                && SecurityUtils.currentUserId().equals(question.getCreatorId())) {
            return;
        }
        throw new BusinessException(ErrorCode.FORBIDDEN, "无权访问该题目");
    }

    private void ensureCanManage(Question question) {
        if (canManage(question)) {
            return;
        }
        throw new BusinessException(ErrorCode.FORBIDDEN, "无权编辑或删除该题目");
    }

    private boolean canManage(Question question) {
        if (SecurityUtils.hasAnyRole("ADMIN")) {
            return true;
        }
        return QuestionBankType.PRIVATE.name().equals(bankTypeOf(question))
                && SecurityUtils.currentUserId().equals(question.getCreatorId());
    }

    private String resolveCreateBankType(String requestedBankType) {
        if (SecurityUtils.hasAnyRole("ADMIN")) {
            String normalized = normalizeBankType(requestedBankType);
            return StringUtils.hasText(normalized) ? normalized : QuestionBankType.PUBLIC.name();
        }
        return QuestionBankType.PRIVATE.name();
    }

    private String resolveUpdateBankType(String requestedBankType, String originalBankType) {
        if (!SecurityUtils.hasAnyRole("ADMIN")) {
            return originalBankType;
        }
        String normalized = normalizeBankType(requestedBankType);
        return StringUtils.hasText(normalized) ? normalized : originalBankType;
    }

    private String normalizeBankType(String bankType) {
        if (!StringUtils.hasText(bankType)) {
            return null;
        }
        try {
            return QuestionBankType.valueOf(bankType.trim().toUpperCase()).name();
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的题库类型");
        }
    }

    private String bankTypeOf(Question question) {
        return StringUtils.hasText(question.getBankType()) ? question.getBankType() : QuestionBankType.PUBLIC.name();
    }

    private void ensureNoDuplicateQuestion(Question question, Long excludeId) {
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<Question>()
                .eq(Question::getType, question.getType())
                .eq(Question::getSubject, question.getSubject())
                .eq(Question::getBankType, bankTypeOf(question));
        if (QuestionBankType.PRIVATE.name().equals(bankTypeOf(question))) {
            wrapper.eq(Question::getCreatorId, question.getCreatorId());
        }
        if (StringUtils.hasText(question.getChapter())) {
            wrapper.eq(Question::getChapter, question.getChapter());
        } else {
            wrapper.and(w -> w.isNull(Question::getChapter).or().eq(Question::getChapter, ""));
        }
        if (excludeId != null) {
            wrapper.ne(Question::getId, excludeId);
        }
        String currentStem = normalizeStem(question.getStem());
        boolean duplicated = questionMapper.selectList(wrapper).stream()
                .anyMatch(existing -> normalizeStem(existing.getStem()).equals(currentStem));
        if (duplicated) {
            throw new BusinessException(ErrorCode.CONFLICT, "题库中已存在相同题目，请勿重复录入");
        }
    }

    private String normalizeStem(String stem) {
        return (stem == null ? "" : stem)
                .replaceAll("\\s+", " ")
                .trim()
                .toLowerCase()
                .replaceFirst("^\\u3010[^\\u3011]+\\u3011.*?\\u7b2c\\s*\\d+\\s*\\u9898\\s*[\\uff1a:\\u3001\\uff0c,]?\\s*", "")
                .replaceFirst("^\\[[^]]+].*?\\u7b2c\\s*\\d+\\s*\\u9898\\s*[\\uff1a:\\u3001\\uff0c,]?\\s*", "");
    }

    private Question buildQuestion(Question question, QuestionRequest request) {
        validateType(request.getType());
        question.setStem(request.getStem().trim());
        question.setType(request.getType());
        question.setSubject(request.getSubject().trim());
        question.setChapter(StringUtils.hasText(request.getChapter()) ? request.getChapter().trim() : null);
        question.setDifficulty(StringUtils.hasText(request.getDifficulty()) ? request.getDifficulty() : "MEDIUM");
        question.setScore(request.getScore());
        question.setAnalysis(request.getAnalysis());
        question.setAnswerJson(resolveAnswerJson(request));
        question.setTagsJson(StringUtils.hasText(request.getTagsJson()) ? request.getTagsJson() : "[]");
        return question;
    }

    private void validateType(String type) {
        try {
            QuestionType.valueOf(type);
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的题型");
        }
    }

    private String resolveAnswerJson(QuestionRequest request) {
        if (StringUtils.hasText(request.getAnswerJson())) {
            return request.getAnswerJson();
        }
        List<String> correctLabels = request.getOptions().stream()
                .filter(option -> Boolean.TRUE.equals(option.getCorrect()))
                .map(QuestionOptionRequest::getLabel)
                .toList();
        return jsonUtils.toJson(correctLabels);
    }

    private void saveOptions(Long questionId, List<QuestionOptionRequest> options) {
        if (options == null) {
            return;
        }
        for (int i = 0; i < options.size(); i++) {
            QuestionOptionRequest request = options.get(i);
            QuestionOption option = new QuestionOption();
            option.setQuestionId(questionId);
            option.setLabel(request.getLabel());
            option.setContent(request.getContent());
            option.setSortOrder(request.getSortOrder() == null ? i + 1 : request.getSortOrder());
            option.setCorrect(Boolean.TRUE.equals(request.getCorrect()));
            optionMapper.insert(option);
        }
    }

    private QuestionVO toVO(Question question) {
        QuestionVO vo = new QuestionVO();
        vo.setId(question.getId());
        vo.setStem(question.getStem());
        vo.setType(question.getType());
        vo.setSubject(question.getSubject());
        vo.setChapter(question.getChapter());
        vo.setDifficulty(question.getDifficulty());
        vo.setScore(question.getScore());
        vo.setAnalysis(question.getAnalysis());
        vo.setAnswerJson(question.getAnswerJson());
        vo.setTagsJson(question.getTagsJson());
        vo.setBankType(bankTypeOf(question));
        vo.setCreatorId(question.getCreatorId());
        vo.setEditable(canManage(question));
        vo.setCreatedAt(question.getCreatedAt());
        vo.setOptions(optionMapper.selectList(new LambdaQueryWrapper<QuestionOption>()
                        .eq(QuestionOption::getQuestionId, question.getId())
                        .orderByAsc(QuestionOption::getSortOrder))
                .stream()
                .map(this::toOptionVO)
                .toList());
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
}

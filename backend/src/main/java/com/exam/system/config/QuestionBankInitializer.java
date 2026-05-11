package com.exam.system.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.system.entity.Exam;
import com.exam.system.entity.ExamAnswer;
import com.exam.system.entity.ExamQuestion;
import com.exam.system.entity.Question;
import com.exam.system.entity.QuestionOption;
import com.exam.system.enums.ExamStatus;
import com.exam.system.enums.QuestionBankType;
import com.exam.system.mapper.ExamAnswerMapper;
import com.exam.system.mapper.ExamMapper;
import com.exam.system.mapper.ExamQuestionMapper;
import com.exam.system.mapper.QuestionMapper;
import com.exam.system.mapper.QuestionOptionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Order(20)
@Component
@RequiredArgsConstructor
public class QuestionBankInitializer implements CommandLineRunner {

    private static final Long SYSTEM_PUBLIC_CREATOR_ID = 1L;
    private static final Long LEGACY_PUBLIC_CREATOR_ID = 2L;

    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper optionMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final ExamAnswerMapper answerMapper;
    private final ExamMapper examMapper;

    @Override
    @Transactional
    public void run(String... args) {
        backfillPublicBankType();
        removeLegacyGeneratedPublicQuestions();
        cleanupOrphanQuestionReferences();
        endEmptyPublishedExams();
        seedQualityQuestions();
        cleanupOrphanQuestionReferences();
        endEmptyPublishedExams();
    }

    private void backfillPublicBankType() {
        questionMapper.selectList(new LambdaQueryWrapper<Question>()
                        .isNull(Question::getBankType))
                .forEach(question -> {
                    question.setBankType(QuestionBankType.PUBLIC.name());
                    questionMapper.updateById(question);
                });
    }

    private void removeLegacyGeneratedPublicQuestions() {
        questionMapper.selectList(new LambdaQueryWrapper<Question>()
                        .eq(Question::getBankType, QuestionBankType.PUBLIC.name())
                        .eq(Question::getCreatorId, LEGACY_PUBLIC_CREATOR_ID))
                .forEach(question -> deleteQuestionCascade(question.getId()));
    }

    private void seedQualityQuestions() {
        for (QualityQuestionCatalog.QuestionSeed seed : QualityQuestionCatalog.questions()) {
            upsertQuestion(seed);
        }
    }

    private void upsertQuestion(QualityQuestionCatalog.QuestionSeed seed) {
        Question question = questionMapper.selectOne(new LambdaQueryWrapper<Question>()
                .eq(Question::getBankType, QuestionBankType.PUBLIC.name())
                .eq(Question::getCreatorId, SYSTEM_PUBLIC_CREATOR_ID)
                .eq(Question::getType, seed.type())
                .eq(Question::getSubject, seed.subject())
                .eq(Question::getChapter, seed.chapter())
                .eq(Question::getStem, seed.stem())
                .last("LIMIT 1"));

        boolean isNew = question == null;
        if (isNew) {
            question = new Question();
            question.setCreatorId(SYSTEM_PUBLIC_CREATOR_ID);
            question.setBankType(QuestionBankType.PUBLIC.name());
        }

        question.setStem(seed.stem());
        question.setType(seed.type());
        question.setSubject(seed.subject());
        question.setChapter(seed.chapter());
        question.setDifficulty(seed.difficulty());
        question.setScore(seed.score());
        question.setAnalysis(seed.analysis());
        question.setAnswerJson(seed.answerJson());
        question.setTagsJson(null);

        if (isNew) {
            questionMapper.insert(question);
        } else {
            questionMapper.updateById(question);
            optionMapper.delete(new LambdaQueryWrapper<QuestionOption>()
                    .eq(QuestionOption::getQuestionId, question.getId()));
        }

        int sortOrder = 1;
        for (QualityQuestionCatalog.OptionSeed optionSeed : seed.options()) {
            QuestionOption option = new QuestionOption();
            option.setQuestionId(question.getId());
            option.setLabel(optionSeed.label());
            option.setContent(optionSeed.content());
            option.setSortOrder(sortOrder++);
            option.setCorrect(optionSeed.correct());
            optionMapper.insert(option);
        }
    }

    private void cleanupOrphanQuestionReferences() {
        optionMapper.selectList(new LambdaQueryWrapper<QuestionOption>())
                .forEach(option -> {
                    if (questionMapper.selectById(option.getQuestionId()) == null) {
                        optionMapper.deleteById(option.getId());
                    }
                });
        examQuestionMapper.selectList(new LambdaQueryWrapper<ExamQuestion>())
                .forEach(examQuestion -> {
                    if (questionMapper.selectById(examQuestion.getQuestionId()) == null) {
                        examQuestionMapper.deleteById(examQuestion.getId());
                    }
                });
        answerMapper.selectList(new LambdaQueryWrapper<ExamAnswer>())
                .forEach(answer -> {
                    if (questionMapper.selectById(answer.getQuestionId()) == null) {
                        answerMapper.deleteById(answer.getId());
                    }
                });
    }

    private void endEmptyPublishedExams() {
        examMapper.selectList(new LambdaQueryWrapper<Exam>()
                        .eq(Exam::getStatus, ExamStatus.PUBLISHED.name()))
                .forEach(exam -> {
                    Long questionCount = examQuestionMapper.selectCount(new LambdaQueryWrapper<ExamQuestion>()
                            .eq(ExamQuestion::getExamId, exam.getId()));
                    if (questionCount == 0) {
                        exam.setStatus(ExamStatus.ENDED.name());
                        examMapper.updateById(exam);
                    }
                });
    }

    private void deleteQuestionCascade(Long questionId) {
        optionMapper.delete(new LambdaQueryWrapper<QuestionOption>()
                .eq(QuestionOption::getQuestionId, questionId));
        examQuestionMapper.delete(new LambdaQueryWrapper<ExamQuestion>()
                .eq(ExamQuestion::getQuestionId, questionId));
        answerMapper.delete(new LambdaQueryWrapper<ExamAnswer>()
                .eq(ExamAnswer::getQuestionId, questionId));
        questionMapper.deleteById(questionId);
    }
}

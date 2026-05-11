package com.exam.system.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Order(10)
@Component
@RequiredArgsConstructor
public class QuestionBankSchemaInitializer implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        ensureBankTypeColumn();
        ensureBankTypeIndex();
        jdbcTemplate.update("UPDATE questions SET bank_type = 'PUBLIC' WHERE bank_type IS NULL OR bank_type = ''");
    }

    private void ensureBankTypeColumn() {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'questions'
                  AND COLUMN_NAME = 'bank_type'
                """, Integer.class);
        if (count == null || count == 0) {
            jdbcTemplate.execute("ALTER TABLE questions ADD COLUMN bank_type VARCHAR(20) NOT NULL DEFAULT 'PUBLIC' COMMENT '题库类型：PUBLIC 系统公共题库，PRIVATE 教师私有题库' AFTER tags_json");
        }
    }

    private void ensureBankTypeIndex() {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'questions'
                  AND INDEX_NAME = 'idx_questions_bank'
                """, Integer.class);
        if (count == null || count == 0) {
            jdbcTemplate.execute("CREATE INDEX idx_questions_bank ON questions (bank_type, creator_id)");
        }
    }
}

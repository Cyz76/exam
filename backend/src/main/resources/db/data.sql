INSERT INTO roles (id, code, name)
VALUES (1, 'ADMIN', '管理员'), (2, 'TEACHER', '教师'), (3, 'STUDENT', '学生')
ON DUPLICATE KEY UPDATE name = VALUES(name);

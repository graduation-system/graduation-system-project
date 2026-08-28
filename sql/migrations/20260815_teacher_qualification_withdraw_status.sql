-- 2026-08-15: Add the withdrawal state for teacher qualification applications.
ALTER TABLE teacher_qualification
    MODIFY COLUMN status TINYINT DEFAULT 0 NULL COMMENT '状态: 0-待审核, 1-通过, 2-不通过, 3-已撤销';

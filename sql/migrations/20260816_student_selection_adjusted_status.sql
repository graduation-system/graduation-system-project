-- 2026-08-16: Add the administrator-adjusted state for student selection records.
-- Run once against graduation_system_backup.
ALTER TABLE student_selection
    MODIFY COLUMN status TINYINT DEFAULT 0 NULL COMMENT '状态: 0-待确认, 1-已录取, 2-已拒绝, 3-已调整';

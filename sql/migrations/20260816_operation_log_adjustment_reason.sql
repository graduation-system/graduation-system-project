-- 2026-08-16: Preserve complete administrator adjustment details in operation logs.
-- Run once against graduation_system_backup.
ALTER TABLE operation_log
    MODIFY COLUMN operation_desc TEXT NULL COMMENT '操作描述';

-- 2026-08-15: Allow one teacher qualification application to cover multiple majors.
-- Run once against graduation_system_backup. A copy of the original table is created first.

CREATE TABLE teacher_qualification_backup_20260815 LIKE teacher_qualification;
INSERT INTO teacher_qualification_backup_20260815 SELECT * FROM teacher_qualification;

ALTER TABLE teacher_qualification
    ADD COLUMN major_ids VARCHAR(500) NULL COMMENT '申报专业ID列表，逗号分隔' AFTER dept_id,
    ADD COLUMN major_names VARCHAR(500) NULL COMMENT '申报专业名称列表' AFTER major_ids;

UPDATE teacher_qualification q
LEFT JOIN organization o ON o.id = q.major_id AND o.org_type = 'MAJOR'
SET q.major_ids = CAST(q.major_id AS CHAR),
    q.major_names = COALESCE(o.name, q.major_name);

ALTER TABLE teacher_qualification
    MODIFY COLUMN major_ids VARCHAR(500) NOT NULL COMMENT '申报专业ID列表，逗号分隔',
    MODIFY COLUMN major_names VARCHAR(500) NOT NULL COMMENT '申报专业名称列表',
    DROP INDEX idx_major,
    DROP COLUMN major_id,
    DROP COLUMN major_name;

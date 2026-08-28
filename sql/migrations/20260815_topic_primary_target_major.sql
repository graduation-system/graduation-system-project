-- 2026-08-15: Replace topic ownership/difficulty with primary and multi-target majors.
-- Prerequisite: run this file once against the graduation_system_backup database.
-- A full structural/data backup is created before any destructive ALTER TABLE operation.

CREATE TABLE project_topic_backup_20260815 LIKE project_topic;
INSERT INTO project_topic_backup_20260815 SELECT * FROM project_topic;

START TRANSACTION;

ALTER TABLE project_topic
    ADD COLUMN primary_target_major_id BIGINT NULL COMMENT '主要面向专业ID' AFTER topic_name,
    ADD COLUMN primary_target_major_name VARCHAR(100) NULL COMMENT '主要面向专业名称' AFTER primary_target_major_id;

-- Historical topics use their previous owner major as the primary target major.
UPDATE project_topic p
LEFT JOIN organization o ON o.id = p.major_id AND o.org_type = 'MAJOR'
SET p.primary_target_major_id = p.major_id,
    p.primary_target_major_name = COALESCE(o.name, p.major_name);

-- The primary target must always be included in the multi-target list.
UPDATE project_topic
SET target_major_ids = CASE
    WHEN target_major_ids IS NULL OR TRIM(target_major_ids) = '' THEN CAST(primary_target_major_id AS CHAR)
    WHEN FIND_IN_SET(CAST(primary_target_major_id AS CHAR), target_major_ids) = 0
        THEN CONCAT(primary_target_major_id, ',', target_major_ids)
    ELSE target_major_ids
END;

-- Rebuild target names from the organization table so legacy rows with empty names are repaired.
UPDATE project_topic p
JOIN (
    SELECT p2.id,
           GROUP_CONCAT(o.name ORDER BY FIND_IN_SET(CAST(o.id AS CHAR), p2.target_major_ids) SEPARATOR ',') AS names
    FROM project_topic p2
    JOIN organization o ON o.org_type = 'MAJOR'
                       AND FIND_IN_SET(CAST(o.id AS CHAR), p2.target_major_ids) > 0
    GROUP BY p2.id
) resolved ON resolved.id = p.id
SET p.target_major_names = resolved.names;

-- Student selection records store a topic-major snapshot for the student "我的结果" page.
-- Refresh historical records so that page now displays the primary target major.
UPDATE student_selection s
JOIN project_topic p ON p.id = s.topic_id
SET s.major_id = p.primary_target_major_id,
    s.major_name = p.primary_target_major_name;

ALTER TABLE project_topic
    MODIFY COLUMN primary_target_major_id BIGINT NOT NULL COMMENT '主要面向专业ID',
    MODIFY COLUMN primary_target_major_name VARCHAR(100) NOT NULL COMMENT '主要面向专业名称',
    MODIFY COLUMN target_major_ids VARCHAR(500) NOT NULL COMMENT '面向专业ID列表，逗号分隔',
    DROP INDEX idx_major,
    DROP COLUMN major_id,
    DROP COLUMN major_name,
    DROP COLUMN difficulty_level,
    ADD INDEX idx_primary_target_major (primary_target_major_id);

COMMIT;

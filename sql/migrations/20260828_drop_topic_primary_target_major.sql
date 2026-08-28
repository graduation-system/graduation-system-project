-- 2026-08-28: Remove obsolete primary target major fields.
-- The project now uses only target_major_ids / target_major_names.
USE graduation_system_backup;

ALTER TABLE project_topic
    DROP INDEX idx_primary_target_major,
    DROP COLUMN primary_target_major_id,
    DROP COLUMN primary_target_major_name;

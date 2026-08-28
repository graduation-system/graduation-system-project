-- 2026-08-27: Add target grade for topic visibility metadata.
ALTER TABLE project_topic
    ADD COLUMN target_grade VARCHAR(20) NULL COMMENT '面向年级' AFTER topic_name;

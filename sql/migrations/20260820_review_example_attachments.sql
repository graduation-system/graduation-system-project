-- 2026-08-20: Add optional example attachments to rejected qualification and topic reviews.
ALTER TABLE teacher_qualification
    ADD COLUMN reject_attachment_path VARCHAR(500) NULL COMMENT '驳回示例文件路径' AFTER reject_reason;

ALTER TABLE project_topic
    ADD COLUMN reject_attachment_path VARCHAR(500) NULL COMMENT '驳回示例文件路径' AFTER reject_reason;

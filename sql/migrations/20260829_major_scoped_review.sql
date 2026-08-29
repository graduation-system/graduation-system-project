-- 按申请专业拆分课题/资质审核；在 graduation_system_backup 执行。
CREATE TABLE IF NOT EXISTS project_topic_major_review (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, topic_id BIGINT NOT NULL, major_id BIGINT NOT NULL, major_name VARCHAR(100) NOT NULL, department_id BIGINT NOT NULL,
 status TINYINT NOT NULL DEFAULT 0 COMMENT '0待审核 1通过 2不通过', reject_reason VARCHAR(500), reject_attachment_path VARCHAR(500), reviewer_id BIGINT, review_time DATETIME, create_time DATETIME DEFAULT CURRENT_TIMESTAMP, update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uk_topic_major(topic_id,major_id), KEY idx_topic_dept(topic_id,department_id), KEY idx_topic_major_status(topic_id,major_id,status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课题按专业审核记录';
CREATE TABLE IF NOT EXISTS teacher_qualification_major_review (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, qualification_id BIGINT NOT NULL, teacher_id BIGINT NOT NULL, major_id BIGINT NOT NULL, major_name VARCHAR(100) NOT NULL, department_id BIGINT NOT NULL,
 status TINYINT NOT NULL DEFAULT 0 COMMENT '0待审核 1通过 2不通过', reject_reason VARCHAR(500), reject_attachment_path VARCHAR(500), reviewer_id BIGINT, review_time DATETIME, create_time DATETIME DEFAULT CURRENT_TIMESTAMP, update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uk_qualification_major(qualification_id,major_id), KEY idx_qualification_dept(qualification_id,department_id), KEY idx_teacher_major_status(teacher_id,major_id,status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资质按专业审核记录';
-- 为已有记录补建明细（已有主表状态作为历史专业状态）
INSERT IGNORE INTO project_topic_major_review(topic_id,major_id,major_name,department_id,status,reject_reason,reject_attachment_path,reviewer_id,review_time,create_time,update_time)
SELECT p.id, CAST(j.major_id AS UNSIGNED), o.name, o.parent_id, CASE WHEN p.status IN (0,1,2) THEN p.status ELSE 0 END,p.reject_reason,p.reject_attachment_path,p.reviewer_id,p.review_time,p.create_time,p.update_time
FROM project_topic p JOIN JSON_TABLE(CONCAT('[',p.target_major_ids,']'),'$[*]' COLUMNS(major_id VARCHAR(30) PATH '$')) j
JOIN organization o ON o.id=CAST(j.major_id AS UNSIGNED) AND o.org_type='MAJOR';
INSERT IGNORE INTO teacher_qualification_major_review(qualification_id,teacher_id,major_id,major_name,department_id,status,reject_reason,reject_attachment_path,reviewer_id,review_time,create_time,update_time)
SELECT q.id,q.teacher_id,CAST(j.major_id AS UNSIGNED),o.name,o.parent_id,CASE WHEN q.status IN (0,1,2) THEN q.status ELSE 0 END,q.reject_reason,q.reject_attachment_path,q.reviewer_id,q.review_time,q.create_time,q.update_time
FROM teacher_qualification q JOIN JSON_TABLE(CONCAT('[',q.major_ids,']'),'$[*]' COLUMNS(major_id VARCHAR(30) PATH '$')) j
JOIN organization o ON o.id=CAST(j.major_id AS UNSIGNED) AND o.org_type='MAJOR';

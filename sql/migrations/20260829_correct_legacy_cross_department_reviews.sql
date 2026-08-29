-- 修正首次专业审核迁移造成的历史跨系审核继承问题。
-- 规则：仅当旧审核人是学院管理员，或旧审核人的 org_id 与该专业所属系一致时，才继承旧通过/不通过结论；
-- 其他专业统一改为“待所属系复核”(status=0)。这避免历史错误审核扩散为有效权限。

CREATE TABLE IF NOT EXISTS project_topic_major_review_before_scope_fix_20260829 AS
SELECT * FROM project_topic_major_review;
CREATE TABLE IF NOT EXISTS teacher_qualification_major_review_before_scope_fix_20260829 AS
SELECT * FROM teacher_qualification_major_review;

UPDATE project_topic_major_review r
JOIN project_topic p ON p.id = r.topic_id
LEFT JOIN sys_user reviewer ON reviewer.id = p.reviewer_id
SET r.status = CASE
        WHEN p.status NOT IN (1,2) THEN 0
        WHEN reviewer.role_codes LIKE '%COLLEGE_ADMIN%' THEN p.status
        WHEN reviewer.org_id = r.department_id THEN p.status
        ELSE 0 END,
    r.reject_reason = CASE
        WHEN p.status = 2 AND (reviewer.role_codes LIKE '%COLLEGE_ADMIN%' OR reviewer.org_id = r.department_id) THEN p.reject_reason
        ELSE NULL END,
    r.reject_attachment_path = CASE
        WHEN p.status = 2 AND (reviewer.role_codes LIKE '%COLLEGE_ADMIN%' OR reviewer.org_id = r.department_id) THEN p.reject_attachment_path
        ELSE NULL END,
    r.reviewer_id = CASE
        WHEN reviewer.role_codes LIKE '%COLLEGE_ADMIN%' OR reviewer.org_id = r.department_id THEN p.reviewer_id
        ELSE NULL END,
    r.review_time = CASE
        WHEN reviewer.role_codes LIKE '%COLLEGE_ADMIN%' OR reviewer.org_id = r.department_id THEN p.review_time
        ELSE NULL END
WHERE r.reviewer_id <=> p.reviewer_id;

UPDATE teacher_qualification_major_review r
JOIN teacher_qualification q ON q.id = r.qualification_id
LEFT JOIN sys_user reviewer ON reviewer.id = q.reviewer_id
SET r.status = CASE
        WHEN q.status NOT IN (1,2) THEN 0
        WHEN reviewer.role_codes LIKE '%COLLEGE_ADMIN%' THEN q.status
        WHEN reviewer.org_id = r.department_id THEN q.status
        ELSE 0 END,
    r.reject_reason = CASE
        WHEN q.status = 2 AND (reviewer.role_codes LIKE '%COLLEGE_ADMIN%' OR reviewer.org_id = r.department_id) THEN q.reject_reason
        ELSE NULL END,
    r.reject_attachment_path = CASE
        WHEN q.status = 2 AND (reviewer.role_codes LIKE '%COLLEGE_ADMIN%' OR reviewer.org_id = r.department_id) THEN q.reject_attachment_path
        ELSE NULL END,
    r.reviewer_id = CASE
        WHEN reviewer.role_codes LIKE '%COLLEGE_ADMIN%' OR reviewer.org_id = r.department_id THEN q.reviewer_id
        ELSE NULL END,
    r.review_time = CASE
        WHEN reviewer.role_codes LIKE '%COLLEGE_ADMIN%' OR reviewer.org_id = r.department_id THEN q.review_time
        ELSE NULL END
WHERE r.reviewer_id <=> q.reviewer_id;

-- 同步主表汇总状态：有待复核即显示待审核；全部完成后，至少一个通过则为通过，否则为不通过。
UPDATE project_topic p
SET p.status = CASE WHEN p.status = 3 THEN 3
    WHEN EXISTS (SELECT 1 FROM project_topic_major_review r WHERE r.topic_id = p.id AND r.status = 0) THEN 0
    WHEN EXISTS (SELECT 1 FROM project_topic_major_review r WHERE r.topic_id = p.id AND r.status = 1) THEN 1
    ELSE 2 END;

UPDATE teacher_qualification q
SET q.status = CASE WHEN q.status = 3 THEN 3
    WHEN EXISTS (SELECT 1 FROM teacher_qualification_major_review r WHERE r.qualification_id = q.id AND r.status = 0) THEN 0
    WHEN EXISTS (SELECT 1 FROM teacher_qualification_major_review r WHERE r.qualification_id = q.id AND r.status = 1) THEN 1
    ELSE 2 END;

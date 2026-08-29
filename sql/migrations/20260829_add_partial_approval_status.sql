-- 新增汇总状态 4：部分通过（至少一个专业通过，且另有待审核或不通过专业）。
-- 课题与资质的真正可用权限仍以 *_major_review.status 为准；主表 status 仅用于汇总展示。
UPDATE project_topic p
SET p.status = CASE WHEN p.status = 3 THEN 3
    WHEN EXISTS (SELECT 1 FROM project_topic_major_review r WHERE r.topic_id=p.id AND r.status=1)
     AND EXISTS (SELECT 1 FROM project_topic_major_review r WHERE r.topic_id=p.id AND r.status IN (0,2)) THEN 4
    WHEN EXISTS (SELECT 1 FROM project_topic_major_review r WHERE r.topic_id=p.id AND r.status=0) THEN 0
    WHEN EXISTS (SELECT 1 FROM project_topic_major_review r WHERE r.topic_id=p.id AND r.status=1) THEN 1
    ELSE 2 END;
UPDATE teacher_qualification q
SET q.status = CASE WHEN q.status = 3 THEN 3
    WHEN EXISTS (SELECT 1 FROM teacher_qualification_major_review r WHERE r.qualification_id=q.id AND r.status=1)
     AND EXISTS (SELECT 1 FROM teacher_qualification_major_review r WHERE r.qualification_id=q.id AND r.status IN (0,2)) THEN 4
    WHEN EXISTS (SELECT 1 FROM teacher_qualification_major_review r WHERE r.qualification_id=q.id AND r.status=0) THEN 0
    WHEN EXISTS (SELECT 1 FROM teacher_qualification_major_review r WHERE r.qualification_id=q.id AND r.status=1) THEN 1
    ELSE 2 END;

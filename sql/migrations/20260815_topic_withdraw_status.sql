-- 2026-08-15: status=3 no longer means "已选用"; it means "已撤销".
-- status 4 is no longer used by the topic workflow.
ALTER TABLE project_topic
    MODIFY COLUMN status TINYINT DEFAULT 0 NULL COMMENT '状态: 0-待审核, 1-通过, 2-不通过, 3-已撤销';

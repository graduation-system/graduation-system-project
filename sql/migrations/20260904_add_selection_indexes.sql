-- 志愿选题查询优化索引
-- 说明：本文件仅供手动执行，当前未执行。
-- 数据库：graduation_system_backup
-- 设计为可重复执行：索引已存在时跳过。

USE graduation_system_backup;

DELIMITER $$

DROP PROCEDURE IF EXISTS add_selection_indexes $$
CREATE PROCEDURE add_selection_indexes()
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE()
          AND table_name = 'student_selection'
          AND index_name = 'idx_student_phase_status'
    ) THEN
        ALTER TABLE student_selection
            ADD INDEX idx_student_phase_status (student_id, selection_phase, status);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE()
          AND table_name = 'student_selection'
          AND index_name = 'idx_topic_status'
    ) THEN
        ALTER TABLE student_selection
            ADD INDEX idx_topic_status (topic_id, status);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE()
          AND table_name = 'project_topic'
          AND index_name = 'idx_target_grade_status'
    ) THEN
        ALTER TABLE project_topic
            ADD INDEX idx_target_grade_status (target_grade, status);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE()
          AND table_name = 'time_node'
          AND index_name = 'idx_grade_node_code'
    ) THEN
        ALTER TABLE time_node
            ADD INDEX idx_grade_node_code (target_grade, node_code);
    END IF;
END $$

CALL add_selection_indexes() $$
DROP PROCEDURE add_selection_indexes $$

DELIMITER ;

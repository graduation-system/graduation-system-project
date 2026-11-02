-- Recalculate project_topic.selected_count from current accepted selections.
USE graduation_system_backup;

UPDATE project_topic p
LEFT JOIN (
    SELECT topic_id, COUNT(DISTINCT student_id) AS accepted_count
    FROM student_selection
    WHERE status = 1
    GROUP BY topic_id
) c ON c.topic_id = p.id
SET p.selected_count = COALESCE(c.accepted_count, 0);

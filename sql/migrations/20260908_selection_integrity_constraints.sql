-- Selection integrity migration. Historical rows are retained.
-- The caller selects the target database so this script also supports MYSQL_DATABASE overrides.

CREATE TABLE IF NOT EXISTS student_selection_integrity_backup_20260908 LIKE student_selection;
INSERT IGNORE INTO student_selection_integrity_backup_20260908
    (id, student_id, student_name, student_no, grade, major_id, major_name,
     topic_id, topic_name, teacher_id, teacher_name, volunteer_order,
     selection_phase, status, create_time, update_time)
SELECT s.id, s.student_id, s.student_name, s.student_no, s.grade, s.major_id, s.major_name,
       s.topic_id, s.topic_name, s.teacher_id, s.teacher_name, s.volunteer_order,
       s.selection_phase, s.status, s.create_time, s.update_time
FROM student_selection s;

CREATE TABLE IF NOT EXISTS mentor_assignment_integrity_backup_20260908 LIKE mentor_assignment;
INSERT IGNORE INTO mentor_assignment_integrity_backup_20260908
    (id, student_id, student_name, student_no, grade, topic_id, topic_name,
     teacher_id, teacher_name, assignment_phase, assign_method, status,
     is_publicized, create_time, update_time)
SELECT a.id, a.student_id, a.student_name, a.student_no, a.grade, a.topic_id, a.topic_name,
       a.teacher_id, a.teacher_name, a.assignment_phase, a.assign_method, a.status,
       a.is_publicized, a.create_time, a.update_time
FROM mentor_assignment a;

-- Keep one accepted selection per topic. Newer update/create time wins; id breaks ties.
DROP TEMPORARY TABLE IF EXISTS selection_integrity_losers;
CREATE TEMPORARY TABLE selection_integrity_losers (id BIGINT PRIMARY KEY);
INSERT INTO selection_integrity_losers (id)
SELECT id
FROM (
    SELECT id,
           ROW_NUMBER() OVER (
               PARTITION BY topic_id
               ORDER BY update_time DESC, create_time DESC, id DESC
           ) AS winner_rank
    FROM student_selection
    WHERE status = 1
) ranked
WHERE winner_rank > 1;
UPDATE student_selection s
INNER JOIN selection_integrity_losers l ON l.id = s.id
SET s.status = 4,
    s.update_time = NOW();
DROP TEMPORARY TABLE selection_integrity_losers;

-- Keep one accepted selection per student as well, because the database
-- constraint below enforces one final topic for each student.
DROP TEMPORARY TABLE IF EXISTS selection_student_integrity_losers;
CREATE TEMPORARY TABLE selection_student_integrity_losers (id BIGINT PRIMARY KEY);
INSERT INTO selection_student_integrity_losers (id)
SELECT id
FROM (
    SELECT id,
           ROW_NUMBER() OVER (
               PARTITION BY student_id
               ORDER BY update_time DESC, create_time DESC, id DESC
           ) AS winner_rank
    FROM student_selection
    WHERE status = 1
) ranked
WHERE winner_rank > 1;
UPDATE student_selection s
INNER JOIN selection_student_integrity_losers l ON l.id = s.id
SET s.status = 4,
    s.update_time = NOW();
DROP TEMPORARY TABLE selection_student_integrity_losers;

-- Remove duplicate active submissions before adding the phase/order and
-- phase/topic indexes. Accepted rows take precedence over pending rows.
DROP TEMPORARY TABLE IF EXISTS selection_active_order_losers;
CREATE TEMPORARY TABLE selection_active_order_losers (id BIGINT PRIMARY KEY);
INSERT INTO selection_active_order_losers (id)
SELECT id
FROM (
    SELECT id,
           ROW_NUMBER() OVER (
               PARTITION BY student_id, selection_phase, volunteer_order
               ORDER BY CASE WHEN status = 1 THEN 0 ELSE 1 END,
                        update_time DESC, create_time DESC, id DESC
           ) AS winner_rank
    FROM student_selection
    WHERE status IN (0, 1)
) ranked
WHERE winner_rank > 1;
UPDATE student_selection s
INNER JOIN selection_active_order_losers l ON l.id = s.id
SET s.status = 4,
    s.update_time = NOW();
DROP TEMPORARY TABLE selection_active_order_losers;

DROP TEMPORARY TABLE IF EXISTS selection_active_topic_losers;
CREATE TEMPORARY TABLE selection_active_topic_losers (id BIGINT PRIMARY KEY);
INSERT INTO selection_active_topic_losers (id)
SELECT id
FROM (
    SELECT id,
           ROW_NUMBER() OVER (
               PARTITION BY student_id, selection_phase, topic_id
               ORDER BY CASE WHEN status = 1 THEN 0 ELSE 1 END,
                        update_time DESC, create_time DESC, id DESC
           ) AS winner_rank
    FROM student_selection
    WHERE status IN (0, 1)
) ranked
WHERE winner_rank > 1;
UPDATE student_selection s
INNER JOIN selection_active_topic_losers l ON l.id = s.id
SET s.status = 4,
    s.update_time = NOW();
DROP TEMPORARY TABLE selection_active_topic_losers;

-- Keep the denormalized topic count consistent after invalidating duplicates.
UPDATE project_topic p
LEFT JOIN (
    SELECT topic_id, COUNT(DISTINCT student_id) AS accepted_count
    FROM student_selection
    WHERE status = 1
    GROUP BY topic_id
) c ON c.topic_id = p.id
SET p.selected_count = COALESCE(c.accepted_count, 0);

ALTER TABLE student_selection
    MODIFY COLUMN status TINYINT DEFAULT 0 NULL COMMENT '0=pending, 1=accepted, 2=rejected, 3=adjusted, 4=historical-invalid';

ALTER TABLE mentor_assignment
    MODIFY COLUMN status TINYINT DEFAULT 0 NULL COMMENT '0=pending, 1=assigned, 2=publicized, 3=effective, 4=historical-invalid';

-- A mentor assignment is current only when it matches an accepted selection.
UPDATE mentor_assignment a
LEFT JOIN student_selection s
  ON s.student_id = a.student_id
 AND s.topic_id = a.topic_id
 AND s.status = 1
SET a.status = 4,
    a.update_time = NOW()
WHERE a.status IN (1, 2, 3)
  AND s.id IS NULL;

DROP TEMPORARY TABLE IF EXISTS assignment_integrity_losers;
CREATE TEMPORARY TABLE assignment_integrity_losers (id BIGINT PRIMARY KEY);
INSERT INTO assignment_integrity_losers (id)
SELECT id
FROM (
    SELECT id,
           ROW_NUMBER() OVER (
               PARTITION BY student_id
               ORDER BY id
           ) AS student_rank,
           ROW_NUMBER() OVER (
               PARTITION BY topic_id
               ORDER BY id
           ) AS topic_rank
    FROM mentor_assignment
    WHERE status IN (1, 2, 3)
) ranked
WHERE student_rank > 1 OR topic_rank > 1;
UPDATE mentor_assignment a
INNER JOIN assignment_integrity_losers l ON l.id = a.id
SET a.status = 4,
    a.update_time = NOW();
DROP TEMPORARY TABLE assignment_integrity_losers;

-- Add generated key columns only once so this migration can be rerun safely.
DROP PROCEDURE IF EXISTS add_selection_integrity_columns;
DELIMITER $$
CREATE PROCEDURE add_selection_integrity_columns()
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'student_selection'
          AND column_name = 'active_phase_key'
    ) THEN
        ALTER TABLE student_selection
            ADD COLUMN active_phase_key TINYINT GENERATED ALWAYS AS
                (CASE WHEN status IN (0, 1) THEN 1 ELSE NULL END) STORED;
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'student_selection'
          AND column_name = 'accepted_key'
    ) THEN
        ALTER TABLE student_selection
            ADD COLUMN accepted_key TINYINT GENERATED ALWAYS AS
                (CASE WHEN status = 1 THEN 1 ELSE NULL END) STORED;
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'student_selection'
          AND index_name = 'uk_selection_student_phase_order'
    ) THEN
        ALTER TABLE student_selection
            ADD UNIQUE KEY uk_selection_student_phase_order
                (student_id, selection_phase, volunteer_order, active_phase_key);
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'student_selection'
          AND index_name = 'uk_selection_student_phase_topic'
    ) THEN
        ALTER TABLE student_selection
            ADD UNIQUE KEY uk_selection_student_phase_topic
                (student_id, selection_phase, topic_id, active_phase_key);
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'student_selection'
          AND index_name = 'uk_selection_student_accepted'
    ) THEN
        ALTER TABLE student_selection
            ADD UNIQUE KEY uk_selection_student_accepted (student_id, accepted_key);
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'student_selection'
          AND index_name = 'uk_selection_topic_accepted'
    ) THEN
        ALTER TABLE student_selection
            ADD UNIQUE KEY uk_selection_topic_accepted (topic_id, accepted_key);
    END IF;
END$$
DELIMITER ;
CALL add_selection_integrity_columns();
DROP PROCEDURE add_selection_integrity_columns;

DROP PROCEDURE IF EXISTS add_assignment_integrity_columns;
DELIMITER $$
CREATE PROCEDURE add_assignment_integrity_columns()
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'mentor_assignment'
          AND column_name = 'active_assignment_key'
    ) THEN
        ALTER TABLE mentor_assignment
            ADD COLUMN active_assignment_key TINYINT GENERATED ALWAYS AS
                (CASE WHEN status IN (1, 2, 3) THEN 1 ELSE NULL END) STORED;
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'mentor_assignment'
          AND index_name = 'uk_assignment_student_active'
    ) THEN
        ALTER TABLE mentor_assignment
            ADD UNIQUE KEY uk_assignment_student_active (student_id, active_assignment_key);
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'mentor_assignment'
          AND index_name = 'uk_assignment_topic_active'
    ) THEN
        ALTER TABLE mentor_assignment
            ADD UNIQUE KEY uk_assignment_topic_active (topic_id, active_assignment_key);
    END IF;
END$$
DELIMITER ;
CALL add_assignment_integrity_columns();
DROP PROCEDURE add_assignment_integrity_columns;

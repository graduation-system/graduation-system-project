-- =============================================
-- 毕业设计管理系统 - 数据库初始化脚本
-- 数据库: MySQL 8.0+
-- 字符集: utf8mb4
-- =============================================

CREATE DATABASE IF NOT EXISTS graduation_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE graduation_system;

-- ----------------------------
-- 1. 组织机构表 (organization)
-- ----------------------------
DROP TABLE IF EXISTS `organization`;
CREATE TABLE `organization` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '机构ID',
  `name` varchar(100) NOT NULL COMMENT '机构名称',
  `org_type` varchar(20) NOT NULL COMMENT '机构类型: COLLEGE-学院, DEPT-系, MAJOR-专业',
  `parent_id` bigint DEFAULT NULL COMMENT '父机构ID',
  `code` varchar(50) DEFAULT NULL COMMENT '机构编码',
  `sort_order` int DEFAULT 0 COMMENT '排序',
  `status` tinyint DEFAULT 1 COMMENT '状态: 0-禁用, 1-正常',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_parent` (`parent_id`),
  KEY `idx_type` (`org_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='组织机构表';

-- ----------------------------
-- 2. 用户表 (sys_user)
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) NOT NULL COMMENT '用户名(学号/工号)',
  `password` varchar(100) NOT NULL COMMENT '密码(加密)',
  `real_name` varchar(50) DEFAULT NULL COMMENT '真实姓名',
  `org_id` bigint DEFAULT NULL COMMENT '所属机构ID',
  `org_type` varchar(20) DEFAULT NULL COMMENT '所属机构类型: DEPT/MAJOR',
  `role_codes` varchar(500) DEFAULT 'USER' COMMENT '角色编码,逗号分隔 USER,TEACHER,DEPT_ADMIN,College_ADMIN',
  `gender` varchar(10) DEFAULT NULL COMMENT '性别',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `grade` varchar(20) DEFAULT NULL COMMENT '年级(学生用)',
  `advisor_id` bigint DEFAULT NULL COMMENT '本科导师ID(学生用)',
  `status` tinyint DEFAULT 1 COMMENT '状态: 0-禁用, 1-正常',
  `is_double_innovation` tinyint DEFAULT 0 COMMENT '是否双创立项: 0-否, 1-是',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_org` (`org_id`),
  KEY `idx_role` (`role_codes`(100)),
  KEY `idx_grade` (`grade`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- ----------------------------
-- 3. 时间节点表 (time_node)
-- ----------------------------
DROP TABLE IF EXISTS `time_node`;
CREATE TABLE `time_node` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '节点ID',
  `node_code` varchar(50) NOT NULL COMMENT '节点编码',
  `node_name` varchar(100) NOT NULL COMMENT '节点名称',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `target_grade` varchar(50) DEFAULT NULL COMMENT '适用年级,null表示全院',
  `scope_type` varchar(20) DEFAULT 'ALL' COMMENT '适用范围: ALL-全院, DEPT-指定系, GRADE-指定年级',
  `scope_ids` varchar(500) DEFAULT NULL COMMENT '适用范围ID列表,逗号分隔',
  `status` tinyint DEFAULT 1 COMMENT '状态: 0-关闭, 1-开启',
  `description` varchar(500) DEFAULT NULL COMMENT '说明',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `uk_code` (`node_code`, `target_grade`(10))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='时间节点表';

-- ----------------------------
-- 4. 导师资格申报表 (teacher_qualification)
-- ----------------------------
DROP TABLE IF EXISTS `teacher_qualification`;
CREATE TABLE `teacher_qualification` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '申报ID',
  `teacher_id` bigint NOT NULL COMMENT '申报教师ID',
  `teacher_name` varchar(50) NOT NULL COMMENT '教师姓名',
  `teacher_no` varchar(50) NOT NULL COMMENT '工号',
  `dept_id` bigint DEFAULT NULL COMMENT '所属系ID',
  `major_id` bigint NOT NULL COMMENT '申报专业ID',
  `major_name` varchar(100) NOT NULL COMMENT '申报专业名称',
  `academic_year` varchar(20) NOT NULL COMMENT '申报学年',
  `research_direction` varchar(500) NOT NULL COMMENT '研究方向',
  `guidance_history` text COMMENT '近三年指导毕设情况',
  `research_achievements` text COMMENT '近三年科研成果',
  `attachment_path` varchar(500) DEFAULT NULL COMMENT '附件路径',
  `status` tinyint DEFAULT 0 COMMENT '状态: 0-待审核, 1-通过, 2-不通过',
  `reject_reason` varchar(500) DEFAULT NULL COMMENT '不通过原因',
  `reviewer_id` bigint DEFAULT NULL COMMENT '审核人ID',
  `review_time` datetime DEFAULT NULL COMMENT '审核时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_teacher` (`teacher_id`),
  KEY `idx_major` (`major_id`),
  KEY `idx_year` (`academic_year`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='导师资格申报表';

-- ----------------------------
-- 5. 课题申报表 (project_topic)
-- ----------------------------
DROP TABLE IF EXISTS `project_topic`;
CREATE TABLE `project_topic` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '课题ID',
  `topic_code` varchar(50) NOT NULL COMMENT '课题编号',
  `topic_name` varchar(200) NOT NULL COMMENT '课题名称',
  `major_id` bigint NOT NULL COMMENT '所属专业ID',
  `major_name` varchar(100) NOT NULL COMMENT '所属专业名称',
  `target_major_ids` varchar(500) DEFAULT NULL COMMENT '面向专业ID列表,逗号分隔',
  `target_major_names` varchar(500) DEFAULT NULL COMMENT '面向专业名称列表',
  `topic_type` varchar(50) NOT NULL COMMENT '课题类型: DESIGN-工程设计, THEORY-理论研究, APPLICATION-应用开发, OTHER-其他',
  `is_enterprise` tinyint DEFAULT 0 COMMENT '是否校企协同: 0-否, 1-是',
  `enterprise_name` varchar(200) DEFAULT NULL COMMENT '企业名称',
  `abstract_content` text NOT NULL COMMENT '研究内容摘要',
  `tech_route` text COMMENT '技术路线',
  `expected_result` text COMMENT '预期成果',
  `difficulty_level` varchar(10) NOT NULL COMMENT '难度等级: A/B/C',
  `teacher_id` bigint NOT NULL COMMENT '申报教师ID',
  `teacher_name` varchar(50) NOT NULL COMMENT '申报教师姓名',
  `dept_id` bigint DEFAULT NULL COMMENT '所属系ID',
  `status` tinyint DEFAULT 0 COMMENT '状态: 0-待审核, 1-通过, 2-不通过, 3-已选用, 4-已停用',
  `reject_reason` varchar(500) DEFAULT NULL COMMENT '不通过原因',
  `reviewer_id` bigint DEFAULT NULL COMMENT '审核人ID',
  `review_time` datetime DEFAULT NULL COMMENT '审核时间',
  `selected_count` int DEFAULT 0 COMMENT '已选学生数',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_topic_code` (`topic_code`),
  KEY `idx_teacher` (`teacher_id`),
  KEY `idx_major` (`major_id`),
  KEY `idx_status` (`status`),
  KEY `idx_dept` (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课题申报表';

-- ----------------------------
-- 6. 选题记录表 (student_selection)
-- ----------------------------
DROP TABLE IF EXISTS `student_selection`;
CREATE TABLE `student_selection` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `student_id` bigint NOT NULL COMMENT '学生ID',
  `student_name` varchar(50) NOT NULL COMMENT '学生姓名',
  `student_no` varchar(50) NOT NULL COMMENT '学号',
  `grade` varchar(20) DEFAULT NULL COMMENT '年级',
  `major_id` bigint DEFAULT NULL COMMENT '专业ID',
  `major_name` varchar(100) DEFAULT NULL COMMENT '专业名称',
  `topic_id` bigint NOT NULL COMMENT '课题ID',
  `topic_name` varchar(200) NOT NULL COMMENT '课题名称',
  `teacher_id` bigint NOT NULL COMMENT '指导教师ID',
  `teacher_name` varchar(50) NOT NULL COMMENT '指导教师姓名',
  `volunteer_order` int NOT NULL COMMENT '志愿顺序: 1/2/3...',
  `selection_phase` varchar(20) NOT NULL COMMENT '选题阶段: PHASE1/PHASE2/PHASE3/PHASE4',
  `status` tinyint DEFAULT 0 COMMENT '状态: 0-待确认, 1-已录取, 2-已拒绝, 3-已退选',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_student` (`student_id`),
  KEY `idx_topic` (`topic_id`),
  KEY `idx_teacher` (`teacher_id`),
  KEY `idx_grade` (`grade`),
  KEY `idx_phase` (`selection_phase`),
  KEY `idx_volunteer` (`student_id`, `volunteer_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生选题记录表';

-- ----------------------------
-- 7. 导师分配表 (mentor_assignment)
-- ----------------------------
DROP TABLE IF EXISTS `mentor_assignment`;
CREATE TABLE `mentor_assignment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '分配ID',
  `student_id` bigint NOT NULL COMMENT '学生ID',
  `student_name` varchar(50) NOT NULL COMMENT '学生姓名',
  `student_no` varchar(50) NOT NULL COMMENT '学号',
  `grade` varchar(20) DEFAULT NULL COMMENT '年级',
  `topic_id` bigint NOT NULL COMMENT '课题ID',
  `topic_name` varchar(200) NOT NULL COMMENT '课题名称',
  `teacher_id` bigint NOT NULL COMMENT '导师ID',
  `teacher_name` varchar(50) NOT NULL COMMENT '导师姓名',
  `assignment_phase` varchar(20) NOT NULL COMMENT '分配阶段: PHASE1/PHASE2/PHASE3/PHASE4',
  `assign_method` varchar(50) NOT NULL COMMENT '分配方式: AUTO-自动, CONFIRM-确认, MANUAL-手动',
  `status` tinyint DEFAULT 0 COMMENT '状态: 0-待分配, 1-已分配, 2-已公示, 3-已生效',
  `is_publicized` tinyint DEFAULT 0 COMMENT '是否已公示: 0-否, 1-是',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_student` (`student_id`),
  KEY `idx_teacher` (`teacher_id`),
  KEY `idx_topic` (`topic_id`),
  KEY `idx_grade` (`grade`),
  KEY `idx_phase` (`assignment_phase`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='导师分配表';

-- ----------------------------
-- 8. 操作日志表 (operation_log)
-- ----------------------------
DROP TABLE IF EXISTS `operation_log`;
CREATE TABLE `operation_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `user_id` bigint NOT NULL COMMENT '操作人ID',
  `user_name` varchar(50) NOT NULL COMMENT '操作人姓名',
  `operation_type` varchar(50) NOT NULL COMMENT '操作类型',
  `operation_desc` varchar(500) DEFAULT NULL COMMENT '操作描述',
  `target_type` varchar(50) DEFAULT NULL COMMENT '目标类型: QUALIFICATION/TOPIC/SELECTION/ASSIGNMENT',
  `target_id` bigint DEFAULT NULL COMMENT '目标ID',
  `ip_address` varchar(50) DEFAULT NULL COMMENT 'IP地址',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_type` (`operation_type`),
  KEY `idx_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- ----------------------------
-- 10. 双创立项申请表 (double_innovation_application)
-- ----------------------------
DROP TABLE IF EXISTS `double_innovation_application`;
CREATE TABLE `double_innovation_application` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '申请ID',
  `student_id` bigint NOT NULL COMMENT '学生ID',
  `student_name` varchar(50) NOT NULL COMMENT '学生姓名',
  `student_no` varchar(50) NOT NULL COMMENT '学号',
  `grade` varchar(20) DEFAULT NULL COMMENT '年级',
  `reason` text COMMENT '申请说明',
  `achievements` text COMMENT '相关成果',
  `attachment_path` varchar(500) DEFAULT NULL COMMENT '附件路径',
  `status` tinyint DEFAULT 0 COMMENT '状态: 0-待审核, 1-通过, 2-不通过',
  `reviewer_id` bigint DEFAULT NULL COMMENT '审核人ID',
  `review_time` datetime DEFAULT NULL COMMENT '审核时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_student` (`student_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='双创立项申请表';

-- ----------------------------
-- 9. 角色权限表 (sys_role)
-- ----------------------------
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_code` varchar(50) NOT NULL COMMENT '角色编码',
  `role_name` varchar(100) NOT NULL COMMENT '角色名称',
  `description` varchar(500) DEFAULT NULL COMMENT '描述',
  `status` tinyint DEFAULT 1 COMMENT '状态: 0-禁用, 1-正常',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- ----------------------------
-- 插入初始数据
-- ID 映射:
-- organization: 1=学院, 2=计系, 3=软工系, 4=AI系, 5=网安系, 6=计科, 7=物联, 8=软工, 9=数媒, 10=AI, 11=大数据, 12=网安专
-- sys_user: 1=admin, 2-5=系管理员, 6-11=教师(t001-t006), 12-19=2021级学生, 20-21=2022级学生
-- project_topic: 1-14 (按INSERT顺序)
-- ----------------------------

-- 角色数据
INSERT INTO `sys_role` (`role_code`, `role_name`, `description`) VALUES
('STUDENT', '学生', '毕业设计学生，可进行选题操作'),
('TEACHER', '教师', '具有导师资格的教师，可申报课题和指导学生'),
('DEPT_ADMIN', '系管理员', '管理本系毕业设计相关工作'),
('COLLEGE_ADMIN', '学院管理员', '管理学院全部毕业设计相关工作');

-- 组织机构数据
INSERT INTO `organization` (`id`, `name`, `org_type`, `code`, `sort_order`) VALUES
(1, '计算机与人工智能学院', 'COLLEGE', 'COL001', 0);

INSERT INTO `organization` (`id`, `name`, `org_type`, `parent_id`, `code`, `sort_order`) VALUES
(2, '计算机系', 'DEPT', 1, 'DEPT001', 0),
(3, '软件工程系', 'DEPT', 1, 'DEPT002', 1),
(4, '人工智能系', 'DEPT', 1, 'DEPT003', 2),
(5, '网络安全系', 'DEPT', 1, 'DEPT004', 3);

INSERT INTO `organization` (`id`, `name`, `org_type`, `parent_id`, `code`, `sort_order`) VALUES
(6, '计算机科学与技术', 'MAJOR', 2, 'MAJ001', 0),
(7, '物联网工程', 'MAJOR', 2, 'MAJ002', 1),
(8, '软件工程', 'MAJOR', 3, 'MAJ003', 0),
(9, '数字媒体技术', 'MAJOR', 3, 'MAJ004', 1),
(10, '人工智能', 'MAJOR', 4, 'MAJ005', 0),
(11, '数据科学与大数据技术', 'MAJOR', 4, 'MAJ006', 1),
(12, '网络空间安全', 'MAJOR', 5, 'MAJ007', 0);

-- 用户数据
-- 密码统一为 admin123 (BCrypt: $2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi)
INSERT INTO `sys_user` (`id`, `username`, `password`, `real_name`, `org_id`, `role_codes`, `gender`, `phone`, `email`, `grade`, `advisor_id`, `status`, `is_double_innovation`) VALUES
(1, 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '系统管理员', 1, 'COLLEGE_ADMIN,TEACHER', '男', '13800138000', 'admin@tjut.edu.cn', null, null, 1, 0),
(2, 'dept_admin_cs', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '张主任', 2, 'DEPT_ADMIN,TEACHER', '男', '13800138001', 'dept_cs@tjut.edu.cn', null, null, 1, 0),
(3, 'dept_admin_se', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '李主任', 3, 'DEPT_ADMIN,TEACHER', '女', '13800138002', 'dept_se@tjut.edu.cn', null, null, 1, 0),
(4, 'dept_admin_ai', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '王主任', 4, 'DEPT_ADMIN,TEACHER', '男', '13800138003', 'dept_ai@tjut.edu.cn', null, null, 1, 0),
(5, 'dept_admin_ns', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '赵主任', 5, 'DEPT_ADMIN,TEACHER', '女', '13800138004', 'dept_ns@tjut.edu.cn', null, null, 1, 0),
-- 教师 (org_id 指向对应专业)
(6, 't001', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '刘教授', 6, 'TEACHER', '男', '13900139001', 'liu@tjut.edu.cn', null, null, 1, 0),
(7, 't002', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '陈副教授', 6, 'TEACHER', '女', '13900139002', 'chen@tjut.edu.cn', null, null, 1, 0),
(8, 't003', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '王老师', 8, 'TEACHER', '男', '13900139003', 'wang@tjut.edu.cn', null, null, 1, 0),
(9, 't004', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '李老师', 10, 'TEACHER', '女', '13900139004', 'li@tjut.edu.cn', null, null, 1, 0),
(10, 't005', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '张老师', 7, 'TEACHER', '男', '13900139005', 'zhang@tjut.edu.cn', null, null, 1, 0),
(11, 't006', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '杨老师', 9, 'TEACHER', '女', '13900139006', 'yang@tjut.edu.cn', null, null, 1, 0),
-- 2021级学生
(12, '2021001', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '赵小明', 6, 'STUDENT', '男', '13700137001', 'zs@stu.edu.cn', '2021', null, 1, 0),
(13, '2021002', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '钱小红', 6, 'STUDENT', '女', '13700137002', 'qs@stu.edu.cn', '2021', null, 1, 0),
(14, '2021003', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '孙小蓝', 6, 'STUDENT', '男', '13700137003', 'sun@stu.edu.cn', '2021', null, 1, 0),
(15, '2021004', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '李小绿', 8, 'STUDENT', '女', '13700137004', 'liu@stu.edu.cn', '2021', null, 1, 0),
(16, '2021005', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '周小橙', 8, 'STUDENT', '男', '13700137005', 'zhou@stu.edu.cn', '2021', null, 1, 0),
(17, '2021006', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '吴小紫', 10, 'STUDENT', '女', '13700137006', 'wu@stu.edu.cn', '2021', null, 1, 0),
(18, '2021007', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '郑小粉', 10, 'STUDENT', '男', '13700137007', 'zheng@stu.edu.cn', '2021', null, 1, 0),
(19, '2021008', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '孙小银', 7, 'STUDENT', '女', '13700137008', 'suny@stu.edu.cn', '2021', null, 1, 0),
-- 2022级学生
(20, '2022001', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '马小跃', 6, 'STUDENT', '男', '13600136001', 'ma@stu.edu.cn', '2022', null, 1, 0),
(21, '2022002', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '林小溪', 8, 'STUDENT', '女', '13600136002', 'lin@stu.edu.cn', '2022', null, 1, 0);

-- 设置部分学生的本科导师
UPDATE `sys_user` SET `advisor_id` = 6 WHERE `id` IN (12, 13);
UPDATE `sys_user` SET `advisor_id` = 8 WHERE `id` IN (15, 16);

-- 时间节点数据（使用target_grade区分年级，统一编码）
INSERT INTO `time_node` (`node_code`, `node_name`, `start_time`, `end_time`, `target_grade`, `scope_type`, `description`) VALUES
-- 全局节点（无年级限制）
('QUAL_START', '导师资格申报开始', '2025-10-01 00:00:00', '2025-10-31 23:59:59', NULL, 'ALL', '导师资格申报启动'),
('QUAL_END', '导师资格申报截止', '2025-10-31 23:59:59', NULL, NULL, 'ALL', '导师资格申报截止'),
('TOPIC_START', '课题申报开始', '2025-11-01 00:00:00', '2025-11-30 23:59:59', NULL, 'ALL', '课题申报启动'),
('TOPIC_END', '课题申报截止', '2025-11-30 23:59:59', NULL, NULL, 'ALL', '课题申报截止'),
('PUBLICIZE_START', '公示开始', '2026-04-16 00:00:00', '2026-04-20 23:59:59', NULL, 'ALL', '选题结果公示启动'),
('PUBLICIZE_END', '公示截止', '2026-04-20 23:59:59', NULL, NULL, 'ALL', '选题结果公示截止'),
-- 2021级选题阶段
('PHASE1_START', '第一阶段选题开始', '2026-03-01 00:00:00', '2026-03-15 23:59:59', '2021', 'ALL', '第一阶段:双创中心及已选导师学生选题'),
('PHASE1_END', '第一阶段选题截止', '2026-03-15 23:59:59', NULL, '2021', 'ALL', '第一阶段选题截止'),
('PHASE2_START', '第二阶段选题开始', '2026-03-16 00:00:00', '2026-03-25 23:59:59', '2021', 'ALL', '第二阶段:其他2021级学生选题'),
('PHASE2_END', '第二阶段选题截止', '2026-03-25 23:59:59', NULL, '2021', 'ALL', '第二阶段选题截止'),
('PHASE3_START', '第三阶段选题开始', '2026-03-26 00:00:00', '2026-04-05 23:59:59', '2021', 'ALL', '第三阶段:未分配学生重新选题'),
('PHASE3_END', '第三阶段选题截止', '2026-04-05 23:59:59', NULL, '2021', 'ALL', '第三阶段选题截止'),
('PHASE4_START', '第四阶段开始', '2026-04-06 00:00:00', '2026-04-15 23:59:59', '2021', 'ALL', '第四阶段:系管理员手动分配'),
('PHASE4_END', '第四阶段截止', '2026-04-15 23:59:59', NULL, '2021', 'ALL', '第四阶段截止'),
-- 2022级选题阶段
('PHASE1_START', '2022级第一阶段选题开始', '2026-04-21 00:00:00', '2026-05-05 23:59:59', '2022', 'ALL', '2022级第一阶段选题'),
('PHASE1_END', '2022级第一阶段选题截止', '2026-05-05 23:59:59', NULL, '2022', 'ALL', '2022级第一阶段选题截止'),
('PHASE2_START', '2022级第二阶段选题开始', '2026-05-06 00:00:00', '2026-05-15 23:59:59', '2022', 'ALL', '2022级第二阶段选题'),
('PHASE2_END', '2022级第二阶段选题截止', '2026-05-15 23:59:59', NULL, '2022', 'ALL', '2022级第二阶段选题截止'),
('PHASE3_START', '2022级第三阶段选题开始', '2026-05-16 00:00:00', '2026-05-25 23:59:59', '2022', 'ALL', '2022级第三阶段选题'),
('PHASE3_END', '2022级第三阶段选题截止', '2026-05-25 23:59:59', NULL, '2022', 'ALL', '2022级第三阶段选题截止'),
('PHASE4_START', '2022级第四阶段开始', '2026-05-26 00:00:00', '2026-06-05 23:59:59', '2022', 'ALL', '2022级第四阶段:系管理员手动分配'),
('PHASE4_END', '2022级第四阶段截止', '2026-06-05 23:59:59', NULL, '2022', 'ALL', '2022级第四阶段截止');

-- 导师资格申报数据
-- teacher_id: t001=6, t002=7, t003=8, t004=9, t005=10
-- dept_id: 计系=2, 软工系=3, AI系=4
-- major_id: 计科=6, 物联=7, 软工=8, AI=10
INSERT INTO `teacher_qualification` (`teacher_id`, `teacher_name`, `teacher_no`, `dept_id`, `major_id`, `major_name`, `academic_year`, `research_direction`, `guidance_history`, `research_achievements`, `status`, `reviewer_id`, `review_time`) VALUES
(6, '刘教授', 'T001', 2, 6, '计算机科学与技术', '2025-2026', '人工智能、机器学习、计算机视觉', '近三年指导毕设12人，优秀率15%', '发表SCI论文3篇，主持省部级项目2项', 1, 2, '2025-10-15 10:00:00'),
(6, '刘教授', 'T001', 2, 7, '物联网工程', '2025-2026', '物联网、边缘计算', '近三年指导毕设12人，优秀率15%', '发表SCI论文3篇，主持省部级项目2项', 1, 2, '2025-10-15 10:30:00'),
(7, '陈副教授', 'T002', 2, 6, '计算机科学与技术', '2025-2026', '数据库系统、数据挖掘', '近三年指导毕设8人，良好率80%', '发表核心期刊论文2篇', 1, 2, '2025-10-16 14:00:00'),
(8, '王老师', 'T003', 3, 8, '软件工程', '2025-2026', '软件测试、系统架构', '近三年指导毕设6人', '发表教改论文1篇', 1, 3, '2025-10-17 09:00:00'),
(9, '李老师', 'T004', 4, 10, '人工智能', '2025-2026', '深度学习、自然语言处理', '近三年指导毕设10人，优秀率20%', '发表EI论文4篇，专利3项', 1, 4, '2025-10-18 11:00:00'),
(10, '张老师', 'T005', 2, 7, '物联网工程', '2025-2026', '传感器网络、RFID技术', '', '', 0, NULL, NULL);

-- 课题申报数据 (id 自增 1-14)
-- teacher_id: 刘=6, 陈=7, 王=8, 李=9, 张=10
-- major_id: 计科=6, 物联=7, 软工=8, AI=10
-- dept_id: 计系=2, 软工系=3, AI系=4
INSERT INTO `project_topic` (`topic_code`, `topic_name`, `major_id`, `major_name`, `target_major_ids`, `target_major_names`, `topic_type`, `is_enterprise`, `enterprise_name`, `abstract_content`, `tech_route`, `expected_result`, `difficulty_level`, `teacher_id`, `teacher_name`, `dept_id`, `status`) VALUES
-- 刘教授 (id 1-7)
('TK-2025-001', '基于深度学习的图像识别系统', 6, '计算机科学与技术', '6,7,8', '计算机科学与技术,物联网工程,软件工程', 'APPLICATION', 0, NULL, '针对自然场景下的目标检测与识别问题，研究基于改进YOLOv8的实时目标检测算法，构建数据集并进行模型训练与优化，最终实现高精度、高效率的目标检测系统。', '采用PyTorch深度学习框架，基于YOLOv8算法进行改进，引入注意力机制提升小目标检测精度。使用COCO和自定义数据集进行训练，通过数据增强提升泛化能力。', '1. 目标检测系统源码 2. 训练好的模型文件 3. 技术报告 4. 学术论文1篇', 'B', 6, '刘教授', 2, 1),
('TK-2025-002', '校园智能导览系统设计', 6, '计算机科学与技术', '6,10', '计算机科学与技术,人工智能', 'APPLICATION', 1, '科大讯飞', '设计并实现一套基于微信小程序的校园智能导览系统，集成地图导航、语音讲解、景点推荐等功能，利用AI技术为用户提供个性化的校园游览体验。', '采用微信小程序框架，后端使用Spring Boot，集成百度地图API和语音合成API，利用推荐算法实现个性化景点推荐。', '1. 小程序源代码 2. 后端服务 3. 用户手册 4. 部署文档', 'C', 6, '刘教授', 2, 1),
('TK-2025-003', '基于知识图谱的智能问答系统', 6, '计算机科学与技术', '6,10', '计算机科学与技术,人工智能', 'APPLICATION', 0, NULL, '针对垂直领域的问答需求，构建领域知识图谱，研发基于知识图谱的智能问答系统。系统支持自然语言理解、知识推理和答案生成，为特定领域提供智能化的信息查询服务。', '采用Neo4j图数据库存储知识图谱，使用BERT模型进行语义理解，结合规则引擎和深度学习方法进行答案生成。', '1. 知识图谱构建工具 2. 问答系统原型 3. 技术文档', 'B', 6, '刘教授', 2, 1),
('TK-2025-004', '分布式微服务架构电商系统设计', 6, '计算机科学与技术', '6,7,8', '计算机科学与技术,物联网工程,软件工程', 'APPLICATION', 1, '京东集团', '设计并实现一个基于Spring Cloud微服务架构的电商平台，涵盖商品管理、订单处理、支付结算、用户中心等核心模块，研究微服务拆分策略和服务治理方案。', '采用Spring Cloud Alibaba微服务架构，使用Nacos作为注册中心和配置中心，Sentinel实现流量控制，Seata处理分布式事务。', '1. 电商平台完整源码 2. 微服务架构设计文档 3. 部署运维手册', 'B', 6, '刘教授', 2, 3),
('TK-2025-005', '基于机器学习的垃圾邮件过滤系统', 6, '计算机科学与技术', '6', '计算机科学与技术', 'APPLICATION', 0, NULL, '研究基于机器学习的垃圾邮件过滤方法，对比分析多种分类算法的效果，设计并实现一个高效的垃圾邮件过滤系统，提高邮件分类准确率。', '使用Python实现，对比SVM、朴素贝叶斯、LSTM等算法，采用TF-IDF和Word2Vec进行文本特征提取。', '1. 过滤系统 2. 算法对比报告', 'C', 6, '刘教授', 2, 1),
('TK-2025-006', '基于区块链的数字版权保护系统', 6, '计算机科学与技术', '6,8', '计算机科学与技术,软件工程', 'THEORY', 0, NULL, '研究区块链技术在水印保护和数字版权管理中的应用，设计一个基于区块链的数字版权存证和验证系统，解决数字内容的版权归属和侵权追踪问题。', '采用Hyperledger Fabric联盟链，研究数字水印嵌入算法和版权存证智能合约设计。', '1. 版权保护系统原型 2. 技术研究报告', 'A', 6, '刘教授', 2, 1),
('TK-2025-007', '智能家居物联网监控系统', 7, '物联网工程', '6,7', '计算机科学与技术,物联网工程', 'APPLICATION', 1, '海尔集团', '设计并实现一个基于物联网技术的智能家居监控系统，整合传感器数据采集、远程控制、异常报警等功能，构建完整的智能家居解决方案。', '使用ESP32/STM32作为硬件采集端，MQTT协议传输数据，后端采用Spring Boot+Vue实现Web管理界面。', '1. 硬件设计方案 2. 软件系统 3. 演示Demo', 'B', 6, '刘教授', 2, 1),
-- 张老师 (id 8)
('TK-2025-008', '物联网传感器网络优化研究', 7, '物联网工程', '7', '物联网工程', 'THEORY', 0, NULL, '研究物联网传感器网络的能耗优化和路由算法改进问题，提出一种新型的能量均衡路由协议，延长网络生命周期，提高数据传输效率。', '采用NS-3网络仿真平台，研究能量均衡路由算法，对比传统LEACH、PEGASIS等协议的性能。', '1. 仿真代码 2. 性能对比分析报告', 'A', 10, '张老师', 2, 1),
-- 陈副教授 (id 9-10)
('TK-2025-009', '大数据分析与可视化平台设计', 6, '计算机科学与技术', '6,8', '计算机科学与技术,软件工程', 'APPLICATION', 0, NULL, '设计并实现一个大数据分析与可视化平台，支持多源数据接入、数据清洗、统计分析、可视化展示等功能，为数据驱动决策提供支持。', '后端采用Spark+Flink进行数据处理，前端使用ECharts/D3.js进行可视化，数据库采用MySQL+HBase。', '1. 分析平台 2. 可视化组件库 3. 使用文档', 'B', 7, '陈副教授', 2, 1),
('TK-2025-010', '关系型数据库查询优化研究', 6, '计算机科学与技术', '6', '计算机科学与技术', 'THEORY', 0, NULL, '深入研究关系型数据库查询优化技术，分析执行计划生成、索引选择、连接算法优化等关键问题，提出改进的查询优化策略。', '基于MySQL源码分析，研究B+树索引优化、Join算法改进、并行查询等方向。', '1. 优化器原型 2. 实验对比报告', 'A', 7, '陈副教授', 2, 2),
-- 王老师 (id 11-12)
('TK-2025-011', '基于Vue3的企业级后台管理系统', 8, '软件工程', '6,8,9', '计算机科学与技术,软件工程,数字媒体技术', 'APPLICATION', 1, '用友网络', '设计并实现一个基于Vue3+Element Plus的企业级后台管理系统，包含权限管理、数据看板、工作流引擎等核心模块，研究前后端分离架构的最佳实践。', '前端采用Vue3+TypeScript+Pinia+Vue Router，后端采用Spring Security+JWT实现权限控制。', '1. 后台管理系统 2. 组件库 3. 开发规范文档', 'B', 8, '王老师', 3, 1),
('TK-2025-012', '软件测试自动化框架设计与实现', 8, '软件工程', '8', '软件工程', 'APPLICATION', 0, NULL, '研究软件测试自动化技术，设计并实现一个轻量级自动化测试框架，支持单元测试、接口测试和UI测试，提高软件测试效率和质量。', '基于JUnit5和TestNG构建测试框架，集成Selenium进行UI自动化测试，使用Mockito进行模拟对象测试。', '1. 测试框架 2. 示例项目 3. 使用指南', 'C', 8, '王老师', 3, 1),
-- 李老师 (id 13-14)
('TK-2025-013', '基于Transformer的自然语言处理应用', 10, '人工智能', '6,10', '计算机科学与技术,人工智能', 'APPLICATION', 0, NULL, '研究Transformer架构在自然语言处理领域的应用，针对中文文本分类、情感分析等任务进行模型微调和应用开发，探索大语言模型的落地应用。', '基于HuggingFace Transformers库，使用RoBERTa-wwm-ext模型进行中文NLP任务微调。', '1. NLP应用系统 2. 模型权重 3. 技术报告', 'B', 9, '李老师', 4, 1),
('TK-2025-014', '人脸识别门禁系统设计与实现', 10, '人工智能', '6,10', '计算机科学与技术,人工智能', 'APPLICATION', 1, '海康威视', '设计并实现一个基于深度学习的人脸识别门禁系统，研究人脸检测、特征提取、相似度匹配等关键技术，构建完整的门禁管理解决方案。', '使用OpenCV进行人脸检测，ArcFace模型进行特征提取，构建嵌入式部署方案。', '1. 门禁系统 2. 嵌入式部署方案 3. 技术报告', 'B', 9, '李老师', 4, 1);

-- 选题记录数据 (学生id: 赵=12, 钱=13, 孙蓝=14, 李绿=15, 周=16, 吴=17, 郑=18, 孙银=19, 马=20, 林=21)
-- 课题id: 1=图像识别, 2=导览, 9=大数据, 13=NLP, 11=Vue3后台, 7=智能家居, 12=测试框架, 14=人脸识别
INSERT INTO `student_selection` (`student_id`, `student_name`, `student_no`, `grade`, `major_id`, `major_name`, `topic_id`, `topic_name`, `teacher_id`, `teacher_name`, `volunteer_order`, `selection_phase`, `status`) VALUES
(12, '赵小明', '2021001', '2021', 6, '计算机科学与技术', 1, '基于深度学习的图像识别系统', 6, '刘教授', 1, 'PHASE1', 1),
(12, '赵小明', '2021001', '2021', 6, '计算机科学与技术', 9, '大数据分析与可视化平台设计', 7, '陈副教授', 2, 'PHASE1', 2),
(13, '钱小红', '2021002', '2021', 6, '计算机科学与技术', 1, '基于深度学习的图像识别系统', 6, '刘教授', 1, 'PHASE1', 1),
(14, '孙小蓝', '2021003', '2021', 6, '计算机科学与技术', 13, '基于Transformer的自然语言处理应用', 9, '李老师', 1, 'PHASE1', 1),
(15, '李小绿', '2021004', '2021', 8, '软件工程', 11, '基于Vue3的企业级后台管理系统', 8, '王老师', 1, 'PHASE1', 1),
(16, '周小橙', '2021005', '2021', 8, '软件工程', 11, '基于Vue3的企业级后台管理系统', 8, '王老师', 2, 'PHASE1', 1),
(17, '吴小紫', '2021006', '2021', 10, '人工智能', 13, '基于Transformer的自然语言处理应用', 9, '李老师', 1, 'PHASE1', 1),
(18, '郑小粉', '2021007', '2021', 10, '人工智能', 14, '人脸识别门禁系统设计与实现', 9, '李老师', 1, 'PHASE1', 1),
(19, '孙小银', '2021008', '2021', 7, '物联网工程', 7, '智能家居物联网监控系统', 6, '刘教授', 1, 'PHASE1', 1),
(20, '马小跃', '2022001', '2022', 6, '计算机科学与技术', 2, '校园智能导览系统设计', 6, '刘教授', 1, 'PHASE1', 1),
(21, '林小溪', '2022002', '2022', 8, '软件工程', 12, '软件测试自动化框架设计与实现', 8, '王老师', 1, 'PHASE1', 1);

-- 更新课题已选学生数
UPDATE `project_topic` t SET `selected_count` = (
  SELECT COUNT(*) FROM `student_selection` s WHERE s.`topic_id` = t.`id` AND s.`status` = 1
);

-- 导师分配数据
INSERT INTO `mentor_assignment` (`student_id`, `student_name`, `student_no`, `grade`, `topic_id`, `topic_name`, `teacher_id`, `teacher_name`, `assignment_phase`, `assign_method`, `status`, `is_publicized`) VALUES
(12, '赵小明', '2021001', '2021', 1, '基于深度学习的图像识别系统', 6, '刘教授', 'PHASE1', 'AUTO', 2, 0),
(13, '钱小红', '2021002', '2021', 1, '基于深度学习的图像识别系统', 6, '刘教授', 'PHASE1', 'AUTO', 2, 0),
(14, '孙小蓝', '2021003', '2021', 13, '基于Transformer的自然语言处理应用', 9, '李老师', 'PHASE1', 'AUTO', 2, 0),
(15, '李小绿', '2021004', '2021', 11, '基于Vue3的企业级后台管理系统', 8, '王老师', 'PHASE1', 'AUTO', 2, 0),
(16, '周小橙', '2021005', '2021', 11, '基于Vue3的企业级后台管理系统', 8, '王老师', 'PHASE1', 'AUTO', 2, 0),
(17, '吴小紫', '2021006', '2021', 13, '基于Transformer的自然语言处理应用', 9, '李老师', 'PHASE1', 'AUTO', 2, 0),
(18, '郑小粉', '2021007', '2021', 14, '人脸识别门禁系统设计与实现', 9, '李老师', 'PHASE1', 'AUTO', 2, 0),
(19, '孙小银', '2021008', '2021', 7, '智能家居物联网监控系统', 6, '刘教授', 'PHASE1', 'AUTO', 2, 0),
(20, '马小跃', '2022001', '2022', 2, '校园智能导览系统设计', 6, '刘教授', 'PHASE1', 'AUTO', 1, 0),
(21, '林小溪', '2022002', '2022', 12, '软件测试自动化框架设计与实现', 8, '王老师', 'PHASE1', 'AUTO', 1, 0);

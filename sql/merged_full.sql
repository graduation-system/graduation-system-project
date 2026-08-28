-- ============================================================
-- 毕业设计系统数据库脚本 (合并版)
-- 来源: sys_user, sys_role, organization, project_topic, student_selection,
--       mentor_assignment, teacher_qualification, time_node, 
--       double_innovation_application, operation_log
-- ============================================================

USE graduation_system;
SET NAMES utf8mb4;
-- ============================================================
-- 表: sys_user
-- ============================================================

create table sys_user
(
    id                   bigint auto_increment comment '用户ID'
        primary key,
    username             varchar(50)                            not null comment '用户名(学号/工号)',
    password             varchar(100)                           not null comment '密码(加密)',
    real_name            varchar(50)                            null comment '真实姓名',
    org_id               bigint                                 null comment '所属机构ID',
    org_type             varchar(20)                            null comment '所属机构类型: DEPT/MAJOR',
    role_codes           varchar(500) default 'USER'            null comment '角色编码,逗号分隔 USER,TEACHER,DEPT_ADMIN,College_ADMIN',
    gender               varchar(10)                            null comment '性别',
    phone                varchar(20)                            null comment '手机号',
    email                varchar(100)                           null comment '邮箱',
    grade                varchar(20)                            null comment '年级(学生用)',
    advisor_id           bigint                                 null comment '本科导师ID(学生用)',
    status               tinyint      default 1                 null comment '状态: 0-禁用, 1-正常',
    is_double_innovation tinyint      default 0                 null comment '是否双创立项: 0-否, 1-是',
    create_time          datetime     default CURRENT_TIMESTAMP null,
    update_time          datetime     default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP,
    constraint uk_username
        unique (username)
)
    comment '系统用户表' charset = utf8mb4;

create index idx_grade
    on sys_user (grade);

create index idx_org
    on sys_user (org_id);

create index idx_role
    on sys_user (role_codes(100));

INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (1, 'admin', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '系统管理员', 1, null, 'COLLEGE_ADMIN,TEACHER', '男', '13800138000', 'admin@tjut.edu.cn', null, null, 1, 0, '2026-07-14 20:52:27', '2026-07-15 15:28:37');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (2, 'dept_admin_cs', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '张主任', 2, null, 'DEPT_ADMIN,TEACHER', '男', '13800138001', 'dept_cs@tjut.edu.cn', null, null, 1, 0, '2026-07-14 20:52:27', '2026-07-15 15:28:37');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (3, 'dept_admin_se', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '李主任', 3, null, 'DEPT_ADMIN,TEACHER', '女', '13800138002', 'dept_se@tjut.edu.cn', null, null, 1, 0, '2026-07-14 20:52:27', '2026-07-15 15:28:37');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (4, 'dept_admin_ai', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '王主任', 4, null, 'DEPT_ADMIN,TEACHER', '男', '13800138003', 'dept_ai@tjut.edu.cn', null, null, 1, 0, '2026-07-14 20:52:27', '2026-07-15 15:28:37');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (5, 'dept_admin_ns', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '赵主任', 5, null, 'DEPT_ADMIN,TEACHER', '女', '13800138004', 'dept_ns@tjut.edu.cn', null, null, 1, 0, '2026-07-14 20:52:27', '2026-07-15 15:28:37');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (6, 't001', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '刘教授', 6, null, 'TEACHER', '男', '13900139001', 'liu@tjut.edu.cn', null, null, 1, 0, '2026-07-14 20:52:27', '2026-07-15 15:28:37');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (7, 't002', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '陈副教授', 6, null, 'TEACHER', '女', '13900139002', 'chen@tjut.edu.cn', null, null, 1, 0, '2026-07-14 20:52:27', '2026-07-15 15:28:37');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (8, 't003', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '王老师', 8, null, 'TEACHER', '男', '13900139003', 'wang@tjut.edu.cn', null, null, 1, 0, '2026-07-14 20:52:27', '2026-07-15 15:28:37');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (9, 't004', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '李老师', 10, null, 'TEACHER', '女', '13900139004', 'li@tjut.edu.cn', null, null, 1, 0, '2026-07-14 20:52:27', '2026-07-15 15:28:37');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (10, 't005', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '张老师', 7, null, 'TEACHER', '男', '13900139005', 'zhang@tjut.edu.cn', null, null, 1, 0, '2026-07-14 20:52:27', '2026-07-15 15:28:37');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (11, 't006', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '杨老师', 9, null, 'TEACHER', '女', '13900139006', 'yang@tjut.edu.cn', null, null, 1, 0, '2026-07-14 20:52:27', '2026-07-15 15:28:37');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (12, '2021001', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '赵小明', 6, null, 'STUDENT', '男', '13700137001', 'zs@stu.edu.cn', '2021', 6, 1, 1, '2026-07-14 20:52:27', '2026-07-21 20:49:32');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (13, '2021002', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '钱小红', 6, null, 'STUDENT', '女', '13700137002', 'qs@stu.edu.cn', '2021', 6, 1, 1, '2026-07-14 20:52:27', '2026-07-16 21:31:45');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (14, '2021003', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '孙小蓝', 6, null, 'STUDENT', '男', '13700137003', 'sun@stu.edu.cn', '2021', null, 1, 0, '2026-07-14 20:52:27', '2026-07-16 21:31:45');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (15, '2021004', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '李小绿', 8, null, 'STUDENT', '女', '13700137004', 'liu@stu.edu.cn', '2021', 8, 1, 0, '2026-07-14 20:52:27', '2026-07-16 21:31:45');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (16, '2021005', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '周小橙', 8, null, 'STUDENT', '男', '13700137005', 'zhou@stu.edu.cn', '2021', 8, 1, 0, '2026-07-14 20:52:27', '2026-07-16 21:31:45');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (17, '2021006', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '吴小紫', 10, null, 'STUDENT', '女', '13700137006', 'wu@stu.edu.cn', '2021', null, 1, 0, '2026-07-14 20:52:27', '2026-07-16 21:31:45');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (18, '2021007', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '郑小粉', 10, null, 'STUDENT', '男', '13700137007', 'zheng@stu.edu.cn', '2021', null, 1, 0, '2026-07-14 20:52:27', '2026-07-16 21:31:45');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (19, '2021008', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '孙小银', 7, null, 'STUDENT', '女', '13700137008', 'suny@stu.edu.cn', '2021', null, 1, 1, '2026-07-14 20:52:27', '2026-07-23 22:20:26');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (20, '2022001', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '马小跃', 6, null, 'STUDENT', '男', '13600136001', 'ma@stu.edu.cn', '2022', null, 1, 0, '2026-07-14 20:52:27', '2026-07-23 22:21:42');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (21, '2022002', '$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi', '林小溪', 8, null, 'STUDENT', '女', '13600136002', 'lin@stu.edu.cn', '2022', 10, 1, 0, '2026-07-14 20:52:27', '2026-07-21 21:01:24');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (23, '测试学生', '$2a$10$fSxEzJxwBxtvwzUT8O3O8ugRBEhZ.zYK9sr3otvXFafMVVf.cnBR2', 'maoyufan', 8, null, 'STUDENT', '男', 'fdsfsadfsf', 'fdsfadsfdasf', '2021', null, 1, 1, '2026-07-23 16:28:05', '2026-07-23 22:28:12');
INSERT INTO graduation_system.sys_user (id, username, password, real_name, org_id, org_type, role_codes, gender, phone, email, grade, advisor_id, status, is_double_innovation, create_time, update_time) VALUES (24, '2021010', '$2a$10$H7rxHcQJLmx5fs3kXoP2xuL7HSSo847P2loHZMpqyzEd.kMjpspfm', 'myf', 7, null, 'STUDENT', '男', '1213123123123', 'dasfdsafdsfa', '2021', null, 0, 0, '2026-07-24 15:26:54', '2026-07-24 20:35:01');

-- ============================================================
-- 表: sys_role
-- ============================================================

create table sys_role
(
    id          bigint auto_increment comment '角色ID'
        primary key,
    role_code   varchar(50)                        not null comment '角色编码',
    role_name   varchar(100)                       not null comment '角色名称',
    description varchar(500)                       null comment '描述',
    status      tinyint  default 1                 null comment '状态: 0-禁用, 1-正常',
    create_time datetime default CURRENT_TIMESTAMP null,
    update_time datetime default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP,
    constraint uk_code
        unique (role_code)
)
    comment '角色表' charset = utf8mb4;

INSERT INTO graduation_system.sys_role (id, role_code, role_name, description, status, create_time, update_time) VALUES (1, 'STUDENT', '学生', '毕业设计学生，可进行选题操作', 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.sys_role (id, role_code, role_name, description, status, create_time, update_time) VALUES (2, 'TEACHER', '教师', '具有导师资格的教师，可申报课题和指导学生', 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.sys_role (id, role_code, role_name, description, status, create_time, update_time) VALUES (3, 'DEPT_ADMIN', '系管理员', '管理本系毕业设计相关工作', 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.sys_role (id, role_code, role_name, description, status, create_time, update_time) VALUES (4, 'COLLEGE_ADMIN', '学院管理员', '管理学院全部毕业设计相关工作', 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');

-- ============================================================
-- 表: organization
-- ============================================================

create table organization
(
    id          bigint auto_increment comment '机构ID'
        primary key,
    name        varchar(100)                       not null comment '机构名称',
    org_type    varchar(20)                        not null comment '机构类型: COLLEGE-学院, DEPT-系, MAJOR-专业',
    class_name  varchar(50)                        null comment '班级(专业类型使用)',
    parent_id   bigint                             null comment '父机构ID',
    code        varchar(50)                        null comment '机构编码',
    sort_order  int      default 0                 null comment '排序',
    status      tinyint  default 1                 null comment '状态: 0-禁用, 1-正常',
    create_time datetime default CURRENT_TIMESTAMP null,
    update_time datetime default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP,
    constraint uk_code
        unique (code)
)
    comment '组织机构表' charset = utf8mb4;

create index idx_parent
    on organization (parent_id);

create index idx_type
    on organization (org_type);

INSERT INTO graduation_system.organization (id, name, org_type, parent_id, code, sort_order, status, create_time, update_time) VALUES (1, '计算机与人工智能学院', 'COLLEGE', null, 'COL001', 0, 1, '2026-07-14 20:52:27', '2026-07-16 20:08:57');
INSERT INTO graduation_system.organization (id, name, org_type, parent_id, code, sort_order, status, create_time, update_time) VALUES (2, '计算机系', 'DEPT', 1, 'DEPT001', 0, 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.organization (id, name, org_type, parent_id, code, sort_order, status, create_time, update_time) VALUES (3, '软件工程系', 'DEPT', 1, 'DEPT002', 1, 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.organization (id, name, org_type, parent_id, code, sort_order, status, create_time, update_time) VALUES (4, '人工智能系', 'DEPT', 1, 'DEPT003', 2, 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.organization (id, name, org_type, parent_id, code, sort_order, status, create_time, update_time) VALUES (5, '网络安全系', 'DEPT', 1, 'DEPT004', 3, 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.organization (id, name, org_type, parent_id, code, sort_order, status, create_time, update_time) VALUES (6, '计算机科学与技术', 'MAJOR', 2, 'MAJ001', 0, 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.organization (id, name, org_type, parent_id, code, sort_order, status, create_time, update_time) VALUES (7, '物联网工程', 'MAJOR', 2, 'MAJ002', 1, 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.organization (id, name, org_type, parent_id, code, sort_order, status, create_time, update_time) VALUES (8, '软件工程', 'MAJOR', 3, 'MAJ003', 0, 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.organization (id, name, org_type, parent_id, code, sort_order, status, create_time, update_time) VALUES (9, '数字媒体技术', 'MAJOR', 3, 'MAJ004', 1, 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.organization (id, name, org_type, parent_id, code, sort_order, status, create_time, update_time) VALUES (10, '人工智能', 'MAJOR', 4, 'MAJ005', 0, 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.organization (id, name, org_type, parent_id, code, sort_order, status, create_time, update_time) VALUES (11, '数据科学与大数据技术', 'MAJOR', 4, 'MAJ006', 1, 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.organization (id, name, org_type, parent_id, code, sort_order, status, create_time, update_time) VALUES (12, '网络空间安全', 'MAJOR', 5, 'MAJ007', 0, 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');

-- ============================================================
-- 表: project_topic
-- ============================================================

create table project_topic
(
    id                 bigint auto_increment comment '课题ID'
        primary key,
    topic_code         varchar(50)                        not null comment '课题编号',
    topic_name         varchar(200)                       not null comment '课题名称',
    major_id           bigint                             not null comment '所属专业ID',
    major_name         varchar(100)                       not null comment '所属专业名称',
    target_major_ids   varchar(500)                       null comment '面向专业ID列表,逗号分隔',
    target_major_names varchar(500)                       null comment '面向专业名称列表',
    topic_type         varchar(50)                        not null comment '课题类型: DESIGN-工程设计, THEORY-理论研究, APPLICATION-应用开发, OTHER-其他',
    is_enterprise      tinyint  default 0                 null comment '是否校企协同: 0-否, 1-是',
    enterprise_name    varchar(200)                       null comment '企业名称',
    abstract_content   text                               not null comment '研究内容摘要',
    tech_route         text                               null comment '技术路线',
    expected_result    text                               null comment '预期成果',
    difficulty_level   varchar(10)                        not null comment '难度等级: A/B/C',
    teacher_id         bigint                             not null comment '申报教师ID',
    teacher_name       varchar(50)                        not null comment '申报教师姓名',
    dept_id            bigint                             null comment '所属系ID',
    status             tinyint  default 0                 null comment '状态: 0-待审核, 1-通过, 2-不通过, 3-已选用, 4-已停用',
    reject_reason      varchar(500)                       null comment '不通过原因',
    reviewer_id        bigint                             null comment '审核人ID',
    review_time        datetime                           null comment '审核时间',
    selected_count     int      default 0                 null comment '已选学生数',
    create_time        datetime default CURRENT_TIMESTAMP null,
    update_time        datetime default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP,
    constraint uk_topic_code
        unique (topic_code)
)
    comment '课题申报表' charset = utf8mb4;

create index idx_dept
    on project_topic (dept_id);

create index idx_major
    on project_topic (major_id);

create index idx_status
    on project_topic (status);

create index idx_teacher
    on project_topic (teacher_id);

INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (1, 'TK-2025-001', '基于深度学习的图像识别系统', 6, '计算机科学与技术', '6,7,8', '计算机科学与技术,物联网工程,软件工程', 'APPLICATION', 0, null, '针对自然场景下的目标检测与识别问题，研究基于改进YOLOv8的实时目标检测算法，构建数据集并进行模型训练与优化，最终实现高精度、高效率的目标检测系统。', '采用PyTorch深度学习框架，基于YOLOv8算法进行改进，引入注意力机制提升小目标检测精度。使用COCO和自定义数据集进行训练，通过数据增强提升泛化能力。', '1. 目标检测系统源码 2. 训练好的模型文件 3. 技术报告 4. 学术论文1篇', 'B', 6, '刘教授', 2, 1, null, null, null, 2, '2026-07-14 20:52:27', '2026-07-24 17:13:48');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (2, 'TK-2025-002', '校园智能导览系统设计', 6, '计算机科学与技术', '6,10', '计算机科学与技术,人工智能', 'APPLICATION', 1, '科大讯飞', '设计并实现一套基于微信小程序的校园智能导览系统，集成地图导航、语音讲解、景点推荐等功能，利用AI技术为用户提供个性化的校园游览体验。', '采用微信小程序框架，后端使用Spring Boot，集成百度地图API和语音合成API，利用推荐算法实现个性化景点推荐。', '1. 小程序源代码 2. 后端服务 3. 用户手册 4. 部署文档', 'C', 6, '刘教授', 2, 1, null, null, null, 3, '2026-07-14 20:52:27', '2026-07-24 17:35:13');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (3, 'TK-2025-003', '基于知识图谱的智能问答系统', 6, '计算机科学与技术', '6,10', '计算机科学与技术,人工智能', 'APPLICATION', 0, null, '针对垂直领域的问答需求，构建领域知识图谱，研发基于知识图谱的智能问答系统。系统支持自然语言理解、知识推理和答案生成，为特定领域提供智能化的信息查询服务。', '采用Neo4j图数据库存储知识图谱，使用BERT模型进行语义理解，结合规则引擎和深度学习方法进行答案生成。', '1. 知识图谱构建工具 2. 问答系统原型 3. 技术文档', 'B', 6, '刘教授', 2, 1, null, null, null, 2, '2026-07-14 20:52:27', '2026-07-24 17:35:13');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (4, 'TK-2025-004', '分布式微服务架构电商系统设计', 6, '计算机科学与技术', '6,7,8', '计算机科学与技术,物联网工程,软件工程', 'APPLICATION', 1, '京东集团', '设计并实现一个基于Spring Cloud微服务架构的电商平台，涵盖商品管理、订单处理、支付结算、用户中心等核心模块，研究微服务拆分策略和服务治理方案。', '采用Spring Cloud Alibaba微服务架构，使用Nacos作为注册中心和配置中心，Sentinel实现流量控制，Seata处理分布式事务。', '1. 电商平台完整源码 2. 微服务架构设计文档 3. 部署运维手册', 'B', 6, '刘教授', 2, 3, null, null, null, 0, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (5, 'TK-2025-005', '基于机器学习的垃圾邮件过滤系统', 6, '计算机科学与技术', '6', '计算机科学与技术', 'APPLICATION', 0, null, '研究基于机器学习的垃圾邮件过滤方法，对比分析多种分类算法的效果，设计并实现一个高效的垃圾邮件过滤系统，提高邮件分类准确率。', '使用Python实现，对比SVM、朴素贝叶斯、LSTM等算法，采用TF-IDF和Word2Vec进行文本特征提取。', '1. 过滤系统 2. 算法对比报告', 'C', 6, '刘教授', 2, 1, null, null, null, 1, '2026-07-14 20:52:27', '2026-07-24 17:13:48');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (6, 'TK-2025-006', '基于区块链的数字版权保护系统', 6, '计算机科学与技术', '6,8', '计算机科学与技术,软件工程', 'THEORY', 0, null, '研究区块链技术在水印保护和数字版权管理中的应用，设计一个基于区块链的数字版权存证和验证系统，解决数字内容的版权归属和侵权追踪问题。', '采用Hyperledger Fabric联盟链，研究数字水印嵌入算法和版权存证智能合约设计。', '1. 版权保护系统原型 2. 技术研究报告', 'A', 6, '刘教授', 2, 1, null, null, null, 1, '2026-07-14 20:52:27', '2026-07-24 17:13:48');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (7, 'TK-2025-007', '智能家居物联网监控系统', 7, '物联网工程', '6,7', '计算机科学与技术,物联网工程', 'APPLICATION', 1, '海尔集团', '设计并实现一个基于物联网技术的智能家居监控系统，整合传感器数据采集、远程控制、异常报警等功能，构建完整的智能家居解决方案。', '使用ESP32/STM32作为硬件采集端，MQTT协议传输数据，后端采用Spring Boot+Vue实现Web管理界面。', '1. 硬件设计方案 2. 软件系统 3. 演示Demo', 'B', 6, '刘教授', 2, 1, null, null, null, 2, '2026-07-14 20:52:27', '2026-07-24 17:35:13');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (8, 'TK-2025-008', '物联网传感器网络优化研究', 7, '物联网工程', '7', '物联网工程', 'THEORY', 0, null, '研究物联网传感器网络的能耗优化和路由算法改进问题，提出一种新型的能量均衡路由协议，延长网络生命周期，提高数据传输效率。', '采用NS-3网络仿真平台，研究能量均衡路由算法，对比传统LEACH、PEGASIS等协议的性能。', '1. 仿真代码 2. 性能对比分析报告', 'A', 10, '张老师', 2, 1, null, null, null, 2, '2026-07-14 20:52:27', '2026-07-24 17:13:48');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (9, 'TK-2025-009', '大数据分析与可视化平台设计', 6, '计算机科学与技术', '6,8', '计算机科学与技术,软件工程', 'APPLICATION', 0, null, '设计并实现一个大数据分析与可视化平台，支持多源数据接入、数据清洗、统计分析、可视化展示等功能，为数据驱动决策提供支持。', '后端采用Spark+Flink进行数据处理，前端使用ECharts/D3.js进行可视化，数据库采用MySQL+HBase。', '1. 分析平台 2. 可视化组件库 3. 使用文档', 'B', 7, '陈副教授', 2, 1, null, null, null, 1, '2026-07-14 20:52:27', '2026-07-24 17:13:48');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (10, 'TK-2025-010', '关系型数据库查询优化研究', 6, '计算机科学与技术', '6', '计算机科学与技术', 'THEORY', 0, null, '深入研究关系型数据库查询优化技术，分析执行计划生成、索引选择、连接算法优化等关键问题，提出改进的查询优化策略。', '基于MySQL源码分析，研究B+树索引优化、Join算法改进、并行查询等方向。', '1. 优化器原型 2. 实验对比报告', 'A', 7, '陈副教授', 2, 2, null, null, null, 0, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (11, 'TK-2025-011', '基于Vue3的企业级后台管理系统', 8, '软件工程', '6,8,9', '计算机科学与技术,软件工程,数字媒体技术', 'APPLICATION', 1, '用友网络', '设计并实现一个基于Vue3+Element Plus的企业级后台管理系统，包含权限管理、数据看板、工作流引擎等核心模块，研究前后端分离架构的最佳实践。', '前端采用Vue3+TypeScript+Pinia+Vue Router，后端采用Spring Security+JWT实现权限控制。', '1. 后台管理系统 2. 组件库 3. 开发规范文档', 'B', 8, '王老师', 3, 1, null, null, null, 3, '2026-07-14 20:52:27', '2026-07-24 17:13:48');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (12, 'TK-2025-012', '软件测试自动化框架设计与实现', 8, '软件工程', '8', '软件工程', 'APPLICATION', 0, null, '研究软件测试自动化技术，设计并实现一个轻量级自动化测试框架，支持单元测试、接口测试和UI测试，提高软件测试效率和质量。', '基于JUnit5和TestNG构建测试框架，集成Selenium进行UI自动化测试，使用Mockito进行模拟对象测试。', '1. 测试框架 2. 示例项目 3. 使用指南', 'C', 8, '王老师', 3, 1, null, null, null, 3, '2026-07-14 20:52:27', '2026-07-24 17:13:48');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (13, 'TK-2025-013', '基于Transformer的自然语言处理应用', 10, '人工智能', '6,10', '计算机科学与技术,人工智能', 'APPLICATION', 0, null, '研究Transformer架构在自然语言处理领域的应用，针对中文文本分类、情感分析等任务进行模型微调和应用开发，探索大语言模型的落地应用。', '基于HuggingFace Transformers库，使用RoBERTa-wwm-ext模型进行中文NLP任务微调。', '1. NLP应用系统 2. 模型权重 3. 技术报告', 'B', 9, '李老师', 4, 1, null, null, null, 3, '2026-07-14 20:52:27', '2026-07-24 17:13:48');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (14, 'TK-2025-014', '人脸识别门禁系统设计与实现', 10, '人工智能', '6,10', '计算机科学与技术,人工智能', 'APPLICATION', 1, '海康威视', '设计并实现一个基于深度学习的人脸识别门禁系统，研究人脸检测、特征提取、相似度匹配等关键技术，构建完整的门禁管理解决方案。', '使用OpenCV进行人脸检测，ArcFace模型进行特征提取，构建嵌入式部署方案。', '1. 门禁系统 2. 嵌入式部署方案 3. 技术报告', 'B', 9, '李老师', 4, 1, null, null, null, 1, '2026-07-14 20:52:27', '2026-07-24 17:13:48');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (15, 'TOPIC-B80E2844', 'dfafadsfadsf', 6, '计算机科学与技术', '12,10,8', null, 'APPLICATION', 1, 'fdafdsf', '# 人间烟火，最抚人心
世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。

清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。

等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。', 'fadsfdsafasfd', 'asdfasdfadsdfasdfadsf', 'A', 6, '刘教授', null, 1, null, 2, '2026-07-21 19:28:23', 1, '2026-07-21 19:27:09', '2026-07-24 17:13:48');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (16, 'TOPIC-2255F612', 'dfafadsfadsffffff', 6, '计算机科学与技术', '12,10,8', null, 'APPLICATION', 1, 'fdafdsf', '# 人间烟火，最抚人心
世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。

清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。

等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。', 'fadsfdsafasfd', 'asdfasdfadsdfasdfadsf', 'A', 6, '刘教授', null, 2, '房贷首付', 2, '2026-07-21 19:28:26', 0, '2026-07-21 19:27:29', '2026-07-21 19:27:29');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (17, 'TOPIC-45F2C417', 'fsdfasdf', 8, '软件工程', '10,12', null, 'APPLICATION', 0, '', '# 人间烟火，最抚人心
世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。

清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。

等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。', 'fdsafds', 'fdsafdsafdsf', 'B', 7, '陈副教授', null, 1, null, 1, '2026-07-21 22:28:47', 0, '2026-07-21 22:21:23', '2026-07-21 22:21:23');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (18, 'TOPIC-C71B07BD', 'fsdfasdf', 8, '软件工程', '10,12', null, 'APPLICATION', 1, 'ces', '# 人间烟火，最抚人心
世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。

清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。

等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。', 'fdsafds', 'fdsafdsafdsf', 'B', 7, '陈副教授', null, 1, null, 1, '2026-07-21 22:28:46', 0, '2026-07-21 22:28:16', '2026-07-21 22:28:16');
INSERT INTO graduation_system.project_topic (id, topic_code, topic_name, major_id, major_name, target_major_ids, target_major_names, topic_type, is_enterprise, enterprise_name, abstract_content, tech_route, expected_result, difficulty_level, teacher_id, teacher_name, dept_id, status, reject_reason, reviewer_id, review_time, selected_count, create_time, update_time) VALUES (21, 'TOPIC-086D9EC8', 'aaaaaaaaaa', 7, '物联网工程', '10,8', null, 'APPLICATION', 1, 'fdfasdfdf', '# 人间烟火，最抚人心
世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。

清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。

等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。', 'fdasfasfsadfff', 'ffffffffffffffffffff', 'B', 10, '张老师', null, 0, null, null, null, 0, '2026-07-24 15:04:52', '2026-07-24 15:04:52');

-- ============================================================
-- 表: student_selection
-- ============================================================

create table student_selection
(
    id              bigint auto_increment comment '记录ID'
        primary key,
    student_id      bigint                             not null comment '学生ID',
    student_name    varchar(50)                        not null comment '学生姓名',
    student_no      varchar(50)                        not null comment '学号',
    grade           varchar(20)                        null comment '年级',
    major_id        bigint                             null comment '专业ID',
    major_name      varchar(100)                       null comment '专业名称',
    topic_id        bigint                             not null comment '课题ID',
    topic_name      varchar(200)                       not null comment '课题名称',
    teacher_id      bigint                             not null comment '指导教师ID',
    teacher_name    varchar(50)                        not null comment '指导教师姓名',
    volunteer_order int                                not null comment '志愿顺序: 1/2/3...',
    selection_phase varchar(20)                        not null comment '选题阶段: PHASE1/PHASE2/PHASE3/PHASE4',
    status          tinyint  default 0                 null comment '状态: 0-待确认, 1-已录取, 2-已拒绝, 3-已调整',
    create_time     datetime default CURRENT_TIMESTAMP null,
    update_time     datetime default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP
)
    comment '学生选题记录表' charset = utf8mb4;

create index idx_grade
    on student_selection (grade);

create index idx_phase
    on student_selection (selection_phase);

create index idx_student
    on student_selection (student_id);

create index idx_teacher
    on student_selection (teacher_id);

create index idx_topic
    on student_selection (topic_id);

create index idx_volunteer
    on student_selection (student_id, volunteer_order);

INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (3, 13, '钱小红', '2021002', '2021', 6, '计算机科学与技术', 1, '基于深度学习的图像识别系统', 6, '刘教授', 1, 'PHASE1', 1, '2026-07-14 20:52:27', '2026-07-16 19:59:19');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (4, 14, '孙小蓝', '2021003', '2021', 6, '计算机科学与技术', 13, '基于Transformer的自然语言处理应用', 9, '李老师', 1, 'PHASE1', 1, '2026-07-14 20:52:27', '2026-07-16 19:59:19');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (5, 15, '李小绿', '2021004', '2021', 8, '软件工程', 11, '基于Vue3的企业级后台管理系统', 8, '王老师', 1, 'PHASE1', 1, '2026-07-14 20:52:27', '2026-07-16 19:59:19');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (6, 16, '周小橙', '2021005', '2021', 8, '软件工程', 11, '基于Vue3的企业级后台管理系统', 8, '王老师', 2, 'PHASE1', 1, '2026-07-14 20:52:27', '2026-07-16 19:59:19');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (7, 17, '吴小紫', '2021006', '2021', 10, '人工智能', 13, '基于Transformer的自然语言处理应用', 9, '李老师', 1, 'PHASE1', 1, '2026-07-14 20:52:27', '2026-07-16 19:59:19');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (8, 18, '郑小粉', '2021007', '2021', 10, '人工智能', 14, '人脸识别门禁系统设计与实现', 9, '李老师', 1, 'PHASE1', 1, '2026-07-14 20:52:27', '2026-07-16 19:59:19');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (9, 19, '孙小银', '2021008', '2021', 7, '物联网工程', 7, '智能家居物联网监控系统', 6, '刘教授', 1, 'PHASE1', 1, '2026-07-14 20:52:27', '2026-07-16 19:59:19');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (10, 20, '马小跃', '2022001', '2022', 6, '计算机科学与技术', 2, '校园智能导览系统设计', 6, '刘教授', 1, 'PHASE1', 1, '2026-07-14 20:52:27', '2026-07-16 19:59:19');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (11, 21, '林小溪', '2022002', '2022', 8, '软件工程', 12, '软件测试自动化框架设计与实现', 8, '王老师', 1, 'PHASE1', 1, '2026-07-14 20:52:27', '2026-07-16 19:59:19');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (13, 12, '赵小明', '2021001', '2021', 6, '计算机科学与技术', 2, '校园智能导览系统设计', 6, '刘教授', 1, 'PHASE1', 1, '2026-07-15 20:07:19', '2026-07-16 21:44:45');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (14, 12, '赵小明', '2021001', '2021', 6, '计算机科学与技术', 3, '基于知识图谱的智能问答系统', 6, '刘教授', 2, 'PHASE1', 1, '2026-07-15 20:07:19', '2026-07-16 21:44:45');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (15, 12, '赵小明', '2021001', '2021', 6, '计算机科学与技术', 5, '基于机器学习的垃圾邮件过滤系统', 6, '刘教授', 3, 'PHASE1', 1, '2026-07-15 20:07:19', '2026-07-16 21:44:45');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (16, 12, '赵小明', '2021001', '2021', 6, '计算机科学与技术', 6, '基于区块链的数字版权保护系统', 6, '刘教授', 4, 'PHASE1', 1, '2026-07-15 20:07:19', '2026-07-16 21:44:45');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (17, 13, '钱小红', '2021002', '2021', 8, '软件工程', 11, '基于Vue3的企业级后台管理系统', 8, '王老师', 1, 'PHASE1', 2, '2026-07-15 21:34:28', '2026-07-16 21:44:45');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (18, 13, '钱小红', '2021002', '2021', 8, '软件工程', 12, '软件测试自动化框架设计与实现', 8, '王老师', 2, 'PHASE1', 2, '2026-07-15 21:34:28', '2026-07-16 21:44:45');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (19, 12, '赵小明', '2021001', '2021', 7, '物联网工程', 8, '物联网传感器网络优化研究', 10, '张老师', 1, 'PHASE1', 1, '2026-07-17 14:56:31', '2026-07-17 14:56:31');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (20, 18, '郑小粉', '2021007', '2021', 7, '物联网工程', 8, '物联网传感器网络优化研究', 10, '张老师', 1, 'PHASE2', 1, '2026-07-17 14:57:01', '2026-07-17 14:57:01');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (21, 12, '赵小明', '2021001', '2021', 6, '计算机科学与技术', 15, 'dfafadsfadsf', 6, '刘教授', 1, 'PHASE1', 2, '2026-07-21 20:25:14', '2026-07-21 20:25:14');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (22, 12, '赵小明', '2021001', '2021', 6, '计算机科学与技术', 1, '基于深度学习的图像识别系统', 6, '刘教授', 2, 'PHASE1', 1, '2026-07-21 20:25:14', '2026-07-21 20:25:14');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (23, 12, '赵小明', '2021001', '2021', 6, '计算机科学与技术', 2, '校园智能导览系统设计', 6, '刘教授', 3, 'PHASE1', 2, '2026-07-21 20:25:14', '2026-07-21 20:25:14');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (24, 12, '赵小明', '2021001', '2021', 6, '计算机科学与技术', 3, '基于知识图谱的智能问答系统', 6, '刘教授', 4, 'PHASE1', 2, '2026-07-21 20:25:14', '2026-07-21 20:25:14');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (25, 12, '赵小明', '2021001', '2021', 7, '物联网工程', 8, '物联网传感器网络优化研究', 10, '张老师', 1, 'PHASE1', 1, '2026-07-23 21:12:51', '2026-07-23 21:13:35');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (26, 12, '赵小明', '2021001', '2021', 8, '软件工程', 12, '软件测试自动化框架设计与实现', 8, '王老师', 2, 'PHASE1', 1, '2026-07-23 21:12:51', '2026-07-23 21:14:06');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (27, 13, '钱小红', '2021002', '2021', 8, '软件工程', 11, '基于Vue3的企业级后台管理系统', 8, '王老师', 1, 'PHASE1', 2, '2026-07-23 21:59:12', '2026-07-23 21:59:12');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (28, 13, '钱小红', '2021002', '2021', 10, '人工智能', 13, '基于Transformer的自然语言处理应用', 9, '李老师', 2, 'PHASE1', 2, '2026-07-23 21:59:12', '2026-07-23 21:59:12');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (29, 23, 'maoyufan', '测试学生', '2021', 6, '计算机科学与技术', 9, '大数据分析与可视化平台设计', 7, '陈副教授', 1, 'PHASE1', 0, '2026-07-23 22:28:55', '2026-07-23 22:28:55');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (30, 24, 'myf', '2021010', '2021', 6, '计算机科学与技术', 2, '校园智能导览系统设计', 6, '刘教授', 1, 'PHASE3', 0, '2026-07-24 17:21:56', '2026-07-24 17:21:56');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (31, 24, 'myf', '2021010', '2021', 6, '计算机科学与技术', 3, '基于知识图谱的智能问答系统', 6, '刘教授', 2, 'PHASE3', 0, '2026-07-24 17:21:56', '2026-07-24 17:21:56');
INSERT INTO graduation_system.student_selection (id, student_id, student_name, student_no, grade, major_id, major_name, topic_id, topic_name, teacher_id, teacher_name, volunteer_order, selection_phase, status, create_time, update_time) VALUES (32, 24, 'myf', '2021010', '2021', 7, '物联网工程', 7, '智能家居物联网监控系统', 6, '刘教授', 3, 'PHASE3', 0, '2026-07-24 17:21:56', '2026-07-24 17:21:56');

-- ============================================================
-- 表: mentor_assignment
-- ============================================================

create table mentor_assignment
(
    id               bigint auto_increment comment '分配ID'
        primary key,
    student_id       bigint                             not null comment '学生ID',
    student_name     varchar(50)                        not null comment '学生姓名',
    student_no       varchar(50)                        not null comment '学号',
    grade            varchar(20)                        null comment '年级',
    topic_id         bigint                             not null comment '课题ID',
    topic_name       varchar(200)                       not null comment '课题名称',
    teacher_id       bigint                             not null comment '导师ID',
    teacher_name     varchar(50)                        not null comment '导师姓名',
    assignment_phase varchar(20)                        not null comment '分配阶段: PHASE1/PHASE2/PHASE3/PHASE4',
    assign_method    varchar(50)                        not null comment '分配方式: AUTO-自动, CONFIRM-确认, MANUAL-手动',
    status           tinyint  default 0                 null comment '状态: 0-待分配, 1-已分配, 2-已公示, 3-已生效',
    is_publicized    tinyint  default 0                 null comment '是否已公示: 0-否, 1-是',
    create_time      datetime default CURRENT_TIMESTAMP null,
    update_time      datetime default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP
)
    comment '导师分配表' charset = utf8mb4;

create index idx_grade
    on mentor_assignment (grade);

create index idx_phase
    on mentor_assignment (assignment_phase);

create index idx_student
    on mentor_assignment (student_id);

create index idx_teacher
    on mentor_assignment (teacher_id);

create index idx_topic
    on mentor_assignment (topic_id);

INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (1, 12, '赵小明', '2021001', '2021', 18, 'fsdfasdf', 7, '陈副教授', 'PHASE4', 'MANUAL', 2, 1, '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (2, 13, '钱小红', '2021002', '2021', 1, '基于深度学习的图像识别系统', 6, '刘教授', 'PHASE1', 'MANUAL', 2, 1, '2026-07-14 20:52:27', '2026-07-24 15:33:43');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (3, 14, '孙小蓝', '2021003', '2021', 13, '基于Transformer的自然语言处理应用', 9, '李老师', 'PHASE1', 'MANUAL', 2, 1, '2026-07-14 20:52:27', '2026-07-24 15:33:43');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (4, 15, '李小绿', '2021004', '2021', 11, '基于Vue3的企业级后台管理系统', 8, '王老师', 'PHASE1', 'MANUAL', 2, 1, '2026-07-14 20:52:27', '2026-07-24 15:33:43');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (5, 16, '周小橙', '2021005', '2021', 11, '基于Vue3的企业级后台管理系统', 8, '王老师', 'PHASE1', 'MANUAL', 2, 1, '2026-07-14 20:52:27', '2026-07-24 15:33:43');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (6, 17, '吴小紫', '2021006', '2021', 13, '基于Transformer的自然语言处理应用', 9, '李老师', 'PHASE1', 'MANUAL', 2, 1, '2026-07-14 20:52:27', '2026-07-24 15:33:43');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (7, 18, '郑小粉', '2021007', '2021', 14, '人脸识别门禁系统设计与实现', 9, '李老师', 'PHASE1', 'MANUAL', 2, 1, '2026-07-14 20:52:27', '2026-07-24 15:33:43');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (8, 19, '孙小银', '2021008', '2021', 7, '智能家居物联网监控系统', 6, '刘教授', 'PHASE1', 'MANUAL', 2, 1, '2026-07-14 20:52:27', '2026-07-24 15:33:43');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (9, 20, '马小跃', '2022001', '2022', 2, '校园智能导览系统设计', 6, '刘教授', 'PHASE1', 'MANUAL', 2, 1, '2026-07-14 20:52:27', '2026-07-24 15:33:43');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (10, 21, '林小溪', '2022002', '2022', 12, '软件测试自动化框架设计与实现', 8, '王老师', 'PHASE1', 'MANUAL', 2, 1, '2026-07-14 20:52:27', '2026-07-24 15:33:43');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (11, 12, '赵小明', '2021001', '2021', 1, '基于深度学习的图像识别系统', 6, '刘教授', 'PHASE1', 'CONFIRM', 2, 1, '2026-07-15 18:28:29', '2026-07-16 21:58:55');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (12, 12, '赵小明', '2021001', '2021', 2, '校园智能导览系统设计', 6, '刘教授', 'PHASE1', 'CONFIRM', 2, 1, '2026-07-15 20:19:21', '2026-07-16 21:58:55');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (13, 12, '赵小明', '2021001', '2021', 3, '基于知识图谱的智能问答系统', 6, '刘教授', 'PHASE1', 'CONFIRM', 2, 1, '2026-07-15 20:19:22', '2026-07-16 21:58:55');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (14, 12, '赵小明', '2021001', '2021', 5, '基于机器学习的垃圾邮件过滤系统', 6, '刘教授', 'PHASE1', 'CONFIRM', 2, 1, '2026-07-15 20:19:23', '2026-07-16 21:58:55');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (15, 12, '赵小明', '2021001', '2021', 8, '物联网传感器网络优化研究', 10, '张老师', 'PHASE1', 'CONFIRM', 2, 1, '2026-07-17 16:17:06', '2026-07-17 16:17:06');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (16, 18, '郑小粉', '2021007', '2021', 8, '物联网传感器网络优化研究', 10, '张老师', 'PHASE2', 'CONFIRM', 2, 1, '2026-07-17 16:22:08', '2026-07-17 16:22:08');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (17, 12, '赵小明', '2021001', '2021', 1, '基于深度学习的图像识别系统', 6, '刘教授', 'PHASE1', 'CONFIRM', 2, 1, '2026-07-21 20:26:31', '2026-07-23 19:54:51');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (21, 12, '赵小明', '2021001', '2021', 8, '物联网传感器网络优化研究', 10, '张老师', 'PHASE1', 'CONFIRM', 2, 1, '2026-07-23 21:13:35', '2026-07-23 21:13:35');
INSERT INTO graduation_system.mentor_assignment (id, student_id, student_name, student_no, grade, topic_id, topic_name, teacher_id, teacher_name, assignment_phase, assign_method, status, is_publicized, create_time, update_time) VALUES (22, 12, '赵小明', '2021001', '2021', 12, '软件测试自动化框架设计与实现', 8, '王老师', 'PHASE1', 'CONFIRM', 2, 1, '2026-07-23 21:14:06', '2026-07-23 21:14:06');

-- ============================================================
-- 表: teacher_qualification
-- ============================================================

create table teacher_qualification
(
    id                    bigint auto_increment comment '申报ID'
        primary key,
    teacher_id            bigint                             not null comment '申报教师ID',
    teacher_name          varchar(50)                        not null comment '教师姓名',
    teacher_no            varchar(50)                        not null comment '工号',
    dept_id               bigint                             null comment '所属系ID',
    major_id              bigint                             not null comment '申报专业ID',
    major_name            varchar(100)                       not null comment '申报专业名称',
    academic_year         varchar(20)                        not null comment '申报学年',
    research_direction    varchar(500)                       not null comment '研究方向',
    guidance_history      text                               null comment '近三年指导毕设情况',
    research_achievements text                               null comment '近三年科研成果',
    attachment_path       varchar(500)                       null comment '附件路径',
    status                tinyint  default 0                 null comment '状态: 0-待审核, 1-通过, 2-不通过',
    reject_reason         varchar(500)                       null comment '不通过原因',
    reviewer_id           bigint                             null comment '审核人ID',
    review_time           datetime                           null comment '审核时间',
    create_time           datetime default CURRENT_TIMESTAMP null,
    update_time           datetime default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP
)
    comment '导师资格申报表' charset = utf8mb4;

create index idx_major
    on teacher_qualification (major_id);

create index idx_status
    on teacher_qualification (status);

create index idx_teacher
    on teacher_qualification (teacher_id);

create index idx_year
    on teacher_qualification (academic_year);

INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (1, 6, '刘教授', 'T001', 2, 6, '计算机科学与技术', '2025-2026', '人工智能、机器学习、计算机视觉', '近三年指导毕设12人，优秀率15%', '发表SCI论文3篇，主持省部级项目2项', null, 1, null, 2, '2025-10-15 10:00:00', '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (2, 6, '刘教授', 'T001', 2, 7, '物联网工程', '2025-2026', '物联网、边缘计算', '近三年指导毕设12人，优秀率15%', '发表SCI论文3篇，主持省部级项目2项', null, 1, null, 2, '2025-10-15 10:30:00', '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (3, 7, '陈副教授', 'T002', 2, 6, '计算机科学与技术', '2025-2026', '数据库系统、数据挖掘', '近三年指导毕设8人，良好率80%', '发表核心期刊论文2篇', null, 1, null, 2, '2025-10-16 14:00:00', '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (4, 8, '王老师', 'T003', 3, 8, '软件工程', '2025-2026', '软件测试、系统架构', '近三年指导毕设6人', '发表教改论文1篇', null, 1, null, 3, '2025-10-17 09:00:00', '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (5, 9, '李老师', 'T004', 4, 10, '人工智能', '2025-2026', '深度学习、自然语言处理', '近三年指导毕设10人，优秀率20%', '发表EI论文4篇，专利3项', null, 1, null, 4, '2025-10-18 11:00:00', '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (6, 10, '张老师', 'T005', 2, 7, '物联网工程', '2025-2026', '传感器网络、RFID技术', '', '', null, 1, null, 1, '2026-07-20 20:08:41', '2026-07-14 20:52:27', '2026-07-14 20:52:27');
INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (7, 6, '刘教授', 't001', null, 8, '', '2026-2027', 'fdasfdasf', 'sadfadsfsafsdf', 'sdfafsdfsdafsdaffdsf', '/qualification/download/573c47e8d9ac489c87a5543eb31fd096.docx', 1, null, 2, '2026-07-21 19:28:06', '2026-07-21 19:25:23', '2026-07-23 15:09:39');
INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (8, 6, '刘教授', 't001', null, 8, '', '2026-2027', 'fdasfadsfsadf', 'fdsaaaaaaaaa', 'fdasfadsfsafsadfsaf', '', 2, '做的什么垃圾
', 2, '2026-07-21 19:28:15', '2026-07-21 19:25:57', '2026-07-21 19:25:57');
INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (9, 6, '刘教授', 't001', null, 8, '软件工程', '2026-2027', 'sdafasfadsf', 'sdafasfsadfas', 'fadsfsadfadsf', '', 1, null, 1, '2026-07-21 19:46:57', '2026-07-21 19:39:43', '2026-07-21 19:39:43');
INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (10, 8, '王老师', 't003', null, 8, '', '2026-2027', 'fdasfdsf', 'dsafasdfasdf', 'dasfasdfsdff', '/qualification/download/6afaadedd7ef4c1293ebae7ea9b7a9db.docx', 1, null, 1, '2026-07-21 22:10:40', '2026-07-21 21:02:39', '2026-07-23 15:09:39');
INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (11, 7, '陈副教授', 't002', null, 8, '软件工程', '2026-2027', 'fasdfsa', 'fdsafdsfd', 'adsfadfff', '/qualification/download/0008d4e5c28c4771a99f26cde2644607.docx', 1, null, 1, '2026-07-21 22:10:38', '2026-07-21 21:48:57', '2026-07-23 15:09:39');
INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (12, 11, '杨老师', 't006', null, 6, '计算机科学与技术', '2026-2027', 'fadsfsadf', 'sadfasfsdfasdf', 'sadfadsfadsfadsfads', '/api/qualification/download/b29c929e9f1540008e4affd9829a1dad.docx', 0, null, null, null, '2026-07-24 14:45:58', '2026-07-24 14:45:58');
INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (13, 11, '杨老师', 't006', null, 8, '软件工程', '2026-2027', 'ghkhkjkjk', 'fadsfadsfasf', 'adfadsfasdfsa', '/api/qualification/download/3d2ae8348d344e4f9d48560184a18e13.docx', 0, null, null, null, '2026-07-24 14:55:47', '2026-07-24 14:55:47');
INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (14, 11, '杨老师', 't006', null, 10, '人工智能', '2026-2027', 'fasdfsf', 'fdsafsadf', 'fadsfdasfasf', '/api/qualification/download/a93723e749c14ee38adb3c874b71de08.docx', 0, null, null, null, '2026-07-24 14:59:21', '2026-07-24 14:59:21');
INSERT INTO graduation_system.teacher_qualification (id, teacher_id, teacher_name, teacher_no, dept_id, major_id, major_name, academic_year, research_direction, guidance_history, research_achievements, attachment_path, status, reject_reason, reviewer_id, review_time, create_time, update_time) VALUES (15, 10, '张老师', 't005', null, 9, '数字媒体技术', '2026-2027', 'fsdafadsf', 'fdsafdsafdfdfdf', 'fdsafasdfa', '/qualification/download/35fbf3c72379413998191e7b88d39e8a.docx', 0, null, null, null, '2026-07-24 15:06:11', '2026-07-24 15:06:11');

-- ============================================================
-- 表: time_node
-- ============================================================

create table time_node
(
    id           bigint auto_increment comment '节点ID'
        primary key,
    node_code    varchar(50)                        not null comment '节点编码',
    node_name    varchar(100)                       not null comment '节点名称',
    start_time   datetime                           null comment '开始时间',
    end_time     datetime                           null comment '结束时间',
    target_grade varchar(50)                        null comment '适用年级,null表示全院',
    status       tinyint  default 1                 null comment '状态: 0-关闭, 1-开启',
    description  varchar(500)                       null comment '说明',
    create_time  datetime default CURRENT_TIMESTAMP null,
    update_time  datetime default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP,
    constraint uk_code
        unique (node_code)
)
    comment '时间节点表' charset = utf8mb4;

INSERT INTO graduation_system.time_node (id, node_code, node_name, start_time, end_time, target_grade, status, description, create_time, update_time) VALUES (1, 'QUAL', '导师资格申报', '2026-07-01 00:00:00', '2026-07-28 23:59:59', null, 1, '导师资格申报时间窗口', '2026-07-17 16:52:57', '2026-07-20 21:33:48');
INSERT INTO graduation_system.time_node (id, node_code, node_name, start_time, end_time, target_grade, status, description, create_time, update_time) VALUES (2, 'TOPIC', '课题申报', '2026-07-01 00:00:00', '2026-07-29 23:59:59', null, 1, '课题申报时间窗口', '2026-07-17 16:52:57', '2026-07-20 21:34:33');
INSERT INTO graduation_system.time_node (id, node_code, node_name, start_time, end_time, target_grade, status, description, create_time, update_time) VALUES (3, 'PUBLICIZE', '公示', '2026-04-16 00:00:00', '2026-04-20 23:59:59', null, 1, '选题结果公示时间窗口', '2026-07-17 16:52:57', '2026-07-17 16:52:57');
INSERT INTO graduation_system.time_node (id, node_code, node_name, start_time, end_time, target_grade, status, description, create_time, update_time) VALUES (5, 'SELECTION_P1_2021', '第一阶段(2021级)', '2026-07-19 15:59:15', '2026-07-26 15:59:21', '2021', 1, '第一阶段:双创/有本科导师学生优先选题', '2026-07-17 16:52:57', '2026-07-21 20:14:25');
INSERT INTO graduation_system.time_node (id, node_code, node_name, start_time, end_time, target_grade, status, description, create_time, update_time) VALUES (6, 'SELECTION_P2_2021', '第二阶段(2021级)', '2026-03-16 00:00:00', '2026-03-25 23:59:59', '2021', 1, '第二阶段:普通学生自主选题', '2026-07-17 16:52:57', '2026-07-17 16:52:57');
INSERT INTO graduation_system.time_node (id, node_code, node_name, start_time, end_time, target_grade, status, description, create_time, update_time) VALUES (7, 'SELECTION_P3_2021', '第三阶段(2021级)', '2026-07-22 15:41:25', '2026-07-31 15:41:29', '2021', 1, '第三阶段:补选', '2026-07-17 16:52:57', '2026-07-24 17:19:45');
INSERT INTO graduation_system.time_node (id, node_code, node_name, start_time, end_time, target_grade, status, description, create_time, update_time) VALUES (8, 'SELECTION_P4_2021', '第四阶段(2021级)', '2026-04-06 00:00:00', '2026-07-24 15:29:59', '2021', 1, '第四阶段:手动分配', '2026-07-17 16:52:57', '2026-07-22 15:30:03');
INSERT INTO graduation_system.time_node (id, node_code, node_name, start_time, end_time, target_grade, status, description, create_time, update_time) VALUES (9, 'SELECTION_P1_2022', '第一阶段(2022级)', '2026-07-16 16:00:00', '2026-07-22 15:59:59', '2022', 1, '第一阶段:双创/有本科导师学生优先选题', '2026-07-17 16:52:57', '2026-07-21 19:42:44');
INSERT INTO graduation_system.time_node (id, node_code, node_name, start_time, end_time, target_grade, status, description, create_time, update_time) VALUES (10, 'SELECTION_P2_2022', '第二阶段(2022级)', '2026-05-06 00:00:00', '2026-05-15 23:59:59', '2022', 1, '第二阶段:普通学生自主选题', '2026-07-17 16:52:57', '2026-07-17 16:52:57');
INSERT INTO graduation_system.time_node (id, node_code, node_name, start_time, end_time, target_grade, status, description, create_time, update_time) VALUES (11, 'SELECTION_P3_2022', '第三阶段(2022级)', '2026-05-16 00:00:00', '2026-05-25 23:59:59', '2022', 1, '第三阶段:补选', '2026-07-17 16:52:57', '2026-07-20 21:43:59');
INSERT INTO graduation_system.time_node (id, node_code, node_name, start_time, end_time, target_grade, status, description, create_time, update_time) VALUES (12, 'SELECTION_P4_2022', '第四阶段(2022级)', '2026-05-26 00:00:00', '2026-06-07 23:59:59', '2022', 1, '第四阶段:手动分配', '2026-07-17 16:52:57', '2026-07-21 15:57:09');
INSERT INTO graduation_system.time_node (id, node_code, node_name, start_time, end_time, target_grade, status, description, create_time, update_time) VALUES (13, 'DOUBLE', '双创立项申请', '2026-07-20 00:00:00', '2026-07-23 00:00:00', null, 1, '双创立项申请时间窗口', '2026-07-21 16:52:11', '2026-07-21 16:52:11');

-- ============================================================
-- 表: double_innovation_application
-- ============================================================

create table double_innovation_application
(
    id              bigint auto_increment comment '申请ID'
        primary key,
    student_id      bigint                             not null comment '学生ID',
    student_name    varchar(50)                        not null comment '学生姓名',
    student_no      varchar(50)                        not null comment '学号',
    grade           varchar(20)                        null comment '年级',
    reason          text                               null comment '申请说明',
    achievements    text                               null comment '相关成果',
    attachment_path varchar(500)                       null comment '附件路径',
    status          tinyint  default 0                 null comment '状态: 0-待审核, 1-通过, 2-不通过',
    reviewer_id     bigint                             null comment '审核人ID',
    review_time     datetime                           null comment '审核时间',
    create_time     datetime default CURRENT_TIMESTAMP null,
    update_time     datetime default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP
)
    comment '双创立项申请表' charset = utf8mb4;

create index idx_student
    on double_innovation_application (student_id);

INSERT INTO graduation_system.double_innovation_application (id, student_id, student_name, student_no, grade, reason, achievements, attachment_path, status, reviewer_id, review_time, create_time, update_time) VALUES (1, 12, '赵小明', '2021001', '2021', 'fdsafsadd', 'fdasfsafsf', '/qualification/download/e11df98a345e43afa4a8f0d48ed748eb.docx', 1, 1, '2026-07-21 20:49:32', '2026-07-21 20:48:52', '2026-07-23 15:08:22');

-- ============================================================
-- 表: operation_log
-- ============================================================

create table operation_log
(
    id             bigint auto_increment comment '日志ID'
        primary key,
    user_id        bigint                             not null comment '操作人ID',
    user_name      varchar(50)                        not null comment '操作人姓名',
    operation_type varchar(50)                        not null comment '操作类型',
    operation_desc text                               null comment '操作描述',
    target_type    varchar(50)                        null comment '目标类型: QUALIFICATION/TOPIC/SELECTION/ASSIGNMENT',
    target_id      bigint                             null comment '目标ID',
    ip_address     varchar(50)                        null comment 'IP地址',
    create_time    datetime default CURRENT_TIMESTAMP null
)
    comment '操作日志表' charset = utf8mb4;

create index idx_time
    on operation_log (create_time);

create index idx_type
    on operation_log (operation_type);

create index idx_user
    on operation_log (user_id);

INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (1, 12, '赵小明', '志愿选择', '提交1个志愿选择', 'STUDENT_SELECTION', 12, null, '2026-07-15 18:27:45');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (2, 6, '教师', '确认录取', '确认录取学生: 赵小明', 'STUDENT_SELECTION', 12, null, '2026-07-15 18:28:29');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (3, 12, '赵小明', '志愿选择', '提交4个志愿选择', 'STUDENT_SELECTION', 12, null, '2026-07-15 20:07:19');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (4, 6, '教师', '确认录取', '确认录取学生: 赵小明', 'STUDENT_SELECTION', 13, null, '2026-07-15 20:19:22');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (5, 6, '教师', '确认录取', '确认录取学生: 赵小明', 'STUDENT_SELECTION', 14, null, '2026-07-15 20:19:23');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (6, 6, '教师', '确认录取', '确认录取学生: 赵小明', 'STUDENT_SELECTION', 15, null, '2026-07-15 20:19:23');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (7, 6, '教师', '拒绝录取', '拒绝学生: 赵小明', 'STUDENT_SELECTION', 16, null, '2026-07-15 20:19:25');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (8, 13, '钱小红', '志愿选择', '提交2个志愿选择', 'STUDENT_SELECTION', 13, null, '2026-07-15 21:34:29');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (9, 8, '王老师', '数据导出', '课题申报汇总表 - 本人数据', 'EXPORT', 0, null, '2026-07-16 16:04:01');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (10, 8, '王老师', '数据导出', '导师分配汇总表 - 本人数据', 'EXPORT', 0, null, '2026-07-16 16:04:22');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (11, 2, '张主任', '数据导出', '校企协同课题统计表 - 本系数据', 'EXPORT', 0, null, '2026-07-16 16:07:18');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (12, 1, '系统管理员', '数据导出', '各系选题进度统计表 - 全院', 'EXPORT', 0, null, '2026-07-16 20:10:05');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (13, 12, '赵小明', '志愿选择', '提交1个志愿选择(阶段:PHASE1)', 'STUDENT_SELECTION', 12, null, '2026-07-17 14:56:31');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (14, 18, '郑小粉', '志愿选择', '提交1个志愿选择(阶段:PHASE2)', 'STUDENT_SELECTION', 18, null, '2026-07-17 14:57:02');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (15, 1, '系统管理员', '数据导出', '各系选题进度统计表 - 全院', 'EXPORT', 0, null, '2026-07-17 15:56:13');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (16, 1, '系统管理员', '数据导出', '校企协同课题统计表 - 全院数据', 'EXPORT', 0, null, '2026-07-17 15:57:51');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (17, 6, '刘教授', '数据导出', '选题结果汇总表 - 本人数据', 'EXPORT', 0, null, '2026-07-17 16:10:46');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (18, 10, '教师', '确认录取', '确认录取学生: 赵小明', 'STUDENT_SELECTION', 19, null, '2026-07-17 16:17:07');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (19, 10, '教师', '确认录取', '确认录取学生: 郑小粉', 'STUDENT_SELECTION', 20, null, '2026-07-17 16:22:09');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (20, 1, '系统管理员', '数据导出', '各系选题进度统计表 - 全院', 'EXPORT', 0, null, '2026-07-18 20:22:49');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (21, 1, '系统管理员', '数据导出', '各系选题进度统计表 - 全院', 'EXPORT', 0, null, '2026-07-18 20:22:50');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (22, 1, '系统管理员', '数据导出', '各系选题进度统计表 - 全院', 'EXPORT', 0, null, '2026-07-18 20:45:21');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (23, 1, '系统管理员', '数据导出', '各系选题进度统计表 - 全院', 'EXPORT', 0, null, '2026-07-18 21:44:45');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (24, 1, '系统管理员', '数据导出', '教师指导情况统计表 - 全院数据', 'EXPORT', 0, null, '2026-07-18 21:45:19');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (25, 1, '系统管理员', '数据导出', '教师指导情况统计表 - 全院数据', 'EXPORT', 0, null, '2026-07-18 22:00:20');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (26, 1, '系统管理员', '数据导出', '导师分配汇总表 - 全院数据', 'EXPORT', 0, null, '2026-07-18 22:00:47');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (27, 1, '系统管理员', '数据导出', '课题申报汇总表 - 全院数据', 'EXPORT', 0, null, '2026-07-18 22:01:06');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (28, 1, '系统管理员', '教师资格审核', '教师资格通过: ', 'TEACHER_QUALIFICATION', 6, null, '2026-07-20 20:08:41');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (29, 6, '刘教授', '教师资格提交', '提交教师资格审核申请', 'TEACHER_QUALIFICATION', 7, null, '2026-07-21 19:25:23');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (30, 6, '刘教授', '教师资格提交', '提交教师资格审核申请', 'TEACHER_QUALIFICATION', 8, null, '2026-07-21 19:25:58');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (31, 6, '刘教授', '课题提交', '提交新课题: dfafadsfadsf', 'PROJECT_TOPIC', 15, null, '2026-07-21 19:27:10');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (32, 6, '刘教授', '课题提交', '提交新课题: dfafadsfadsffffff', 'PROJECT_TOPIC', 16, null, '2026-07-21 19:27:30');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (33, 2, '张主任', '教师资格审核', '教师资格通过: ', 'TEACHER_QUALIFICATION', 7, null, '2026-07-21 19:28:06');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (34, 2, '张主任', '教师资格审核', '教师资格拒绝: 做的什么垃圾
', 'TEACHER_QUALIFICATION', 8, null, '2026-07-21 19:28:15');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (35, 2, '张主任', '课题审核', '课题审核通过: ', 'PROJECT_TOPIC', 15, null, '2026-07-21 19:28:23');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (36, 2, '张主任', '课题审核', '课题审核拒绝: 房贷首付', 'PROJECT_TOPIC', 16, null, '2026-07-21 19:28:26');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (37, 6, '刘教授', '数据导出', '课题申报汇总表 - 本人数据', 'EXPORT', 0, null, '2026-07-21 19:32:29');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (38, 6, '刘教授', '数据导出', '课题申报汇总表 - 本人数据', 'EXPORT', 0, null, '2026-07-21 19:32:47');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (39, 6, '刘教授', '教师资格提交', '提交教师资格审核申请', 'TEACHER_QUALIFICATION', 9, null, '2026-07-21 19:39:43');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (40, 1, '系统管理员', '教师资格审核', '教师资格通过: ', 'TEACHER_QUALIFICATION', 9, null, '2026-07-21 19:46:57');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (41, 12, '赵小明', '志愿选择', '提交4个志愿选择(阶段:PHASE1)', 'STUDENT_SELECTION', 12, null, '2026-07-21 20:25:14');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (42, 6, '教师', '拒绝录取', '拒绝学生: 赵小明', 'STUDENT_SELECTION', 21, null, '2026-07-21 20:26:30');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (43, 6, '教师', '确认录取', '确认录取学生: 赵小明', 'STUDENT_SELECTION', 22, null, '2026-07-21 20:26:31');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (44, 1, '系统管理员', '数据导出', '各系选题进度统计表 - 全院', 'EXPORT', 0, null, '2026-07-21 20:28:33');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (45, 6, '教师', '拒绝录取', '拒绝学生: 赵小明', 'STUDENT_SELECTION', 23, null, '2026-07-21 20:44:33');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (46, 6, '教师', '拒绝录取', '拒绝学生: 赵小明', 'STUDENT_SELECTION', 24, null, '2026-07-21 20:44:33');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (47, 8, '王老师', '教师资格提交', '提交教师资格审核申请', 'TEACHER_QUALIFICATION', 10, null, '2026-07-21 21:02:40');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (48, 7, '陈副教授', '教师资格提交', '提交教师资格审核申请', 'TEACHER_QUALIFICATION', 11, null, '2026-07-21 21:48:58');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (49, 1, '系统管理员', '教师资格审核', '教师资格通过: ', 'TEACHER_QUALIFICATION', 11, null, '2026-07-21 22:10:38');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (50, 1, '系统管理员', '教师资格审核', '教师资格通过: ', 'TEACHER_QUALIFICATION', 10, null, '2026-07-21 22:10:40');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (51, 7, '陈副教授', '课题提交', '提交新课题: fsdfasdf', 'PROJECT_TOPIC', 17, null, '2026-07-21 22:21:23');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (52, 7, '陈副教授', '课题提交', '提交新课题: fsdfasdf', 'PROJECT_TOPIC', 18, null, '2026-07-21 22:28:16');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (53, 1, '系统管理员', '课题审核', '课题审核通过: ', 'PROJECT_TOPIC', 18, null, '2026-07-21 22:28:46');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (54, 1, '系统管理员', '课题审核', '课题审核通过: ', 'PROJECT_TOPIC', 17, null, '2026-07-21 22:28:47');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (55, 7, '陈副教授', '课题提交', '提交新课题: fdasfdsf', 'PROJECT_TOPIC', 19, null, '2026-07-21 22:35:44');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (56, 7, '陈副教授', '课题提交', '提交新课题: 幅度萨芬大师傅', 'PROJECT_TOPIC', 20, null, '2026-07-22 15:11:18');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (57, 7, '陈副教授', '课题删除', '删除课题: 幅度萨芬大师傅', 'PROJECT_TOPIC', 20, null, '2026-07-22 15:11:47');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (58, 12, '赵小明', '手动分配', '手动分配导师: 学生->教师: 陈副教授', 'MENTOR_ASSIGNMENT', 18, null, '2026-07-22 16:31:26');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (59, 12, '赵小明', '手动分配', '手动分配导师: 学生->教师: 李老师', 'MENTOR_ASSIGNMENT', 19, null, '2026-07-22 16:32:19');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (60, 12, '赵小明', '手动分配', '手动分配导师: 学生->教师: 陈副教授', 'MENTOR_ASSIGNMENT', 20, null, '2026-07-22 16:39:18');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (61, 12, '赵小明', '手动分配', '手动分配导师: 学生->教师: 陈副教授', 'MENTOR_ASSIGNMENT', 1, null, '2026-07-23 15:20:16');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (62, 1, '系统管理员', '数据导出', '校企协同课题统计表 - 全院数据', 'EXPORT', 0, null, '2026-07-23 17:17:50');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (63, 12, '赵小明', '志愿选择', '提交2个志愿选择(阶段:PHASE1)', 'STUDENT_SELECTION', 12, null, '2026-07-23 21:12:52');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (64, 10, '教师', '确认录取', '确认录取学生: 赵小明', 'STUDENT_SELECTION', 25, null, '2026-07-23 21:13:35');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (65, 8, '教师', '确认录取', '确认录取学生: 赵小明', 'STUDENT_SELECTION', 26, null, '2026-07-23 21:14:06');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (66, 13, '钱小红', '志愿选择', '提交2个志愿选择(阶段:PHASE1)', 'STUDENT_SELECTION', 13, null, '2026-07-23 21:59:13');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (67, 8, '教师', '拒绝录取', '拒绝学生: 钱小红', 'STUDENT_SELECTION', 17, null, '2026-07-23 22:02:13');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (68, 8, '教师', '拒绝录取', '拒绝学生: 钱小红', 'STUDENT_SELECTION', 27, null, '2026-07-23 22:02:14');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (69, 8, '教师', '拒绝录取', '拒绝学生: 钱小红', 'STUDENT_SELECTION', 18, null, '2026-07-23 22:02:14');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (70, 9, '教师', '拒绝录取', '拒绝学生: 钱小红', 'STUDENT_SELECTION', 28, null, '2026-07-23 22:04:18');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (71, 23, 'maoyufan', '志愿选择', '提交1个志愿选择(阶段:PHASE1)', 'STUDENT_SELECTION', 23, null, '2026-07-23 22:28:55');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (72, 11, '杨老师', '教师资格提交', '提交教师资格审核申请', 'TEACHER_QUALIFICATION', 12, null, '2026-07-24 14:45:58');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (73, 11, '杨老师', '教师资格提交', '提交教师资格审核申请', 'TEACHER_QUALIFICATION', 13, null, '2026-07-24 14:55:48');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (74, 11, '杨老师', '教师资格提交', '提交教师资格审核申请', 'TEACHER_QUALIFICATION', 14, null, '2026-07-24 14:59:22');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (75, 10, '张老师', '课题提交', '提交新课题: aaaaaaaaaa', 'PROJECT_TOPIC', 21, null, '2026-07-24 15:04:53');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (76, 10, '张老师', '教师资格提交', '提交教师资格审核申请', 'TEACHER_QUALIFICATION', 15, null, '2026-07-24 15:06:12');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (77, 1, '系统管理员', '数据导出', '课题申报汇总表 - 全院数据', 'EXPORT', 0, null, '2026-07-24 15:18:14');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (78, 1, '系统管理员', '数据导出', '各系选题进度统计表 - 全院', 'EXPORT', 0, null, '2026-07-24 15:18:39');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (79, 24, 'myf', '志愿选择', '提交3个志愿选择(阶段:PHASE3)', 'STUDENT_SELECTION', 24, null, '2026-07-24 17:21:57');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (80, 6, '刘教授', '数据导出', '课题申报汇总表 - 本人数据', 'EXPORT', 0, null, '2026-07-24 17:35:45');
INSERT INTO graduation_system.operation_log (id, user_id, user_name, operation_type, operation_desc, target_type, target_id, ip_address, create_time) VALUES (81, 1, '系统管理员', '数据导出', '各系选题进度统计表 - 全院', 'EXPORT', 0, null, '2026-07-24 20:01:33');


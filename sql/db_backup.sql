-- MySQL dump 10.13  Distrib 8.0.31, for Win64 (x86_64)
--
-- Host: localhost    Database: graduation_system_backup_backup
-- ------------------------------------------------------
-- Server version	8.0.31

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

SET NAMES utf8mb4;

--
-- Table structure for table `double_innovation_application`
--

DROP TABLE IF EXISTS `double_innovation_application`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `double_innovation_application` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '申请ID',
  `student_id` bigint NOT NULL COMMENT '学生ID',
  `student_name` varchar(50) NOT NULL COMMENT '学生姓名',
  `student_no` varchar(50) NOT NULL COMMENT '学号',
  `grade` varchar(20) DEFAULT NULL COMMENT '年级',
  `class_name` varchar(50) DEFAULT NULL COMMENT '班级',
  `reason` text COMMENT '申请说明',
  `achievements` text COMMENT '相关成果',
  `attachment_path` varchar(500) DEFAULT NULL COMMENT '附件路径',
  `status` tinyint DEFAULT '0' COMMENT '状态: 0-待审核, 1-通过, 2-不通过',
  `reviewer_id` bigint DEFAULT NULL COMMENT '审核人ID',
  `review_time` datetime DEFAULT NULL COMMENT '审核时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `review_comment` varchar(500) DEFAULT NULL COMMENT '审核意见/拒绝原因',
  PRIMARY KEY (`id`),
  KEY `idx_student` (`student_id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='双创立项申请表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `double_innovation_application`
--

LOCK TABLES `double_innovation_application` WRITE;
/*!40000 ALTER TABLE `double_innovation_application` DISABLE KEYS */;
/*!40000 ALTER TABLE `double_innovation_application` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `mentor_assignment`
--

DROP TABLE IF EXISTS `mentor_assignment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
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
  `status` tinyint DEFAULT '0' COMMENT '状态: 0-待分配, 1-已分配, 2-已公示, 3-已生效',
  `is_publicized` tinyint DEFAULT '0' COMMENT '是否已公示: 0-否, 1-是',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_student` (`student_id`),
  KEY `idx_teacher` (`teacher_id`),
  KEY `idx_topic` (`topic_id`),
  KEY `idx_grade` (`grade`),
  KEY `idx_phase` (`assignment_phase`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='导师分配表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `mentor_assignment`
--

LOCK TABLES `mentor_assignment` WRITE;
/*!40000 ALTER TABLE `mentor_assignment` DISABLE KEYS */;
/*!40000 ALTER TABLE `mentor_assignment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `operation_log`
--

DROP TABLE IF EXISTS `operation_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `operation_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `user_id` bigint NOT NULL COMMENT '操作人ID',
  `user_name` varchar(50) NOT NULL COMMENT '操作人姓名',
  `operation_type` varchar(50) NOT NULL COMMENT '操作类型',
  `operation_desc` text COMMENT '操作描述',
  `target_type` varchar(50) DEFAULT NULL COMMENT '目标类型: QUALIFICATION/TOPIC/SELECTION/ASSIGNMENT',
  `target_id` bigint DEFAULT NULL COMMENT '目标ID',
  `ip_address` varchar(50) DEFAULT NULL COMMENT 'IP地址',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_type` (`operation_type`),
  KEY `idx_time` (`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=224 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作日志表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `operation_log`
--

LOCK TABLES `operation_log` WRITE;
/*!40000 ALTER TABLE `operation_log` DISABLE KEYS */;
INSERT INTO `operation_log` VALUES (187,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',18,'0:0:0:0:0:0:0:1','2026-10-31 16:22:28'),(188,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',19,'0:0:0:0:0:0:0:1','2026-10-31 16:29:10'),(189,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',20,'0:0:0:0:0:0:0:1','2026-10-31 16:38:35'),(190,1,'系统管理员','新增/提交','执行USER（create）','USER',28,'0:0:0:0:0:0:0:1','2026-10-31 16:52:13'),(191,1,'系统管理员','修改','执行USER（update）','USER',1,'0:0:0:0:0:0:0:1','2026-10-31 16:53:14'),(192,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',21,'0:0:0:0:0:0:0:1','2026-10-31 16:54:19'),(193,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',22,'0:0:0:0:0:0:0:1','2026-10-31 16:54:53'),(194,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',23,'0:0:0:0:0:0:0:1','2026-10-31 16:55:29'),(195,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',24,'0:0:0:0:0:0:0:1','2026-10-31 16:55:47'),(196,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',25,'0:0:0:0:0:0:0:1','2026-10-31 16:56:20'),(197,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',26,'0:0:0:0:0:0:0:1','2026-10-31 16:56:32'),(198,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',27,'0:0:0:0:0:0:0:1','2026-10-31 16:57:29'),(199,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',28,'0:0:0:0:0:0:0:1','2026-10-31 16:57:51'),(200,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',29,'0:0:0:0:0:0:0:1','2026-10-31 16:58:07'),(201,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',30,'0:0:0:0:0:0:0:1','2026-10-31 16:58:26'),(202,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',31,'0:0:0:0:0:0:0:1','2026-10-31 17:00:22'),(203,1,'系统管理员','新增/提交','执行ORGANIZATION（save）','ORGANIZATION',32,'0:0:0:0:0:0:0:1','2026-10-31 17:02:07'),(204,1,'教学秘书','新增/提交','执行USER（importUsers）','USER',NULL,'0:0:0:0:0:0:0:1','2026-10-31 17:24:20'),(205,1,'教学秘书','新增/提交','执行USER（create）','USER',124,'0:0:0:0:0:0:0:1','2026-10-31 17:27:18'),(206,1,'教学秘书','新增/提交','执行USER（create）','USER',125,'0:0:0:0:0:0:0:1','2026-10-31 17:30:10'),(207,1,'教学秘书','新增/提交','执行USER（create）','USER',126,'0:0:0:0:0:0:0:1','2026-10-31 17:31:17'),(208,1,'教学秘书','新增/提交','执行USER（create）','USER',127,'0:0:0:0:0:0:0:1','2026-10-31 17:32:26'),(209,1,'教学秘书','新增/提交','执行USER（create）','USER',128,'0:0:0:0:0:0:0:1','2026-10-31 17:33:08'),(210,1,'教学秘书','新增/提交','执行USER（create）','USER',129,'0:0:0:0:0:0:0:1','2026-10-31 17:34:38'),(211,1,'教学秘书','修改','修改密码PROFILE（changePassword）','PROFILE',NULL,'0:0:0:0:0:0:0:1','2026-10-31 18:29:03'),(212,1,'教学秘书','新增/提交','执行USER（importUsers）','USER',NULL,'0:0:0:0:0:0:0:1','2026-10-31 18:35:53'),(213,1,'教学秘书','新增/提交','执行USER（importUsers）','USER',NULL,'0:0:0:0:0:0:0:1','2026-10-31 18:41:01'),(214,1,'教学秘书','新增/提交','执行USER（importUsers）','USER',NULL,'0:0:0:0:0:0:0:1','2026-10-31 18:43:15'),(215,1,'教学秘书','新增/提交','执行USER（importUsers）','USER',NULL,'0:0:0:0:0:0:0:1','2026-10-31 18:44:21'),(216,1,'教学秘书','新增/提交','执行USER（importUsers）','USER',NULL,'0:0:0:0:0:0:0:1','2026-10-31 18:46:55'),(217,1,'教学秘书','新增/提交','执行USER（importUsers）','USER',NULL,'0:0:0:0:0:0:0:1','2026-10-31 18:48:18'),(218,1,'教学秘书','修改','执行ORGANIZATION（update）','ORGANIZATION',27,'0:0:0:0:0:0:0:1','2026-10-31 18:50:04'),(219,1,'教学秘书','修改','执行ORGANIZATION（update）','ORGANIZATION',28,'0:0:0:0:0:0:0:1','2026-10-31 18:50:12'),(220,1,'教学秘书','修改','执行ORGANIZATION（update）','ORGANIZATION',29,'0:0:0:0:0:0:0:1','2026-10-31 18:50:17'),(221,1,'教学秘书','修改','执行ORGANIZATION（update）','ORGANIZATION',30,'0:0:0:0:0:0:0:1','2026-10-31 18:50:23'),(222,1,'教学秘书','修改','执行ORGANIZATION（update）','ORGANIZATION',31,'0:0:0:0:0:0:0:1','2026-10-31 18:50:27'),(223,1,'教学秘书','修改','执行ORGANIZATION（update）','ORGANIZATION',32,'0:0:0:0:0:0:0:1','2026-10-31 18:50:32');
/*!40000 ALTER TABLE `operation_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `organization`
--

DROP TABLE IF EXISTS `organization`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `organization` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '机构ID',
  `name` varchar(100) NOT NULL COMMENT '机构名称',
  `org_type` varchar(20) NOT NULL COMMENT '机构类型: COLLEGE-学院, DEPT-系, MAJOR-专业',
  `class_name` varchar(50) DEFAULT NULL COMMENT '班级(专业类型使用)',
  `parent_id` bigint DEFAULT NULL COMMENT '父机构ID',
  `code` varchar(50) DEFAULT NULL COMMENT '机构编码',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `status` tinyint DEFAULT '1' COMMENT '状态: 0-禁用, 1-正常',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_parent` (`parent_id`),
  KEY `idx_type` (`org_type`)
) ENGINE=InnoDB AUTO_INCREMENT=33 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='组织机构表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `organization`
--

LOCK TABLES `organization` WRITE;
/*!40000 ALTER TABLE `organization` DISABLE KEYS */;
INSERT INTO `organization` VALUES (20,'计算机与人工智能学院','COLLEGE',NULL,NULL,'COL001',0,1,'2026-10-31 16:38:35','2026-10-31 16:38:35'),(21,'网络工程系','DEPT',NULL,20,'DEPT001',1,1,'2026-10-31 16:54:18','2026-10-31 16:54:18'),(22,'科技学院','DEPT',NULL,20,'DEPT002',2,1,'2026-10-31 16:54:52','2026-10-31 16:54:52'),(23,'计算机科学与技术系','DEPT',NULL,20,'DEPT003',3,1,'2026-10-31 16:55:29','2026-10-31 16:55:29'),(24,'软件工程系','DEPT',NULL,20,'DEPT004',4,1,'2026-10-31 16:55:46','2026-10-31 16:55:46'),(25,'人工智能系','DEPT',NULL,20,'DEPT005',5,1,'2026-10-31 16:56:19','2026-10-31 16:56:19'),(26,'智能科学与技术系','DEPT',NULL,20,'DEPT006',6,1,'2026-10-31 16:56:31','2026-10-31 16:56:31'),(27,'计算机科学与技术（科技学院）','MAJOR','2301',22,'MAJ001',7,1,'2026-10-31 16:57:29','2026-10-31 18:50:04'),(28,'计算机科学与技术（科技学院）','MAJOR','2302',22,'MAJ002',8,1,'2026-10-31 16:57:51','2026-10-31 18:50:12'),(29,'计算机科学与技术（科技学院）','MAJOR','2303',22,'MAJ003',9,1,'2026-10-31 16:58:07','2026-10-31 18:50:16'),(30,'计算机科学与技术（科技学院）','MAJOR','2304',22,'MAJ004',10,1,'2026-10-31 16:58:25','2026-10-31 18:50:23'),(31,'计算机科学与技术（科技学院）','MAJOR','2305',22,'MAJ005',11,1,'2026-10-31 17:00:21','2026-10-31 18:50:27'),(32,'计算机科学与技术（科技学院）','MAJOR','2306',22,'MAJ006',12,1,'2026-10-31 17:02:07','2026-10-31 18:50:31');
/*!40000 ALTER TABLE `organization` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `project_topic`
--

DROP TABLE IF EXISTS `project_topic`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `project_topic` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '课题ID',
  `topic_code` varchar(50) NOT NULL COMMENT '课题编号',
  `topic_name` varchar(200) NOT NULL COMMENT '课题名称',
  `target_grade` varchar(20) DEFAULT NULL COMMENT '面向年级',
  `target_major_ids` varchar(500) NOT NULL COMMENT '面向专业ID列表，逗号分隔',
  `target_major_names` varchar(500) DEFAULT NULL COMMENT '面向专业名称列表',
  `topic_type` varchar(50) NOT NULL COMMENT '课题类型: DESIGN-工程设计, THEORY-理论研究, APPLICATION-应用开发, OTHER-其他',
  `is_enterprise` tinyint DEFAULT '0' COMMENT '是否校企协同: 0-否, 1-是',
  `enterprise_name` varchar(200) DEFAULT NULL COMMENT '企业名称',
  `abstract_content` text NOT NULL COMMENT '研究内容摘要',
  `tech_route` text COMMENT '技术路线',
  `expected_result` text COMMENT '预期成果',
  `teacher_id` bigint NOT NULL COMMENT '申报教师ID',
  `teacher_name` varchar(50) NOT NULL COMMENT '申报教师姓名',
  `dept_id` bigint DEFAULT NULL COMMENT '所属系ID',
  `status` tinyint DEFAULT '0' COMMENT '状态: 0-待审核, 1-通过, 2-不通过, 3-已撤销',
  `reject_reason` varchar(500) DEFAULT NULL COMMENT '不通过原因',
  `reject_attachment_path` varchar(500) DEFAULT NULL COMMENT '驳回示例文件路径',
  `reviewer_id` bigint DEFAULT NULL COMMENT '审核人ID',
  `review_time` datetime DEFAULT NULL COMMENT '审核时间',
  `selected_count` int DEFAULT '0' COMMENT '已选学生数',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `attachment_path` text COMMENT '课题文件路径',
  `enterprise_attachment_path` text COMMENT '企业文件路径',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_topic_code` (`topic_code`),
  KEY `idx_teacher` (`teacher_id`),
  KEY `idx_status` (`status`),
  KEY `idx_dept` (`dept_id`),
  KEY `idx_target_grade_status` (`target_grade`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课题申报表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `project_topic`
--

LOCK TABLES `project_topic` WRITE;
/*!40000 ALTER TABLE `project_topic` DISABLE KEYS */;
/*!40000 ALTER TABLE `project_topic` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `project_topic_backup_20260815`
--

DROP TABLE IF EXISTS `project_topic_backup_20260815`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `project_topic_backup_20260815` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '课题ID',
  `topic_code` varchar(50) NOT NULL COMMENT '课题编号',
  `topic_name` varchar(200) NOT NULL COMMENT '课题名称',
  `major_id` bigint NOT NULL COMMENT '所属专业ID',
  `major_name` varchar(100) NOT NULL COMMENT '所属专业名称',
  `target_major_ids` varchar(500) DEFAULT NULL COMMENT '面向专业ID列表,逗号分隔',
  `target_major_names` varchar(500) DEFAULT NULL COMMENT '面向专业名称列表',
  `topic_type` varchar(50) NOT NULL COMMENT '课题类型: DESIGN-工程设计, THEORY-理论研究, APPLICATION-应用开发, OTHER-其他',
  `is_enterprise` tinyint DEFAULT '0' COMMENT '是否校企协同: 0-否, 1-是',
  `enterprise_name` varchar(200) DEFAULT NULL COMMENT '企业名称',
  `abstract_content` text NOT NULL COMMENT '研究内容摘要',
  `tech_route` text COMMENT '技术路线',
  `expected_result` text COMMENT '预期成果',
  `difficulty_level` varchar(10) NOT NULL COMMENT '难度等级: A/B/C',
  `teacher_id` bigint NOT NULL COMMENT '申报教师ID',
  `teacher_name` varchar(50) NOT NULL COMMENT '申报教师姓名',
  `dept_id` bigint DEFAULT NULL COMMENT '所属系ID',
  `status` tinyint DEFAULT '0' COMMENT '状态: 0-待审核, 1-通过, 2-不通过, 3-已选用, 4-已停用',
  `reject_reason` varchar(500) DEFAULT NULL COMMENT '不通过原因',
  `reviewer_id` bigint DEFAULT NULL COMMENT '审核人ID',
  `review_time` datetime DEFAULT NULL COMMENT '审核时间',
  `selected_count` int DEFAULT '0' COMMENT '已选学生数',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_topic_code` (`topic_code`),
  KEY `idx_teacher` (`teacher_id`),
  KEY `idx_major` (`major_id`),
  KEY `idx_status` (`status`),
  KEY `idx_dept` (`dept_id`)
) ENGINE=InnoDB AUTO_INCREMENT=22 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课题申报表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `project_topic_backup_20260815`
--

LOCK TABLES `project_topic_backup_20260815` WRITE;
/*!40000 ALTER TABLE `project_topic_backup_20260815` DISABLE KEYS */;
/*!40000 ALTER TABLE `project_topic_backup_20260815` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `project_topic_major_review`
--

DROP TABLE IF EXISTS `project_topic_major_review`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `project_topic_major_review` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `topic_id` bigint NOT NULL,
  `major_id` bigint NOT NULL,
  `major_name` varchar(100) NOT NULL,
  `department_id` bigint NOT NULL,
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0待审核 1通过 2不通过',
  `reject_reason` varchar(500) DEFAULT NULL,
  `reject_attachment_path` varchar(500) DEFAULT NULL,
  `reviewer_id` bigint DEFAULT NULL,
  `review_time` datetime DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_topic_major` (`topic_id`,`major_id`),
  KEY `idx_topic_dept` (`topic_id`,`department_id`),
  KEY `idx_topic_major_status` (`topic_id`,`major_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=66 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课题按专业审核记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `project_topic_major_review`
--

LOCK TABLES `project_topic_major_review` WRITE;
/*!40000 ALTER TABLE `project_topic_major_review` DISABLE KEYS */;
/*!40000 ALTER TABLE `project_topic_major_review` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `project_topic_major_review_before_scope_fix_20260829`
--

DROP TABLE IF EXISTS `project_topic_major_review_before_scope_fix_20260829`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `project_topic_major_review_before_scope_fix_20260829` (
  `id` bigint NOT NULL DEFAULT '0',
  `topic_id` bigint NOT NULL,
  `major_id` bigint NOT NULL,
  `major_name` varchar(100) NOT NULL,
  `department_id` bigint NOT NULL,
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0待审核 1通过 2不通过',
  `reject_reason` varchar(500) DEFAULT NULL,
  `reject_attachment_path` varchar(500) DEFAULT NULL,
  `reviewer_id` bigint DEFAULT NULL,
  `review_time` datetime DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `project_topic_major_review_before_scope_fix_20260829`
--

LOCK TABLES `project_topic_major_review_before_scope_fix_20260829` WRITE;
/*!40000 ALTER TABLE `project_topic_major_review_before_scope_fix_20260829` DISABLE KEYS */;
/*!40000 ALTER TABLE `project_topic_major_review_before_scope_fix_20260829` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `student_selection`
--

DROP TABLE IF EXISTS `student_selection`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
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
  `status` tinyint DEFAULT '0' COMMENT '状态: 0-待确认, 1-已录取, 2-已拒绝, 3-已调整',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_student` (`student_id`),
  KEY `idx_topic` (`topic_id`),
  KEY `idx_teacher` (`teacher_id`),
  KEY `idx_grade` (`grade`),
  KEY `idx_phase` (`selection_phase`),
  KEY `idx_volunteer` (`student_id`,`volunteer_order`),
  KEY `idx_student_phase_status` (`student_id`,`selection_phase`,`status`),
  KEY `idx_topic_status` (`topic_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=39 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学生选题记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `student_selection`
--

LOCK TABLES `student_selection` WRITE;
/*!40000 ALTER TABLE `student_selection` DISABLE KEYS */;
/*!40000 ALTER TABLE `student_selection` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role`
--

DROP TABLE IF EXISTS `sys_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_code` varchar(50) NOT NULL COMMENT '角色编码',
  `role_name` varchar(100) NOT NULL COMMENT '角色名称',
  `description` varchar(500) DEFAULT NULL COMMENT '描述',
  `status` tinyint DEFAULT '1' COMMENT '状态: 0-禁用, 1-正常',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`role_code`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role`
--

LOCK TABLES `sys_role` WRITE;
/*!40000 ALTER TABLE `sys_role` DISABLE KEYS */;
/*!40000 ALTER TABLE `sys_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_user`
--

DROP TABLE IF EXISTS `sys_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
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
  `class_name` varchar(50) DEFAULT NULL COMMENT '班级(学生用)',
  `advisor_id` bigint DEFAULT NULL COMMENT '本科导师ID(学生用)',
  `status` tinyint DEFAULT '1' COMMENT '状态: 0-禁用, 1-正常',
  `is_double_innovation` tinyint DEFAULT '0' COMMENT '是否双创立项: 0-否, 1-是',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_org` (`org_id`),
  KEY `idx_role` (`role_codes`(100)),
  KEY `idx_grade` (`grade`)
) ENGINE=InnoDB AUTO_INCREMENT=355 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user`
--

LOCK TABLES `sys_user` WRITE;
/*!40000 ALTER TABLE `sys_user` DISABLE KEYS */;
INSERT INTO `sys_user` VALUES (1,'08000','$2a$10$k1cKte49Iq6Y9hO7o7MteeyNTWZeCzX/Jgu4gEH4Opj9W35qkZ8pu','教学秘书',1,NULL,'COLLEGE_ADMIN','男','','',NULL,'',NULL,1,0,'2026-07-14 20:52:27','2026-10-31 18:29:03'),(28,'08999','$2a$10$/SswTgWTU/XEqPaxXDPHEuRtntTWiNiDwc1DwPzVqbI3MX68IE48y','管理员',NULL,NULL,'COLLEGE_ADMIN','男','','','','',NULL,1,0,'2026-10-31 16:52:13','2026-10-31 16:52:12'),(29,'10206','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','漆勇',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(30,'10705','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','朱文球',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(31,'10712','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','杨伟丰',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(32,'10716','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','向剑伟',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(33,'10717','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','向华政',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(34,'10718','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','翁艳彬',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(35,'10719','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','王志兵',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(36,'10720','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','王平',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(37,'10721','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','唐承亮',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(38,'10726','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','彭召意',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(39,'10730','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','梁爱南',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(40,'10732','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','李建设',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(41,'10733','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','李长云',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(42,'10736','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','蒋鸿',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(43,'10742','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','刘立',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(44,'10743','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','文志强',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(45,'10748','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','刘阳1',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(46,'10749','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','文志诚',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(47,'10757','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','许赛华',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(48,'10758','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','言天舒',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(49,'10759','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','易德成',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(50,'10760','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','易华容',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(51,'10761','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','易胜秋',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(52,'10763','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','肖小克',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(53,'10767','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','周浩',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(54,'10768','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','周一玲',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(55,'10769','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','左新娥',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(56,'10770','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','陈芳勤',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(57,'10772','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','何亚黎',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(58,'10773','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','洪升彪',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(59,'10775','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','侯俐',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(60,'10776','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','黄勃',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(61,'10779','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','欧阳旻',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(62,'10780','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','彭国星',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(63,'10782','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','唐黎黎',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(64,'10783','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','唐柳春',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(65,'10785','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','陈莉丽',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(66,'10786','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','程拥军',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(67,'10788','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','邓晓军',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(68,'10789','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','董刚',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(69,'10790','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','古英',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(70,'10791','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','何丽平',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(71,'10795','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','李玉龙',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(72,'10797','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','刘红文',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(73,'10799','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','刘莉2',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(74,'10801','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','龙巧云',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(75,'10803','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','孟士超',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(76,'10806','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','沈浩',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(77,'10807','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','谭旺华',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(78,'10808','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','陶立新',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(79,'10809','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','田源',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(80,'10812','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','杨金',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(81,'10813','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','杨名念',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(82,'10816','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','叶翌晖',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(83,'10818','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','于雷',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(84,'10819','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','袁义',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(85,'10820','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','曾敏',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(86,'10821','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','翟霞',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(87,'10822','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','张花馗',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(88,'10827','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','曾志浩',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(89,'11475','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','李芳2',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(90,'11619','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','何频捷',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(91,'11621','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','胡纯蓉',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(92,'11622','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','文志华',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(93,'11750','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','王玲',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(94,'12139','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','袁海军',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(95,'13617','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','曾志高',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(96,'13668','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','袁鑫攀',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(97,'13701','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','彭成',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(98,'13761','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','徐曦',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(99,'13808','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','张潇云',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(100,'13820','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','黄鑫',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(101,'13825','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','王亚',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(102,'13870','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','张龙信',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(103,'13942','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','倪炜',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(104,'14077','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','万烂军',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(105,'14090','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','丁立敏',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(106,'14120','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','彭利红',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(107,'14432','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','石帮兵',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(108,'14529','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','艾丽华',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(109,'14562','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','赵文玉',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(110,'14605','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','曹步清',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(111,'14654','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','林生',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(112,'14666','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','郭青松',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(113,'14746','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','谢湘',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(114,'70062','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','曾盼',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(115,'70174','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','张鑫',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(116,'90003','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','肖哲',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(117,'90044','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','刘芳2',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(118,'90098','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','夏维舟',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(119,'90099','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','肖满生',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(120,'90108','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','阳娣兰',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(121,'90125','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','张居武',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(122,'14747','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','刘善鹏',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(123,'14815','$2a$10$9Uail.dkkOc2UK.Z4VZbmu8dDxNpEyd5scFPtd20GZkMEdici29h.','杨翌虢',NULL,NULL,'TEACHER','男',NULL,NULL,NULL,NULL,NULL,1,0,'2026-10-31 17:24:20','2026-10-31 17:24:20'),(124,'10723','$2a$10$1hS/vayJz1/VS5d76STXKOxKbKqxIY/KQ9KLkYQ6DBepK0WH7rGIC','饶居华',21,NULL,'TEACHER,DEPT_ADMIN','女','','','','',NULL,1,0,'2026-10-31 17:27:18','2026-10-31 17:27:17'),(125,'10729','$2a$10$Ye8w.ptSpJp3qeD4ffqS2ePihWC0sVN5f7T2Iy00nyLIfUbdAJzYG','刘强',22,NULL,'TEACHER,DEPT_ADMIN','男','','','','',NULL,1,0,'2026-10-31 17:30:10','2026-10-31 17:30:10'),(126,'10762','$2a$10$Ps4zOzd0EIR9rO/KVY0HxOcJIPTVF11E9vxYjn6AFsRRj9oc/76Aa','童启',22,NULL,'TEACHER,DEPT_ADMIN','女','','','','',NULL,1,0,'2026-10-31 17:31:17','2026-10-31 17:31:17'),(127,'10777','$2a$10$J7eaRK9Zhq6iAsOGUOCGE.tG68YhC1C2l0PP6CttTw.5LUzUNAajK','李欣',23,NULL,'TEACHER,DEPT_ADMIN','女','','','','',NULL,1,0,'2026-10-31 17:32:26','2026-10-31 17:32:25'),(128,'13960','$2a$10$Nkqy4e5qA0b0fPy5ymJTE.SMwocCCKcfrGsj4TXcB5u8iPjdEOdxq','周丽娟',24,NULL,'TEACHER,DEPT_ADMIN','女','','','','',NULL,1,0,'2026-10-31 17:33:08','2026-10-31 17:33:07'),(129,'14773','$2a$10$HO8NWVV6EMUzRCaKbHgZe.QXB.qCgzmcNP0sPm83OxUbZ2vQx8Y7O','张萌',25,NULL,'TEACHER,DEPT_ADMIN','女','','','','',NULL,1,0,'2026-10-31 17:34:38','2026-10-31 17:34:38'),(130,'22412080505','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','易文杰',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(131,'22412080630','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','黄韵涛',27,'MAJOR','STUDENT','女',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(132,'23412030101','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','司超祺',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(133,'23412030102','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','彭志豪',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(134,'23412030103','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','张钟乾',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(135,'23412030104','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','何政宇',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(136,'23412030105','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','罗杰',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(137,'23412030107','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','李琳',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(138,'23412030108','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','刘烈浩',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(139,'23412030109','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','林轩',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(140,'23412030110','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','舒吉',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(141,'23412030111','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','朱礼方',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(142,'23412030112','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','吴科',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(143,'23412030113','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','罗亮',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(144,'23412030114','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','黄凯',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(145,'23412030115','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','黄亮',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(146,'23412030116','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','欧胜安',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(147,'23412030117','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','欧阳佳瑶',27,'MAJOR','STUDENT','女',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(148,'23412030118','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','龚瑞洋',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(149,'23412030119','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','张志文',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(150,'23412030120','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','尹都',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(151,'23412030121','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','陆益何',27,'MAJOR','STUDENT','女',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(152,'23412030123','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','周尊杰',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(153,'23412030124','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','曾志明',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(154,'23412030125','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','李至刚',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(155,'23412030126','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','周超',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(156,'23412030128','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','伍昊鹏',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(157,'23412030129','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','苏银',27,'MAJOR','STUDENT','女',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(158,'23412030130','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','周仁杰',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(159,'23412030131','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','庞冰然',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(160,'23412030132','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','秦圣旸',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(161,'23412030133','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','郑永慧',27,'MAJOR','STUDENT','女',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(162,'23412110604','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','黄杨虹',27,'MAJOR','STUDENT','女',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(163,'23412110626','$2a$10$jb0sY6SNzQ3WbjSpsfuPG.J8I2tAt1kjVZ2F/45gDVmEewBxex1zW','刘烨',27,'MAJOR','STUDENT','男',NULL,NULL,'2023','2301',NULL,1,0,'2026-10-31 18:35:53','2026-10-31 18:35:53'),(164,'21412030222','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','王礼甲',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(165,'21412030305','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','向锦',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(166,'21412080335','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','黄生华',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(167,'22412030203','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','罗世定',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(168,'23412030201','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','戴荣星',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(169,'23412030202','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','曾佳雪',28,'MAJOR','STUDENT','女',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(170,'23412030203','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','林思翔',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(171,'23412030204','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','钟佳凯',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(172,'23412030205','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','李明洋',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(173,'23412030206','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','盛家辉',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(174,'23412030207','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','谢明佳',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(175,'23412030208','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','黄超',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(176,'23412030209','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','喻运发',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(177,'23412030210','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','胡佳敏',28,'MAJOR','STUDENT','女',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(178,'23412030211','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','何梓炎',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(179,'23412030212','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','刘巧',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(180,'23412030213','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','龚家均',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(181,'23412030214','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','卿云龙',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(182,'23412030215','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','沈晨',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(183,'23412030216','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','刘政和',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(184,'23412030217','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','周一凡',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(185,'23412030218','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','贺书坤',28,'MAJOR','STUDENT','女',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(186,'23412030219','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','周智健',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(187,'23412030220','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','胡涵清',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(188,'23412030221','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','盛亮',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(189,'23412030222','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','瞿起扬',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(190,'23412030223','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','陈倩',28,'MAJOR','STUDENT','女',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(191,'23412030224','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','毛彪',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(192,'23412030225','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','彭凌峰',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(193,'23412030226','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','陈豪',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(194,'23412030227','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','谢胡军',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(195,'23412030228','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','张思雨',28,'MAJOR','STUDENT','女',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(196,'23412030229','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','陈熙浩',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(197,'23412030230','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','邓鹏',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(198,'23412030231','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','何陆野',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(199,'23412030232','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','郑子恒',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(200,'23412030233','$2a$10$rXez88SpKkoiEUYpcYVoq.Z0m57Pk8M847c8AbOL8QbAiuIvzR1ky','唐振喆',28,'MAJOR','STUDENT','男',NULL,NULL,'2023','2302',NULL,1,0,'2026-10-31 18:41:01','2026-10-31 18:41:00'),(201,'21412080406','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','符锦源',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(202,'22412030214','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','蒋锦春',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(203,'22412030407','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','朱永臻',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(204,'22412080628','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','陈巧',29,'MAJOR','STUDENT','女',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(205,'23412030301','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','陈鹏',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(206,'23412030302','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','刘海洋',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(207,'23412030304','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','陈坤',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(208,'23412030305','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','黄进',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(209,'23412030306','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','廖家兴',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(210,'23412030307','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','刘慧乐',29,'MAJOR','STUDENT','女',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(211,'23412030308','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','奉冬青',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(212,'23412030310','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','卢淑贞',29,'MAJOR','STUDENT','女',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(213,'23412030311','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','胡裕滨',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(214,'23412030312','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','陈远吉',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(215,'23412030314','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','陈俊鹏',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(216,'23412030315','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','张顺',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(217,'23412030316','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','李月湘',29,'MAJOR','STUDENT','女',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(218,'23412030317','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','邹劲',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(219,'23412030318','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','康帅',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(220,'23412030319','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','蒋俊',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(221,'23412030320','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','董亚奇',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(222,'23412030321','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','伍希勇',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(223,'23412030322','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','黄潇阳',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(224,'23412030323','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','钟经辉',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(225,'23412030324','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','黄焜',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(226,'23412030325','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','邓创威',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(227,'23412030326','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','黄康',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(228,'23412030327','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','凌尚',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(229,'23412030328','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','杨子骏',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(230,'23412030329','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','潘远桂',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(231,'23412030330','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','龚青云',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(232,'23412030331','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','李钰',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(233,'23412030332','$2a$10$sHd2Fg6nieaBw5mCBH4Oe.1ipHkyneIyyEmnA946c.eJLjaDGSgne','周文浩',29,'MAJOR','STUDENT','男',NULL,NULL,'2023','2303',NULL,1,0,'2026-10-31 18:43:15','2026-10-31 18:43:15'),(234,'22412030419','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','邹子峰',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(235,'22412030431','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','杨玉瑶',30,'MAJOR','STUDENT','女',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(236,'22412170306','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','邹景明',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(237,'23412030401','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','施茜茜',30,'MAJOR','STUDENT','女',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(238,'23412030402','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','蒋默',30,'MAJOR','STUDENT','女',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(239,'23412030403','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','吴泽聪',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(240,'23412030404','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','伍志强',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(241,'23412030405','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','潘瑞',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(242,'23412030406','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','龙旺',30,'MAJOR','STUDENT','女',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(243,'23412030407','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','曾思维',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(244,'23412030408','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','王宇轩',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(245,'23412030409','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','戴峥嵘',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(246,'23412030410','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','王康',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(247,'23412030411','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','谢健浩',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(248,'23412030412','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','郭灿',30,'MAJOR','STUDENT','女',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(249,'23412030413','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','郭璇',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(250,'23412030414','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','刘庄',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(251,'23412030415','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','徐诗怡',30,'MAJOR','STUDENT','女',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(252,'23412030416','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','张钦',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(253,'23412030417','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','周珂豪',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(254,'23412030418','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','李粤湘',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(255,'23412030420','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','尹搏林',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(256,'23412030421','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','李凯旋',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(257,'23412030422','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','熊棋',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(258,'23412030423','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','雷耀凯',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(259,'23412030424','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','游运铠',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(260,'23412030425','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','周强',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(261,'23412030426','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','罗滨',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(262,'23412030427','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','邹思然',30,'MAJOR','STUDENT','女',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(263,'23412030428','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','杨家祥',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(264,'23412030429','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','黄库库',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(265,'23412030430','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','袁靖凯',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(266,'23412030431','$2a$10$32a1A6SqVMmIWQB35A1./O.PxsVyLqyqfaVsJoOxHaXzj3/ULQfKm','晏辉',30,'MAJOR','STUDENT','男',NULL,NULL,'2023','2304',NULL,1,0,'2026-10-31 18:44:21','2026-10-31 18:44:20'),(267,'22412080514','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','王义钧',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(268,'22412080710','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','刘佳旺',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(269,'23412020214','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','刘娜',31,'MAJOR','STUDENT','女',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(270,'23412020225','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','余家美',31,'MAJOR','STUDENT','女',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(271,'23412020231','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','罗静',31,'MAJOR','STUDENT','女',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(272,'23412050110','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','周石昌',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(273,'23412080102','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','李子豪',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(274,'23412080104','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','廖昌浩',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(275,'23412080116','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','曾柳',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(276,'23412080120','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','徐露欣',31,'MAJOR','STUDENT','女',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(277,'23412080123','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','符大军',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(278,'23412080124','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','李世霖',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(279,'23412080126','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','赵志纯',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(280,'23412080127','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','李勇辉',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(281,'23412080128','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','刘思婷',31,'MAJOR','STUDENT','女',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(282,'23412080209','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','王宇翔',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(283,'23412080215','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','徐采妮',31,'MAJOR','STUDENT','女',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(284,'23412080217','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','易诺',31,'MAJOR','STUDENT','女',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(285,'23412080303','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','吴永亮',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(286,'23412080306','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','陈静茹',31,'MAJOR','STUDENT','女',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(287,'23412080313','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','李明惠',31,'MAJOR','STUDENT','女',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(288,'23412080329','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','陈哲',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(289,'23412080330','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','张晓丽',31,'MAJOR','STUDENT','女',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(290,'23412080403','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','白子涛',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(291,'23412080409','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','李嘉威',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(292,'23412080410','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','欧阳伟',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(293,'23412080419','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','张淇',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(294,'23412110314','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','吕颖芝',31,'MAJOR','STUDENT','女',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(295,'23412110622','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','金豪',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(296,'23412110632','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','朱靖宇',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(297,'23412130103','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','沙艳',31,'MAJOR','STUDENT','女',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(298,'23412130126','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','高俊华',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(299,'23412130127','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','刘涛',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(300,'23412130129','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','雷丰梅',31,'MAJOR','STUDENT','女',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(301,'23412130130','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','周博',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(302,'23412160128','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','李威',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(303,'23412160130','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','莫夏林',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(304,'23412160141','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','徐豪炳',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(305,'23412160223','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','熊文博',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(306,'23412220134','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','李沪',31,'MAJOR','STUDENT','男',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(307,'23412220136','$2a$10$R/7UzkRHvdZ2W84q55SZB.W9c6Cpgdb2UJiQs.KK0Gnp.SU1xA3cS','黄苗苗',31,'MAJOR','STUDENT','女',NULL,NULL,'2023','2305',NULL,1,0,'2026-10-31 18:46:55','2026-10-31 18:46:55'),(308,'23412130601','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','陈峰',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(309,'23412130602','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','桂群发',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(310,'23412130603','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','陈笑玉',32,'MAJOR','STUDENT','女',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(311,'23412130604','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','袁嘉俊',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(312,'23412130605','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','颜俊杰',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(313,'23412130606','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','杨俊雄',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(314,'23412130607','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','贺圣祺',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(315,'23412130608','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','彭泽',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(316,'23412130609','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','罗维',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(317,'23412130610','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','雷健国',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(318,'23412130611','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','张长龙',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(319,'23412130612','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','彭伟',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(320,'23412130613','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','沈子涵',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(321,'23412130614','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','谭正豪',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(322,'23412130615','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','杨康',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(323,'23412130616','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','孙锦超',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(324,'23412130617','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','彭畅',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(325,'23412130618','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','王东',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(326,'23412130619','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','刘阳杰',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(327,'23412130620','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','谭卫军',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(328,'23412130621','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','王锐康',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(329,'23412130622','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','王杰',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(330,'23412130623','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','刘华',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(331,'23412130624','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','刘丽',32,'MAJOR','STUDENT','女',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(332,'23412130625','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','李伟全',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(333,'23412130626','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','文志飞',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(334,'23412130627','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','王芯武',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(335,'23412130628','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','李云帆',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(336,'23412130629','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','黎兴',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(337,'23412130630','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','刘宝程',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(338,'23412130631','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','丁伟达',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(339,'23412130632','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','谭中琦',32,'MAJOR','STUDENT','女',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(340,'23412130633','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','曹桢',32,'MAJOR','STUDENT','女',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(341,'23412130634','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','刘思思',32,'MAJOR','STUDENT','女',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(342,'23412130635','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','黄诗媛',32,'MAJOR','STUDENT','女',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(343,'23412130636','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','李冰冰',32,'MAJOR','STUDENT','女',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(344,'23412130637','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','李金豪',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(345,'23412130638','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','葛睿琦',32,'MAJOR','STUDENT','女',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(346,'23412130639','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','申靓',32,'MAJOR','STUDENT','女',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(347,'23412130640','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','李锦美',32,'MAJOR','STUDENT','女',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(348,'23412130642','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','唐朝伟',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(349,'23412130643','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','何勇',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(350,'23412130644','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','肖晨烨',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(351,'23412130645','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','曾庆豪',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(352,'23412130646','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','徐赛杰',32,'MAJOR','STUDENT','女',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(353,'23412130647','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','秦钰娇',32,'MAJOR','STUDENT','女',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17'),(354,'23412130648','$2a$10$h.E81nyGgc1ZgVEg3dobdeBS7tOawVXugUy24V8il90r8OuAN7st6','李荣盛',32,'MAJOR','STUDENT','男',NULL,NULL,'2023','2306',NULL,1,0,'2026-10-31 18:48:18','2026-10-31 18:48:17');
/*!40000 ALTER TABLE `sys_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `teacher_qualification`
--

DROP TABLE IF EXISTS `teacher_qualification`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `teacher_qualification` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '申报ID',
  `teacher_id` bigint NOT NULL COMMENT '申报教师ID',
  `teacher_name` varchar(50) NOT NULL COMMENT '教师姓名',
  `teacher_no` varchar(50) NOT NULL COMMENT '工号',
  `dept_id` bigint DEFAULT NULL COMMENT '所属系ID',
  `major_ids` varchar(500) NOT NULL COMMENT '申报专业ID列表，逗号分隔',
  `major_names` varchar(500) NOT NULL COMMENT '申报专业名称列表',
  `academic_year` varchar(20) NOT NULL COMMENT '申报学年',
  `research_direction` varchar(500) NOT NULL COMMENT '研究方向',
  `guidance_history` text COMMENT '近三年指导毕设情况',
  `research_achievements` text COMMENT '近三年科研成果',
  `attachment_path` varchar(500) DEFAULT NULL COMMENT '附件路径',
  `status` tinyint DEFAULT '0' COMMENT '状态: 0-待审核, 1-通过, 2-不通过, 3-已撤销',
  `reject_reason` varchar(500) DEFAULT NULL COMMENT '不通过原因',
  `reject_attachment_path` varchar(500) DEFAULT NULL COMMENT '驳回示例文件路径',
  `reviewer_id` bigint DEFAULT NULL COMMENT '审核人ID',
  `review_time` datetime DEFAULT NULL COMMENT '审核时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_teacher` (`teacher_id`),
  KEY `idx_year` (`academic_year`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB AUTO_INCREMENT=23 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='导师资格申报表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `teacher_qualification`
--

LOCK TABLES `teacher_qualification` WRITE;
/*!40000 ALTER TABLE `teacher_qualification` DISABLE KEYS */;
/*!40000 ALTER TABLE `teacher_qualification` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `teacher_qualification_backup_20260815`
--

DROP TABLE IF EXISTS `teacher_qualification_backup_20260815`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `teacher_qualification_backup_20260815` (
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
  `status` tinyint DEFAULT '0' COMMENT '状态: 0-待审核, 1-通过, 2-不通过',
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
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='导师资格申报表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `teacher_qualification_backup_20260815`
--

LOCK TABLES `teacher_qualification_backup_20260815` WRITE;
/*!40000 ALTER TABLE `teacher_qualification_backup_20260815` DISABLE KEYS */;
/*!40000 ALTER TABLE `teacher_qualification_backup_20260815` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `teacher_qualification_major_review`
--

DROP TABLE IF EXISTS `teacher_qualification_major_review`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `teacher_qualification_major_review` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `qualification_id` bigint NOT NULL,
  `teacher_id` bigint NOT NULL,
  `major_id` bigint NOT NULL,
  `major_name` varchar(100) NOT NULL,
  `department_id` bigint NOT NULL,
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0待审核 1通过 2不通过',
  `reject_reason` varchar(500) DEFAULT NULL,
  `reject_attachment_path` varchar(500) DEFAULT NULL,
  `reviewer_id` bigint DEFAULT NULL,
  `review_time` datetime DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_qualification_major` (`qualification_id`,`major_id`),
  KEY `idx_qualification_dept` (`qualification_id`,`department_id`),
  KEY `idx_teacher_major_status` (`teacher_id`,`major_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=34 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='资质按专业审核记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `teacher_qualification_major_review`
--

LOCK TABLES `teacher_qualification_major_review` WRITE;
/*!40000 ALTER TABLE `teacher_qualification_major_review` DISABLE KEYS */;
/*!40000 ALTER TABLE `teacher_qualification_major_review` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `teacher_qualification_major_review_before_scope_fix_20260829`
--

DROP TABLE IF EXISTS `teacher_qualification_major_review_before_scope_fix_20260829`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `teacher_qualification_major_review_before_scope_fix_20260829` (
  `id` bigint NOT NULL DEFAULT '0',
  `qualification_id` bigint NOT NULL,
  `teacher_id` bigint NOT NULL,
  `major_id` bigint NOT NULL,
  `major_name` varchar(100) NOT NULL,
  `department_id` bigint NOT NULL,
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0待审核 1通过 2不通过',
  `reject_reason` varchar(500) DEFAULT NULL,
  `reject_attachment_path` varchar(500) DEFAULT NULL,
  `reviewer_id` bigint DEFAULT NULL,
  `review_time` datetime DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `teacher_qualification_major_review_before_scope_fix_20260829`
--

LOCK TABLES `teacher_qualification_major_review_before_scope_fix_20260829` WRITE;
/*!40000 ALTER TABLE `teacher_qualification_major_review_before_scope_fix_20260829` DISABLE KEYS */;
/*!40000 ALTER TABLE `teacher_qualification_major_review_before_scope_fix_20260829` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `time_node`
--

DROP TABLE IF EXISTS `time_node`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `time_node` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '节点ID',
  `node_code` varchar(50) NOT NULL COMMENT '节点编码',
  `node_name` varchar(100) NOT NULL COMMENT '节点名称',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `target_grade` varchar(50) DEFAULT NULL COMMENT '适用年级,null表示全院',
  `status` tinyint DEFAULT '1' COMMENT '状态: 0-关闭, 1-开启',
  `description` varchar(500) DEFAULT NULL COMMENT '说明',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`node_code`),
  KEY `idx_grade_node_code` (`target_grade`,`node_code`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='时间节点表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `time_node`
--

LOCK TABLES `time_node` WRITE;
/*!40000 ALTER TABLE `time_node` DISABLE KEYS */;
/*!40000 ALTER TABLE `time_node` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-10-31 18:57:05

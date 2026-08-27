-- MySQL dump 10.13  Distrib 8.0.41, for Win64 (x86_64)
--
-- Host: localhost    Database: graduation_system_backup
-- ------------------------------------------------------
-- Server version	8.0.41

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `graduation_system_backup`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `graduation_system_backup` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `graduation_system_backup`;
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
INSERT INTO `double_innovation_application` VALUES (1,12,'赵小明','2021001','2021','2101','fdsafsadd','fdasfsafsf','/qualification/download/e11df98a345e43afa4a8f0d48ed748eb.docx',1,1,'2026-07-21 20:49:32','2026-07-21 20:48:52','2026-07-26 21:31:18',NULL);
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
) ENGINE=InnoDB AUTO_INCREMENT=23 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='导师分配表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `mentor_assignment`
--

LOCK TABLES `mentor_assignment` WRITE;
/*!40000 ALTER TABLE `mentor_assignment` DISABLE KEYS */;
INSERT INTO `mentor_assignment` VALUES (2,13,'钱小红','2021002','2021',1,'基于深度学习的图像识别系统',6,'刘教授','PHASE1','MANUAL',2,1,'2026-07-14 20:52:27','2026-07-24 15:33:43'),(3,14,'孙小蓝','2021003','2021',13,'基于Transformer的自然语言处理应用',9,'李老师','PHASE1','MANUAL',2,1,'2026-07-14 20:52:27','2026-07-24 15:33:43'),(4,15,'李小绿','2021004','2021',11,'基于Vue3的企业级后台管理系统',8,'王老师','PHASE1','MANUAL',2,1,'2026-07-14 20:52:27','2026-07-24 15:33:43'),(5,16,'周小橙','2021005','2021',11,'基于Vue3的企业级后台管理系统',8,'王老师','PHASE1','MANUAL',2,1,'2026-07-14 20:52:27','2026-07-24 15:33:43'),(6,17,'吴小紫','2021006','2021',13,'基于Transformer的自然语言处理应用',9,'李老师','PHASE1','MANUAL',2,1,'2026-07-14 20:52:27','2026-07-24 15:33:43'),(8,19,'孙小银','2021008','2021',7,'智能家居物联网监控系统',6,'刘教授','PHASE1','MANUAL',2,1,'2026-07-14 20:52:27','2026-07-24 15:33:43'),(9,20,'马小跃','2022001','2022',2,'校园智能导览系统设计',6,'刘教授','PHASE1','MANUAL',2,1,'2026-07-14 20:52:27','2026-07-24 15:33:43'),(10,21,'林小溪','2022002','2022',12,'软件测试自动化框架设计与实现',8,'王老师','PHASE1','MANUAL',2,1,'2026-07-14 20:52:27','2026-07-24 15:33:43'),(16,18,'郑小粉','2021007','2021',8,'物联网传感器网络优化研究',10,'张老师','PHASE2','CONFIRM',2,1,'2026-07-17 16:22:08','2026-07-17 16:22:08'),(22,12,'赵小明','2021001','2021',11,'基于Vue3的企业级后台管理系统',8,'王老师','PHASE4','MANUAL',2,1,'2026-07-23 21:14:06','2026-07-23 21:14:06');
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
) ENGINE=InnoDB AUTO_INCREMENT=129 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作日志表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `operation_log`
--

LOCK TABLES `operation_log` WRITE;
/*!40000 ALTER TABLE `operation_log` DISABLE KEYS */;
INSERT INTO `operation_log` VALUES (1,12,'赵小明','志愿选择','提交1个志愿选择','STUDENT_SELECTION',12,NULL,'2026-07-15 18:27:45'),(2,6,'教师','确认录取','确认录取学生: 赵小明','STUDENT_SELECTION',12,NULL,'2026-07-15 18:28:29'),(3,12,'赵小明','志愿选择','提交4个志愿选择','STUDENT_SELECTION',12,NULL,'2026-07-15 20:07:19'),(4,6,'教师','确认录取','确认录取学生: 赵小明','STUDENT_SELECTION',13,NULL,'2026-07-15 20:19:22'),(5,6,'教师','确认录取','确认录取学生: 赵小明','STUDENT_SELECTION',14,NULL,'2026-07-15 20:19:23'),(6,6,'教师','确认录取','确认录取学生: 赵小明','STUDENT_SELECTION',15,NULL,'2026-07-15 20:19:23'),(7,6,'教师','拒绝录取','拒绝学生: 赵小明','STUDENT_SELECTION',16,NULL,'2026-07-15 20:19:25'),(8,13,'钱小红','志愿选择','提交2个志愿选择','STUDENT_SELECTION',13,NULL,'2026-07-15 21:34:29'),(9,8,'王老师','数据导出','课题申报汇总表 - 本人数据','EXPORT',0,NULL,'2026-07-16 16:04:01'),(10,8,'王老师','数据导出','导师分配汇总表 - 本人数据','EXPORT',0,NULL,'2026-07-16 16:04:22'),(11,2,'张主任','数据导出','校企协同课题统计表 - 本系数据','EXPORT',0,NULL,'2026-07-16 16:07:18'),(12,1,'系统管理员','数据导出','各系选题进度统计表 - 全院','EXPORT',0,NULL,'2026-07-16 20:10:05'),(13,12,'赵小明','志愿选择','提交1个志愿选择(阶段:PHASE1)','STUDENT_SELECTION',12,NULL,'2026-07-17 14:56:31'),(14,18,'郑小粉','志愿选择','提交1个志愿选择(阶段:PHASE2)','STUDENT_SELECTION',18,NULL,'2026-07-17 14:57:02'),(15,1,'系统管理员','数据导出','各系选题进度统计表 - 全院','EXPORT',0,NULL,'2026-07-17 15:56:13'),(16,1,'系统管理员','数据导出','校企协同课题统计表 - 全院数据','EXPORT',0,NULL,'2026-07-17 15:57:51'),(17,6,'刘教授','数据导出','选题结果汇总表 - 本人数据','EXPORT',0,NULL,'2026-07-17 16:10:46'),(18,10,'教师','确认录取','确认录取学生: 赵小明','STUDENT_SELECTION',19,NULL,'2026-07-17 16:17:07'),(19,10,'教师','确认录取','确认录取学生: 郑小粉','STUDENT_SELECTION',20,NULL,'2026-07-17 16:22:09'),(20,1,'系统管理员','数据导出','各系选题进度统计表 - 全院','EXPORT',0,NULL,'2026-07-18 20:22:49'),(21,1,'系统管理员','数据导出','各系选题进度统计表 - 全院','EXPORT',0,NULL,'2026-07-18 20:22:50'),(22,1,'系统管理员','数据导出','各系选题进度统计表 - 全院','EXPORT',0,NULL,'2026-07-18 20:45:21'),(23,1,'系统管理员','数据导出','各系选题进度统计表 - 全院','EXPORT',0,NULL,'2026-07-18 21:44:45'),(24,1,'系统管理员','数据导出','教师指导情况统计表 - 全院数据','EXPORT',0,NULL,'2026-07-18 21:45:19'),(25,1,'系统管理员','数据导出','教师指导情况统计表 - 全院数据','EXPORT',0,NULL,'2026-07-18 22:00:20'),(26,1,'系统管理员','数据导出','导师分配汇总表 - 全院数据','EXPORT',0,NULL,'2026-07-18 22:00:47'),(27,1,'系统管理员','数据导出','课题申报汇总表 - 全院数据','EXPORT',0,NULL,'2026-07-18 22:01:06'),(28,1,'系统管理员','教师资格审核','教师资格通过: ','TEACHER_QUALIFICATION',6,NULL,'2026-07-20 20:08:41'),(29,6,'刘教授','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',7,NULL,'2026-07-21 19:25:23'),(30,6,'刘教授','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',8,NULL,'2026-07-21 19:25:58'),(31,6,'刘教授','课题提交','提交新课题: dfafadsfadsf','PROJECT_TOPIC',15,NULL,'2026-07-21 19:27:10'),(32,6,'刘教授','课题提交','提交新课题: dfafadsfadsffffff','PROJECT_TOPIC',16,NULL,'2026-07-21 19:27:30'),(33,2,'张主任','教师资格审核','教师资格通过: ','TEACHER_QUALIFICATION',7,NULL,'2026-07-21 19:28:06'),(34,2,'张主任','教师资格审核','教师资格拒绝: 做的什么垃圾\n','TEACHER_QUALIFICATION',8,NULL,'2026-07-21 19:28:15'),(35,2,'张主任','课题审核','课题审核通过: ','PROJECT_TOPIC',15,NULL,'2026-07-21 19:28:23'),(36,2,'张主任','课题审核','课题审核拒绝: 房贷首付','PROJECT_TOPIC',16,NULL,'2026-07-21 19:28:26'),(37,6,'刘教授','数据导出','课题申报汇总表 - 本人数据','EXPORT',0,NULL,'2026-07-21 19:32:29'),(38,6,'刘教授','数据导出','课题申报汇总表 - 本人数据','EXPORT',0,NULL,'2026-07-21 19:32:47'),(39,6,'刘教授','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',9,NULL,'2026-07-21 19:39:43'),(40,1,'系统管理员','教师资格审核','教师资格通过: ','TEACHER_QUALIFICATION',9,NULL,'2026-07-21 19:46:57'),(41,12,'赵小明','志愿选择','提交4个志愿选择(阶段:PHASE1)','STUDENT_SELECTION',12,NULL,'2026-07-21 20:25:14'),(42,6,'教师','拒绝录取','拒绝学生: 赵小明','STUDENT_SELECTION',21,NULL,'2026-07-21 20:26:30'),(43,6,'教师','确认录取','确认录取学生: 赵小明','STUDENT_SELECTION',22,NULL,'2026-07-21 20:26:31'),(44,1,'系统管理员','数据导出','各系选题进度统计表 - 全院','EXPORT',0,NULL,'2026-07-21 20:28:33'),(45,6,'教师','拒绝录取','拒绝学生: 赵小明','STUDENT_SELECTION',23,NULL,'2026-07-21 20:44:33'),(46,6,'教师','拒绝录取','拒绝学生: 赵小明','STUDENT_SELECTION',24,NULL,'2026-07-21 20:44:33'),(47,8,'王老师','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',10,NULL,'2026-07-21 21:02:40'),(48,7,'陈副教授','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',11,NULL,'2026-07-21 21:48:58'),(49,1,'系统管理员','教师资格审核','教师资格通过: ','TEACHER_QUALIFICATION',11,NULL,'2026-07-21 22:10:38'),(50,1,'系统管理员','教师资格审核','教师资格通过: ','TEACHER_QUALIFICATION',10,NULL,'2026-07-21 22:10:40'),(51,7,'陈副教授','课题提交','提交新课题: fsdfasdf','PROJECT_TOPIC',17,NULL,'2026-07-21 22:21:23'),(52,7,'陈副教授','课题提交','提交新课题: fsdfasdf','PROJECT_TOPIC',18,NULL,'2026-07-21 22:28:16'),(53,1,'系统管理员','课题审核','课题审核通过: ','PROJECT_TOPIC',18,NULL,'2026-07-21 22:28:46'),(54,1,'系统管理员','课题审核','课题审核通过: ','PROJECT_TOPIC',17,NULL,'2026-07-21 22:28:47'),(55,7,'陈副教授','课题提交','提交新课题: fdasfdsf','PROJECT_TOPIC',19,NULL,'2026-07-21 22:35:44'),(56,7,'陈副教授','课题提交','提交新课题: 幅度萨芬大师傅','PROJECT_TOPIC',20,NULL,'2026-07-22 15:11:18'),(57,7,'陈副教授','课题删除','删除课题: 幅度萨芬大师傅','PROJECT_TOPIC',20,NULL,'2026-07-22 15:11:47'),(58,12,'赵小明','手动分配','手动分配导师: 学生->教师: 陈副教授','MENTOR_ASSIGNMENT',18,NULL,'2026-07-22 16:31:26'),(59,12,'赵小明','手动分配','手动分配导师: 学生->教师: 李老师','MENTOR_ASSIGNMENT',19,NULL,'2026-07-22 16:32:19'),(60,12,'赵小明','手动分配','手动分配导师: 学生->教师: 陈副教授','MENTOR_ASSIGNMENT',20,NULL,'2026-07-22 16:39:18'),(61,12,'赵小明','手动分配','手动分配导师: 学生->教师: 陈副教授','MENTOR_ASSIGNMENT',1,NULL,'2026-07-23 15:20:16'),(62,1,'系统管理员','数据导出','校企协同课题统计表 - 全院数据','EXPORT',0,NULL,'2026-07-23 17:17:50'),(63,12,'赵小明','志愿选择','提交2个志愿选择(阶段:PHASE1)','STUDENT_SELECTION',12,NULL,'2026-07-23 21:12:52'),(64,10,'教师','确认录取','确认录取学生: 赵小明','STUDENT_SELECTION',25,NULL,'2026-07-23 21:13:35'),(65,8,'教师','确认录取','确认录取学生: 赵小明','STUDENT_SELECTION',26,NULL,'2026-07-23 21:14:06'),(66,13,'钱小红','志愿选择','提交2个志愿选择(阶段:PHASE1)','STUDENT_SELECTION',13,NULL,'2026-07-23 21:59:13'),(67,8,'教师','拒绝录取','拒绝学生: 钱小红','STUDENT_SELECTION',17,NULL,'2026-07-23 22:02:13'),(68,8,'教师','拒绝录取','拒绝学生: 钱小红','STUDENT_SELECTION',27,NULL,'2026-07-23 22:02:14'),(69,8,'教师','拒绝录取','拒绝学生: 钱小红','STUDENT_SELECTION',18,NULL,'2026-07-23 22:02:14'),(70,9,'教师','拒绝录取','拒绝学生: 钱小红','STUDENT_SELECTION',28,NULL,'2026-07-23 22:04:18'),(71,23,'maoyufan','志愿选择','提交1个志愿选择(阶段:PHASE1)','STUDENT_SELECTION',23,NULL,'2026-07-23 22:28:55'),(72,11,'杨老师','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',12,NULL,'2026-07-24 14:45:58'),(73,11,'杨老师','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',13,NULL,'2026-07-24 14:55:48'),(74,11,'杨老师','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',14,NULL,'2026-07-24 14:59:22'),(75,10,'张老师','课题提交','提交新课题: aaaaaaaaaa','PROJECT_TOPIC',21,NULL,'2026-07-24 15:04:53'),(76,10,'张老师','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',15,NULL,'2026-07-24 15:06:12'),(77,1,'系统管理员','数据导出','课题申报汇总表 - 全院数据','EXPORT',0,NULL,'2026-07-24 15:18:14'),(78,1,'系统管理员','数据导出','各系选题进度统计表 - 全院','EXPORT',0,NULL,'2026-07-24 15:18:39'),(79,24,'myf','志愿选择','提交3个志愿选择(阶段:PHASE3)','STUDENT_SELECTION',24,NULL,'2026-07-24 17:21:57'),(80,6,'刘教授','数据导出','课题申报汇总表 - 本人数据','EXPORT',0,NULL,'2026-07-24 17:35:45'),(81,1,'系统管理员','数据导出','各系选题进度统计表 - 全院','EXPORT',0,NULL,'2026-07-24 20:01:33'),(82,1,'系统管理员','数据导出','各系选题进度统计表 - 全院','EXPORT',0,NULL,'2026-07-26 17:48:54'),(83,25,'ces','志愿选择','提交2个志愿选择(阶段:PHASE2)','STUDENT_SELECTION',25,NULL,'2026-07-26 17:50:29'),(84,1,'系统管理员','课题审核','课题审核通过: ','PROJECT_TOPIC',21,NULL,'2026-07-26 21:27:47'),(85,6,'刘教授','课题提交','提交新课题: 反对反对','PROJECT_TOPIC',22,NULL,'2026-08-15 21:59:45'),(86,6,'刘教授','课题撤销','撤销课题申报: 反对反对','PROJECT_TOPIC',22,NULL,'2026-08-15 22:01:10'),(87,6,'刘教授','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',16,NULL,'2026-08-15 22:09:35'),(88,1,'系统管理员','管理员调整分配','原分配: 王老师 / 基于Vue3的企业级后台管理系统；新分配: 王老师 / 基于Vue3的企业级后台管理系统；调整原因: 测试调整','MENTOR_ASSIGNMENT',22,NULL,'2026-08-16 16:05:04'),(89,10,'张老师','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',17,NULL,'2026-08-20 20:17:48'),(90,10,'张老师','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',18,NULL,'2026-08-20 20:22:15'),(91,10,'张老师','教师资格撤销','撤销教师资格申报','TEACHER_QUALIFICATION',15,NULL,'2026-08-20 20:48:03'),(92,10,'张老师','新增/提交','执行Qualification（uploadAttachment）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 17:59:42'),(93,10,'张老师','新增/提交','执行Qualification（uploadAttachment）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 20:03:04'),(94,10,'张老师','新增/提交','执行Qualification（uploadAttachment）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 20:03:07'),(95,10,'张老师','新增/提交','执行Qualification（uploadAttachment）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 20:03:12'),(96,10,'张老师','新增/提交','执行Qualification（uploadAttachment）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 20:03:14'),(97,10,'张老师','新增/提交','执行Qualification（uploadAttachment）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 20:03:22'),(98,10,'张老师','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',19,NULL,'2026-08-21 20:03:45'),(99,10,'张老师','新增/提交','执行Qualification（submit）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 20:03:45'),(100,10,'张老师','教师资格撤销','撤销教师资格申报','TEACHER_QUALIFICATION',18,NULL,'2026-08-21 20:03:53'),(101,10,'张老师','新增/提交','执行Qualification（withdraw）','QUALIFICATION',18,'0:0:0:0:0:0:0:1','2026-08-21 20:03:54'),(102,1,'系统管理员','教师资格审核','教师资格审核通过: ','TEACHER_QUALIFICATION',19,NULL,'2026-08-21 20:04:13'),(103,1,'系统管理员','新增/提交','审核Qualification（review）','QUALIFICATION',1,'0:0:0:0:0:0:0:1','2026-08-21 20:04:13'),(104,10,'张老师','新增/提交','执行Qualification（uploadAttachment）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 20:04:31'),(105,10,'张老师','新增/提交','执行Qualification（uploadAttachment）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 20:04:34'),(106,10,'张老师','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',20,NULL,'2026-08-21 20:06:44'),(107,10,'张老师','新增/提交','执行Qualification（submit）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 20:06:44'),(108,10,'张老师','教师资格撤销','撤销教师资格申报','TEACHER_QUALIFICATION',20,NULL,'2026-08-21 20:08:34'),(109,10,'张老师','新增/提交','执行Qualification（withdraw）','QUALIFICATION',20,'0:0:0:0:0:0:0:1','2026-08-21 20:08:34'),(110,10,'张老师','新增/提交','执行Qualification（uploadAttachment）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 20:29:42'),(111,10,'张老师','新增/提交','执行Qualification（uploadAttachment）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 20:30:08'),(112,10,'张老师','教师资格提交','提交教师资格审核申请','TEACHER_QUALIFICATION',21,NULL,'2026-08-21 20:30:09'),(113,10,'张老师','新增/提交','执行Qualification（submit）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 20:30:09'),(114,1,'系统管理员','修改','执行TIME_NODE（update）','TIME_NODE',2,'0:0:0:0:0:0:0:1','2026-08-21 20:38:18'),(115,1,'系统管理员','修改','执行TIME_NODE（update）','TIME_NODE',2,'0:0:0:0:0:0:0:1','2026-08-21 20:38:24'),(116,1,'系统管理员','修改','执行TIME_NODE（update）','TIME_NODE',2,'0:0:0:0:0:0:0:1','2026-08-21 20:38:27'),(117,10,'张老师','新增/提交','执行Qualification（uploadAttachment）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 21:18:03'),(118,10,'张老师','新增/提交','执行Qualification（uploadAttachment）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 21:18:08'),(119,10,'张老师','新增/提交','执行Qualification（uploadAttachment）','QUALIFICATION',NULL,'0:0:0:0:0:0:0:1','2026-08-21 21:18:54'),(120,10,'张老师','课题提交','提交新课题: 关于多模态语言大模型的研究','PROJECT_TOPIC',23,NULL,'2026-08-21 21:18:55'),(121,10,'张老师','新增/提交','执行Topic（submit）','TOPIC',NULL,'0:0:0:0:0:0:0:1','2026-08-21 21:18:55'),(122,1,'系统管理员','课题审核','课题审核通过: ','PROJECT_TOPIC',23,NULL,'2026-08-21 21:19:19'),(123,1,'系统管理员','新增/提交','审核Topic（review）','TOPIC',1,'0:0:0:0:0:0:0:1','2026-08-21 21:19:19'),(124,10,'教师','拒绝录取','拒绝学生: ces','STUDENT_SELECTION',33,NULL,'2026-08-21 21:24:42'),(125,10,'张老师','修改','执行Selection（reject）','SELECTION',33,'0:0:0:0:0:0:0:1','2026-08-21 21:24:42'),(126,1,'系统管理员','修改','执行TIME_NODE（update）','TIME_NODE',14,'0:0:0:0:0:0:0:1','2026-08-22 22:17:07'),(127,1,'系统管理员','修改','执行TIME_NODE（update）','TIME_NODE',14,'0:0:0:0:0:0:0:1','2026-08-22 22:17:14'),(128,1,'系统管理员','修改','执行TIME_NODE（update）','TIME_NODE',14,'0:0:0:0:0:0:0:1','2026-08-22 22:17:15');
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
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='组织机构表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `organization`
--

LOCK TABLES `organization` WRITE;
/*!40000 ALTER TABLE `organization` DISABLE KEYS */;
INSERT INTO `organization` VALUES (1,'计算机与人工智能学院','COLLEGE',NULL,NULL,'COL001',0,1,'2026-07-14 20:52:27','2026-07-16 20:08:57'),(2,'计算机系','DEPT',NULL,1,'DEPT001',0,1,'2026-07-14 20:52:27','2026-07-14 20:52:27'),(3,'软件工程系','DEPT',NULL,1,'DEPT002',1,1,'2026-07-14 20:52:27','2026-07-14 20:52:27'),(4,'人工智能系','DEPT',NULL,1,'DEPT003',2,1,'2026-07-14 20:52:27','2026-07-14 20:52:27'),(5,'网络安全系','DEPT',NULL,1,'DEPT004',3,1,'2026-07-14 20:52:27','2026-07-14 20:52:27'),(6,'计算机科学与技术','MAJOR','2101',2,'MAJ001',0,1,'2026-07-14 20:52:27','2026-07-26 20:17:19'),(7,'物联网工程','MAJOR','2101',2,'MAJ002',1,1,'2026-07-14 20:52:27','2026-07-26 15:03:24'),(8,'软件工程','MAJOR','2101',3,'MAJ003',0,1,'2026-07-14 20:52:27','2026-07-26 15:03:24'),(9,'数字媒体技术','MAJOR','2101',3,'MAJ004',1,1,'2026-07-14 20:52:27','2026-07-26 15:03:24'),(10,'人工智能','MAJOR','2101',4,'MAJ005',0,1,'2026-07-14 20:52:27','2026-07-26 15:03:24'),(11,'数据科学与大数据技术','MAJOR','2101',4,'MAJ006',1,1,'2026-07-14 20:52:27','2026-07-26 15:03:24'),(12,'网络空间安全','MAJOR','2101',5,'MAJ007',0,1,'2026-07-14 20:52:27','2026-07-26 15:03:24'),(14,'智能科学与技术','MAJOR','2101',4,'MAJ008',0,1,'2026-07-26 14:44:42','2026-07-26 15:03:24'),(16,'智能科学与技术','MAJOR','2201',4,'MAJ009',0,1,'2026-07-26 19:47:46','2026-07-26 19:47:46');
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
  `primary_target_major_id` bigint NOT NULL COMMENT '主要面向专业ID',
  `primary_target_major_name` varchar(100) NOT NULL COMMENT '主要面向专业名称',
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
  KEY `idx_primary_target_major` (`primary_target_major_id`)
) ENGINE=InnoDB AUTO_INCREMENT=24 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课题申报表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `project_topic`
--

LOCK TABLES `project_topic` WRITE;
/*!40000 ALTER TABLE `project_topic` DISABLE KEYS */;
INSERT INTO `project_topic` VALUES (1,'TK-2025-001','基于深度学习的图像识别系统',6,'计算机科学与技术','6,7,8','计算机科学与技术,物联网工程,软件工程','APPLICATION',0,NULL,'针对自然场景下的目标检测与识别问题，研究基于改进YOLOv8的实时目标检测算法，构建数据集并进行模型训练与优化，最终实现高精度、高效率的目标检测系统。','采用PyTorch深度学习框架，基于YOLOv8算法进行改进，引入注意力机制提升小目标检测精度。使用COCO和自定义数据集进行训练，通过数据增强提升泛化能力。','1. 目标检测系统源码 2. 训练好的模型文件 3. 技术报告 4. 学术论文1篇',6,'刘教授',2,1,NULL,NULL,NULL,NULL,2,'2026-07-14 20:52:27','2026-08-15 21:29:51',NULL,NULL),(2,'TK-2025-002','校园智能导览系统设计',6,'计算机科学与技术','6,10','计算机科学与技术,人工智能','APPLICATION',1,'科大讯飞','设计并实现一套基于微信小程序的校园智能导览系统，集成地图导航、语音讲解、景点推荐等功能，利用AI技术为用户提供个性化的校园游览体验。','采用微信小程序框架，后端使用Spring Boot，集成百度地图API和语音合成API，利用推荐算法实现个性化景点推荐。','1. 小程序源代码 2. 后端服务 3. 用户手册 4. 部署文档',6,'刘教授',2,1,NULL,NULL,NULL,NULL,3,'2026-07-14 20:52:27','2026-08-15 21:29:51',NULL,NULL),(3,'TK-2025-003','基于知识图谱的智能问答系统',6,'计算机科学与技术','6,10','计算机科学与技术,人工智能','APPLICATION',0,NULL,'针对垂直领域的问答需求，构建领域知识图谱，研发基于知识图谱的智能问答系统。系统支持自然语言理解、知识推理和答案生成，为特定领域提供智能化的信息查询服务。','采用Neo4j图数据库存储知识图谱，使用BERT模型进行语义理解，结合规则引擎和深度学习方法进行答案生成。','1. 知识图谱构建工具 2. 问答系统原型 3. 技术文档',6,'刘教授',2,1,NULL,NULL,NULL,NULL,2,'2026-07-14 20:52:27','2026-08-15 21:29:51',NULL,NULL),(4,'TK-2025-004','分布式微服务架构电商系统设计',6,'计算机科学与技术','6,7,8','计算机科学与技术,物联网工程,软件工程','APPLICATION',1,'京东集团','设计并实现一个基于Spring Cloud微服务架构的电商平台，涵盖商品管理、订单处理、支付结算、用户中心等核心模块，研究微服务拆分策略和服务治理方案。','采用Spring Cloud Alibaba微服务架构，使用Nacos作为注册中心和配置中心，Sentinel实现流量控制，Seata处理分布式事务。','1. 电商平台完整源码 2. 微服务架构设计文档 3. 部署运维手册',6,'刘教授',2,3,NULL,NULL,NULL,NULL,0,'2026-07-14 20:52:27','2026-08-15 21:29:51',NULL,NULL),(5,'TK-2025-005','基于机器学习的垃圾邮件过滤系统',6,'计算机科学与技术','6','计算机科学与技术','APPLICATION',0,NULL,'研究基于机器学习的垃圾邮件过滤方法，对比分析多种分类算法的效果，设计并实现一个高效的垃圾邮件过滤系统，提高邮件分类准确率。','使用Python实现，对比SVM、朴素贝叶斯、LSTM等算法，采用TF-IDF和Word2Vec进行文本特征提取。','1. 过滤系统 2. 算法对比报告',6,'刘教授',2,1,NULL,NULL,NULL,NULL,1,'2026-07-14 20:52:27','2026-08-15 21:29:51',NULL,NULL),(6,'TK-2025-006','基于区块链的数字版权保护系统',6,'计算机科学与技术','6,8','计算机科学与技术,软件工程','THEORY',0,NULL,'研究区块链技术在水印保护和数字版权管理中的应用，设计一个基于区块链的数字版权存证和验证系统，解决数字内容的版权归属和侵权追踪问题。','采用Hyperledger Fabric联盟链，研究数字水印嵌入算法和版权存证智能合约设计。','1. 版权保护系统原型 2. 技术研究报告',6,'刘教授',2,1,NULL,NULL,NULL,NULL,1,'2026-07-14 20:52:27','2026-08-15 21:29:51',NULL,NULL),(7,'TK-2025-007','智能家居物联网监控系统',7,'物联网工程','6,7','计算机科学与技术,物联网工程','APPLICATION',1,'海尔集团','设计并实现一个基于物联网技术的智能家居监控系统，整合传感器数据采集、远程控制、异常报警等功能，构建完整的智能家居解决方案。','使用ESP32/STM32作为硬件采集端，MQTT协议传输数据，后端采用Spring Boot+Vue实现Web管理界面。','1. 硬件设计方案 2. 软件系统 3. 演示Demo',6,'刘教授',2,1,NULL,NULL,NULL,NULL,2,'2026-07-14 20:52:27','2026-08-15 21:29:51',NULL,NULL),(8,'TK-2025-008','物联网传感器网络优化研究',7,'物联网工程','7','物联网工程','THEORY',0,NULL,'研究物联网传感器网络的能耗优化和路由算法改进问题，提出一种新型的能量均衡路由协议，延长网络生命周期，提高数据传输效率。','采用NS-3网络仿真平台，研究能量均衡路由算法，对比传统LEACH、PEGASIS等协议的性能。','1. 仿真代码 2. 性能对比分析报告',10,'张老师',2,1,NULL,NULL,NULL,NULL,3,'2026-07-14 20:52:27','2026-08-15 21:29:51',NULL,NULL),(9,'TK-2025-009','大数据分析与可视化平台设计',6,'计算机科学与技术','6,8','计算机科学与技术,软件工程','APPLICATION',0,NULL,'设计并实现一个大数据分析与可视化平台，支持多源数据接入、数据清洗、统计分析、可视化展示等功能，为数据驱动决策提供支持。','后端采用Spark+Flink进行数据处理，前端使用ECharts/D3.js进行可视化，数据库采用MySQL+HBase。','1. 分析平台 2. 可视化组件库 3. 使用文档',7,'陈副教授',2,1,NULL,NULL,NULL,NULL,2,'2026-07-14 20:52:27','2026-08-15 21:29:51',NULL,NULL),(10,'TK-2025-010','关系型数据库查询优化研究',6,'计算机科学与技术','6','计算机科学与技术','THEORY',0,NULL,'深入研究关系型数据库查询优化技术，分析执行计划生成、索引选择、连接算法优化等关键问题，提出改进的查询优化策略。','基于MySQL源码分析，研究B+树索引优化、Join算法改进、并行查询等方向。','1. 优化器原型 2. 实验对比报告',7,'陈副教授',2,2,NULL,NULL,NULL,NULL,0,'2026-07-14 20:52:27','2026-08-15 21:29:51',NULL,NULL),(11,'TK-2025-011','基于Vue3的企业级后台管理系统',8,'软件工程','6,8,9','计算机科学与技术,软件工程,数字媒体技术','APPLICATION',1,'用友网络','设计并实现一个基于Vue3+Element Plus的企业级后台管理系统，包含权限管理、数据看板、工作流引擎等核心模块，研究前后端分离架构的最佳实践。','前端采用Vue3+TypeScript+Pinia+Vue Router，后端采用Spring Security+JWT实现权限控制。','1. 后台管理系统 2. 组件库 3. 开发规范文档',8,'王老师',3,1,NULL,NULL,NULL,NULL,3,'2026-07-14 20:52:27','2026-08-15 21:29:51',NULL,NULL),(12,'TK-2025-012','软件测试自动化框架设计与实现',8,'软件工程','8','软件工程','APPLICATION',0,NULL,'研究软件测试自动化技术，设计并实现一个轻量级自动化测试框架，支持单元测试、接口测试和UI测试，提高软件测试效率和质量。','基于JUnit5和TestNG构建测试框架，集成Selenium进行UI自动化测试，使用Mockito进行模拟对象测试。','1. 测试框架 2. 示例项目 3. 使用指南',8,'王老师',3,1,NULL,NULL,NULL,NULL,3,'2026-07-14 20:52:27','2026-08-15 21:29:51',NULL,NULL),(13,'TK-2025-013','基于Transformer的自然语言处理应用',10,'人工智能','6,10','计算机科学与技术,人工智能','APPLICATION',0,NULL,'研究Transformer架构在自然语言处理领域的应用，针对中文文本分类、情感分析等任务进行模型微调和应用开发，探索大语言模型的落地应用。','基于HuggingFace Transformers库，使用RoBERTa-wwm-ext模型进行中文NLP任务微调。','1. NLP应用系统 2. 模型权重 3. 技术报告',9,'李老师',4,1,NULL,NULL,NULL,NULL,3,'2026-07-14 20:52:27','2026-08-15 21:29:51',NULL,NULL),(14,'TK-2025-014','人脸识别门禁系统设计与实现',10,'人工智能','6,10','计算机科学与技术,人工智能','APPLICATION',1,'海康威视','设计并实现一个基于深度学习的人脸识别门禁系统，研究人脸检测、特征提取、相似度匹配等关键技术，构建完整的门禁管理解决方案。','使用OpenCV进行人脸检测，ArcFace模型进行特征提取，构建嵌入式部署方案。','1. 门禁系统 2. 嵌入式部署方案 3. 技术报告',9,'李老师',4,1,NULL,NULL,NULL,NULL,1,'2026-07-14 20:52:27','2026-08-15 21:29:51',NULL,NULL),(15,'TOPIC-B80E2844','dfafadsfadsf',6,'计算机科学与技术','6,12,10,8','计算机科学与技术,网络空间安全,人工智能,软件工程','APPLICATION',1,'fdafdsf','# 人间烟火，最抚人心\n世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。\n\n清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。\n\n等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。','fadsfdsafasfd','asdfasdfadsdfasdfadsf',6,'刘教授',NULL,1,NULL,NULL,2,'2026-07-21 19:28:23',1,'2026-07-21 19:27:09','2026-08-15 21:29:51',NULL,NULL),(16,'TOPIC-2255F612','dfafadsfadsffffff',6,'计算机科学与技术','6,12,10,8','计算机科学与技术,网络空间安全,人工智能,软件工程','APPLICATION',1,'fdafdsf','# 人间烟火，最抚人心\n世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。\n\n清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。\n\n等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。','fadsfdsafasfd','asdfasdfadsdfasdfadsf',6,'刘教授',NULL,2,'房贷首付',NULL,2,'2026-07-21 19:28:26',0,'2026-07-21 19:27:29','2026-08-15 21:29:51',NULL,NULL),(17,'TOPIC-45F2C417','fsdfasdf',8,'软件工程','8,10,12','软件工程,人工智能,网络空间安全','APPLICATION',0,'','# 人间烟火，最抚人心\n世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。\n\n清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。\n\n等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。','fdsafds','fdsafdsafdsf',7,'陈副教授',NULL,1,NULL,NULL,1,'2026-07-21 22:28:47',0,'2026-07-21 22:21:23','2026-08-15 21:29:51',NULL,NULL),(18,'TOPIC-C71B07BD','fsdfasdf',8,'软件工程','8,10,12','软件工程,人工智能,网络空间安全','APPLICATION',1,'ces','# 人间烟火，最抚人心\n世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。\n\n清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。\n\n等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。','fdsafds','fdsafdsafdsf',7,'陈副教授',NULL,1,NULL,NULL,1,'2026-07-21 22:28:46',0,'2026-07-21 22:28:16','2026-08-15 21:29:51',NULL,NULL),(21,'TOPIC-086D9EC8','aaaaaaaaaa',7,'物联网工程','7,10,8','物联网工程,人工智能,软件工程','APPLICATION',1,'fdfasdfdf','# 人间烟火，最抚人心\n世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。\n\n清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。\n\n等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。','fdasfasfsadfff','ffffffffffffffffffff',10,'张老师',NULL,1,NULL,NULL,1,'2026-07-26 21:27:47',0,'2026-07-24 15:04:52','2026-08-15 21:29:51',NULL,NULL),(22,'TOPIC-C3B06C7C','反对反对',8,'软件工程','8,7','软件工程,物联网工程','APPLICATION',0,'','放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水放大撒水水水水水水水水水水水水水水水水','发大水发大水发','发达发达省份',6,'刘教授',NULL,3,NULL,NULL,NULL,NULL,0,'2026-08-15 21:59:44','2026-08-15 21:59:44',NULL,NULL),(23,'TOPIC-6DF2BA7B','关于多模态语言大模型的研究',10,'人工智能','6,10,7','计算机科学与技术,人工智能,物联网工程','THEORY',1,'株洲原子有限科技公司','为深入贯彻数字中国、文化数字化战略，落实航天强国建设部署，传承弘扬新时代北斗精神，依托北斗工程全周期发展史料与核心亲历者口述历史资源，建设北斗数字博物馆。项目以数字化手段留存北斗工程发展记忆，以沉浸式交互传承航天精神内核，打造集历史留存、科普教育、文化传播、国际交流于一体的国家级航天数字文化阵地。\n1.2建设必要性\n1．史料抢救的迫切需求：系统性采集、留存北斗工程核心亲历者口述历史，填补工程决策、技术攻坚等维度的一手史料空白，构建活态的北斗工程记忆库。\n2．精神传承的创新载体：突破传统展馆的时空限制，以数字人、三维交互等创新形式，让新时代北斗精神可感、可知、可触、可及，覆盖更广泛的受众群体。\n3．科普教育的核心阵地：面向大中小学生与社会公众，提供专业化、沉浸式的航天科普内容，服务全民科学素养提升，助力航天后备人才培养。\n4．国际传播的重要窗口：面向全球展示北斗系统建设成果与国际合作成效，传播中国航天方案，助力北斗全球服务价值落地。\n1.3建设目标\n总体目标\n建成以「北斗发展三维演进模型」为内容内核，以「七个一工作体系」为展陈框架，以「三重数字人」为交互特色的高水平数字博物馆，实现史料存','fastapi、python','成功实现',10,'张老师',NULL,1,NULL,NULL,1,'2026-08-21 21:19:19',0,'2026-08-21 21:18:55','2026-08-21 21:18:55','[{\"originalName\":\"北斗数字馆建设方案（7.1）(1).docx\",\"path\":\"/qualification/download/d05b38df88584c2e862272dd12d81ab1.docx\"}]','[{\"originalName\":\"北斗数字馆建设方案（7.1）(1).docx\",\"path\":\"/qualification/download/783c3fa9588445b8834630872d8e1437.docx\"}]');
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
INSERT INTO `project_topic_backup_20260815` VALUES (1,'TK-2025-001','基于深度学习的图像识别系统',6,'计算机科学与技术','6,7,8','计算机科学与技术,物联网工程,软件工程','APPLICATION',0,NULL,'针对自然场景下的目标检测与识别问题，研究基于改进YOLOv8的实时目标检测算法，构建数据集并进行模型训练与优化，最终实现高精度、高效率的目标检测系统。','采用PyTorch深度学习框架，基于YOLOv8算法进行改进，引入注意力机制提升小目标检测精度。使用COCO和自定义数据集进行训练，通过数据增强提升泛化能力。','1. 目标检测系统源码 2. 训练好的模型文件 3. 技术报告 4. 学术论文1篇','B',6,'刘教授',2,1,NULL,NULL,NULL,2,'2026-07-14 20:52:27','2026-07-24 17:13:48'),(2,'TK-2025-002','校园智能导览系统设计',6,'计算机科学与技术','6,10','计算机科学与技术,人工智能','APPLICATION',1,'科大讯飞','设计并实现一套基于微信小程序的校园智能导览系统，集成地图导航、语音讲解、景点推荐等功能，利用AI技术为用户提供个性化的校园游览体验。','采用微信小程序框架，后端使用Spring Boot，集成百度地图API和语音合成API，利用推荐算法实现个性化景点推荐。','1. 小程序源代码 2. 后端服务 3. 用户手册 4. 部署文档','C',6,'刘教授',2,1,NULL,NULL,NULL,3,'2026-07-14 20:52:27','2026-07-24 17:35:13'),(3,'TK-2025-003','基于知识图谱的智能问答系统',6,'计算机科学与技术','6,10','计算机科学与技术,人工智能','APPLICATION',0,NULL,'针对垂直领域的问答需求，构建领域知识图谱，研发基于知识图谱的智能问答系统。系统支持自然语言理解、知识推理和答案生成，为特定领域提供智能化的信息查询服务。','采用Neo4j图数据库存储知识图谱，使用BERT模型进行语义理解，结合规则引擎和深度学习方法进行答案生成。','1. 知识图谱构建工具 2. 问答系统原型 3. 技术文档','B',6,'刘教授',2,1,NULL,NULL,NULL,2,'2026-07-14 20:52:27','2026-07-24 17:35:13'),(4,'TK-2025-004','分布式微服务架构电商系统设计',6,'计算机科学与技术','6,7,8','计算机科学与技术,物联网工程,软件工程','APPLICATION',1,'京东集团','设计并实现一个基于Spring Cloud微服务架构的电商平台，涵盖商品管理、订单处理、支付结算、用户中心等核心模块，研究微服务拆分策略和服务治理方案。','采用Spring Cloud Alibaba微服务架构，使用Nacos作为注册中心和配置中心，Sentinel实现流量控制，Seata处理分布式事务。','1. 电商平台完整源码 2. 微服务架构设计文档 3. 部署运维手册','B',6,'刘教授',2,3,NULL,NULL,NULL,0,'2026-07-14 20:52:27','2026-07-14 20:52:27'),(5,'TK-2025-005','基于机器学习的垃圾邮件过滤系统',6,'计算机科学与技术','6','计算机科学与技术','APPLICATION',0,NULL,'研究基于机器学习的垃圾邮件过滤方法，对比分析多种分类算法的效果，设计并实现一个高效的垃圾邮件过滤系统，提高邮件分类准确率。','使用Python实现，对比SVM、朴素贝叶斯、LSTM等算法，采用TF-IDF和Word2Vec进行文本特征提取。','1. 过滤系统 2. 算法对比报告','C',6,'刘教授',2,1,NULL,NULL,NULL,1,'2026-07-14 20:52:27','2026-07-24 17:13:48'),(6,'TK-2025-006','基于区块链的数字版权保护系统',6,'计算机科学与技术','6,8','计算机科学与技术,软件工程','THEORY',0,NULL,'研究区块链技术在水印保护和数字版权管理中的应用，设计一个基于区块链的数字版权存证和验证系统，解决数字内容的版权归属和侵权追踪问题。','采用Hyperledger Fabric联盟链，研究数字水印嵌入算法和版权存证智能合约设计。','1. 版权保护系统原型 2. 技术研究报告','A',6,'刘教授',2,1,NULL,NULL,NULL,1,'2026-07-14 20:52:27','2026-07-24 17:13:48'),(7,'TK-2025-007','智能家居物联网监控系统',7,'物联网工程','6,7','计算机科学与技术,物联网工程','APPLICATION',1,'海尔集团','设计并实现一个基于物联网技术的智能家居监控系统，整合传感器数据采集、远程控制、异常报警等功能，构建完整的智能家居解决方案。','使用ESP32/STM32作为硬件采集端，MQTT协议传输数据，后端采用Spring Boot+Vue实现Web管理界面。','1. 硬件设计方案 2. 软件系统 3. 演示Demo','B',6,'刘教授',2,1,NULL,NULL,NULL,2,'2026-07-14 20:52:27','2026-07-24 17:35:13'),(8,'TK-2025-008','物联网传感器网络优化研究',7,'物联网工程','7','物联网工程','THEORY',0,NULL,'研究物联网传感器网络的能耗优化和路由算法改进问题，提出一种新型的能量均衡路由协议，延长网络生命周期，提高数据传输效率。','采用NS-3网络仿真平台，研究能量均衡路由算法，对比传统LEACH、PEGASIS等协议的性能。','1. 仿真代码 2. 性能对比分析报告','A',10,'张老师',2,1,NULL,NULL,NULL,3,'2026-07-14 20:52:27','2026-07-24 17:13:48'),(9,'TK-2025-009','大数据分析与可视化平台设计',6,'计算机科学与技术','6,8','计算机科学与技术,软件工程','APPLICATION',0,NULL,'设计并实现一个大数据分析与可视化平台，支持多源数据接入、数据清洗、统计分析、可视化展示等功能，为数据驱动决策提供支持。','后端采用Spark+Flink进行数据处理，前端使用ECharts/D3.js进行可视化，数据库采用MySQL+HBase。','1. 分析平台 2. 可视化组件库 3. 使用文档','B',7,'陈副教授',2,1,NULL,NULL,NULL,2,'2026-07-14 20:52:27','2026-07-24 17:13:48'),(10,'TK-2025-010','关系型数据库查询优化研究',6,'计算机科学与技术','6','计算机科学与技术','THEORY',0,NULL,'深入研究关系型数据库查询优化技术，分析执行计划生成、索引选择、连接算法优化等关键问题，提出改进的查询优化策略。','基于MySQL源码分析，研究B+树索引优化、Join算法改进、并行查询等方向。','1. 优化器原型 2. 实验对比报告','A',7,'陈副教授',2,2,NULL,NULL,NULL,0,'2026-07-14 20:52:27','2026-07-14 20:52:27'),(11,'TK-2025-011','基于Vue3的企业级后台管理系统',8,'软件工程','6,8,9','计算机科学与技术,软件工程,数字媒体技术','APPLICATION',1,'用友网络','设计并实现一个基于Vue3+Element Plus的企业级后台管理系统，包含权限管理、数据看板、工作流引擎等核心模块，研究前后端分离架构的最佳实践。','前端采用Vue3+TypeScript+Pinia+Vue Router，后端采用Spring Security+JWT实现权限控制。','1. 后台管理系统 2. 组件库 3. 开发规范文档','B',8,'王老师',3,1,NULL,NULL,NULL,3,'2026-07-14 20:52:27','2026-07-24 17:13:48'),(12,'TK-2025-012','软件测试自动化框架设计与实现',8,'软件工程','8','软件工程','APPLICATION',0,NULL,'研究软件测试自动化技术，设计并实现一个轻量级自动化测试框架，支持单元测试、接口测试和UI测试，提高软件测试效率和质量。','基于JUnit5和TestNG构建测试框架，集成Selenium进行UI自动化测试，使用Mockito进行模拟对象测试。','1. 测试框架 2. 示例项目 3. 使用指南','C',8,'王老师',3,1,NULL,NULL,NULL,3,'2026-07-14 20:52:27','2026-07-24 17:13:48'),(13,'TK-2025-013','基于Transformer的自然语言处理应用',10,'人工智能','6,10','计算机科学与技术,人工智能','APPLICATION',0,NULL,'研究Transformer架构在自然语言处理领域的应用，针对中文文本分类、情感分析等任务进行模型微调和应用开发，探索大语言模型的落地应用。','基于HuggingFace Transformers库，使用RoBERTa-wwm-ext模型进行中文NLP任务微调。','1. NLP应用系统 2. 模型权重 3. 技术报告','B',9,'李老师',4,1,NULL,NULL,NULL,3,'2026-07-14 20:52:27','2026-07-24 17:13:48'),(14,'TK-2025-014','人脸识别门禁系统设计与实现',10,'人工智能','6,10','计算机科学与技术,人工智能','APPLICATION',1,'海康威视','设计并实现一个基于深度学习的人脸识别门禁系统，研究人脸检测、特征提取、相似度匹配等关键技术，构建完整的门禁管理解决方案。','使用OpenCV进行人脸检测，ArcFace模型进行特征提取，构建嵌入式部署方案。','1. 门禁系统 2. 嵌入式部署方案 3. 技术报告','B',9,'李老师',4,1,NULL,NULL,NULL,1,'2026-07-14 20:52:27','2026-07-24 17:13:48'),(15,'TOPIC-B80E2844','dfafadsfadsf',6,'计算机科学与技术','12,10,8',NULL,'APPLICATION',1,'fdafdsf','# 人间烟火，最抚人心\n世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。\n\n清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。\n\n等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。','fadsfdsafasfd','asdfasdfadsdfasdfadsf','A',6,'刘教授',NULL,1,NULL,2,'2026-07-21 19:28:23',1,'2026-07-21 19:27:09','2026-07-24 17:13:48'),(16,'TOPIC-2255F612','dfafadsfadsffffff',6,'计算机科学与技术','12,10,8',NULL,'APPLICATION',1,'fdafdsf','# 人间烟火，最抚人心\n世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。\n\n清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。\n\n等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。','fadsfdsafasfd','asdfasdfadsdfasdfadsf','A',6,'刘教授',NULL,2,'房贷首付',2,'2026-07-21 19:28:26',0,'2026-07-21 19:27:29','2026-07-21 19:27:29'),(17,'TOPIC-45F2C417','fsdfasdf',8,'软件工程','10,12',NULL,'APPLICATION',0,'','# 人间烟火，最抚人心\n世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。\n\n清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。\n\n等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。','fdsafds','fdsafdsafdsf','B',7,'陈副教授',NULL,1,NULL,1,'2026-07-21 22:28:47',0,'2026-07-21 22:21:23','2026-07-21 22:21:23'),(18,'TOPIC-C71B07BD','fsdfasdf',8,'软件工程','10,12',NULL,'APPLICATION',1,'ces','# 人间烟火，最抚人心\n世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。\n\n清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。\n\n等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。','fdsafds','fdsafdsafdsf','B',7,'陈副教授',NULL,1,NULL,1,'2026-07-21 22:28:46',0,'2026-07-21 22:28:16','2026-07-21 22:28:16'),(21,'TOPIC-086D9EC8','aaaaaaaaaa',7,'物联网工程','10,8',NULL,'APPLICATION',1,'fdfasdfdf','# 人间烟火，最抚人心\n世间最美的风景，从来不是遥不可及的山海盛景，而是寻常日子里随处可见的人间烟火。烟火气藏在晨起柔和的晨光里，藏在傍晚微凉的晚风里，藏在三餐四季细碎平淡的日常之中，温热又绵长，悄悄治愈着每一个负重前行、认真生活的人。\n\n清晨的老街永远鲜活热闹，街边早餐铺的蒸笼不断腾起白茫茫的雾气，醇厚香甜的豆浆盛在粗瓷碗中，冒着淡淡的热气。摊主此起彼伏的吆喝、路人轻声交谈的话语、自行车叮铃铃的车铃交织在一起，拼凑出独属于市井的温柔序曲。阳光穿过行道树交错的枝叶，在青石板路上投下晃动的碎影，慢慢唤醒整座沉睡的小城。\n\n等到黄昏落幕，下班归家的行人提着新鲜蔬果穿梭小巷，家家户户的窗户陆续亮起暖黄灯光，厨房里传来翻炒食材的滋滋声响。饭后老人坐在楼下闲谈，孩童追逐嬉闹，晚风裹挟着饭菜的香气缓缓吹过。我们总向往远方壮丽风光，却常常忽略身边这份朴素温暖。不必追逐盛大浪漫，一餐热饭、一盏灯火、身边相伴的人，便是生活给予最好的馈赠，平淡烟火，足以慰藉所有疲惫。','fdasfasfsadfff','ffffffffffffffffffff','B',10,'张老师',NULL,1,NULL,1,'2026-07-26 21:27:47',0,'2026-07-24 15:04:52','2026-07-24 15:04:52');
/*!40000 ALTER TABLE `project_topic_backup_20260815` ENABLE KEYS */;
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
  KEY `idx_volunteer` (`student_id`,`volunteer_order`)
) ENGINE=InnoDB AUTO_INCREMENT=36 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学生选题记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `student_selection`
--

LOCK TABLES `student_selection` WRITE;
/*!40000 ALTER TABLE `student_selection` DISABLE KEYS */;
INSERT INTO `student_selection` VALUES (3,13,'钱小红','2021002','2021',6,'计算机科学与技术',1,'基于深度学习的图像识别系统',6,'刘教授',1,'PHASE1',1,'2026-07-14 20:52:27','2026-07-16 19:59:19'),(4,14,'孙小蓝','2021003','2021',10,'人工智能',13,'基于Transformer的自然语言处理应用',9,'李老师',1,'PHASE1',1,'2026-07-14 20:52:27','2026-08-15 21:30:16'),(5,15,'李小绿','2021004','2021',8,'软件工程',11,'基于Vue3的企业级后台管理系统',8,'王老师',1,'PHASE1',1,'2026-07-14 20:52:27','2026-07-16 19:59:19'),(7,17,'吴小紫','2021006','2021',10,'人工智能',13,'基于Transformer的自然语言处理应用',9,'李老师',1,'PHASE1',1,'2026-07-14 20:52:27','2026-07-16 19:59:19'),(8,18,'郑小粉','2021007','2021',10,'人工智能',14,'人脸识别门禁系统设计与实现',9,'李老师',1,'PHASE1',2,'2026-07-14 20:52:27','2026-08-15 15:10:21'),(9,19,'孙小银','2021008','2021',7,'物联网工程',7,'智能家居物联网监控系统',6,'刘教授',1,'PHASE1',1,'2026-07-14 20:52:27','2026-07-16 19:59:19'),(10,20,'马小跃','2022001','2022',6,'计算机科学与技术',2,'校园智能导览系统设计',6,'刘教授',1,'PHASE1',1,'2026-07-14 20:52:27','2026-07-16 19:59:19'),(11,21,'林小溪','2022002','2022',8,'软件工程',12,'软件测试自动化框架设计与实现',8,'王老师',1,'PHASE1',1,'2026-07-14 20:52:27','2026-07-16 19:59:19'),(15,12,'赵小明','2021001','2021',6,'计算机科学与技术',5,'基于机器学习的垃圾邮件过滤系统',6,'刘教授',3,'PHASE1',2,'2026-07-15 20:07:19','2026-08-15 15:10:21'),(16,12,'赵小明','2021001','2021',6,'计算机科学与技术',6,'基于区块链的数字版权保护系统',6,'刘教授',4,'PHASE1',2,'2026-07-15 20:07:19','2026-08-15 15:10:21'),(17,13,'钱小红','2021002','2021',8,'软件工程',11,'基于Vue3的企业级后台管理系统',8,'王老师',1,'PHASE1',2,'2026-07-15 21:34:28','2026-07-16 21:44:45'),(18,13,'钱小红','2021002','2021',8,'软件工程',12,'软件测试自动化框架设计与实现',8,'王老师',2,'PHASE1',2,'2026-07-15 21:34:28','2026-07-16 21:44:45'),(19,12,'赵小明','2021001','2021',7,'物联网工程',8,'物联网传感器网络优化研究',10,'张老师',1,'PHASE1',2,'2026-07-17 14:56:31','2026-08-15 15:10:21'),(20,18,'郑小粉','2021007','2021',7,'物联网工程',8,'物联网传感器网络优化研究',10,'张老师',1,'PHASE2',1,'2026-07-17 14:57:01','2026-07-17 14:57:01'),(21,12,'赵小明','2021001','2021',6,'计算机科学与技术',15,'dfafadsfadsf',6,'刘教授',1,'PHASE1',2,'2026-07-21 20:25:14','2026-07-21 20:25:14'),(22,12,'赵小明','2021001','2021',6,'计算机科学与技术',1,'基于深度学习的图像识别系统',6,'刘教授',2,'PHASE1',2,'2026-07-21 20:25:14','2026-08-15 15:10:21'),(23,12,'赵小明','2021001','2021',6,'计算机科学与技术',2,'校园智能导览系统设计',6,'刘教授',3,'PHASE1',2,'2026-07-21 20:25:14','2026-07-21 20:25:14'),(24,12,'赵小明','2021001','2021',6,'计算机科学与技术',3,'基于知识图谱的智能问答系统',6,'刘教授',4,'PHASE1',2,'2026-07-21 20:25:14','2026-07-21 20:25:14'),(25,12,'赵小明','2021001','2021',7,'物联网工程',8,'物联网传感器网络优化研究',10,'张老师',1,'PHASE1',2,'2026-07-23 21:12:51','2026-08-15 15:10:21'),(26,12,'赵小明','2021001','2021',8,'软件工程',12,'软件测试自动化框架设计与实现',8,'王老师',2,'PHASE1',3,'2026-07-23 21:12:51','2026-07-23 21:14:06'),(27,13,'钱小红','2021002','2021',8,'软件工程',11,'基于Vue3的企业级后台管理系统',8,'王老师',1,'PHASE1',2,'2026-07-23 21:59:12','2026-07-23 21:59:12'),(28,13,'钱小红','2021002','2021',10,'人工智能',13,'基于Transformer的自然语言处理应用',9,'李老师',2,'PHASE1',2,'2026-07-23 21:59:12','2026-07-23 21:59:12'),(29,23,'maoyufan','测试学生','2021',6,'计算机科学与技术',9,'大数据分析与可视化平台设计',7,'陈副教授',1,'PHASE1',0,'2026-07-23 22:28:55','2026-07-23 22:28:55'),(32,24,'myf','2021010','2021',7,'物联网工程',7,'智能家居物联网监控系统',6,'刘教授',3,'PHASE3',0,'2026-07-24 17:21:56','2026-07-24 17:21:56'),(33,25,'ces','ces','2022',7,'物联网工程',8,'物联网传感器网络优化研究',10,'张老师',1,'PHASE2',2,'2026-07-26 17:50:28','2026-07-26 17:50:28'),(34,25,'ces','ces','2022',6,'计算机科学与技术',9,'大数据分析与可视化平台设计',7,'陈副教授',2,'PHASE2',0,'2026-07-26 17:50:28','2026-07-26 17:50:28'),(35,12,'赵小明','2021001','2021',8,'软件工程',11,'基于Vue3的企业级后台管理系统',8,'王老师',1,'PHASE4',1,'2026-08-16 16:05:04','2026-08-16 16:05:04');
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
INSERT INTO `sys_role` VALUES (1,'STUDENT','学生','毕业设计学生，可进行选题操作',1,'2026-07-14 20:52:27','2026-07-14 20:52:27'),(2,'TEACHER','教师','具有导师资格的教师，可申报课题和指导学生',1,'2026-07-14 20:52:27','2026-07-14 20:52:27'),(3,'DEPT_ADMIN','系管理员','管理本系毕业设计相关工作',1,'2026-07-14 20:52:27','2026-07-14 20:52:27'),(4,'COLLEGE_ADMIN','学院管理员','管理学院全部毕业设计相关工作',1,'2026-07-14 20:52:27','2026-07-14 20:52:27');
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
) ENGINE=InnoDB AUTO_INCREMENT=26 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user`
--

LOCK TABLES `sys_user` WRITE;
/*!40000 ALTER TABLE `sys_user` DISABLE KEYS */;
INSERT INTO `sys_user` VALUES (1,'admin','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','系统管理员',1,NULL,'COLLEGE_ADMIN,TEACHER','男','13800138000','admin@tjut.edu.cn',NULL,NULL,NULL,1,0,'2026-07-14 20:52:27','2026-07-15 15:28:37'),(2,'dept_admin_cs','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','张主任',2,NULL,'DEPT_ADMIN,TEACHER','男','13800138001','dept_cs@tjut.edu.cn',NULL,NULL,NULL,1,0,'2026-07-14 20:52:27','2026-07-15 15:28:37'),(3,'dept_admin_se','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','李主任',3,NULL,'DEPT_ADMIN,TEACHER','女','13800138002','dept_se@tjut.edu.cn',NULL,NULL,NULL,1,0,'2026-07-14 20:52:27','2026-07-15 15:28:37'),(4,'dept_admin_ai','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','王主任',4,NULL,'DEPT_ADMIN,TEACHER','男','13800138003','dept_ai@tjut.edu.cn',NULL,NULL,NULL,1,0,'2026-07-14 20:52:27','2026-07-15 15:28:37'),(5,'dept_admin_ns','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','赵主任',5,NULL,'DEPT_ADMIN,TEACHER','女','13800138004','dept_ns@tjut.edu.cn',NULL,NULL,NULL,1,0,'2026-07-14 20:52:27','2026-07-15 15:28:37'),(6,'t001','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','刘教授',6,NULL,'TEACHER','男','13900139001','liu@tjut.edu.cn',NULL,NULL,NULL,1,0,'2026-07-14 20:52:27','2026-07-15 15:28:37'),(7,'t002','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','陈副教授',6,NULL,'TEACHER','女','13900139002','chen@tjut.edu.cn',NULL,NULL,NULL,1,0,'2026-07-14 20:52:27','2026-07-15 15:28:37'),(8,'t003','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','王老师',8,NULL,'TEACHER','男','13900139003','wang@tjut.edu.cn',NULL,NULL,NULL,1,0,'2026-07-14 20:52:27','2026-07-15 15:28:37'),(9,'t004','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','李老师',10,NULL,'TEACHER','女','13900139004','li@tjut.edu.cn',NULL,NULL,NULL,1,0,'2026-07-14 20:52:27','2026-07-15 15:28:37'),(10,'t005','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','张老师',7,NULL,'TEACHER','男','13900139005','zhang@tjut.edu.cn',NULL,NULL,NULL,1,0,'2026-07-14 20:52:27','2026-07-15 15:28:37'),(11,'t006','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','杨老师',9,NULL,'TEACHER','女','13900139006','yang@tjut.edu.cn',NULL,NULL,NULL,1,0,'2026-07-14 20:52:27','2026-07-15 15:28:37'),(12,'2021001','$2a$10$F/yUvAD9HV.vPHkyOINUs.x13SK0Rw6mX3jcm10vy7ayMaincoFM.','赵小明',7,NULL,'STUDENT','男','13700137001','zs@stu.edu.cn','2021','2101',6,1,1,'2026-07-14 20:52:27','2026-07-26 21:30:50'),(13,'2021002','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','钱小红',6,NULL,'STUDENT','女','13700137002','qs@stu.edu.cn','2021','2101',6,1,1,'2026-07-14 20:52:27','2026-07-26 19:29:33'),(14,'2021003','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','孙小蓝',6,NULL,'STUDENT','男','13700137003','sun@stu.edu.cn','2021','2101',NULL,1,0,'2026-07-14 20:52:27','2026-07-26 19:29:33'),(15,'2021004','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','李小绿',8,NULL,'STUDENT','女','13700137004','liu@stu.edu.cn','2021','2101',8,1,0,'2026-07-14 20:52:27','2026-07-26 19:29:33'),(16,'2021005','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','周小橙',8,NULL,'STUDENT','男','13700137005','zhou@stu.edu.cn','2021','2101',8,1,0,'2026-07-14 20:52:27','2026-07-26 19:29:33'),(17,'2021006','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','吴小紫',10,NULL,'STUDENT','女','13700137006','wu@stu.edu.cn','2021','2101',NULL,1,0,'2026-07-14 20:52:27','2026-07-26 19:29:33'),(18,'2021007','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','郑小粉',10,NULL,'STUDENT','男','13700137007','zheng@stu.edu.cn','2021','2101',NULL,1,0,'2026-07-14 20:52:27','2026-07-26 19:29:33'),(19,'2021008','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','孙小银',7,NULL,'STUDENT','女','13700137008','suny@stu.edu.cn','2021','2101',NULL,1,1,'2026-07-14 20:52:27','2026-07-26 19:29:33'),(20,'2022001','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','马小跃',16,NULL,'STUDENT','男','13600136001','ma@stu.edu.cn','2022','2201',NULL,1,0,'2026-07-14 20:52:27','2026-07-26 19:48:59'),(21,'2022002','$2a$10$e7xurDVm9Qndi1xHPHQBTOH0xeKHA2SOBCuHeEiRig/tZJ/33U2Zi','林小溪',16,NULL,'STUDENT','女','13600136002','lin@stu.edu.cn','2022','2201',10,1,0,'2026-07-14 20:52:27','2026-07-26 19:48:59'),(23,'2021011','$2a$10$fSxEzJxwBxtvwzUT8O3O8ugRBEhZ.zYK9sr3otvXFafMVVf.cnBR2','maoyufan',8,NULL,'STUDENT','男','fdsfsadfsf','fdsfadsfdasf','2021','2102',NULL,1,1,'2026-07-23 16:28:05','2026-07-26 19:55:05'),(24,'2021010','$2a$10$H7rxHcQJLmx5fs3kXoP2xuL7HSSo847P2loHZMpqyzEd.kMjpspfm','myf',7,NULL,'STUDENT','男','1213123123123','dasfdsafdsfa','2021','2102',8,1,0,'2026-07-24 15:26:54','2026-07-26 19:29:33'),(25,'ces','$2a$10$FbfRMZDFS7dbFUS7m.2Qc.8Exxk21PjhuLFGcOfTsjpGSrBx4zcYi','ces',16,NULL,'STUDENT','男','3412342134','adfasfdsfasf','2022','2201',NULL,1,0,'2026-07-26 17:48:50','2026-07-26 21:09:22');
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
) ENGINE=InnoDB AUTO_INCREMENT=22 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='导师资格申报表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `teacher_qualification`
--

LOCK TABLES `teacher_qualification` WRITE;
/*!40000 ALTER TABLE `teacher_qualification` DISABLE KEYS */;
INSERT INTO `teacher_qualification` VALUES (1,6,'刘教授','T001',2,'6','计算机科学与技术','2025-2026','人工智能、机器学习、计算机视觉','近三年指导毕设12人，优秀率15%','发表SCI论文3篇，主持省部级项目2项',NULL,1,NULL,NULL,2,'2025-10-15 10:00:00','2026-07-14 20:52:27','2026-08-15 22:07:04'),(2,6,'刘教授','T001',2,'7','物联网工程','2025-2026','物联网、边缘计算','近三年指导毕设12人，优秀率15%','发表SCI论文3篇，主持省部级项目2项',NULL,1,NULL,NULL,2,'2025-10-15 10:30:00','2026-07-14 20:52:27','2026-08-15 22:07:04'),(3,7,'陈副教授','T002',2,'6','计算机科学与技术','2025-2026','数据库系统、数据挖掘','近三年指导毕设8人，良好率80%','发表核心期刊论文2篇',NULL,1,NULL,NULL,2,'2025-10-16 14:00:00','2026-07-14 20:52:27','2026-08-15 22:07:04'),(4,8,'王老师','T003',3,'8','软件工程','2025-2026','软件测试、系统架构','近三年指导毕设6人','发表教改论文1篇',NULL,1,NULL,NULL,3,'2025-10-17 09:00:00','2026-07-14 20:52:27','2026-08-15 22:07:04'),(5,9,'李老师','T004',4,'10','人工智能','2025-2026','深度学习、自然语言处理','近三年指导毕设10人，优秀率20%','发表EI论文4篇，专利3项',NULL,1,NULL,NULL,4,'2025-10-18 11:00:00','2026-07-14 20:52:27','2026-08-15 22:07:04'),(6,10,'张老师','T005',2,'7','物联网工程','2025-2026','传感器网络、RFID技术','','',NULL,1,NULL,NULL,1,'2026-07-20 20:08:41','2026-07-14 20:52:27','2026-08-15 22:07:04'),(7,6,'刘教授','t001',NULL,'8','软件工程','2026-2027','fdasfdasf','sadfadsfsafsdf','sdfafsdfsdafsdaffdsf','/qualification/download/573c47e8d9ac489c87a5543eb31fd096.docx',1,NULL,NULL,2,'2026-07-21 19:28:06','2026-07-21 19:25:23','2026-08-15 22:07:04'),(8,6,'刘教授','t001',NULL,'8','软件工程','2026-2027','fdasfadsfsadf','fdsaaaaaaaaa','fdasfadsfsafsadfsaf','',2,'做的什么垃圾\n',NULL,2,'2026-07-21 19:28:15','2026-07-21 19:25:57','2026-08-15 22:07:04'),(9,6,'刘教授','t001',NULL,'8','软件工程','2026-2027','sdafasfadsf','sdafasfsadfas','fadsfsadfadsf','',1,NULL,NULL,1,'2026-07-21 19:46:57','2026-07-21 19:39:43','2026-08-15 22:07:04'),(10,8,'王老师','t003',NULL,'8','软件工程','2026-2027','fdasfdsf','dsafasdfasdf','dasfasdfsdff','/qualification/download/6afaadedd7ef4c1293ebae7ea9b7a9db.docx',1,NULL,NULL,1,'2026-07-21 22:10:40','2026-07-21 21:02:39','2026-08-15 22:07:04'),(11,7,'陈副教授','t002',NULL,'8','软件工程','2026-2027','fasdfsa','fdsafdsfd','adsfadfff','/qualification/download/0008d4e5c28c4771a99f26cde2644607.docx',1,NULL,NULL,1,'2026-07-21 22:10:38','2026-07-21 21:48:57','2026-08-15 22:07:04'),(12,11,'杨老师','t006',NULL,'6','计算机科学与技术','2026-2027','fadsfsadf','sadfasfsdfasdf','sadfadsfadsfadsfads','/api/qualification/download/b29c929e9f1540008e4affd9829a1dad.docx',0,NULL,NULL,NULL,NULL,'2026-07-24 14:45:58','2026-08-15 22:07:04'),(13,11,'杨老师','t006',NULL,'8','软件工程','2026-2027','ghkhkjkjk','fadsfadsfasf','adfadsfasdfsa','/api/qualification/download/3d2ae8348d344e4f9d48560184a18e13.docx',0,NULL,NULL,NULL,NULL,'2026-07-24 14:55:47','2026-08-15 22:07:04'),(14,11,'杨老师','t006',NULL,'10','人工智能','2026-2027','fasdfsf','fdsafsadf','fadsfdasfasf','/api/qualification/download/a93723e749c14ee38adb3c874b71de08.docx',0,NULL,NULL,NULL,NULL,'2026-07-24 14:59:21','2026-08-15 22:07:04'),(15,10,'张老师','t005',NULL,'9','数字媒体技术','2026-2027','fsdafadsf','fdsafdsafdfdfdf','fdsafasdfa','/qualification/download/35fbf3c72379413998191e7b88d39e8a.docx',3,NULL,NULL,NULL,NULL,'2026-07-24 15:06:11','2026-08-15 22:07:04'),(16,6,'刘教授','t001',NULL,'6,8,10,12','计算机科学与技术,软件工程,人工智能,网络空间安全','2025-2026','放大撒发','范德萨发大水','发大水范德萨啊','',0,NULL,NULL,NULL,NULL,'2026-08-15 22:09:35','2026-08-15 22:09:35'),(17,10,'张老师','t005',NULL,'6,8','计算机科学与技术,软件工程','2025-2026','研究多模态模型','','','2020下学期大学物理B2卷试卷(A).pdf|/qualification/download/7084d5c9fca1454eb88844e9e9eaf1a0.pdf,2019大物B2考试参考答案及评分标准（中文试卷）.pdf|/qualification/download/2b2a9a49b02642ee86c1ed36dc35f73a.pdf',0,NULL,NULL,NULL,NULL,'2026-08-20 20:17:47','2026-08-20 20:17:47'),(18,10,'张老师','t005',NULL,'8,10,14','软件工程,人工智能,智能科学与技术','2025-2026','基于FastAPI快速开发应用','','','2020下学期大学物理B2卷试卷(A).pdf|/qualification/download/7a6df88059654988988fcfa21b1fac39.pdf,北斗数字馆建设方案（7.1）(1).docx|/qualification/download/7c69207850da4faeba431364b5a70638.docx',3,NULL,NULL,NULL,NULL,'2026-08-20 20:22:14','2026-08-20 20:22:14'),(19,10,'张老师','t005',NULL,'6,10','计算机科学与技术,人工智能','2025-2026','基于FastAPI快速搭建应用','','','[{\"originalName\":\"北斗数字馆建设方案（7.1）(1).docx\",\"path\":\"/qualification/download/2e1bd97cd1024973a384af33ca7d44e4.docx\"},{\"originalName\":\"北斗数字馆建设方案（7.1）(1).docx\",\"path\":\"/qualification/download/4d780947e3dd46139abaad2603b62a10.docx\"},{\"originalName\":\"北斗数字馆建设方案（7.1）(1).docx\",\"path\":\"/qualification/download/ac3d110aa4164da487e9d4557bb5362a.docx\"}]',1,NULL,NULL,1,'2026-08-21 20:04:13','2026-08-21 20:03:44','2026-08-21 20:03:44'),(20,10,'张老师','t005',NULL,'6,8','计算机科学与技术,软件工程','2025-2026','基于SpringBoot快速开发','','','[{\"originalName\":\"北斗数字馆建设方案（7.1）(1).docx\",\"path\":\"/qualification/download/c1d0656fa5e34dd98a5cc66fbfc4f16b.docx\"},{\"originalName\":\"北斗数字馆建设方案（7.1）(1).docx\",\"path\":\"/qualification/download/de688166a34846ce9addaf02065aa9de.docx\"}]',3,NULL,NULL,NULL,NULL,'2026-08-21 20:06:44','2026-08-21 20:06:44'),(21,10,'张老师','t005',NULL,'10','人工智能','2025-2026','低参数大模型训练','','','[{\"originalName\":\"湖南工业大学2022-2023学年《Python程序设计》期末考试试卷（B卷）及标准答案.pdf\",\"path\":\"/qualification/download/f4678001a4da4371b2d3fc0e7554701d.pdf\"}]',0,NULL,NULL,NULL,NULL,'2026-08-21 20:30:09','2026-08-21 20:30:09');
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
INSERT INTO `teacher_qualification_backup_20260815` VALUES (1,6,'刘教授','T001',2,6,'计算机科学与技术','2025-2026','人工智能、机器学习、计算机视觉','近三年指导毕设12人，优秀率15%','发表SCI论文3篇，主持省部级项目2项',NULL,1,NULL,2,'2025-10-15 10:00:00','2026-07-14 20:52:27','2026-07-14 20:52:27'),(2,6,'刘教授','T001',2,7,'物联网工程','2025-2026','物联网、边缘计算','近三年指导毕设12人，优秀率15%','发表SCI论文3篇，主持省部级项目2项',NULL,1,NULL,2,'2025-10-15 10:30:00','2026-07-14 20:52:27','2026-07-14 20:52:27'),(3,7,'陈副教授','T002',2,6,'计算机科学与技术','2025-2026','数据库系统、数据挖掘','近三年指导毕设8人，良好率80%','发表核心期刊论文2篇',NULL,1,NULL,2,'2025-10-16 14:00:00','2026-07-14 20:52:27','2026-07-14 20:52:27'),(4,8,'王老师','T003',3,8,'软件工程','2025-2026','软件测试、系统架构','近三年指导毕设6人','发表教改论文1篇',NULL,1,NULL,3,'2025-10-17 09:00:00','2026-07-14 20:52:27','2026-07-14 20:52:27'),(5,9,'李老师','T004',4,10,'人工智能','2025-2026','深度学习、自然语言处理','近三年指导毕设10人，优秀率20%','发表EI论文4篇，专利3项',NULL,1,NULL,4,'2025-10-18 11:00:00','2026-07-14 20:52:27','2026-07-14 20:52:27'),(6,10,'张老师','T005',2,7,'物联网工程','2025-2026','传感器网络、RFID技术','','',NULL,1,NULL,1,'2026-07-20 20:08:41','2026-07-14 20:52:27','2026-07-14 20:52:27'),(7,6,'刘教授','t001',NULL,8,'','2026-2027','fdasfdasf','sadfadsfsafsdf','sdfafsdfsdafsdaffdsf','/qualification/download/573c47e8d9ac489c87a5543eb31fd096.docx',1,NULL,2,'2026-07-21 19:28:06','2026-07-21 19:25:23','2026-07-23 15:09:39'),(8,6,'刘教授','t001',NULL,8,'','2026-2027','fdasfadsfsadf','fdsaaaaaaaaa','fdasfadsfsafsadfsaf','',2,'做的什么垃圾\n',2,'2026-07-21 19:28:15','2026-07-21 19:25:57','2026-07-21 19:25:57'),(9,6,'刘教授','t001',NULL,8,'软件工程','2026-2027','sdafasfadsf','sdafasfsadfas','fadsfsadfadsf','',1,NULL,1,'2026-07-21 19:46:57','2026-07-21 19:39:43','2026-07-21 19:39:43'),(10,8,'王老师','t003',NULL,8,'','2026-2027','fdasfdsf','dsafasdfasdf','dasfasdfsdff','/qualification/download/6afaadedd7ef4c1293ebae7ea9b7a9db.docx',1,NULL,1,'2026-07-21 22:10:40','2026-07-21 21:02:39','2026-07-23 15:09:39'),(11,7,'陈副教授','t002',NULL,8,'软件工程','2026-2027','fasdfsa','fdsafdsfd','adsfadfff','/qualification/download/0008d4e5c28c4771a99f26cde2644607.docx',1,NULL,1,'2026-07-21 22:10:38','2026-07-21 21:48:57','2026-07-23 15:09:39'),(12,11,'杨老师','t006',NULL,6,'计算机科学与技术','2026-2027','fadsfsadf','sadfasfsdfasdf','sadfadsfadsfadsfads','/api/qualification/download/b29c929e9f1540008e4affd9829a1dad.docx',0,NULL,NULL,NULL,'2026-07-24 14:45:58','2026-07-24 14:45:58'),(13,11,'杨老师','t006',NULL,8,'软件工程','2026-2027','ghkhkjkjk','fadsfadsfasf','adfadsfasdfsa','/api/qualification/download/3d2ae8348d344e4f9d48560184a18e13.docx',0,NULL,NULL,NULL,'2026-07-24 14:55:47','2026-07-24 14:55:47'),(14,11,'杨老师','t006',NULL,10,'人工智能','2026-2027','fasdfsf','fdsafsadf','fadsfdasfasf','/api/qualification/download/a93723e749c14ee38adb3c874b71de08.docx',0,NULL,NULL,NULL,'2026-07-24 14:59:21','2026-07-24 14:59:21'),(15,10,'张老师','t005',NULL,9,'数字媒体技术','2026-2027','fsdafadsf','fdsafdsafdfdfdf','fdsafasdfa','/qualification/download/35fbf3c72379413998191e7b88d39e8a.docx',0,NULL,NULL,NULL,'2026-07-24 15:06:11','2026-07-24 15:06:11');
/*!40000 ALTER TABLE `teacher_qualification_backup_20260815` ENABLE KEYS */;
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
  UNIQUE KEY `uk_code` (`node_code`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='时间节点表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `time_node`
--

LOCK TABLES `time_node` WRITE;
/*!40000 ALTER TABLE `time_node` DISABLE KEYS */;
INSERT INTO `time_node` VALUES (1,'QUAL','导师资格申报','2026-07-01 00:00:00','2026-08-22 23:59:59','',1,'导师资格申报时间窗口','2026-07-17 16:52:57','2026-08-20 20:04:05'),(2,'TOPIC','课题申报','2026-07-01 00:00:00','2026-08-27 23:59:59','',1,'课题申报时间窗口','2026-07-17 16:52:57','2026-08-21 20:38:26'),(3,'PUBLICIZE','公示','2026-04-16 00:00:00','2026-04-20 23:59:59',NULL,1,'选题结果公示时间窗口','2026-07-17 16:52:57','2026-07-17 16:52:57'),(5,'SELECTION_P1_2021','第一阶段(2021级)','2026-07-19 15:59:15','2026-07-31 15:59:21','2021',0,'第一阶段:双创/有本科导师学生优先选题','2026-07-17 16:52:57','2026-07-26 17:23:14'),(6,'SELECTION_P2_2021','第二阶段(2021级)','2026-03-16 00:00:00','2026-03-25 23:59:59','2021',0,'第二阶段:普通学生自主选题','2026-07-17 16:52:57','2026-07-26 17:08:12'),(7,'SELECTION_P3_2021','第三阶段(2021级)','2026-07-22 15:41:25','2026-07-31 15:41:29','2021',0,'第三阶段:补选','2026-07-17 16:52:57','2026-07-26 17:08:45'),(8,'SELECTION_P4_2021','第四阶段(2021级)','2026-07-30 00:00:00','2026-08-20 15:29:59','2021',1,'第四阶段:手动分配','2026-07-17 16:52:57','2026-08-16 15:36:22'),(9,'SELECTION_P1_2022','第一阶段(2022级)','2026-07-16 16:00:00','2026-07-22 15:59:59','2022',0,'第一阶段:双创/有本科导师学生优先选题','2026-07-17 16:52:57','2026-07-21 19:42:44'),(10,'SELECTION_P2_2022','第二阶段(2022级)','2026-07-24 17:50:02','2026-07-28 17:50:12','2022',1,'第二阶段:普通学生自主选题','2026-07-17 16:52:57','2026-07-26 17:50:14'),(11,'SELECTION_P3_2022','第三阶段(2022级)','2026-05-16 00:00:00','2026-05-25 23:59:59','2022',0,'第三阶段:补选','2026-07-17 16:52:57','2026-07-26 16:24:46'),(12,'SELECTION_P4_2022','第四阶段(2022级)','2026-05-26 00:00:00','2026-06-07 23:59:59','2022',0,'第四阶段:手动分配','2026-07-17 16:52:57','2026-07-26 16:24:46'),(14,'DOUBLE','双创立项申请','2026-07-23 00:00:00','2026-08-29 00:00:00','',1,'双创立项申请时间窗口','2026-07-25 18:43:14','2026-08-22 22:17:14');
/*!40000 ALTER TABLE `time_node` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping events for database 'graduation_system_backup'
--

--
-- Dumping routines for database 'graduation_system_backup'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-08-23 20:42:26

package com.graduation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("teacher_qualification")
public class TeacherQualification {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long teacherId;
    private String teacherName;
    private String teacherNo;
    private Long deptId;
    private String majorIds;
    private String majorNames;
    private String academicYear;
    private String researchDirection;
    private String guidanceHistory;
    private String researchAchievements;
    private String attachmentPath;
    private Integer status;
    private String rejectReason;
    private String rejectAttachmentPath;
    private Long reviewerId;
    private LocalDateTime reviewTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableField(exist = false) private Long reviewMajorId;
    @TableField(exist = false) private String reviewMajorName;
    @TableField(exist = false) private Integer reviewStatus;
    @TableField(exist = false) private String reviewRejectReason;
    @TableField(exist = false) private String reviewRejectAttachmentPath;
    @TableField(exist = false) private List<TeacherQualificationMajorReview> reviewItems;

}

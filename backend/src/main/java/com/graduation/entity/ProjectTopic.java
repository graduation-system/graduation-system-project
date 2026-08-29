package com.graduation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("project_topic")
public class ProjectTopic {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String topicCode;
    private String topicName;
    private String targetGrade;
    private String targetMajorIds;
    private String targetMajorNames;
    private String topicType;
    private Integer isEnterprise;
    private String enterpriseName;
    private String enterpriseAttachmentPath;
    private String attachmentPath;
    private String abstractContent;
    private String techRoute;
    private String expectedResult;
    private Long teacherId;
    private String teacherName;
    private Long deptId;
    private Integer status;
    private String rejectReason;
    private String rejectAttachmentPath;
    private Long reviewerId;
    private LocalDateTime reviewTime;
    private Integer selectedCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableField(exist = false) private Long reviewMajorId;
    @TableField(exist = false) private String reviewMajorName;
    @TableField(exist = false) private Integer reviewStatus;
    @TableField(exist = false) private String reviewRejectReason;
    @TableField(exist = false) private String reviewRejectAttachmentPath;
    @TableField(exist = false) private List<ProjectTopicMajorReview> reviewItems;

}

package com.graduation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("mentor_assignment")
public class MentorAssignment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private String studentName;
    private String studentNo;
    private String grade;
    private Long topicId;
    private String topicName;
    private Long teacherId;
    private String teacherName;
    private String assignmentPhase;
    private String assignMethod;
    private Integer status;
    private Integer isPublicized;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

package com.graduation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("student_selection")
public class StudentSelection {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private String studentName;
    private String studentNo;
    private String grade;
    private Long majorId;
    private String majorName;
    private Long topicId;
    private String topicName;
    private Long teacherId;
    private String teacherName;
    private Integer volunteerOrder;
    private String selectionPhase;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

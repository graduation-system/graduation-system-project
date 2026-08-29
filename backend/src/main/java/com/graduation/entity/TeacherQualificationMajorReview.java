package com.graduation.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("teacher_qualification_major_review")
public class TeacherQualificationMajorReview {
 @TableId(type=IdType.AUTO) private Long id;
 private Long qualificationId; private Long teacherId; private Long majorId; private String majorName; private Long departmentId;
 private Integer status; private String rejectReason; private String rejectAttachmentPath; private Long reviewerId; private LocalDateTime reviewTime;
 private LocalDateTime createTime; private LocalDateTime updateTime;
}

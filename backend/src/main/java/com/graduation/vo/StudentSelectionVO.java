package com.graduation.vo;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class StudentSelectionVO {
    private Long id;
    private Long studentId;
    private String studentName;
    private String studentNo;
    private String grade;
    private String className;
    private Long majorId;
    private String majorName;
    private Long topicId;
    private String topicName;
    private Long teacherId;
    private String teacherName;
    private Integer volunteerOrder;
    private String selectionPhase;
    private String currentPhase;
    private Integer status;
    private Integer isDoubleInnovation;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

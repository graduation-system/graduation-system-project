package com.graduation.dto;

import lombok.Data;

@Data
public class QualificationDTO {
    private Long id;
    private Long majorId;
    private String majorName;
    private String researchDirection;
    private String guidanceHistory;
    private String researchAchievements;
    private String attachmentPath;
}

package com.graduation.dto;

import lombok.Data;

@Data
public class TopicDTO {
    private Long id;
    private String topicName;
    private Long primaryTargetMajorId;
    private String targetMajorIds;
    private String topicType;
    private Integer isEnterprise;
    private String enterpriseName;
    private String enterpriseAttachmentPath;
    private String attachmentPath;
    private String abstractContent;
    private String techRoute;
    private String expectedResult;
}

package com.graduation.dto;

import lombok.Data;

import java.util.List;

@Data
public class SelectionDTO {
    private Long studentId;
    private Long topicId;
    private String selectionPhase;
    private List<VolunteerDTO> volunteers;

    @Data
    public static class VolunteerDTO {
        private Long topicId;
        private Integer order;
    }
}
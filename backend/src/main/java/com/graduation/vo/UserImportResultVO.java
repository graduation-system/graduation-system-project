package com.graduation.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class UserImportResultVO {

    private String taskId;

    private String status;

    private Integer totalCount;

    private Integer successCount;

    private Integer failedCount;

    private List<FailedRow> failedRows = new ArrayList<>();

    @Data
    public static class FailedRow {
        private Integer rowNumber;
        private String reason;
    }
}
package com.graduation.service.export;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class QualificationExcelVO {
    @ColumnWidth(15) @ExcelProperty("序号") private Integer index;
    @ColumnWidth(20) @ExcelProperty("教师姓名") private String teacherName;
    @ColumnWidth(20) @ExcelProperty("教师工号") private String teacherNo;
    @ColumnWidth(20) @ExcelProperty("申报专业") private String majorNames;
    @ColumnWidth(15) @ExcelProperty("申报学年") private String academicYear;
    @ColumnWidth(15) @ExcelProperty("审核状态") private String statusText;
    @ColumnWidth(35) @ExcelProperty("各专业审核明细") private String majorReviewStatus;
    @ColumnWidth(35) @ExcelProperty("拒绝原因") private String rejectReason;
    @ColumnWidth(20) @ExcelProperty("审核时间") private LocalDateTime reviewTime;
    @ColumnWidth(25) @ExcelProperty("研究方向") private String researchDirection;
    @ColumnWidth(25) @ExcelProperty("近三年指导毕设") private String guidanceHistory;
    @ColumnWidth(25) @ExcelProperty("近三年科研成果") private String researchAchievements;
}

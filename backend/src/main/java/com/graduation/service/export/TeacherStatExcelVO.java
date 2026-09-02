package com.graduation.service.export;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

@Data
public class TeacherStatExcelVO {
    @ColumnWidth(15) @ExcelProperty("序号") private Integer index;
    @ColumnWidth(20) @ExcelProperty("教师姓名") private String teacherName;
    @ColumnWidth(20) @ExcelProperty("工号") private String teacherNo;
    @ColumnWidth(20) @ExcelProperty("当前范围通过资格专业数") private Integer qualificationMajorCount;
    @ColumnWidth(18) @ExcelProperty("当前范围审核通过课题数") private Integer passedTopicCount;
    @ColumnWidth(18) @ExcelProperty("当前范围已分配课题数") private Integer assignedTopicCount;
    @ColumnWidth(18) @ExcelProperty("当前范围已指导人数") private Integer scopedStudentCount;
    @ColumnWidth(18) @ExcelProperty("全部已指导人数") private Integer totalStudentCount;
    @ColumnWidth(15) @ExcelProperty("总体剩余名额") private Integer remainingQuota;
    @ColumnWidth(20) @ExcelProperty("异常最终分配数") private Integer anomalyCount;
}

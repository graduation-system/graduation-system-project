package com.graduation.service.export;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

@Data
public class TeacherStatExcelVO {

    @ColumnWidth(15)
    @ExcelProperty("序号")
    private Integer index;

    @ColumnWidth(20)
    @ExcelProperty("教师姓名")
    private String teacherName;

    @ColumnWidth(20)
    @ExcelProperty("工号")
    private String teacherNo;

    @ColumnWidth(15)
    @ExcelProperty("指导课题数")
    private Integer topicCount;

    @ColumnWidth(15)
    @ExcelProperty("已选人数")
    private Integer studentCount;

    @ColumnWidth(15)
    @ExcelProperty("剩余名额")
    private Integer remainingQuota;
}

package com.graduation.service.export;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

@Data
public class EnterpriseTopicExcelVO {

    @ColumnWidth(15)
    @ExcelProperty("序号")
    private Integer index;

    @ColumnWidth(30)
    @ExcelProperty("课题名称")
    private String topicName;

    @ColumnWidth(20)
    @ExcelProperty("教师")
    private String teacherName;

    @ColumnWidth(20)
    @ExcelProperty("企业名称")
    private String enterpriseName;

    @ColumnWidth(20)
    @ExcelProperty("学生")
    private String studentName;

    @ColumnWidth(20)
    @ExcelProperty("学号")
    private String studentNo;

    @ColumnWidth(20)
    @ExcelProperty("主要面向专业")
    private String primaryTargetMajorName;
}

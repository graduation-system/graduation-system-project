package com.graduation.service.export;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

@Data
public class EnterpriseTopicExcelVO {
    @ColumnWidth(15) @ExcelProperty("序号") private Integer index;
    @ColumnWidth(30) @ExcelProperty("课题名称") private String topicName;
    @ColumnWidth(20) @ExcelProperty("教师") private String teacherName;
    @ColumnWidth(20) @ExcelProperty("企业名称") private String enterpriseName;
    @ColumnWidth(15) @ExcelProperty("面向年级") private String targetGrade;
    @ColumnWidth(25) @ExcelProperty("面向专业") private String targetMajorNames;
    @ColumnWidth(35) @ExcelProperty("当前范围专业审核明细") private String majorReviewStatus;
    @ColumnWidth(15) @ExcelProperty("全局录取状态") private String globalSelectionStatus;
    @ColumnWidth(20) @ExcelProperty("当前范围最终录取学生") private String studentName;
    @ColumnWidth(20) @ExcelProperty("当前范围最终录取学号") private String studentNo;
    @ColumnWidth(35) @ExcelProperty("数据校验") private String dataCheck;
}

package com.graduation.service.export;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

@Data
public class SelectionExcelVO {
    @ColumnWidth(15) @ExcelProperty("序号") private Integer index;
    @ColumnWidth(20) @ExcelProperty("学生姓名") private String studentName;
    @ColumnWidth(20) @ExcelProperty("学号") private String studentNo;
    @ColumnWidth(15) @ExcelProperty("年级") private String grade;
    @ColumnWidth(20) @ExcelProperty("所属系") private String deptName;
    @ColumnWidth(20) @ExcelProperty("所属专业") private String majorName;
    @ColumnWidth(15) @ExcelProperty("志愿顺序") private Integer volunteerOrder;
    @ColumnWidth(25) @ExcelProperty("课题名称") private String topicName;
    @ColumnWidth(20) @ExcelProperty("指导教师") private String teacherName;
    @ColumnWidth(20) @ExcelProperty("选题阶段") private String selectionPhase;
    @ColumnWidth(15) @ExcelProperty("选题状态") private String statusText;
    @ColumnWidth(35) @ExcelProperty("数据校验") private String dataCheck;
}

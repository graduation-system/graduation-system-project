package com.graduation.service.export;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

@Data
public class DeptProgressExcelVO {

    @ColumnWidth(15)
    @ExcelProperty("序号")
    private Integer index;

    @ColumnWidth(25)
    @ExcelProperty("系名称")
    private String deptName;

    @ColumnWidth(15)
    @ExcelProperty("学生总数")
    private Integer totalStudents;

    @ColumnWidth(15)
    @ExcelProperty("已选题人数")
    private Integer selectedStudents;

    @ColumnWidth(15)
    @ExcelProperty("未选题人数")
    private Integer unselectedStudents;

    @ColumnWidth(15)
    @ExcelProperty("完成率")
    private String completionRate;
}

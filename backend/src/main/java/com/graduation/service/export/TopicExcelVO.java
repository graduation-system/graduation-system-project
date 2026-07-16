package com.graduation.service.export;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

@Data
public class TopicExcelVO {

    @ColumnWidth(15)
    @ExcelProperty("序号")
    private Integer index;

    @ColumnWidth(20)
    @ExcelProperty("课题编号")
    private String topicCode;

    @ColumnWidth(20)
    @ExcelProperty("课题名称")
    private String topicName;

    @ColumnWidth(20)
    @ExcelProperty("所属专业")
    private String majorName;

    @ColumnWidth(20)
    @ExcelProperty("课题类型")
    private String topicType;

    @ColumnWidth(15)
    @ExcelProperty("是否校企协同")
    private String isEnterpriseText;

    @ColumnWidth(20)
    @ExcelProperty("企业名称")
    private String enterpriseName;

    @ColumnWidth(20)
    @ExcelProperty("研究方向摘要")
    private String abstractContent;

    @ColumnWidth(20)
    @ExcelProperty("技术路线")
    private String techRoute;

    @ColumnWidth(20)
    @ExcelProperty("预期成果")
    private String expectedResult;

    @ColumnWidth(15)
    @ExcelProperty("难度等级")
    private String difficultyLevel;

    @ColumnWidth(20)
    @ExcelProperty("指导教师")
    private String teacherName;

    @ColumnWidth(15)
    @ExcelProperty("已选人数")
    private Integer selectedCount;
}

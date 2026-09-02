package com.graduation.service.export;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

@Data
public class TopicExcelVO {
    @ColumnWidth(15) @ExcelProperty("序号") private Integer index;
    @ColumnWidth(20) @ExcelProperty("课题编号") private String topicCode;
    @ColumnWidth(25) @ExcelProperty("课题名称") private String topicName;
    @ColumnWidth(15) @ExcelProperty("面向年级") private String targetGrade;
    @ColumnWidth(25) @ExcelProperty("面向专业") private String targetMajorNames;
    @ColumnWidth(15) @ExcelProperty("审核状态") private String statusText;
    @ColumnWidth(35) @ExcelProperty("各专业审核明细") private String majorReviewStatus;
    @ColumnWidth(35) @ExcelProperty("拒绝原因") private String rejectReason;
    @ColumnWidth(15) @ExcelProperty("课题类型") private String topicType;
    @ColumnWidth(15) @ExcelProperty("是否校企协同") private String isEnterpriseText;
    @ColumnWidth(20) @ExcelProperty("企业名称") private String enterpriseName;
    @ColumnWidth(20) @ExcelProperty("指导教师") private String teacherName;
    @ColumnWidth(15) @ExcelProperty("全局录取状态") private String globalSelectionStatus;
    @ColumnWidth(18) @ExcelProperty("全局最终录取人数") private Integer globalSelectedCount;
    @ColumnWidth(20) @ExcelProperty("当前范围最终录取人数") private Integer scopedSelectedCount;
    @ColumnWidth(20) @ExcelProperty("研究内容摘要") private String abstractContent;
    @ColumnWidth(20) @ExcelProperty("技术路线") private String techRoute;
    @ColumnWidth(20) @ExcelProperty("预期成果") private String expectedResult;
    @ColumnWidth(35) @ExcelProperty("数据校验") private String dataCheck;
}

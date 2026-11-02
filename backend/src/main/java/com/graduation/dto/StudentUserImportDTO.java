package com.graduation.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

@Data
public class StudentUserImportDTO {

    @ExcelProperty("学号")
    private String username;

    @ExcelProperty("姓名")
    private String realName;

    @ExcelProperty("性别")
    private String gender;

    @ExcelProperty("手机号（选填）")
    private String phone;

    @ExcelProperty("邮箱（选填）")
    private String email;

    @ExcelProperty("年级")
    private String grade;

    @ExcelProperty("班级")
    private String className;

    @ExcelProperty("所属专业")
    private String orgName;

    @ExcelProperty("导师工号（选填）")
    private String advisorUsername;
}

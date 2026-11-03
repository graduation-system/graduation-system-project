package com.graduation.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

@Data
public class TeacherUserImportDTO {

    @ExcelProperty("工号")
    private String username;

    @ExcelProperty("姓名")
    private String realName;

    @ExcelProperty("性别（选填）")
    private String gender;

    @ExcelProperty("手机号（选填）")
    private String phone;

    @ExcelProperty("邮箱（选填）")
    private String email;

    @ExcelProperty("所属机构（选填）")
    private String orgName;
}

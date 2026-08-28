package com.graduation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SysUser {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String password;
    private String realName;
    private Long orgId;
    private String orgType;
    private String roleCodes;
    private String gender;
    private String phone;
    private String email;
    private String grade;
    private String className;
    private Long advisorId;
    @TableField(exist = false)
    private String orgName;
    private Integer status;
    private Integer isDoubleInnovation;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

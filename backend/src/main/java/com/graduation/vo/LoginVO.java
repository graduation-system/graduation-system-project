package com.graduation.vo;

import lombok.Data;

@Data
public class LoginVO {
    private String token;
    private Long userId;
    private String username;
    private String realName;
    private String roles;
    private String userType;
    private String grade;
    private Long advisorId;
    private String advisorName;
}

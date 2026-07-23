package com.graduation.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "cas")
public class CasProperties {

    // CAS 服务器基础地址
    private String basePath = "https://mycas.hut.edu.cn/cas";

    // 登录地址
    private String loginUrl;

    // ticket 校验地址
    private String validateUrl;

    // 注销地址
    private String logoutUrl;

    public String getLoginUrl() {
        return basePath + "/login";
    }

    public String getValidateUrl() {
        return basePath + "/serviceValidate";
    }

    public String getLogoutUrl() {
        return basePath + "/logout";
    }
}

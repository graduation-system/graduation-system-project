package com.graduation.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "cas")
public class CasProperties {

    private String basePath = "https://mycas.hut.edu.cn/cas";
    private String serviceUrl = "http://localhost:8080/api/auth/cas-callback";
    private String frontendUrl = "http://localhost:5173";
    private String frontendLoginUrl = "http://localhost:5173/login";
    private int connectTimeout = 5000;
    private int readTimeout = 10000;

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

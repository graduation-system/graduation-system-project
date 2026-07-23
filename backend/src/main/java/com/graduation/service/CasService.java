package com.graduation.service;

import com.graduation.config.CasProperties;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Data;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Service
public class CasService {

    private final CasProperties casProperties;
    private final RestTemplate restTemplate;

    public CasService(CasProperties casProperties, RestTemplate restTemplate) {
        this.casProperties = casProperties;
        this.restTemplate = restTemplate;
    }

    /**
     * 向 CAS 服务器验证 ticket，返回用户信息
     */
    public CasUserInfo validateTicket(String ticket) {
        String serviceUrl = getCurrentServiceUrl();
        String encodedService = URLEncoder.encode(serviceUrl, StandardCharsets.UTF_8);
        String serviceValidateUrl = casProperties.getValidateUrl()
                + "?ticket=" + ticket
                + "&service=" + encodedService;

        ResponseEntity<String> response = restTemplate.getForEntity(serviceValidateUrl, String.class);
        String body = response.getBody();
        if (body == null) {
            return CasUserInfo.failed("CAS server returned empty response");
        }

        return parseCasResponse(body);
    }

    /**
     * 带 serviceUrl 参数的重载，用于 Controller 层传入
     */
    public CasUserInfo validateTicket(String ticket, String serviceUrl) {
        String encodedService = URLEncoder.encode(serviceUrl, StandardCharsets.UTF_8);
        String serviceValidateUrl = casProperties.getValidateUrl()
                + "?ticket=" + ticket
                + "&service=" + encodedService;

        ResponseEntity<String> response = restTemplate.getForEntity(serviceValidateUrl, String.class);
        String body = response.getBody();
        if (body == null) {
            return CasUserInfo.failed("CAS server returned empty response");
        }

        return parseCasResponse(body);
    }

    private String getCurrentServiceUrl() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest req = attrs.getRequest();
            String scheme = req.getScheme();
            String serverName = req.getServerName();
            int serverPort = req.getServerPort();
            String contextPath = req.getContextPath();
            String portStr = (serverPort == 80 || serverPort == 443) ? "" : ":" + serverPort;
            return scheme + "://" + serverName + portStr + contextPath + "/auth/cas-callback";
        }
        return "http://localhost:8080/api/auth/cas-callback";
    }

    /**
     * 解析 CAS 返回的 XML
     */
    private CasUserInfo parseCasResponse(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            org.w3c.dom.Document doc = builder.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));

            // 检查是否有 authenticationFailure
            org.w3c.dom.NodeList failures = doc.getElementsByTagName("cas:authenticationFailure");
            if (failures.getLength() > 0) {
                org.w3c.dom.Element fail = (org.w3c.dom.Element) failures.item(0);
                String code = fail.getAttribute("code");
                String msg = fail.getTextContent();
                return CasUserInfo.failed(msg != null ? msg : code);
            }

            // 获取认证成功的用户
            org.w3c.dom.NodeList successNodes = doc.getElementsByTagName("cas:authenticationSuccess");
            if (successNodes.getLength() == 0) {
                return CasUserInfo.failed("CAS response does not contain authenticationSuccess");
            }

            org.w3c.dom.Element success = (org.w3c.dom.Element) successNodes.item(0);
            CasUserInfo info = new CasUserInfo();

            // 获取用户账号（通常是学号/工号）
            org.w3c.dom.NodeList userNodes = success.getElementsByTagName("cas:user");
            if (userNodes.getLength() > 0) {
                info.setAccount(userNodes.item(0).getTextContent());
            }

            // 获取属性
            org.w3c.dom.NodeList attrNodes = success.getElementsByTagName("cas:attributes");
            if (attrNodes.getLength() > 0) {
                org.w3c.dom.Element attrs = (org.w3c.dom.Element) attrNodes.item(0);
                if (attrs.hasChildNodes()) {
                    for (int i = 0; i < attrs.getChildNodes().getLength(); i++) {
                        org.w3c.dom.Node child = attrs.getChildNodes().item(i);
                        if (child.getNodeType() == org.w3c.dom.Node.ELEMENT_NODE) {
                            String name = child.getNodeName();
                            String value = child.getTextContent();
                            info.getAttributes().put(name, value);
                        }
                    }
                }
            }

            // 从 attributes 中提取常用字段
            info.setName(info.getAttr("name"));
            info.setEmail(info.getAttr("email"));
            info.setMobile(info.getAttr("mobile"));
            info.setDeptName(info.getAttr("deptName"));
            info.setDeptCode(info.getAttr("deptCode"));
            info.setType(info.getAttr("type"));
            info.setTypeName(info.getAttr("typeName"));
            info.setSsoAccount(info.getAttr("ssoAccount"));
            info.setLocalAccount(info.getAttr("localAccount"));
            info.setStaffNo(info.getAttr("staffNo"));
            info.setStudentNo(info.getAttr("studentNo"));
            info.setTel(info.getAttr("tel"));
            info.setIdCard(info.getAttr("idCard"));

            info.setSuccess(true);
            return info;

        } catch (Exception e) {
            return CasUserInfo.failed("Failed to parse CAS response: " + e.getMessage());
        }
    }

    @Data
    public static class CasUserInfo {
        private boolean success;
        private String account;         // 统一认证账户（学号/工号）
        private String name;            // 姓名
        private String email;           // 邮箱
        private String mobile;          // 手机号
        private String deptName;        // 部门名称
        private String deptCode;        // 部门代码
        private String type;            // 用户身份类型代码
        private String typeName;        // 用户身份类型名称
        private String ssoAccount;      // SSO 账号
        private String localAccount;    // 本地账号
        private String staffNo;         // 教工号
        private String studentNo;       // 学号
        private String tel;             // 电话
        private String idCard;          // 身份证号
        private Map<String, String> attributes = new HashMap<>();
        private String errorMessage;

        private String getAttr(String key) {
            return attributes.get(key);
        }

        public static CasUserInfo failed(String message) {
            CasUserInfo info = new CasUserInfo();
            info.setSuccess(false);
            info.setErrorMessage(message);
            return info;
        }
    }
}

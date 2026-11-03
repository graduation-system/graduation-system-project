package com.graduation.service;

import com.graduation.config.CasProperties;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@Slf4j
public class CasService {

    private final CasProperties casProperties;
    private final RestTemplate restTemplate;

    public CasService(CasProperties casProperties, RestTemplate restTemplate) {
        this.casProperties = casProperties;
        this.restTemplate = restTemplate;
    }

    public CasUserInfo validateTicket(String ticket) {
        URI uri = URI.create(casProperties.getValidateUrl()
                + "?ticket=" + ticket.trim()
                + "&service=" + casProperties.getServiceUrl());

        try {
            log.info("CAS validation request: ticket={}, validateUrl={}, serviceUrl={}",
                    maskTicket(ticket), casProperties.getValidateUrl(), casProperties.getServiceUrl());
            String body = restTemplate.getForObject(uri, String.class);
            if (body == null || body.isBlank()) {
                log.warn("CAS validation returned an empty response: ticket={}", maskTicket(ticket));
                return CasUserInfo.failed("cas_unavailable", "empty CAS response");
            }
            // 统一认证校验返回的原始报文（含学号、姓名、部门、身份类型等），
            // 以 INFO 写入日志文件，便于在服务器上直接核对 CAS 实际返回的字段。
            // 压缩标签之间的空白，保证一条报文占一行，方便 grep。
            log.info("CAS validation raw XML: ticket={}, xml={}",
                    maskTicket(ticket), body.replaceAll(">\\s+<", "><").trim());
            return parseCasResponse(body);
        } catch (RestClientException e) {
            log.warn("CAS validation request failed: ticket={}, reason={}", maskTicket(ticket), e.getMessage());
            return CasUserInfo.failed("cas_unavailable", "CAS validation unavailable");
        }
    }

    private CasUserInfo parseCasResponse(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");

            Document document = factory.newDocumentBuilder().parse(
                    new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));

            Element failure = findFirst(document, "authenticationFailure");
            if (failure != null) {
                String code = failure.getAttribute("code");
                String message = trim(failure.getTextContent());
                log.warn("CAS validation response failed: casCode={}, message={}", code, message);
                return CasUserInfo.failed("cas_validation_failed", message);
            }

            Element success = findFirst(document, "authenticationSuccess");
            if (success == null) {
                return CasUserInfo.failed("cas_response_invalid", "CAS response has no authentication result");
            }

            CasUserInfo info = new CasUserInfo();
            info.setCasUser(text(findFirst(success, "user")));

            Element attributes = findFirst(success, "attributes");
            if (attributes != null) {
                NodeList children = attributes.getChildNodes();
                for (int i = 0; i < children.getLength(); i++) {
                    Node child = children.item(i);
                    if (child.getNodeType() != Node.ELEMENT_NODE) {
                        continue;
                    }
                    String name = localName(child);
                    String value = trim(child.getTextContent());
                    if (!name.isEmpty() && !value.isEmpty()) {
                        info.getAttributes().putIfAbsent(name, value);
                    }
                }
            }

            // ===== 哈工大统一认证实际返回的字段 =====
            // accountName=账号(学号/工号)  userName/name=姓名  identityTypeCode/Name=身份(如 S02/学生)
            // organizationId/Code=组织编码  organizationName=组织名称(如"软件工程2402")
            info.setAccountName(info.attr("accountName"));
            info.setUserName(info.attr("userName"));
            info.setIdentityTypeCode(info.attr("identityTypeCode"));
            info.setIdentityTypeName(info.attr("identityTypeName"));
            info.setOrganizationId(info.attr("organizationId"));
            info.setOrganizationCode(info.attr("organizationCode"));
            info.setOrganizationName(info.attr("organizationName"));
            info.setCasUserId(info.attr("userId"));
            info.setCasAccountId(info.attr("accountId"));
            info.setLang(info.attr("lang"));

            // ===== 通用字段：优先取哈工大实际属性，同时兼容其他学校的常见命名 =====
            info.setLocalAccount(first(info, "localAccount", "accountName"));
            info.setAccount(first(info, "account", "accountName", "ssoAccount"));
            info.setSsoAccount(first(info, "ssoAccount", "accountName"));
            info.setStudentNo(first(info, "studentNo", "XH"));
            info.setXh(first(info, "XH", "studentNo"));
            info.setStaffNo(first(info, "staffNo", "GH"));
            info.setGh(first(info, "GH", "staffNo"));
            info.setXm(first(info, "XM", "userName", "name"));
            info.setName(first(info, "name", "userName", "XM"));
            info.setEmail(first(info, "email", "mail"));
            info.setSjc(first(info, "SJC"));
            info.setMobile(first(info, "mobile", "SJC", "phone"));
            info.setDwh(first(info, "DWH", "organizationCode", "organizationId"));
            info.setDeptCode(first(info, "deptCode", "organizationCode", "organizationId", "DWH"));
            info.setDeptName(first(info, "deptName", "organizationName"));
            info.setTypeCode(first(info, "typeCode", "identityTypeCode"));
            info.setType(first(info, "type", "typeCode", "identityTypeCode"));
            info.setTypeName(first(info, "typeName", "identityTypeName"));
            info.setTel(first(info, "tel", "phone"));
            info.setIdCard(first(info, "idCard", "SFZH"));
            info.setSuccess(true);
            log.info("CAS validation response succeeded: casUser={}, attributes={}",
                    info.getCasUser(), describeAttributes(info.getAttributes()));
            return info;
        } catch (Exception e) {
            log.warn("CAS response parsing failed: reason={}", e.getMessage());
            return CasUserInfo.failed("cas_response_invalid", "invalid CAS response");
        }
    }

    /**
     * 把 CAS 返回的全部属性拼成 key=value 文本写入日志，便于核对属性名与取值。
     * 身份证、手机号、电话等敏感属性做脱敏处理。
     */
    private static String describeAttributes(Map<String, String> attributes) {
        if (attributes == null || attributes.isEmpty()) {
            return "<empty>";
        }
        StringBuilder builder = new StringBuilder("{");
        for (Map.Entry<String, String> entry : attributes.entrySet()) {
            if (builder.length() > 1) {
                builder.append(", ");
            }
            builder.append(entry.getKey()).append('=').append(maskSensitive(entry.getKey(), entry.getValue()));
        }
        return builder.append('}').toString();
    }

    private static String maskSensitive(String name, String value) {
        if (value == null || value.isBlank() || name == null) {
            return value;
        }
        String lower = name.toLowerCase();
        String trimmed = value.trim();
        if (lower.contains("idcard") || lower.contains("sfzh") || lower.contains("idno")) {
            return trimmed.length() <= 8 ? "****"
                    : trimmed.substring(0, 4) + "**********" + trimmed.substring(trimmed.length() - 2);
        }
        if (lower.contains("mobile") || lower.contains("phone") || lower.contains("tel") || "sjc".equals(lower)) {
            return trimmed.length() <= 8 ? "****"
                    : trimmed.substring(0, 3) + "****" + trimmed.substring(trimmed.length() - 4);
        }
        return value;
    }

    private static Element findFirst(Node node, String expectedLocalName) {
        NodeList children = node.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child.getNodeType() == Node.ELEMENT_NODE
                    && expectedLocalName.equals(localName(child))) {
                return (Element) child;
            }
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                Element nested = findFirst(child, expectedLocalName);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }

    private static String localName(Node node) {
        String localName = node.getLocalName();
        if (localName != null && !localName.isBlank()) {
            return localName;
        }
        String nodeName = node.getNodeName();
        int separator = nodeName.indexOf(':');
        return separator >= 0 ? nodeName.substring(separator + 1) : nodeName;
    }

    private static String text(Element element) {
        return element == null ? null : trim(element.getTextContent());
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static String first(CasUserInfo info, String... names) {
        for (String name : names) {
            String value = info.attr(name);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static String maskTicket(String ticket) {
        if (ticket == null || ticket.isBlank()) {
            return "<empty>";
        }
        return ticket.length() <= 12 ? ticket : ticket.substring(0, 12) + "...";
    }

    @Data
    public static class CasUserInfo {
        private boolean success;
        private String errorCode;
        private String errorMessage;
        /** 哈工大统一认证：账号（学号/工号），如 2408090202017 */
        private String accountName;
        /** 哈工大统一认证：姓名属性 */
        private String userName;
        /** 哈工大统一认证：身份类型编码，如 S02（学生） */
        private String identityTypeCode;
        /** 哈工大统一认证：身份类型名称，如 学生 */
        private String identityTypeName;
        /** 哈工大统一认证：组织编码，如 05_202408302402 */
        private String organizationId;
        /** 哈工大统一认证：组织代码（与 organizationId 一致） */
        private String organizationCode;
        /** 哈工大统一认证：组织名称，如 软件工程2402 */
        private String organizationName;
        /** 哈工大统一认证内部的用户主键与账号主键 */
        private String casUserId;
        private String casAccountId;
        private String lang;
        private String account;
        private String casUser;
        private String ssoAccount;
        private String localAccount;
        private String studentNo;
        private String xh;
        private String staffNo;
        private String gh;
        private String name;
        private String xm;
        private String email;
        private String mobile;
        private String sjc;
        private String deptCode;
        private String dwh;
        private String deptName;
        private String type;
        private String typeCode;
        private String typeName;
        private String tel;
        private String idCard;
        private Map<String, String> attributes = new LinkedHashMap<>();

        private String attr(String name) {
            return attributes.get(name);
        }

        private static CasUserInfo failed(String errorCode, String message) {
            CasUserInfo info = new CasUserInfo();
            info.setErrorCode(errorCode);
            info.setErrorMessage(message);
            return info;
        }
    }
}

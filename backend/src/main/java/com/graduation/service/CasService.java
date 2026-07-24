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
            log.info("CAS validation raw XML: ticket={}, xml={}", maskTicket(ticket), body);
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

            info.setLocalAccount(info.attr("localAccount"));
            info.setStudentNo(info.attr("studentNo"));
            info.setXh(info.attr("XH"));
            info.setStaffNo(info.attr("staffNo"));
            info.setGh(info.attr("GH"));
            info.setAccount(info.attr("account"));
            info.setSsoAccount(info.attr("ssoAccount"));
            info.setXm(info.attr("XM"));
            info.setName(first(info, "name", "XM"));
            info.setEmail(info.attr("email"));
            info.setSjc(info.attr("SJC"));
            info.setMobile(first(info, "mobile", "SJC"));
            info.setDwh(info.attr("DWH"));
            info.setDeptCode(first(info, "deptCode", "DWH"));
            info.setDeptName(info.attr("deptName"));
            info.setTypeCode(info.attr("typeCode"));
            info.setType(first(info, "type", "typeCode"));
            info.setTypeName(info.attr("typeName"));
            info.setTel(info.attr("tel"));
            info.setIdCard(info.attr("idCard"));
            info.setSuccess(true);
            log.info("CAS validation response succeeded: casUser={}, attributeKeys={}",
                    info.getCasUser(), info.getAttributes().keySet());
            return info;
        } catch (Exception e) {
            log.warn("CAS response parsing failed: reason={}", e.getMessage());
            return CasUserInfo.failed("cas_response_invalid", "invalid CAS response");
        }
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

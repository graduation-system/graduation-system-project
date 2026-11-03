package com.graduation.service;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 用哈工大统一认证 serviceValidate 的真实返回报文，验证字段映射不会退化。
 * <p>报文样例取自 2026-11-02 服务器 cas.log（学生身份）。</p>
 */
class CasServiceParseTest {

    private static final String REAL_XML = """
            <cas:serviceResponse xmlns:cas='http://www.yale.edu/tp/cas'>
              <cas:authenticationSuccess>
                <cas:user>2408090202017</cas:user>
                <cas:attributes>
                  <cas:accountName>2408090202017</cas:accountName>
                  <cas:identityTypeName>学生</cas:identityTypeName>
                  <cas:organizationId>05_202408302402</cas:organizationId>
                  <cas:lang>en</cas:lang>
                  <cas:identityTypeCode>S02</cas:identityTypeCode>
                  <cas:organizationName>软件工程2402</cas:organizationName>
                  <cas:userName>张留萱</cas:userName>
                  <cas:userId>34bd4e105e7911ef483be0c7c69faecb</cas:userId>
                  <cas:accountId>34ccde705e7911ef483be0c7c69faecb</cas:accountId>
                  <cas:organizationCode>05_202408302402</cas:organizationCode>
                  <cas:name>张留萱</cas:name>
                  <cas:identityTypeId>037144a06a0c11edb803626a8ce32629</cas:identityTypeId>
                </cas:attributes>
              </cas:authenticationSuccess>
            </cas:serviceResponse>
            """;

    @Test
    void parsesHutCasStudentResponse() throws Exception {
        CasService service = new CasService(null, null);
        Method parse = CasService.class.getDeclaredMethod("parseCasResponse", String.class);
        parse.setAccessible(true);
        CasService.CasUserInfo info = (CasService.CasUserInfo) parse.invoke(service, REAL_XML);

        assertTrue(info.isSuccess());
        assertEquals("2408090202017", info.getCasUser());
        assertEquals("2408090202017", info.getAccountName());
        assertEquals("张留萱", info.getName());
        assertEquals("张留萱", info.getUserName());
        assertEquals("S02", info.getIdentityTypeCode());
        assertEquals("学生", info.getIdentityTypeName());
        assertEquals("软件工程2402", info.getOrganizationName());
        assertEquals("05_202408302402", info.getOrganizationCode());
        assertEquals("34bd4e105e7911ef483be0c7c69faecb", info.getCasUserId());
        // 兼容字段：组织名映射到部门名，组织代码映射到部门编码
        assertEquals("软件工程2402", info.getDeptName());
        assertEquals("05_202408302402", info.getDeptCode());
    }
}

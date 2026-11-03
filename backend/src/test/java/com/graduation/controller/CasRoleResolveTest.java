package com.graduation.controller;

import com.graduation.service.CasService;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 验证统一账号登录的角色判定规则：identityTypeCode=S02 为学生，其余一律为教师，
 * 仅在 CAS 未返回编码时才退回按身份名称判断。
 */
class CasRoleResolveTest {

    private final AuthController controller =
            new AuthController(null, null, null, null, null, null, null);

    private String resolve(String code, String typeName) throws Exception {
        CasService.CasUserInfo info = new CasService.CasUserInfo();
        info.setIdentityTypeCode(code);
        info.setIdentityTypeName(typeName);
        info.setAccountName("2408090202017");
        Method method = AuthController.class.getDeclaredMethod("resolveCasRole", CasService.CasUserInfo.class);
        method.setAccessible(true);
        return (String) method.invoke(controller, info);
    }

    @Test
    void s02IsStudent() throws Exception {
        assertEquals("STUDENT", resolve("S02", "学生"));
    }

    @Test
    void nonS02IsTeacherEvenIfNameSaysStudent() throws Exception {
        assertEquals("TEACHER", resolve("S01", "教职工"));
        assertEquals("TEACHER", resolve("S03", "研究生"));
        assertEquals("TEACHER", resolve("S99", null));
    }

    @Test
    void fallsBackToNameOnlyWhenCodeMissing() throws Exception {
        assertEquals("STUDENT", resolve(null, "本科生"));
        assertEquals("TEACHER", resolve("", "教师"));
        assertEquals("TEACHER", resolve(null, null));
    }
}

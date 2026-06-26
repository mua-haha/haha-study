package com.exameditor;

import org.junit.jupiter.api.*;
import org.springframework.http.*;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AuthTest extends TestBase {

    @BeforeEach
    void clean() {
        jdbc.execute("TRUNCATE TABLE answer, question_option, submission, question, exam, app_user, tenant, sys_role_permission, sys_permission, system_config CASCADE");
        jdbc.execute("INSERT INTO sys_permission (code,name,description) VALUES " +
                "('tenant:create','',''),('tenant:list','',''),('tenant:update','',''),('tenant:delete','','')," +
                "('user:create','',''),('user:list','',''),('user:update_role','','')," +
                "('exam:list_all','',''),('exam:update_any','',''),('exam:delete_any','','')," +
                "('exam:publish_any','',''),('exam:view_stats','','')," +
                "('question:list','',''),('question:create','',''),('question:update','',''),('question:delete','','')");
        jdbc.execute("INSERT INTO sys_role_permission (role_name,permission_code) VALUES " +
                "('SUPER_ADMIN','tenant:create'),('SUPER_ADMIN','tenant:list'),('SUPER_ADMIN','tenant:update'),('SUPER_ADMIN','tenant:delete')," +
                "('SUPER_ADMIN','user:create'),('SUPER_ADMIN','user:list'),('SUPER_ADMIN','user:update_role')," +
                "('SUPER_ADMIN','exam:list_all'),('SUPER_ADMIN','exam:update_any'),('SUPER_ADMIN','exam:delete_any')," +
                "('SUPER_ADMIN','exam:publish_any'),('SUPER_ADMIN','exam:view_stats')," +
                "('SUPER_ADMIN','question:list'),('SUPER_ADMIN','question:create'),('SUPER_ADMIN','question:update'),('SUPER_ADMIN','question:delete')," +
                "('TENANT_ADMIN','user:create'),('TENANT_ADMIN','user:list'),('TENANT_ADMIN','exam:view_stats')," +
                "('TENANT_ADMIN','question:list'),('TENANT_ADMIN','question:create'),('TENANT_ADMIN','question:update'),('TENANT_ADMIN','question:delete')," +
                "('USER','exam:view_stats'),('USER','question:list')");
    }

    @Test
    void test_register_login_me_changePassword() {
        var u = uid();
        var r1 = rest.postForEntity("/api/auth/register",
                Map.of("username", u, "password", "pass123456", "nickname", "TestUser"), String.class);
        assertEquals(200, r1.getStatusCode().value());
        String token = extract(r1.getBody(), "token");
        assertNotNull(token);

        var r2 = rest.postForEntity("/api/auth/login",
                Map.of("username", u, "password", "pass123456"), String.class);
        assertEquals(200, r2.getStatusCode().value());
        assertNotNull(extract(r2.getBody(), "token"));

        var r3 = rest.postForEntity("/api/auth/login",
                Map.of("username", u, "password", "wrong"), String.class);
        assertEquals(400, r3.getStatusCode().value());

        var h = bearer(token);
        var r4 = rest.exchange("/api/auth/me", HttpMethod.GET, new HttpEntity<>(h), String.class);
        assertEquals(200, r4.getStatusCode().value());

        var r5 = rest.exchange("/api/auth/password", HttpMethod.PUT,
                new HttpEntity<>(Map.of("currentPassword", "pass123456", "newPassword", "newpass666",
                        "confirmPassword", "newpass666"), h), String.class);
        assertEquals(200, r5.getStatusCode().value());

        var r6 = rest.postForEntity("/api/auth/login",
                Map.of("username", u, "password", "newpass666"), String.class);
        assertEquals(200, r6.getStatusCode().value());
    }
}

package com.exameditor;

import org.junit.jupiter.api.*;
import org.springframework.http.*;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TenantAndUserTest extends TestBase {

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
    void test_tenant_crud() {
        var h = superAdmin();
        var code = uid();

        var r1 = rest.exchange("/api/tenants", HttpMethod.POST,
                new HttpEntity<>(Map.of("name", "Tenant-" + code, "code", code), h), String.class);
        assertEquals(200, r1.getStatusCode().value());
        Long id = extractLong(r1.getBody(), "id");
        assertNotNull(id);

        var r2 = rest.exchange("/api/tenants", HttpMethod.GET, new HttpEntity<>(h), String.class);
        assertEquals(200, r2.getStatusCode().value());

        var r3 = rest.exchange("/api/tenants/" + id, HttpMethod.GET, new HttpEntity<>(h), String.class);
        assertEquals(200, r3.getStatusCode().value());

        var r4 = rest.exchange("/api/tenants/" + id, HttpMethod.PUT,
                new HttpEntity<>(Map.of("name", "Updated-" + code, "code", code), h), String.class);
        assertEquals(200, r4.getStatusCode().value());

        var u = normalUser(h);
        var r5 = rest.exchange("/api/tenants", HttpMethod.POST,
                new HttpEntity<>(Map.of("name", "X", "code", uid()), u), String.class);
        assertEquals(403, r5.getStatusCode().value());

        var r6 = rest.exchange("/api/tenants/" + id, HttpMethod.DELETE, new HttpEntity<>(h), String.class);
        assertEquals(200, r6.getStatusCode().value());
    }

    @Test
    void test_user_management() {
        var h = superAdmin();
        var ta = tenantAdmin(h);

        var r1 = rest.exchange("/api/users", HttpMethod.GET, new HttpEntity<>(h), String.class);
        assertEquals(200, r1.getStatusCode().value());

        var r2 = rest.exchange("/api/users", HttpMethod.POST,
                new HttpEntity<>(Map.of("username", uid(), "password", "pass123", "role", "USER"), ta), String.class);
        assertEquals(200, r2.getStatusCode().value());
        Long newId = extractLong(r2.getBody(), "id");
        assertNotNull(newId);

        var r3 = rest.exchange("/api/users/" + newId + "/role", HttpMethod.PUT,
                new HttpEntity<>(Map.of("role", "TENANT_ADMIN"), h), String.class);
        assertEquals(200, r3.getStatusCode().value());

        var u = normalUser(h);
        var r4 = rest.exchange("/api/users", HttpMethod.POST,
                new HttpEntity<>(Map.of("username", uid(), "password", "pass123", "role", "USER"), u), String.class);
        assertEquals(403, r4.getStatusCode().value());
    }
}

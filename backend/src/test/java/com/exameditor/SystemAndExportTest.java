package com.exameditor;

import org.junit.jupiter.api.*;
import org.springframework.http.*;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SystemAndExportTest extends TestBase {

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
    void test_roles_and_permissions() {
        var h = superAdmin();

        var r1 = rest.exchange("/api/sys/permissions", HttpMethod.GET, new HttpEntity<>(h), String.class);
        assertEquals(200, r1.getStatusCode().value());
        assertTrue(r1.getBody().contains("tenant:create"));

        var r2 = rest.exchange("/api/sys/role-permissions", HttpMethod.GET, new HttpEntity<>(h), String.class);
        assertEquals(200, r2.getStatusCode().value());

        var r3 = rest.exchange("/api/sys/role-permissions", HttpMethod.PUT,
                new HttpEntity<>(Map.of("roleName", "USER", "permissionCodes", List.of("question:list", "exam:view_stats")), h), String.class);
        assertEquals(200, r3.getStatusCode().value());
    }

    @Test
    void test_system_settings() {
        var h = superAdmin();

        var r1 = rest.exchange("/api/sys/settings", HttpMethod.GET, new HttpEntity<>(h), String.class);
        assertEquals(200, r1.getStatusCode().value());

        var r2 = rest.exchange("/api/sys/settings", HttpMethod.PUT,
                new HttpEntity<>(Map.of("siteName", "Happy Learning", "siteDescription", "Online assessment system",
                        "icp", "ICP-2024-XXXX"), h), String.class);
        assertEquals(200, r2.getStatusCode().value());

        var r3 = rest.exchange("/api/sys/settings", HttpMethod.GET, new HttpEntity<>(h), String.class);
        assertTrue(r3.getBody().contains("Happy Learning"));

        var ta = tenantAdmin(h);
        var r4 = rest.exchange("/api/sys/settings", HttpMethod.GET, new HttpEntity<>(ta), String.class);
        assertEquals(403, r4.getStatusCode().value());
    }

    @Test
    void test_csv_export() {
        var ta = tenantAdmin(superAdmin());

        var r1 = rest.exchange("/api/exams", HttpMethod.POST,
                new HttpEntity<>(Map.of("title", "Export Test", "type", "survey", "visibility", "PUBLIC",
                        "questions", List.of(Map.of("type", "single", "title", "Test Q",
                                "options", List.of(Map.of("label", "A", "text", "X"), Map.of("label", "B", "text", "Y"))))), ta), String.class);
        String json = r1.getBody();
        Long examId = extractLong(json, "id");
        Long qid = extractLong(extractQuestionJson(json, 0), "id");

        rest.exchange("/api/exams/" + examId + "/status", HttpMethod.PUT,
                new HttpEntity<>(Map.of("status", "published"), ta), String.class);

        rest.postForEntity("/api/exams/" + examId + "/submit",
                Map.of("answers", List.of(Map.of("questionId", qid, "value", "A"))), String.class);

        var r2 = rest.exchange("/api/exams/" + examId + "/export/csv",
                HttpMethod.GET, new HttpEntity<>(ta), String.class);
        assertEquals(200, r2.getStatusCode().value());
        assertTrue(r2.getBody().contains("Test Q"));
        assertTrue(r2.getBody().contains("A"));
    }

    @Test
    void test_qr_code() {
        var ta = tenantAdmin(superAdmin());
        var r1 = rest.exchange("/api/exams", HttpMethod.POST,
                new HttpEntity<>(Map.of("title", "QR Test", "type", "survey", "visibility", "PUBLIC"), ta), String.class);
        Long examId = extractLong(r1.getBody(), "id");

        var qr = rest.getForEntity("/api/exams/" + examId + "/qrcode", byte[].class);
        assertEquals(200, qr.getStatusCode().value());
        assertTrue(qr.getBody().length > 100);
    }
}

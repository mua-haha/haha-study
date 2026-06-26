package com.exameditor;

import org.junit.jupiter.api.*;
import org.springframework.http.*;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class QuestionBankTest extends TestBase {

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
    void test_crud_and_pagination() {
        var h = superAdmin();

        var r1 = rest.exchange("/api/questions", HttpMethod.POST,
                new HttpEntity<>(Map.of("type", "single", "title", "Fav programming language?",
                        "score", 5, "category", "Tech",
                        "options", List.of(Map.of("label", "A", "text", "Java"),
                                Map.of("label", "B", "text", "Python"),
                                Map.of("label", "C", "text", "Go"))), h), String.class);
        assertEquals(200, r1.getStatusCode().value());
        Long qid = extractLong(r1.getBody(), "id");

        rest.exchange("/api/questions", HttpMethod.POST,
                new HttpEntity<>(Map.of("type", "judge", "title", "Java is compiled", "score", 2, "correctAnswer", true), h), String.class);

        var r2 = rest.exchange("/api/questions?page=0&size=10", HttpMethod.GET, new HttpEntity<>(h), String.class);
        assertEquals(200, r2.getStatusCode().value());
        assertTrue(r2.getBody().contains("programming"));

        var r3 = rest.exchange("/api/questions/" + qid, HttpMethod.GET, new HttpEntity<>(h), String.class);
        assertEquals(200, r3.getStatusCode().value());

        var r4 = rest.exchange("/api/questions/" + qid, HttpMethod.PUT,
                new HttpEntity<>(Map.of("type", "single", "title", "Fav programming language? (2024)",
                        "options", List.of(Map.of("label", "A", "text", "Java"),
                                Map.of("label", "B", "text", "Rust"))), h), String.class);
        assertEquals(200, r4.getStatusCode().value());

        var r5 = rest.exchange("/api/questions/" + qid, HttpMethod.DELETE, new HttpEntity<>(h), String.class);
        assertEquals(200, r5.getStatusCode().value());
    }
}

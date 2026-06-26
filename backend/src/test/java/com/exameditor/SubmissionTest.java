package com.exameditor;

import org.junit.jupiter.api.*;
import org.springframework.http.*;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SubmissionTest extends TestBase {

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
    void test_submit_stats_and_list() {
        var ta = tenantAdmin(superAdmin());
        var questions = List.of(
            Map.of("type", "single", "title", "Q1", "required", true, "score", 5,
                    "options", List.of(Map.of("label", "A", "text", "A1"), Map.of("label", "B", "text", "A2"))),
            Map.of("type", "fill", "title", "Q2", "required", true, "score", 3)
        );

        var r1 = rest.exchange("/api/exams", HttpMethod.POST,
                new HttpEntity<>(Map.of("title", "Survey for Stats", "type", "survey", "visibility", "PUBLIC", "questions", questions), ta), String.class);
        String json = r1.getBody();
        Long examId = extractLong(json, "id");
        Long qid1 = extractLong(extractQuestionJson(json, 0), "id");
        Long qid2 = extractLong(extractQuestionJson(json, 1), "id");

        rest.exchange("/api/exams/" + examId + "/status", HttpMethod.PUT,
                new HttpEntity<>(Map.of("status", "published"), ta), String.class);

        rest.postForEntity("/api/exams/" + examId + "/submit",
                Map.of("answers", List.of(
                        Map.of("questionId", qid1, "value", "A"),
                        Map.of("questionId", qid2, "value", "Answer1")
                )), String.class);

        rest.postForEntity("/api/exams/" + examId + "/submit",
                Map.of("answers", List.of(
                        Map.of("questionId", qid1, "value", "B"),
                        Map.of("questionId", qid2, "value", "Answer2")
                )), String.class);

        var st = rest.getForEntity("/api/exams/" + examId + "/stats", String.class);
        assertEquals(200, st.getStatusCode().value());
        assertTrue(st.getBody().contains("\"submissionCount\":2"));

        var ov = rest.exchange("/api/exams/stats/overview",
                HttpMethod.GET, new HttpEntity<>(ta), String.class);
        assertEquals(200, ov.getStatusCode().value());

        var sl = rest.exchange("/api/exams/" + examId + "/submissions?page=0&size=10",
                HttpMethod.GET, new HttpEntity<>(ta), String.class);
        assertEquals(200, sl.getStatusCode().value());
    }
}

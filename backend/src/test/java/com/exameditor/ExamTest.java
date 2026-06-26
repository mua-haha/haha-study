package com.exameditor;

import org.junit.jupiter.api.*;
import org.springframework.http.*;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ExamTest extends TestBase {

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
    void test_survey_with_all_6_question_types() {
        var ta = tenantAdmin(superAdmin());
        var questions = List.of(
            Map.of("type", "single", "title", "Rate our service quality", "required", true, "score", 5,
                    "options", List.of(Map.of("label", "A", "text", "Excellent"), Map.of("label", "B", "text", "Good"),
                            Map.of("label", "C", "text", "Average"), Map.of("label", "D", "text", "Poor"))),
            Map.of("type", "multi", "title", "How did you hear about us?", "required", true, "score", 5, "maxSelect", 3,
                    "options", List.of(Map.of("label", "A", "text", "Social"), Map.of("label", "B", "text", "Friend"),
                            Map.of("label", "C", "text", "Ad"), Map.of("label", "D", "text", "Store"))),
            Map.of("type", "judge", "title", "Our support is responsive", "required", true, "score", 2, "correctAnswer", true),
            Map.of("type", "fill", "title", "Your phone number", "required", true, "score", 1),
            Map.of("type", "essay", "title", "Any suggestions?", "score", 10, "maxLength", 500),
            Map.of("type", "rank", "title", "Rank by importance", "score", 3,
                    "options", List.of(Map.of("text", "Price"), Map.of("text", "Quality"),
                            Map.of("text", "Service"), Map.of("text", "Brand")))
        );

        var r1 = rest.exchange("/api/exams", HttpMethod.POST,
                new HttpEntity<>(Map.of("title", "Customer Survey 2024", "description", "Thanks for your feedback",
                        "type", "survey", "visibility", "PUBLIC", "questions", questions), ta), String.class);
        assertEquals(200, r1.getStatusCode().value());
        assertTrue(r1.getBody().contains("Customer Survey"));
    }

    @Test
    void test_exam_type_with_scoring() {
        var ta = tenantAdmin(superAdmin());
        var questions = List.of(
            Map.of("type", "single", "title", "1+1 = ?", "required", true, "score", 10,
                    "options", List.of(Map.of("label", "A", "text", "1"), Map.of("label", "B", "text", "2"),
                            Map.of("label", "C", "text", "3"), Map.of("label", "D", "text", "4"))),
            Map.of("type", "judge", "title", "Earth is round", "required", true, "score", 5, "correctAnswer", true),
            Map.of("type", "fill", "title", "Capital of China", "required", true, "score", 5)
        );

        var r1 = rest.exchange("/api/exams", HttpMethod.POST,
                new HttpEntity<>(Map.of("title", "Employee Exam 2024", "description", "Basic test, max 20 pts",
                        "type", "exam", "visibility", "TENANT", "questions", questions), ta), String.class);
        assertEquals(200, r1.getStatusCode().value());
        assertTrue(r1.getBody().contains("exam"));
    }

    @Test
    void test_vote_type() {
        var h = superAdmin();
        var questions = List.of(
            Map.of("type", "single", "title", "Which plan do you support?",
                    "options", List.of(Map.of("label", "A", "text", "Plan A"), Map.of("label", "B", "text", "Plan B"))),
            Map.of("type", "multi", "title", "Priorities for next year", "maxSelect", 2,
                    "options", List.of(Map.of("label", "A", "text", "AI"), Map.of("label", "B", "text", "Cloud")))
        );

        var r1 = rest.exchange("/api/exams", HttpMethod.POST,
                new HttpEntity<>(Map.of("title", "Strategy Vote 2025", "description", "Vote for strategy",
                        "type", "vote", "visibility", "PUBLIC", "questions", questions), h), String.class);
        assertEquals(200, r1.getStatusCode().value());
        assertTrue(r1.getBody().contains("vote"));
    }

    @Test
    void test_assessment_type() {
        var ta = tenantAdmin(superAdmin());
        var questions = List.of(
            Map.of("type", "single", "title", "Teamwork ability", "required", true, "score", 5,
                    "options", List.of(Map.of("label", "A", "text", "Excellent"), Map.of("label", "B", "text", "Good"))),
            Map.of("type", "rank", "title", "Rank your skills",
                    "options", List.of(Map.of("text", "Communication"), Map.of("text", "Technical")))
        );

        var r1 = rest.exchange("/api/exams", HttpMethod.POST,
                new HttpEntity<>(Map.of("title", "Employee Assessment 2024", "description", "Self-assessment",
                        "type", "assessment", "visibility", "PUBLIC", "questions", questions), ta), String.class);
        assertEquals(200, r1.getStatusCode().value());
        assertTrue(r1.getBody().contains("assessment"));
    }

    @Test
    void test_registration_type() {
        var h = superAdmin();
        var questions = List.of(
            Map.of("type", "fill", "title", "Full name", "required", true),
            Map.of("type", "single", "title", "Gender", "required", true,
                    "options", List.of(Map.of("label", "A", "text", "Male"), Map.of("label", "B", "text", "Female"))),
            Map.of("type", "essay", "title", "Self intro", "maxLength", 200)
        );

        var r1 = rest.exchange("/api/exams", HttpMethod.POST,
                new HttpEntity<>(Map.of("title", "Training Registration 2024", "description", "Register here",
                        "type", "registration", "visibility", "PUBLIC", "questions", questions), h), String.class);
        assertEquals(200, r1.getStatusCode().value());
        assertTrue(r1.getBody().contains("registration"));
    }

    @Test
    void test_delete_exam() {
        var ta = tenantAdmin(superAdmin());
        var r1 = rest.exchange("/api/exams", HttpMethod.POST,
                new HttpEntity<>(Map.of("title", "ToDelete", "type", "survey"), ta), String.class);
        Long examId = extractLong(r1.getBody(), "id");

        var r2 = rest.exchange("/api/exams/" + examId, HttpMethod.DELETE, new HttpEntity<>(ta), String.class);
        assertEquals(200, r2.getStatusCode().value());

        var r3 = rest.getForEntity("/api/exams/" + examId, String.class);
        assertEquals(400, r3.getStatusCode().value());
    }

    @Test
    void test_update_exam() {
        var ta = tenantAdmin(superAdmin());
        var r1 = rest.exchange("/api/exams", HttpMethod.POST,
                new HttpEntity<>(Map.of("title", "Original", "type", "survey", "visibility", "PUBLIC"), ta), String.class);
        Long examId = extractLong(r1.getBody(), "id");

        var r2 = rest.exchange("/api/exams/" + examId, HttpMethod.PUT,
                new HttpEntity<>(Map.of("title", "Updated Title", "visibility", "TENANT",
                        "questions", List.of(Map.of("type", "single", "title", "Updated Q",
                                "options", List.of(Map.of("label", "A", "text", "New"))))), ta), String.class);
        assertEquals(200, r2.getStatusCode().value());
        assertTrue(r2.getBody().contains("Updated Title"));
    }

    @Test
    void test_visibility_private_denies_anonymous() {
        var ta = tenantAdmin(superAdmin());
        var r1 = rest.exchange("/api/exams", HttpMethod.POST,
                new HttpEntity<>(Map.of("title", "Private Survey", "visibility", "PRIVATE", "type", "survey"), ta), String.class);
        Long examId = extractLong(r1.getBody(), "id");
        rest.exchange("/api/exams/" + examId + "/status", HttpMethod.PUT,
                new HttpEntity<>(Map.of("status", "published"), ta), String.class);

        var r2 = rest.postForEntity("/api/exams/" + examId + "/submit",
                Map.of("answers", List.of()), String.class);
        assertNotEquals(200, r2.getStatusCode().value());
    }

    @Test
    void test_visibility_tenant_denies_anonymous() {
        var ta = tenantAdmin(superAdmin());
        var r1 = rest.exchange("/api/exams", HttpMethod.POST,
                new HttpEntity<>(Map.of("title", "Tenant Only", "visibility", "TENANT", "type", "survey"), ta), String.class);
        Long examId = extractLong(r1.getBody(), "id");
        rest.exchange("/api/exams/" + examId + "/status", HttpMethod.PUT,
                new HttpEntity<>(Map.of("status", "published"), ta), String.class);

        var r2 = rest.postForEntity("/api/exams/" + examId + "/submit",
                Map.of("answers", List.of()), String.class);
        assertNotEquals(200, r2.getStatusCode().value());
    }
}

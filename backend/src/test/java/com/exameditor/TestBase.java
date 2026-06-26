package com.exameditor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class TestBase {

    @Autowired
    protected TestRestTemplate rest;

    @Autowired
    protected JdbcTemplate jdbc;

    private static int seq = 0;

    protected String uid() { return "u_" + (++seq); }

    protected HttpHeaders superAdmin() {
        var u = uid();
        var r = rest.postForEntity("/api/auth/register",
                Map.of("username", u, "password", "pass123456"), String.class);
        return bearer(extract(r.getBody(), "token"));
    }

    protected HttpHeaders tenantAdmin(HttpHeaders superH) {
        var code = uid();
        rest.exchange("/api/tenants", HttpMethod.POST,
                new HttpEntity<>(Map.of("name", "T_" + code, "code", code), superH), String.class);
        var r = rest.exchange("/api/users", HttpMethod.POST,
                new HttpEntity<>(Map.of("username", "ta_" + code, "password", "pass123456", "role", "TENANT_ADMIN"), superH), String.class);
        return bearer(extract(r.getBody(), "token"));
    }

    protected HttpHeaders normalUser(HttpHeaders superH) {
        var r = rest.exchange("/api/users", HttpMethod.POST,
                new HttpEntity<>(Map.of("username", uid(), "password", "pass123456", "role", "USER"), superH), String.class);
        return bearer(extract(r.getBody(), "token"));
    }

    protected HttpHeaders bearer(String t) {
        var h = new HttpHeaders();
        if (t != null) h.setBearerAuth(t);
        return h;
    }

    protected String extract(String json, String key) {
        if (json == null) return null;
        var q = "\"" + key + "\":\"";
        int s = json.indexOf(q);
        if (s >= 0) {
            s += q.length();
            int e = json.indexOf("\"", s);
            if (e >= 0) return json.substring(s, e);
        }
        var qn = "\"" + key + "\":";
        s = json.indexOf(qn);
        if (s >= 0) {
            s += qn.length();
            var sb = new StringBuilder();
            for (int i = s; i < json.length(); i++) {
                char c = json.charAt(i);
                if (c >= '0' && c <= '9') sb.append(c);
                else break;
            }
            return sb.length() > 0 ? sb.toString() : null;
        }
        return null;
    }

    protected Long extractLong(String json, String key) {
        var v = extract(json, key);
        return v != null ? Long.parseLong(v) : null;
    }

    protected String extractQuestionJson(String examJson, int index) {
        var qk = "\"questions\":[";
        int s = examJson.indexOf(qk);
        if (s < 0) return null;
        s += qk.length();
        int depth = 0, found = 0, start = -1;
        for (int i = s; i < examJson.length(); i++) {
            char c = examJson.charAt(i);
            if (c == '{') {
                if (depth == 0 && found == index) start = i;
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0 && start >= 0 && found == index)
                    return examJson.substring(start, i + 1);
            }
            if (c == '{' && depth == 1) {
                if (found != index) start = -1;
                found++;
            }
        }
        return null;
    }
}

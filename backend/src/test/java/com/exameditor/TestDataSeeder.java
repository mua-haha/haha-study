package com.exameditor;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Standalone test data seeder.
 * 初始化中文测试数据：租户、用户、问卷（覆盖全部题型）
 * Run with: mvn test -Dtest=TestDataSeeder -Dmaven.compiler.encoding=UTF-8
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TestDataSeeder {

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void seedAllData() {
        System.out.println("=== 清空数据库 ===");
        jdbc.execute("TRUNCATE TABLE answer, question_option, submission, question, exam, app_user, tenant, sys_role_permission, sys_permission, system_config CASCADE");

        System.out.println("=== 初始化权限和角色 ===");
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

        int ok = 0;

        System.out.println("=== 创建超级管理员 ===");
        var reg = rest.postForEntity("/api/auth/register",
                Map.of("username", "seeder", "password", "seed123456"), String.class);
        assertEquals(200, reg.getStatusCode().value());
        var ids = jdbc.queryForList("SELECT id FROM app_user WHERE username='seeder'");
        assertEquals(1, ids.size());
        jdbc.execute("UPDATE app_user SET role='SUPER_ADMIN' WHERE username='seeder'");
        var login = rest.postForEntity("/api/auth/login",
                Map.of("username", "seeder", "password", "seed123456"), String.class);
        var token = extract(login.getBody(), "token");
        assertNotNull(token);
        HttpHeaders h = bearer(token);
        System.out.println("  OK  超级管理员 seeder/seed123456");
        ok++;

        System.out.println("=== 创建租户 ===");
        var tenants = List.of(
                Map.of("name", "星辰科技有限公司", "code", "xingchen"),
                Map.of("name", "华夏教育集团", "code", "huaxia"),
                Map.of("name", "云端网络技术有限公司", "code", "yunduan")
        );
        var tenantIds = new java.util.ArrayList<Long>();
        for (var t : tenants) {
            var r = rest.exchange("/api/tenants", HttpMethod.POST, new HttpEntity<>(t, h), String.class);
            assertEquals(200, r.getStatusCode().value());
            Long id = extractLong(r.getBody(), "id");
            tenantIds.add(id);
            System.out.println("  OK  租户 " + t.get("name") + " -> id=" + id);
            ok++;
        }

        System.out.println("=== 创建用户 ===");
        var users = List.of(
                Map.of("username", "admin", "password", "admin123", "role", "SUPER_ADMIN", "nickname", "系统管理员"),
                Map.of("username", "zhangsan", "password", "pass123", "role", "TENANT_ADMIN", "nickname", "张三", "tenantId", tenantIds.get(0)),
                Map.of("username", "lisi", "password", "pass123", "role", "TENANT_ADMIN", "nickname", "李四", "tenantId", tenantIds.get(1)),
                Map.of("username", "wangwu", "password", "pass123", "role", "USER", "nickname", "王五", "tenantId", tenantIds.get(0)),
                Map.of("username", "zhaoliu", "password", "pass123", "role", "USER", "nickname", "赵六", "tenantId", tenantIds.get(0)),
                Map.of("username", "sunqi", "password", "pass123", "role", "USER", "nickname", "孙七", "tenantId", tenantIds.get(1)),
                Map.of("username", "zhouba", "password", "pass123", "role", "USER", "nickname", "周八")
        );
        for (var u : users) {
            var r = rest.exchange("/api/users", HttpMethod.POST, new HttpEntity<>(u, h), String.class);
            assertEquals(200, r.getStatusCode().value(), "创建用户失败: " + u.get("username"));
            System.out.println("  OK  用户 " + u.get("username") + " (" + u.get("nickname") + ")");
            ok++;
        }

        System.out.println("=== 创建问卷 ===");

        // --- 问卷1: 员工满意度调查 (survey, 全部题型) ---
        var q1 = rest.exchange("/api/exams", HttpMethod.POST, new HttpEntity<>(Map.of(
                "title", "2025年度员工满意度调查",
                "description", "为了营造更好的工作环境，诚邀您参与本次匿名满意度调查，预计耗时5分钟。",
                "type", "survey", "visibility", "PUBLIC",
                "questions", List.of(
                        Map.of("type", "single", "title", "您对目前的工作环境满意吗？", "required", true, "score", 5,
                                "options", List.of(
                                        Map.of("label", "A", "text", "非常满意"),
                                        Map.of("label", "B", "text", "比较满意"),
                                        Map.of("label", "C", "text", "一般"),
                                        Map.of("label", "D", "text", "不满意"))),
                        Map.of("type", "multi", "title", "您认为公司在以下哪些方面需要改进？（最多选3项）", "required", true, "score", 10, "maxSelect", 3,
                                "options", List.of(
                                        Map.of("label", "A", "text", "薪资待遇"),
                                        Map.of("label", "B", "text", "晋升机制"),
                                        Map.of("label", "C", "text", "培训学习"),
                                        Map.of("label", "D", "text", "团队氛围"),
                                        Map.of("label", "E", "text", "工作强度"),
                                        Map.of("label", "F", "text", "管理方式"))),
                        Map.of("type", "judge", "title", "我愿意向朋友推荐本公司作为理想的工作场所", "required", true, "score", 5, "correctAnswer", true),
                        Map.of("type", "fill", "title", "您在公司工作了多少年？（请填写数字，如：3）", "required", true, "score", 2),
                        Map.of("type", "essay", "title", "您对公司有什么建议或意见？", "score", 10, "maxLength", 2000),
                        Map.of("type", "rank", "title", "请按重要性排序以下福利项目", "required", true, "score", 8,
                                "options", List.of(
                                        Map.of("text", "年终奖金"),
                                        Map.of("text", "带薪年假"),
                                        Map.of("text", "弹性工作时间"),
                                        Map.of("text", "补充医疗保险")))
                )), h), String.class);
        assertEquals(200, q1.getStatusCode().value());
        System.out.println("  OK  问卷: 2025年度员工满意度调查");
        ok++;

        // --- 问卷2: Java基础笔试 (exam, 带评分) ---
        var q2 = rest.exchange("/api/exams", HttpMethod.POST, new HttpEntity<>(Map.of(
                "title", "Java基础能力测试",
                "description", "共5题，满分50分，限时30分钟。",
                "type", "exam", "visibility", "PUBLIC",
                "questions", List.of(
                        Map.of("type", "single", "title", "以下哪个不是Java的基本数据类型？", "required", true, "score", 10,
                                "options", List.of(
                                        Map.of("label", "A", "text", "int"),
                                        Map.of("label", "B", "text", "String"),
                                        Map.of("label", "C", "text", "boolean"),
                                        Map.of("label", "D", "text", "double"))),
                        Map.of("type", "multi", "title", "以下哪些是面向对象的特征？（多选）", "required", true, "score", 10, "maxSelect", 3,
                                "options", List.of(
                                        Map.of("label", "A", "text", "封装"),
                                        Map.of("label", "B", "text", "继承"),
                                        Map.of("label", "C", "text", "多态"),
                                        Map.of("label", "D", "text", "递归"))),
                        Map.of("type", "judge", "title", "Java支持多继承", "required", true, "score", 10, "correctAnswer", false),
                        Map.of("type", "fill", "title", "Java中定义常量的关键字是什么？", "required", true, "score", 10),
                        Map.of("type", "essay", "title", "简述ArrayList和LinkedList的区别", "score", 10, "maxLength", 1000))
        ), h), String.class);
        assertEquals(200, q2.getStatusCode().value());
        System.out.println("  OK  问卷: Java基础能力测试");
        ok++;

        // --- 问卷3: 团建活动投票 (vote) ---
        var q3 = rest.exchange("/api/exams", HttpMethod.POST, new HttpEntity<>(Map.of(
                "title", "2025年春季团建活动投票",
                "description", "请大家投票选择本次团建活动方案，每人限投一票。",
                "type", "vote", "visibility", "PUBLIC",
                "questions", List.of(
                        Map.of("type", "single", "title", "您最希望参加哪种类型的团建活动？",
                                "options", List.of(
                                        Map.of("label", "A", "text", "户外拓展（登山、徒步）"),
                                        Map.of("label", "B", "text", "室内桌游（剧本杀、狼人杀）"),
                                        Map.of("label", "C", "text", "聚餐K歌"),
                                        Map.of("label", "D", "text", "短途旅游（周边景点）"))),
                        Map.of("type", "multi", "title", "您可以参加的时间段（可多选）", "maxSelect", 3,
                                "options", List.of(
                                        Map.of("label", "A", "text", "3月第一个周末"),
                                        Map.of("label", "B", "text", "3月第二个周末"),
                                        Map.of("label", "C", "text", "3月第三个周末"),
                                        Map.of("label", "D", "text", "4月第一个周末")))
                )), h), String.class);
        assertEquals(200, q3.getStatusCode().value());
        System.out.println("  OK  问卷: 2025年春季团建活动投票");
        ok++;

        // --- 问卷4: 季度绩效自评 (assessment) ---
        var q4 = rest.exchange("/api/exams", HttpMethod.POST, new HttpEntity<>(Map.of(
                "title", "2025年Q1季度绩效自评",
                "description", "请如实填写本季度的绩效自评，将作为季度考核的重要参考。",
                "type", "assessment", "visibility", "PRIVATE",
                "questions", List.of(
                        Map.of("type", "single", "title", "本季度OKR完成情况", "required", true, "score", 10,
                                "options", List.of(
                                        Map.of("label", "A", "text", "超额完成"),
                                        Map.of("label", "B", "text", "全部完成"),
                                        Map.of("label", "C", "text", "大部分完成"),
                                        Map.of("label", "D", "text", "部分完成"))),
                        Map.of("type", "rank", "title", "请对以下能力项进行排序（1为最强）", "required", true, "score", 10,
                                "options", List.of(
                                        Map.of("text", "业务能力"),
                                        Map.of("text", "沟通协作"),
                                        Map.of("text", "创新思维"),
                                        Map.of("text", "执行力"))),
                        Map.of("type", "judge", "title", "我按时完成了本季度的所有任务", "required", true, "score", 5, "correctAnswer", true),
                        Map.of("type", "essay", "title", "本季度主要业绩与亮点", "score", 20, "maxLength", 2000),
                        Map.of("type", "essay", "title", "存在的不足与改进计划", "score", 15, "maxLength", 2000))
        ), h), String.class);
        assertEquals(200, q4.getStatusCode().value());
        System.out.println("  OK  问卷: 2025年Q1季度绩效自评");
        ok++;

        // --- 问卷5: 新员工入职登记 (registration) ---
        var q5 = rest.exchange("/api/exams", HttpMethod.POST, new HttpEntity<>(Map.of(
                "title", "新员工入职信息登记",
                "description", "欢迎加入公司！请填写以下信息用于入职手续办理。",
                "type", "registration", "visibility", "PUBLIC",
                "questions", List.of(
                        Map.of("type", "fill", "title", "姓名", "required", true, "score", 1),
                        Map.of("type", "single", "title", "性别", "required", true,
                                "options", List.of(
                                        Map.of("label", "A", "text", "男"),
                                        Map.of("label", "B", "text", "女"),
                                        Map.of("label", "C", "text", "不愿透露"))),
                        Map.of("type", "fill", "title", "手机号码", "required", true, "score", 1),
                        Map.of("type", "fill", "title", "电子邮箱", "required", true, "score", 1),
                        Map.of("type", "single", "title", "最高学历", "required", true,
                                "options", List.of(
                                        Map.of("label", "A", "text", "高中/中专"),
                                        Map.of("label", "B", "text", "大专"),
                                        Map.of("label", "C", "text", "本科"),
                                        Map.of("label", "D", "text", "硕士及以上"))),
                        Map.of("type", "multi", "title", "掌握的技术栈（可多选）", "maxSelect", 5,
                                "options", List.of(
                                        Map.of("label", "A", "text", "Java"),
                                        Map.of("label", "B", "text", "前端开发"),
                                        Map.of("label", "C", "text", "Python"),
                                        Map.of("label", "D", "text", "数据库"),
                                        Map.of("label", "E", "text", "运维部署"),
                                        Map.of("label", "F", "text", "产品设计"))),
                        Map.of("type", "essay", "title", "简短自我介绍", "maxLength", 1000))
        ), h), String.class);
        assertEquals(200, q5.getStatusCode().value());
        System.out.println("  OK  问卷: 新员工入职信息登记");
        ok++;

        System.out.println("\n=== 数据初始化完成 ===");
        System.out.println("  成功创建: " + ok + " 条记录");
        System.out.println("");
        System.out.println("  租户 3 个: 星辰科技 / 华夏教育 / 云端网络");
        System.out.println("  用户 8 个:");
        System.out.println("    admin / admin123          - 超级管理员");
        System.out.println("    zhangsan / pass123        - 星辰科技 租户管理员");
        System.out.println("    lisi / pass123            - 华夏教育 租户管理员");
        System.out.println("    wangwu / pass123          - 星辰科技 普通用户");
        System.out.println("    zhaoliu / pass123         - 星辰科技 普通用户");
        System.out.println("    sunqi / pass123           - 华夏教育 普通用户");
        System.out.println("    zhouba / pass123          - 无租户 普通用户");
        System.out.println("  问卷 5 份:");
        System.out.println("    1. 2025年度员工满意度调查     (survey, 6题型全覆盖)");
        System.out.println("    2. Java基础能力测试           (exam, 带评分)");
        System.out.println("    3. 春季团建活动投票           (vote)");
        System.out.println("    4. Q1季度绩效自评            (assessment)");
        System.out.println("    5. 新员工入职信息登记         (registration)");

        assertTrue(ok > 0);
    }

    private HttpHeaders bearer(String t) {
        var h = new HttpHeaders();
        if (t != null) h.setBearerAuth(t);
        return h;
    }

    private String extract(String json, String key) {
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

    private Long extractLong(String json, String key) {
        var v = extract(json, key);
        return v != null ? Long.parseLong(v) : null;
    }
}

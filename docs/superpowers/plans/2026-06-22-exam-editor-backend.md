# Exam Editor Backend Plan v2 (with User Roles)

**Goal:** Spring Boot REST API for exam CRUD, answer submission, file upload, QR sharing, and user management.

**Database:** PostgreSQL 10.108.6.59 (dev/prod same instance)

---

## Tech Stack

| Component | Choice |
|-----------|--------|
| Language | Java 21 |
| Framework | Spring Boot 3.2+ |
| Build | Maven (need to install via choco or use mvnw) |
| ORM | Spring Data JPA + Hibernate |
| Database | PostgreSQL |
| Auth | Spring Security + JWT (jjwt) |
| QR Code | zxing |
| File Upload | Local storage → `backend/uploads/` |

---

## Data Model

### User Table (新增)
```sql
CREATE TABLE app_user (
    id         BIGSERIAL PRIMARY KEY,
    username   VARCHAR(50) UNIQUE NOT NULL,
    password   VARCHAR(255) NOT NULL,   -- BCrypt hashed
    nickname   VARCHAR(100),
    role       VARCHAR(20) NOT NULL DEFAULT 'USER',  -- ADMIN, USER
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);
```

### Exam Table (新增 creator_id)
```sql
CREATE TABLE exam (
    id          BIGSERIAL PRIMARY KEY,
    creator_id  BIGINT NOT NULL REFERENCES app_user(id),
    title       VARCHAR(255) NOT NULL,
    description TEXT,
    status      VARCHAR(20) NOT NULL DEFAULT 'draft',  -- draft, published, closed
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW()
);
```

其余表（question, question_option, submission, answer）与 v1 相同。

---

## Role-Based Access Control

| Action | ADMIN | USER (creator) | Anonymous |
|--------|-------|----------------|-----------|
| POST /api/auth/register | - | - | ✅ |
| POST /api/auth/login | - | - | ✅ |
| GET/POST/DELETE /api/exams | ✅ all | ✅ own only | ❌ |
| PUT /api/exams/{id} | ✅ all | ✅ own only | ❌ |
| PATCH /api/exams/{id}/status | ✅ all | ✅ own only | ❌ |
| GET /api/exams/{id} (published) | ✅ | ✅ | ✅ (if published) |
| POST /api/exams/{id}/submit | ✅ | ✅ | ✅ (if published) |
| POST /api/files/upload | ✅ | ✅ | ❌ |
| GET /api/files/{filename} | ✅ | ✅ | ✅ (public) |

---

## API Endpoints

### Auth
```
POST /api/auth/register   { username, password, nickname? } → JWT
POST /api/auth/login      { username, password } → JWT
GET  /api/auth/me         → current user info (需要 Authorization header)
```

### Exam CRUD (需要 JWT)
```
GET    /api/exams                   查询列表 (query: status, page, size)
POST   /api/exams                   创建 (body: { title, description })
GET    /api/exams/{id}              详情 (含题目)
PUT    /api/exams/{id}              更新 (含题目)
DELETE /api/exams/{id}              删除
PATCH  /api/exams/{id}/status       { "status": "published" | "closed" }
```

### Submission (公开, published 状态的问卷可作答)
```
POST /api/exams/{id}/submit         { answers: [{ questionId, value }] }
GET  /api/submissions/{id}          作答详情
```

### Share & QR (需要 JWT)
```
GET  /api/exams/{id}/share-link     → { "url": "http://..." }
GET  /api/exams/{id}/qrcode         → PNG image
```

### Statistics (需要 JWT)
```
GET  /api/exams/{id}/stats          → { submissionCount, questionStats[...] }
```

### File Upload (需要 JWT)
```
POST /api/files/upload              multipart file → { "url": "/api/files/xxx.png" }
GET  /api/files/{filename}          静态文件
```

---

## Implementation Plan (7 Chunks)

### Chunk 1: Environment Setup
1. Install Maven (choco install maven / 手动下载)
2. Create Maven project via `mvn archetype:generate` or Spring Initializr
3. Configure `pom.xml` with all dependencies
4. Create `application.yml` + `application-dev.yml` (PG connection)

### Chunk 2: Security & Auth
1. `SecurityConfig.java` — Spring Security + JWT filter
2. `JwtUtil.java` — generate/validate JWT
3. `UserDetailsServiceImpl.java` — load user from DB
4. `AuthController.java` — register/login/me
5. `User.java` entity + `UserRepository.java`
6. `JwtAuthenticationFilter.java` — extract token from header

### Chunk 3: JPA Entities & Repositories
1. `Exam.java`, `Question.java`, `Option.java`, `Submission.java`, `Answer.java`
2. All repositories: `ExamRepository`, `QuestionRepository`, `OptionRepository`, `SubmissionRepository`, `AnswerRepository`

### Chunk 4: DTO & Service
1. DTOs: `ExamDTO`, `QuestionDTO`, `SubmitDTO`, `LoginDTO`, `RegisterDTO`
2. `ExamService.java` — CRUD + RBAC (only creator/admin can modify)
3. `SubmissionService.java` — submit + stats
4. `FileService.java` — upload + serve
5. `QrCodeService.java` — zxing QR generation

### Chunk 5: Controllers
1. `ExamController.java`
2. `SubmissionController.java`
3. `FileController.java`
4. `ShareController.java`

### Chunk 6: Database Init
1. Connect to 10.108.6.59:5432
2. Create database `exam_editor`
3. `spring.jpa.hibernate.ddl-auto=update` 自动建表
4. (Optional) Insert admin seed data via data.sql

### Chunk 7: Build & Test
1. `mvn clean package -DskipTests`
2. `mvn spring-boot:run`
3. Test: register → login → create exam → add questions → publish → submit → stats → QR

---

## Key Design Decisions

1. **JWT** stored in client localStorage, passed via `Authorization: Bearer <token>`
2. **Password** BCrypt hashed
3. **RBAC** done at service layer (not method-security) for simplicity
4. **Exam access**: only published exams can be viewed/submitted by anonymous
5. **DDL auto-update** for dev speed, Flyway/liquibase can be added later for prod
6. **Page params**: pagination ready, default page=0 size=20

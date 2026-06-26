# Haha Study - 快乐学习管理平台

全栈问卷/考试/投票/测评/报名管理系统，支持可视化拖拽编辑器、多租户、RBAC 权限、数据字典、操作日志等企业级功能。

## 技术栈

| 层级 | 技术 |
|------|------|
| **前端** | React 18 + TypeScript + Vite + Ant Design 5 + @dnd-kit |
| **后端** | Java 21 + Spring Boot 3.2 + Spring Security + JWT |
| **数据库** | PostgreSQL |
| **构建** | Maven 3.6 + npm |

## 功能特性

### 问卷管理
- 5 种问卷类型：问卷、考试、投票、测评、报名
- 6 种题型：单选、多选、判断、填空、简答、排序
- 可视化拖拽编辑器（三栏布局：题型面板 + 画布 + 编辑器）
- 实时预览、自动保存（30秒间隔）
- 问卷复制、截止时间设置、可见性控制（公开/租户/私有）
- 从题库导入、从已有问卷导入
- 条件显示逻辑（根据前序题目答案动态显示/隐藏）
- 跳题逻辑（选项可指定跳转目标题目）

### 题库管理
- 题库 CRUD、CSV 批量导入
- 分类筛选、标题搜索、类型 Tab 过滤
- 支持从题库拖拽添加到问卷

### 数据统计
- 每份问卷的提交统计（单题答案分布）
- CSV 导出、PDF 导出（打印友好）
- 统计概览页面（总览所有问卷）

### 多租户架构
- 三级租户隔离：超级管理员 → 租户管理员 → 普通用户
- 问卷三级可见性：公开、租户内、私有
- 租户启用/禁用控制

### 权限管理（RBAC）
- 3 个角色：超级管理员、租户管理员、普通用户
- 16 项细粒度权限（用户管理、租户管理、问卷操作等）
- 可视化角色权限分配（Transfer 组件拖拽）

### 数据字典
- 超级管理员可配置字典项（性别、学历、行业、职业等）
- 问卷编辑器预设模板从字典表动态加载
- 支持按分类管理、启用/禁用

### 消息通知
- 站内消息系统（问卷发布、提交通知等）
- 消息管理页面（搜索、筛选、已读/未读、批量操作）
- 头部通知铃铛（实时未读计数）

### 系统管理
- 用户管理（搜索、角色分配、密码重置、启用/禁用）
- 租户管理（启用/禁用、用户计数）
- 操作日志（记录所有关键操作）
- 登录日志
- 系统设置

### 其他功能
- 问卷分享（链接 + 二维码）
- 匿名提交支持
- 提交限流（3 秒冷却）
- 文件上传（类型白名单、大小限制）
- 个人信息编辑、头像上传、密码修改

## 界面预览

| 仪表盘 | 问卷编辑器 | 题库管理 |
|--------|-----------|---------|
| ![dashboard](docs/dashboard.png) | ![editor](docs/editor.png) | ![questions](docs/questions.png) |

## 项目结构

```
haha-study/
├── frontend/                # 前端项目
│   ├── src/
│   │   ├── api/            # API 封装
│   │   ├── components/     # 通用组件
│   │   │   ├── QuestionEditor/  # 题目编辑器组件
│   │   │   ├── QuestionPalette/ # 题型面板
│   │   │   └── MainLayout.tsx   # 主布局
│   │   ├── pages/          # 页面组件
│   │   ├── store/          # 状态管理（Context + Reducer）
│   │   └── types/          # TypeScript 类型
│   └── package.json
├── backend/                 # 后端项目
│   ├── src/main/java/com/exameditor/
│   │   ├── config/         # 配置（Security、JWT、CORS）
│   │   ├── controller/     # REST 控制器
│   │   ├── dto/            # 数据传输对象
│   │   ├── model/          # JPA 实体
│   │   ├── repository/     # 数据访问层
│   │   └── service/        # 业务逻辑层
│   └── pom.xml
└── README.md
```

## 快速开始

### 环境要求

- Java 21+
- Node.js 18+
- PostgreSQL 14+
- Maven 3.6+

### 1. 数据库

```sql
CREATE DATABASE haha_study;
```

### 2. 启动后端

```bash
cd backend

# 配置环境变量（可选，有默认值）
export DB_URL=jdbc:postgresql://localhost:5432/haha_study
export DB_USERNAME=postgres
export DB_PASSWORD=your_password
export JWT_SECRET=your-secret-key

# 编译运行
mvn spring-boot:run
```

后端启动在 `http://localhost:8080`

### 3. 启动前端

```bash
cd frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev
```

前端启动在 `http://localhost:5173`

### 4. 默认账号

| 用户名 | 密码 | 角色 |
|--------|------|------|
| admin | admin123 | 超级管理员 |

## 环境变量

### 后端

| 变量 | 说明 | 默认值 |
|------|------|--------|
| `DB_URL` | 数据库连接 | `jdbc:postgresql://localhost:5432/haha_study` |
| `DB_USERNAME` | 数据库用户 | `postgres` |
| `DB_PASSWORD` | 数据库密码 | `root@1234` |
| `JWT_SECRET` | JWT 密钥 | `haha-study-secret-key...` |
| `JWT_EXPIRATION` | JWT 过期时间(ms) | `86400000` |
| `UPLOAD_DIR` | 文件上传目录 | `./uploads` |
| `CORS_ORIGINS` | 允许的跨域来源 | `http://localhost:5173` |

### 前端

| 变量 | 说明 | 默认值 |
|------|------|--------|
| `VITE_API_BASE_URL` | API 地址 | `http://localhost:8080/api` |

## API 概览

| 模块 | 端点 | 说明 |
|------|------|------|
| 认证 | `POST /api/auth/login` | 登录 |
| 认证 | `POST /api/auth/register` | 注册 |
| 认证 | `GET /api/auth/me` | 当前用户 |
| 问卷 | `GET /api/exams` | 问卷列表 |
| 问卷 | `POST /api/exams` | 创建问卷 |
| 问卷 | `PUT /api/exams/{id}` | 更新问卷 |
| 问卷 | `PUT /api/exams/{id}/status` | 发布/下架 |
| 问卷 | `POST /api/exams/{id}/copy` | 复制问卷 |
| 提交 | `POST /api/exams/{id}/submit` | 提交答案 |
| 统计 | `GET /api/exams/{id}/stats` | 问卷统计 |
| 题库 | `GET /api/questions` | 题库列表 |
| 题库 | `POST /api/questions/import` | CSV 导入 |
| 用户 | `GET /api/users/search` | 用户搜索 |
| 租户 | `GET /api/tenants` | 租户列表 |
| 字典 | `GET /api/sys/dictionaries` | 数据字典 |
| 消息 | `GET /api/messages` | 消息列表 |
| 日志 | `GET /api/sys/operations` | 操作日志 |

## 贡献

欢迎提交 Issue 和 Pull Request。

1. Fork 本仓库
2. 创建特性分支 (`git checkout -b feature/xxx`)
3. 提交更改 (`git commit -m 'Add xxx'`)
4. 推送到分支 (`git push origin feature/xxx`)
5. 创建 Pull Request

## 许可证

[MIT](LICENSE)

# API Swagger Demo Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Chạy riêng profile `api` để dùng backend thật và Swagger có nút đăng nhập demo theo vai trò.

**Architecture:** Giữ `api-review` riêng, không cần database và trả 501. `api` phục vụ Swagger; nút demo chọn tài khoản đã được người vận hành cấu hình, phát hành token qua `TokenLifecycleService`, không tự tạo tài khoản hoặc gán thêm quyền.

**Tech Stack:** Spring Boot, Spring Security, springdoc, JavaScript.

**Spec:** Yêu cầu đã duyệt trong phiên làm việc; BR02 và UC-TK-02 tiếp tục chi phối tài khoản, trạng thái và quyền thực tế.

## Global Constraints

- Cùng tính năng demo khi chạy local hoặc triển khai, không thêm cờ môi trường.
- Demo công khai cho phép khách truy cập sử dụng quyền thật của tài khoản đã cấu hình.
- Không tự tạo manager, không chọn tùy ý tài khoản theo ID từ request.
- Token chỉ giữ trong bộ nhớ trình duyệt; không thay thế kiểm tra role, ownership hoặc token family.
- Không commit thay đổi nếu chưa được yêu cầu.

## Review Focus

- Thiếu cấu hình demo: không chọn một tài khoản thật ngẫu nhiên.
- Tài khoản bị khóa hoặc không còn role được chọn: không phát hành token.
- Chuyển role thất bại: không để Swagger tiếp tục dùng token cũ.
- Đường dẫn có context path: script và request vẫn cùng backend.
- Chỉ `api-review`: không khởi tạo dịch vụ demo cần database.

## Task 1: Swagger trong profile api

**Files:** `application-api.properties`, `ApiSecurityConfiguration.java`, `ApiDocumentationConfiguration.java`, `ApiSecurityContextTest.java`.

- [x] Thêm test `api` phục vụ OpenAPI và Swagger nhưng vẫn chặn route ngoài allowlist.
- [x] Chạy test và xác nhận thất bại trước thay đổi.
- [x] Bật springdoc trong `api`, chia sẻ metadata role/bearer giữa hai profile, giữ thông tin 501 chỉ ở review.
- [x] Chạy lại test và kiểm tra review không thay đổi.

## Task 2: Demo login bằng tài khoản được cấu hình

**Files:** `DemoLoginProperties.java`, `DemoLoginService.java`, `DemoLoginController.java`, `DemoSwaggerIndexTransformer.java`, `static/swagger-demo.js`, `static/swagger-demo.css`, các test tương ứng.

**Interfaces:** `GET /api/v1/demo/roles` trả danh sách role đã cấu hình; `POST /api/v1/demo/session/{role}` trả `LoginTokens`. Cấu hình `app.demo.accounts.<ROLE>=<UUID>` ánh xạ tài khoản hiện có.

- [x] Thêm test thiếu mapping, sai role, locked, phát hành token đúng account; test HTTP và metadata công khai.
- [x] Chạy test đỏ rồi triển khai service có transaction, khóa account trước khi kiểm tra và gọi `TokenLifecycleService.issue`.
- [x] Thêm toolbar vào Swagger sẵn có bằng index transformer; không sao chép Swagger UI.
- [x] Toolbar gọi demo login, tự `preauthorizeApiKey("bearerAuth", token)`, hỗ trợ đăng xuất và thông báo lỗi tiếng Việt.
- [x] Kiểm tra JavaScript với stub DOM/Swagger và test HTTP các tài nguyên Swagger.

## Task 3: Tài liệu và xác minh

**Files:** `backend/README.md`, `backend/ARCHITECTURE.md`, `backend/AGENTS.md`, `backend/AUTHENTICATION.md`, tài liệu BR02/UC-TK-02.

- [x] Ghi cách chạy một profile và cấu hình demo account; nói rõ request ghi database thật.
- [x] Đồng bộ ghi chú chế độ demo với tài liệu nghiệp vụ.
- [x] Chạy `just backend-format`, `just backend-check`, `./mvnw -B -ntp -pl backend -am -Papi-review verify`, kiểm tra định dạng tài liệu/JS.
- [x] Báo kết quả thực tế và giới hạn: DB-free tests không chứng minh toàn bộ hành trình trên database thật.

## Kết quả xác minh

- `just backend-check`: 460 Java tests và 5 JavaScript tests thành công; PMD và Spotless thành công.
- `api-review verify`: 14 contract integration tests thành công, vẫn chạy riêng không cần database.
- Typecheck, ESLint cho JavaScript thay đổi và Prettier cho tài liệu/JS/CSS thành công.
- Review độc lập phát hiện hai lỗi đã sửa và có regression tests: toolbar bị tạo lại khi Swagger tải lại specification; demo login cần dùng chung giới hạn IP của `LOGIN`.
- Chưa xác minh trên trình duyệt thật, PostgreSQL thật hoặc reverse proxy triển khai; chưa thêm test cho tình huống revoke thất bại rồi thử lại.

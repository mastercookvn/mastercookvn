#import "@preview/sicons:16.0.0": sicon as brand-icon

#let sicon(slug: "", size: 1em) = box(
  baseline: 25%,
  brand-icon(slug: slug, size: size * 1.35),
)

= Xây dựng và triển khai ứng dụng

== Tổng quan công nghệ

Ứng dụng được xây dựng theo mô hình giao diện web giao tiếp với máy chủ thông
qua API. Các công nghệ chính được lựa chọn theo vai trò trong hệ thống:

=== Giao diện

- #sicon(slug: "nextdotjs", size: 1em) *Next.js* và #sicon(
    slug: "react",
    size: 1em,
  ) *React:* xây dựng giao diện đặt tiệc cho khách hàng và khu vực làm việc cho
  nhân viên. Next.js tổ chức các trang và hỗ trợ kết xuất phía máy chủ @nextjs;
  React xây dựng giao diện từ các thành phần có thể tái sử dụng @react.
- #sicon(slug: "typescript", size: 1em) *TypeScript:* bổ sung kiểu dữ liệu cho
  mã giao diện, giúp phát hiện lỗi trong quá trình phát triển @typescript.
- #sicon(slug: "tailwindcss", size: 1em) *Tailwind CSS:* hỗ trợ xây dựng và duy
  trì kiểu trình bày giao diện @tailwindcss.
- #sicon(slug: "reacthookform") *React Hook Form* và #sicon(slug: "zod") *Zod:*
  quản lý trạng thái biểu mẫu và kiểm tra dữ liệu đầu vào trên giao diện
  @react-hook-form @zod.

=== Máy chủ và dữ liệu

- *Java* và #sicon(slug: "springboot", size: 1em) *Spring Boot:* xây dựng ứng
  dụng máy chủ. Spring Web MVC cung cấp API HTTP; Spring Security hỗ trợ xác
  thực và phân quyền; Spring Data JPA hỗ trợ truy cập dữ liệu quan hệ @spring.
- #sicon(slug: "postgresql", size: 1em) *PostgreSQL:* lưu trữ dữ liệu quan hệ
  của hệ thống @postgresql.
- #sicon(slug: "flyway", size: 1em) *Flyway:* quản lý các phiên bản thay đổi cấu
  trúc cơ sở dữ liệu @flyway.
- #sicon(slug: "openapiinitiative") *springdoc-openapi:* tạo tài liệu OpenAPI
  cho các điểm truy cập API @springdoc.
- *RustFS:* cung cấp kho lưu trữ tương thích S3 trong môi trường phát triển
  @rustfs.

=== Công cụ phát triển và kiểm thử

- #sicon(slug: "apachemaven", size: 1em) *Maven* và #sicon(
    slug: "pnpm",
    size: 1em,
  ) *pnpm:* lần lượt quản lý thư viện và quy trình xây dựng của máy chủ và giao
  diện @maven @pnpm.
- #sicon(slug: "docker", size: 1em) *Docker Compose:* khởi chạy PostgreSQL và
  RustFS trong môi trường phát triển; giao diện và máy chủ chạy riêng @docker.
- #sicon(slug: "vitest", size: 1em) *Vitest* và #sicon(slug: "junit5") *JUnit:*
  hỗ trợ kiểm thử tương ứng cho mã giao diện và máy chủ @vitest @junit.

== Sơ đồ thành phần

… Bổ sung sơ đồ và mô tả quan hệ giữa giao diện, API nghiệp vụ, cơ sở dữ liệu,
kho tệp và dịch vụ thanh toán.

== Sơ đồ triển khai

… Bổ sung môi trường triển khai thực tế. Trong môi trường phát triển, Next.js và
Spring Boot chạy riêng; PostgreSQL và RustFS được khởi động bằng Docker Compose.

== Bảng phân công công việc

#figure(
  table(
    columns: (auto, 1fr, 1fr),
    stroke: 0.5pt,
    table.header([*Sinh viên*], [*Công việc*], [*Sản phẩm bàn giao*]),
    […], [Phân tích nghiệp vụ và thiết kế dữ liệu], […],
    […], [Xây dựng giao diện và API], […],
    […], [Kiểm thử, triển khai và chuẩn bị video minh họa], […],
  ),
  caption: [Phân công công việc],
)

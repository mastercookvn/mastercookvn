#import "@preview/sicons:16.0.0": sicon as brand-icon
#import "../lib/diagrams.typ" as diagrams
#import "../lib/metadata.typ": project-metadata

#let sicon(slug: "", size: 1em) = box(
  baseline: 25%,
  brand-icon(slug: slug, size: size * 1.35),
)

#let student-ids = project-metadata.students.map(student => student.id)
#let binh = student-ids.at(0)
#let nguyen = student-ids.at(1)
#let huy = student-ids.at(2)
#let quan = student-ids.at(3)
#let tan = student-ids.at(4)

#let task-row(name, assigned) = (
  [#name],
  ..student-ids.map(id => if id in assigned { [✓] } else { [] }),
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
- *RustFS:* cung cấp kho lưu trữ tương thích S3 trong môi trường phát triển; môi
  trường triển khai dự kiến dùng kho lưu trữ đối tượng tương thích S3 @rustfs.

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

=== Hạ tầng triển khai

- *Kubernetes:* nền tảng điều phối vùng chứa cho môi trường homelab dự kiến
  @kubernetes.
- *FluxCD* và *Kustomize:* triển khai theo hướng GitOps; FluxCD đồng bộ tài
  nguyên từ kho Git còn Kustomize tổ chức các tệp kê khai @fluxcd @kustomize.
- *Gateway API* và *cert-manager:* định tuyến HTTPS theo tên miền và cấp chứng
  chỉ TLS cho cổng vào @gateway-api @cert-manager.

== Sơ đồ thành phần

#figure(
  diagrams.diagram(
    ```mermaid
    flowchart LR
      B["Trình duyệt"]
      N["Next.js"]
      S["Spring Boot"]
      P[("PostgreSQL")]
      O[("Lưu trữ đối tượng tương thích S3")]
      B -->|"HTTP: giao diện"| N
      B -->|"HTTP/REST: API nghiệp vụ"| S
      N -->|"HTTP/REST: API xác thực"| S
      S -->|"JDBC"| P
      S -.->|"S3 API: lưu trữ tệp dự kiến"| O
    ```.text,
    width: 100%,
    height: 9cm,
    fit: "contain",
    alt: "Trình duyệt nhận giao diện Next.js và gọi API nghiệp vụ Spring Boot; máy chủ Next.js gọi API xác thực Spring Boot. Spring Boot đọc ghi PostgreSQL qua JDBC và dự kiến dùng giao diện S3 cho kho lưu trữ đối tượng.",
  ),
  caption: [Sơ đồ thành phần các dịch vụ và giao diện],
)

Trình duyệt nhận giao diện từ Next.js và gọi trực tiếp API nghiệp vụ của Spring
Boot. Máy chủ Next.js gọi API xác thực của Spring Boot khi cần. Spring Boot đọc
và ghi PostgreSQL qua JDBC; kết nối tới kho lưu trữ đối tượng tương thích S3 mới
ở mức dự kiến. Sơ đồ chỉ thể hiện các thành phần và giao diện giữa chúng, không
lặp lại các lớp bộ điều khiển, dịch vụ và kho truy cập đã trình bày ở mục 3.4.

Hiện giao diện đã nối API cho danh mục, tài khoản nội bộ, dụng cụ và nguyên
liệu; các luồng đặt tiệc, hợp đồng, thanh toán và báo cáo còn dùng dữ liệu thay
thế hoặc chưa có điểm truy cập API hoàn chỉnh. Máy chủ đã có xác thực, quản trị
tài khoản nội bộ, danh mục, dụng cụ và kho nguyên liệu; các nhóm nghiệp vụ còn
lại chưa được triển khai đầy đủ. Tải tệp lên kho đối tượng chưa hoàn chỉnh nên
quan hệ với kho lưu trữ được vẽ bằng nét đứt.

== Sơ đồ triển khai

#figure(
  diagrams.diagram(
    ```mermaid
    flowchart TB
      U["Người dùng"]
      Git["Kho Git cấu hình triển khai"]
      O[("Lưu trữ tương thích S3 (dự kiến, chưa xác định vị trí)")]
      subgraph Cluster["Cụm Kubernetes homelab (dự kiến)"]
        Flux["FluxCD"]
        K["Flux Kustomization"]
        GW["Gateway API"]
        CM["cert-manager"]
        subgraph NS["Không gian tên MastercookVN (dự kiến)"]
          W["Next.js"]
          A["Spring Boot"]
          P[("Pod PostgreSQL riêng (không dùng CNPG)")]
        end
      end
      U -->|"HTTPS"| GW
      GW -->|"mastercook.kevinnitro.id.vn"| W
      GW -->|"mastercook-api.kevinnitro.id.vn"| A
      CM -.->|"Cấp chứng chỉ TLS"| GW
      Flux -->|"Đồng bộ"| K
      Git -->|"Tệp kê khai Kustomize"| K
      K -->|"Áp dụng"| W
      K -->|"Áp dụng"| A
      K -->|"Áp dụng"| P
      W -->|"API xác thực"| A
      A -->|"Truy vấn"| P
      A -.->|"S3 API"| O
    ```.text,
    width: 100%,
    height: 14cm,
    fit: "contain",
    alt: "Người dùng truy cập Gateway API qua HTTPS; Gateway định tuyến mastercook.kevinnitro.id.vn tới Next.js và mastercook-api.kevinnitro.id.vn tới Spring Boot. FluxCD đồng bộ Flux Kustomization từ kho Git cấu hình để áp dụng các tài nguyên trong không gian tên dự kiến, gồm Next.js, Spring Boot và pod PostgreSQL riêng không dùng CNPG. Spring Boot dự kiến kết nối tới kho lưu trữ tương thích S3 có vị trí chưa xác định.",
  ),
  caption: [Sơ đồ triển khai dự kiến trên cụm Kubernetes homelab],
)

Phương án triển khai dự kiến đưa ứng dụng lên cụm Kubernetes của homelab. FluxCD
theo dõi kho Git cấu hình và các Kustomization đồng bộ tài nguyên vào cụm;
Kustomize tổ chức các tệp kê khai. Lưu lượng từ Internet đi qua Gateway API đến
Next.js tại `mastercook.kevinnitro.id.vn` và Spring Boot tại
`mastercook-api.kevinnitro.id.vn`; cert-manager cấp chứng chỉ TLS cho cổng vào.
Cơ sở dữ liệu là một pod PostgreSQL riêng, không triển khai qua CloudNativePG và
không dùng chung cụm dữ liệu CNPG hiện có của homelab. Kho lưu trữ tương thích
S3 vẫn ở trạng thái dự kiến và chưa xác định vị trí triển khai.

Tại thời điểm viết, homelab chưa có cấu hình triển khai MastercookVN; sơ đồ và
mô tả trên là phương án dự kiến. Các giá trị cụ thể như không gian tên, số bản
sao, tài nguyên, lưu trữ và chứng chỉ chưa được chốt.

== Bảng phân công công việc

Dấu ✓ cho biết sinh viên tham gia công việc tương ứng. Cột mã sinh viên được lấy
từ thông tin đề tài.

#figure(
  table(
    columns: (1fr, auto, auto, auto, auto, auto),
    align: (left, center, center, center, center, center),
    stroke: 0.5pt,
    table.header([*Công việc*], ..student-ids.map(id => [*#id*])),
    ..task-row("Phân tích nghiệp vụ, đặc tả yêu cầu", student-ids),
    ..task-row(
      "Thiết kế cơ sở dữ liệu và mô hình miền",
      (nguyen, quan),
    ),
    ..task-row("Thiết kế và xây dựng giao diện khách hàng", (tan,)),
    ..task-row("Thiết kế và xây dựng giao diện nhân viên", (huy,)),
    ..task-row(
      "Xây dựng API xác thực, tài khoản và danh mục",
      (nguyen,),
    ),
    ..task-row(
      "Xây dựng API đặt tiệc, hợp đồng và thanh toán",
      (quan,),
    ),
    ..task-row("Xây dựng API nguyên liệu và kiểm kê", (nguyen,)),
    ..task-row("Xây dựng API dụng cụ và báo cáo", (quan,)),
    ..task-row(
      "Kiểm thử và tích hợp giao diện với API",
      (huy, quan, tan, nguyen),
    ),
    ..task-row(
      "Hạ tầng Kubernetes, FluxCD và Kustomize",
      (binh,),
    ),
    ..task-row(
      "Quản lý kho mã nguồn, quy trình làm việc và tích hợp CI/CD",
      (binh,),
    ),
    ..task-row("Biên soạn báo cáo và video minh họa", student-ids),
  ),
  caption: [Phân công công việc theo mã sinh viên],
)

#import "../lib/database.typ" as db
#import "../lib/diagrams.typ" as diagrams
#import "../lib/ui.typ" as ui

= Thiết kế

== Thiết kế cơ sở dữ liệu

Sơ đồ sau trích các bảng và khóa liên quan đến đơn đặt, bữa tiệc, hợp đồng và
giao dịch thu, hoàn theo cấu trúc cơ sở dữ liệu hiện tại.

#figure(
  diagrams.diagram(
    ```mermaid
    erDiagram
      orders ||--o{ meals : contains
      orders ||--o| contracts : has
      contracts ||--o{ payment_transactions : records
      payment_transactions ||--o{ payment_allocations : allocates
      meals ||--o{ payment_allocations : receives
      orders {
        uuid id PK
      }
      meals {
        uuid id PK
        uuid order_id FK
      }
      contracts {
        uuid id PK
        uuid order_id FK,UK
      }
      payment_transactions {
        uuid id PK
        uuid contract_id FK
      }
      payment_allocations {
        uuid id PK
        uuid transaction_id FK
        uuid meal_id FK
      }
    ```.text,
    width: 100%,
    alt: "Các bảng đơn, bữa, hợp đồng, giao dịch và phân bổ cùng các khóa liên kết.",
  ),
  caption: [Quan hệ dữ liệu đơn đặt và thanh toán],
)

Mỗi bữa thuộc một đơn qua `meals.order_id`; mỗi hợp đồng thuộc một đơn qua
`contracts.order_id`, khóa này duy nhất nên một đơn có tối đa một hợp đồng. Theo
@br-multi-meal, đơn phải có ít nhất một bữa. Sơ đồ biểu diễn giới hạn của khóa
ngoại trong cơ sở dữ liệu: riêng khóa ngoại không bảo đảm đơn đã có bữa. Mỗi bữa
lưu thời gian và quy mô riêng. Hợp đồng chốt nội dung và giá của các bữa trong
đơn @mastercookvn-specification.

Mỗi giao dịch thuộc một hợp đồng; các dòng `payment_allocations` nối giao dịch
với từng bữa qua `transaction_id` và `meal_id`. Cặp khóa này là duy nhất, nên
một giao dịch không có hai dòng phân bổ cho cùng một bữa. Theo @br-allocation,
tổng phân bổ phải bằng số tiền giao dịch; quy tắc này không được bảo đảm chỉ
bằng các khóa ngoại và ràng buộc từng dòng. Giao dịch thu và hoàn có số tiền
dương, phân biệt chiều bằng `type`; số dư tính từ các giao dịch thành công
@mastercookvn-specification.

Bảng dưới trích các cột chính của bảng hợp đồng.

#figure(
  db.db-table(
    db.column("id", "uuid", [Định danh hợp đồng], key: [PK]),
    db.column("number", "text", [Số hợp đồng duy nhất], key: [UQ]),
    db.column("order_id", "uuid", [Đơn đặt tham chiếu], key: [FK, UQ]),
    db.column(
      "content_snapshot",
      "text",
      [Bản chốt nội dung và giá khi phát hành],
    ),
    db.column(
      "total_value",
      "numeric(24, 0)",
      [Tổng giá trị hợp đồng, tính bằng VNĐ],
    ),
    db.column("deposit_deadline", "timestamptz", [Hạn ghi nhận cọc bắt buộc]),
    db.column("issued_at", "timestamptz", [Thời điểm phát hành]),
    db.column("status", "text", [Trạng thái hợp đồng]),
  ),
  caption: [Các cột chính của bảng hợp đồng],
)

== Thiết kế giao diện

*Sơ đồ liên kết các giao diện:* … Thể hiện đường đi từ lập đơn đến xem hợp đồng
trong hồ sơ khách; bổ sung nhánh tư vấn tiếp nhận đơn.

=== Thiết kế giao diện tạo đơn đặt tiệc

*Hình giao diện:* …

#figure(
  ui.ui-table(
    ui.column(
      [Danh sách bữa],
      [Điều hướng],
      [Chọn bữa cần nhập hoặc chỉnh sửa.],
    ),
    ui.column(
      [Thông tin bữa],
      [Nhóm trường],
      [Nhập ngày giờ, địa điểm, số bàn, món và dịch vụ.],
    ),
    ui.column(
      [Gửi đơn],
      [Nút],
      [Gửi các bữa sau khi khách đã xem lại tổng tiền tạm tính.],
    ),
  ),
  caption: [Đặc tả giao diện tạo đơn đặt tiệc],
)

=== Thiết kế giao diện xem và xác nhận hợp đồng

*Hình giao diện:* …

#figure(
  ui.ui-table(
    ui.column(
      [Nội dung hợp đồng],
      [Khối thông tin],
      [Hiển thị bản chốt từng bữa, tổng giá trị và hạn cọc.],
    ),
    ui.column(
      [Xác nhận hợp đồng],
      [Nút],
      [Ghi nhận sự đồng ý của khách khi hợp đồng còn hạn.],
    ),
    ui.column(
      [Trạng thái thanh toán],
      [Khối thông tin],
      [Hiển thị mức cọc bắt buộc và số tiền đã ghi nhận.],
    ),
  ),
  caption: [Đặc tả giao diện xem và xác nhận hợp đồng],
)

== Thiết kế lớp và đối tượng

*Sơ đồ lớp và sơ đồ đối tượng:* …

*Đặc tả:* `Order` tập hợp các `Meal` và liên kết với tối đa một `Contract`.
`Contract` lưu nội dung đã chốt; `PaymentTransaction` ghi các khoản thu và hoàn,
phân bổ về từng bữa @mastercookvn-specification.

== Thiết kế kiến trúc

*Sơ đồ kiến trúc:* …

*Đặc tả:* Giao diện Next.js gọi API của Spring Boot. Phần máy chủ tổ chức theo
nghiệp vụ; bộ điều khiển tiếp nhận yêu cầu, tầng dịch vụ xử lý quy tắc và tầng
truy cập dữ liệu làm việc với PostgreSQL. Tệp đính kèm được thiết kế để lưu
trong dịch vụ lưu trữ tương thích S3.

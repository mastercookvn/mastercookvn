#import "../lib/database.typ" as db
#import "../lib/ui.typ" as ui

= Thiết kế

== Thiết kế cơ sở dữ liệu

*Sơ đồ quan hệ dữ liệu:* … Bổ sung sơ đồ các bảng đơn đặt, bữa tiệc, hợp đồng và
giao dịch thanh toán.

Một đơn có nhiều bữa và tối đa một hợp đồng. Khóa ngoại `order_id` trong bảng
hợp đồng là duy nhất; mỗi bữa lưu thời gian và quy mô riêng. Bảng dưới trích các
cột chính của bảng hợp đồng.

#figure(
  db.db-table(
    db.column("id", "uuid", [Định danh hợp đồng], key: [PK]),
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

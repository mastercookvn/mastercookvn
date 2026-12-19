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

Sơ đồ sau biểu diễn các liên kết giao diện chính, không đồng nhất việc gửi đơn
với việc hợp đồng đã được phát hành.

#figure(
  diagrams.diagram(
    ```mermaid
    flowchart LR
      B["Đặt tiệc"] --> S["Đã gửi đơn"]
      S --> A["Hồ sơ khách"]
      A -->|"Có hợp đồng"| C["Hợp đồng của khách"]
      L["Danh sách đơn nội bộ"] --> D["Chi tiết đơn"]
      L -->|"Tư vấn đặt hộ"| F["Tạo đơn đặt hộ"]
      F --> L
      D -->|"Có hợp đồng"| H["Hợp đồng nội bộ"]
    ```.text,
    width: 100%,
    alt: "Liên kết từ đặt tiệc đến hồ sơ và hợp đồng khách, cùng nhánh danh sách và chi tiết đơn nội bộ.",
  ),
  caption: [Liên kết các giao diện đặt tiệc và hợp đồng],
)

Khách gửi đơn tại `/booking`, sau đó chọn xem đơn tại `/account`; khi đơn có hợp
đồng, hồ sơ dẫn đến `/account/contracts/[number]`. Đơn chờ có thể được rút; nếu
có khoản cần thanh toán, liên kết thanh toán thay cho liên kết xem hợp đồng.
Danh sách `/admin/orders` dẫn đến `/admin/orders/[code]`; tư vấn có thể mở biểu
mẫu đặt hộ ngay trong danh sách. Chi tiết đơn gồm các thẻ bữa, khảo sát và khả
năng phục vụ; nút nhận hoặc từ chối chỉ hiện khi đơn đang chờ. Nút nhận bị khóa
nếu chưa khảo sát đủ hoặc thiếu dụng cụ, nhân sự; khi đã có hợp đồng, trang cho
phép mở hợp đồng nội bộ. Theo @br-survey và @br-reservation, tư vấn quyết định
nhận toàn đơn sau khảo sát và kiểm tra tài nguyên. Tuy nhiên, giao diện hiện cho
phép cả tư vấn và kế toán truy cập chi tiết đơn; các nút quyết định chỉ kiểm tra
trạng thái và điều kiện tài nguyên, chưa kiểm tra riêng vai trò tư vấn. Đây là
khác biệt giữa quy tắc nghiệp vụ và giao diện hiện tại.

Các giao diện đặt tiệc và hợp đồng hiện sử dụng dữ liệu thay thế phía trình
duyệt, chưa phản ánh tích hợp nghiệp vụ máy chủ hoàn chỉnh. Hình chụp giao diện
sẽ được bổ sung sau khi có điều kiện ghi nhận từ ứng dụng.

=== Thiết kế giao diện tạo đơn đặt tiệc

Giao diện chia thành các bước thông tin tiệc, người đặt, chọn món, dịch vụ và
xem lại. Một đơn gồm ít nhất một bữa, mỗi bữa có thông tin riêng @br-multi-meal.

#figure(
  ui.ui-table(
    ui.column(
      [Bước và danh sách bữa],
      [Điều hướng],
      [Chọn bước đã đủ điều kiện và chuyển giữa các bữa; tại bước thông tin tiệc
        hoặc chọn món, nếu dữ liệu không hợp lệ thì đưa người dùng về bữa đầu
        tiên có lỗi.],
    ),
    ui.column(
      [Thông tin bữa],
      [Nhóm trường],
      [Nhập thời gian, địa điểm, số bàn cho từng bữa; chọn món và dịch vụ ở các
        bước tương ứng. Điều kiện thời gian và số bàn theo @br-tables; giá tạm
        tính và cảnh báo số món theo @br-pricing.],
    ),
    ui.column(
      [Người đặt],
      [Nhóm trường],
      [Nhập thông tin liên hệ; với khách đã đăng nhập, tên và số điện thoại lấy
        từ phiên đăng nhập.],
    ),
    ui.column(
      [Xem lại và tổng tạm tính],
      [Khối thông tin],
      [Xem các bữa, thông tin liên hệ và tiền tạm tính; có thể quay lại sửa
        trước khi gửi.],
    ),
    ui.column(
      [Gửi đơn],
      [Nút],
      [Gửi đơn khi dữ liệu hợp lệ; nếu chưa đăng nhập, chuyển đến đăng nhập và
        giữ lựa chọn để quay lại bước xem lại.],
    ),
  ),
  caption: [Đặc tả giao diện tạo đơn đặt tiệc],
)

=== Thiết kế giao diện xem và xác nhận hợp đồng

Trang hợp đồng hiển thị thông tin và thao tác tương ứng với trạng thái thực tế.
Theo @br-deposit, hợp đồng có hiệu lực khi khách xác nhận và cọc đủ trong thời
hạn; hai việc có thể thực hiện theo thứ tự bất kỳ.

#figure(
  ui.ui-table(
    ui.column(
      [Nội dung hợp đồng],
      [Khối thông tin],
      [Hiển thị từng bữa, tổng giá trị, khoản đã trả, điều khoản và trạng thái;
        có liên kết mở tài liệu hợp đồng. Khi chờ xác nhận và cọc, hiển thị thời
        gian còn lại.],
    ),
    ui.column(
      [Xác nhận hợp đồng],
      [Nút],
      [Khi hợp đồng đang chờ và khách chưa đồng ý, mở hộp thoại xác nhận; nếu đã
        đồng ý nhưng hợp đồng vẫn đang chờ thì hiển thị thời điểm xác nhận.],
    ),
    ui.column(
      [Trạng thái thanh toán],
      [Khối thông tin],
      [Khi đang chờ, cho biết đã đủ cọc hay chưa; nếu chưa đủ, mở thẻ đặt cọc.
        Mức cọc theo @ts-deposit và @ts-deposit-max; tiền được phân bổ theo giá
        trị từng bữa @br-allocation.],
    ),
    ui.column(
      [Các thẻ nghiệp vụ],
      [Điều hướng],
      [Thẻ đặt cọc hiện khi hợp đồng đang chờ, kể cả khi đã đủ cọc. Thẻ thanh
        toán hiện khi có quyết toán chưa đóng của bữa chờ quyết toán hoặc có số
        dư âm. Thẻ thay đổi hiện khi có phụ lục chờ xác nhận hoặc chờ cọc bổ
        sung. Thẻ hủy bữa hiện khi hợp đồng đang chờ hoặc có hiệu lực và có bữa
        đang dự kiến, đã xác nhận hoặc đang chuẩn bị. Thẻ đánh giá hiện khi có
        bữa hoàn tất.],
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

#import "../lib/diagrams.typ" as diagrams
#import "../lib/ui.typ" as ui

= Thiết kế

== Thiết kế cơ sở dữ liệu

Sơ đồ thể hiện các bảng và quan hệ theo cấu trúc cơ sở dữ liệu vật lý.

#let schema-figure = figure(
  diagrams.diagram(
    read("database/schema.mmd"),
    pipeline: "parity",
    site-config: (htmlLabels: false),
    width: 296cm,
    height: 37cm,
    fit: "contain",
    alt: "Sơ đồ quan hệ của 54 bảng cơ sở dữ liệu.",
  ),
  caption: [Lược đồ cơ sở dữ liệu vật lý],
)
#context if target() == "html" {
  html.frame(schema-figure)
} else {
  page(
    width: 300cm,
    height: 42cm,
    margin: 2cm,
    header: none,
    footer: none,
  )[ #schema-figure ]
}

#include "database/properties.typ"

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

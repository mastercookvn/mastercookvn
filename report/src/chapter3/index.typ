#import "../lib/diagrams.typ" as diagrams
#import "../lib/ui.typ" as ui

= Thiết kế

== Thiết kế cơ sở dữ liệu

Sơ đồ thể hiện các bảng và quan hệ theo cấu trúc cơ sở dữ liệu vật lý.

#figure(
  diagrams.diagram(
    read("database/schema.mmd"),
    pipeline: "parity",
    site-config: (htmlLabels: false),
    width: 100%,
    fit: "contain",
    alt: "Sơ đồ quan hệ của 54 bảng cơ sở dữ liệu.",
  ),
  caption: [Lược đồ cơ sở dữ liệu vật lý],
)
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
trạng thái; riêng nút nhận còn kiểm tra điều kiện khảo sát và tài nguyên. Cả hai
nút chưa kiểm tra riêng vai trò tư vấn. Đây là khác biệt giữa quy tắc nghiệp vụ
và giao diện hiện tại.

Các giao diện đặt tiệc và hợp đồng hiện sử dụng dữ liệu thay thế phía trình
duyệt, chưa phản ánh tích hợp nghiệp vụ máy chủ hoàn chỉnh. Hình chụp giao diện
sẽ được bổ sung sau khi có điều kiện ghi nhận từ ứng dụng.

Các tuyến dưới đây được đối chiếu với mã giao diện hiện tại. Riêng
`/admin/meals` chuyển tới `/admin/meals/[id]` của bữa đầu tiên chưa hoàn tất
(hoặc bữa đầu tiên nếu tất cả đã hoàn tất); khi chưa có bữa, trang chỉ báo chưa
có bữa cần vận hành. Tuyến này không tạo thêm một màn hình đặc tả độc lập. Các
thẻ trong khu vực nội bộ được lọc theo vai trò; quản lý cơ sở được phép xem các
thẻ, kể cả thẻ chỉ dành cho quản lý. Các chức năng dưới đây mô tả giao diện,
không khẳng định mọi nghiệp vụ đã được tích hợp máy chủ.

#include "interface/storefront.typ"
#include "interface/customer.typ"
#include "interface/staff.typ"

== Thiết kế lớp và đối tượng

Sơ đồ lớp tổng quan được trình bày dưới đây.#footnote(
  link(
    "https://mastercookvn.github.io/mastercookvn/models/domain-model.html#class-diagram-overview",
  ),
)

#figure(
  diagrams.diagram(
    read("class-overview.mmd"),
    pipeline: "parity",
    site-config: (htmlLabels: false),
    width: 100%,
    height: 18cm,
    fit: "contain",
    alt: "Sơ đồ lớp tổng quan của mô hình miền, gồm các lớp, thành viên và quan hệ.",
  ),
  caption: [Sơ đồ lớp tổng quan],
)

Sơ đồ đối tượng dưới đây minh họa đơn `DT01` gồm hai bữa `B01`, `B02` và hợp
đồng `HD01`. Mỗi bữa thuộc đơn `DT01`; hợp đồng bao phủ cả hai bữa của đơn. Các
mã là ký hiệu rút gọn cho UUID trong ví dụ.

#figure(
  diagrams.diagram(
    ```mermaid
    flowchart LR
      O["order1 : Order<br/>id = DT01<br/>status = ACCEPTED"]
      M1["meal1 : Meal<br/>id = B01<br/>orderId = DT01"]
      M2["meal2 : Meal<br/>id = B02<br/>orderId = DT01"]
      C["contract1 : Contract<br/>id = HD01<br/>orderId = DT01"]
      O -->|"gồm"| M1
      O -->|"gồm"| M2
      O -->|"phát hành"| C
    ```.text,
    width: 100%,
    alt: "Đơn DT01 liên kết với hai bữa B01, B02 và hợp đồng HD01.",
  ),
  caption: [Ví dụ đối tượng đơn tiệc, bữa tiệc và hợp đồng],
)

== Thiết kế kiến trúc

*Sơ đồ kiến trúc:* …

*Đặc tả:* Giao diện Next.js gọi API của Spring Boot. Phần máy chủ tổ chức theo
nghiệp vụ; bộ điều khiển tiếp nhận yêu cầu, tầng dịch vụ xử lý quy tắc và tầng
truy cập dữ liệu làm việc với PostgreSQL. Tệp đính kèm được thiết kế để lưu
trong dịch vụ lưu trữ tương thích S3.

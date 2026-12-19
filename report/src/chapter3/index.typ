#import "../lib/database.typ" as db
#import "../lib/diagrams.typ" as diagrams
#import "../lib/ui.typ" as ui

= Thiết kế

== Thiết kế cơ sở dữ liệu

Các sơ đồ sau mô tả lược đồ vật lý theo các tệp di chuyển SQL của máy chủ, gồm
54 bảng ứng dụng. Tên bảng, cột và khóa giữ nguyên như SQL; PK là khóa chính, FK
là khóa ngoại, UK là ràng buộc duy nhất. Các khóa ngoại sang nhóm khác được liệt
kê ngay bên dưới; riêng `meals` được lặp lại trong sơ đồ chi tiết bữa để dễ theo
dõi. Ký hiệu đầu quan hệ thể hiện số dòng có thể liên kết, không khẳng định dữ
liệu đã trải qua quy trình nghiệp vụ. Các trường không phải khóa được lược bớt
để sơ đồ dễ đọc.

*Tài khoản và phân quyền.*

#figure(
  diagrams.diagram(
    read("database/account.mmd"),
    width: 100%,
    alt: "Sơ đồ quan hệ vật lý nhóm tài khoản và phân quyền.",
  ),
  caption: [Quan hệ dữ liệu tài khoản và phân quyền],
)

*Phiên đăng nhập.*

#figure(
  diagrams.diagram(
    read("database/security.mmd"),
    width: 60%,
    alt: "Sơ đồ quan hệ vật lý nhóm phiên đăng nhập.",
  ),
  caption: [Quan hệ dữ liệu phiên đăng nhập],
)

Khóa ngoại sang nhóm khác: `refresh_sessions.account_id` → `accounts.id` (bắt
buộc).

*Nhật ký và bảng hỗ trợ bảo mật.*

#figure(
  diagrams.diagram(
    read("database/security_support.mmd"),
    width: 100%,
    alt: "Sơ đồ quan hệ vật lý nhóm nhật ký và bảng hỗ trợ bảo mật.",
  ),
  caption: [Quan hệ dữ liệu nhật ký và bảng hỗ trợ bảo mật],
)

Khóa ngoại sang nhóm khác: `account_security_events.actor_id` → `accounts.id`
(tùy chọn); `account_security_events.subject_id` → `accounts.id` (bắt buộc).

`account_administration_guard` và `authentication_rate_buckets` là các bảng hỗ
trợ độc lập, không có khóa ngoại; bảng thứ nhất giữ trạng thái bảo vệ quản trị,
bảng thứ hai lưu bộ đếm giới hạn xác thực.

*Danh mục món và công thức.*

#figure(
  diagrams.diagram(
    read("database/catalog.mmd"),
    width: 100%,
    alt: "Sơ đồ quan hệ vật lý nhóm danh mục món và công thức.",
  ),
  caption: [Quan hệ dữ liệu danh mục món và công thức],
)

Khóa ngoại sang nhóm khác: `dishes.image_id` → `attachments.id` (tùy chọn).

`services` không có khóa ngoại trong nhóm; các bảng khác tham chiếu dịch vụ được
liệt kê tại nhóm đặt tiệc.

*Đơn đặt và khảo sát.*

#figure(
  diagrams.diagram(
    read("database/booking.mmd"),
    width: 100%,
    alt: "Sơ đồ quan hệ vật lý nhóm đơn đặt và khảo sát.",
  ),
  caption: [Quan hệ dữ liệu đơn đặt và khảo sát],
)

Khóa ngoại sang nhóm khác: `orders.customer_id` → `customers.id` (bắt buộc);
`orders.created_by_id` → `accounts.id` (bắt buộc); `meals.status_updated_by_id`
→ `accounts.id` (tùy chọn); `site_surveys.recorded_by_id` → `accounts.id` (bắt
buộc).

*Chi tiết bữa tiệc.*

#figure(
  diagrams.diagram(
    read("database/booking_detail.mmd"),
    width: 100%,
    alt: "Sơ đồ quan hệ vật lý nhóm chi tiết bữa tiệc.",
  ),
  caption: [Quan hệ dữ liệu chi tiết bữa tiệc],
)

Khóa ngoại sang nhóm khác: `meal_planned_staff.meal_id` → `meals.id` (bắt buộc);
`meal_dishes.meal_id` → `meals.id` (bắt buộc); `meal_dishes.dish_id` →
`dishes.id` (bắt buộc); `meal_services.meal_id` → `meals.id` (bắt buộc);
`meal_services.service_id` → `services.id` (bắt buộc); `meal_prices.meal_id` →
`meals.id` (bắt buộc, duy nhất).

*Hợp đồng và thanh toán.*

#figure(
  diagrams.diagram(
    read("database/contract.mmd"),
    width: 100%,
    alt: "Sơ đồ quan hệ vật lý nhóm hợp đồng và thanh toán.",
  ),
  caption: [Quan hệ dữ liệu hợp đồng và thanh toán],
)

Khóa ngoại sang nhóm khác: `contracts.order_id` → `orders.id` (bắt buộc, duy
nhất); `addenda.meal_id` → `meals.id` (bắt buộc); `addenda.created_by_id` →
`accounts.id` (bắt buộc); `document_confirmations.confirmed_by_id` →
`accounts.id` (tùy chọn); `document_confirmations.recorded_by_id` →
`accounts.id` (bắt buộc); `document_confirmations.signed_attachment_id` →
`attachments.id` (tùy chọn); `meal_cancellations.meal_id` → `meals.id` (bắt
buộc, duy nhất); `meal_cancellations.recorded_by_id` → `accounts.id` (bắt buộc);
`payment_transactions.recorded_by_id` → `accounts.id` (tùy chọn);
`payment_transactions.evidence_attachment_id` → `attachments.id` (tùy chọn);
`payment_allocations.meal_id` → `meals.id` (bắt buộc);
`meal_settlements.meal_id` → `meals.id` (bắt buộc, duy nhất);
`meal_settlements.closed_by_id` → `accounts.id` (tùy chọn).

`payment_allocations` có khóa duy nhất ghép (`transaction_id`, `meal_id`). Xác
nhận tài liệu tham chiếu đúng một trong hợp đồng hoặc phụ lục theo ràng buộc
kiểm tra; chỉ số duy nhất có điều kiện giới hạn một phụ lục đang mở cho mỗi bữa.

*Mua nguyên liệu.*

#figure(
  diagrams.diagram(
    read("database/inventory_purchase.mmd"),
    width: 60%,
    alt: "Sơ đồ quan hệ vật lý nhóm mua nguyên liệu.",
  ),
  caption: [Quan hệ dữ liệu mua nguyên liệu],
)

Khóa ngoại sang nhóm khác: `ingredient_purchases.entered_by_id` → `accounts.id`
(bắt buộc); `ingredient_purchase_lines.ingredient_id` → `ingredients.id` (bắt
buộc); `ingredient_purchases.updated_by_id` → `accounts.id` (tùy chọn).

*Kỳ kiểm kê nguyên liệu.*

#figure(
  diagrams.diagram(
    read("database/inventory.mmd"),
    width: 100%,
    alt: "Sơ đồ quan hệ vật lý nhóm kỳ kiểm kê nguyên liệu.",
  ),
  caption: [Quan hệ dữ liệu kỳ kiểm kê nguyên liệu],
)

Khóa ngoại sang nhóm khác: `inventory_periods.counted_by_id` → `accounts.id`
(tùy chọn); `inventory_periods.closed_by_id` → `accounts.id` (tùy chọn);
`inventory_lines.ingredient_id` → `ingredients.id` (bắt buộc);
`inventory_period_events.actor_id` → `accounts.id` (bắt buộc).

Các cặp (`period_id`, `ingredient_id`) và (`batch_id`, `ingredient_id`) lần lượt
duy nhất trong `inventory_lines` và `price_proposal_lines`.

*Đề xuất giá nguyên liệu.*

#figure(
  diagrams.diagram(
    read("database/price_proposal.mmd"),
    width: 60%,
    alt: "Sơ đồ quan hệ vật lý nhóm đề xuất giá nguyên liệu.",
  ),
  caption: [Quan hệ dữ liệu đề xuất giá nguyên liệu],
)

Khóa ngoại sang nhóm khác: `price_proposal_lines.ingredient_id` →
`ingredients.id` (bắt buộc); `price_proposal_lines.processed_by_id` →
`accounts.id` (tùy chọn).

*Dụng cụ và đặt giữ.*

#figure(
  diagrams.diagram(
    read("database/equipment.mmd"),
    width: 100%,
    alt: "Sơ đồ quan hệ vật lý nhóm dụng cụ và đặt giữ.",
  ),
  caption: [Quan hệ dữ liệu dụng cụ và đặt giữ],
)

Khóa ngoại sang nhóm khác: `equipment_reservations.meal_id` → `meals.id` (bắt
buộc); `meal_compensation_prices.meal_id` → `meals.id` (bắt buộc);
`equipment_damage_handling.recorded_by_id` → `accounts.id` (bắt buộc).

*Mua dụng cụ.*

#figure(
  diagrams.diagram(
    read("database/equipment_purchase.mmd"),
    width: 60%,
    alt: "Sơ đồ quan hệ vật lý nhóm mua dụng cụ.",
  ),
  caption: [Quan hệ dữ liệu mua dụng cụ],
)

Khóa ngoại sang nhóm khác: `equipment_purchases.entered_by_id` → `accounts.id`
(bắt buộc); `equipment_purchase_lines.equipment_type_id` → `equipment_types.id`
(bắt buộc).

*Xuất và kiểm đếm dụng cụ.*

#figure(
  diagrams.diagram(
    read("database/count.mmd"),
    width: 100%,
    alt: "Sơ đồ quan hệ vật lý nhóm xuất và kiểm đếm dụng cụ.",
  ),
  caption: [Quan hệ dữ liệu xuất và kiểm đếm dụng cụ],
)

Khóa ngoại sang nhóm khác: `equipment_issues.meal_id` → `meals.id` (bắt buộc,
duy nhất); `equipment_issues.issued_by_id` → `accounts.id` (bắt buộc);
`equipment_issue_lines.equipment_type_id` → `equipment_types.id` (bắt buộc);
`count_reports.counted_by_id` → `accounts.id` (bắt buộc).

Cặp (`issue_id`, `equipment_type_id`) duy nhất trong `equipment_issue_lines`.

*Phân công, đánh giá và tham số.*

#figure(
  diagrams.diagram(
    read("database/other.mmd"),
    width: 100%,
    alt: "Sơ đồ quan hệ vật lý nhóm phân công, đánh giá và tham số.",
  ),
  caption: [Quan hệ dữ liệu phân công, đánh giá và tham số],
)

Khóa ngoại sang nhóm khác: `business_settings.updated_by_id` → `accounts.id`
(bắt buộc); `staff_assignments.meal_id` → `meals.id` (bắt buộc);
`staff_assignments.staff_id` → `staff.id` (bắt buộc);
`staff_assignments.assigned_by_id` → `accounts.id` (bắt buộc); `reviews.meal_id`
→ `meals.id` (bắt buộc, duy nhất); `reviews.customer_id` → `customers.id` (bắt
buộc); `reviews.entered_by_id` → `accounts.id` (bắt buộc).

Các ràng buộc khóa và kiểm tra từng dòng không thay thế kiểm soát quy trình hoặc
các bất biến liên bảng của ứng dụng.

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

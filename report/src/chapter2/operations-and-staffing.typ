#import "../lib/usecase.typ": usecase, usecase-figure
#import "../lib/diagrams.typ": diagram

== Mô tả nghiệp vụ tổ chức phục vụ và phân công

#table(
  columns: (auto, 1fr, auto),
  table.header([*Mã*], [*Ca sử dụng*], [*Tác nhân chính*]),
  [UC-NS-01], [Quản lý hồ sơ nhân sự], [Quản lý nhân sự],

  [UC-NS-02], [Phân công nhân sự theo bữa], [Quản lý nhân sự],

  [UC-VH-01], [Cập nhật tiến độ bữa], [Tư vấn, thủ kho],
)

#usecase-figure(
  usecase(
    id: "UC-NS-02",
    name: [Phân công nhân sự theo bữa],
    actors: [Quản lý nhân sự],
    trigger: [Hợp đồng có hiệu lực, bữa cần chuẩn bị.],
    pre-conditions: [Bữa đã xác nhận và có hồ sơ nhân sự đang làm.],
    post-conditions: [Lưu phân công theo bữa; nhân viên được báo ngoài hệ
      thống.],
    basic-flow: [
      + Chọn bữa, xem nhu cầu dự kiến, khung giờ và gợi ý nhân sự theo vị trí.
      + Chọn người, vị trí, nhiệm vụ và giờ làm.
      + Kiểm tra điều kiện ca và lưu; liên hệ nhân viên qua điện thoại hoặc
        Zalo.
    ],
    alternate-flow: [Lặp đến khi đủ; số lượng có thể lệch gợi ý. Được đổi hoặc
      bỏ phân công, khi đổi phải kiểm tra lại.],
    exception-flow: [Không nhận phân công cho người ngưng làm, ca trùng giờ,
      vượt giới hạn giờ làm hoặc thiếu thời gian nghỉ; giờ bắt đầu phải đủ sớm
      để chuẩn bị.],
    forms: [@staff-form],
    business-rules: [@br-staff, @ts-staff-lead, @ts-work-limit, @ts-rest,
      @ts-service-staff, @ts-kitchen-staff, @ts-transport-staff; @staff-rules.],
  ),
  caption: [Đặc tả ca sử dụng phân công nhân sự theo bữa],
)

#usecase-figure(
  usecase(
    id: "UC-VH-01",
    name: [Cập nhật tiến độ bữa],
    actors: [Nhân viên tư vấn, thủ kho],
    trigger: [Bắt đầu chuẩn bị, bắt đầu hoặc kết thúc phục vụ.],
    pre-conditions: [Bữa đã xác nhận hoặc đang ở bước tiến độ trước.],
    post-conditions: [Bữa chuyển lần lượt sang chuẩn bị, phục vụ và chờ kiểm đếm
      hoặc chờ quyết toán.],
    basic-flow: [
      + Mở bữa và xem bước tiếp theo hợp lệ.
      + Chọn bắt đầu chuẩn bị, bắt đầu phục vụ hoặc kết thúc phục vụ.
      + Lưu người và thời điểm; khi kết thúc, bữa có phiếu xuất chuyển chờ kiểm
        đếm, nếu không thì chờ quyết toán.
    ],
    alternate-flow: [Khách hủy trước khi bắt đầu phục vụ thì xử lý theo
      UC-HD-06.],
    exception-flow: [Không được nhảy bước, lùi trạng thái hoặc bắt đầu phục vụ
      khi hợp đồng chưa có hiệu lực.],
    business-rules: [@br-settlement, @br-equipment-count, @ts-staff-lead;
      @equipment-count-rules, @settlement-rules.],
  ),
  caption: [Đặc tả ca sử dụng cập nhật tiến độ bữa],
)

#figure(
  diagram(
    ```mermaid
    stateDiagram-v2
      [*] --> PLANNED
      PLANNED --> CONFIRMED: Hợp đồng có hiệu lực
      PLANNED --> CANCELLED: Đơn bị từ chối, hủy hoặc hết hạn
      CONFIRMED --> PREPARING: Bắt đầu chuẩn bị
      PREPARING --> SERVING: Bắt đầu phục vụ
      SERVING --> AWAITING_COUNT: Kết thúc, có phiếu xuất
      SERVING --> AWAITING_SETTLEMENT: Kết thúc, không xuất
      AWAITING_COUNT --> AWAITING_SETTLEMENT: Đã kiểm đếm
      AWAITING_SETTLEMENT --> COMPLETED: Quyết toán đóng
      CONFIRMED --> CANCELLED: Hủy trước phục vụ
      PREPARING --> CANCELLED: Hủy trước phục vụ
      COMPLETED --> [*]
      CANCELLED --> [*]
    ```.text,
  ),
  kind: image,
  caption: [Trạng thái tiến độ một bữa],
  alt: "Các trạng thái từ bữa dự kiến đến xác nhận, chuẩn bị, phục vụ, kiểm đếm và quyết toán, cùng nhánh hủy.",
)

Bữa đã phục vụ chỉ chờ kiểm đếm khi có phiếu xuất. Bữa hủy giữ trạng thái hủy dù
vẫn có thể cần thu hồi và quyết toán; việc kết thúc phục vụ không tự đóng nghĩa
vụ tài chính.

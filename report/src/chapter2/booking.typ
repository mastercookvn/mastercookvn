#import "../lib/usecase.typ": usecase, usecase-figure
#import "../lib/diagrams.typ": diagram

== Mô tả nghiệp vụ đặt tiệc

#table(
  columns: (auto, 1fr, auto),
  table.header([*Mã*], [*Ca sử dụng*], [*Tác nhân chính*]),
  [UC-DT-01], [Xem danh mục và tạm tính], [Khách hàng],

  [UC-DT-02], [Tạo đơn đặt tiệc], [Khách hàng, tư vấn],

  [UC-DT-03], [Khảo sát địa điểm], [Tư vấn],

  [UC-DT-04], [Kiểm tra khả năng phục vụ], [Tư vấn],

  [UC-DT-05], [Xác nhận nhận hoặc từ chối đơn], [Tư vấn],

  [UC-DT-06],
  [Tra cứu đơn, hợp đồng và lịch sử thanh toán],
  [Khách hàng, tư vấn, kế toán],
)

#usecase-figure(
  usecase(
    id: "UC-DT-02",
    name: [Tạo đơn đặt tiệc],
    actors: [Khách hàng, nhân viên tư vấn],
    trigger: [Khách tự đặt hoặc liên hệ tư vấn đặt hộ.],
    pre-conditions: [Khách tự đặt hoặc tư vấn đặt hộ đã đăng nhập tương ứng;
      khách được đặt hộ không bắt buộc có tài khoản.],
    post-conditions: [Đơn chờ xử lý và các bữa dự kiến được lưu; chưa giữ nguồn
      lực.],
    basic-flow: [
      + Lấy hồ sơ khách; nhập ghi chú và ít nhất một bữa với thời gian, địa
        điểm, bàn ăn, bàn bố trí, thực đơn và dịch vụ.
      + Kiểm tra từng bữa, tính tiền và hiển thị tóm tắt.
      + Khách gửi đơn; hệ thống lưu và báo tư vấn.
    ],
    alternate-flow: [Tư vấn tìm hồ sơ theo số điện thoại chuẩn hóa hoặc tạo hồ
      sơ không kèm tài khoản; thực đơn ít hơn ngưỡng khuyến nghị chỉ cảnh báo.
      Bản nháp chưa gửi chỉ ở trình duyệt.],
    exception-flow: [Số điện thoại thuộc hồ sơ tên khác: xác nhận đúng người,
      không tạo trùng. Thông tin bữa không hợp lệ, thực đơn trống, món ngưng
      hoặc thời gian và số bàn sai: chỉ rõ bữa lỗi, không gửi.],
    forms: [@order-form],
    business-rules: [@br-multi-meal, @br-accounts, @br-tables, @br-pricing,
      @ts-booking-min, @ts-booking-max, @ts-tables-min, @ts-menu-recommendation,
      @ts-rounding; @order-rules.],
  ),
  caption: [Đặc tả ca sử dụng tạo đơn đặt tiệc],
) <uc-dt-02>

#usecase-figure(
  usecase(
    id: "UC-DT-03",
    name: [Khảo sát địa điểm],
    actors: [Nhân viên tư vấn],
    trigger: [Có đơn chờ xử lý.],
    pre-conditions: [Đơn chưa hủy hoặc từ chối.],
    post-conditions: [Khảo sát gắn riêng từng bữa.],
    basic-flow: [
      + Chọn đơn và bữa, xem địa chỉ và câu hỏi gợi ý.
      + Ghi câu trả lời, hiện trạng, khoảng cách tra thủ công và phụ thu thỏa
        thuận nếu có.
      + Hệ thống tính phí vận chuyển, hiển thị mốc tham khảo và lưu khảo sát.
    ],
    alternate-flow: [Các bữa cùng địa chỉ vẫn khảo sát riêng; có thể chép và sửa
      câu trả lời. Trước khi nhận đơn được sửa, lưu người và thời điểm.],
    exception-flow: [Thông tin không hợp lệ phải sửa trước khi lưu; mốc tham
      khảo không tự chặn nhận đơn.],
    forms: [@survey-form],
    business-rules: [@br-multi-meal, @br-survey, @ts-free-distance,
      @ts-transport-rate, @ts-service-radius; @survey-rules.],
  ),
  caption: [Đặc tả ca sử dụng khảo sát địa điểm],
)

#usecase-figure(
  usecase(
    id: "UC-DT-04",
    name: [Kiểm tra khả năng phục vụ],
    actors: [Nhân viên tư vấn],
    trigger: [Kiểm tra trước khi nhận đơn hoặc tăng bàn qua phụ lục.],
    pre-conditions: [Bữa có khung sử dụng tài nguyên và số bàn.],
    post-conditions: [Có kết quả đủ hoặc danh sách thiếu; chưa ghi giữ chỗ.],
    basic-flow: [
      + Kiểm tra khung dụng cụ gồm cả thời gian vệ sinh; suy ra khung nhân sự dự
        kiến.
      + Loại giữ tạm hết hạn; tính dụng cụ theo định mức, cơ sở và dự trù, cộng
        nhu cầu chồng giờ của các bữa cùng đơn và đơn khác.
      + Tính nhu cầu nhân sự theo vị trí, xét ca chồng giờ và điều kiện làm
        việc; trả kết quả theo bữa và loại.
    ],
    alternate-flow: [Tư vấn sửa nhu cầu nhân sự để tính lại; dưới tồn tối thiểu
      nhưng vẫn đủ chỉ cảnh báo.],
    exception-flow: [Khung không bao phủ phục vụ phải sửa; thiếu thực tế thì
      liệt kê để bổ sung, điều chỉnh hoặc từ chối.],
    business-rules: [@br-reservation, @br-staff, @br-equipment-issue,
      @ts-reservation, @ts-equipment-reserve, @ts-cleaning, @ts-staff-lead,
      @ts-work-limit, @ts-rest, @ts-service-staff, @ts-kitchen-staff,
      @ts-transport-staff; @contract-rules, @staff-rules,
      @equipment-issue-rules.],
  ),
  caption: [Đặc tả ca sử dụng kiểm tra khả năng phục vụ],
)

#usecase-figure(
  usecase(
    id: "UC-DT-05",
    name: [Xác nhận nhận hoặc từ chối đơn],
    actors: [Nhân viên tư vấn],
    trigger: [Đơn đã khảo sát đủ các bữa.],
    pre-conditions: [Đơn đang chờ xử lý.],
    post-conditions: [Nhận toàn đơn, giữ tạm và phát hành hợp đồng; hoặc từ chối
      kèm lý do.],
    basic-flow: [
      + Xem khảo sát, giá từng bữa và kiểm tra khả năng phục vụ toàn đơn.
      + Chọn nhận; hệ thống kiểm tra lại và giữ tạm mọi bữa trong một giao dịch.
      + Chuyển đơn đã nhận và phát hành hợp đồng ngay.
    ],
    alternate-flow: [Cần trao đổi thêm thì giữ đơn chờ; từ chối thì ghi lý do,
      hủy các bữa và không giữ tài nguyên.],
    exception-flow: [Thiếu nguồn lực hoặc bị đơn khác chiếm khi xác nhận thì
      không nhận một phần; hủy giao dịch và báo thiếu.],
    forms: [@order-form, @contract-form],
    business-rules: [@br-multi-meal, @br-survey, @br-reservation,
      @ts-reservation; @order-rules, @survey-rules, @contract-rules.],
  ),
  caption: [Đặc tả ca sử dụng xác nhận nhận hoặc từ chối đơn],
)

#figure(
  diagram(
    ```mermaid
    sequenceDiagram
      autonumber
      participant customer as Khách hàng
      participant consultant as Tư vấn
      participant ui as Giao diện
      participant orderService as Đơn đặt tiệc
      participant customerProfileService as Hồ sơ khách hàng
      participant resourceService as Kiểm tra khả năng phục vụ
      participant contractService as Hợp đồng
      participant database as Lưu trữ
      alt Khách tự đặt
        customer->>ui: Đăng nhập và mở đơn đặt tiệc
        ui->>customerProfileService: Lấy hồ sơ từ tài khoản
        customerProfileService-->>ui: Trả hồ sơ khách hàng
      else Tư vấn đặt hộ
        consultant->>ui: Tìm hồ sơ theo tên và số điện thoại
        ui->>customerProfileService: Tìm hồ sơ
        alt Đã có hồ sơ
          customerProfileService-->>ui: Trả hồ sơ hiện có
        else Chưa có hồ sơ
          consultant->>ui: Tạo hồ sơ không kèm tài khoản
          ui->>customerProfileService: Lưu hồ sơ mới
          customerProfileService-->>ui: Xác nhận tạo hồ sơ
        end
      end
      alt Khách tự đặt
        customer->>ui: Gửi các bữa gồm loại tiệc, thời gian, địa chỉ, quy mô, món và dịch vụ
      else Tư vấn đặt hộ
        consultant->>ui: Gửi các bữa thay khách
      end
      ui->>orderService: Tạo đơn đặt tiệc
      activate orderService
      orderService->>orderService: Tính tổng tiền các bữa
      orderService->>database: Lưu đơn chờ xử lý
      database-->>orderService: Xác nhận lưu
      deactivate orderService
      consultant->>ui: Nhập khảo sát và khoảng cách cho từng bữa
      ui->>orderService: Lưu khảo sát và tính phí vận chuyển riêng
      consultant->>ui: Nhập khung dụng cụ gồm thời gian vệ sinh và nhu cầu nhân sự theo vị trí
      ui->>orderService: Suy ra khung nhân sự từ giờ bữa và thời gian chuẩn bị
      consultant->>ui: Xác nhận nhận đơn
      ui->>orderService: Yêu cầu xác nhận và giữ tạm
      activate orderService
      orderService->>resourceService: Kiểm tra mọi bữa trong đơn và các giữ chỗ còn hiệu lực
      resourceService->>resourceService: Kiểm tra nhu cầu dụng cụ và nhân sự theo vị trí, khung giờ
      alt Đủ tài nguyên
        resourceService->>database: Kiểm tra lại và giữ tạm mọi bữa trong một giao dịch
        database-->>resourceService: Xác nhận giữ và thời hạn
        resourceService-->>orderService: Đủ tài nguyên
        orderService->>contractService: Phát hành hợp đồng chung
        activate contractService
        contractService->>database: Lưu nội dung đã chốt, hạn cọc bằng hạn giữ tạm
        database-->>contractService: Xác nhận lưu hợp đồng
        deactivate contractService
        orderService-->>ui: Đã phát hành hợp đồng
      else Thiếu tài nguyên
        resourceService-->>orderService: Trả lý do từ chối
        orderService-->>ui: Báo lý do, không giữ một phần
      end
      deactivate orderService
      opt Đã phát hành hợp đồng
        alt Khách có tài khoản
          ui->>customerProfileService: Gửi hợp đồng chờ xác nhận đến hồ sơ
          customerProfileService-->>customer: Nhận hợp đồng qua tài khoản
        else Khách chưa đăng ký
          note over customer,consultant: Khách ký giấy tại quầy
          consultant->>ui: Tải bản hợp đồng giấy đã ký
          ui->>contractService: Lưu bản ký giấy
          contractService-->>ui: Xác nhận lưu
        end
      end
    ```.text,
  ),
  kind: image,
  caption: [Đặt tiệc và đặt hộ],
  alt: "Khách tự đặt hoặc tư vấn đặt hộ, khảo sát và nhận đơn.",
)

#figure(
  diagram(
    ```mermaid
    flowchart TD
      subgraph Consultant["Tư vấn"]
        Consultant1["Nhận các bữa cần kiểm tra\n(bàn ăn, bàn bố trí và ghế, khung tài nguyên)"]
        Consultant3{"Thời gian và khung tài nguyên hợp lệ?"}
        Consultant4["Xác nhận nhận đơn / áp dụng phụ lục"]
        Consultant5["Báo thiếu, không nhận"]
      end
      subgraph ResourceAvailabilityService["Kiểm tra khả năng phục vụ"]
        ResourceCheck1["Tính nhu cầu dụng cụ\n(theo người, bàn bố trí, bữa)"]
        ResourceCheck2["Loại giữ tạm đã hết hạn"]
        ResourceCheck3["Cộng giữ chỗ chồng giờ và các bữa trong đơn"]
        ResourceCheck4{"Đủ so với sở hữu khả dụng?"}
        ResourceCheck5["Gợi ý nhân sự: làm tròn lên số bàn bố trí / 3"]
        ResourceCheck6["Tổng hợp nhu cầu dự kiến theo vị trí\nKhung từ trước giờ bữa đến khi kết thúc"]
        ResourceCheck7{"Đủ năng lực nhân sự?"}
        ResourceCheck8["Dưới tồn tối thiểu: cảnh báo, không chặn"]
        ResourceCheck9["Kiểm tra lại và ghi giữ chỗ trong một giao dịch"]
        ResourceCheck10["Kiểm tra thêm lượng sẵn sàng thực tế khi xuất"]
      end
      subgraph Data["Dữ liệu giữ chỗ, phân công và kho"]
        Data1[("Giữ chỗ tạm và chính thức")]
        Data2[("Phân công nhân sự")]
        Data3[("Tồn kho dụng cụ")]
      end
      Consultant1 --> Consultant3
      Consultant3 -- Không hợp lệ --> Consultant5
      Consultant3 -- Hợp lệ --> ResourceCheck1
      ResourceCheck1 --> ResourceCheck2
      ResourceCheck2 --> ResourceCheck3
      ResourceCheck3 --> Data1
      Data1 --> ResourceCheck4
      ResourceCheck4 -- Thiếu thực tế --> Consultant5
      ResourceCheck4 -- Đủ --> ResourceCheck8
      ResourceCheck8 --> ResourceCheck5
      ResourceCheck5 --> ResourceCheck6
      ResourceCheck6 --> Data2
      Data2 --> ResourceCheck7
      ResourceCheck7 -- Không đủ --> Consultant5
      ResourceCheck7 -- Đủ --> Consultant4
      Consultant4 --> ResourceCheck9
      ResourceCheck9 --> Data1
      Consultant4 --> ResourceCheck10
      ResourceCheck10 --> Data3
    ```.text,
  ),
  kind: image,
  caption: [Kiểm tra khả năng phục vụ],
  alt: "Kiểm tra nhu cầu dụng cụ và nhân sự trước khi nhận đơn hoặc áp dụng phụ lục.",
)

Chỉ khi tư vấn nhận toàn đơn và kiểm tra lại thành công mới giữ tạm. Thiếu tài
nguyên thì không nhận hoặc giữ một phần đơn.

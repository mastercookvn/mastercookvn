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
    %%{init: {"flowchart": {"nodeSpacing": 22, "rankSpacing": 20}}}%%
    flowchart TD
      A[Nhập các bữa] --> B{Dữ liệu hợp lệ?}
      B -- Không --> A
      B -- Có --> C[Gửi đơn chờ xử lý]
      C --> D[Khảo sát từng bữa]
      D --> E[Kiểm tra nguồn lực toàn đơn]
      E --> F{Đủ nguồn lực?}
      F -- Không --> G[Điều chỉnh hoặc từ chối]
      F -- Có --> H{Tư vấn quyết định}
      H -- Trao đổi thêm --> D
      H -- Từ chối --> I[Từ chối đơn]
      H -- Nhận --> J{Kiểm tra lại đủ nguồn lực?}
      J -- Có --> K[Giữ tạm toàn đơn và phát hành hợp đồng]
      J -- Không --> L[Hủy thao tác nhận và báo thiếu]
    ```.text,
  ),
  kind: image,
  caption: [Luồng đặt tiệc và đánh giá khả năng phục vụ],
  alt: "Từ nhập bữa đến khảo sát, kiểm tra nguồn lực và quyết định nhận đơn.",
)

Sơ đồ phân biệt gửi đơn với giữ chỗ: chỉ khi tư vấn nhận toàn đơn và kiểm tra
lại thành công mới giữ tạm. Trường hợp tài nguyên vừa bị chiếm làm giao dịch
nhận thất bại, không phát hành hợp đồng.

#import "../lib/usecase.typ": usecase, usecase-figure
#import "../lib/diagrams.typ": diagram

== Mô tả nghiệp vụ nguyên liệu và dụng cụ

#table(
  columns: (auto, 1fr, auto),
  table.header([*Mã*], [*Ca sử dụng*], [*Tác nhân chính*]),
  [UC-KHO-01], [Ghi nhận nhập nguyên liệu], [Thủ kho],

  [UC-KHO-02], [Kiểm kê nguyên liệu cuối tháng], [Thủ kho],

  [UC-KHO-03],
  [Chốt kỳ và tính tỷ lệ chi phí nguyên liệu theo tháng],
  [Kế toán],

  [UC-KHO-04], [Xử lý đề xuất giá nguyên liệu tháng], [Quản lý cơ sở],

  [UC-KHO-05], [Nhập mua dụng cụ], [Thủ kho],

  [UC-KHO-06], [Xuất dụng cụ cho bữa], [Thủ kho],

  [UC-KHO-07], [Thu hồi, kiểm đếm và bồi thường], [Thủ kho],

  [UC-KHO-08], [Phục hồi hoặc loại bỏ dụng cụ hư], [Thủ kho],
)

#usecase-figure(
  usecase(
    id: "UC-KHO-03",
    name: [Chốt kỳ và tính tỷ lệ chi phí nguyên liệu theo tháng],
    actors: [Kế toán],
    trigger: [Kỳ đã nộp kiểm kê, chờ chốt.],
    pre-conditions: [Đã kiểm kê đủ, kỳ trước đã chốt và các bữa trong tháng đã
      phục vụ xong, có tiền món xác định.],
    post-conditions: [Kỳ được chốt, tồn cuối thành tồn đầu tháng sau; báo cáo có
      tỷ lệ chi phí nguyên liệu.],
    basic-flow: [
      + Mở kỳ chờ chốt; tính đơn giá tồn bình quân bằng tổng giá trị đầu và nhập
        chia tổng lượng đầu và nhập; mẫu số bằng không thì giá bằng không.
      + Tính giá trị cuối theo lượng kiểm kê; chi phí tiêu thụ bằng giá trị đầu
        cộng nhập trừ cuối.
      + Tính tỷ lệ bằng chi phí nguyên liệu tiêu thụ chia doanh thu món các bữa
        đã phục vụ trong tháng; đối chiếu và chốt, khóa phiếu của tháng.
    ],
    alternate-flow: [Doanh thu món bằng không thì tỷ lệ chưa xác định. Số liệu
      sai hoặc chênh lệch chưa giải trình thì trả về nháp kèm lý do; chỉ mở lại
      được kỳ đã chốt gần nhất và các kỳ sau chưa chốt về nháp. Quản lý có thể
      chọn dùng tỷ lệ thực tế làm mục tiêu tháng sau.],
    exception-flow: [Kỳ chưa chờ chốt, tháng trước chưa chốt hoặc còn bữa chưa
      phục vụ xong, chưa có tiền món thì không chốt.],
    forms: [@inventory-form, @period-form],
    business-rules: [@br-inventory, @br-period; @inventory-rules,
      @period-rules.],
  ),
  caption: [Đặc tả ca sử dụng chốt kỳ và tính tỷ lệ chi phí nguyên liệu theo
    tháng],
)

#usecase-figure(
  usecase(
    id: "UC-KHO-06",
    name: [Xuất dụng cụ cho bữa],
    actors: [Thủ kho],
    trigger: [Bữa bắt đầu chuẩn bị.],
    pre-conditions: [Hợp đồng có hiệu lực và bữa có giữ dụng cụ.],
    post-conditions: [Phiếu đã xuất; lượng sẵn sàng giảm, lượng đang sử dụng
      tăng.],
    basic-flow: [
      + Chọn bữa; tạo phiếu nháp theo định mức, dự trù và lượng nhập tay đối với
        đồ cồng kềnh.
      + Thủ kho chỉnh lượng thực xuất.
      + Kiểm tra lượng sẵn sàng, giữ của bữa khác và khoảng vệ sinh; xác nhận
        xuất, cập nhật kho.
    ],
    alternate-flow: [Hủy phiếu nháp không làm thay đổi kho; dự trù trống dùng
      mặc định, nhập không nếu không dự trù.],
    exception-flow: [Thiếu sẵn sàng thì báo loại thiếu, không xuất âm; xác nhận
      lặp không trừ lần hai.],
    forms: [@equipment-issue-form],
    business-rules: [@br-reservation, @br-equipment-issue,
      @ts-equipment-reserve, @ts-cleaning; @equipment-issue-rules.],
  ),
  caption: [Đặc tả ca sử dụng xuất dụng cụ cho bữa],
)

#usecase-figure(
  usecase(
    id: "UC-KHO-07",
    name: [Thu hồi, kiểm đếm và bồi thường],
    actors: [Thủ kho],
    trigger: [Bữa chờ kiểm đếm hoặc đã hủy sau khi xuất.],
    pre-conditions: [Có phiếu đã xuất.],
    post-conditions: [Phiếu đã kiểm đếm, kho và tiền bồi thường được cập nhật;
      bữa phục vụ chờ quyết toán, bữa hủy vẫn giữ trạng thái hủy.],
    basic-flow: [
      + Chọn bữa, xem lượng xuất và giá bồi thường đã chốt.
      + Nhập lượng tốt, hư, mất và số khách chịu theo từng loại.
      + Kiểm tra tốt cộng hư cộng mất bằng số xuất, số khách chịu không vượt hư
        cộng mất.
      + Xác nhận biên bản; cập nhật tốt, hư, mất và ghi bồi thường, bảo đảm
        khoảng vệ sinh.
    ],
    alternate-flow: [Theo từng loại, hư mất không vượt ngưỡng miễn thì khách
      chịu bằng không; vượt ngưỡng tính số khách chịu nhân giá đã chốt, không
      trừ thêm ngưỡng. Có thể không bắt khách bồi thường.],
    exception-flow: [Số lượng không cân bằng hoặc khách chịu quá số hư mất thì
      không xác nhận; xác nhận lặp không cộng kho hai lần.],
    forms: [@equipment-count-form],
    business-rules: [@br-settlement, @br-equipment-count, @ts-damage,
      @ts-cleaning; @equipment-count-rules, @settlement-rules.],
  ),
  caption: [Đặc tả ca sử dụng thu hồi, kiểm đếm và bồi thường],
)

#figure(
  diagram(
    ```mermaid
    %%{init: {"flowchart": {"nodeSpacing": 22, "rankSpacing": 20}}}%%
    flowchart TD
      A[Bữa kết thúc hoặc hủy] --> B{Có phiếu xuất?}
      B -- Không --> E[Kiểm tra nghĩa vụ quyết toán]
      B -- Có --> C[Thu hồi và kiểm đếm]
      C --> D[Ghi hư mất và bồi thường]
      D --> E
      E --> F{Số dư bằng không?}
      F -- Không --> G[Thu thêm hoặc hoàn tiền]
      G --> E
      F -- Có --> H[Đóng quyết toán]
    ```.text,
  ),
  kind: image,
  caption: [Thu hồi dụng cụ và quyết toán bữa],
  alt: "Phân biệt bữa có xuất dụng cụ phải kiểm đếm với bữa không xuất trước khi đóng quyết toán.",
)

Nếu không có phiếu xuất, không phát sinh bước kiểm đếm. Nếu đã xuất, kể cả bữa
hủy phải hoàn tất kiểm đếm và bảo đảm thời gian vệ sinh; số dư về không mới được
đóng quyết toán.

#figure(
  diagram(
    ```mermaid
    %%{init: {"flowchart": {"nodeSpacing": 22, "rankSpacing": 20}}}%%
    flowchart TD
      A[Phiếu nhập trong tháng] --> B[Kiểm kê tồn cuối]
      B --> C{Đủ điều kiện chốt?}
      C -- Không --> D[Trả nháp và bổ sung]
      D --> B
      C -- Có --> E[Tính giá tồn bình quân]
      E --> F[Tính chi phí tiêu thụ]
      F --> R{Doanh thu món bằng không?}
      R -- Không --> G[Tính tỷ lệ trên doanh thu món]
      R -- Có --> U[Tỷ lệ chưa xác định]
      G --> H[Kế toán đối chiếu và chốt]
      U --> H
      H --> I[Tồn cuối thành tồn đầu kỳ sau]
    ```.text,
  ),
  kind: image,
  caption: [Chốt tồn và tính tỷ lệ chi phí nguyên liệu theo tháng],
  alt: "Từ nhập và kiểm kê đến tính chi phí tiêu thụ, đối chiếu và chốt kỳ.",
)

Doanh thu chỉ gồm tiền món của bữa đã phục vụ trong tháng; doanh thu bằng không
thì tỷ lệ chưa xác định. Chốt kỳ không tự thay đổi giá bán hay tỷ lệ chi phí
nguyên liệu mục tiêu. Đợt đề xuất giá nguyên liệu dựa trên phiếu nhập là nghiệp
vụ riêng; quản lý quyết định từng đề xuất và quyết định riêng giá bán món
(@br-price-proposal).

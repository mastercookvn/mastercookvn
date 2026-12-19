#import "../lib/usecase.typ": usecase, usecase-figure
#import "../lib/diagrams.typ": diagram

== Mô tả nghiệp vụ nguyên liệu và dụng cụ

#table(
  columns: (auto, 1fr, auto),
  table.header([*Mã*], [*Use case*], [*Tác nhân chính*]),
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
    pre-conditions: [Đã kiểm kê đủ; kỳ đầu dùng tồn ban đầu đã nhập, các kỳ sau
      cần kỳ trước đã chốt. Các bữa trong tháng đã phục vụ xong, có tiền món xác
      định.],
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
    exception-flow: [Kỳ chưa chờ chốt, tháng trước chưa chốt (trừ kỳ đầu), hoặc
      còn bữa chưa phục vụ xong hay chưa có tiền món thì không chốt.],
    forms: [@inventory-form, @period-form],
    business-rules: [@br-inventory, @br-period; @inventory-rules,
      @period-rules.],
  ),
  caption: [Đặc tả use case chốt kỳ và tính tỷ lệ chi phí nguyên liệu theo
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
  caption: [Đặc tả use case xuất dụng cụ cho bữa],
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
  caption: [Đặc tả use case thu hồi, kiểm đếm và bồi thường],
)

#figure(
  diagram(
    ```mermaid
    sequenceDiagram
      autonumber
      participant storekeeper as Thủ kho
      participant equipmentCounting as Dụng cụ và kiểm đếm
      participant mealSettlement as Quyết toán bữa
      participant accountant as Kế toán
      participant paymentService as Thanh toán
      participant contractService as Hợp đồng
      note over storekeeper,equipmentCounting: Trước bữa
      storekeeper->>equipmentCounting: Tạo phiếu xuất theo nhu cầu bữa
      activate equipmentCounting
      equipmentCounting->>equipmentCounting: Kiểm tra giữ chỗ và lượng sẵn sàng thực tế
      equipmentCounting->>equipmentCounting: Chỉ ghi xuất một lần
      equipmentCounting-->>storekeeper: Xác nhận xuất dụng cụ
      deactivate equipmentCounting
      note over storekeeper,equipmentCounting: Sau bữa
      storekeeper->>equipmentCounting: Xem lượng xuất và giá bồi thường đã chốt
      storekeeper->>equipmentCounting: Nhập lượng tốt, hư, mất và số khách chịu
      activate equipmentCounting
      equipmentCounting->>equipmentCounting: Kiểm tra cân bằng số lượng và giới hạn khách chịu
      equipmentCounting->>equipmentCounting: Miễn trong ngưỡng, nếu vượt thì tính số khách chịu nhân giá đã chốt
      equipmentCounting-->>storekeeper: Xác nhận kiểm đếm
      deactivate equipmentCounting
      storekeeper->>equipmentCounting: Cập nhật trạng thái dụng cụ
      activate equipmentCounting
      equipmentCounting->>equipmentCounting: Đồ tốt vào sẵn sàng, đồ hư vào kho hư, đồ mất giảm sở hữu
      equipmentCounting->>equipmentCounting: Bảo đảm thời gian vệ sinh, không cập nhật kho hai lần
      equipmentCounting-->>storekeeper: Xác nhận cập nhật kho
      deactivate equipmentCounting
      accountant->>mealSettlement: Tạo quyết toán bữa
      activate mealSettlement
      mealSettlement->>mealSettlement: Dùng giá hiện hành hoặc nghĩa vụ sau hủy, bồi thường và giao dịch thành công
      mealSettlement-->>accountant: Trả số dư quyết toán
      deactivate mealSettlement
      alt Số dư dương
        accountant->>paymentService: Thu phần còn thiếu
        paymentService-->>mealSettlement: Cập nhật giao dịch thu
      else Số dư âm
        mealSettlement->>accountant: Ghi nghĩa vụ hoàn
        accountant->>accountant: Thực hiện hoàn tiền
        accountant->>paymentService: Ghi giao dịch hoàn và bằng chứng
        paymentService-->>mealSettlement: Cập nhật giao dịch hoàn
      else Số dư bằng không
        note over mealSettlement: Bữa đủ điều kiện đóng
      end
      mealSettlement->>mealSettlement: Kiểm tra số dư bằng không rồi đóng quyết toán
      mealSettlement->>contractService: Bữa đã phục vụ thành COMPLETED, bữa hủy vẫn CANCELLED
      contractService->>contractService: Kiểm tra mọi bữa đã kết thúc hoặc hủy và đã thanh toán đủ
      alt Mọi bữa đã xử lý
        contractService->>contractService: Đóng hợp đồng
        contractService-->>accountant: Báo hợp đồng đã đóng
      else Còn bữa chưa xử lý
        note over contractService: Hợp đồng chờ các bữa còn lại
      end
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
    flowchart TD
      subgraph Storekeeper["Thủ kho"]
        Storekeeper1["Cuối tháng: lấy tồn đầu và phiếu nhập trong tháng"]
        Storekeeper2["Kiểm kê tồn cuối thực tế"]
      end
      subgraph Accountant["Kế toán"]
        Accountant1["Tính đơn giá tồn bình quân tháng\nChi phí tiêu thụ = giá trị đầu + nhập − cuối"]
        Accountant2["Đối chiếu và chốt số liệu"]
        Accountant3["Lấy doanh thu món của các bữa đã phục vụ trong tháng"]
        Accountant4{"Doanh thu lớn hơn không?"}
        Accountant5["Tính tỷ lệ chi phí nguyên liệu thực tế và lợi nhuận theo nguyên liệu"]
        Accountant6["Ghi tỷ lệ chưa xác định"]
      end
      subgraph Server["Hệ thống"]
        Server1{"Đầu tháng: đã có đợt đề xuất giá?"}
        Server2["Dùng lại đợt đã có"]
        Server3["Tạo đợt mới trong một giao dịch với khóa duy nhất"]
        Server4["Dùng 30 ngày trước đầu tháng\nBa khoảng 10 ngày, trọng số 1,5 / 1,5 / 2"]
        Server5["Tính giá nhập bình quân gia quyền theo số lượng\nLưu giá cũ và giá đề xuất"]
        Server6["Giá bán gợi ý = chi phí định lượng / tỷ lệ chi phí nguyên liệu mục tiêu"]
      end
      subgraph BranchManager["Quản lý cơ sở"]
        BranchManager1["Cân nhắc tỷ lệ chi phí nguyên liệu mục tiêu kỳ sau\n(mặc định 35%)"]
        BranchManager2["Xử lý đề xuất chưa quyết định\nChấp nhận / điều chỉnh / bỏ qua"]
        BranchManager3["Cập nhật giá nguyên liệu đã chọn\nLiệt kê món bị ảnh hưởng"]
        BranchManager4["Quyết định giá bán món\n(không đổi hợp đồng đã chốt)"]
      end
      Storekeeper1 --> Storekeeper2
      Storekeeper2 --> Accountant1
      Accountant1 --> Accountant2
      Accountant2 --> Accountant3
      Accountant3 --> Accountant4
      Accountant4 -- Có --> Accountant5
      Accountant4 -- Không --> Accountant6
      Accountant5 --> BranchManager1
      Accountant6 --> BranchManager1
      Server1 -- Đã có --> Server2
      Server1 -- Chưa có --> Server3
      Server3 --> Server4
      Server2 --> BranchManager2
      Server4 --> Server5
      Server5 --> BranchManager2
      BranchManager2 --> BranchManager3
      BranchManager1 --> Server6
      BranchManager3 --> Server6
      Server6 --> BranchManager4
    ```.text,
  ),
  kind: image,
  caption: [Kiểm kê, chi phí nguyên liệu và đề xuất giá tháng],
  alt: "Hai luồng độc lập về kiểm kê, chi phí nguyên liệu và đề xuất giá tháng.",
)

Doanh thu chỉ gồm tiền món của bữa đã phục vụ trong tháng; doanh thu bằng không
thì tỷ lệ chưa xác định. Chốt kỳ không tự thay đổi giá bán hay tỷ lệ chi phí
nguyên liệu mục tiêu. Đợt đề xuất giá nguyên liệu dựa trên phiếu nhập là nghiệp
vụ riêng; quản lý quyết định từng đề xuất và quyết định riêng giá bán món
(@br-price-proposal).

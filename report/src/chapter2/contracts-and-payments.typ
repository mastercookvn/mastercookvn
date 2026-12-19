#import "../lib/usecase.typ": usecase, usecase-figure
#import "../lib/diagrams.typ": diagram

== Mô tả nghiệp vụ hợp đồng và thanh toán

#table(
  columns: (auto, 1fr, auto),
  table.header([*Mã*], [*Ca sử dụng*], [*Tác nhân chính*]),
  [UC-HD-01], [Lập và phát hành hợp đồng], [Tư vấn],

  [UC-HD-02], [Xác nhận hợp đồng], [Khách hàng, tư vấn],

  [UC-HD-03], [Thanh toán trực tuyến], [Khách hàng, dịch vụ thanh toán],

  [UC-HD-04], [Ghi nhận thanh toán thủ công], [Kế toán],

  [UC-HD-05], [Điều chỉnh bữa bằng phụ lục], [Khách hàng, tư vấn],

  [UC-HD-06], [Hủy bữa hoặc hợp đồng], [Khách hàng, tư vấn],

  [UC-HD-07], [Ghi nhận hoàn tiền], [Kế toán],

  [UC-HD-08], [Quyết toán bữa và hoàn tất hợp đồng], [Kế toán],
)

#include "issue-contract.typ"

#usecase-figure(
  usecase(
    id: "UC-HD-02",
    name: [Xác nhận hợp đồng],
    actors: [Khách hàng, nhân viên tư vấn],
    trigger: [Hợp đồng được phát hành.],
    pre-conditions: [Hợp đồng chờ xác nhận và cọc, chưa hết hạn.],
    post-conditions: [Lưu xác nhận; nếu đủ cọc, hợp đồng có hiệu lực và giữ chỗ
      chính thức.],
    basic-flow: [
      + Khách mở bản chốt, xem hạn và mức cọc.
      + Khách đồng ý; hệ thống lưu tài khoản, thời điểm và phiên bản nội dung.
      + Kiểm tra cọc và chuyển hiệu lực nếu đủ.
    ],
    alternate-flow: [Ký giấy tại quầy: tư vấn tải bản ký và ghi người ký, thời
      điểm. Chưa đủ cọc thì tiếp tục chờ.],
    exception-flow: [Hết hạn không được xác nhận; ký giấy thiếu tệp không ghi đã
      ký.],
    forms: [@contract-form],
    business-rules: [@br-accounts, @br-reservation, @br-deposit,
      @ts-reservation, @ts-deposit; @contract-rules.],
  ),
  caption: [Đặc tả ca sử dụng xác nhận hợp đồng],
)

#usecase-figure(
  usecase(
    id: "UC-HD-03",
    name: [Thanh toán trực tuyến],
    actors: [Khách hàng, dịch vụ thanh toán],
    trigger: [Khách chọn thanh toán trên hợp đồng hoặc bữa.],
    pre-conditions: [Có tiền cần thu; hợp đồng chưa hết hạn hoặc hủy.],
    post-conditions: [Giao dịch thành công được ghi một lần, phân bổ theo bữa và
      cập nhật số dư.],
    basic-flow: [
      + Hiển thị số cần thu; khách chọn số tiền.
      + Tạo giao dịch chờ và mã QR có thời hạn, khách chuyển tiền.
      + Kiểm tra nguồn thông báo, mã và số tiền; ghi giao dịch, phân bổ và tính
        lại số dư, hiệu lực.
    ],
    alternate-flow: [Giao dịch thất bại hoặc hủy thì thử lại; cọc bổ sung đủ thì
      tiếp tục áp dụng phụ lục.],
    exception-flow: [Khách tự báo đã trả nhưng không có thông báo thì không công
      nhận; có chứng từ có thể chuyển ghi thủ công. Thông báo trùng không ghi
      hai lần; tiền về sau hết hạn được ghi và báo hoàn, không khôi phục chỗ.],
    forms: [@payment-form],
    business-rules: [@br-multi-meal, @br-deposit, @br-payment, @br-allocation,
      @ts-deposit, @ts-deposit-max, @ts-qr; @payment-rules.],
  ),
  caption: [Đặc tả ca sử dụng thanh toán trực tuyến],
)

UC-HD-04 là cách thu độc lập với thanh toán trực tuyến, không đòi hỏi giao dịch
QR trước đó. Khi đã nhận tiền mặt hoặc chuyển khoản ngoài luồng, kế toán ghi số
tiền, phương thức, ngày nhận và chứng từ, xác nhận phân bổ theo bữa; tổng phân
bổ bằng số tiền. Chứng từ trùng hoặc số tiền không dương không được ghi. Tiền
nhận sau hết hạn vẫn ghi và tạo khoản phải hoàn, không khôi phục chỗ
(@payment-form, @payment-rules, @br-payment, @br-allocation).

#usecase-figure(
  usecase(
    id: "UC-HD-05",
    name: [Điều chỉnh bữa bằng phụ lục],
    actors: [Khách hàng, nhân viên tư vấn],
    trigger: [Khách yêu cầu đổi món hoặc số bàn.],
    pre-conditions: [Hợp đồng có hiệu lực; bữa đã xác nhận, chưa diễn ra và
      không có phụ lục chờ khác.],
    post-conditions: [Phụ lục được áp dụng, bữa và giữ tài nguyên được cập nhật;
      các bữa khác giữ nguyên.],
    basic-flow: [
      + Tư vấn chọn bữa, nhập thay món hoặc số bàn.
      + Kiểm tra thời hạn, mức giảm và tài nguyên khi tăng; giữ giá đã chốt của
        món không đổi, tính chênh lệch và cọc bổ sung.
      + Lập phụ lục trước và sau; khách xác nhận trực tuyến hoặc ký giấy.
      + Khi đủ điều kiện, kiểm tra lại tài nguyên và cập nhật bữa cùng giữ chỗ
        trong một giao dịch.
    ],
    alternate-flow: [Tăng trên ba bàn trong một yêu cầu cần cọc bổ sung bằng 50%
      phần tăng; chờ thu trước khi áp dụng. Giảm bàn dư tiền thì đối trừ khi
      quyết toán. Khách không đồng ý thì hủy phụ lục.],
    exception-flow: [Không hỗ trợ dời ngày, thêm món hoặc đổi dịch vụ ngoài hợp
      đồng; quá hạn, giảm quá mức hoặc thiếu tài nguyên thì từ chối thay đổi
      tương ứng. Tài nguyên bị chiếm trước khi áp dụng thì không áp dụng.],
    forms: [@addendum-form],
    business-rules: [@br-adjustment, @br-reservation, @ts-menu-deadline,
      @ts-table-deadline, @ts-table-reduction; @addendum-rules.],
  ),
  caption: [Đặc tả ca sử dụng điều chỉnh bữa bằng phụ lục],
)

#usecase-figure(
  usecase(
    id: "UC-HD-06",
    name: [Hủy bữa hoặc hợp đồng],
    actors: [Khách hàng, nhân viên tư vấn],
    trigger: [Khách yêu cầu hủy.],
    pre-conditions: [Bữa chưa bắt đầu phục vụ và chưa hủy.],
    post-conditions: [Bữa hủy, nhả giữ chưa xuất, hủy phân công và ghi nghĩa vụ
      tiền; bữa khác tiếp tục.],
    basic-flow: [
      + Chọn bữa, lưu thời điểm yêu cầu.
      + Tính căn cứ cọc là giá trị nhỏ hơn giữa cọc tối thiểu của bữa hiện hành
        và tiền còn phân bổ; áp bậc hoàn và hoàn đủ phần trả trước vượt căn cứ.
      + Hiển thị kết quả, xác nhận hủy và ghi nghĩa vụ hoàn.
      + Mọi bữa đều hủy thì hợp đồng chuyển hủy, vẫn theo dõi hoàn.
    ],
    alternate-flow: [Hủy cả hợp đồng chọn các bữa chưa thực hiện, giữ quyết toán
      bữa đã thực hiện. Chưa cọc thì hủy miễn phí; khách vắng mặt đến giờ tiệc
      không được hoàn cọc bắt buộc. Dụng cụ đã xuất vẫn phải thu hồi.],
    exception-flow: [Không hủy bữa đang phục vụ hoặc đã xong; không đổi bậc hoàn
      theo thời điểm xử lý, không hoàn vượt tiền đã thu.],
    forms: [@cancellation-form],
    business-rules: [@br-multi-meal, @br-deposit, @br-cancellation,
      @br-settlement, @ts-deposit, @ts-refund, @ts-cleaning;
      @cancellation-rules.],
  ),
  caption: [Đặc tả ca sử dụng hủy bữa hoặc hợp đồng],
)

#usecase-figure(
  usecase(
    id: "UC-HD-07",
    name: [Ghi nhận hoàn tiền],
    actors: [Kế toán],
    trigger: [Có khoản phải hoàn do hủy, quyết toán dư hoặc tiền đến sau hết
      hạn.],
    pre-conditions: [Số phải hoàn dương.],
    post-conditions: [Giao dịch hoàn có bằng chứng và phân bổ bữa; số dư được
      cập nhật.],
    basic-flow: [
      + Mở khoản phải hoàn và trả tiền ngoài hệ thống.
      + Nhập số tiền, phương thức, ngày và bằng chứng.
      + Hệ thống ghi giao dịch hoàn, phân bổ và tính lại số dư.
    ],
    alternate-flow: [Có thể hoàn nhiều lần, mỗi lần ghi một giao dịch; đóng
      khoản khi hoàn đủ.],
    exception-flow: [Thiếu bằng chứng hoặc hoàn vượt số còn phải hoàn thì không
      ghi.],
    forms: [@payment-form, @cancellation-form],
    business-rules: [@br-cancellation, @br-payment, @br-allocation,
      @br-settlement, @ts-refund; @payment-rules, @cancellation-rules.],
  ),
  caption: [Đặc tả ca sử dụng ghi nhận hoàn tiền],
)

#usecase-figure(
  usecase(
    id: "UC-HD-08",
    name: [Quyết toán bữa và hoàn tất hợp đồng],
    actors: [Kế toán],
    trigger: [Bữa chờ quyết toán hoặc bữa hủy còn nghĩa vụ tiền.],
    pre-conditions: [Nếu có xuất dụng cụ thì đã kiểm đếm.],
    post-conditions: [Quyết toán đóng khi số dư bằng không; bữa phục vụ hoàn
      tất, bữa hủy vẫn giữ trạng thái hủy.],
    basic-flow: [
      + Chọn bữa; tổng hợp giá trị hiện hành, bồi thường và tiền thu, hoàn đã
        phân bổ.
      + Tính số dư bằng tổng quyết toán trừ thu cộng hoàn.
      + Khi số dư bằng không, kế toán xác nhận đóng; kiểm tra mọi bữa kết thúc
        hoặc hủy và hết nghĩa vụ để hoàn tất hợp đồng.
    ],
    alternate-flow: [Bữa hủy dùng nghĩa vụ sau hủy và tự đóng quyết toán khi đủ
      điều kiện. Số dư dương thì thu, âm thì hoàn; còn bữa tương lai hợp đồng
      vẫn có hiệu lực. Tiền đến sau khi đóng làm số dư khác không thì mở lại
      quyết toán.],
    exception-flow: [Chưa kiểm đếm dụng cụ đã xuất hoặc chưa thu, hoàn đủ thì
      không đóng; không ghi công nợ trả chậm.],
    forms: [@settlement-form, @equipment-count-form],
    business-rules: [@br-multi-meal, @br-settlement, @br-payment,
      @br-equipment-count; @settlement-rules, @equipment-count-rules.],
  ),
  caption: [Đặc tả ca sử dụng quyết toán bữa và hoàn tất hợp đồng],
)

#figure(
  diagram(
    ```mermaid
    sequenceDiagram
      participant K as Khách hoặc tư vấn
      participant H as Hệ thống
      participant T as Cổng thanh toán hoặc kế toán
      loop Mỗi sự kiện khi hợp đồng còn chờ
        alt Nhận xác nhận trước hạn
          K->>H: Xác nhận hoặc nộp bản ký
          H->>H: Lưu xác nhận
        else Nhận khoản cọc hợp lệ trước hạn
          T->>H: Báo kết quả hoặc ghi khoản đã thu
          H->>H: Ghi và phân bổ một lần
        end
        opt Đã xác nhận và đủ cọc
          H->>H: Chuyển hiệu lực, giữ chỗ chính thức
        end
      end
      opt Hết hạn khi chưa đủ cả hai
        H->>H: Đánh dấu hết hạn, nhả giữ chỗ
      end
    ```.text,
  ),
  kind: image,
  caption: [Xác nhận hợp đồng và ghi nhận tiền cọc],
  alt: "Xác nhận và ghi nhận cọc là hai điều kiện độc lập để hợp đồng có hiệu lực.",
)

Xác nhận và cọc có thể đến theo thứ tự bất kỳ. Hết hạn giữ tạm khi chưa đủ cả
hai thì giải phóng nguồn lực; tiền đến muộn vẫn ghi để hoàn, không tự khôi phục
chỗ.

#figure(
  diagram(
    ```mermaid
    %%{init: {"flowchart": {"nodeSpacing": 22, "rankSpacing": 20}}}%%
    flowchart TD
      A[Chọn bữa hủy] --> B[Lưu thời điểm yêu cầu]
      B --> C[Tính hoàn và giữ lại từng bữa]
      C --> D[Xác nhận hủy]
      D --> E[Nhả giữ chưa xuất và hủy phân công]
      E --> F{Đã xuất dụng cụ?}
      F -- Có --> G[Thu hồi và kiểm đếm]
      F -- Không --> H[Theo dõi nghĩa vụ tiền]
      G --> H
      H --> I{Có khoản phải hoàn?}
      I -- Có --> J[Kế toán hoàn và ghi bằng chứng]
      I -- Không --> K[Quyết toán khi đủ điều kiện]
      J --> K
    ```.text,
  ),
  kind: image,
  caption: [Hủy bữa và xử lý hoàn tiền],
  alt: "Tính hoàn từng bữa, thu hồi dụng cụ đã xuất và quyết toán nghĩa vụ.",
)

Việc hủy chỉ tác động các bữa được chọn; bữa đã phục vụ vẫn quyết toán, bữa
tương lai tiếp tục. Hoàn là giao dịch riêng và chỉ đóng quyết toán khi đã xử lý
đủ nghĩa vụ, kể cả kiểm đếm dụng cụ đã xuất.

#import "../reference-catalog.typ": entry, two-digit-number
#import "form-support.typ": (
  band, blank, field, field-table, flows, form-number, rules,
)

==== Giao dịch thanh toán

#figure(
  {
    set text(size: 11pt)
    table(
      columns: (2cm, 1fr),
      align: left,
      fill: none,
      stroke: 0.6pt,
      inset: 6pt,
      table.header(
        repeat: false,
        form-number, band[Giao dịch thanh toán],
      ),
      table.cell(colspan: 2)[
        *Thông tin giao dịch*
        #field-table(
          columns: (1fr, 1fr),
          field[Hợp đồng],
          field[Số tiền],
          field[Phương thức],
          field[Thời điểm],
          field[Mã tham chiếu],
          field[Bằng chứng],
          field[Tình trạng thu hoặc hoàn],
        )
      ],
      table.cell(colspan: 2)[
        *Phân bổ theo bữa*
        #set text(size: 9pt)
        #table(
          columns: (1fr, 1fr),
          fill: none,
          stroke: 0.4pt,
          inset: 3pt,
          table.header([*Bữa*], [*Số tiền phân bổ*]),
          blank, blank,
          blank, blank,
        )
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Giao dịch thu và hoàn],
) <payment-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Thanh toán trực tuyến tạo giao dịch chờ; chỉ
      ghi thu thành công sau khi kiểm tra thông báo của dịch vụ thanh toán,
      không công nhận chỉ từ thông báo của khách hoặc chuyển hướng trình duyệt,
      không cộng trùng mã giao dịch. Thất bại hoặc hủy thì ghi thất bại; khách
      có thể thử lại. Yêu cầu thanh toán hết hạn theo @ts-qr thì tạo lại. Kế
      toán ghi tiền mặt hoặc chuyển khoản ngoài luồng sau khi nhận tiền thực tế.
      Tiền về sau khi hợp đồng hết hạn vẫn được ghi nhận, không khôi phục giữ
      chỗ và phải hoàn. Hoàn tiền là giao dịch riêng, phải có bằng chứng và
      không vượt số còn phải hoàn.]) <br-payment>
    #entry("business-rule", [BR], [Tiền thu hoặc hoàn gắn hợp đồng và phân bổ
      theo bữa; tổng phân bổ bằng số tiền giao dịch. Mức thanh toán ban đầu từ
      @ts-deposit đến @ts-deposit-max.]) <br-allocation>

    Bản học tập chỉ ghi khoản thu mô phỏng từ thông báo IPN đã xác thực của
    SePay Payment Gateway Sandbox vào dữ liệu trình diễn, không phải sổ thu tiền
    thật. Máy chủ phải bật rõ chế độ trình diễn; không dùng cấu hình này cho
    khách hàng thật. Yêu cầu trực tuyến lưu riêng loại tích hợp và môi trường;
    mã đơn, mã giao dịch cổng chống trùng độc lập với mã sự kiện chuyển khoản
    cũ. Không tự chuyển yêu cầu chuyển khoản cũ thành yêu cầu Sandbox.
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định giao dịch],
) <payment-rules>

#flows(
  [ghi nhận giao dịch],
  [Yêu cầu ghi thu, hoàn hoặc thông báo thanh toán.],
  [Hợp đồng, số dư và giao dịch đã ghi.],
  [Giao dịch và phân bổ theo bữa.],
  [Kết quả và số dư cập nhật.],
  (
    [Với thanh toán trực tuyến, tạo giao dịch chờ; kiểm tra thông báo, mã và số
      tiền, ghi thành công hoặc thất bại theo @br-payment. Không công nhận chỉ
      từ thông báo của khách.],
    [Với tiền mặt hoặc chuyển khoản ngoài luồng, ghi khoản đã nhận. Với khoản
      hoàn, kiểm tra bằng chứng và số còn phải hoàn theo @br-payment.],
    [Kiểm tra phân bổ theo @br-allocation; cập nhật số dư, không ghi trùng. Tiền
      về sau hết hạn được ghi để hoàn, không khôi phục giữ chỗ.],
  ),
)

==== Phụ lục điều chỉnh bữa

#figure(
  {
    set text(size: 11pt)
    table(
      columns: (2cm, 1fr),
      align: left,
      fill: none,
      stroke: 0.6pt,
      inset: 6pt,
      table.header(
        repeat: false,
        form-number, band[Phụ lục điều chỉnh],
      ),
      table.cell(colspan: 2)[
        *Tham chiếu*
        #field-table(columns: (1fr, 1fr), field[Hợp đồng], field[Bữa điều
          chỉnh])
      ],
      table.cell(colspan: 2)[
        *Nội dung điều chỉnh*
        #set text(size: 9pt)
        #table(
          columns: (1fr, 1fr),
          fill: none,
          stroke: 0.4pt,
          inset: 3pt,
          table.header([*Nội dung trước*], [*Nội dung sau*]),
          blank, blank,
          blank, blank,
        )
      ],
      table.cell(colspan: 2)[
        *Giá và xác nhận*
        #field-table(
          columns: (1fr, 1fr),
          field[Chênh lệch giá],
          field[Cọc bổ sung nếu có],
          field[Trạng thái],
          field[Xác nhận của khách],
        )
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Phụ lục điều chỉnh bữa],
) <addendum-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Đổi món đã chọn khi còn ít nhất
      @ts-menu-deadline, giữ nguyên số món. Đổi số bàn ăn khi còn ít nhất
      @ts-table-deadline; giảm không quá @ts-table-reduction của số bàn ký ban
      đầu, làm tròn xuống số bàn được giảm. Giá trị mặc định tương ứng là 5
      ngày, 3 ngày và 15%; áp dụng tham số theo cam kết liên quan. Khi tăng bàn
      phải kiểm tra nguồn lực trước khi lập phụ lục và kiểm tra lại trước khi áp
      dụng; tăng trên 3 bàn trong một yêu cầu thì cọc bổ sung 50% giá trị phần
      tăng. Thay đổi được ghi bằng phụ lục, giữ nguyên hợp đồng gốc; chỉ cập
      nhật bữa và nguồn lực sau khi khách xác nhận phụ lục và nộp đủ cọc bổ sung
      nếu có. Không dời ngày tiệc.]) <br-adjustment>

    Giá món không đổi được giữ.
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định phụ lục],
) <addendum-rules>

#flows(
  [điều chỉnh bữa],
  [Yêu cầu điều chỉnh.],
  [Hợp đồng, bữa, giá và nguồn lực.],
  [Phụ lục và thay đổi được áp dụng.],
  [Chênh lệch, cọc bổ sung và trạng thái.],
  (
    [Kiểm tra điều kiện và hạn theo @br-adjustment.],
    [Nếu tăng bàn, kiểm tra khả năng phục vụ; không đủ nguồn lực thì từ chối
      phần tăng trước khi lập phụ lục.],
    [Tính chênh lệch giá trị sau và trước điều chỉnh. Số bàn giảm không vượt
      $floor(b_0 r)$, với $b_0$ là số bàn ký ban đầu và $r$ là tỷ lệ tại
      @ts-table-reduction. Nếu tăng trên 3 bàn trong một yêu cầu, cọc bổ sung
      bằng $50%$ giá trị phần tăng; lập phụ lục để khách xác nhận và nộp cọc bổ
      sung nếu cần.],
    [Kiểm tra lại nguồn lực rồi áp dụng; nếu tài nguyên đã bị chiếm thì không áp
      dụng và báo tư vấn. Nếu khách không đồng ý, hủy phụ lục, giữ nguyên bữa.],
  ),
)

==== Kết quả hủy bữa hoặc hợp đồng

#figure(
  {
    set text(size: 11pt)
    table(
      columns: (2cm, 1fr),
      align: left,
      fill: none,
      stroke: 0.6pt,
      inset: 6pt,
      table.header(
        repeat: false,
        form-number, band[Kết quả hủy],
      ),
      table.cell(colspan: 2)[
        *Yêu cầu*
        #field-table(columns: (1fr, 1fr), field[Hợp đồng], field[Thời điểm yêu
          cầu])
      ],
      table.cell(colspan: 2)[
        *Kết quả theo bữa*
        #set text(size: 9pt)
        #table(
          columns: (1fr, 1fr, 1fr, 1fr),
          fill: none,
          stroke: 0.4pt,
          inset: 3pt,
          table.header(
            [*Bữa được chọn*],
            [*Căn cứ cọc*],
            [*Số tiền hoàn*],
            [*Số tiền giữ lại*],
          ),
          blank, blank, blank, blank,
          blank, blank, blank, blank,
        )
      ],
      table.cell(colspan: 2)[
        *Tổng hợp*
        #field-table(columns: (1fr, 1fr), field[Tổng tiền hoàn], field[Trạng
          thái xử lý])
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Kết quả hủy],
) <cancellation-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Chưa cọc thì hủy miễn phí. Theo mặc định
      @ts-refund, hoàn 100% căn cứ cọc nếu còn ít nhất 30 ngày, 50% nếu còn từ
      15 đến dưới 30 ngày, và 0% nếu còn dưới 15 ngày. Căn cứ cọc là giá trị nhỏ
      hơn giữa @ts-deposit nhân giá trị hiện hành của bữa và số tiền đã thu còn
      phân bổ cho bữa. Tính riêng từng bữa theo thời điểm yêu cầu hủy; phần trả
      vượt căn cứ cọc được hoàn đủ.]) <br-cancellation>

    Nếu đã xuất dụng cụ vẫn thu hồi và bảo đảm @ts-cleaning. Hoàn tiền ghi riêng
    theo @br-payment.

    Thông thường chỉ hủy bữa chưa bắt đầu phục vụ và chưa hủy; không hủy bữa
    đang phục vụ hoặc đã xong. Đến giờ bữa, nếu khách vắng mặt, tư vấn ghi nhận
    trường hợp này trên màn hủy: hoàn 0% căn cứ cọc, phần trả trước vượt căn cứ
    vẫn hoàn đủ. Hủy cả hợp đồng chọn các bữa chưa thực hiện và giữ quyết toán
    các bữa đã thực hiện; mọi bữa đều hủy thì hợp đồng chuyển trạng thái hủy và
    tiếp tục theo dõi hoàn tiền.
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định hủy],
) <cancellation-rules>

#flows(
  [hủy bữa],
  [Yêu cầu và thời điểm hủy.],
  [Các bữa, tiền đã thu và nguồn lực.],
  [Trạng thái hủy và nghĩa vụ hoàn.],
  [Số tiền hoàn và giữ lại.],
  (
    [Kiểm tra bữa đủ điều kiện hủy hoặc trường hợp khách vắng mặt đến giờ bữa;
      khi hủy cả hợp đồng giữ quyết toán các bữa đã thực hiện.],
    [Với mỗi bữa, gọi $G$ là giá trị hiện hành, $A$ là tiền đã thu còn phân bổ
      và $c$ là tỷ lệ tại @ts-deposit. Căn cứ cọc $C = min(c G, A)$, phần trả
      trước $P = A - C$. Theo @ts-refund, chọn tỷ lệ hoàn $r$ theo thời điểm yêu
      cầu; tiền hoàn là $r C + P$, tiền cọc giữ lại là $(1 - r) C$. Chưa cọc thì
      hủy miễn phí; khách vắng mặt đến giờ bữa áp dụng $r = 0$. Hiển thị kết quả
      theo @br-cancellation để xác nhận.],
    [Ghi hủy, nhả giữ chưa xuất và hủy phân công; dụng cụ đã xuất vẫn theo dõi
      thu hồi. Nếu mọi bữa đều hủy, chuyển hợp đồng sang trạng thái hủy và tiếp
      tục theo dõi hoàn.],
  ),
)

==== Phiếu quyết toán bữa

#figure(
  {
    set text(size: 11pt)
    table(
      columns: (2cm, 1fr),
      align: left,
      fill: none,
      stroke: 0.6pt,
      inset: 6pt,
      table.header(
        repeat: false,
        form-number, band[Phiếu quyết toán],
      ),
      table.cell(colspan: 2)[
        *Tham chiếu*
        #field-table(columns: (1fr, 1fr), field[Hợp đồng], field[Bữa])
      ],
      table.cell(colspan: 2)[
        *Nghĩa vụ*
        #field-table(
          columns: (1fr, 1fr),
          field[Giá trị hiện hành hoặc nghĩa vụ sau hủy],
          field[Tiền bồi thường],
          field[Tổng phải trả],
        )
      ],
      table.cell(colspan: 2)[
        *Thanh toán*
        #field-table(
          columns: (1fr, 1fr),
          field[Đã thu cho bữa],
          field[Đã hoàn cho bữa],
          field[Còn phải thu hoặc hoàn],
          field[Trạng thái quyết toán],
        )
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Phiếu quyết toán bữa],
) <settlement-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Tổng quyết toán bằng giá trị bữa hiện hành
      cộng bồi thường; số dư bằng tổng quyết toán trừ thu thành công cộng hoàn
      đã thực hiện. Bữa hủy dùng nghĩa vụ sau hủy; thu hoặc hoàn đủ trước khi
      đóng, không có công nợ trả chậm. Khi số dư bằng 0 và đã kiểm đếm nếu có
      xuất, kế toán xác nhận đóng quyết toán bữa đã phục vụ, bữa chuyển hoàn
      tất; với bữa hủy, hệ thống tự đóng quyết toán, bữa vẫn giữ trạng thái hủy.
      Hợp đồng chỉ hoàn tất khi mọi bữa đã hoàn tất hoặc hủy và số dư các bữa
      bằng 0.]) <br-settlement>
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định quyết toán],
) <settlement-rules>

#flows(
  [quyết toán bữa],
  [Yêu cầu quyết toán.],
  [Bữa, kiểm đếm, thu và hoàn.],
  [Phiếu và trạng thái quyết toán.],
  [Số dư cần thu hoặc hoàn.],
  (
    [Kiểm tra đã kiểm đếm nếu có xuất dụng cụ; tổng hợp nghĩa vụ và giao dịch.],
    [Gọi $G$ là giá trị bữa hiện hành, $B$ là bồi thường, $T$ là tổng thu thành
      công phân bổ và $H$ là tổng hoàn đã thực hiện. Tính tổng quyết toán
      $Q = G + B$ và số dư $S = Q - T + H$; với bữa hủy thay $G$ bằng nghĩa vụ
      sau hủy. Nếu $S > 0$ thì cần thu, nếu $S < 0$ thì cần hoàn $-S$; không trừ
      cọc lần thứ hai theo @br-settlement.],
    [Khi số dư bằng 0, kế toán xác nhận đóng quyết toán bữa đã phục vụ và bữa
      chuyển hoàn tất; bữa hủy tự đóng quyết toán khi đủ điều kiện kiểm đếm và
      vẫn giữ trạng thái hủy.],
    [Chỉ hoàn tất hợp đồng khi mọi bữa đã hoàn tất hoặc hủy và số dư các bữa
      bằng 0. Nếu tiền về sau khi đóng làm số dư khác 0, mở lại quyết toán để
      tiếp tục thu hoặc hoàn.],
  ),
)


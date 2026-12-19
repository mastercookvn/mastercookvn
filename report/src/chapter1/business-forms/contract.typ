#import "../reference-catalog.typ": entry, two-digit-number
#import "../../lib/dfd.typ": dfd
#import "form-support.typ": band, field, field-table

#let contract-form = {
  set text(size: 11pt)

  table(
    columns: (2cm, 1fr),
    align: left,
    fill: none,
    stroke: 0.6pt,
    inset: (x: 7pt, y: 4pt),
    table.header(
      repeat: false,
      band(context [BM #counter(figure.where(kind: "form")).display(
          two-digit-number,
        )]),
      band[Nội dung hợp đồng đặt tiệc],
    ),
    table.cell(colspan: 2, field-table(
      columns: (1fr, 1fr),
      field[Số hợp đồng],
      field[Mã đơn đặt tham chiếu],
    )),
    table.cell(colspan: 2)[
      *Thông tin bên A — Bên cung cấp dịch vụ* \
      Đơn vị: MastercookVN
    ],
    table.cell(colspan: 2)[
      *Thông tin bên B — Bên đặt tiệc*

      #field-table(
        columns: (1fr, 1fr),
        field[Họ và tên],
        field[Số điện thoại],
        table.cell(colspan: 2, field[Địa chỉ liên hệ]),
      )
    ],
    table.cell(colspan: 2)[
      *Nội dung từng bữa* \
      Các thông tin dưới đây được trình bày cho từng bữa thuộc hợp đồng.

      #field-table(
        columns: (1fr, 1fr),
        field[Loại tiệc],
        field[Địa điểm],
        field[Thời gian bắt đầu],
        field[Thời gian kết thúc],
        field[Khảo sát địa điểm],
        field[Người liên hệ],
        field[Số bàn ăn chuẩn],
        field[Số bàn bố trí],
        field[Thực đơn],
        field[Dụng cụ],
        field[Dịch vụ],
      )
    ],
    table.cell(colspan: 2)[
      *Chi tiết tên, lượng và đơn giá đã chốt — lặp cho từng nội dung*

      #field-table(
        columns: (1fr, 1fr),
        field[Tên],
        field[Lượng],
        field[Đơn giá đã chốt],
      )
    ],
    table.cell(colspan: 2)[
      *Giá trị từng bữa*

      #field-table(
        columns: (1fr, 1fr),
        field[Tiền món],
        field[Tiền dịch vụ],
        field[Phí vận chuyển],
        field[Phụ thu],
        field[Thuế],
        field[Tổng giá trị bữa],
        field[Cọc phân bổ cho bữa],
      )
    ],
    table.cell(colspan: 2)[
      *Bồi thường — lặp cho từng loại dụng cụ*

      #field-table(
        columns: (1fr, 1fr),
        field[Loại dụng cụ],
        field[Đơn giá bồi thường đã chốt],
      )
    ],
    table.cell(colspan: 2)[
      *Giá trị và điều khoản*

      #field-table(
        field[Tổng giá trị hợp đồng],
        field[Mức cọc tối thiểu],
        field[Hạn xác nhận và đặt cọc],
      )

      Xác nhận và đặt cọc theo @br-deposit; điều chỉnh theo @br-adjustment; hủy
      và hoàn theo @br-cancellation; bồi thường dụng cụ theo
      @br-equipment-count; quyết toán theo @br-settlement.
    ],
  )
}

#let contract-rules = table(
  columns: (1fr,),
  align: left,
  fill: none,
  stroke: 0.6pt,
  inset: 9pt,
  [
    *#context [QĐ #counter(figure.where(kind: "rule")).display(
        two-digit-number,
      )] — Xác nhận, đặt cọc, điều chỉnh và hủy bữa*

    #entry("business-rule", [BR], [Nhận đơn giữ tài nguyên tạm; hết hạn chưa đủ
      điều kiện thì giải phóng.]) <br-reservation>

    #entry("business-rule", [BR], [Hợp đồng có hiệu lực khi khách đã xác nhận và
      đã thu đủ cọc bắt buộc trong thời hạn giữ chỗ. Mặc định, mức cọc tối thiểu
      là 50% tổng giá trị hợp đồng và hạn giữ chỗ là 24 giờ kể từ lúc tư vấn xác
      nhận nhận tiệc (@ts-deposit, @ts-reservation).]) <br-deposit>

    Hợp đồng nhiều bữa theo @br-multi-meal; tạm tính và giá chốt theo
    @br-pricing. Điều chỉnh và hủy thực hiện theo @br-adjustment và
    @br-cancellation.
  ],
)

==== Biểu mẫu và quy định hợp đồng

@contract-form minh họa nội dung hợp đồng được hệ thống sinh từ hồ sơ đặt tiệc
khi nhận đơn, không phải biểu mẫu nhập lại riêng. Xác nhận và tiền thực thu được
ghi nhận ở các bước sau khi phát hành. @contract-rules tóm tắt các quy định và
tham số mặc định liên quan; BR và TS là các mã tra cứu riêng của báo cáo, dựa
trên tài liệu đặc tả và bảng tham số hệ thống @mastercookvn-specification. Các
tham số có thể được điều chỉnh theo quyền quản lý và không làm thay đổi cam kết
đã chốt.

#figure(
  contract-form,
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Nội dung minh họa hợp đồng đặt tiệc],
) <contract-form>

#figure(
  contract-rules,
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định liên quan đến hợp đồng đặt tiệc],
) <contract-rules>

#block(sticky: true)[*Sơ đồ luồng dữ liệu*]

#figure(
  dfd([Lập và phát hành hợp đồng], d2: false, d6: false),
  kind: image,
  caption: [Luồng dữ liệu lập và phát hành hợp đồng],
) <dfd-contract>

*Mô tả luồng dữ liệu*

- D1: Thao tác xác nhận nhận đơn của nhân viên tư vấn.
- D2: Không có.
- D3: Thông tin đơn đặt, khảo sát và dữ liệu cần tính giá.
- D4: Bản chốt hợp đồng và giá được lưu.
- D5: Hợp đồng để xem hoặc in.
- D6: Không có.

*Thuật toán*

#[
  #set enum(numbering: "B1.")

  + Nhận D1 trong thao tác nhận đơn; đọc D3 theo mã đơn.
  + Kiểm tra đơn đủ điều kiện nhận, giữ chỗ tạm còn hạn và đơn chưa có hợp đồng
    khác. Nếu không hợp lệ, dừng và không phát hành.
  + Với mỗi bữa $i$, cộng tiền món, dịch vụ, phí vận chuyển, phụ thu và khoản
    thuế theo tham số thành $T_i$, không cộng phí vận chuyển hai lần. Gọi $u$ là
    đơn vị tại @ts-rounding, tính $G_i = u floor(T_i / u + 1 / 2)$ và lưu chênh
    lệch $G_i - T_i$. Tổng hợp đồng $G = sum_i G_i$.
  + Gọi $c$ là tỷ lệ tại @ts-deposit, cọc bắt buộc ban đầu của bữa $i$ là
    $C_i = c G_i$ và tổng cọc tối thiểu là $sum_i C_i = c G$. Mức thanh toán ban
    đầu được chọn không vượt @ts-deposit-max; phần vượt cọc bắt buộc là tiền trả
    trước. Hạn cọc bằng hạn giữ chỗ.
  + Tạo bản chốt D4 và lưu cùng thao tác nhận đơn. Khoản cọc thực thu được ghi ở
    ca thanh toán sau khi phát hành.
  + Trả D5 để xem hợp đồng hoặc in bản ký tại quầy.
]

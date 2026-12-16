#let field(name) = context {
  if target() == "html" [#name: …] else [#name: #box(width: 1fr, repeat[.])]
}

#let field-table(..fields, columns: (1fr,)) = table(
  columns: columns,
  fill: none,
  stroke: none,
  inset: (x: 0pt, y: 4pt),
  column-gutter: 12pt,
  ..fields,
)

#let band(body) = table.cell(fill: black, align: center)[
  #text(fill: white, weight: "bold", body)
]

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
      band[BM5], band[Phiếu lập hợp đồng đặt tiệc],
    ),
    table.cell(colspan: 2, field-table(
      columns: (1fr, 1fr),
      field[Số hợp đồng],
      field[Ngày lập hợp đồng],
      field[Mã đơn đặt tham chiếu],
      field[Ngày ký hợp đồng],
    )),
    table.cell(colspan: 2)[
      *Thông tin bên A — Bên cung cấp dịch vụ* \
      Đơn vị: MastercookVN

      #field-table(
        columns: (1fr, 1fr),
        field[Họ tên người đại diện],
        field[Chức vụ],
        table.cell(colspan: 2, field[Số điện thoại]),
      )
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
      *Nội dung thực đơn và dịch vụ* \
      Lấy từ đơn đặt tham chiếu và chốt theo từng bữa khi phát hành: thời gian,
      địa điểm, số bàn, món ăn, dịch vụ và các khoản phí.
    ],
    table.cell(colspan: 2, field-table(
      field[Tổng giá trị hợp đồng],
      field[Mức cọc tối thiểu],
      field[Hạn xác nhận và đặt cọc],
      field[Số tiền còn lại sau khi ghi nhận tiền thực thu],
      field[Phương thức thanh toán],
      field[Ghi chú],
    )),
  )
}

#let contract-rules = table(
  columns: (1fr,),
  align: left,
  fill: none,
  stroke: 0.6pt,
  inset: 9pt,
  [
    *QĐ3 — Xác nhận, đặt cọc, điều chỉnh và hủy bữa*

    - *Xác nhận và đặt cọc (BR07–BR08):* Hợp đồng có hiệu lực khi khách đã xác
      nhận và đã thu đủ cọc bắt buộc trong thời hạn giữ chỗ. Mặc định, mức cọc
      tối thiểu là 50% tổng giá trị hợp đồng và hạn giữ chỗ là 24 giờ kể từ lúc
      tư vấn xác nhận nhận tiệc (TS02, TS06).
    - *Điều chỉnh (BR09):* Đổi món đã chọn khi còn ít nhất 5 ngày, giữ nguyên số
      món. Đổi số bàn ăn khi còn ít nhất 3 ngày; giảm tối đa 15% số bàn ký ban
      đầu của bữa, làm tròn xuống số bàn được giảm (TS11–TS13). Tăng bàn phải
      kiểm tra lại nguồn lực; tăng trên 3 bàn trong một yêu cầu thì cọc bổ sung
      50% giá trị phần tăng. Thay đổi được ghi bằng phụ lục, giữ nguyên hợp đồng
      gốc; chỉ cập nhật bữa và nguồn lực sau khi khách xác nhận phụ lục và nộp
      đủ cọc bổ sung nếu có. Không dời ngày tiệc.
    - *Hủy bữa (BR10):* Chưa cọc thì hủy miễn phí. Theo mặc định TS14, hoàn 100%
      căn cứ cọc nếu còn ít nhất 30 ngày, 50% nếu còn từ 15 đến dưới 30 ngày, và
      0% nếu còn dưới 15 ngày. Căn cứ cọc là giá trị nhỏ hơn giữa TS02 nhân giá
      trị hiện hành của bữa và số tiền đã thu còn phân bổ cho bữa. Tính riêng
      từng bữa theo thời điểm yêu cầu hủy; phần trả vượt căn cứ cọc được hoàn
      đủ.
  ],
)

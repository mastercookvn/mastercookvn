#import "../reference-catalog.typ": entry, two-digit-number
#import "form-support.typ": (
  band, blank, field, field-table, flows, form-number, rules,
)

==== Phiếu nhập mua dụng cụ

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
        form-number, band[Phiếu nhập dụng cụ],
      ),
      table.cell(colspan: 2)[
        *Thông tin phiếu*
        #field-table(
          columns: (1fr, 1fr),
          field[Ngày nhập],
          field[Tên nhà cung cấp],
          field[Số điện thoại nhà cung cấp],
          field[Người nhập],
          field[Ghi chú],
        )
      ],
      table.cell(colspan: 2)[
        *Chi tiết mua dụng cụ*
        #set text(size: 9pt)
        #table(
          columns: (1fr, 1fr, 1fr),
          fill: none,
          stroke: 0.4pt,
          inset: 3pt,
          table.header([*Loại dụng cụ*], [*Số lượng*], [*Đơn giá*]),
          blank, blank, blank,
          blank, blank, blank,
        )
      ],
      table.cell(colspan: 2)[
        *Tổng*
        #field-table(columns: (1fr, 1fr), field[Tổng tiền phiếu])
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Phiếu nhập mua dụng cụ],
) <equipment-purchase-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Số lượng nhập phải dương, đơn giá không âm;
      mua mới làm tăng lượng sở hữu và sẵn sàng. Tồn tối thiểu chỉ là cảnh báo,
      không ép số lượng mua.]) <br-equipment-purchase>
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định nhập dụng cụ],
) <equipment-purchase-rules>

#flows(
  [nhập mua dụng cụ],
  [Thông tin mua của thủ kho.],
  [Danh mục và tồn dụng cụ.],
  [Phiếu nhập và lượng sở hữu, sẵn sàng.],
  [Tổng tiền và kết quả lưu.],
  (
    [Kiểm tra lượng và giá theo @br-equipment-purchase.],
    [Tính tổng, lưu phiếu và cập nhật lượng dụng cụ.],
  ),
)

==== Phiếu xuất dụng cụ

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
        form-number, band[Phiếu xuất dụng cụ],
      ),
      table.cell(colspan: 2)[
        *Bữa và thời gian*
        #field-table(columns: (1fr, 1fr), field[Bữa], field[Khoảng sử dụng dụng
          cụ])
      ],
      table.cell(colspan: 2)[
        *Chi tiết xuất*
        #set text(size: 9pt)
        #table(
          columns: (1fr, 1fr, 1fr, 1fr, 1fr),
          fill: none,
          stroke: 0.4pt,
          inset: 3pt,
          table.header(
            [*Loại dụng cụ*],
            [*Định mức*],
            [*Dự phòng*],
            [*Số lượng gợi ý*],
            [*Số lượng xuất thực tế*],
          ),
          blank, blank, blank, blank, blank,
          blank, blank, blank, blank, blank,
        )
      ],
      table.cell(colspan: 2)[
        *Trạng thái*
        #field-table(columns: (1fr, 1fr), field[Phiếu nháp hoặc đã xuất])
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Phiếu xuất dụng cụ],
) <equipment-issue-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Chỉ xuất khi hợp đồng có hiệu lực, bữa đang
      chuẩn bị và đã giữ dụng cụ. Lượng dự trù làm tròn lên từ định mức nhân cơ
      sở tính nhân một cộng tỷ lệ dự phòng; trống dùng @ts-equipment-reserve.
      Kiểm tra lượng sẵn sàng và thời gian vệ sinh @ts-cleaning; giữ trước không
      trừ kho vật lý, xác nhận xuất chuyển sẵn sàng sang đang sử
      dụng.]) <br-equipment-issue>
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định xuất dụng cụ],
) <equipment-issue-rules>

#flows(
  [xuất dụng cụ],
  [Yêu cầu xuất của thủ kho.],
  [Bữa, giữ chỗ, định mức và tồn dụng cụ.],
  [Phiếu xuất và số lượng kho.],
  [Phiếu đã xuất hoặc danh sách thiếu.],
  (
    [Kiểm tra hợp đồng có hiệu lực, bữa đang chuẩn bị và có giữ dụng cụ; không
      đủ điều kiện thì không xuất.],
    [Lập nháp; với định mức $m$, cơ sở tính $b$ và tỷ lệ dự phòng $r$, tính
      lượng gợi ý $ceil(m b (1 + r))$ theo @br-equipment-issue. Dự phòng để
      trống dùng @ts-equipment-reserve, nhập 0 nếu không dự phòng; cơ sở theo
      người là số bàn ăn nhân 10 suất. Đồ cồng kềnh có thể nhập lượng theo bữa
      trực tiếp. Nhận lượng thực xuất.],
    [Kiểm tra sẵn sàng, giữ của bữa khác và vệ sinh; xác nhận một lần nếu đủ.],
  ),
)

==== Biên bản thu hồi và kiểm đếm dụng cụ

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
        form-number, band[Biên bản kiểm đếm],
      ),
      table.cell(colspan: 2)[
        *Tham chiếu*
        #field-table(
          columns: (1fr, 1fr),
          field[Bữa],
          field[Phiếu xuất],
          field[Người kiểm đếm],
          field[Thời điểm kiểm đếm],
          field[Ghi chú],
        )
      ],
      table.cell(colspan: 2)[
        *Kiểm đếm theo loại*
        #set text(size: 9pt)
        #table(
          columns: (1fr, 1fr, 1fr, 1fr, 1fr),
          fill: none,
          stroke: 0.4pt,
          inset: 3pt,
          table.header(
            [*Loại dụng cụ*], [*Đã xuất*], [*Còn tốt*], [*Hư hỏng*], [*Mất*]
          ),
          blank, blank, blank, blank, blank,
          blank, blank, blank, blank, blank,
        )
      ],
      table.cell(colspan: 2)[
        *Bồi thường — lặp cho từng loại*
        #field-table(
          columns: (1fr, 1fr),
          field[Loại dụng cụ],
          field[Số lượng khách phải bồi thường],
          field[Đơn giá bồi thường đã chốt],
        )
      ],
      table.cell(colspan: 2)[
        *Kết quả*
        #field-table(columns: (1fr, 1fr), field[Tiền bồi thường], field[Trạng
          thái kiểm đếm])
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Biên bản thu hồi dụng cụ],
) <equipment-count-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Số xuất bằng tốt cộng hư cộng mất; số khách
      chịu không vượt hư cộng mất. Theo từng loại, hư mất không vượt @ts-damage
      thì miễn bồi thường; vượt ngưỡng, tiền bằng số khách chịu nhân giá đã
      chốt, không khấu trừ thêm ngưỡng. Dụng cụ vẫn cách ly theo
      @ts-cleaning.]) <br-equipment-count>
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định kiểm đếm dụng cụ],
) <equipment-count-rules>

#flows(
  [kiểm đếm dụng cụ],
  [Số lượng thu hồi do thủ kho nhập.],
  [Phiếu xuất và giá bồi thường đã chốt.],
  [Biên bản, bồi thường và kho cập nhật.],
  [Kết quả kiểm đếm hoặc lỗi.],
  (
    [Với từng loại, kiểm tra $x = t + h + m$ và $0 <= k <= h + m$, trong đó $x$
      là số xuất, $t$ là số tốt, $h$ là số hư, $m$ là số mất và $k$ là số khách
      chịu. Nếu $h + m <= r x$ với $r$ tại @ts-damage, đặt $k = 0$ và tiền bồi
      thường bằng 0; nếu vượt thì tiền bằng $k p$, với $p$ là giá đã chốt, không
      trừ thêm ngưỡng theo @br-equipment-count.],
    [Xác nhận một lần, cập nhật kho và chuyển kết quả sang quyết toán.],
  ),
)

==== Xử lý dụng cụ hư hỏng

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
        form-number, band[Xử lý dụng cụ hư hỏng],
      ),
      table.cell(colspan: 2)[
        *Thông tin xử lý*
        #field-table(
          columns: (1fr, 1fr),
          field[Loại dụng cụ],
          field[Số lượng hư hiện có],
          field[Hình thức xử lý],
          field[Số lượng xử lý],
          field[Lý do],
          field[Người ghi nhận],
          field[Thời điểm xử lý],
        )
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Xử lý dụng cụ hư hỏng],
) <equipment-damage-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Chỉ xử lý dụng cụ đang hư; số lượng xử lý
      phải dương và không vượt số lượng hư hiện có. Phục hồi làm tăng số lượng
      sẵn sàng; loại bỏ làm giảm số lượng sở hữu.]) <br-equipment-damage>
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định xử lý dụng cụ hư hỏng],
) <equipment-damage-rules>

#flows(
  [xử lý dụng cụ hư hỏng],
  [Thông tin xử lý do thủ kho nhập.],
  [Danh mục và số lượng dụng cụ hư hiện có.],
  [Lịch sử xử lý và số lượng dụng cụ cập nhật.],
  [Kết quả xử lý hoặc lỗi.],
  (
    [Chọn loại dụng cụ, hình thức phục hồi hoặc loại bỏ; nhập số lượng và lý
      do.],
    [Kiểm tra số lượng theo @br-equipment-damage; lưu lý do, thời điểm xử lý và
      người ghi nhận, cập nhật số lượng hư và số lượng sẵn sàng hoặc sở hữu
      tương ứng.],
  ),
)


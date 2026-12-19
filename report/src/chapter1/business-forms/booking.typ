#import "../reference-catalog.typ": entry, two-digit-number
#import "form-support.typ": (
  band, blank, field, field-table, flows, form-number, rules,
)

==== Đơn đặt tiệc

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
        form-number, band[Đơn đặt tiệc],
      ),
      table.cell(colspan: 2)[
        *Khách hàng*
        #field-table(
          columns: (1fr, 1fr),
          field[Họ tên],
          field[Số điện thoại],
          field[Ghi chú chung],
        )
      ],
      table.cell(colspan: 2)[
        *Mỗi bữa — lặp cho từng bữa*
        #field-table(
          columns: (1fr, 1fr),
          field[Loại tiệc],
          field[Địa điểm],
          field[Thời gian bắt đầu],
          field[Thời gian kết thúc],
          field[Số bàn ăn],
          field[Số bàn bố trí],
          field[Thực đơn hoặc món tự chọn],
          field[Dịch vụ],
        )
      ],
      table.cell(colspan: 2)[
        *Tổng hợp*
        #field-table(columns: (1fr, 1fr), field[Tổng tạm tính])
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Đơn đặt tiệc],
) <order-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Một đơn có ít nhất một bữa và tối đa một hợp
      đồng; mỗi bữa có thông tin và khảo sát riêng.]) <br-multi-meal>
    #entry("business-rule", [BR], [Hồ sơ khách duy nhất theo số điện thoại; đặt
      hộ không tự tạo tài khoản, khách có thể ký tại quầy không cần tài khoản.
      Khóa tạm tài khoản theo @ts-login.]) <br-accounts>
    #entry("business-rule", [BR], [Bàn ăn chuẩn 10 suất; bàn bố trí không vượt
      bàn ăn. Số bàn tối thiểu theo @ts-tables-min; ngày đặt trước theo
      @ts-booking-min và @ts-booking-max.]) <br-tables>
    #entry("business-rule", [BR], [Tạm tính chưa phải cam kết; giá và điều khoản
      được chốt khi phát hành hợp đồng. Bản chốt lưu tên, lượng, đơn giá, thuế,
      phụ thu, điều khoản và giá bồi thường; thay đổi danh mục không làm đổi hợp
      đồng cũ. Thực đơn tự chọn phải có ít nhất một món đang phục vụ; dưới
      @ts-menu-recommendation chỉ cảnh báo.]) <br-pricing>
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định đơn đặt tiệc],
) <order-rules>

#flows(
  [tạo đơn đặt tiệc],
  [Yêu cầu gửi đơn.],
  [Hồ sơ khách, danh mục và tham số.],
  [Đơn và các bữa.],
  [Kết quả gửi đơn hoặc lỗi.],
  (
    [Nhận thông tin khách và từng bữa; kiểm tra theo @br-multi-meal,
      @br-accounts và @br-tables.],
    [Với mỗi bữa, gọi $n$ là số bàn ăn, $p_i$ là giá bán món thứ $i$ trên một
      bàn, $a_j$ và $q_j$ là đơn giá và lượng dịch vụ thứ $j$. Tính tiền món
      $M = n sum_i p_i$ và tiền dịch vụ $D = sum_j a_j q_j$. Giá set trên một
      bàn cũng là tổng giá bán các món trong set, không cộng lợi nhuận lần
      nữa.],
    [Cộng $M$, $D$, phí vận chuyển nếu đã khảo sát, phụ thu và khoản thuế theo
      tham số để được tổng trước làm tròn $T$. Với $u$ là đơn vị tại
      @ts-rounding, tổng bữa là $u floor(T / u + 1 / 2)$; lưu riêng chênh lệch
      so với $T$. Tổng tạm tính bằng tổng các bữa đã làm tròn. Cảnh báo theo
      @br-pricing; từ chối nếu dữ liệu không hợp lệ.],
    [Lưu đơn và các bữa khi người dùng gửi; chưa giữ tài nguyên.],
  ),
)

==== Khảo sát địa điểm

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
        form-number, band[Khảo sát địa điểm],
      ),
      table.cell(colspan: 2)[
        *Bữa và địa chỉ*
        #field-table(columns: (1fr, 1fr), field[Đơn], field[Bữa], field[Địa chỉ
          tổ chức])
      ],
      table.cell(colspan: 2)[
        *Hiện trạng*
        #field-table(
          columns: (1fr, 1fr),
          field[Điện],
          field[Nước],
          field[Chỗ nấu],
          field[Tầng],
          field[Thang máy],
          field[Xe tiếp cận],
          field[Diện tích],
          field[Ghi chú],
        )
      ],
      table.cell(colspan: 2)[
        *Vận chuyển và phụ thu*
        #field-table(
          columns: (1fr, 1fr),
          field[Khoảng cách],
          field[Phí vận chuyển],
          field[Phụ thu thỏa thuận],
        )
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Khảo sát địa điểm],
) <survey-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Khảo sát riêng từng bữa; phí vận chuyển bằng
      phần khoảng cách vượt @ts-free-distance nhân @ts-transport-rate. Mốc
      @ts-service-radius chỉ để tham khảo, không tự cảnh báo hoặc từ
      chối.]) <br-survey>
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định khảo sát],
) <survey-rules>

#flows(
  [khảo sát địa điểm],
  [Thông tin khảo sát của tư vấn.],
  [Đơn, bữa và tham số.],
  [Khảo sát và phụ thu của bữa.],
  [Phí vận chuyển và kết quả lưu.],
  (
    [Chọn bữa, ghi hiện trạng và khoảng cách thủ công.],
    [Gọi $d$ là khoảng cách, $d_0$ là mức miễn phí theo @ts-free-distance và $r$
      là đơn giá theo @ts-transport-rate. Phí vận chuyển là
      $F = max(0, d - d_0) r$. Ghi riêng phụ thu thỏa thuận nếu có và lưu khảo
      sát theo @br-survey; @ts-service-radius chỉ để tham khảo.],
  ),
)


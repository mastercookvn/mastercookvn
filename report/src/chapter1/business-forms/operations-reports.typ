#import "../reference-catalog.typ": entry, two-digit-number
#import "form-support.typ": (
  band, blank, field, field-table, flows, form-number, rules,
)

==== Phân công nhân sự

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
        form-number, band[Phân công nhân sự],
      ),
      table.cell(colspan: 2)[
        *Bữa*
        #field-table(
          columns: (1fr, 1fr),
          field[Bữa],
          field[Thời gian],
          field[Nhu cầu theo vị trí],
        )
      ],
      table.cell(colspan: 2)[
        *Danh sách phân công*
        #set text(size: 9pt)
        #table(
          columns: (1fr, 1fr, 1fr, 1fr, 1fr),
          fill: none,
          stroke: 0.4pt,
          inset: 3pt,
          table.header(
            [*Nhân viên*],
            [*Vị trí*],
            [*Nhiệm vụ*],
            [*Giờ bắt đầu*],
            [*Giờ kết thúc*],
          ),
          blank, blank, blank, blank, blank,
          blank, blank, blank, blank, blank,
        )
      ],
      table.cell(colspan: 2)[
        *Tham khảo*
        #field-table(columns: (1fr, 1fr), field[Số người gợi ý], field[Số đã
          phân công])
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Phân công nhân sự],
) <staff-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Gợi ý phục vụ theo @ts-service-staff, bếp
      theo @ts-kitchen-staff, vận chuyển theo @ts-transport-staff; số người có
      thể lệch gợi ý. Người được chọn phải đang làm, không trùng ca, có mặt
      trước theo @ts-staff-lead, không vượt @ts-work-limit và nghỉ ít nhất
      @ts-rest.]) <br-staff>
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định phân công],
) <staff-rules>

#flows(
  [phân công nhân sự],
  [Lựa chọn nhân sự và giờ làm.],
  [Bữa, hồ sơ, lịch làm và tham số.],
  [Danh sách phân công.],
  [Kết quả phân công hoặc lỗi.],
  (
    [Hiển thị nhu cầu và số người gợi ý; nhận người, vị trí và giờ làm.],
    [Kiểm tra theo @br-staff rồi lưu; thông báo cho nhân viên ngoài hệ thống.],
  ),
)

==== Đánh giá sau bữa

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
        form-number, band[Đánh giá sau bữa],
      ),
      table.cell(colspan: 2)[
        *Bữa*
        #field-table(columns: (1fr, 1fr), field[Bữa hoàn tất], field[Người đặt])
      ],
      table.cell(colspan: 2)[
        *Đánh giá*
        #field-table(
          columns: (1fr, 1fr),
          field[Điểm từ 1 đến 5],
          field[Nhận xét],
          field[Người ghi nhận],
        )
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Đánh giá sau bữa],
) <review-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Mỗi bữa hoàn tất có tối đa một đánh giá,
      không bắt buộc; người đặt tự nhập hoặc nhân viên tư vấn ghi hộ. Hệ thống
      lưu người trực tiếp ghi nhận. Đánh giá chỉ dùng nội bộ, chưa hiển thị công
      khai.]) <br-review>
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định đánh giá],
) <review-rules>

#flows(
  [ghi nhận đánh giá],
  [Điểm và nhận xét.],
  [Bữa, hồ sơ khách và đánh giá đã có.],
  [Đánh giá và người nhập.],
  [Kết quả lưu hoặc lỗi.],
  (
    [Kiểm tra bữa hoàn tất, quyền và đánh giá hiện có theo @br-review.],
    [Kiểm tra điểm và lưu đánh giá cùng người trực tiếp ghi nhận.],
  ),
)

==== Báo cáo nghiệp vụ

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
        form-number, band[Báo cáo nghiệp vụ],
      ),
      table.cell(colspan: 2)[
        *Điều kiện*
        #field-table(columns: (1fr, 1fr), field[Kỳ báo cáo], field[Nhóm nội
          dung])
      ],
      table.cell(colspan: 2)[
        *Kết quả theo nhóm nội dung*
        #field-table(
          columns: (1fr, 1fr),
          field[Doanh thu],
          field[Thu],
          field[Hoàn],
          field[Tiền giữ lại do hủy],
          field[Tình hình đơn bữa],
          field[Chi phí nguyên liệu],
          field[Tỷ lệ chi phí nguyên liệu],
          field[Lãi theo nguyên liệu],
          field[Dụng cụ],
          field[Đánh giá],
        )
      ],
    )
  },
  kind: "form",
  supplement: [BM],
  numbering: two-digit-number,
  caption: [Báo cáo nghiệp vụ],
) <report-form>

#figure(
  rules[
    #entry("business-rule", [BR], [Doanh thu món theo bữa đã thực hiện; lãi theo
      nguyên liệu bằng doanh thu món trừ chi phí tiêu thụ, chưa phải lợi nhuận
      ròng. Tỷ lệ và chi phí tháng lấy từ kỳ đã chốt; chưa xuất báo cáo thành
      PDF hoặc Excel.]) <br-report>
  ],
  kind: "rule",
  supplement: [QĐ],
  numbering: two-digit-number,
  caption: [Quy định báo cáo],
) <report-rules>

#flows(
  [xem báo cáo],
  [Kỳ và nhóm báo cáo được chọn.],
  [Bữa, giao dịch, kỳ nguyên liệu, dụng cụ và đánh giá.],
  [Không có.],
  [Báo cáo tổng hợp.],
  (
    [Kiểm tra quyền và chọn dữ liệu theo kỳ, nhóm báo cáo.],
    [Tổng hợp tiền thu, tiền hoàn và tiền giữ lại do hủy thành ba khoản riêng;
      không tính tiền giữ lại vào doanh thu món đã phục vụ.],
    [Nếu tháng đã chốt kỳ nguyên liệu, lấy chi phí tiêu thụ $C$ và tỷ lệ chi phí
      nguyên liệu từ kỳ đã chốt; với doanh thu món $R$, tính lãi theo nguyên
      liệu $L = R - C$ theo @br-report. Nếu tháng chưa chốt, hiển thị “chưa xác
      định” cho cả tỷ lệ và lãi theo nguyên liệu. Báo cáo không sửa dữ liệu
      nguồn.],
  ),
  writes: false,
)

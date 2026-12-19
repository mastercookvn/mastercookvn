#let two-digit-number(n) = if n < 10 { "0" + str(n) } else { str(n) }

#let entry(kind, prefix, body) = figure(
  kind: kind,
  supplement: prefix,
  numbering: two-digit-number,
  block(width: 100%, context [
    #set align(left)
    *#prefix #counter(figure.where(kind: kind)).display(two-digit-number)* —
    #body
  ]),
)

==== Tham số được sử dụng

Giá trị mặc định có thể được điều chỉnh và không thay đổi cam kết đã chốt
@mastercookvn-specification.

#table(
  columns: (1fr,),
  table.header([*Tham số và giá trị mặc định*]),
  [#entry("parameter", [TS], [Tỷ lệ cọc tối thiểu: 50%.]) <ts-deposit>],
  [#entry("parameter", [TS], [Hiệu lực báo giá: 7 ngày, không gia hạn giữ
    chỗ.]) <ts-quote>],
  [#entry("parameter", [TS], [Thời hạn giữ chỗ tạm: 24 giờ.]) <ts-reservation>],
  [#entry("parameter", [TS], [Số ngày đặt trước tối thiểu: 3
    ngày.]) <ts-booking-min>],
  [#entry("parameter", [TS], [Số ngày đặt trước tối đa: 90
    ngày.]) <ts-booking-max>],
  [#entry("parameter", [TS], [Số bàn ăn tối thiểu: 1 bàn.]) <ts-tables-min>],
  [#entry("parameter", [TS], [Thời hạn đổi món: còn ít nhất 5
    ngày.]) <ts-menu-deadline>],
  [#entry("parameter", [TS], [Thời hạn đổi số bàn: còn ít nhất 3
    ngày.]) <ts-table-deadline>],
  [#entry("parameter", [TS], [Tỷ lệ giảm bàn tối đa: 15% số bàn ký ban đầu, làm
    tròn xuống.]) <ts-table-reduction>],
  [#entry("parameter", [TS], [Hoàn cọc: 100% khi còn ít nhất 30 ngày, 50% từ 15
    đến dưới 30 ngày, 0% dưới 15 ngày.]) <ts-refund>],
  [#entry("parameter", [TS], [Đơn vị làm tròn tổng bữa: 500 đồng, đúng nửa làm
    tròn lên.]) <ts-rounding>],
  [#entry("parameter", [TS], [Ngưỡng khuyến nghị thực đơn tự chọn: 6 món; dưới
    ngưỡng chỉ cảnh báo.]) <ts-menu-recommendation>],
  [#entry("parameter", [TS], [Tỷ lệ cọc tối đa: 100% giá trị hợp
    đồng.]) <ts-deposit-max>],
  [#entry("parameter", [TS], [Dự phòng dụng cụ mặc định: 10%; nhập 0 nếu không
    dự phòng.]) <ts-equipment-reserve>],
  [#entry("parameter", [TS], [Hiệu lực mã thanh toán: 15 phút.]) <ts-qr>],
  [#entry("parameter", [TS], [Miễn phí vận chuyển 10 km
    đầu.]) <ts-free-distance>],
  [#entry("parameter", [TS], [Phí vận chuyển vượt mức miễn phí: 15.000 đồng mỗi
    km.]) <ts-transport-rate>],
  [#entry("parameter", [TS], [Bán kính phục vụ tham khảo: 20 km; chỉ hiển
    thị.]) <ts-service-radius>],
  [#entry("parameter", [TS], [Nhân sự có mặt trước bữa: 3
    giờ.]) <ts-staff-lead>],
  [#entry("parameter", [TS], [Cách ly vệ sinh dụng cụ: 12 giờ.]) <ts-cleaning>],
  [#entry("parameter", [TS], [Thời gian làm việc tối đa: 12 giờ mỗi
    ngày.]) <ts-work-limit>],
  [#entry("parameter", [TS], [Thời gian nghỉ giữa hai ca: ít nhất 8
    giờ.]) <ts-rest>],
  [#entry("parameter", [TS], [Gợi ý phục vụ: 1 người trên 3 bàn bố
    trí.]) <ts-service-staff>],
  [#entry("parameter", [TS], [Gợi ý bếp: 1 người trên 5 bàn ăn, ít nhất 2
    người.]) <ts-kitchen-staff>],
  [#entry("parameter", [TS], [Gợi ý vận chuyển: 2 người trên 10 bàn có
    rạp.]) <ts-transport-staff>],
  [#entry("parameter", [TS], [Ngưỡng miễn bồi thường hư mất theo loại: 1% số
    xuất.]) <ts-damage>],
  [#entry("parameter", [TS], [Khóa tạm tài khoản sau 5 lần đăng nhập sai liên
    tiếp.]) <ts-login>],
)

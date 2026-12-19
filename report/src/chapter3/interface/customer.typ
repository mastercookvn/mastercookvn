#import "../../lib/ui.typ" as ui

=== Thiết kế giao diện tạo đơn đặt tiệc

Tuyến `/booking` chia giao diện thành các bước thông tin tiệc, người đặt, chọn
món, dịch vụ và xem lại. Một đơn gồm ít nhất một bữa, mỗi bữa có thông tin riêng
@br-multi-meal.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]

#figure(
  ui.ui-table(
    ui.column(
      [Bước và danh sách bữa],
      [Điều hướng],
      [Chọn bước đã đủ điều kiện và chuyển giữa các bữa; tại bước thông tin tiệc
        hoặc chọn món, nếu dữ liệu không hợp lệ thì đưa người dùng về bữa đầu
        tiên có lỗi.],
    ),
    ui.column(
      [Thông tin bữa],
      [Nhóm trường],
      [Nhập thời gian, địa điểm, số bàn cho từng bữa; chọn món và dịch vụ ở các
        bước tương ứng. Điều kiện thời gian và số bàn theo @br-tables; giá tạm
        tính và cảnh báo số món theo @br-pricing.],
    ),
    ui.column(
      [Người đặt],
      [Nhóm trường],
      [Nhập thông tin liên hệ; với khách đã đăng nhập, tên và số điện thoại lấy
        từ phiên đăng nhập.],
    ),
    ui.column(
      [Xem lại và tổng tạm tính],
      [Khối thông tin],
      [Xem các bữa, thông tin liên hệ và tiền tạm tính; có thể quay lại sửa
        trước khi gửi.],
    ),
    ui.column(
      [Gửi đơn],
      [Nút],
      [Gửi đơn khi dữ liệu hợp lệ; nếu chưa đăng nhập, chuyển đến đăng nhập và
        giữ lựa chọn để quay lại bước xem lại.],
    ),
  ),
  caption: [Đặc tả giao diện tạo đơn đặt tiệc],
)

=== Thiết kế giao diện xem và xác nhận hợp đồng

Tuyến `/account/contracts/[number]` hiển thị thông tin và thao tác tương ứng với
trạng thái thực tế. Theo @br-deposit, hợp đồng có hiệu lực khi khách xác nhận và
cọc đủ trong thời hạn; hai việc có thể thực hiện theo thứ tự bất kỳ.

#block(width: 100%, height: 4cm, stroke: 0.5pt)[]

#figure(
  ui.ui-table(
    ui.column(
      [Nội dung hợp đồng],
      [Khối thông tin],
      [Hiển thị từng bữa, tổng giá trị, khoản đã trả, điều khoản và trạng thái;
        có liên kết mở tài liệu hợp đồng. Khi chờ xác nhận và cọc, hiển thị thời
        gian còn lại.],
    ),
    ui.column(
      [Xác nhận hợp đồng],
      [Nút],
      [Khi hợp đồng đang chờ và khách chưa đồng ý, mở hộp thoại xác nhận; nếu đã
        đồng ý nhưng hợp đồng vẫn đang chờ thì hiển thị thời điểm xác nhận.],
    ),
    ui.column(
      [Trạng thái thanh toán],
      [Khối thông tin],
      [Khi đang chờ, cho biết đã đủ cọc hay chưa; nếu chưa đủ, mở thẻ đặt cọc.
        Mức cọc theo @ts-deposit và @ts-deposit-max; tiền được phân bổ theo giá
        trị từng bữa @br-allocation.],
    ),
    ui.column(
      [Các thẻ nghiệp vụ],
      [Điều hướng],
      [Thẻ đặt cọc hiện khi hợp đồng đang chờ, kể cả khi đã đủ cọc. Thẻ thanh
        toán hiện khi có quyết toán chưa đóng của bữa chờ quyết toán hoặc có số
        dư âm. Thẻ thay đổi hiện khi có phụ lục chờ xác nhận hoặc chờ cọc bổ
        sung. Thẻ hủy bữa hiện khi hợp đồng đang chờ hoặc có hiệu lực và có bữa
        đang dự kiến, đã xác nhận hoặc đang chuẩn bị. Thẻ đánh giá hiện khi có
        bữa hoàn tất.],
    ),
  ),
  caption: [Đặc tả giao diện xem và xác nhận hợp đồng],
)
